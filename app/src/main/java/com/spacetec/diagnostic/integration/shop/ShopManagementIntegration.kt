package com.spacetec.diagnostic.integration.shop

import android.content.Context
import com.google.gson.Gson
import com.spacetec.diagnostic.database.SpaceTecDatabase
import com.spacetec.diagnostic.integration.models.*
import com.spacetec.diagnostic.utils.PreferenceManager
import java.util.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import timber.log.Timber

class ShopManagementIntegration(private val context: Context) {

    private val database = SpaceTecDatabase.getDatabase(context)
    private val preferenceManager = PreferenceManager(context)
    private val gson = Gson()

    private val _shopInfo = MutableStateFlow<ShopInfo?>(null)
    val shopInfo: StateFlow<ShopInfo?> = _shopInfo

    private val _serviceOrders = MutableStateFlow<List<ServiceOrder>>(emptyList())
    val serviceOrders: StateFlow<List<ServiceOrder>> = _serviceOrders

    private val _customers = MutableStateFlow<List<Customer>>(emptyList())
    val customers: StateFlow<List<Customer>> = _customers

    private val _integrationStatus = MutableStateFlow<IntegrationStatus?>(null)
    val integrationStatus: StateFlow<IntegrationStatus?> = _integrationStatus

    init {
        _shopInfo.value = loadShopInfo()
        loadServiceOrders()
        loadCustomers()
        updateIntegrationStatus()
    }

    private fun loadShopInfo(): ShopInfo? {
        // Load from preferences or use default
        val savedShopInfo = preferenceManager.getString("shop_info", null)
        return if (savedShopInfo != null) {
            gson.fromJson(
                savedShopInfo,
                ShopInfo::class.java
            )
        } else {
            // Default shop info
            ShopInfo(
                shopId = UUID.randomUUID().toString(),
                name = "SpaceTec Auto Diagnostics",
                address = "123 Main Street, Anytown, USA",
                phone = "+1 (555) 123-4567",
                email = "info@spacetec.com",
                businessHours = mapOf(
                    "Monday" to "8:00 AM - 6:00 PM",
                    "Tuesday" to "8:00 AM - 6:00 PM",
                    "Wednesday" to "8:00 AM - 6:00 PM",
                    "Thursday" to "8:00 AM - 6:00 PM",
                    "Friday" to "8:00 AM - 6:00 PM",
                    "Saturday" to "9:00 AM - 3:00 PM",
                    "Sunday" to "Closed"
                )
            )
        }
    }

    private fun loadServiceOrders() {
        // In production, load from database
        _serviceOrders.value = emptyList()
    }

    private fun loadCustomers() {
        // In production, load from database
        _customers.value = emptyList()
    }

    private fun updateIntegrationStatus() {
        _integrationStatus.value = IntegrationStatus(
            serviceName = "Shop Management",
            isConnected = true, // Would check actual connection
            lastSync = Date(),
            pendingSync = 0,
            errors = emptyList()
        )
    }

    suspend fun createServiceOrder(
        customerId: String,
        vehicleId: String,
        vin: String,
        serviceType: ServiceType,
        scheduledDate: Date? = null,
        notes: String? = null
    ): ServiceOrder = withContext(Dispatchers.IO) {
        val order = ServiceOrder(
            orderId = UUID.randomUUID().toString(),
            customerId = customerId,
            vehicleId = vehicleId,
            vin = vin,
            serviceType = serviceType,
            status = OrderStatus.PENDING,
            createdDate = Date(),
            scheduledDate = scheduledDate,
            completedDate = null,
            technician = null,
            notes = notes,
            diagnosticReportId = null,
            estimatedCost = null,
            actualCost = null
        )

        // Add to local list
        _serviceOrders.value = _serviceOrders.value + order

        // In production, save to database and sync with cloud
        saveServiceOrderToDatabase(order)

        order
    }

    suspend fun updateServiceOrder(orderId: String, updates: Map<String, Any>) = withContext(Dispatchers.IO) {
        _serviceOrders.value = _serviceOrders.value.map { order ->
            if (order.orderId == orderId) {
                // Apply updates
                var updatedOrder = order
                updates.forEach { (key, value) ->
                    updatedOrder = when (key) {
                        "status" -> order.copy(status = value as OrderStatus)
                        "technician" -> order.copy(technician = value as String?)
                        "completedDate" -> order.copy(completedDate = value as Date?)
                        "diagnosticReportId" -> order.copy(diagnosticReportId = value as String?)
                        "estimatedCost" -> order.copy(estimatedCost = value as Double?)
                        "actualCost" -> order.copy(actualCost = value as Double?)
                        "notes" -> order.copy(notes = value as String?)
                        else -> order
                    }
                }
                updatedOrder
            } else {
                order
            }
        }
    }

    suspend fun createCustomer(
        name: String,
        email: String,
        phone: String,
        address: String? = null
    ): Customer = withContext(Dispatchers.IO) {
        val customer = Customer(
            customerId = UUID.randomUUID().toString(),
            name = name,
            email = email,
            phone = phone,
            address = address,
            vehicles = emptyList(),
            serviceHistory = emptyList()
        )

        _customers.value = _customers.value + customer

        // In production, save to database
        saveCustomerToDatabase(customer)

        customer
    }

    suspend fun linkVehicleToCustomer(customerId: String, vehicleId: String) = withContext(Dispatchers.IO) {
        _customers.value = _customers.value.map { customer ->
            if (customer.customerId == customerId) {
                customer.copy(vehicles = customer.vehicles + vehicleId)
            } else {
                customer
            }
        }
    }

    suspend fun searchCustomers(query: String): List<Customer> = withContext(Dispatchers.IO) {
        _customers.value.filter { customer ->
            customer.name.contains(query, ignoreCase = true) ||
                customer.email.contains(query, ignoreCase = true) ||
                customer.phone.contains(query, ignoreCase = true)
        }
    }

    suspend fun getServiceOrdersByStatus(status: OrderStatus): List<ServiceOrder> = withContext(Dispatchers.IO) {
        _serviceOrders.value.filter { it.status == status }
    }

    suspend fun getServiceOrdersByCustomer(customerId: String): List<ServiceOrder> = withContext(Dispatchers.IO) {
        _serviceOrders.value.filter { it.customerId == customerId }
    }

    suspend fun getServiceOrdersByVehicle(vehicleId: String): List<ServiceOrder> = withContext(Dispatchers.IO) {
        _serviceOrders.value.filter { it.vehicleId == vehicleId }
    }

    suspend fun generateInvoice(orderId: String): Invoice {
        val order = _serviceOrders.value.find { it.orderId == orderId }
            ?: throw IllegalArgumentException("Order not found")

        val customer = _customers.value.find { it.customerId == order.customerId }
            ?: throw IllegalArgumentException("Customer not found")

        return Invoice(
            invoiceId = UUID.randomUUID().toString(),
            orderId = orderId,
            customerId = customer.customerId,
            customerName = customer.name,
            invoiceDate = Date(),
            dueDate = Date(System.currentTimeMillis() + 30 * 24 * 60 * 60 * 1000L), // 30 days
            items = emptyList(), // Would be populated with actual service items
            subtotal = order.actualCost ?: order.estimatedCost ?: 0.0,
            tax = (order.actualCost ?: order.estimatedCost ?: 0.0) * 0.08, // 8% tax
            total = (order.actualCost ?: order.estimatedCost ?: 0.0) * 1.08,
            status = InvoiceStatus.PENDING
        )
    }

    suspend fun exportServiceOrders(format: ExportFormat): ByteArray = withContext(Dispatchers.IO) {
        when (format) {
            ExportFormat.CSV -> exportOrdersToCSV()
            ExportFormat.JSON -> exportOrdersToJSON()
            ExportFormat.EXCEL -> exportOrdersToExcel()
        }
    }

    private fun exportOrdersToCSV(): ByteArray {
        val csv = StringBuilder()
        csv.append(
            "Order ID,Customer ID,Vehicle ID,VIN,Service Type,Status,Created Date,Scheduled Date,Completed Date,Technician,Estimated Cost,Actual Cost\n"
        )

        _serviceOrders.value.forEach { order ->
            csv.append("${order.orderId},")
            csv.append("${order.customerId},")
            csv.append("${order.vehicleId},")
            csv.append("${order.vin},")
            csv.append("${order.serviceType},")
            csv.append("${order.status},")
            csv.append("${order.createdDate},")
            csv.append("${order.scheduledDate ?: ""},")
            csv.append("${order.completedDate ?: ""},")
            csv.append("${order.technician ?: ""},")
            csv.append("${order.estimatedCost ?: ""},")
            csv.append("${order.actualCost ?: ""}\n")
        }

        return csv.toString().toByteArray()
    }

    private fun exportOrdersToJSON(): ByteArray {
        return gson.toJson(_serviceOrders.value).toByteArray()
    }

    private fun exportOrdersToExcel(): ByteArray {
        // Would use Apache POI to create Excel file
        // For now, return CSV as placeholder
        return exportOrdersToCSV()
    }

    suspend fun syncWithExternalSystem(systemType: ShopSystemType): SyncResult = withContext(Dispatchers.IO) {
        try {
            // In production, implement actual sync with external systems
            when (systemType) {
                ShopSystemType.SHOP_WARE -> syncWithShopWare()
                ShopSystemType.MITCHELL_REPAIR_CENTER -> syncWithMitchellRepairCenter()
                ShopSystemType.ALL_DATA_MANAGE -> syncWithAllDataManage()
                ShopSystemType.CUSTOM_API -> syncWithCustomAPI()
            }

            SyncResult(
                success = true,
                syncedItems = _serviceOrders.value.size,
                failedItems = 0,
                errors = emptyList()
            )
        } catch (e: Exception) {
            Timber.e(e, "Error syncing with $systemType")
            SyncResult(
                success = false,
                syncedItems = 0,
                failedItems = _serviceOrders.value.size,
                errors = listOf(
                    SyncError(
                        itemId = "",
                        errorType = "SYNC_FAILED",
                        message = e.message ?: "Unknown error"
                    )
                )
            )
        }
    }

    private suspend fun syncWithShopWare() {
        // Implement Shop-Ware specific sync
    }

    private suspend fun syncWithMitchellRepairCenter() {
        // Implement Mitchell RepairCenter specific sync
    }

    private suspend fun syncWithAllDataManage() {
        // Implement AllData Manage specific sync
    }

    private suspend fun syncWithCustomAPI() {
        // Implement custom API sync
    }

    private suspend fun saveServiceOrderToDatabase(order: ServiceOrder) {
        // Save to Room database
    }

    private suspend fun saveCustomerToDatabase(customer: Customer) {
        // Save to Room database
    }

    fun updateShopInfo(shopInfo: ShopInfo) {
        _shopInfo.value = shopInfo
        preferenceManager.putString("shop_info", gson.toJson(shopInfo))
    }

    data class Invoice(
        val invoiceId: String,
        val orderId: String,
        val customerId: String,
        val customerName: String,
        val invoiceDate: Date,
        val dueDate: Date,
        val items: List<InvoiceItem>,
        val subtotal: Double,
        val tax: Double,
        val total: Double,
        val status: InvoiceStatus
    )

    data class InvoiceItem(
        val description: String,
        val quantity: Int,
        val unitPrice: Double,
        val total: Double
    )

    enum class InvoiceStatus {
        PENDING,
        SENT,
        PAID,
        OVERDUE,
        CANCELLED
    }

    enum class ExportFormat {
        CSV,
        JSON,
        EXCEL
    }

    enum class ShopSystemType {
        SHOP_WARE,
        MITCHELL_REPAIR_CENTER,
        ALL_DATA_MANAGE,
        CUSTOM_API
    }

    fun setIntegrationEnabled(enabled: Boolean) {
        preferenceManager.putBoolean("shop_integration_enabled", enabled)
        Timber.d("Shop integration set to: $enabled")
        updateIntegrationStatus()
    }

    fun setInventorySyncEnabled(enabled: Boolean) {
        preferenceManager.putBoolean("inventory_sync_enabled", enabled)
        Timber.d("Inventory sync set to: $enabled")
        updateIntegrationStatus()
    }

    fun isIntegrationEnabled(): Boolean {
        return preferenceManager.getBoolean("shop_integration_enabled", false)
    }

    fun isInventorySyncEnabled(): Boolean {
        return preferenceManager.getBoolean("inventory_sync_enabled", false)
    }
}
