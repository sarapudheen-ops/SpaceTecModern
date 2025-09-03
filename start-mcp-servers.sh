#!/bin/bash

# MCP Server Startup Script for SpaceTec Modern
echo "Building SpaceTecModern project..."

# Build the project
./gradlew build
if [ $? -ne 0 ]; then
    echo "Build failed. Exiting."
    exit 1
fi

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

# Start Permamind MCP Server
echo "Starting Permamind server..."
NODE_ENV=development ARWEAVE_NETWORK=local npx permamind --port 3001 > mcp-logs/permamind.log 2>&1 &
PERMAMIND_PID=$!
echo "Permamind started with PID: $PERMAMIND_PID"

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
[ ! -z "$PERMAMIND_PID" ] && echo "- Permamind: $PERMAMIND_PID"

echo "All MCP servers started successfully!"
echo "Access the diagnostic interface at http://localhost:3000"
