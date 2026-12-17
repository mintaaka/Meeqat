package com.ken.meeqat.data.tasbih

import android.content.Context
import androidx.datastore.preferences.core.edit
import com.ken.meeqat.data.preferences.DataStoreUserPreferencesRepository.Keys
import com.ken.meeqat.data.preferences.meeqatDataStore
import com.ken.meeqat.widget.MeeqatWidgetUpdater
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json

data class TasbihStoreState(
    val items: List<TasbihPreset>,
    val activeId: Long
)

class TasbihRepository(
    private val context: Context
) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }
    private val mutex = Mutex()

    // The same DataStore also holds app settings, so drop re-emissions where the tasbih data did not change.
    val tasbihStateFlow: Flow<TasbihStoreState> = context.meeqatDataStore.data.map { prefs ->
        val raw = prefs[Keys.TASBIH_LIST_JSON]
        val items = decodeOrDefault(raw)
        val activeId = prefs[Keys.TASBIH_ACTIVE_ID] ?: items.firstOrNull()?.id ?: 0L
        TasbihStoreState(items = items, activeId = activeId)
    }.distinctUntilChanged()

    suspend fun ensureBuiltInDhikrPresets() {
        mutex.withLock {
            context.meeqatDataStore.edit { prefs ->
                val raw = prefs[Keys.TASBIH_LIST_JSON]
                val builtins = defaultPresets()
                if (!raw.isNullOrBlank()) {
                    val existing = decodeOrDefault(raw).toMutableList()
                    val existingIds = existing.map { it.id }.toSet()
                    var changed = false
                    builtins.forEach { builtin ->
                        if (builtin.id !in existingIds && !prefs.contains(Keys.DHIKR_BUILTIN_SEEDED)) {
                            existing.add(builtin)
                            changed = true
                        }
                    }
                    if (!prefs.contains(Keys.DHIKR_MULTIPART_V2_SEEDED)) {
                        listOf(2L, 3L).forEach { targetId ->
                            val builtin = builtins.firstOrNull { it.id == targetId } ?: return@forEach
                            val idx = existing.indexOfFirst { it.id == targetId }
                            if (idx >= 0) {
                                val old = existing[idx]
                                val mergedPhases = builtin.phases.mapIndexed { pIdx, defaultPhase ->
                                    val prevTarget = old.phases.getOrNull(pIdx)?.targetCount
                                    if (pIdx == 0 && old.phases.size == builtin.phases.size && prevTarget != null) {
                                        defaultPhase.copy(targetCount = prevTarget)
                                    } else {
                                        defaultPhase
                                    }
                                }
                                existing[idx] = old.copy(
                                    name = builtin.name,
                                    phases = mergedPhases,
                                    currentPhaseIndex = old.currentPhaseIndex.coerceIn(0, mergedPhases.lastIndex)
                                )
                                changed = true
                            } else {
                                existing.add(builtin)
                                changed = true
                            }
                        }
                    }
                    if (changed) {
                        prefs[Keys.TASBIH_LIST_JSON] = encode(existing)
                    }
                }
                prefs[Keys.DHIKR_BUILTIN_SEEDED] = true
                prefs[Keys.DHIKR_MULTIPART_V2_SEEDED] = true
            }
        }
    }

    suspend fun selectTasbih(id: Long) {
        context.meeqatDataStore.edit { it[Keys.TASBIH_ACTIVE_ID] = id }
        MeeqatWidgetUpdater.updateTasbihWidget(context)
    }

    suspend fun selectPhase(tasbihId: Long, phaseIndex: Int) {
        mutex.withLock {
            context.meeqatDataStore.edit { prefs ->
                val list = decodeOrDefault(prefs[Keys.TASBIH_LIST_JSON]).toMutableList()
                val idx = list.indexOfFirst { it.id == tasbihId }
                if (idx >= 0) {
                    val preset = list[idx]
                    val bounded = phaseIndex.coerceIn(0, (preset.phases.size - 1).coerceAtLeast(0))
                    if (preset.currentPhaseIndex != bounded) {
                        list[idx] = preset.copy(
                            currentPhaseIndex = bounded,
                            currentPhaseCount = 0
                        )
                        prefs[Keys.TASBIH_LIST_JSON] = encode(list)
                    }
                }
            }
        }
        MeeqatWidgetUpdater.updateTasbihWidget(context)
    }

    suspend fun incrementBeads(tasbihId: Long, steps: Int = 1): TasbihStepOutcome? =
        mutex.withLock {
            var result: TasbihStepOutcome? = null
            context.meeqatDataStore.edit { prefs ->
                val list = decodeOrDefault(prefs[Keys.TASBIH_LIST_JSON]).toMutableList()
                val idx = list.indexOfFirst { it.id == tasbihId }
                if (idx >= 0) {
                    val outcome = TasbihCounterEngine.advance(list[idx], steps)
                    list[idx] = outcome.updated
                    prefs[Keys.TASBIH_LIST_JSON] = encode(list)
                    result = outcome
                }
            }
            if (result != null) {
                MeeqatWidgetUpdater.updateTasbihWidget(context)
            }
            result
        }

    suspend fun resetCurrentCycle(tasbihId: Long) {
        mutex.withLock {
            context.meeqatDataStore.edit { prefs ->
                val list = decodeOrDefault(prefs[Keys.TASBIH_LIST_JSON]).toMutableList()
                val idx = list.indexOfFirst { it.id == tasbihId }
                if (idx >= 0) {
                    list[idx] = list[idx].copy(currentPhaseIndex = 0, currentPhaseCount = 0)
                    prefs[Keys.TASBIH_LIST_JSON] = encode(list)
                }
            }
        }
        MeeqatWidgetUpdater.updateTasbihWidget(context)
    }

    suspend fun createTasbih(name: String, phases: List<TasbihPhase>): Long = mutex.withLock {
        var newId = 1L
        context.meeqatDataStore.edit { prefs ->
            val list = decodeOrDefault(prefs[Keys.TASBIH_LIST_JSON]).toMutableList()
            newId = (list.maxOfOrNull { it.id } ?: 0L) + 1L
            list.add(
                TasbihPreset(
                    id = newId,
                    name = name.trim().ifEmpty { "Custom Tasbih" },
                    phases = phases,
                    isDefault = false
                )
            )
            prefs[Keys.TASBIH_LIST_JSON] = encode(list)
            prefs[Keys.TASBIH_ACTIVE_ID] = newId
        }
        MeeqatWidgetUpdater.updateTasbihWidget(context)
        newId
    }

    suspend fun updateTasbih(tasbihId: Long, name: String, phases: List<TasbihPhase>) {
        mutex.withLock {
            context.meeqatDataStore.edit { prefs ->
                val list = decodeOrDefault(prefs[Keys.TASBIH_LIST_JSON]).toMutableList()
                val idx = list.indexOfFirst { it.id == tasbihId }
                if (idx >= 0) {
                    val existing = list[idx]
                    list[idx] = existing.copy(
                        name = name.trim().ifEmpty { existing.name },
                        phases = phases,
                        currentPhaseIndex = 0,
                        currentPhaseCount = 0
                    )
                    prefs[Keys.TASBIH_LIST_JSON] = encode(list)
                }
            }
        }
        MeeqatWidgetUpdater.updateTasbihWidget(context)
    }

    suspend fun deleteTasbih(tasbihId: Long) {
        mutex.withLock {
            context.meeqatDataStore.edit { prefs ->
                val list = decodeOrDefault(prefs[Keys.TASBIH_LIST_JSON]).toMutableList()
                list.removeAll { it.id == tasbihId }
                val finalList = if (list.isEmpty()) defaultPresets() else list
                prefs[Keys.TASBIH_LIST_JSON] = encode(finalList)
                if (prefs[Keys.TASBIH_ACTIVE_ID] == tasbihId) {
                    prefs[Keys.TASBIH_ACTIVE_ID] = finalList.first().id
                }
            }
        }
        MeeqatWidgetUpdater.updateTasbihWidget(context)
    }

    private fun decodeOrDefault(raw: String?): List<TasbihPreset> {
        if (raw.isNullOrBlank()) return defaultPresets()
        return runCatching {
            json.decodeFromString<TasbihListPayload>(raw).items
        }.getOrNull()?.takeIf { it.isNotEmpty() } ?: defaultPresets()
    }

    private fun encode(items: List<TasbihPreset>): String =
        json.encodeToString(TasbihListPayload(items))

    companion object {
        fun defaultPresets(): List<TasbihPreset> = listOf(
            TasbihPreset(
                id = 1L,
                name = "Tasbih-e-Fatima",
                isDefault = true,
                phases = listOf(
                    TasbihPhase("سُبْحَانَ اللّٰهِ", "SubhanAllah", targetCount = 33),
                    TasbihPhase("الْحَمْدُ لِلّٰهِ", "Alhamdulillah", targetCount = 33),
                    TasbihPhase("اللّٰهُ أَكْبَرُ", "Allahu Akbar", targetCount = 34)
                )
            ),
            TasbihPreset(
                id = 2L,
                name = "Asalat un Nabi (Durood)",
                isDefault = true,
                phases = listOf(
                    TasbihPhase(
                        arabicText = "اللَّهُمَّ صَلِّ عَلَىٰ مُحَمَّدٍ وَعَلَىٰ آلِ مُحَمَّدٍ كَمَا صَلَّيْتَ عَلَىٰ إِبْرَاهِيمَ وَعَلَىٰ آلِ إِبْرَاهِيمَ إِنَّكَ حَمِيدٌ مَجِيدٌ",
                        transliteration = "Allahumma salli 'ala Muhammadin wa 'ala ali Muhammadin kama sallayta 'ala Ibrahima wa 'ala ali Ibrahima innaka Hamidun Majid",
                        englishMeaning = "O Allah, send grace upon Muhammad and upon the family of Muhammad, as You sent grace upon Ibrahim and upon the family of Ibrahim; indeed You are Praiseworthy, Glorious.",
                        urduTranslation = "اے اللہ! رحمت نازل فرما محمد (ﷺ) پر اور محمد (ﷺ) کی آل پر، جس طرح تو نے رحمت نازل فرمائی ابراہیم (علیہ السلام) پر اور ابراہیم (علیہ السلام) کی آل پر، بے شک تو بڑی تعریف والا، بڑی بزرگی والا ہے۔",
                        targetCount = 100
                    ),
                    TasbihPhase(
                        arabicText = "اللَّهُمَّ بَارِكْ عَلَىٰ مُحَمَّدٍ وَعَلَىٰ آلِ مُحَمَّدٍ كَمَا بَارَكْتَ عَلَىٰ إِبْرَاهِيمَ وَعَلَىٰ آلِ إِبْرَاهِيمَ إِنَّكَ حَمِيدٌ مَجِيدٌ",
                        transliteration = "Allahumma barik 'ala Muhammadin wa 'ala ali Muhammadin kama barakta 'ala Ibrahima wa 'ala ali Ibrahima innaka Hamidun Majid",
                        englishMeaning = "O Allah, bless Muhammad and the family of Muhammad, as You blessed Ibrahim and the family of Ibrahim; indeed You are Praiseworthy, Glorious.",
                        urduTranslation = "اے اللہ! برکت نازل فرما محمد (ﷺ) پر اور محمد (ﷺ) کی آل پر، جس طرح تو نے برکت نازل فرمائی ابراہیم (علیہ السلام) پر اور ابراہیم (علیہ السلام) کی آل پر، بے شک تو بڑی تعریف والا، بڑی بزرگی والا ہے۔",
                        targetCount = 100
                    )
                )
            ),
            TasbihPreset(
                id = 3L,
                name = "Al Istighfar",
                isDefault = true,
                phases = listOf(
                    TasbihPhase(
                        arabicText = "أَسْتَغْفِرُ اللَّهَ",
                        transliteration = "Astaghfirullah",
                        englishMeaning = "I seek forgiveness from Allah.",
                        urduTranslation = "میں اللہ سے مغفرت (بخشش) طلب کرتا ہوں۔",
                        targetCount = 100
                    ),
                    TasbihPhase(
                        arabicText = "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ",
                        transliteration = "Subhan Allahi wa bihamdihi",
                        englishMeaning = "Glory and praise be to Allah.",
                        urduTranslation = "پاک ہے اللہ اور اسی کی تعریف کے ساتھ (پاکی بیان کرتا ہوں)۔",
                        targetCount = 100
                    )
                )
            )
        )
    }
}
