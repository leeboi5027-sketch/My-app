package com.example.data.health

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.util.Log
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.time.TimeRangeFilter
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

private const val TAG = "HealthConnectSteps"

enum class HealthConnectAvailability {
    AVAILABLE,
    UPDATE_REQUIRED,
    UNAVAILABLE
}

data class StepSyncResult(
    val availability: HealthConnectAvailability,
    val hasPermission: Boolean,
    val todaySteps: Int = 0,
    val weeklySteps: Int = 0,
    val activeSources: List<String> = emptyList(),
    val fitbitInstalled: Boolean = false,
    val samsungHealthInstalled: Boolean = false,
    val errorMessage: String? = null
)

class HealthConnectStepManager(private val context: Context) {

    val requiredPermissions: Set<String> = setOf(
        HealthPermission.getReadPermission(StepsRecord::class)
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

    suspend fun syncTodayAndWeeklySteps(): StepSyncResult {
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
            if (!granted.containsAll(requiredPermissions)) {
                return StepSyncResult(
                    availability = availability,
                    hasPermission = false,
                    fitbitInstalled = fitbitInstalled,
                    samsungHealthInstalled = samsungInstalled
                )
            }

            val zone = ZoneId.systemDefault()
            val now = ZonedDateTime.now(zone).toInstant()
            val startOfToday = LocalDate.now(zone).atStartOfDay(zone).toInstant()
            val startOfWeek = LocalDate.now(zone).minusDays(6).atStartOfDay(zone).toInstant()

            val todayResponse = client.aggregate(
                AggregateRequest(
                    metrics = setOf(StepsRecord.COUNT_TOTAL),
                    timeRangeFilter = TimeRangeFilter.between(startOfToday, now)
                )
            )
            val weeklyResponse = client.aggregate(
                AggregateRequest(
                    metrics = setOf(StepsRecord.COUNT_TOTAL),
                    timeRangeFilter = TimeRangeFilter.between(startOfWeek, now)
                )
            )

            val todayCount = (todayResponse[StepsRecord.COUNT_TOTAL] ?: 0L).toInt().coerceAtLeast(0)
            val weeklyCount = (weeklyResponse[StepsRecord.COUNT_TOTAL] ?: 0L).toInt().coerceAtLeast(todayCount)

            val rawOrigins = (todayResponse.dataOrigins + weeklyResponse.dataOrigins)
                .map { it.packageName }
                .distinct()

            val friendlySources = rawOrigins.mapNotNull { pkg ->
                val lower = pkg.lowercase()
                when {
                    "fitbit" in lower -> "Fitbit"
                    "shealth" in lower || "samsung" in lower -> "Samsung Health"
                    "fitness" in lower -> "Google Fit"
                    "android" == lower || "healthdata" in lower -> "Phone Sensor"
                    else -> pkg.substringAfterLast('.').replaceFirstChar { it.uppercase() }
                }
            }.distinct()

            StepSyncResult(
                availability = availability,
                hasPermission = true,
                todaySteps = todayCount,
                weeklySteps = weeklyCount,
                activeSources = friendlySources,
                fitbitInstalled = fitbitInstalled,
                samsungHealthInstalled = samsungInstalled
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to sync Health Connect steps", e)
            StepSyncResult(
                availability = availability,
                hasPermission = false,
                fitbitInstalled = fitbitInstalled,
                samsungHealthInstalled = samsungInstalled,
                errorMessage = e.localizedMessage ?: "Failed to read steps from Health Connect."
            )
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
