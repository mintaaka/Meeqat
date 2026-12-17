package com.ken.meeqat

import android.app.Application
import android.content.Context
import com.ken.meeqat.alarms.PrayerAlarmScheduler
import com.ken.meeqat.core.time.SystemTimeProvider
import com.ken.meeqat.core.time.TimeProvider
import com.ken.meeqat.data.calendar.HamariWebHijriDateDataSource
import com.ken.meeqat.data.calendar.HijriCalendarService
import com.ken.meeqat.data.calendar.HijriSyncManager
import com.ken.meeqat.data.calendar.OnlineHijriDateDataSource
import com.ken.meeqat.data.calendar.UmmAlQuraHijriCalendarService
import com.ken.meeqat.data.location.AndroidLocationRepository
import com.ken.meeqat.data.location.LocationRepository
import com.ken.meeqat.data.location.PlaceSearch
import com.ken.meeqat.data.masjid.NearbyMasjidRepository
import com.ken.meeqat.data.prayer.AdhanPrayerCalculator
import com.ken.meeqat.data.prayer.AlAdhanApiDataSource
import com.ken.meeqat.data.prayer.AstronomicalPrayerCalculator
import com.ken.meeqat.data.prayer.DefaultAlAdhanApiDataSource
import com.ken.meeqat.data.prayer.DefaultPrayerRepository
import com.ken.meeqat.data.prayer.PrayerCalculationConfig
import com.ken.meeqat.data.prayer.PrayerRepository
import com.ken.meeqat.data.prayer.TimetableAssetDataSource
import com.ken.meeqat.data.prayer.TimetableDataSource
import com.ken.meeqat.data.preferences.DataStoreUserPreferencesRepository
import com.ken.meeqat.data.preferences.UserPreferencesRepository
import com.ken.meeqat.data.tasbih.TasbihRepository
import com.ken.meeqat.notifications.InAppBannerCoordinator
import com.ken.meeqat.notifications.NotificationHelper
import com.ken.meeqat.ui.tasbih.TasbihVolumeBus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val timeProvider: TimeProvider = SystemTimeProvider()

    val preferencesRepository: UserPreferencesRepository =
        DataStoreUserPreferencesRepository(appContext)

    val tasbihRepository: TasbihRepository by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        TasbihRepository(appContext)
    }

    private val okHttpClient: OkHttpClient by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        OkHttpClient.Builder()
            .connectTimeout(PrayerCalculationConfig.ALADHAN_HTTP_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .readTimeout(PrayerCalculationConfig.ALADHAN_HTTP_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .callTimeout(PrayerCalculationConfig.ALADHAN_HTTP_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .build()
    }

    private val timetableDataSource: TimetableDataSource by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        TimetableAssetDataSource(appContext)
    }

    private val alAdhanDataSource: AlAdhanApiDataSource by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        DefaultAlAdhanApiDataSource(appContext, okHttpClient)
    }

    private val astronomicalCalculator: AstronomicalPrayerCalculator by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        AdhanPrayerCalculator()
    }

    val prayerRepository: PrayerRepository by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        DefaultPrayerRepository(
            timetableDataSource = timetableDataSource,
            astronomicalCalculator = astronomicalCalculator,
            alAdhanDataSource = alAdhanDataSource
        )
    }

    val hijriCalendarService: HijriCalendarService by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        UmmAlQuraHijriCalendarService()
    }

    private val onlineHijriDataSource: OnlineHijriDateDataSource by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        HamariWebHijriDateDataSource(appContext, okHttpClient)
    }

    val hijriSyncManager: HijriSyncManager by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        HijriSyncManager(onlineHijriDataSource, preferencesRepository, timeProvider)
    }

    val locationRepository: LocationRepository by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        AndroidLocationRepository(
            context = appContext,
            preferencesRepository = preferencesRepository,
            timeProvider = timeProvider,
            placeSearch = placeSearch
        )
    }

    val placeSearch: PlaceSearch by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        PlaceSearch(appContext)
    }

    val nearbyMasjidRepository: NearbyMasjidRepository by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        NearbyMasjidRepository(httpClient = okHttpClient)
    }

    val notificationHelper: NotificationHelper by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        NotificationHelper(appContext)
    }

    val inAppBannerCoordinator: InAppBannerCoordinator = InAppBannerCoordinator(appContext)

    val tasbihVolumeBus: TasbihVolumeBus = TasbihVolumeBus()

    val alarmScheduler: PrayerAlarmScheduler by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        PrayerAlarmScheduler(
            context = appContext,
            preferencesRepository = preferencesRepository,
            locationRepository = locationRepository,
            prayerRepository = prayerRepository,
            hijriCalendarService = hijriCalendarService,
            notificationHelper = notificationHelper,
            timeProvider = timeProvider
        )
    }
}

class MeeqatApplication : Application() {

    val container: AppContainer by lazy(LazyThreadSafetyMode.SYNCHRONIZED) { AppContainer(this) }
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        appScope.launch {
            // Warm up DataStore immediately on IO so first UI frame has persisted prefs with zero flash
            runCatching { container.preferencesRepository.preferencesFlow.first() }
            runCatching { container.preferencesRepository.keepEarlierDefaultBells() }
            // Stagger alarm & widget synchronization slightly after first frame renders
            delay(1_500L)
            runCatching { container.alarmScheduler.rescheduleAllAlarms() }
            removeOldTasbihSounds()
        }
    }

    /** The tasbih sound was removed: delete the little sound files it cached on the phone. */
    private fun removeOldTasbihSounds() {
        runCatching {
            noBackupFilesDir.listFiles { file ->
                file.name.startsWith("tasbih_") && (file.name.endsWith(".wav") || file.name.endsWith(".wav.tmp"))
            }?.forEach { it.delete() }
        }
    }
}
