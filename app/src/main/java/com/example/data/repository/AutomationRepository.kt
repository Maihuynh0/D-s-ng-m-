package com.example.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.example.data.local.AutomationDao
import com.example.data.model.AutomationProfileEntity
import com.example.data.model.ExecutionLogEntity
import com.example.data.model.TemplateSlot
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class AutomationRepository(
  private val context: Context,
  private val dao: AutomationDao,
) {
  val profileFlow: Flow<AutomationProfileEntity> =
    dao.observeProfile().map { it ?: AutomationProfileEntity() }

  val logsFlow: Flow<List<ExecutionLogEntity>> = dao.observeLogs()

  suspend fun getProfileOrDefault(): AutomationProfileEntity =
    dao.getProfileOnce() ?: AutomationProfileEntity().also { dao.upsertProfile(it) }

  suspend fun saveProfile(profile: AutomationProfileEntity) {
    dao.upsertProfile(profile.copy(updatedAt = System.currentTimeMillis()))
  }

  suspend fun addLog(module: String, message: String, isSuccess: Boolean = true) {
    dao.insertLog(
      ExecutionLogEntity(
        module = module,
        message = message,
        isSuccess = isSuccess,
      )
    )
  }

  suspend fun clearLogs() {
    dao.clearLogs()
  }

  suspend fun saveTemplateImageFromUri(uri: Uri, slot: TemplateSlot): String? =
    withContext(Dispatchers.IO) {
      runCatching {
          val dir = File(context.filesDir, "templates").apply { mkdirs() }
          // Remove old template files for this slot
          dir.listFiles()?.filter { it.name.startsWith("${slot.key}_") }?.forEach { it.delete() }

          val rawBitmap =
            context.contentResolver.openInputStream(uri)?.use { stream ->
              BitmapFactory.decodeStream(stream)
            } ?: return@withContext null

          val scaled = scaleBitmapDown(rawBitmap, maxDim = 256)
          val outFile = File(dir, "${slot.key}_${System.currentTimeMillis()}.png")
          FileOutputStream(outFile).use { fos ->
            scaled.compress(Bitmap.CompressFormat.PNG, 100, fos)
          }
          if (scaled != rawBitmap) rawBitmap.recycle()
          scaled.recycle()
          outFile.absolutePath
        }
        .getOrNull()
    }

  suspend fun savePreviewScreenshotFromUri(uri: Uri): String? =
    withContext(Dispatchers.IO) {
      runCatching {
          val dir = File(context.filesDir, "previews").apply { mkdirs() }
          dir.listFiles()?.forEach { it.delete() }
          val rawBitmap =
            context.contentResolver.openInputStream(uri)?.use { stream ->
              BitmapFactory.decodeStream(stream)
            } ?: return@withContext null
          val outFile = File(dir, "screenshot_preview_${System.currentTimeMillis()}.png")
          FileOutputStream(outFile).use { fos ->
            rawBitmap.compress(Bitmap.CompressFormat.PNG, 95, fos)
          }
          rawBitmap.recycle()
          outFile.absolutePath
        }
        .getOrNull()
    }

  private fun scaleBitmapDown(bitmap: Bitmap, maxDim: Int): Bitmap {
    val w = bitmap.width
    val h = bitmap.height
    if (w <= maxDim && h <= maxDim) return bitmap
    val ratio = maxDim.toFloat() / maxOf(w, h).toFloat()
    val newW = (w * ratio).toInt().coerceAtLeast(1)
    val newH = (h * ratio).toInt().coerceAtLeast(1)
    return Bitmap.createScaledBitmap(bitmap, newW, newH, true)
  }
}
