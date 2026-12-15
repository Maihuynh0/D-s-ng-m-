package com.example.engine

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class AutomationRuntimeSnapshot(
  val isScanning: Boolean = false,
  val accessibilityConnected: Boolean = false,
  val mediaProjectionActive: Boolean = false,
  val currentStepLabel: String = "Sẵn sàng",
  val lastMatchedX: Int? = null,
  val lastMatchedY: Int? = null,
  val lastMatchConfidence: Float? = null,
  val screenWidth: Int = 1080,
  val screenHeight: Int = 2400,
)

object AutomationRuntimeState {
  private val _state = MutableStateFlow(AutomationRuntimeSnapshot())
  val state: StateFlow<AutomationRuntimeSnapshot> = _state.asStateFlow()

  fun update(transform: (AutomationRuntimeSnapshot) -> AutomationRuntimeSnapshot) {
    _state.update(transform)
  }
}
