package com.ken.meeqat.data.prayer

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.datastore.preferences.core.edit
import com.ken.meeqat.data.preferences.DataStoreUserPreferencesRepository.Keys
import com.ken.meeqat.data.preferences.meeqatDataStore
import com.ken.meeqat.domain.model.CalculationMethodOption
import com.ken.meeqat.domain.model.PrayerType
import com.ken.meeqat.domain.model.TimetableDayEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

@Serializable
private data class AlAdhanApiResponse(
    val code: Int = 0,
    val data: AlAdhanDataBlock? = null
)

@Serializable
private data class AlAdhanDataBlock(
    val timings: AlAdhanTimingsBlock? = null
)

@Serializable
private data class AlAdhanTimingsBlock(
    val Fajr: String? = null,
    val Sunrise: String? = null,
    val Dhuhr: String? = null,
    val Asr: String? = null,
    val Sunset: String? = null,
    val Maghrib: String? = null,
    val Isha: String? = null
)

@Serializable
private data class PersistedAlAdhanEntry(
    val key: String,
    val fajr: String,
    val sunrise: String,
    val zuhr: String,
    val asr: String,
    val sunset: String,
    val maghrib: String,
    val isha: String
)

@Serializable
private data class PersistedAlAdhanCache(
    val entries: List<PersistedAlAdhanEntry> = emptyList()
)

interface AlAdhanApiDataSource {
    val cacheVersion: StateFlow<Int>
    fun getCachedDay(date: LocalDate, latitude: Double, longitude: Double, method: CalculationMethodOption): TimetableDayEntry?
    suspend fun fetchDayIfOnline(date: LocalDate, latitude: Double, longitude: Double, method: CalculationMethodOption): Boolean
}

class DefaultAlAdhanApiDataSource(
    context: Context,
    private val okHttpClient: OkHttpClient
) : AlAdhanApiDataSource {

    private val appContext = context.applicationContext
    private val memoryCache = ConcurrentHashMap<String, TimetableDayEntry>()
    private val inFlight = ConcurrentHashMap.newKeySet<String>()

    private val _cacheVersion = MutableStateFlow(0)
    override val cacheVersion: StateFlow<Int> = _cacheVersion.asStateFlow()

    @Volatile
    private var loadedFromStore = false

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val apiDateFormatter = DateTimeFormatter.ofPattern("dd-MM-yyyy", Locale.US)

    private fun cacheKey(
        date: LocalDate,
        latitude: Double,
        longitude: Double,
        method: CalculationMethodOption
    ): String {
        val latR = String.format(Locale.US, "%.3f", latitude)
        val lonR = String.format(Locale.US, "%.3f", longitude)
        return "${date}_${method.id}_${latR}_${lonR}"
    }

    override fun getCachedDay(
        date: LocalDate,
        latitude: Double,
        longitude: Double,
        method: CalculationMethodOption
    ): TimetableDayEntry? = memoryCache[cacheKey(date, latitude, longitude, method)]

    override suspend fun fetchDayIfOnline(
        date: LocalDate,
        latitude: Double,
        longitude: Double,
        method: CalculationMethodOption
    ): Boolean = withContext(Dispatchers.IO) {
        ensureLoadedFromDisk()
        val key = cacheKey(date, latitude, longitude, method)
        if (memoryCache.containsKey(key)) return@withContext false
        if (!isNetworkAvailable()) return@withContext false
        if (!inFlight.add(key)) return@withContext false

        try {
            val formattedDate = date.format(apiDateFormatter)
            val url = "${PrayerCalculationConfig.ALADHAN_API_BASE_URL}/$formattedDate" +
                "?latitude=${String.format(Locale.US, "%.5f", latitude)}" +
                "&longitude=${String.format(Locale.US, "%.5f", longitude)}" +
                "&method=${method.alAdhanMethodId}" +
                "&school=${method.alAdhanSchool}"

            val request = Request.Builder()
                .url(url)
                .header("Accept", "application/json")
                .header("User-Agent", "Meeqat/1.0 Android")
                .get()
                .build()

            val entry = okHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use null
                val raw = response.body?.string() ?: return@use null
                parseTimings(key, raw)
            } ?: return@withContext false

            memoryCache[key] = entry
            persistCacheEntry(key, entry)
            _cacheVersion.value += 1
            true
        } catch (_: Throwable) {
            false
        } finally {
            inFlight.remove(key)
        }
    }

    private fun parseTimings(key: String, rawJson: String): TimetableDayEntry? {
        val parsed = runCatching { json.decodeFromString<AlAdhanApiResponse>(rawJson) }.getOrNull()
            ?: return null
        val t = parsed.data?.timings ?: return null
        fun clean(raw: String?): String = raw?.substringBefore(" ")?.trim().orEmpty()

        val fajr = TimetableParser.parseTime(clean(t.Fajr), PrayerType.FAJR) ?: return null
        val sunrise = TimetableParser.parseTime(clean(t.Sunrise), PrayerType.SUNRISE) ?: return null
        val zuhr = TimetableParser.parseTime(clean(t.Dhuhr), PrayerType.ZUHR) ?: return null
        val asr = TimetableParser.parseTime(clean(t.Asr), PrayerType.ASR) ?: return null
        val sunset = TimetableParser.parseTime(clean(t.Sunset), PrayerType.SUNSET)
        val maghrib = TimetableParser.parseTime(clean(t.Maghrib), PrayerType.MAGHRIB) ?: return null
        val isha = TimetableParser.parseTime(clean(t.Isha), PrayerType.ISHA) ?: return null

        return TimetableDayEntry(
            dateKey = key,
            fajr = fajr,
            sunrise = sunrise,
            zawal = null,
            zuhr = zuhr,
            asr = asr,
            sunset = sunset,
            maghrib = maghrib,
            isha = isha
        )
    }

    private suspend fun ensureLoadedFromDisk() {
        if (loadedFromStore) return
        loadedFromStore = true
        runCatching {
            val raw = appContext.meeqatDataStore.data.first()[Keys.ALADHAN_CACHE_JSON] ?: return@runCatching
            val cached = json.decodeFromString<PersistedAlAdhanCache>(raw)
            var loadedAny = false
            cached.entries.forEach { item ->
                val fajr = TimetableParser.parseTime(item.fajr, PrayerType.FAJR) ?: return@forEach
                val sunrise = TimetableParser.parseTime(item.sunrise, PrayerType.SUNRISE) ?: return@forEach
                val zuhr = TimetableParser.parseTime(item.zuhr, PrayerType.ZUHR) ?: return@forEach
                val asr = TimetableParser.parseTime(item.asr, PrayerType.ASR) ?: return@forEach
                val sunset = TimetableParser.parseTime(item.sunset, PrayerType.SUNSET)
                val maghrib = TimetableParser.parseTime(item.maghrib, PrayerType.MAGHRIB) ?: return@forEach
                val isha = TimetableParser.parseTime(item.isha, PrayerType.ISHA) ?: return@forEach
                memoryCache[item.key] = TimetableDayEntry(
                    dateKey = item.key,
                    fajr = fajr,
                    sunrise = sunrise,
                    zawal = null,
                    zuhr = zuhr,
                    asr = asr,
                    sunset = sunset,
                    maghrib = maghrib,
                    isha = isha
                )
                loadedAny = true
            }
            if (loadedAny) {
                _cacheVersion.value += 1
            }
        }
    }

    private suspend fun persistCacheEntry(key: String, entry: TimetableDayEntry) {
        val fmt = DateTimeFormatter.ofPattern("HH:mm", Locale.US)
        appContext.meeqatDataStore.edit { prefs ->
            val currentList = prefs[Keys.ALADHAN_CACHE_JSON]?.let { raw ->
                runCatching { json.decodeFromString<PersistedAlAdhanCache>(raw).entries }.getOrNull()
            }?.toMutableList() ?: mutableListOf()

            currentList.removeAll { it.key == key }
            currentList.add(
                PersistedAlAdhanEntry(
                    key = key,
                    fajr = entry.fajr.format(fmt),
                    sunrise = entry.sunrise.format(fmt),
                    zuhr = entry.zuhr.format(fmt),
                    asr = entry.asr.format(fmt),
                    sunset = (entry.sunset ?: entry.maghrib).format(fmt),
                    maghrib = entry.maghrib.format(fmt),
                    isha = entry.isha.format(fmt)
                )
            )
            // Retain the 40 most recent entries cleanly
            val trimmed = if (currentList.size > 40) currentList.takeLast(40) else currentList
            prefs[Keys.ALADHAN_CACHE_JSON] = json.encodeToString(PersistedAlAdhanCache(trimmed))
        }
    }

    private fun isNetworkAvailable(): Boolean {
        val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }
}
