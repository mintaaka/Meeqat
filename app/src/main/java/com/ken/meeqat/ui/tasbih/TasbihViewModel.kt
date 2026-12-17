package com.ken.meeqat.ui.tasbih

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ken.meeqat.data.preferences.UserPreferencesRepository
import com.ken.meeqat.data.tasbih.TasbihPhase
import com.ken.meeqat.data.tasbih.TasbihPreset
import com.ken.meeqat.data.tasbih.TasbihRepository
import com.ken.meeqat.data.tasbih.TasbihStepOutcome
import com.ken.meeqat.domain.model.TasbihBeadStyle
import com.ken.meeqat.domain.model.UserPreferences
import com.ken.meeqat.domain.model.VibrationStrength
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface TasbihFeedbackEvent {
    data object BeadTick : TasbihFeedbackEvent
    /** The last (33rd) bead of the tasbih, with no target reached: the beads go round again. */
    data object RoundCompleted : TasbihFeedbackEvent
    data object PhaseAdvanced : TasbihFeedbackEvent
    data object CycleCompleted : TasbihFeedbackEvent
}

data class TasbihUiState(
    val tasbihs: List<TasbihPreset> = emptyList(),
    val activeTasbih: TasbihPreset? = null,
    val preferences: UserPreferences = UserPreferences()
)

class TasbihViewModel(
    private val tasbihRepository: TasbihRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val volumeBus: TasbihVolumeBus
) : ViewModel() {

    private val _feedbackEvents = MutableSharedFlow<TasbihFeedbackEvent>(extraBufferCapacity = 32)
    val feedbackEvents: SharedFlow<TasbihFeedbackEvent> = _feedbackEvents.asSharedFlow()

    private val _beadForwardAnimations = MutableSharedFlow<Unit>(extraBufferCapacity = 32)
    val beadForwardAnimations: SharedFlow<Unit> = _beadForwardAnimations.asSharedFlow()

    val uiState: StateFlow<TasbihUiState> = combine(
        tasbihRepository.tasbihStateFlow,
        preferencesRepository.preferencesFlow
    ) { store, prefs ->
        val active = store.items.firstOrNull { it.id == store.activeId } ?: store.items.firstOrNull()
        TasbihUiState(
            tasbihs = store.items,
            activeTasbih = active,
            preferences = prefs
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = TasbihUiState()
    )

    init {
        viewModelScope.launch {
            tasbihRepository.ensureBuiltInDhikrPresets()
        }
        viewModelScope.launch {
            volumeBus.volumeForwardEvents.collect {
                if (uiState.value.preferences.volumeButtonCounting) {
                    _beadForwardAnimations.tryEmit(Unit)
                    countSteps(1)
                }
            }
        }
    }

    fun setVolumeButtonCounting(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setVolumeButtonCounting(enabled)
        }
    }

    fun setTasbihBeadStyle(style: TasbihBeadStyle) {
        viewModelScope.launch {
            preferencesRepository.setTasbihBeadStyle(style)
        }
    }

    /**
     * Vibration on each bead. Turning it on also turns the app's vibration back on if it was
     * off, since the bead pulse uses its strength.
     */
    fun setTasbihVibrationEnabled(enabled: Boolean) {
        viewModelScope.launch {
            if (enabled && !uiState.value.preferences.hapticsEnabled) {
                preferencesRepository.setVibrationStrength(VibrationStrength.MEDIUM)
            }
            preferencesRepository.setTasbihVibrationEnabled(enabled)
        }
    }

    fun setVibrationStrength(strength: VibrationStrength) {
        viewModelScope.launch {
            preferencesRepository.setVibrationStrength(strength)
        }
    }

    fun setTasbihTabVisible(visible: Boolean) {
        volumeBus.setTasbihTabVisible(visible)
    }

    fun selectTasbih(id: Long) {
        viewModelScope.launch {
            tasbihRepository.selectTasbih(id)
        }
    }

    fun selectPhaseIndex(phaseIndex: Int) {
        val activeId = uiState.value.activeTasbih?.id ?: return
        viewModelScope.launch {
            tasbihRepository.selectPhase(activeId, phaseIndex)
        }
    }

    fun countSteps(steps: Int) {
        val activeId = uiState.value.activeTasbih?.id ?: return
        if (steps <= 0) return
        viewModelScope.launch {
            val outcome: TasbihStepOutcome = tasbihRepository.incrementBeads(activeId, steps) ?: return@launch
            val countNow = outcome.updated.currentPhaseCount
            when {
                outcome.cycleCompleted -> _feedbackEvents.tryEmit(TasbihFeedbackEvent.CycleCompleted)
                outcome.phaseCompleted -> _feedbackEvents.tryEmit(TasbihFeedbackEvent.PhaseAdvanced)
                countNow > 0 && countNow % BEADS_PER_ROUND == 0 ->
                    _feedbackEvents.tryEmit(TasbihFeedbackEvent.RoundCompleted)
                else -> _feedbackEvents.tryEmit(TasbihFeedbackEvent.BeadTick)
            }
        }
    }

    /** Tap-to-count: animates the bead string forward and adds one, same as a volume-key press. */
    fun countByTap() {
        if (uiState.value.activeTasbih == null) return
        _beadForwardAnimations.tryEmit(Unit)
        countSteps(1)
    }

    fun resetCycle() {
        val activeId = uiState.value.activeTasbih?.id ?: return
        viewModelScope.launch {
            tasbihRepository.resetCurrentCycle(activeId)
        }
    }

    fun createTasbih(name: String, phases: List<TasbihPhase>) {
        viewModelScope.launch {
            tasbihRepository.createTasbih(name, phases)
        }
    }

    fun updateTasbih(id: Long, name: String, phases: List<TasbihPhase>) {
        viewModelScope.launch {
            tasbihRepository.updateTasbih(id, name, phases)
        }
    }

    fun deleteTasbih(id: Long) {
        viewModelScope.launch {
            tasbihRepository.deleteTasbih(id)
        }
    }
}
