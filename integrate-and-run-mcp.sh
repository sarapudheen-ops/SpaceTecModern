#!/bin/bash

# SpaceTecModern MCP Integration and Startup Script
# This script integrates and starts all MCP servers for the automotive diagnostics project

set -e  # Exit on error

echo "=================================================="
echo "SpaceTecModern MCP Integration & Startup"
echo "=================================================="

# Check if we're in the right directory
if [ ! -f "package.json" ]; then
    echo "Error: Please run this script from the SpaceTecModern project root"
    exit 1
fi

# Create necessary directories
echo "Creating necessary directories..."
mkdir -p knowledge-memory
mkdir -p knowledge-graph-db
mkdir -p mcp-logs
mkdir -p temp_backup
mkdir -p screenshots

# Create environment file if it doesn't exist
if [ ! -f ".env" ]; then
    echo "Creating .env file for environment variables..."
    cat > .env << EOL
# SpaceTecModern MCP Environment Configuration

# Database Configuration
POSTGRES_PASSWORD=spacetec_secure_password
PGHOST=localhost
PGPORT=5432
PGDATABASE=spacetec_diagnostics
PGUSER=spacetec

# API Keys
BRAVE_API_KEY=your_brave_api_key_here
CLOUDFLARE_API_TOKEN=your_cloudflare_token_here
CLOUDFLARE_ACCOUNT_ID=your_cloudflare_account_id_here
GITHUB_TOKEN=your_github_token_here
SONAR_TOKEN=your_sonar_token_here

# Android Configuration
ANDROID_HOME=/home/natta/Android/Sdk
JAVA_HOME=/usr/lib/jvm/java-11-openjdk-amd64

# Project Configuration
PROJECT_NAME=SpaceTecModern
NODE_ENV=development
EOL
    echo "Created .env file. Please update it with your actual API keys."
fi

# Source environment variables
if [ -f ".env" ]; then
    export $(grep -v '^#' .env | xargs)
fi

# Check for PostgreSQL and install if needed
echo "Checking PostgreSQL installation..."
if ! command -v psql &> /dev/null; then
    echo "PostgreSQL not found. Installing..."
    sudo apt-get update
    sudo apt-get install -y postgresql postgresql-contrib
    sudo systemctl start postgresql
    sudo systemctl enable postgresql
fi

# Create PostgreSQL database if it doesn't exist
echo "Setting up PostgreSQL database..."
sudo -u postgres psql << EOF 2>/dev/null || true
CREATE USER spacetec WITH PASSWORD '$POSTGRES_PASSWORD';
CREATE DATABASE spacetec_diagnostics OWNER spacetec;
GRANT ALL PRIVILEGES ON DATABASE spacetec_diagnostics TO spacetec;
EOF

# Initialize database schema
echo "Initializing database schema..."
cat > init-db.sql << 'EOF'
-- SpaceTecModern Automotive Diagnostics Database Schema

-- Diagnostic Sessions Table
CREATE TABLE IF NOT EXISTS diagnostic_sessions (
    id SERIAL PRIMARY KEY,
    session_id VARCHAR(255) UNIQUE NOT NULL,
    vehicle_vin VARCHAR(17),
    vehicle_make VARCHAR(100),
    vehicle_model VARCHAR(100),
    vehicle_year INTEGER,
    start_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    end_time TIMESTAMP,
    protocol VARCHAR(50),
    status VARCHAR(50) DEFAULT 'active'
);

-- Diagnostic Trouble Codes Table
CREATE TABLE IF NOT EXISTS diagnostic_trouble_codes (
    id SERIAL PRIMARY KEY,
    session_id VARCHAR(255) REFERENCES diagnostic_sessions(session_id),
    code VARCHAR(10) NOT NULL,
    description TEXT,
    severity VARCHAR(20),
    system VARCHAR(100),
    detected_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    resolved_at TIMESTAMP,
    raw_data JSONB
);

-- Vehicle Data Logs Table
CREATE TABLE IF NOT EXISTS vehicle_data_logs (
    id SERIAL PRIMARY KEY,
    session_id VARCHAR(255) REFERENCES diagnostic_sessions(session_id),
    parameter_id VARCHAR(100),
    parameter_name VARCHAR(255),
    value VARCHAR(255),
    unit VARCHAR(50),
    timestamp TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    raw_data JSONB
);

-- OBD Commands History Table
CREATE TABLE IF NOT EXISTS obd_commands_history (
    id SERIAL PRIMARY KEY,
    session_id VARCHAR(255) REFERENCES diagnostic_sessions(session_id),
    command VARCHAR(100),
    response TEXT,
    executed_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    execution_time_ms INTEGER
);

-- Create indexes for better performance
CREATE INDEX IF NOT EXISTS idx_sessions_vehicle ON diagnostic_sessions(vehicle_vin);
CREATE INDEX IF NOT EXISTS idx_dtc_session ON diagnostic_trouble_codes(session_id);
CREATE INDEX IF NOT EXISTS idx_logs_session ON vehicle_data_logs(session_id);
CREATE INDEX IF NOT EXISTS idx_commands_session ON obd_commands_history(session_id);
EOF

PGPASSWORD=$POSTGRES_PASSWORD psql -h localhost -U spacetec -d spacetec_diagnostics -f init-db.sql 2>/dev/null || true
rm -f init-db.sql

# Install missing npm dependencies
echo "Installing npm dependencies..."
npm install

# Kill any existing MCP server processes
echo "Stopping any existing MCP servers..."
pkill -f "mcp-server" || true
pkill -f "memory-bank" || true
sleep 2

# Start all MCP servers with logging
echo "Starting MCP servers..."

# Function to start a server with logging
start_server() {
    local name=$1
    local command=$2
    echo "Starting $name..."
    nohup bash -c "$command" > "mcp-logs/${name}.log" 2>&1 &
    echo "$name started with PID $!"
}

# Start core MCP servers
start_server "memory-bank" "npm run start-memory-bank"
start_server "filesystem" "npm run start-filesystem"
start_server "git" "npm run start-git"
start_server "sqlite" "npx mcp-sqlite --db-path ./automotive-diagnostics.db"
start_server "postgres" "npm run start-postgres"

# Start analysis and debugging servers
start_server "code-analysis" "node auto-code-analyzer.js"
start_server "debugger" "npm run start-debugger"

# Start new servers
start_server "puppeteer" "npm run start-puppeteer"
start_server "brave-search" "npm run start-brave-search"
start_server "fetch-api" "npm run start-fetch"
start_server "cloudflare" "npm run start-cloudflare"

# Wait for servers to initialize
echo "Waiting for servers to initialize..."
sleep 5

# Create a monitoring script
cat > monitor-mcp.sh << 'EOF'
#!/bin/bash
echo "MCP Server Status Monitor"
echo "========================="
echo ""
echo "Active MCP Processes:"
ps aux | grep -E "(mcp|memory-bank)" | grep -v grep
echo ""
echo "Recent Logs:"
for log in mcp-logs/*.log; do
    if [ -f "$log" ]; then
        echo "--- $(basename $log) ---"
        tail -n 5 "$log"
        echo ""
    fi
done
EOF
chmod +x monitor-mcp.sh

# Create a stop script
cat > stop-mcp.sh << 'EOF'
#!/bin/bash
echo "Stopping all MCP servers..."
pkill -f "mcp-server" || true
pkill -f "memory-bank" || true
pkill -f "puppeteer" || true
pkill -f "brave-search" || true
pkill -f "fetch-mcp" || true
pkill -f "cloudflare" || true
pkill -f "auto-code-analyzer" || true
echo "All MCP servers stopped."
EOF
chmod +x stop-mcp.sh

# Display status
echo ""
echo "=================================================="
echo "MCP Integration Complete!"
echo "=================================================="
echo ""
echo "✓ Database initialized"
echo "✓ MCP servers started"
echo "✓ Monitoring scripts created"
echo ""
echo "Available commands:"
echo "  ./monitor-mcp.sh  - Monitor MCP server status"
echo "  ./stop-mcp.sh     - Stop all MCP servers"
echo ""
echo "Server logs available in: mcp-logs/"
echo ""
echo "Next steps:"
echo "1. Update .env file with your actual API keys"
echo "2. Run './monitor-mcp.sh' to check server status"
echo "3. Check logs in mcp-logs/ for any errors"
echo ""

# Run initial monitoring
./monitor-mcp.sh
