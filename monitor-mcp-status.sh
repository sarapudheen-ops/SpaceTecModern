#!/bin/bash

echo "======================================"
echo "SpaceTecModern MCP Server Status"
echo "======================================"
echo ""

echo "🔍 Checking for running MCP processes..."
echo "----------------------------------------"
MCP_PROCESSES=$(ps aux | grep -E "(mcp|memory-bank|git-mcp-server|fetch-mcp)" | grep -v grep | grep -v monitor)

if [ -z "$MCP_PROCESSES" ]; then
    echo "❌ No MCP processes currently running"
else
    echo "✅ Running MCP processes:"
    echo "$MCP_PROCESSES"
fi

echo ""
echo "🔍 Checking MCP log files..."
echo "-----------------------------"
if [ -d "mcp-logs" ]; then
    for log in mcp-logs/*.log; do
        if [ -f "$log" ]; then
            server_name=$(basename "$log" .log)
            echo "📄 $server_name log (last 3 lines):"
            tail -n 3 "$log" 2>/dev/null || echo "  (empty or unreadable)"
            echo ""
        fi
    done
else
    echo "📁 No mcp-logs directory found"
fi

echo ""
echo "🔍 Checking installed MCP packages..."
echo "-------------------------------------"
npm list 2>/dev/null | grep -i mcp | head -10

echo ""
echo "🔍 Checking background jobs..."
echo "------------------------------"
jobs

echo ""
echo "💡 Quick commands:"
echo "  jobs -l          - List background jobs with PIDs"
echo "  fg %1            - Bring job 1 to foreground"
echo "  kill %1          - Kill job 1"
echo "  npm run start-*  - Start individual MCP servers"
