#!/bin/bash

# Windsurf Launcher with Auto-Build
# This script launches Windsurf and automatically starts the build process

echo "🚀 Launching Windsurf with Auto-Build for SpaceTech Modern"
echo "========================================================="
echo ""

# Set working directory
cd /home/natta/Desktop/spacetec/SpaceTecModern

# Start Windsurf in background with performance limits
echo "Starting Windsurf..."
./windsurf-performance.sh &
WINDSURF_PID=$!

# Give Windsurf a moment to start
sleep 3

# Start the auto-runner in background
echo "Starting auto-build monitor..."
./windsurf-auto-runner.sh &
RUNNER_PID=$!

echo ""
echo "✅ Windsurf launched (PID: $WINDSURF_PID)"
echo "✅ Auto-builder started (PID: $RUNNER_PID)"
echo ""
echo "The build will start automatically once Windsurf is ready."
echo "You can sleep now! 😴"
echo ""
echo "Check '.windsurf-build-status' file for build results."
