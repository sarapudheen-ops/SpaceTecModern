#!/bin/bash

echo "=================================================="
echo "SpaceTecModern Working MCP Server Startup"
echo "=================================================="

# Stop any existing servers first
./stop-mcp-servers.sh 2>/dev/null || true
sleep 2

# Create necessary directories
mkdir -p mcp-logs knowledge-memory

echo ""
echo "🚀 Starting working MCP servers..."
echo "=================================="

# Function to start server with logging
start_mcp_server() {
    local name=$1
    local command=$2
    local log_file="mcp-logs/${name}.log"
    
    echo "Starting $name server..."
    
    # Clear previous log
    > "$log_file"
    
    # Start server in background
    bash -c "$command" > "$log_file" 2>&1 &
    local pid=$!
    
    echo "  → Started with PID: $pid"
    
    # Give server time to initialize
    sleep 2
    
    # Check if still running
    if kill -0 $pid 2>/dev/null; then
        echo "  ✅ $name server is running"
        echo $pid > "mcp-logs/${name}.pid"
    else
        echo "  ❌ $name server failed to start"
        echo "     Check log: tail -f $log_file"
        return 1
    fi
}

# Start Git MCP Server (this one was working)
start_mcp_server "git" "npx @cyanheads/git-mcp-server"

# Start Filesystem MCP Server with proper arguments
start_mcp_server "filesystem" "npx @modelcontextprotocol/server-filesystem ./app/src ./assets ./docs"

# Start Fetch MCP Server  
start_mcp_server "fetch" "npx fetch-mcp"

# Start Debugger MCP Server
start_mcp_server "debugger" "npx @bloopai/debugger-mcp --project-root ./ --language java,kotlin --debug-port 5005"

# Start SQLite MCP Server (create database first if needed)
DB_PATH="./automotive-diagnostics.db"
if [ ! -f "$DB_PATH" ]; then
    echo "Creating SQLite database..."
    sqlite3 "$DB_PATH" "CREATE TABLE IF NOT EXISTS diagnostic_sessions (id INTEGER PRIMARY KEY, session_id TEXT UNIQUE, created_at DATETIME DEFAULT CURRENT_TIMESTAMP);"
fi
start_mcp_server "sqlite" "npx mcp-sqlite --db-path $DB_PATH"

# Try GitHub MCP Server
start_mcp_server "github" "npx @coretext-ai/github-mcp-server"

echo ""
echo "📊 Server Status Summary:"
echo "========================"
./monitor-mcp-status.sh

echo ""
echo "📝 Available Commands:"
echo "====================="
echo "  ./monitor-mcp-status.sh  - Check server status"
echo "  ./stop-mcp-servers.sh    - Stop all servers"
echo "  ./start-working-mcp.sh   - Restart all servers"
echo ""
echo "💡 To add API keys for additional services:"
echo "   Edit .env file and add:"
echo "   BRAVE_API_KEY=your_key_here"
echo "   POSTGRES_PASSWORD=your_password_here"
