package com.example.data

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.core.net.toUri
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.HeightRecord
import androidx.health.connect.client.records.OxygenSaturationRecord
import androidx.health.connect.client.records.RestingHeartRateRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.WeightRecord
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

enum class HealthConnectAvailability {
    AVAILABLE,
    PROVIDER_UPDATE_REQUIRED,
    UNAVAILABLE
}

data class HealthVitalsSnapshot(
    val heightCm: Double? = null,
    val weightKg: Double? = null,
    val restingHeartRateBpm: Long? = null,
    val latestHeartRateBpm: Long? = null,
    val spo2Percent: Double? = null,
    val todaySteps: Long? = null,
    val sourcesSummary: String? = null,
    val lastSyncedEpochMs: Long? = null,
    val grantedPermissionsCount: Int = 0,
    val totalPermissionsCount: Int = 6
)

sealed interface HealthSyncOutcome {
    data class Success(val snapshot: HealthVitalsSnapshot) : HealthSyncOutcome
    data class PermissionsRequired(
        val grantedCount: Int,
        val totalCount: Int
    ) : HealthSyncOutcome
    data class Unavailable(val availability: HealthConnectAvailability) : HealthSyncOutcome
    data class Failed(val message: String) : HealthSyncOutcome
}

object HealthConnectManager {

    val REQUIRED_PERMISSIONS: Set<String> = setOf(
        HealthPermission.getReadPermission(HeightRecord::class),
        HealthPermission.getReadPermission(WeightRecord::class),
        HealthPermission.getReadPermission(RestingHeartRateRecord::class),
        HealthPermission.getReadPermission(HeartRateRecord::class),
        HealthPermission.getReadPermission(OxygenSaturationRecord::class),
        HealthPermission.getReadPermission(StepsRecord::class)
    )

    fun getAvailability(context: Context): HealthConnectAvailability {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return HealthConnectAvailability.UNAVAILABLE
        }
        val status = runCatching {
            HealthConnectClient.getSdkStatus(context)
        }.getOrDefault(HealthConnectClient.SDK_UNAVAILABLE)
        return when (status) {
            HealthConnectClient.SDK_AVAILABLE -> HealthConnectAvailability.AVAILABLE
            HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED ->
                HealthConnectAvailability.PROVIDER_UPDATE_REQUIRED
            else -> HealthConnectAvailability.UNAVAILABLE
        }
    }

    suspend fun getGrantedPermissionsCount(context: Context): Int {
        if (getAvailability(context) != HealthConnectAvailability.AVAILABLE) return 0
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val client = HealthConnectClient.getOrCreate(context)
                val granted = client.permissionController.getGrantedPermissions()
                granted.count { it in REQUIRED_PERMISSIONS }
            } else {
                0
            }
        } catch (_: Exception) {
            0
        }
    }

    suspend fun syncLatestVitals(context: Context): HealthSyncOutcome {
        val availability = getAvailability(context)
        if (availability != HealthConnectAvailability.AVAILABLE || Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return HealthSyncOutcome.Unavailable(availability)
        }
        return syncLatestVitalsApi26(context)
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private suspend fun syncLatestVitalsApi26(context: Context): HealthSyncOutcome {
        return try {
            val client = HealthConnectClient.getOrCreate(context)
            val granted = client.permissionController.getGrantedPermissions()
            val grantedRelevant = granted.intersect(REQUIRED_PERMISSIONS)
            if (grantedRelevant.isEmpty()) {
                return HealthSyncOutcome.PermissionsRequired(
                    grantedCount = 0,
                    totalCount = REQUIRED_PERMISSIONS.size
                )
            }

            val now = Instant.now()
            val lookback3Years = now.minusSeconds(3L * 365L * 86_400L)
            val lookback30Days = now.minusSeconds(30L * 86_400L)
            val lookback7Days = now.minusSeconds(7L * 86_400L)
            val startOfToday = LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant()

            val discoveredPackages = linkedSetOf<String>()

            var heightCm: Double? = null
            if (HealthPermission.getReadPermission(HeightRecord::class) in grantedRelevant) {
                runCatching {
                    val res = client.readRecords(
                        ReadRecordsRequest(
                            recordType = HeightRecord::class,
                            timeRangeFilter = TimeRangeFilter.between(lookback3Years, now),
                            ascendingOrder = false,
                            pageSize = 1
                        )
                    )
                    res.records.firstOrNull()?.let { rec ->
                        heightCm = rec.height.inMeters * 100.0
                        discoveredPackages.add(rec.metadata.dataOrigin.packageName)
                    }
                }
            }

            var weightKg: Double? = null
            if (HealthPermission.getReadPermission(WeightRecord::class) in grantedRelevant) {
                runCatching {
                    val res = client.readRecords(
                        ReadRecordsRequest(
                            recordType = WeightRecord::class,
                            timeRangeFilter = TimeRangeFilter.between(lookback3Years, now),
                            ascendingOrder = false,
                            pageSize = 1
                        )
                    )
                    res.records.firstOrNull()?.let { rec ->
                        weightKg = rec.weight.inKilograms
                        discoveredPackages.add(rec.metadata.dataOrigin.packageName)
                    }
                }
            }

            var restingHr: Long? = null
            if (HealthPermission.getReadPermission(RestingHeartRateRecord::class) in grantedRelevant) {
                runCatching {
                    val res = client.readRecords(
                        ReadRecordsRequest(
                            recordType = RestingHeartRateRecord::class,
                            timeRangeFilter = TimeRangeFilter.between(lookback30Days, now),
                            ascendingOrder = false,
                            pageSize = 1
                        )
                    )
                    res.records.firstOrNull()?.let { rec ->
                        restingHr = rec.beatsPerMinute
                        discoveredPackages.add(rec.metadata.dataOrigin.packageName)
                    }
                }
            }

            var latestHr: Long? = null
            if (HealthPermission.getReadPermission(HeartRateRecord::class) in grantedRelevant) {
                runCatching {
                    val res = client.readRecords(
                        ReadRecordsRequest(
                            recordType = HeartRateRecord::class,
                            timeRangeFilter = TimeRangeFilter.between(lookback7Days, now),
                            ascendingOrder = false,
                            pageSize = 1
                        )
                    )
                    res.records.firstOrNull()?.let { rec ->
                        latestHr = rec.samples.maxByOrNull { it.time }?.beatsPerMinute
                        discoveredPackages.add(rec.metadata.dataOrigin.packageName)
                    }
                }
            }

            var spo2Percent: Double? = null
            if (HealthPermission.getReadPermission(OxygenSaturationRecord::class) in grantedRelevant) {
                runCatching {
                    val res = client.readRecords(
                        ReadRecordsRequest(
                            recordType = OxygenSaturationRecord::class,
                            timeRangeFilter = TimeRangeFilter.between(lookback30Days, now),
                            ascendingOrder = false,
                            pageSize = 1
                        )
                    )
                    res.records.firstOrNull()?.let { rec ->
                        spo2Percent = rec.percentage.value
                        discoveredPackages.add(rec.metadata.dataOrigin.packageName)
                    }
                }
            }

            var todaySteps: Long? = null
            if (HealthPermission.getReadPermission(StepsRecord::class) in grantedRelevant) {
                runCatching {
                    val agg = client.aggregate(
                        AggregateRequest(
                            metrics = setOf(StepsRecord.COUNT_TOTAL),
                            timeRangeFilter = TimeRangeFilter.between(startOfToday, now)
                        )
                    )
                    val total = agg[StepsRecord.COUNT_TOTAL]
                    if (total != null) {
                        todaySteps = total
                    }
                    agg.dataOrigins.forEach { origin ->
                        discoveredPackages.add(origin.packageName)
                    }
                }
            }

            val sourceNames = discoveredPackages
                .map { friendlySourceName(context, it) }
                .distinct()
            val sourcesSummary = if (sourceNames.isEmpty()) null else sourceNames.joinToString(" & ")

            HealthSyncOutcome.Success(
                HealthVitalsSnapshot(
                    heightCm = heightCm,
                    weightKg = weightKg,
                    restingHeartRateBpm = restingHr,
                    latestHeartRateBpm = latestHr,
                    spo2Percent = spo2Percent,
                    todaySteps = todaySteps,
                    sourcesSummary = sourcesSummary,
                    lastSyncedEpochMs = System.currentTimeMillis(),
                    grantedPermissionsCount = grantedRelevant.size,
                    totalPermissionsCount = REQUIRED_PERMISSIONS.size
                )
            )
        } catch (e: Exception) {
            HealthSyncOutcome.Failed(e.localizedMessage ?: "Unable to read Health Connect vitals.")
        }
    }

    fun openHealthConnectSettings(context: Context): Boolean {
        return try {
            val intent = Intent(HealthConnectClient.ACTION_HEALTH_CONNECT_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: Exception) {
            false
        }
    }

    fun openHealthConnectPlayStore(context: Context): Boolean {
        val providerPackage = "com.google.android.apps.healthdata"
        return try {
            val marketUri = "market://details?id=$providerPackage&url=healthconnect%3A%2F%2Fonboarding".toUri()
            context.startActivity(
                Intent(Intent.ACTION_VIEW, marketUri).apply {
                    setPackage("com.android.vending")
                    putExtra("overlay", true)
                    putExtra("callerId", context.packageName)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
            true
        } catch (_: Exception) {
            try {
                context.startActivity(
                    Intent(
                        Intent.ACTION_VIEW,
                        "https://play.google.com/store/apps/details?id=$providerPackage".toUri()
                    ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                )
                true
            } catch (_: Exception) {
                false
            }
        }
    }

    private fun friendlySourceName(context: Context, packageName: String): String {
        return when (packageName) {
            "com.garmin.android.apps.connectmobile" -> "Garmin Connect"
            "com.google.android.apps.fitness" -> "Google Fit"
            "com.sec.android.app.shealth" -> "Samsung Health"
            "com.fitbit.FitbitMobile" -> "Fitbit"
            "com.google.android.apps.healthdata" -> "Health Connect"
            else -> runCatching {
                val pm = context.packageManager
                val appInfo = pm.getApplicationInfo(packageName, 0)
                pm.getApplicationLabel(appInfo).toString()
            }.getOrDefault(packageName.substringAfterLast('.').replaceFirstChar { it.uppercase() })
        }
    }
}
