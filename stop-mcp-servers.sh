#!/bin/bash

echo "🛑 Stopping all MCP servers..."
echo "================================"

# Kill by process patterns
echo "Stopping MCP-related processes..."
pkill -f "git-mcp-server" || true
pkill -f "fetch-mcp" || true
pkill -f "brave-search-mcp" || true
pkill -f "@cyanheads/git-mcp-server" || true
pkill -f "@modelcontextprotocol" || true
pkill -f "memory-bank-mcp" || true
pkill -f "mcp-sqlite" || true
pkill -f "puppeteer-mcp-server" || true

# Kill any npm run processes related to MCP
pkill -f "npm.*start-" || true

echo "✅ All MCP servers stopped."

# Show remaining processes (if any)
echo ""
echo "🔍 Checking for remaining MCP processes..."
REMAINING=$(ps aux | grep -E "(mcp|memory-bank)" | grep -v grep | grep -v monitor)
if [ -z "$REMAINING" ]; then
    echo "✅ No MCP processes remaining"
else
    echo "⚠️  Some processes may still be running:"
    echo "$REMAINING"
fi
