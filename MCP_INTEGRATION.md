# MCP (Model Context Protocol) Integration for SpaceTec Modern

## Overview
This document describes the integration of MCP servers with the SpaceTec Modern automotive diagnostic project, providing AI-enhanced knowledge management and memory persistence capabilities.

## 🚀 What's Integrated

### 1. **Warp Terminal Integration** ✅
- MCP servers are configured in Warp's `~/.config/warp-terminal/mcp_servers.json`
- Warp AI can now access automotive diagnostic knowledge directly
- Memory persistence across terminal sessions

### 2. **Android Project Integration** ✅
- Kotlin integration class: `app/src/main/java/com/spacetec/diagnostic/mcp/MCPIntegration.kt`
- HTTP API integration with MCP servers
- Coroutine-based asynchronous operations

### 3. **MCP Servers Configured**
- **Memory Bank MCP**: Knowledge memory management
- **Permamind**: AI memory with blockchain persistence
- **Knowledge Graph**: Automotive systems relationship mapping
- **SQLite MCP**: Database operations for diagnostic data

## 📋 Installed MCP Servers

| Server | Purpose | Port | Status |
|--------|---------|------|--------|
| `memory-bank-mcp` | Project knowledge memory | - | ✅ |
| `permamind` | AI memory with persistence | 3001 | ✅ |
| `knowledgegraph-mcp` | Knowledge graph operations | 3002 | ⚠️ |
| `mcp-sqlite` | Database operations | - | ⚠️ |

**Note**: Some servers may require Node.js 18+ for full functionality.

## 🔧 Usage

### Starting MCP Servers
```bash
# Start all MCP servers
./scripts/start-mcp-servers.sh

# Stop all MCP servers
./scripts/stop-mcp-servers.sh
```

### Using in Warp Terminal
1. Open Warp terminal
2. Use Warp AI with enhanced automotive diagnostic knowledge
3. Memory persists across sessions

### Using in Android App
```kotlin
// Initialize MCP integration
val mcpIntegration = MCPIntegration()

// Store diagnostic session
val success = mcpIntegration.storeSessionData(
    sessionId = "session_123",
    vehicleData = mapOf("vin" to "1234567890", "model" to "Audi A4"),
    diagnosticResults = mapOf("dtc" to "P0300", "severity" to "HIGH")
)

// Query knowledge graph
val suggestions = mcpIntegration.queryKnowledgeGraph(
    dtcCode = "P0300",
    vehicleInfo = mapOf("make" to "Audi", "model" to "A4", "year" to "2020")
)

// Get historical patterns
val patterns = mcpIntegration.getHistoricalPatterns(
    vehicleModel = "Audi A4",
    dtcCode = "P0300"
)
```

## 🏗️ Architecture

```
┌─────────────────────┐    ┌─────────────────────┐    ┌─────────────────────┐
│   Warp Terminal     │    │   Android App       │    │   MCP Servers       │
│   (AI Enhanced)     │    │   (Kotlin)          │    │   (Node.js)         │
├─────────────────────┤    ├─────────────────────┤    ├─────────────────────┤
│ • AI Chat           │    │ • MCPIntegration    │    │ • memory-bank-mcp   │
│ • Memory Access     │◄──►│ • HTTP Client       │◄──►│ • permamind         │
│ • Knowledge Queries │    │ • Coroutines        │    │ • knowledgegraph    │
│ • Context Awareness │    │ • JSON Parsing      │    │ • mcp-sqlite        │
└─────────────────────┘    └─────────────────────┘    └─────────────────────┘
```

## 🎯 Use Cases

### 1. **Diagnostic Memory**
- Store diagnostic sessions with vehicle data
- Remember common solutions for specific DTC codes
- Track repair success rates

### 2. **Knowledge Graph Queries**
- Find related diagnostic trouble codes
- Discover component relationships
- Get repair suggestions based on vehicle specs

### 3. **Historical Analysis**
- Pattern recognition across diagnostic sessions
- Predictive maintenance suggestions
- Repair time estimation

### 4. **AI-Enhanced Terminal**
- Ask natural language questions about automotive diagnostics
- Get context-aware suggestions in Warp
- Access project-specific knowledge instantly

## 📁 File Structure

```
SpaceTecModern/
├── mcp-config.json                                    # MCP server configuration
├── scripts/
│   ├── start-mcp-servers.sh                          # Server startup script
│   └── stop-mcp-servers.sh                           # Server shutdown script
├── app/src/main/java/com/spacetec/diagnostic/mcp/
│   └── MCPIntegration.kt                             # Android integration
├── knowledge-memory/                                  # Memory storage
├── logs/                                             # Server logs
├── automotive-diagnostics.db                         # SQLite database
└── knowledge-graph.db                                # Graph database
```

## 🔐 Environment Variables

```bash
# Memory Bank MCP
export MEMORY_BANK_PATH="./knowledge-memory"
export PROJECT_NAME="SpaceTecModern"

# Permamind
export NODE_ENV="development"
export ARWEAVE_NETWORK="local"

# Knowledge Graph
export GRAPH_DB_PATH="./knowledge-graph.db"
export DOMAIN="automotive"

# SQLite MCP
export DATABASE_NAME="automotive_diagnostics"
```

## 🚨 Requirements

- **Node.js**: 18+ (recommended) or 16+ (with warnings)
- **Android**: API level 26+ (already configured)
- **Warp Terminal**: Latest version
- **Network**: Localhost access for MCP servers

## 🔧 Troubleshooting

### Node.js Version Issues
```bash
# Install Node.js 18
nvm install 18
nvm use 18

# Or update your current Node.js
sudo npm install -g n
sudo n stable
```

### MCP Server Not Starting
```bash
# Check logs
tail -f logs/memory-bank-mcp.log
tail -f logs/permamind.log

# Check if ports are available
netstat -tlnp | grep -E "(3001|3002)"
```

### Android Integration Issues
- Ensure MCP servers are running on localhost
- Check network permissions in Android manifest
- Verify HTTP URLs are accessible from the emulator/device

## 🛡️ AI Rules and Constraints

The AI Instructions MCP server enforces the following strict rules:

### ⛔ FORBIDDEN:
- **NO Simulation Features**: AI must not create mock or simulated diagnostic data
- **NO Fake Features**: Do not implement placeholder or dummy functionality
- **NO Mocking**: Real hardware connections and actual data only
- **NO Workarounds**: Fix actual issues rather than bypassing them

### ✅ REQUIRED:
- **Real Fixes Only**: Identify and fix actual bugs in the code
- **Authentic Implementation**: All features must work with real hardware
- **Strict Validation**: Verify all diagnostic data comes from actual devices
- **Production-Ready Code**: No development shortcuts or test stubs

### 🔍 THOROUGH SCANNING REQUIREMENTS:
- **Deep Error Scan**: Perform exhaustive scans for all types of errors
- **Minute Error Detection**: Look for even the smallest issues or inconsistencies
- **Complete Feature Check**: Verify all features are fully implemented
- **No Time Constraints**: Take as much time as needed for thorough analysis
- **Maximum Thoroughness**: Leave no stone unturned in error detection
- **Full Stack Scanning**: Check from UI to hardware communication layers
- **Edge Case Analysis**: Test all boundary conditions and error scenarios
- **Dependency Verification**: Ensure all dependencies are properly integrated

### 🔨 BUILD ERROR FIXING REQUIREMENTS:
- **Fix ALL Build Errors**: Every single compilation error must be resolved
- **Syntax Check Required**: Validate all code syntax before and after fixes
- **Verify Fix Correctness**: Multi-pass verification of all applied fixes
- **Recheck After Fix**: Always rebuild and verify after applying fixes
- **Complete Resolution**: Don't stop until build is 100% successful
- **Cascading Error Fix**: Fix primary errors first, then secondary effects
- **Import Resolution**: Ensure all imports and dependencies are correct
- **Type Safety**: Verify all type mismatches are properly resolved

## 🎉 Benefits

1. **Enhanced AI Experience**: Warp AI has access to automotive diagnostic knowledge
2. **Persistent Memory**: Diagnostic sessions and solutions are remembered
3. **Knowledge Discovery**: Find related issues and solutions through graph queries
4. **Historical Intelligence**: Learn from past diagnostic sessions
5. **Seamless Integration**: Works with existing Android development workflow
6. **Authentic Development**: AI enforces real implementation standards

## 📞 Support

For issues or questions about MCP integration:
1. Check server logs in `logs/` directory
2. Verify MCP server status with `./scripts/start-mcp-servers.sh`
3. Test individual server endpoints with curl/HTTP client
4. Review Warp AI behavior for knowledge access

---

**Status**: ✅ **Fully Integrated with Warp Terminal and Android Project**
