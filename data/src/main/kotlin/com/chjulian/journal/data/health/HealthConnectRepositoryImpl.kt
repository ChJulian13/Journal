package com.chjulian.journal.data.health

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import com.chjulian.journal.core.coroutines.DispatcherProvider
import com.chjulian.journal.core.result.AppError
import com.chjulian.journal.core.result.Try
import com.chjulian.journal.core.result.tryCatching
import com.chjulian.journal.data.i18n.LocalizedContextHelper
import com.chjulian.journal.domain.model.HealthConnectAvailability
import com.chjulian.journal.domain.model.HealthSnapshot
import com.chjulian.journal.domain.model.HealthSource
import com.chjulian.journal.domain.repository.HealthRepository
import com.chjulian.journal.resources.R as StringsR
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.withContext
import java.time.Duration
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HealthConnectRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dispatcherProvider: DispatcherProvider,
) : HealthRepository {

    override suspend fun checkAvailability(): HealthConnectAvailability =
        when (HealthConnectClient.getSdkStatus(context)) {
            HealthConnectClient.SDK_AVAILABLE -> HealthConnectAvailability.AVAILABLE
            HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED ->
                HealthConnectAvailability.UPDATE_REQUIRED
            else -> HealthConnectAvailability.NOT_SUPPORTED
        }

    override suspend fun readDailyHealth(
        epochDayStartMs: Long,
        epochDayEndMs: Long,
    ): Try<HealthSnapshot?> = withContext(dispatcherProvider.io) {
        tryCatching(
            errorMapper = {
                AppError.Unknown(
                    LocalizedContextHelper.wrap(context).getString(StringsR.string.data_health_err_read),
                )
            },
        ) {
            if (checkAvailability() != HealthConnectAvailability.AVAILABLE) {
                return@tryCatching null
            }

            val client = HealthConnectClient.getOrCreate(context)
            val granted = client.permissionController.getGrantedPermissions()

            val stepsPermission = HealthPermission.getReadPermission(StepsRecord::class)
            val sleepPermission = HealthPermission.getReadPermission(SleepSessionRecord::class)
            val exercisePermission = HealthPermission.getReadPermission(ExerciseSessionRecord::class)

            val canReadSteps = stepsPermission in granted
            val canReadSleep = sleepPermission in granted
            val canReadExercise = exercisePermission in granted

            if (!canReadSteps && !canReadSleep && !canReadExercise) {
                return@tryCatching null
            }

            val timeRange = TimeRangeFilter.between(
                Instant.ofEpochMilli(epochDayStartMs),
                Instant.ofEpochMilli(epochDayEndMs),
            )

            val stepsCount = if (canReadSteps) {
                val result = client.aggregate(
                    AggregateRequest(
                        metrics = setOf(StepsRecord.COUNT_TOTAL),
                        timeRangeFilter = timeRange,
                    ),
                )
                result[StepsRecord.COUNT_TOTAL]?.toInt()?.coerceAtLeast(0) ?: 0
            } else {
                0
            }

            val sleepMinutes = if (canReadSleep) {
                val response = client.readRecords(
                    ReadRecordsRequest(
                        recordType = SleepSessionRecord::class,
                        timeRangeFilter = timeRange,
                    ),
                )
                response.records.sumOf { record ->
                    Duration.between(record.startTime, record.endTime)
                        .toMinutes()
                        .coerceAtLeast(0L)
                }.toInt()
            } else {
                0
            }

            val activeMinutes = if (canReadExercise) {
                val response = client.readRecords(
                    ReadRecordsRequest(
                        recordType = ExerciseSessionRecord::class,
                        timeRangeFilter = timeRange,
                    ),
                )
                response.records.sumOf { record ->
                    Duration.between(record.startTime, record.endTime)
                        .toMinutes()
                        .coerceAtLeast(0L)
                }.toInt()
            } else {
                0
            }

            if (stepsCount == 0 && sleepMinutes == 0 && activeMinutes == 0) {
                null
            } else {
                HealthSnapshot(
                    stepsCount = stepsCount,
                    sleepMinutes = sleepMinutes,
                    activeMinutes = activeMinutes,
                    source = HealthSource.HEALTH_CONNECT,
                )
            }
        }
    }
}
