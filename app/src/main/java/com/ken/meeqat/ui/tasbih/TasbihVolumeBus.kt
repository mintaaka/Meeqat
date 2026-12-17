package com.ken.meeqat.ui.tasbih

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

class TasbihVolumeBus {
    private val _isTasbihTabVisible = MutableStateFlow(false)
    val isTasbihTabVisible: Boolean get() = _isTasbihTabVisible.value

    private val _volumeForwardEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 32)
    val volumeForwardEvents: SharedFlow<Unit> = _volumeForwardEvents.asSharedFlow()

    fun setTasbihTabVisible(visible: Boolean) {
        _isTasbihTabVisible.value = visible
    }

    fun emitVolumeUp() {
        _volumeForwardEvents.tryEmit(Unit)
    }
}
