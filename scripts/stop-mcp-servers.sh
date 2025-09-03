#!/bin/bash

# SpaceTec Modern - MCP Servers Stop Script
# This script stops all running MCP servers

PROJECT_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$PROJECT_ROOT"

echo "🛑 Stopping MCP servers for SpaceTec Modern..."

# Function to stop a server
stop_server() {
    local name=$1
    local pid_file="logs/${name}.pid"
    
    if [[ -f "$pid_file" ]]; then
        local pid=$(cat "$pid_file")
        if kill -0 "$pid" 2>/dev/null; then
            echo "Stopping $name (PID: $pid)..."
            kill "$pid"
            rm -f "$pid_file"
            echo "✅ $name stopped"
        else
            echo "⚠️  $name was not running"
            rm -f "$pid_file"
        fi
    else
        echo "⚠️  No PID file found for $name"
    fi
}

# Stop all servers
stop_server "memory-bank-mcp"
stop_server "permamind"
stop_server "knowledge-graph"
stop_server "mcp-sqlite"

echo ""
echo "🎉 All MCP servers stopped!"
