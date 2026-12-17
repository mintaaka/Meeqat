package com.ken.meeqat

import com.ken.meeqat.data.tasbih.TasbihCounterEngine
import com.ken.meeqat.data.tasbih.TasbihRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TasbihCounterEngineTest {

    @Test
    fun `durood preset has two parts in order with target 100 and authentic translations`() {
        val durood = TasbihRepository.defaultPresets().first { it.id == 2L }
        assertEquals(2, durood.phases.size)
        assertTrue(durood.phases[0].arabicText.contains("صَلِّ"))
        assertTrue(durood.phases[1].arabicText.contains("بَارِكْ"))
        assertEquals(100, durood.phases[1].targetCount)
        assertTrue(durood.phases.all { it.transliteration.isNotBlank() })
        assertTrue(durood.phases.all { it.englishMeaning.isNotBlank() })
        assertTrue(durood.phases.all { it.urduTranslation.isNotBlank() })
    }

    @Test
    fun `istighfar preset has two parts astaghfirullah and subhan allahi wa bihamdihi`() {
        val istighfar = TasbihRepository.defaultPresets().first { it.id == 3L }
        assertEquals(2, istighfar.phases.size)
        assertEquals("أَسْتَغْفِرُ اللَّهَ", istighfar.phases[0].arabicText)
        assertEquals("Astaghfirullah", istighfar.phases[0].transliteration)
        assertEquals("سُبْحَانَ اللَّهِ وَبِحَمْدِهِ", istighfar.phases[1].arabicText)
        assertEquals("Subhan Allahi wa bihamdihi", istighfar.phases[1].transliteration)
        assertTrue(istighfar.phases.all { (it.targetCount ?: 0) > 0 })
    }

    @Test
    fun `advancing durood completes part 1 into part 2 then completes full cycle at 100`() {
        val durood = TasbihRepository.defaultPresets().first { it.id == 2L }
        val targetPart1 = durood.phases[0].targetCount!!
        val afterPart1 = TasbihCounterEngine.advance(durood, steps = targetPart1)
        assertTrue(afterPart1.phaseCompleted)
        assertFalse(afterPart1.cycleCompleted)
        assertEquals(1, afterPart1.updated.currentPhaseIndex)
        assertEquals(0, afterPart1.updated.currentPhaseCount)

        val midPart2 = TasbihCounterEngine.advance(afterPart1.updated, steps = 50)
        assertFalse(midPart2.cycleCompleted)
        assertEquals(1, midPart2.updated.currentPhaseIndex)
        assertEquals(50, midPart2.updated.currentPhaseCount)

        val endCycle = TasbihCounterEngine.advance(midPart2.updated, steps = 50)
        assertTrue(endCycle.phaseCompleted)
        assertTrue(endCycle.cycleCompleted)
        assertEquals(0, endCycle.updated.currentPhaseIndex)
        assertEquals(0, endCycle.updated.currentPhaseCount)
        assertEquals((targetPart1 + 100).toLong(), endCycle.updated.lifetimeCount)
    }
}
