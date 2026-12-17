package com.ken.meeqat.data.calendar

import com.ken.meeqat.core.time.TimeProvider
import com.ken.meeqat.data.prayer.PrayerCalculationConfig
import com.ken.meeqat.data.preferences.UserPreferencesRepository
import com.ken.meeqat.domain.model.CachedOnlineHijri
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Instant
import java.time.LocalDate

sealed interface HijriRefreshResult {
    data class Updated(val parsed: ParsedHijriDate, val fetchedAtMillis: Long) : HijriRefreshResult
    data class ValidationRejected(val rejected: ParsedHijriDate) : HijriRefreshResult
    data object Offline : HijriRefreshResult
    data object FetchFailed : HijriRefreshResult
}

class HijriSyncManager(
    private val onlineDataSource: OnlineHijriDateDataSource,
    private val preferencesRepository: UserPreferencesRepository,
    private val timeProvider: TimeProvider
) {
    private val syncMutex = Mutex()

    suspend fun syncAtLaunchIfStale(
        todayCivilDate: LocalDate,
        referenceIslamicCivilDate: LocalDate
    ) {
        syncMutex.withLock {
            val existing = preferencesRepository.preferencesFlow.first().cachedOnlineHijri
            if (existing?.gregorianDateIso == todayCivilDate.toString()) return
            fetchAndCacheInternal(todayCivilDate, referenceIslamicCivilDate)
        }
    }

    suspend fun syncAfterMaghribIfNeeded(
        todayCivilDate: LocalDate,
        referenceIslamicCivilDate: LocalDate,
        maghribPlusDelayInstant: Instant
    ) {
        val now = timeProvider.now()
        if (now.isBefore(maghribPlusDelayInstant)) return

        syncMutex.withLock {
            val existing = preferencesRepository.preferencesFlow.first().cachedOnlineHijri
            val alreadyFetchedAfterMaghrib = existing != null &&
                existing.gregorianDateIso == todayCivilDate.toString() &&
                existing.fetchedAtMillis >= maghribPlusDelayInstant.toEpochMilli()
            if (alreadyFetchedAfterMaghrib) return
            fetchAndCacheInternal(todayCivilDate, referenceIslamicCivilDate)
        }
    }

    suspend fun refreshNow(
        todayCivilDate: LocalDate,
        referenceIslamicCivilDate: LocalDate
    ): HijriRefreshResult = syncMutex.withLock {
        fetchAndCacheInternal(todayCivilDate, referenceIslamicCivilDate)
    }

    private suspend fun fetchAndCacheInternal(
        todayCivilDate: LocalDate,
        referenceIslamicCivilDate: LocalDate
    ): HijriRefreshResult {
        return when (val outcome = onlineDataSource.fetchTodayHijriDate()) {
            OnlineHijriFetchOutcome.Offline -> HijriRefreshResult.Offline
            OnlineHijriFetchOutcome.NetworkOrParseFailure -> HijriRefreshResult.FetchFailed
            is OnlineHijriFetchOutcome.Success -> {
                val parsed = outcome.parsed
                val valid = HamariWebHijriParser.isValidAgainstLocal(
                    parsed = parsed,
                    referenceLocalCivilDate = referenceIslamicCivilDate,
                    maxDiffDays = PrayerCalculationConfig.HIJRI_VALIDATION_MAX_DIFF_DAYS
                )
                if (!valid) {
                    preferencesRepository.clearCachedOnlineHijri()
                    HijriRefreshResult.ValidationRejected(parsed)
                } else {
                    val fetchedAt = timeProvider.now().toEpochMilli()
                    preferencesRepository.saveCachedOnlineHijri(
                        CachedOnlineHijri(
                            gregorianDateIso = todayCivilDate.toString(),
                            day = parsed.day,
                            month = parsed.monthNumber,
                            year = parsed.year,
                            fetchedAtMillis = fetchedAt
                        )
                    )
                    HijriRefreshResult.Updated(parsed, fetchedAt)
                }
            }
        }
    }
}
