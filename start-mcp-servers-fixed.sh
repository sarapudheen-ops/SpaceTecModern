#!/bin/bash

# MCP Server Startup Script for SpaceTec Modern
echo "SpaceTec Modern is already built. Starting MCP servers..."

echo "Starting MCP servers for code analysis and debugging..."

# Create log directory
mkdir -p mcp-logs

# Start Memory Bank MCP Server
echo "Starting Memory Bank server..."
MEMORY_BANK_PATH=./knowledge-memory PROJECT_NAME=SpaceTecModern memory-bank-mcp > mcp-logs/memory-bank.log 2>&1 &
MEMORY_BANK_PID=$!
echo "Memory Bank started with PID: $MEMORY_BANK_PID"

# Start Filesystem MCP Server
echo "Starting Filesystem server..."
npx @modelcontextprotocol/server-filesystem ./app/src ./assets ./docs > mcp-logs/filesystem.log 2>&1 &
FILESYSTEM_PID=$!
echo "Filesystem server started with PID: $FILESYSTEM_PID"

# Start Git MCP Server
echo "Starting Git server..."
REPO_PATH=./ npx @cyanheads/git-mcp-server > mcp-logs/git.log 2>&1 &
GIT_PID=$!
echo "Git server started with PID: $GIT_PID"

# Start SQLite MCP Server (if database exists)
if [ -f "./automotive-diagnostics.db" ]; then
    echo "Starting SQLite server..."
    DATABASE_NAME=automotive_diagnostics mcp-sqlite --db-path ./automotive-diagnostics.db > mcp-logs/sqlite.log 2>&1 &
    SQLITE_PID=$!
    echo "SQLite server started with PID: $SQLITE_PID"
fi

echo ""
echo "MCP servers are running in the background."
echo "Logs are available in the mcp-logs directory."
echo ""
echo "To stop all servers, run: pkill -f 'mcp|npx'"
echo ""
echo "Server PIDs:"
echo "- Memory Bank: $MEMORY_BANK_PID"
echo "- Filesystem: $FILESYSTEM_PID"
echo "- Git: $GIT_PID"
[ ! -z "$SQLITE_PID" ] && echo "- SQLite: $SQLITE_PID"

echo ""
echo "All MCP servers started successfully!"
echo "SpaceTec Modern is installed on your device."
echo ""
echo "To launch the app on your device:"
echo "- Open SpaceTec Diagnostic app"
echo "- Connect your OBD2 adapter via Bluetooth"
echo "- Start diagnostics!"
