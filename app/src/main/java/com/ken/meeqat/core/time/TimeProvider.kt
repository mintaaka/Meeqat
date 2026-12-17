package com.ken.meeqat.core.time

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

interface TimeProvider {
    fun now(): Instant
    fun systemZoneId(): ZoneId

    fun today(zoneId: ZoneId = systemZoneId()): LocalDate =
        now().atZone(zoneId).toLocalDate()

    fun nowZoned(zoneId: ZoneId = systemZoneId()): ZonedDateTime =
        now().atZone(zoneId)

    fun tickerFlow(periodMillis: Long = 1_000L): Flow<Instant>
}

class SystemTimeProvider : TimeProvider {
    override fun now(): Instant = Instant.now()

    override fun systemZoneId(): ZoneId = ZoneId.systemDefault()

    override fun tickerFlow(periodMillis: Long): Flow<Instant> = flow {
        while (true) {
            emit(now())
            val currentMillis = System.currentTimeMillis()
            val delayMillis = (periodMillis - (currentMillis % periodMillis)).coerceIn(100L, periodMillis)
            delay(delayMillis)
        }
    }
}
