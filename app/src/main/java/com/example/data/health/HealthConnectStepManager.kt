package com.example.data.health

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.util.Log
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.TotalCaloriesBurnedRecord
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private const val TAG = "HealthConnectSync"

enum class HealthConnectAvailability {
    AVAILABLE,
    UPDATE_REQUIRED,
    UNAVAILABLE
}

data class ExternalWorkoutSample(
    val externalRecordId: String,
    val title: String,
    val category: String,
    val statType: String,
    val durationMinutes: Int,
    val caloriesBurned: Int,
    val distanceMeters: Int,
    val avgHeartRate: Int,
    val sourceApp: String,
    val dateKey: String,
    val weekKey: String,
    val startTimeMs: Long
)

data class StepSyncResult(
    val availability: HealthConnectAvailability,
    val hasPermission: Boolean,
    val hasWorkoutPermission: Boolean = false,
    val todaySteps: Int = 0,
    val weeklySteps: Int = 0,
    val todayCalories: Int = 0,
    val todayDistanceMeters: Int = 0,
    val todayActiveMinutes: Int = 0,
    val latestHeartRateBpm: Int = 0,
    val activeSources: List<String> = emptyList(),
    val fitbitInstalled: Boolean = false,
    val samsungHealthInstalled: Boolean = false,
    val externalWorkouts: List<ExternalWorkoutSample> = emptyList(),
    val errorMessage: String? = null
)

class HealthConnectStepManager(private val context: Context) {

    val stepsPermission: String = HealthPermission.getReadPermission(StepsRecord::class)
    val exercisePermission: String = HealthPermission.getReadPermission(ExerciseSessionRecord::class)
    val caloriesPermission: String = HealthPermission.getReadPermission(TotalCaloriesBurnedRecord::class)
    val distancePermission: String = HealthPermission.getReadPermission(DistanceRecord::class)
    val heartRatePermission: String = HealthPermission.getReadPermission(HeartRateRecord::class)

    val requiredPermissions: Set<String> = setOf(
        stepsPermission,
        exercisePermission,
        caloriesPermission,
        distancePermission,
        heartRatePermission
    )

    fun checkAvailability(): HealthConnectAvailability {
        return when (HealthConnectClient.getSdkStatus(context, PROVIDER_PACKAGE)) {
            HealthConnectClient.SDK_AVAILABLE -> HealthConnectAvailability.AVAILABLE
            HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED -> HealthConnectAvailability.UPDATE_REQUIRED
            else -> HealthConnectAvailability.UNAVAILABLE
        }
    }

    fun isPackageInstalled(packageName: String): Boolean {
        return try {
            context.packageManager.getPackageInfo(packageName, 0)
            true
        } catch (_: PackageManager.NameNotFoundException) {
            false
        } catch (_: Exception) {
            false
        }
    }

    suspend fun syncTodayAndWeeklyHealth(): StepSyncResult {
        val fitbitInstalled = isPackageInstalled(FITBIT_PACKAGE)
        val samsungInstalled = isPackageInstalled(SAMSUNG_HEALTH_PACKAGE)
        val availability = checkAvailability()

        if (availability != HealthConnectAvailability.AVAILABLE) {
            return StepSyncResult(
                availability = availability,
                hasPermission = false,
                fitbitInstalled = fitbitInstalled,
                samsungHealthInstalled = samsungInstalled
            )
        }

        return try {
            val client = HealthConnectClient.getOrCreate(context)
            val granted = client.permissionController.getGrantedPermissions()
            val hasSteps = stepsPermission in granted
            val hasExercise = exercisePermission in granted
            val hasCalories = caloriesPermission in granted
            val hasDistance = distancePermission in granted
            val hasHeartRate = heartRatePermission in granted

            if (!hasSteps && !hasExercise) {
                return StepSyncResult(
                    availability = availability,
                    hasPermission = false,
                    hasWorkoutPermission = false,
                    fitbitInstalled = fitbitInstalled,
                    samsungHealthInstalled = samsungInstalled
                )
            }

            val zone = ZoneId.systemDefault()
            val now = ZonedDateTime.now(zone).toInstant()
            val startOfToday = LocalDate.now(zone).atStartOfDay(zone).toInstant()
            val startOfWeek = LocalDate.now(zone).minusDays(6).atStartOfDay(zone).toInstant()

            var todaySteps = 0
            var weeklySteps = 0
            var todayCalories = 0
            var todayDistanceMeters = 0
            var todayActiveMinutes = 0
            var latestHr = 0
            val rawOrigins = mutableSetOf<String>()

            if (hasSteps) {
                val todayResp = client.aggregate(
                    AggregateRequest(
                        metrics = setOf(StepsRecord.COUNT_TOTAL),
                        timeRangeFilter = TimeRangeFilter.between(startOfToday, now)
                    )
                )
                val weekResp = client.aggregate(
                    AggregateRequest(
                        metrics = setOf(StepsRecord.COUNT_TOTAL),
                        timeRangeFilter = TimeRangeFilter.between(startOfWeek, now)
                    )
                )
                todaySteps = (todayResp[StepsRecord.COUNT_TOTAL] ?: 0L).toInt().coerceAtLeast(0)
                weeklySteps = (weekResp[StepsRecord.COUNT_TOTAL] ?: 0L).toInt().coerceAtLeast(todaySteps)
                rawOrigins.addAll(todayResp.dataOrigins.map { it.packageName })
                rawOrigins.addAll(weekResp.dataOrigins.map { it.packageName })
            }

            if (hasCalories) {
                runCatching {
                    val calResp = client.aggregate(
                        AggregateRequest(
                            metrics = setOf(TotalCaloriesBurnedRecord.ENERGY_TOTAL),
                            timeRangeFilter = TimeRangeFilter.between(startOfToday, now)
                        )
                    )
                    todayCalories = (calResp[TotalCaloriesBurnedRecord.ENERGY_TOTAL]?.inKilocalories ?: 0.0)
                        .toInt()
                        .coerceAtLeast(0)
                    rawOrigins.addAll(calResp.dataOrigins.map { it.packageName })
                }
            }

            if (hasDistance) {
                runCatching {
                    val distResp = client.aggregate(
                        AggregateRequest(
                            metrics = setOf(DistanceRecord.DISTANCE_TOTAL),
                            timeRangeFilter = TimeRangeFilter.between(startOfToday, now)
                        )
                    )
                    todayDistanceMeters = (distResp[DistanceRecord.DISTANCE_TOTAL]?.inMeters ?: 0.0)
                        .toInt()
                        .coerceAtLeast(0)
                    rawOrigins.addAll(distResp.dataOrigins.map { it.packageName })
                }
            }

            if (hasHeartRate) {
                runCatching {
                    val hrResp = client.readRecords(
                        ReadRecordsRequest(
                            recordType = HeartRateRecord::class,
                            timeRangeFilter = TimeRangeFilter.between(startOfToday, now)
                        )
                    )
                    val lastSample = hrResp.records.lastOrNull()?.samples?.lastOrNull()
                    if (lastSample != null) {
                        latestHr = lastSample.beatsPerMinute.toInt().coerceIn(35, 240)
                    }
                }
            }

            val importedWorkouts = mutableListOf<ExternalWorkoutSample>()
            if (hasExercise) {
                runCatching {
                    val exerciseResp = client.readRecords(
                        ReadRecordsRequest(
                            recordType = ExerciseSessionRecord::class,
                            timeRangeFilter = TimeRangeFilter.between(startOfWeek, now)
                        )
                    )
                    val dateFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.US)
                    for (session in exerciseResp.records) {
                        val originPkg = session.metadata.dataOrigin.packageName
                        rawOrigins.add(originPkg)
                        val friendlySrc = friendlySourceName(originPkg)
                        val durMin = Duration.between(session.startTime, session.endTime)
                            .toMinutes()
                            .toInt()
                            .coerceIn(1, 600)

                        val sessionZdt = session.startTime.atZone(zone)
                        val dateKey = dateFmt.format(sessionZdt)
                        if (session.startTime >= startOfToday) {
                            todayActiveMinutes += durMin
                        }

                        var sessionCalories = 0
                        var sessionDistance = 0
                        var sessionAvgHr = 0

                        if (hasCalories) {
                            runCatching {
                                val agg = client.aggregate(
                                    AggregateRequest(
                                        metrics = setOf(TotalCaloriesBurnedRecord.ENERGY_TOTAL),
                                        timeRangeFilter = TimeRangeFilter.between(session.startTime, session.endTime)
                                    )
                                )
                                sessionCalories = (agg[TotalCaloriesBurnedRecord.ENERGY_TOTAL]?.inKilocalories ?: 0.0)
                                    .toInt()
                                    .coerceAtLeast(0)
                            }
                        }
                        if (hasDistance) {
                            runCatching {
                                val agg = client.aggregate(
                                    AggregateRequest(
                                        metrics = setOf(DistanceRecord.DISTANCE_TOTAL),
                                        timeRangeFilter = TimeRangeFilter.between(session.startTime, session.endTime)
                                    )
                                )
                                sessionDistance = (agg[DistanceRecord.DISTANCE_TOTAL]?.inMeters ?: 0.0)
                                    .toInt()
                                    .coerceAtLeast(0)
                            }
                        }
                        if (hasHeartRate) {
                            runCatching {
                                val agg = client.aggregate(
                                    AggregateRequest(
                                        metrics = setOf(HeartRateRecord.BPM_AVG),
                                        timeRangeFilter = TimeRangeFilter.between(session.startTime, session.endTime)
                                    )
                                )
                                sessionAvgHr = (agg[HeartRateRecord.BPM_AVG] ?: 0L).toInt().coerceIn(0, 240)
                            }
                        }

                        val (mappedTitle, mappedCategory, mappedStat) = mapExerciseType(
                            exerciseType = session.exerciseType,
                            customTitle = session.title
                        )
                        val recId = session.metadata.id.ifBlank {
                            "${originPkg}_${session.startTime.toEpochMilli()}"
                        }

                        importedWorkouts.add(
                            ExternalWorkoutSample(
                                externalRecordId = recId,
                                title = mappedTitle,
                                category = mappedCategory,
                                statType = mappedStat,
                                durationMinutes = durMin,
                                caloriesBurned = sessionCalories,
                                distanceMeters = sessionDistance,
                                avgHeartRate = sessionAvgHr,
                                sourceApp = friendlySrc,
                                dateKey = dateKey,
                                weekKey = weekKeyForInstant(session.startTime, zone),
                                startTimeMs = session.startTime.toEpochMilli()
                            )
                        )
                    }
                }.onFailure { err ->
                    Log.w(TAG, "Failed reading ExerciseSessionRecord: ${err.message}")
                }
            }

            // Fallback estimated calories & active minutes if device didn't write TotalCaloriesBurnedRecord
            if (todayCalories == 0 && todaySteps > 0) {
                todayCalories = (todaySteps * 0.042f).toInt()
            }
            if (todayActiveMinutes == 0 && todaySteps > 0) {
                todayActiveMinutes = (todaySteps / 105).coerceAtLeast(0)
            }

            val friendlySources = rawOrigins.map { friendlySourceName(it) }.distinct()

            StepSyncResult(
                availability = availability,
                hasPermission = true,
                hasWorkoutPermission = hasExercise,
                todaySteps = todaySteps,
                weeklySteps = weeklySteps,
                todayCalories = todayCalories,
                todayDistanceMeters = todayDistanceMeters,
                todayActiveMinutes = todayActiveMinutes,
                latestHeartRateBpm = latestHr,
                activeSources = friendlySources,
                fitbitInstalled = fitbitInstalled,
                samsungHealthInstalled = samsungInstalled,
                externalWorkouts = importedWorkouts
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to sync Health Connect health data", e)
            StepSyncResult(
                availability = availability,
                hasPermission = false,
                fitbitInstalled = fitbitInstalled,
                samsungHealthInstalled = samsungInstalled,
                errorMessage = e.localizedMessage ?: "Failed to read health data from Health Connect."
            )
        }
    }

    private fun weekKeyForInstant(instant: Instant, zone: ZoneId): String {
        val zdt = instant.atZone(zone)
        val cal = java.util.Calendar.getInstance().apply {
            firstDayOfWeek = java.util.Calendar.MONDAY
            timeInMillis = instant.toEpochMilli()
        }
        val year = zdt.year
        val week = cal.get(java.util.Calendar.WEEK_OF_YEAR)
        return String.format(Locale.US, "%04d-W%02d", year, week)
    }

    private fun friendlySourceName(pkg: String): String {
        val lower = pkg.lowercase(Locale.US)
        return when {
            "fitbit" in lower -> "Fitbit"
            "shealth" in lower || "samsung" in lower -> "Samsung Health"
            "fitness" in lower -> "Google Fit"
            "wear" in lower || "watch" in lower -> "Smartwatch"
            "android" == lower || "healthdata" in lower -> "Phone Sensor"
            else -> pkg.substringAfterLast('.').replaceFirstChar { it.uppercase() }
        }
    }

    private fun mapExerciseType(exerciseType: Int, customTitle: String?): Triple<String, String, String> {
        val cleanCustom = customTitle?.trim().orEmpty()
        return when (exerciseType) {
            ExerciseSessionRecord.EXERCISE_TYPE_RUNNING,
            ExerciseSessionRecord.EXERCISE_TYPE_RUNNING_TREADMILL ->
                Triple(cleanCustom.ifEmpty { "Watch Run" }, "Cardio & HIIT", "AGI")
            ExerciseSessionRecord.EXERCISE_TYPE_WALKING ->
                Triple(cleanCustom.ifEmpty { "Brisk Walk" }, "Cardio & HIIT", "AGI")
            ExerciseSessionRecord.EXERCISE_TYPE_BIKING,
            ExerciseSessionRecord.EXERCISE_TYPE_BIKING_STATIONARY ->
                Triple(cleanCustom.ifEmpty { "Cycling Session" }, "Cardio & HIIT", "AGI")
            ExerciseSessionRecord.EXERCISE_TYPE_HIGH_INTENSITY_INTERVAL_TRAINING ->
                Triple(cleanCustom.ifEmpty { "HIIT Interval" }, "Cardio & HIIT", "AGI")
            ExerciseSessionRecord.EXERCISE_TYPE_WEIGHTLIFTING ->
                Triple(cleanCustom.ifEmpty { "Strength Lifting" }, "Strength (Push)", "STR")
            ExerciseSessionRecord.EXERCISE_TYPE_CALISTHENICS ->
                Triple(cleanCustom.ifEmpty { "Calisthenics" }, "Full Body Gym", "PER")
            ExerciseSessionRecord.EXERCISE_TYPE_YOGA,
            ExerciseSessionRecord.EXERCISE_TYPE_PILATES,
            ExerciseSessionRecord.EXERCISE_TYPE_STRETCHING ->
                Triple(cleanCustom.ifEmpty { "Mobility & Flow" }, "Core & Mobility", "VIT")
            ExerciseSessionRecord.EXERCISE_TYPE_SWIMMING_POOL,
            ExerciseSessionRecord.EXERCISE_TYPE_SWIMMING_OPEN_WATER ->
                Triple(cleanCustom.ifEmpty { "Swim Session" }, "Cardio & HIIT", "END")
            ExerciseSessionRecord.EXERCISE_TYPE_HIKING,
            ExerciseSessionRecord.EXERCISE_TYPE_STAIR_CLIMBING,
            ExerciseSessionRecord.EXERCISE_TYPE_STAIR_CLIMBING_MACHINE ->
                Triple(cleanCustom.ifEmpty { "Climb / Hike" }, "Legs & Power", "END")
            else ->
                Triple(cleanCustom.ifEmpty { "Synced Watch Workout" }, "Full Body Gym", "PER")
        }
    }

    fun openHealthConnectSettings() {
        val intent = Intent("android.health.connect.action.HEALTH_HOME_SETTINGS").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            val fallback = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$PROVIDER_PACKAGE")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                context.startActivity(fallback)
            } catch (_: Exception) {
            }
        }
    }

    fun openHealthConnectStoreListing() {
        val uriString = "market://details?id=$PROVIDER_PACKAGE&url=healthconnect%3A%2F%2Fonboarding"
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(uriString)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
        }
    }

    companion object {
        const val PROVIDER_PACKAGE = "com.google.android.apps.healthdata"
        const val FITBIT_PACKAGE = "com.fitbit.FitbitMobile"
        const val SAMSUNG_HEALTH_PACKAGE = "com.sec.android.app.shealth"
    }
}
