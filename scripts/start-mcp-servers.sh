#!/bin/bash

# SpaceTec Modern - MCP Servers Startup Script
# This script starts all MCP servers for the automotive diagnostic project

set -e

PROJECT_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$PROJECT_ROOT"

echo "🚀 Starting MCP servers for SpaceTec Modern automotive diagnostic project..."

# Create necessary directories
mkdir -p knowledge-memory
mkdir -p logs

# Function to start a server with logging
start_server() {
    local name=$1
    local command=$2
    local port=$3
    local log_file="logs/${name}.log"
    
    echo "Starting $name..."
    
    if [[ -n "$port" ]]; then
        # Check if port is already in use
        if netstat -tlnp 2>/dev/null | grep ":$port " > /dev/null; then
            echo "⚠️  Port $port already in use for $name - skipping"
            return
        fi
    fi
    
    # Start the server in background
    nohup $command > "$log_file" 2>&1 &
    local pid=$!
    
    echo "✅ $name started (PID: $pid, Log: $log_file)"
    
    # Save PID for cleanup
    echo "$pid" > "logs/${name}.pid"
}

# Start Memory Bank MCP Server
export MEMORY_BANK_PATH="$PROJECT_ROOT/knowledge-memory"
export PROJECT_NAME="SpaceTecModern"
start_server "memory-bank-mcp" "mcp-server-memory-bank"

# Start Permamind AI Memory Server
export NODE_ENV="development"
export ARWEAVE_NETWORK="local"
start_server "permamind" "permamind" "3001"

# Start Knowledge Graph Server (if available)
if command -v knowledgegraph-mcp &> /dev/null; then
    export GRAPH_DB_PATH="$PROJECT_ROOT/knowledge-graph.db"
    export DOMAIN="automotive"
    start_server "knowledge-graph" "knowledgegraph-mcp" "3002"
fi

# Start SQLite MCP Server (if available)
if command -v mcp-sqlite-server &> /dev/null; then
    export DATABASE_NAME="automotive_diagnostics"
    start_server "mcp-sqlite" "mcp-sqlite-server $PROJECT_ROOT/automotive-diagnostics.db"
fi

echo ""
echo "🎉 MCP servers startup complete!"
echo ""
echo "📝 Server logs are available in the logs/ directory"
echo "🔍 To check server status: ./scripts/check-mcp-servers.sh"
echo "🛑 To stop servers: ./scripts/stop-mcp-servers.sh"
echo ""
echo "🔗 Integration with Warp terminal is already configured."
echo "   You can now use Warp AI with automotive diagnostic knowledge!"
