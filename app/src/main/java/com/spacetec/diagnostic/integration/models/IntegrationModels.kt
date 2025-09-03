package com.spacetec.diagnostic.integration.models

import java.util.Date

// WiFi Diagnostic Models
data class WiFiDiagnosticResult(
    val ssid: String,
    val signalStrength: Int, // dBm
    val frequency: Int, // MHz
    val channel: Int,
    val security: String,
    val linkSpeed: Int, // Mbps
    val macAddress: String,
    val ipAddress: String?,
    val gateway: String?,
    val dns: List<String>,
    val isConnected: Boolean,
    val timestamp: Date = Date()
)

data class NetworkDiagnostic(
    val type: NetworkType,
    val status: NetworkStatus,
    val bandwidth: Int?, // Mbps
    val latency: Int?, // ms
    val packetLoss: Float?, // percentage
    val diagnosticTests: List<NetworkTest>
)

enum class NetworkType {
    WIFI,
    MOBILE_3G,
    MOBILE_4G,
    MOBILE_5G,
    ETHERNET,
    BLUETOOTH
}

enum class NetworkStatus {
    CONNECTED,
    CONNECTING,
    DISCONNECTED,
    ERROR
}

data class NetworkTest(
    val testName: String,
    val result: TestResult,
    val details: String? = null
)

enum class TestResult {
    PASS,
    FAIL,
    WARNING,
    IN_PROGRESS
}

// Cloud Service Models
data class CloudServiceConfig(
    val serviceId: String,
    val serviceName: String,
    val endpoint: String,
    val apiKey: String? = null,
    val isEnabled: Boolean = true
)

data class CloudDiagnosticData(
    val vehicleId: String,
    val vin: String,
    val diagnosticData: Map<String, Any>,
    val timestamp: Date = Date(),
    val location: LocationData? = null,
    val technicianId: String? = null
)

data class LocationData(
    val latitude: Double,
    val longitude: Double,
    val accuracy: Float? = null
)

// API Integration Models
data class ApiEndpoint(
    val name: String,
    val url: String,
    val method: HttpMethod,
    val headers: Map<String, String> = emptyMap(),
    val authentication: AuthenticationType = AuthenticationType.NONE
)

enum class HttpMethod {
    GET,
    POST,
    PUT,
    DELETE,
    PATCH
}

enum class AuthenticationType {
    NONE,
    API_KEY,
    BEARER_TOKEN,
    BASIC_AUTH,
    OAUTH2
}

data class ApiResponse<T>(
    val success: Boolean,
    val data: T? = null,
    val error: ApiError? = null,
    val statusCode: Int
)

data class ApiError(
    val code: String,
    val message: String,
    val details: Map<String, Any>? = null
)

// Shop Management Integration Models
data class ShopInfo(
    val shopId: String,
    val name: String,
    val address: String,
    val phone: String,
    val email: String,
    val logoUrl: String? = null,
    val businessHours: Map<String, String>
)

data class ServiceOrder(
    val orderId: String,
    val customerId: String,
    val vehicleId: String,
    val vin: String,
    val serviceType: ServiceType,
    val status: OrderStatus,
    val createdDate: Date,
    val scheduledDate: Date?,
    val completedDate: Date?,
    val technician: String?,
    val notes: String?,
    val diagnosticReportId: String?,
    val estimatedCost: Double?,
    val actualCost: Double?
)

enum class ServiceType {
    DIAGNOSTIC,
    MAINTENANCE,
    REPAIR,
    INSPECTION,
    RECALL,
    WARRANTY
}

enum class OrderStatus {
    PENDING,
    IN_PROGRESS,
    WAITING_PARTS,
    COMPLETED,
    CANCELLED,
    INVOICED
}

data class Customer(
    val customerId: String,
    val name: String,
    val email: String,
    val phone: String,
    val address: String?,
    val vehicles: List<String>, // Vehicle IDs
    val serviceHistory: List<String> // Order IDs
)

// Inventory Management Models
data class Part(
    val partId: String,
    val partNumber: String,
    val name: String,
    val description: String?,
    val manufacturer: String,
    val category: PartCategory,
    val quantity: Int,
    val minQuantity: Int,
    val location: String?,
    val cost: Double,
    val retailPrice: Double,
    val suppliers: List<Supplier>
)

enum class PartCategory {
    ENGINE,
    TRANSMISSION,
    BRAKES,
    SUSPENSION,
    ELECTRICAL,
    BODY,
    INTERIOR,
    FLUIDS,
    FILTERS,
    OTHER
}

data class Supplier(
    val supplierId: String,
    val name: String,
    val contact: String,
    val leadTime: Int, // days
    val price: Double
)

data class InventoryTransaction(
    val transactionId: String,
    val partId: String,
    val type: TransactionType,
    val quantity: Int,
    val date: Date,
    val orderId: String? = null,
    val technicianId: String? = null,
    val notes: String? = null
)

enum class TransactionType {
    RECEIVED,
    USED,
    RETURNED,
    ADJUSTED,
    TRANSFERRED
}

// Integration Status
data class IntegrationStatus(
    val serviceName: String,
    val isConnected: Boolean,
    val lastSync: Date?,
    val pendingSync: Int,
    val errors: List<String>
)

// Sync Models
data class SyncRequest(
    val dataType: DataType,
    val action: SyncAction,
    val data: Any,
    val timestamp: Date = Date()
)

enum class DataType {
    DIAGNOSTIC_REPORT,
    SERVICE_ORDER,
    INVENTORY,
    CUSTOMER,
    VEHICLE
}

enum class SyncAction {
    CREATE,
    UPDATE,
    DELETE,
    SYNC_ALL
}

data class SyncResult(
    val success: Boolean,
    val syncedItems: Int,
    val failedItems: Int,
    val errors: List<SyncError>
)

data class SyncError(
    val itemId: String,
    val errorType: String,
    val message: String
)
