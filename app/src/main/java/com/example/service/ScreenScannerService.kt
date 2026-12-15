package com.example.service

import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.IBinder
import android.util.DisplayMetrics
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.AppDatabase
import com.example.data.model.AutomationProfileEntity
import com.example.data.repository.AutomationRepository
import com.example.engine.AutomationRuntimeState
import com.example.engine.TemplateMatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class ScreenScannerService : Service() {

  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
  private var scanJob: Job? = null

  private var mediaProjection: MediaProjection? = null
  private var virtualDisplay: VirtualDisplay? = null
  private var imageReader: ImageReader? = null

  private var captureWidth: Int = 1080
  private var captureHeight: Int = 2400
  private var captureDpi: Int = DisplayMetrics.DENSITY_DEFAULT

  private lateinit var repository: AutomationRepository

  private val projectionCallback =
    object : MediaProjection.Callback() {
      override fun onStop() {
        stopScanningAndSelf("MediaProjection đã dừng bởi hệ thống")
      }
    }

  override fun onCreate() {
    super.onCreate()
    repository =
      AutomationRepository(
        context = applicationContext,
        dao = AppDatabase.getInstance(applicationContext).automationDao(),
      )
    resolveScreenMetrics()
    createNotificationChannel()
  }

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    when (intent?.action) {
      ACTION_STOP -> {
        stopScanningAndSelf("Người dùng đã dừng quét")
        return START_NOT_STICKY
      }
      ACTION_START -> {
        val resultCode = intent.getIntExtra(EXTRA_RESULT_CODE, Activity.RESULT_CANCELED)
        val resultData: Intent? =
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(EXTRA_RESULT_DATA, Intent::class.java)
          } else {
            @Suppress("DEPRECATION") intent.getParcelableExtra(EXTRA_RESULT_DATA)
          }

        startAsForeground()

        if (resultCode == Activity.RESULT_OK && resultData != null) {
          setupMediaProjection(resultCode, resultData)
          startAutomationLoop()
        } else {
          serviceScope.launch {
            repository.addLog("SYSTEM", "Thiếu quyền quay/quét màn hình MediaProjection", false)
          }
          stopScanningAndSelf("Thiếu quyền MediaProjection")
        }
      }
    }
    return START_NOT_STICKY
  }

  private fun startAsForeground() {
    val notification = buildNotification(getString(R.string.notification_scanning_active))
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      startForeground(
        NOTIFICATION_ID,
        notification,
        ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION,
      )
    } else {
      startForeground(NOTIFICATION_ID, notification)
    }
  }

  private fun setupMediaProjection(resultCode: Int, data: Intent) {
    cleanupProjection()
    val manager = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
    val projection = manager.getMediaProjection(resultCode, data)
    mediaProjection = projection
    projection?.registerCallback(projectionCallback, null)

    val reader =
      ImageReader.newInstance(captureWidth, captureHeight, PixelFormat.RGBA_8888, 2)
    imageReader = reader

    virtualDisplay =
      projection?.createVirtualDisplay(
        "AutoQuestScanner",
        captureWidth,
        captureHeight,
        captureDpi,
        DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
        reader.surface,
        null,
        null,
      )

    AutomationRuntimeState.update {
      it.copy(
        isScanning = true,
        mediaProjectionActive = projection != null,
        screenWidth = captureWidth,
        screenHeight = captureHeight,
        currentStepLabel = "Đang khởi tạo bộ quét màn hình",
      )
    }
  }

  private fun startAutomationLoop() {
    scanJob?.cancel()
    scanJob =
      serviceScope.launch {
        repository.addLog("SCAN", "Bắt đầu phiên quét màn hình (${captureWidth}x${captureHeight})")
        while (isActive) {
          val profile = repository.getProfileOrDefault()
          val accConnected = GameAutoAccessibilityService.isServiceEnabled(applicationContext)
          AutomationRuntimeState.update { it.copy(accessibilityConnected = accConnected) }

          if (!profile.fogEnabled && !profile.barbarianEnabled && !profile.farmEnabled) {
            updateStep("Chưa bật chế độ tự động nào")
            delay(3000L)
            continue
          }

          if (profile.fogEnabled && isActive) {
            runFogExplorationCycle(profile)
          }
          if (profile.barbarianEnabled && isActive) {
            runBarbarianCycle(profile)
          }
          if (profile.farmEnabled && isActive) {
            runFarmCycle(profile)
          }

          val intervalMs = (profile.fogLoopIntervalSec.coerceIn(3, 120)) * 1000L
          updateStep("Chờ chu kỳ kế tiếp (${profile.fogLoopIntervalSec}s)")
          delay(intervalMs)
        }
      }
  }

  private suspend fun runFogExplorationCycle(profile: AutomationProfileEntity) {
    updateStep("Dò sương: Chọn trại trinh sát (${profile.scoutCampX}, ${profile.scoutCampY})")
    performTapOrLog("FOG", "Trại trinh sát", profile.scoutCampX, profile.scoutCampY)
    delay(1200L)

    // Step 2: Kính lúp hình ảnh
    executeTemplateOrFallback(
      module = "FOG",
      stepName = "Kính lúp hình ảnh",
      imagePath = profile.magnifierImagePath,
      fallbackX = profile.magnifierX,
      fallbackY = profile.magnifierY,
      threshold = profile.fogMatchThreshold,
    )
    delay(1100L)

    // Step 3: Sương hình ảnh
    executeTemplateOrFallback(
      module = "FOG",
      stepName = "Sương hình ảnh",
      imagePath = profile.fogImagePath,
      fallbackX = profile.fogX,
      fallbackY = profile.fogY,
      threshold = profile.fogMatchThreshold,
    )
    delay(1100L)

    // Step 4: Gửi sương hình ảnh
    executeTemplateOrFallback(
      module = "FOG",
      stepName = "Gửi sương hình ảnh (${profile.scoutQueues} trinh sát)",
      imagePath = profile.sendScoutImagePath,
      fallbackX = profile.sendScoutX,
      fallbackY = profile.sendScoutY,
      threshold = profile.fogMatchThreshold,
    )
    delay(1100L)

    // Step 5: Về thành phố
    if (profile.autoReturnCityAfterFog) {
      executeTemplateOrFallback(
        module = "FOG",
        stepName = "Về thành phố",
        imagePath = profile.returnCityImagePath,
        fallbackX = profile.returnCityX,
        fallbackY = profile.returnCityY,
        threshold = profile.fogMatchThreshold,
      )
      delay(1000L)
    }
  }

  private suspend fun runBarbarianCycle(profile: AutomationProfileEntity) {
    val levelDesc = "Cấp ${profile.barbLevelFrom}-${profile.barbLevelTo}"
    if (profile.autoSearchBarbarian) {
      updateStep("Đánh man: Tự tìm man ($levelDesc)")
      performTapOrLog("BARBARIAN", "Tìm man $levelDesc", profile.barbSearchBtnX, profile.barbSearchBtnY)
      delay(1200L)

      val path = profile.barbTargetImagePath
      if (!path.isNullOrBlank()) {
        executeTemplateOrFallback(
          module = "BARBARIAN",
          stepName = "Nhận diện mục tiêu Man ($levelDesc)",
          imagePath = path,
          fallbackX = captureWidth / 2,
          fallbackY = captureHeight / 2,
          threshold = 0.78f,
        )
        delay(900L)
      }
    }

    if (profile.autoDispatchBarbarian) {
      updateStep("Đánh man: Gửi ${profile.barbMarchQueues} đạo (${profile.barbTroopCount} quân)")
      performTapOrLog("BARBARIAN", "Tấn công Man", profile.barbAttackBtnX, profile.barbAttackBtnY)
      delay(1000L)
      performTapOrLog(
        "BARBARIAN",
        "Gửi quân Preset #${profile.barbSquadPreset} (${profile.barbTroopCount} quân)",
        profile.barbMarchBtnX,
        profile.barbMarchBtnY,
      )
      delay(1000L)
    }
  }

  private suspend fun runFarmCycle(profile: AutomationProfileEntity) {
    val resources = profile.farmResourceTypes.ifBlank { "FOOD,WOOD" }
    updateStep("Tự động farm: Tìm mỏ ($resources Lv.${profile.farmResourceLevelFrom}-${profile.farmResourceLevelTo})")
    performTapOrLog("FARM", "Tìm mỏ $resources", profile.farmSearchBtnX, profile.farmSearchBtnY)
    delay(1200L)

    if (profile.farmAutoDispatch) {
      performTapOrLog("FARM", "Chọn mỏ & Thu thập", profile.farmGatherBtnX, profile.farmGatherBtnY)
      delay(1000L)
      performTapOrLog(
        "FARM",
        "Gửi ${profile.farmMarchQueues} đạo ${profile.farmTroopType} (${profile.farmTroopCount} quân)",
        profile.farmMarchBtnX,
        profile.farmMarchBtnY,
      )
      delay(1000L)
    }
  }

  private suspend fun executeTemplateOrFallback(
    module: String,
    stepName: String,
    imagePath: String?,
    fallbackX: Int,
    fallbackY: Int,
    threshold: Float,
  ) {
    updateStep("$module: Quét $stepName")
    val frame = acquireLatestBitmap()
    if (frame != null && !imagePath.isNullOrBlank()) {
      try {
        val match = TemplateMatcher.matchFromFile(frame, imagePath, threshold)
        if (match != null && match.found) {
          val pct = (match.confidence * 100).toInt()
          AutomationRuntimeState.update {
            it.copy(
              lastMatchedX = match.centerX,
              lastMatchedY = match.centerY,
              lastMatchConfidence = match.confidence,
            )
          }
          performTapOrLog(
            module,
            "$stepName khớp mẫu $pct% tại (${match.centerX}, ${match.centerY})",
            match.centerX,
            match.centerY,
          )
          return
        } else {
          val pct = ((match?.confidence ?: 0f) * 100).toInt()
          repository.addLog(
            module,
            "$stepName chưa khớp ngưỡng ($pct%), dùng tọa độ dự phòng ($fallbackX, $fallbackY)",
            isSuccess = true,
          )
        }
      } finally {
        frame.recycle()
      }
    } else {
      frame?.recycle()
    }
    performTapOrLog(module, "$stepName tại tọa độ ($fallbackX, $fallbackY)", fallbackX, fallbackY)
  }

  private suspend fun performTapOrLog(module: String, label: String, x: Int, y: Int) {
    val service = GameAutoAccessibilityService.instance
    if (service != null) {
      val tapped = service.tapAt(x.toFloat(), y.toFloat())
      repository.addLog(
        module,
        if (tapped) "Đã chạm: $label ($x, $y)" else "Không thể chạm: $label ($x, $y)",
        isSuccess = tapped,
      )
    } else {
      repository.addLog(
        module,
        "Đã quét bước '$label' ($x, $y) — bật Trợ năng để chạm tự động",
        isSuccess = false,
      )
    }
  }

  private fun acquireLatestBitmap(): Bitmap? {
    val reader = imageReader ?: return null
    val image = reader.acquireLatestImage() ?: return null
    return try {
      val plane = image.planes.firstOrNull() ?: return null
      val buffer = plane.buffer
      val pixelStride = plane.pixelStride
      val rowStride = plane.rowStride
      val rowPadding = rowStride - pixelStride * captureWidth
      val paddedBitmap =
        Bitmap.createBitmap(
          captureWidth + rowPadding / pixelStride,
          captureHeight,
          Bitmap.Config.ARGB_8888,
        )
      paddedBitmap.copyPixelsFromBuffer(buffer)
      if (rowPadding == 0) {
        paddedBitmap
      } else {
        val cropped = Bitmap.createBitmap(paddedBitmap, 0, 0, captureWidth, captureHeight)
        paddedBitmap.recycle()
        cropped
      }
    } catch (_: Throwable) {
      null
    } finally {
      image.close()
    }
  }

  private fun updateStep(label: String) {
    AutomationRuntimeState.update { it.copy(currentStepLabel = label) }
    val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    nm.notify(NOTIFICATION_ID, buildNotification(label))
  }

  private fun resolveScreenMetrics() {
    val wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
      val bounds = wm.currentWindowMetrics.bounds
      captureWidth = bounds.width().coerceAtLeast(360)
      captureHeight = bounds.height().coerceAtLeast(640)
      captureDpi = resources.displayMetrics.densityDpi
    } else {
      val metrics = DisplayMetrics()
      @Suppress("DEPRECATION") wm.defaultDisplay.getRealMetrics(metrics)
      captureWidth = metrics.widthPixels.coerceAtLeast(360)
      captureHeight = metrics.heightPixels.coerceAtLeast(640)
      captureDpi = metrics.densityDpi
    }
    AutomationRuntimeState.update {
      it.copy(screenWidth = captureWidth, screenHeight = captureHeight)
    }
  }

  private fun createNotificationChannel() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val channel =
        NotificationChannel(
          CHANNEL_ID,
          getString(R.string.notification_channel_name),
          NotificationManager.IMPORTANCE_LOW,
        )
      val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
      nm.createNotificationChannel(channel)
    }
  }

  private fun buildNotification(statusText: String): Notification {
    val openAppIntent =
      PendingIntent.getActivity(
        this,
        0,
        Intent(this, MainActivity::class.java),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
      )
    val stopIntent =
      PendingIntent.getService(
        this,
        1,
        Intent(this, ScreenScannerService::class.java).apply { action = ACTION_STOP },
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
      )
    return NotificationCompat.Builder(this, CHANNEL_ID)
      .setSmallIcon(R.mipmap.ic_launcher)
      .setContentTitle(getString(R.string.notification_scanning_title))
      .setContentText(statusText)
      .setContentIntent(openAppIntent)
      .addAction(0, getString(R.string.notification_action_stop), stopIntent)
      .setOngoing(true)
      .build()
  }

  private fun stopScanningAndSelf(reason: String) {
    scanJob?.cancel()
    cleanupProjection()
    AutomationRuntimeState.update {
      it.copy(
        isScanning = false,
        mediaProjectionActive = false,
        currentStepLabel = reason,
      )
    }
    stopForeground(STOP_FOREGROUND_REMOVE)
    stopSelf()
  }

  private fun cleanupProjection() {
    virtualDisplay?.release()
    virtualDisplay = null
    imageReader?.close()
    imageReader = null
    mediaProjection?.unregisterCallback(projectionCallback)
    mediaProjection?.stop()
    mediaProjection = null
  }

  override fun onDestroy() {
    scanJob?.cancel()
    cleanupProjection()
    serviceScope.cancel()
    AutomationRuntimeState.update {
      it.copy(isScanning = false, mediaProjectionActive = false)
    }
    super.onDestroy()
  }

  override fun onBind(intent: Intent?): IBinder? = null

  companion object {
    const val CHANNEL_ID = "autoquest_scanner_channel"
    const val NOTIFICATION_ID = 4102
    const val ACTION_START = "com.example.action.START_SCAN"
    const val ACTION_STOP = "com.example.action.STOP_SCAN"
    const val EXTRA_RESULT_CODE = "extra_result_code"
    const val EXTRA_RESULT_DATA = "extra_result_data"

    fun start(context: Context, resultCode: Int, data: Intent) {
      val intent =
        Intent(context, ScreenScannerService::class.java).apply {
          action = ACTION_START
          putExtra(EXTRA_RESULT_CODE, resultCode)
          putExtra(EXTRA_RESULT_DATA, data)
        }
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        context.startForegroundService(intent)
      } else {
        context.startService(intent)
      }
    }

    fun stop(context: Context) {
      val intent =
        Intent(context, ScreenScannerService::class.java).apply { action = ACTION_STOP }
      context.startService(intent)
    }
  }
}
