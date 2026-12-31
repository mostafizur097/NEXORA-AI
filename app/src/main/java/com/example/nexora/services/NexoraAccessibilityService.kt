package com.example.nexora.services

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object AccessibilityState {
    private val _isRunning = MutableStateFlow(false)
    val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

    private val _activePackage = MutableStateFlow<String?>(null)
    val activePackage: StateFlow<String?> = _activePackage.asStateFlow()

    fun updateRunning(running: Boolean) {
        _isRunning.value = running
        if (!running) _activePackage.value = null
    }

    fun updateActivePackage(pkg: String?) {
        _activePackage.value = pkg
    }
}

class NexoraAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        AccessibilityState.updateRunning(true)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            val pkg = event.packageName?.toString()
            if (!pkg.isNullOrBlank()) {
                AccessibilityState.updateActivePackage(pkg)
            }
        }
    }

    override fun onInterrupt() {
        AccessibilityState.updateActivePackage(null)
    }

    override fun onDestroy() {
        AccessibilityState.updateRunning(false)
        super.onDestroy()
    }
}
