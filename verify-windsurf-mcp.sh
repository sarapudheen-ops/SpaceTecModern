#!/bin/bash

echo "🔍 Windsurf + MCP Integration Verification"
echo "=========================================="
echo ""

# Check if Windsurf is running
echo "📱 Checking Windsurf Status..."
echo "------------------------------"
WINDSURF_PROCESSES=$(ps aux | grep windsurf | grep -v grep | wc -l)
if [ "$WINDSURF_PROCESSES" -gt 0 ]; then
    echo "✅ Windsurf is running ($WINDSURF_PROCESSES processes)"
    echo "   Main process: $(ps aux | grep windsurf | grep -v grep | head -1 | awk '{print $2}')"
else
    echo "❌ Windsurf is not running"
fi

echo ""
echo "📁 Checking MCP Configuration Files..."
echo "-------------------------------------"

# Check Windsurf MCP config files
if [ -f ".windsurf/claude_desktop_config.json" ]; then
    echo "✅ Claude Desktop Config: .windsurf/claude_desktop_config.json"
    SERVER_COUNT=$(jq '.mcpServers | length' .windsurf/claude_desktop_config.json 2>/dev/null)
    if [ "$SERVER_COUNT" != "null" ] && [ "$SERVER_COUNT" -gt 0 ]; then
        echo "   → Configured MCP servers: $SERVER_COUNT"
    fi
else
    echo "❌ Missing: .windsurf/claude_desktop_config.json"
fi

if [ -f ".windsurf/settings.json" ]; then
    echo "✅ Windsurf Settings: .windsurf/settings.json"
    MCP_ENABLED=$(jq '.["mcp.enabled"]' .windsurf/settings.json 2>/dev/null)
    echo "   → MCP enabled: $MCP_ENABLED"
else
    echo "❌ Missing: .windsurf/settings.json"
fi

if [ -f ".windsurf/mcp-config.json" ]; then
    echo "✅ MCP Config: .windsurf/mcp-config.json"
    MCP_SERVER_COUNT=$(jq '.mcpServers | length' .windsurf/mcp-config.json 2>/dev/null)
    echo "   → Additional MCP servers: $MCP_SERVER_COUNT"
else
    echo "❌ Missing: .windsurf/mcp-config.json"
fi

echo ""
echo "🖥️ Checking Running MCP Servers..."
echo "----------------------------------"
MCP_PROCESSES=$(ps aux | grep -E "(mcp|git-mcp-server|fetch-mcp)" | grep -v grep | grep -v verify)
if [ -n "$MCP_PROCESSES" ]; then
    echo "✅ Active MCP processes:"
    echo "$MCP_PROCESSES" | while read line; do
        echo "   → $line"
    done
else
    echo "⚠️  No MCP processes currently running"
    echo "   (This is normal for stdio-based MCP servers)"
fi

echo ""
echo "📋 MCP Server Configuration Summary..."
echo "------------------------------------"
if [ -f ".windsurf/claude_desktop_config.json" ]; then
    echo "Configured servers:"
    jq -r '.mcpServers | keys[]' .windsurf/claude_desktop_config.json 2>/dev/null | while read server; do
        echo "   ✓ $server"
    done
fi

echo ""
echo "💡 Windsurf MCP Integration Status:"
echo "===================================="
if [ -f ".windsurf/claude_desktop_config.json" ] && [ -f ".windsurf/settings.json" ]; then
    echo "🎉 READY! Windsurf should now have MCP integration active."
    echo ""
    echo "In Windsurf, you can now:"
    echo "• Use Claude AI with enhanced automotive diagnostic knowledge"
    echo "• Access git repository information via MCP"
    echo "• Perform filesystem operations through MCP"
    echo "• Debug Java/Kotlin code with MCP debugger"
    echo "• Query SQLite databases via MCP"
    echo "• Make HTTP requests through MCP fetch server"
    echo ""
    echo "💬 Try asking Claude in Windsurf:"
    echo "   'What MCP servers are available?'"
    echo "   'Help me analyze this automotive diagnostic code'"
    echo "   'Show me the recent git commits'"
else
    echo "⚠️  MCP configuration incomplete"
    echo "   Please check the missing configuration files above"
fi

echo ""
echo "🔧 Quick Commands:"
echo "-----------------"
echo "• Monitor MCP: ./monitor-mcp-status.sh"
echo "• Restart MCP: ./start-working-mcp.sh"  
echo "• Stop MCP: ./stop-mcp-servers.sh"
echo "• This check: ./verify-windsurf-mcp.sh"
