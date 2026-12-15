package com.example.ui.viewmodel

import android.app.Application
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.model.AutomationProfileEntity
import com.example.data.model.ExecutionLogEntity
import com.example.data.model.TemplateSlot
import com.example.data.repository.AutomationRepository
import com.example.engine.AutomationRuntimeSnapshot
import com.example.engine.AutomationRuntimeState
import com.example.engine.TemplateMatcher
import com.example.service.GameAutoAccessibilityService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class InstalledAppInfo(
  val packageName: String,
  val label: String,
)

data class TemplateScanSummary(
  val slot: TemplateSlot,
  val found: Boolean,
  val x: Int,
  val y: Int,
  val confidencePercent: Int,
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

  private val repository =
    AutomationRepository(
      context = application.applicationContext,
      dao = AppDatabase.getInstance(application).automationDao(),
    )

  val profile: StateFlow<AutomationProfileEntity> =
    repository.profileFlow.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = AutomationProfileEntity(),
    )

  val logs: StateFlow<List<ExecutionLogEntity>> =
    repository.logsFlow.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = emptyList(),
    )

  val runtimeState: StateFlow<AutomationRuntimeSnapshot> = AutomationRuntimeState.state

  private val _installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
  val installedApps: StateFlow<List<InstalledAppInfo>> = _installedApps.asStateFlow()

  private val _previewScreenshotPath = MutableStateFlow<String?>(null)
  val previewScreenshotPath: StateFlow<String?> = _previewScreenshotPath.asStateFlow()

  private val _testScanResults = MutableStateFlow<List<TemplateScanSummary>>(emptyList())
  val testScanResults: StateFlow<List<TemplateScanSummary>> = _testScanResults.asStateFlow()

  private val _isTestingScan = MutableStateFlow(false)
  val isTestingScan: StateFlow<Boolean> = _isTestingScan.asStateFlow()

  init {
    refreshAccessibilityStatus()
    loadInstalledApps()
  }

  fun refreshAccessibilityStatus() {
    val enabled = GameAutoAccessibilityService.isServiceEnabled(getApplication())
    AutomationRuntimeState.update { it.copy(accessibilityConnected = enabled) }
  }

  fun loadInstalledApps() {
    viewModelScope.launch(Dispatchers.IO) {
      val pm = getApplication<Application>().packageManager
      val mainIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
      val resolved =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
          pm.queryIntentActivities(mainIntent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
          @Suppress("DEPRECATION") pm.queryIntentActivities(mainIntent, 0)
        }

      val myPkg = getApplication<Application>().packageName
      val list =
        resolved
          .mapNotNull { info ->
            val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
            if (pkg == myPkg) return@mapNotNull null
            val label = info.loadLabel(pm).toString().ifBlank { pkg }
            InstalledAppInfo(packageName = pkg, label = label)
          }
          .distinctBy { it.packageName }
          .sortedBy { it.label.lowercase() }

      _installedApps.value = list
    }
  }

  fun updateProfile(transform: (AutomationProfileEntity) -> AutomationProfileEntity) {
    viewModelScope.launch {
      val current = repository.getProfileOrDefault()
      val updated = transform(current)
      repository.saveProfile(updated)
    }
  }

  fun saveTemplateFromUri(slot: TemplateSlot, uri: Uri, onSaved: (String) -> Unit = {}) {
    viewModelScope.launch {
      val savedPath = repository.saveTemplateImageFromUri(uri, slot)
      if (savedPath != null) {
        val current = repository.getProfileOrDefault()
        val updated =
          when (slot) {
            TemplateSlot.MAGNIFIER -> current.copy(magnifierImagePath = savedPath)
            TemplateSlot.FOG -> current.copy(fogImagePath = savedPath)
            TemplateSlot.SEND_SCOUT -> current.copy(sendScoutImagePath = savedPath)
            TemplateSlot.RETURN_CITY -> current.copy(returnCityImagePath = savedPath)
            TemplateSlot.BARB_TARGET -> current.copy(barbTargetImagePath = savedPath)
          }
        repository.saveProfile(updated)
        repository.addLog("SYSTEM", "Đã lưu ảnh mẫu: ${slot.labelVi}")
        onSaved("Đã cập nhật ${slot.labelVi}")
      } else {
        onSaved("Không thể đọc ảnh đã chọn")
      }
    }
  }

  fun clearTemplate(slot: TemplateSlot) {
    updateProfile { current ->
      when (slot) {
        TemplateSlot.MAGNIFIER -> current.copy(magnifierImagePath = null)
        TemplateSlot.FOG -> current.copy(fogImagePath = null)
        TemplateSlot.SEND_SCOUT -> current.copy(sendScoutImagePath = null)
        TemplateSlot.RETURN_CITY -> current.copy(returnCityImagePath = null)
        TemplateSlot.BARB_TARGET -> current.copy(barbTargetImagePath = null)
      }
    }
  }

  fun savePreviewScreenshot(uri: Uri) {
    viewModelScope.launch {
      val path = repository.savePreviewScreenshotFromUri(uri)
      _previewScreenshotPath.value = path
      if (path != null) {
        runTemplateScanOnPreview(path)
      }
    }
  }

  fun runTemplateScanOnPreview(screenshotPath: String) {
    viewModelScope.launch {
      _isTestingScan.value = true
      val currentProfile = repository.getProfileOrDefault()
      val results =
        withContext(Dispatchers.Default) {
          val screen = BitmapFactory.decodeFile(screenshotPath) ?: return@withContext emptyList()
          try {
            val slots =
              listOf(
                TemplateSlot.MAGNIFIER to currentProfile.magnifierImagePath,
                TemplateSlot.FOG to currentProfile.fogImagePath,
                TemplateSlot.SEND_SCOUT to currentProfile.sendScoutImagePath,
                TemplateSlot.RETURN_CITY to currentProfile.returnCityImagePath,
                TemplateSlot.BARB_TARGET to currentProfile.barbTargetImagePath,
              )
            slots.mapNotNull { (slot, path) ->
              if (path.isNullOrBlank()) return@mapNotNull null
              val match = TemplateMatcher.matchFromFile(screen, path, currentProfile.fogMatchThreshold)
              match?.let {
                TemplateScanSummary(
                  slot = slot,
                  found = it.found,
                  x = it.centerX,
                  y = it.centerY,
                  confidencePercent = (it.confidence * 100).toInt(),
                )
              }
            }
          } finally {
            screen.recycle()
          }
        }
      _testScanResults.value = results
      repository.addLog(
        "SCAN",
        "Quét thử ảnh màn hình: kiểm tra ${results.size} mẫu hình ảnh",
        isSuccess = true,
      )
      _isTestingScan.value = false
    }
  }

  fun launchSelectedGame(): Result<String> {
    val context = getApplication<Application>()
    val pkg = profile.value.targetPackageName.trim()
    if (pkg.isBlank()) {
      return Result.failure(IllegalStateException("Vui lòng nhập hoặc chọn gói ứng dụng game"))
    }
    val launchIntent = context.packageManager.getLaunchIntentForPackage(pkg)
    return if (launchIntent != null) {
      launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      context.startActivity(launchIntent)
      viewModelScope.launch {
        repository.addLog("SYSTEM", "Đã mở game: ${profile.value.targetAppLabel} ($pkg)")
      }
      Result.success(pkg)
    } else {
      viewModelScope.launch {
        repository.addLog("SYSTEM", "Không tìm thấy game đã cài đặt: $pkg", isSuccess = false)
      }
      Result.failure(IllegalStateException("Không tìm thấy ứng dụng '$pkg' trên thiết bị"))
    }
  }

  fun logEvent(module: String, message: String, isSuccess: Boolean = true) {
    viewModelScope.launch { repository.addLog(module, message, isSuccess) }
  }

  fun clearLogs() {
    viewModelScope.launch { repository.clearLogs() }
  }
}
