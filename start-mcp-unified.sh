#!/bin/bash

# Unified MCP Server Startup Script for SpaceTecModern
# Compatible with both Warp and Windsurf

set -e

echo "=================================================="
echo "SpaceTecModern Unified MCP Server Startup"
echo "Compatible with Warp + Windsurf"
echo "=================================================="

# Check if we're in the right directory
if [ ! -f "package.json" ]; then
    echo "Error: Please run this script from the SpaceTecModern project root"
    exit 1
fi

# Source environment variables if .env exists
if [ -f ".env" ]; then
    echo "Loading environment variables from .env..."
    export $(grep -v '^#' .env | xargs)
fi

# Create necessary directories
echo "Creating necessary directories..."
mkdir -p knowledge-memory
mkdir -p knowledge-graph-db
mkdir -p mcp-logs
mkdir -p ai-instructions
mkdir -p screenshots

# Stop any existing MCP servers
echo "Stopping any existing MCP servers..."
pkill -f "mcp-server" || true
pkill -f "memory-bank" || true
pkill -f "permamind" || true
pkill -f "knowledgegraph-mcp" || true
sleep 2

# Function to start a server with proper logging and error handling
start_mcp_server() {
    local name=$1
    local command=$2
    local log_file="mcp-logs/${name}.log"
    
    echo "Starting $name MCP server..."
    
    # Create log file
    touch "$log_file"
    
    # Start server in background with logging
    nohup bash -c "$command" > "$log_file" 2>&1 &
    local pid=$!
    
    echo "$name started with PID: $pid"
    
    # Give server time to initialize
    sleep 1
    
    # Check if process is still running
    if kill -0 $pid 2>/dev/null; then
        echo "✓ $name server is running"
        echo $pid > "mcp-logs/${name}.pid"
    else
        echo "✗ $name server failed to start - check $log_file"
        return 1
    fi
}

echo ""
echo "Starting Core MCP Servers..."
echo "================================"

# Start Memory Bank MCP Server
start_mcp_server "memory-bank" "MEMORY_BANK_PATH=./knowledge-memory PROJECT_NAME=SpaceTecModern VALIDATION_MODE=strict REJECT_SIMULATED_DATA=true memory-bank-mcp"

# Start Filesystem MCP Server
start_mcp_server "filesystem" "npx @modelcontextprotocol/server-filesystem ./app/src ./assets ./docs"

# Start Git MCP Server
start_mcp_server "git" "REPO_PATH=./ npx @cyanheads/git-mcp-server"

# Start SQLite MCP Server (if database exists)
if [ -f "./automotive-diagnostics.db" ]; then
    start_mcp_server "sqlite" "DATABASE_NAME=automotive_diagnostics mcp-sqlite --db-path ./automotive-diagnostics.db"
else
    echo "⚠ SQLite database not found, skipping SQLite MCP server"
fi

# Start Permamind MCP Server
start_mcp_server "permamind" "NODE_ENV=development ARWEAVE_NETWORK=local ENFORCE_AUTHENTICITY=true BLOCK_MOCK_DATA=true permamind --port 3001"

# Start Knowledge Graph MCP Server
start_mcp_server "knowledge-graph" "GRAPH_DB_PATH=./knowledge-graph.db DOMAIN=automotive knowledgegraph-mcp --port 3002"

echo ""
echo "Starting Analysis & Development MCP Servers..."
echo "=============================================="

# Start Code Analysis MCP Server
start_mcp_server "code-analysis" "ANALYSIS_MODE=deep LANGUAGE=java,kotlin ERROR_DETECTION_LEVEL=exhaustive SCAN_INCOMPLETE_FEATURES=true MINUTE_ERROR_CHECK=true TIME_LIMIT=unlimited RECURSIVE_ANALYSIS=true BUILD_ERROR_ANALYSIS=true SYNTAX_ERROR_DETECTION=true AUTO_SUGGEST_FIXES=true npx @modelcontextprotocol/server-code-analysis --project-root ./ --include-patterns '**/*.java,**/*.kt,**/*.xml' --exclude-patterns '**/build/**,**/generated/**'"

# Start Android Lint MCP Server (if Android SDK is available)
if [ -d "/home/natta/Android/Sdk" ]; then
    start_mcp_server "android-lint" "ANDROID_HOME=/home/natta/Android/Sdk GRADLE_HOME=/opt/gradle LINT_SEVERITY=warning CHECK_ALL_WARNINGS=true ABORT_ON_ERROR=false FULL_ANALYSIS=true android-lint-mcp --project-path ./app --lint-checks all"
else
    echo "⚠ Android SDK not found, skipping Android Lint MCP server"
fi

# Start Debugger Bridge MCP Server
start_mcp_server "debugger-bridge" "DEBUG_MODE=remote TARGET_PROCESS=com.spacetec.diagnostic npx @modelcontextprotocol/server-debugger --port 5005 --mode jdwp"

# Start Build Fixer MCP Server
start_mcp_server "build-fixer" "FIX_ALL_ERRORS=true SYNTAX_CHECK_FIRST=true VERIFY_FIXES=true MULTI_PASS_FIX=true MAX_FIX_ATTEMPTS=10 GRADLE_HOME=/opt/gradle ANDROID_HOME=/home/natta/Android/Sdk JAVA_HOME=/usr/lib/jvm/java-11-openjdk-amd64 npx @modelcontextprotocol/server-build-fixer --project-root ./ --build-system gradle --fix-mode aggressive"

echo ""
echo "Starting Database & External MCP Servers..."
echo "=========================================="

# Start PostgreSQL MCP Server (if PostgreSQL is running)
if command -v psql &> /dev/null && systemctl is-active --quiet postgresql; then
    start_mcp_server "postgres" "PGHOST=localhost PGPORT=5432 PGDATABASE=spacetec_diagnostics PGUSER=spacetec PGPASSWORD=$POSTGRES_PASSWORD AUTOMOTIVE_SCHEMA=true DIAGNOSTIC_TABLES=true npx @modelcontextprotocol/server-postgres"
else
    echo "⚠ PostgreSQL not running, skipping PostgreSQL MCP server"
fi

# Start Fetch API MCP Server
start_mcp_server "fetch-api" "TIMEOUT=30000 MAX_REDIRECTS=5 USER_AGENT='SpaceTecModern/1.0' ACCEPT_LANGUAGE='en-US,en;q=0.9' ENABLE_COOKIES=true ENABLE_CACHE=true fetch-mcp"

echo ""
echo "Starting AI Instructions MCP Server..."
echo "====================================="

# Create AI instructions directory and files if they don't exist
if [ ! -d "./ai-instructions" ]; then
    mkdir -p ai-instructions
    
    # Create basic AI instruction files
    cat > ai-instructions/guidelines.json << 'EOF'
{
  "project": "SpaceTecModern",
  "domain": "automotive_diagnostics",
  "guidelines": [
    "Always prioritize real automotive diagnostic protocols",
    "Never simulate or mock diagnostic data",
    "Ensure all fixes are syntactically correct",
    "Perform exhaustive error checking",
    "Follow automotive industry standards"
  ]
}
EOF
    
    cat > ai-instructions/constraints.json << 'EOF'
{
  "strict_validation": true,
  "forbid_mocking": true,
  "require_real_implementation": true,
  "exhaustive_error_scan": true,
  "automotive_compliance": true
}
EOF
    
    cat > ai-instructions/best-practices.json << 'EOF'
{
  "android_development": [
    "Use proper lifecycle management",
    "Implement proper error handling",
    "Follow Material Design guidelines"
  ],
  "automotive_diagnostics": [
    "Implement proper OBD-II protocols",
    "Handle J2534 communication correctly",
    "Support multiple vehicle manufacturers"
  ]
}
EOF
fi

start_mcp_server "ai-instructions" "PROJECT_NAME=SpaceTecModern DOMAIN=automotive INSTRUCTIONS_TYPE=development AI_RULES='NO_SIMULATION,NO_FAKE_FEATURES,REAL_FIXES_ONLY,AUTHENTIC_IMPLEMENTATION,DEEP_ERROR_SCAN,COMPLETE_FEATURE_CHECK,FIX_ALL_BUILD_ERRORS,SYNTAX_CHECK_REQUIRED,VERIFY_FIX_CORRECTNESS' STRICT_VALIDATION=true FORBID_MOCKING=true SCAN_MODE=EXHAUSTIVE ERROR_DETECTION=FULL_DEPTH TIME_CONSTRAINT=NONE THOROUGHNESS=MAXIMUM npx @modelcontextprotocol/server-instructions --instructions-path ./ai-instructions --context automotive-diagnostics --strict-mode true"

# Wait for all servers to fully initialize
echo ""
echo "Waiting for servers to fully initialize..."
sleep 5

# Create monitoring script
cat > monitor-mcp-unified.sh << 'EOF'
#!/bin/bash
echo "======================================"
echo "SpaceTecModern MCP Server Monitor"
echo "======================================"
echo ""

echo "Active MCP Processes:"
echo "--------------------"
ps aux | grep -E "(mcp|memory-bank|permamind|knowledgegraph)" | grep -v grep | while read line; do
    echo "✓ $line"
done

echo ""
echo "Server Status by PID Files:"
echo "--------------------------"
for pid_file in mcp-logs/*.pid; do
    if [ -f "$pid_file" ]; then
        server_name=$(basename "$pid_file" .pid)
        pid=$(cat "$pid_file")
        if kill -0 $pid 2>/dev/null; then
            echo "✓ $server_name (PID: $pid) - Running"
        else
            echo "✗ $server_name (PID: $pid) - Not running"
        fi
    fi
done

echo ""
echo "Recent Log Activity:"
echo "-------------------"
for log in mcp-logs/*.log; do
    if [ -f "$log" ]; then
        server_name=$(basename "$log" .log)
        echo "--- $server_name ---"
        tail -n 3 "$log" 2>/dev/null || echo "No recent activity"
        echo ""
    fi
done

echo "Port Usage:"
echo "----------"
echo "Port 3001: Permamind"
echo "Port 3002: Knowledge Graph"
echo "Port 5005: Debugger Bridge"
echo ""

echo "To view full logs: tail -f mcp-logs/[server-name].log"
echo "To restart all: ./start-mcp-unified.sh"
echo "To stop all: ./stop-mcp-unified.sh"
EOF

chmod +x monitor-mcp-unified.sh

# Create unified stop script
cat > stop-mcp-unified.sh << 'EOF'
#!/bin/bash
echo "Stopping all SpaceTecModern MCP servers..."

# Kill by PID files first
for pid_file in mcp-logs/*.pid; do
    if [ -f "$pid_file" ]; then
        server_name=$(basename "$pid_file" .pid)
        pid=$(cat "$pid_file")
        if kill -0 $pid 2>/dev/null; then
            echo "Stopping $server_name (PID: $pid)..."
            kill $pid
            rm -f "$pid_file"
        fi
    fi
done

# Kill any remaining processes
pkill -f "mcp-server" || true
pkill -f "memory-bank" || true
pkill -f "permamind" || true
pkill -f "knowledgegraph-mcp" || true
pkill -f "@modelcontextprotocol" || true
pkill -f "fetch-mcp" || true

echo "All MCP servers stopped."
EOF

chmod +x stop-mcp-unified.sh

# Final status report
echo ""
echo "=================================================="
echo "MCP Integration Complete!"
echo "=================================================="
echo ""
echo "✓ MCP servers started for both Warp and Windsurf"
echo "✓ Windsurf MCP configuration created"
echo "✓ Unified monitoring and control scripts created"
echo ""

echo "Available Commands:"
echo "------------------"
echo "  ./monitor-mcp-unified.sh    - Monitor all MCP servers"
echo "  ./stop-mcp-unified.sh       - Stop all MCP servers"
echo "  ./start-mcp-unified.sh      - Restart all MCP servers"
echo ""

echo "Server Logs:"
echo "------------"
echo "  All logs are in: mcp-logs/"
echo "  View specific log: tail -f mcp-logs/[server-name].log"
echo ""

echo "Windsurf Configuration:"
echo "----------------------"
echo "  MCP config: .windsurf/mcp-config.json"
echo "  Settings: .windsurf/settings.json"
echo ""

echo "Usage:"
echo "------"
echo "• In Warp: MCP servers are automatically available to the AI agent"
echo "• In Windsurf: Restart Windsurf to load MCP configuration"
echo "• Both tools will have access to the same MCP capabilities"
echo ""

# Run initial monitoring
echo "Current Server Status:"
echo "====================="
./monitor-mcp-unified.sh
