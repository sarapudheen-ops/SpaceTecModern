package com.spacetec.diagnostic.integration.cloud

import android.content.Context
import com.google.gson.Gson
import com.spacetec.diagnostic.integration.models.*
import com.spacetec.diagnostic.utils.PreferenceManager
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import timber.log.Timber

class CloudServiceManager(private val context: Context) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val gson = Gson()
    private val preferenceManager = PreferenceManager(context)

    private val _syncStatus = MutableStateFlow<SyncResult?>(null)
    val syncStatus: StateFlow<SyncResult?> = _syncStatus

    private val _cloudServices = MutableStateFlow<List<CloudServiceConfig>>(emptyList())
    val cloudServices: StateFlow<List<CloudServiceConfig>> = _cloudServices

    companion object {
        private const val PREF_CLOUD_SERVICES = "cloud_services"
        private const val DEFAULT_CLOUD_ENDPOINT = "https://api.spacetec.com/v1"
    }

    init {
        loadCloudServices()
    }

    private fun loadCloudServices() {
        val services = listOf(
            CloudServiceConfig(
                serviceId = "spacetec_cloud",
                serviceName = "SpaceTec Cloud",
                endpoint = DEFAULT_CLOUD_ENDPOINT,
                isEnabled = true
            ),
            CloudServiceConfig(
                serviceId = "diagnostics_backup",
                serviceName = "Diagnostics Backup Service",
                endpoint = "$DEFAULT_CLOUD_ENDPOINT/backup",
                isEnabled = true
            ),
            CloudServiceConfig(
                serviceId = "parts_database",
                serviceName = "Parts Database Service",
                endpoint = "$DEFAULT_CLOUD_ENDPOINT/parts",
                isEnabled = true
            ),
            CloudServiceConfig(
                serviceId = "technical_support",
                serviceName = "Technical Support Service",
                endpoint = "$DEFAULT_CLOUD_ENDPOINT/support",
                isEnabled = true
            )
        )
        _cloudServices.value = services
    }

    suspend fun uploadDiagnosticData(data: CloudDiagnosticData): ApiResponse<String> = withContext(Dispatchers.IO) {
        val service = getEnabledService("spacetec_cloud")
        if (service == null) {
            return@withContext ApiResponse(
                success = false,
                error = ApiError("SERVICE_DISABLED", "Cloud service is disabled"),
                statusCode = 0
            )
        }

        try {
            val json = gson.toJson(data)
            val body = json.toRequestBody("application/json".toMediaType())

            val request = Request.Builder()
                .url("${service.endpoint}/diagnostics/upload")
                .post(body)
                .addHeader("Content-Type", "application/json")
                .apply {
                    service.apiKey?.let { addHeader("X-API-Key", it) }
                }
                .build()

            val response = client.newCall(request).execute()

            if (response.isSuccessful) {
                val responseBody = response.body?.string()
                ApiResponse(
                    success = true,
                    data = responseBody,
                    statusCode = response.code
                )
            } else {
                ApiResponse(
                    success = false,
                    error = ApiError(
                        code = "UPLOAD_FAILED",
                        message = "Failed to upload diagnostic data",
                        details = mapOf("status" to response.code)
                    ),
                    statusCode = response.code
                )
            }
        } catch (e: IOException) {
            Timber.e(e, "Network error uploading diagnostic data")
            ApiResponse(
                success = false,
                error = ApiError(
                    code = "NETWORK_ERROR",
                    message = "Network error: ${e.message}"
                ),
                statusCode = 0
            )
        } catch (e: Exception) {
            Timber.e(e, "Error uploading diagnostic data")
            ApiResponse(
                success = false,
                error = ApiError(
                    code = "UNKNOWN_ERROR",
                    message = "Error: ${e.message}"
                ),
                statusCode = 0
            )
        }
    }

    suspend fun syncData(syncRequest: SyncRequest): SyncResult = withContext(Dispatchers.IO) {
        val service = getEnabledService("spacetec_cloud")
        if (service == null) {
            return@withContext SyncResult(
                success = false,
                syncedItems = 0,
                failedItems = 1,
                errors = listOf(SyncError("", "SERVICE_DISABLED", "Cloud service is disabled"))
            )
        }

        val endpoint = when (syncRequest.dataType) {
            DataType.DIAGNOSTIC_REPORT -> "/sync/diagnostics"
            DataType.SERVICE_ORDER -> "/sync/orders"
            DataType.INVENTORY -> "/sync/inventory"
            DataType.CUSTOMER -> "/sync/customers"
            DataType.VEHICLE -> "/sync/vehicles"
        }

        try {
            val json = gson.toJson(syncRequest)
            val body = json.toRequestBody("application/json".toMediaType())

            val request = Request.Builder()
                .url("${service.endpoint}$endpoint")
                .post(body)
                .addHeader("Content-Type", "application/json")
                .apply {
                    service.apiKey?.let { addHeader("X-API-Key", it) }
                }
                .build()

            val response = client.newCall(request).execute()

            if (response.isSuccessful) {
                val responseBody = response.body?.string()
                val syncResult = gson.fromJson(responseBody, SyncResult::class.java)
                _syncStatus.value = syncResult
                syncResult
            } else {
                val errorResult = SyncResult(
                    success = false,
                    syncedItems = 0,
                    failedItems = 1,
                    errors = listOf(
                        SyncError(
                            itemId = "",
                            errorType = "SYNC_FAILED",
                            message = "Sync failed with status ${response.code}"
                        )
                    )
                )
                _syncStatus.value = errorResult
                errorResult
            }
        } catch (e: Exception) {
            Timber.e(e, "Error syncing data")
            val errorResult = SyncResult(
                success = false,
                syncedItems = 0,
                failedItems = 1,
                errors = listOf(
                    SyncError(
                        itemId = "",
                        errorType = "EXCEPTION",
                        message = e.message ?: "Unknown error"
                    )
                )
            )
            _syncStatus.value = errorResult
            errorResult
        }
    }

    suspend fun downloadVehicleDatabase(): ApiResponse<ByteArray> = withContext(Dispatchers.IO) {
        val service = getEnabledService("spacetec_cloud")
        if (service == null) {
            return@withContext ApiResponse(
                success = false,
                error = ApiError("SERVICE_DISABLED", "Cloud service is disabled"),
                statusCode = 0
            )
        }

        try {
            val request = Request.Builder()
                .url("${service.endpoint}/database/vehicles/latest")
                .get()
                .apply {
                    service.apiKey?.let { addHeader("X-API-Key", it) }
                }
                .build()

            val response = client.newCall(request).execute()

            if (response.isSuccessful) {
                val data = response.body?.bytes()
                ApiResponse(
                    success = true,
                    data = data,
                    statusCode = response.code
                )
            } else {
                ApiResponse(
                    success = false,
                    error = ApiError(
                        code = "DOWNLOAD_FAILED",
                        message = "Failed to download vehicle database"
                    ),
                    statusCode = response.code
                )
            }
        } catch (e: Exception) {
            Timber.e(e, "Error downloading vehicle database")
            ApiResponse(
                success = false,
                error = ApiError(
                    code = "DOWNLOAD_ERROR",
                    message = e.message ?: "Unknown error"
                ),
                statusCode = 0
            )
        }
    }

    suspend fun checkForUpdates(): ApiResponse<UpdateInfo> = withContext(Dispatchers.IO) {
        val service = getEnabledService("spacetec_cloud")
        if (service == null) {
            return@withContext ApiResponse(
                success = false,
                error = ApiError("SERVICE_DISABLED", "Cloud service is disabled"),
                statusCode = 0
            )
        }

        try {
            val request = Request.Builder()
                .url("${service.endpoint}/updates/check")
                .get()
                .apply {
                    service.apiKey?.let { addHeader("X-API-Key", it) }
                }
                .build()

            val response = client.newCall(request).execute()

            if (response.isSuccessful) {
                val responseBody = response.body?.string()
                val updateInfo = gson.fromJson(responseBody, UpdateInfo::class.java)
                ApiResponse(
                    success = true,
                    data = updateInfo,
                    statusCode = response.code
                )
            } else {
                ApiResponse(
                    success = false,
                    error = ApiError(
                        code = "UPDATE_CHECK_FAILED",
                        message = "Failed to check for updates"
                    ),
                    statusCode = response.code
                )
            }
        } catch (e: Exception) {
            Timber.e(e, "Error checking for updates")
            ApiResponse(
                success = false,
                error = ApiError(
                    code = "UPDATE_ERROR",
                    message = e.message ?: "Unknown error"
                ),
                statusCode = 0
            )
        }
    }

    fun enableService(serviceId: String) {
        _cloudServices.value = _cloudServices.value.map { service ->
            if (service.serviceId == serviceId) {
                service.copy(isEnabled = true)
            } else {
                service
            }
        }
    }

    fun disableService(serviceId: String) {
        _cloudServices.value = _cloudServices.value.map { service ->
            if (service.serviceId == serviceId) {
                service.copy(isEnabled = false)
            } else {
                service
            }
        }
    }

    fun updateServiceConfig(serviceId: String, config: CloudServiceConfig) {
        _cloudServices.value = _cloudServices.value.map { service ->
            if (service.serviceId == serviceId) {
                config
            } else {
                service
            }
        }
    }

    private fun getEnabledService(serviceId: String): CloudServiceConfig? {
        return _cloudServices.value.find { it.serviceId == serviceId && it.isEnabled }
    }

    data class UpdateInfo(
        val currentVersion: String,
        val latestVersion: String,
        val updateAvailable: Boolean,
        val updateUrl: String?,
        val releaseNotes: String?,
        val isMandatory: Boolean = false
    )
}
