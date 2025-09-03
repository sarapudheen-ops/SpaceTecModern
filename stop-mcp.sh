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
