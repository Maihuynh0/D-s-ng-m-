package com.example.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Path
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import com.example.engine.AutomationRuntimeState
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine

class GameAutoAccessibilityService : AccessibilityService() {

  override fun onServiceConnected() {
    super.onServiceConnected()
    instance = this
    AutomationRuntimeState.update { it.copy(accessibilityConnected = true) }
  }

  override fun onAccessibilityEvent(event: AccessibilityEvent?) {
    // Reactive window events are monitored only while active scan runs.
  }

  override fun onInterrupt() {
    AutomationRuntimeState.update { it.copy(accessibilityConnected = false) }
  }

  override fun onUnbind(intent: Intent?): Boolean {
    instance = null
    AutomationRuntimeState.update { it.copy(accessibilityConnected = false) }
    return super.onUnbind(intent)
  }

  override fun onDestroy() {
    instance = null
    AutomationRuntimeState.update { it.copy(accessibilityConnected = false) }
    super.onDestroy()
  }

  suspend fun tapAt(x: Float, y: Float, durationMs: Long = 65L): Boolean {
    val safeX = x.coerceAtLeast(1f)
    val safeY = y.coerceAtLeast(1f)
    val path = Path().apply { moveTo(safeX, safeY) }
    val stroke = GestureDescription.StrokeDescription(path, 0L, durationMs)
    val gesture = GestureDescription.Builder().addStroke(stroke).build()

    return suspendCancellableCoroutine { continuation ->
      val dispatched =
        dispatchGesture(
          gesture,
          object : GestureResultCallback() {
            override fun onCompleted(gestureDescription: GestureDescription?) {
              if (continuation.isActive) continuation.resume(true)
            }

            override fun onCancelled(gestureDescription: GestureDescription?) {
              if (continuation.isActive) continuation.resume(false)
            }
          },
          null,
        )
      if (!dispatched && continuation.isActive) {
        continuation.resume(false)
      }
    }
  }

  companion object {
    @Volatile
    var instance: GameAutoAccessibilityService? = null
      private set

    fun isServiceEnabled(context: Context): Boolean {
      if (instance != null) return true
      val expectedComponent =
        ComponentName(context, GameAutoAccessibilityService::class.java).flattenToString()
      val enabledServices =
        Settings.Secure.getString(
          context.contentResolver,
          Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
        ) ?: return false
      return enabledServices.split(':').any { it.equals(expectedComponent, ignoreCase = true) }
    }
  }
}
