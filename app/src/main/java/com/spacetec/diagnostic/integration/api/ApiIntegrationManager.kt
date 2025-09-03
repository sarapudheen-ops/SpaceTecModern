package com.spacetec.diagnostic.integration.api

import android.content.Context
import com.google.gson.Gson
import com.spacetec.diagnostic.integration.models.*
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import okhttp3.*
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import timber.log.Timber

class ApiIntegrationManager(private val context: Context) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val gson = Gson()

    private val _apiEndpoints = MutableStateFlow<List<ApiEndpoint>>(emptyList())
    val apiEndpoints: StateFlow<List<ApiEndpoint>> = _apiEndpoints

    init {
        loadDefaultEndpoints()
    }

    private fun loadDefaultEndpoints() {
        val endpoints = listOf(
            // OEM APIs
            ApiEndpoint(
                name = "VW Group API",
                url = "https://api.volkswagen.com/vehicle-data/v1",
                method = HttpMethod.GET,
                authentication = AuthenticationType.OAUTH2
            ),
            ApiEndpoint(
                name = "BMW ConnectedDrive",
                url = "https://api.bmw.com/vehicle/v1",
                method = HttpMethod.GET,
                authentication = AuthenticationType.BEARER_TOKEN
            ),
            ApiEndpoint(
                name = "Mercedes-Benz API",
                url = "https://api.mercedes-benz.com/vehicledata/v2",
                method = HttpMethod.GET,
                authentication = AuthenticationType.OAUTH2
            ),

            // Parts Database APIs
            ApiEndpoint(
                name = "AutoZone Parts API",
                url = "https://api.autozone.com/parts/v1",
                method = HttpMethod.GET,
                authentication = AuthenticationType.API_KEY
            ),
            ApiEndpoint(
                name = "NAPA Parts Lookup",
                url = "https://api.napaonline.com/parts/search",
                method = HttpMethod.GET,
                authentication = AuthenticationType.API_KEY
            ),
            ApiEndpoint(
                name = "RockAuto Parts API",
                url = "https://api.rockauto.com/catalog/v1",
                method = HttpMethod.GET,
                authentication = AuthenticationType.API_KEY
            ),

            // Technical Data APIs
            ApiEndpoint(
                name = "Mitchell1 ProDemand",
                url = "https://api.mitchell1.com/prodemand/v1",
                method = HttpMethod.GET,
                authentication = AuthenticationType.BEARER_TOKEN
            ),
            ApiEndpoint(
                name = "AllData API",
                url = "https://api.alldata.com/repair/v1",
                method = HttpMethod.GET,
                authentication = AuthenticationType.API_KEY
            ),
            ApiEndpoint(
                name = "Identifix Direct-Hit",
                url = "https://api.identifix.com/directhit/v1",
                method = HttpMethod.GET,
                authentication = AuthenticationType.API_KEY
            ),

            // Shop Management APIs
            ApiEndpoint(
                name = "Shop-Ware API",
                url = "https://api.shopware.com/v1",
                method = HttpMethod.POST,
                authentication = AuthenticationType.API_KEY
            ),
            ApiEndpoint(
                name = "Mitchell RepairCenter",
                url = "https://api.mitchell1.com/repaircenter/v1",
                method = HttpMethod.POST,
                authentication = AuthenticationType.BEARER_TOKEN
            ),

            // VIN Decoder APIs
            ApiEndpoint(
                name = "NHTSA VIN Decoder",
                url = "https://vpic.nhtsa.dot.gov/api/vehicles/DecodeVin",
                method = HttpMethod.GET,
                authentication = AuthenticationType.NONE
            ),
            ApiEndpoint(
                name = "VIN Audit API",
                url = "https://api.vindecoder.eu/3.2",
                method = HttpMethod.GET,
                authentication = AuthenticationType.API_KEY
            )
        )

        _apiEndpoints.value = endpoints
    }

    suspend fun <T> callApi(
        endpoint: ApiEndpoint,
        pathParams: Map<String, String> = emptyMap(),
        queryParams: Map<String, String> = emptyMap(),
        body: Any? = null,
        responseClass: Class<T>
    ): ApiResponse<T> = withContext(Dispatchers.IO) {
        try {
            // Build URL with path parameters
            var url = endpoint.url
            pathParams.forEach { (key, value) ->
                url = url.replace("{$key}", value)
            }

            // Add query parameters
            val httpUrl = url.toHttpUrlOrNull()
            val urlBuilder = httpUrl?.newBuilder()
            queryParams.forEach { (key, value) ->
                urlBuilder?.addQueryParameter(key, value)
            }

            val finalUrl = urlBuilder?.build()?.toString() ?: url

            // Build request
            val requestBuilder = Request.Builder()
                .url(finalUrl)
                .apply {
                    // Add headers
                    endpoint.headers.forEach { (key, value) ->
                        addHeader(key, value)
                    }

                    // Add authentication
                    when (endpoint.authentication) {
                        AuthenticationType.API_KEY -> {
                            addHeader("X-API-Key", getApiKey(endpoint.name))
                        }
                        AuthenticationType.BEARER_TOKEN -> {
                            addHeader("Authorization", "Bearer ${getBearerToken(endpoint.name)}")
                        }
                        AuthenticationType.BASIC_AUTH -> {
                            val credentials = getBasicAuthCredentials(endpoint.name)
                            val auth = Credentials.basic(credentials.first, credentials.second)
                            addHeader("Authorization", auth)
                        }
                        AuthenticationType.OAUTH2 -> {
                            addHeader("Authorization", "Bearer ${getOAuth2Token(endpoint.name)}")
                        }
                        AuthenticationType.NONE -> {
                            // No authentication needed
                        }
                    }
                }

            // Set method and body
            when (endpoint.method) {
                HttpMethod.GET -> requestBuilder.get()
                HttpMethod.POST -> {
                    val jsonBody = body?.let { gson.toJson(it) } ?: "{}"
                    requestBuilder.post(jsonBody.toRequestBody("application/json".toMediaType()))
                }
                HttpMethod.PUT -> {
                    val jsonBody = body?.let { gson.toJson(it) } ?: "{}"
                    requestBuilder.put(jsonBody.toRequestBody("application/json".toMediaType()))
                }
                HttpMethod.DELETE -> requestBuilder.delete()
                HttpMethod.PATCH -> {
                    val jsonBody = body?.let { gson.toJson(it) } ?: "{}"
                    requestBuilder.patch(jsonBody.toRequestBody("application/json".toMediaType()))
                }
            }

            val response = client.newCall(requestBuilder.build()).execute()

            if (response.isSuccessful) {
                val responseBody = response.body?.string()
                val data = if (responseBody != null && responseClass != Unit::class.java) {
                    gson.fromJson(responseBody, responseClass)
                } else {
                    null
                }

                ApiResponse(
                    success = true,
                    data = data,
                    statusCode = response.code
                )
            } else {
                ApiResponse(
                    success = false,
                    error = ApiError(
                        code = "API_ERROR",
                        message = "API call failed: ${response.message}",
                        details = mapOf("status" to response.code)
                    ),
                    statusCode = response.code
                )
            }
        } catch (e: Exception) {
            Timber.e(e, "Error calling API: ${endpoint.name}")
            ApiResponse(
                success = false,
                error = ApiError(
                    code = "EXCEPTION",
                    message = e.message ?: "Unknown error"
                ),
                statusCode = 0
            )
        }
    }

    suspend fun testApiConnection(endpoint: ApiEndpoint): ApiResponse<Map<String, Any>> {
        return callApi(
            endpoint = endpoint.copy(
                url = endpoint.url + "/health", // Assuming most APIs have a health endpoint
                method = HttpMethod.GET
            ),
            responseClass = Map::class.java as Class<Map<String, Any>>
        )
    }

    fun addCustomEndpoint(endpoint: ApiEndpoint) {
        _apiEndpoints.value = _apiEndpoints.value + endpoint
    }

    fun removeEndpoint(endpointName: String) {
        _apiEndpoints.value = _apiEndpoints.value.filter { it.name != endpointName }
    }

    fun updateEndpoint(endpointName: String, updatedEndpoint: ApiEndpoint) {
        _apiEndpoints.value = _apiEndpoints.value.map { endpoint ->
            if (endpoint.name == endpointName) updatedEndpoint else endpoint
        }
    }

    // Credential management (in production, use secure storage)
    private fun getApiKey(serviceName: String): String {
        return when (serviceName) {
            "AutoZone Parts API" -> "YOUR_AUTOZONE_API_KEY"
            "NAPA Parts Lookup" -> "YOUR_NAPA_API_KEY"
            "RockAuto Parts API" -> "YOUR_ROCKAUTO_API_KEY"
            "AllData API" -> "YOUR_ALLDATA_API_KEY"
            "Shop-Ware API" -> "YOUR_SHOPWARE_API_KEY"
            "VIN Audit API" -> "YOUR_VINAUDIT_API_KEY"
            "Identifix Direct-Hit" -> "YOUR_IDENTIFIX_API_KEY"
            else -> ""
        }
    }

    private fun getBearerToken(serviceName: String): String {
        // In production, implement proper OAuth flow
        return when (serviceName) {
            "BMW ConnectedDrive" -> "YOUR_BMW_TOKEN"
            "Mitchell1 ProDemand" -> "YOUR_MITCHELL1_TOKEN"
            "Mitchell RepairCenter" -> "YOUR_MITCHELL_RC_TOKEN"
            else -> ""
        }
    }

    private fun getBasicAuthCredentials(serviceName: String): Pair<String, String> {
        // In production, use secure storage
        return when (serviceName) {
            // Add service-specific credentials
            else -> Pair("", "")
        }
    }

    private fun getOAuth2Token(serviceName: String): String {
        // In production, implement proper OAuth2 flow
        return when (serviceName) {
            "VW Group API" -> "YOUR_VW_OAUTH_TOKEN"
            "Mercedes-Benz API" -> "YOUR_MB_OAUTH_TOKEN"
            else -> ""
        }
    }

    // Specific API implementations
    suspend fun decodeVIN(vin: String): ApiResponse<VehicleInfo> {
        val endpoint = _apiEndpoints.value.find { it.name == "NHTSA VIN Decoder" }
            ?: return ApiResponse(
                success = false,
                error = ApiError("ENDPOINT_NOT_FOUND", "VIN decoder endpoint not found"),
                statusCode = 0
            )

        return callApi(
            endpoint = endpoint,
            queryParams = mapOf(
                "vin" to vin,
                "format" to "json"
            ),
            responseClass = VehicleInfo::class.java
        )
    }

    suspend fun searchParts(partNumber: String, provider: String = "AutoZone Parts API"): ApiResponse<List<Part>> {
        val endpoint = _apiEndpoints.value.find { it.name == provider }
            ?: return ApiResponse(
                success = false,
                error = ApiError("ENDPOINT_NOT_FOUND", "Parts provider endpoint not found"),
                statusCode = 0
            )

        return callApi(
            endpoint = endpoint,
            queryParams = mapOf("partNumber" to partNumber),
            responseClass = List::class.java as Class<List<Part>>
        )
    }

    data class VehicleInfo(
        val make: String,
        val model: String,
        val year: Int,
        val engineSize: String?,
        val engineType: String?,
        val transmission: String?,
        val drivetrain: String?,
        val vehicleType: String?
    )
}
