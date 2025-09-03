#!/bin/bash

# Start script for newly installed MCP servers
echo "Starting additional MCP servers for SpaceTecModern..."

# PostgreSQL MCP Server
echo "Starting PostgreSQL MCP Server..."
npm run start-postgres &

# Puppeteer Web Scraper MCP Server
echo "Starting Puppeteer MCP Server..."
npm run start-puppeteer &

# Brave Search MCP Server
echo "Starting Brave Search MCP Server..."
npm run start-brave-search &

# Fetch API MCP Server
echo "Starting Fetch MCP Server..."
npm run start-fetch &

# Cloudflare MCP Server
echo "Starting Cloudflare MCP Server..."
npm run start-cloudflare &

echo "All new MCP servers started!"
echo "Note: Make sure to set the required environment variables:"
echo "  - POSTGRES_PASSWORD"
echo "  - BRAVE_API_KEY"
echo "  - CLOUDFLARE_API_TOKEN"
echo "  - CLOUDFLARE_ACCOUNT_ID"
