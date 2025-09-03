package com.spacetec.diagnostic.mcp

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import timber.log.Timber

/**
 * MCP (Model Context Protocol) Integration for SpaceTec Modern
 * * This class provides integration with MCP servers for knowledge management,
 * memory persistence, and AI-enhanced automotive diagnostics.
 */
class MCPIntegration {

    companion object {
        private const val BASE_URL = "http://localhost"
        private const val PERMAMIND_PORT = 3001
        private const val KNOWLEDGE_GRAPH_PORT = 3002
        private const val TIMEOUT_MS = 10000
    }

    /**
     * Store diagnostic session data in MCP memory
     */
    suspend fun storeSessionData(
        sessionId: String,
        vehicleData: Map<String, Any>,
        diagnosticResults: Map<String, Any>
    ): Boolean = withContext(Dispatchers.IO) {
        try {
            val payload = JSONObject().apply {
                put("sessionId", sessionId)
                put("timestamp", System.currentTimeMillis())
                put("vehicleData", JSONObject(vehicleData))
                put("diagnosticResults", JSONObject(diagnosticResults))
                put("domain", "automotive_diagnostics")
            }

            val response = makeRequest("$BASE_URL:$PERMAMIND_PORT/store", "POST", payload.toString())
            response != null && response.optBoolean("success", false)
        } catch (e: Exception) {
            Timber.e(e, "Failed to store session data in MCP memory")
            false
        }
    }

    /**
     * Query knowledge graph for related diagnostic information
     */
    suspend fun queryKnowledgeGraph(
        dtcCode: String,
        vehicleInfo: Map<String, String>
    ): List<DiagnosticSuggestion> = withContext(Dispatchers.IO) {
        try {
            val query = JSONObject().apply {
                put("dtcCode", dtcCode)
                put("vehicleInfo", JSONObject(vehicleInfo))
                put("queryType", "diagnostic_suggestions")
            }

            val response = makeRequest("$BASE_URL:$KNOWLEDGE_GRAPH_PORT/query", "POST", query.toString())
            response?.let { parseKnowledgeGraphResponse(it) } ?: emptyList()
        } catch (e: Exception) {
            Timber.e(e, "Failed to query knowledge graph")
            emptyList()
        }
    }

    /**
     * Get historical diagnostic patterns from memory
     */
    suspend fun getHistoricalPatterns(
        vehicleModel: String,
        dtcCode: String
    ): List<HistoricalPattern> = withContext(Dispatchers.IO) {
        try {
            val query = JSONObject().apply {
                put("vehicleModel", vehicleModel)
                put("dtcCode", dtcCode)
                put("queryType", "historical_patterns")
            }

            val response = makeRequest("$BASE_URL:$PERMAMIND_PORT/query", "POST", query.toString())
            response?.let { parseHistoricalPatterns(it) } ?: emptyList()
        } catch (e: Exception) {
            Timber.e(e, "Failed to get historical patterns")
            emptyList()
        }
    }

    /**
     * Store OBD-II protocol knowledge
     */
    suspend fun storeOBDKnowledge(
        protocolType: String,
        commands: List<OBDCommand>,
        responses: List<OBDResponse>
    ): Boolean = withContext(Dispatchers.IO) {
        try {
            val knowledge = JSONObject().apply {
                put("protocolType", protocolType)
                put("commands", commands.map { it.toJSON() })
                put("responses", responses.map { it.toJSON() })
                put("timestamp", System.currentTimeMillis())
                put("domain", "obd_protocols")
            }

            val response = makeRequest("$BASE_URL:$KNOWLEDGE_GRAPH_PORT/store", "POST", knowledge.toString())
            response != null && response.optBoolean("success", false)
        } catch (e: Exception) {
            Timber.e(e, "Failed to store OBD knowledge")
            false
        }
    }

    private suspend fun makeRequest(
        url: String,
        method: String,
        body: String? = null
    ): JSONObject? = withContext(Dispatchers.IO) {
        try {
            val connection = URL(url).openConnection() as HttpURLConnection
            connection.apply {
                requestMethod = method
                connectTimeout = TIMEOUT_MS
                readTimeout = TIMEOUT_MS
                setRequestProperty("Content-Type", "application/json")

                if (body != null) {
                    doOutput = true
                    outputStream.use { it.write(body.toByteArray()) }
                }
            }

            val responseCode = connection.responseCode
            if (responseCode == HttpURLConnection.HTTP_OK) {
                val response = connection.inputStream.bufferedReader().use { it.readText() }
                JSONObject(response)
            } else {
                Timber.w("HTTP request failed with code: $responseCode")
                null
            }
        } catch (e: IOException) {
            Timber.e(e, "Network request failed")
            null
        }
    }

    private fun parseKnowledgeGraphResponse(response: JSONObject): List<DiagnosticSuggestion> {
        return try {
            val suggestions = response.getJSONArray("suggestions")
            (0 until suggestions.length()).map { i ->
                val suggestion = suggestions.getJSONObject(i)
                DiagnosticSuggestion(
                    title = suggestion.getString("title"),
                    description = suggestion.getString("description"),
                    severity = suggestion.getString("severity"),
                    confidence = suggestion.getDouble("confidence"),
                    actions = parseActions(suggestion.getJSONArray("actions"))
                )
            }
        } catch (e: Exception) {
            Timber.e(e, "Failed to parse knowledge graph response")
            emptyList()
        }
    }

    private fun parseHistoricalPatterns(response: JSONObject): List<HistoricalPattern> {
        return try {
            val patterns = response.getJSONArray("patterns")
            (0 until patterns.length()).map { i ->
                val pattern = patterns.getJSONObject(i)
                HistoricalPattern(
                    dtcCode = pattern.getString("dtcCode"),
                    frequency = pattern.getInt("frequency"),
                    commonCauses = parseStringArray(pattern.getJSONArray("commonCauses")),
                    avgRepairTime = pattern.getInt("avgRepairTime"),
                    successRate = pattern.getDouble("successRate")
                )
            }
        } catch (e: Exception) {
            Timber.e(e, "Failed to parse historical patterns")
            emptyList()
        }
    }

    private fun parseActions(actionsArray: org.json.JSONArray): List<String> {
        return (0 until actionsArray.length()).map { i ->
            actionsArray.getString(i)
        }
    }

    private fun parseStringArray(array: org.json.JSONArray): List<String> {
        return (0 until array.length()).map { i ->
            array.getString(i)
        }
    }
}

// Data classes for MCP integration
data class DiagnosticSuggestion(
    val title: String,
    val description: String,
    val severity: String,
    val confidence: Double,
    val actions: List<String>
)

data class HistoricalPattern(
    val dtcCode: String,
    val frequency: Int,
    val commonCauses: List<String>,
    val avgRepairTime: Int,
    val successRate: Double
)

data class OBDCommand(
    val pid: String,
    val description: String,
    val unit: String,
    val formula: String
) {
    fun toJSON(): JSONObject {
        return JSONObject().apply {
            put("pid", pid)
            put("description", description)
            put("unit", unit)
            put("formula", formula)
        }
    }
}

data class OBDResponse(
    val pid: String,
    val rawValue: String,
    val interpretedValue: String,
    val timestamp: Long
) {
    fun toJSON(): JSONObject {
        return JSONObject().apply {
            put("pid", pid)
            put("rawValue", rawValue)
            put("interpretedValue", interpretedValue)
            put("timestamp", timestamp)
        }
    }
}
