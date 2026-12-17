package com.ken.meeqat.data.tasbih

import kotlinx.serialization.Serializable

@Serializable
data class TasbihPhase(
    val arabicText: String,
    val transliteration: String,
    val targetCount: Int? = null,
    val englishMeaning: String = "",
    val urduTranslation: String = ""
)

@Serializable
data class TasbihPreset(
    val id: Long,
    val name: String,
    val phases: List<TasbihPhase>,
    val currentPhaseIndex: Int = 0,
    val currentPhaseCount: Int = 0,
    val lifetimeCount: Long = 0L,
    val isDefault: Boolean = false
)

@Serializable
data class TasbihListPayload(
    val items: List<TasbihPreset>
)

data class TasbihStepOutcome(
    val updated: TasbihPreset,
    val phaseCompleted: Boolean,
    val cycleCompleted: Boolean
)

object TasbihCounterEngine {
    fun advance(preset: TasbihPreset, steps: Int = 1): TasbihStepOutcome {
        val phases = preset.phases
        if (phases.isEmpty() || steps <= 0) {
            return TasbihStepOutcome(preset, phaseCompleted = false, cycleCompleted = false)
        }

        var phaseIndex = preset.currentPhaseIndex.coerceIn(0, phases.lastIndex)
        var phaseCount = preset.currentPhaseCount.coerceAtLeast(0)
        var lifetime = preset.lifetimeCount.coerceAtLeast(0L)
        var anyPhaseCompleted = false
        var anyCycleCompleted = false

        repeat(steps) {
            lifetime += 1L
            phaseCount += 1
            val target = phases[phaseIndex].targetCount
            if (target != null && target > 0 && phaseCount >= target) {
                anyPhaseCompleted = true
                if (phaseIndex < phases.lastIndex) {
                    phaseIndex += 1
                    phaseCount = 0
                } else {
                    anyCycleCompleted = true
                    phaseIndex = 0
                    phaseCount = 0
                }
            }
        }

        return TasbihStepOutcome(
            updated = preset.copy(
                currentPhaseIndex = phaseIndex,
                currentPhaseCount = phaseCount,
                lifetimeCount = lifetime
            ),
            phaseCompleted = anyPhaseCompleted,
            cycleCompleted = anyCycleCompleted
        )
    }

    fun completedInCycle(preset: TasbihPreset): Int {
        if (preset.phases.isEmpty()) return 0
        val idx = preset.currentPhaseIndex.coerceIn(0, preset.phases.lastIndex)
        var sum = 0
        for (i in 0 until idx) {
            sum += preset.phases[i].targetCount ?: 0
        }
        return sum + preset.currentPhaseCount
    }

    fun totalCycleTarget(preset: TasbihPreset): Int? {
        if (preset.phases.isEmpty() || preset.phases.any { it.targetCount == null || it.targetCount <= 0 }) {
            return null
        }
        return preset.phases.sumOf { it.targetCount ?: 0 }
    }
}
