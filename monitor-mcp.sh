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
