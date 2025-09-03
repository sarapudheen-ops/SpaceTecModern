#!/bin/bash

# Windsurf Auto-Runner for SpaceTech Modern
# This script monitors Windsurf startup and automatically runs build/debug when ready

echo "🌙 SpaceTech Modern Auto-Runner Started"
echo "======================================"
echo "Monitoring Windsurf startup..."
echo ""

# Colors
GREEN='\033[0;32m'
BLUE='\033[0;34m'
YELLOW='\033[1;33m'
NC='\033[0m'

# Log file
LOG_FILE="windsurf-auto-runner.log"
echo "[$(date)] Auto-runner started" > $LOG_FILE

# Function to check if Windsurf is fully loaded
check_windsurf_ready() {
    # Check if Windsurf process is running and stable
    if pgrep -f "windsurf" > /dev/null; then
        # Check CPU usage of Windsurf (wait until it's not initializing)
        local cpu_usage=$(ps aux | grep -E "windsurf.*--type=renderer" | grep -v grep | awk '{print $3}' | head -1)
        if [[ -n "$cpu_usage" ]]; then
            # Convert to integer for comparison
            cpu_int=${cpu_usage%.*}
            if [[ $cpu_int -lt 50 ]]; then
                return 0  # Windsurf is ready (CPU usage is low)
            fi
        fi
    fi
    return 1  # Not ready yet
}

# Wait for Windsurf to start
echo -e "${BLUE}⏳ Waiting for Windsurf to start...${NC}"
while ! pgrep -f "windsurf" > /dev/null; do
    sleep 2
done
echo -e "${GREEN}✓ Windsurf process detected${NC}"

# Wait for Windsurf to fully load (CPU usage to stabilize)
echo -e "${BLUE}⏳ Waiting for Windsurf to fully load...${NC}"
STARTUP_WAIT=0
MAX_STARTUP_WAIT=60  # Maximum 60 seconds to wait

while [ $STARTUP_WAIT -lt $MAX_STARTUP_WAIT ]; do
    if check_windsurf_ready; then
        echo -e "${GREEN}✓ Windsurf is fully loaded and ready${NC}"
        break
    fi
    echo -n "."
    sleep 2
    ((STARTUP_WAIT+=2))
done
echo ""

# Additional wait to ensure workspace is loaded
echo -e "${BLUE}⏳ Waiting for workspace to initialize...${NC}"
sleep 5

# Start the build process
echo ""
echo -e "${GREEN}🚀 Starting automated build and debug process${NC}"
echo "=============================================="
echo "[$(date)] Starting build process" >> $LOG_FILE

# Create a notification file for Windsurf
cat > .windsurf-build-status << EOF
SpaceTech Modern Auto-Build Status
==================================
Started: $(date)
Status: Building...
EOF

# Run the auto-build-fix script
if [ -f "./auto-build-fix.sh" ]; then
    echo -e "${BLUE}📦 Running auto-build-fix.sh${NC}"
    ./auto-build-fix.sh 2>&1 | tee -a $LOG_FILE
    
    BUILD_RESULT=$?
    
    # Update status file
    if [ $BUILD_RESULT -eq 0 ]; then
        cat > .windsurf-build-status << EOF
SpaceTech Modern Auto-Build Status
==================================
Started: $(date)
Status: ✅ Build Successful
APK Location: app/build/outputs/apk/debug/
EOF
        echo -e "${GREEN}✅ Build completed successfully!${NC}"
        
        # Send desktop notification
        notify-send "SpaceTech Modern" "Build completed successfully! APK is ready." -i checkbox-checked 2>/dev/null || true
        
    else
        cat > .windsurf-build-status << EOF
SpaceTech Modern Auto-Build Status
==================================
Started: $(date)
Status: ❌ Build Failed
Check logs: build_debug.log
EOF
        echo -e "${YELLOW}⚠️  Build failed. Check logs for details.${NC}"
        
        # Send desktop notification
        notify-send "SpaceTech Modern" "Build failed. Check logs for details." -i dialog-error 2>/dev/null || true
    fi
else
    echo -e "${YELLOW}⚠️  auto-build-fix.sh not found!${NC}"
    echo "[$(date)] ERROR: auto-build-fix.sh not found" >> $LOG_FILE
fi

echo ""
echo "=============================================="
echo -e "${BLUE}Auto-runner completed. Check Windsurf for results.${NC}"
echo "[$(date)] Auto-runner completed" >> $LOG_FILE

# Keep the status file visible in Windsurf
echo ""
echo "Build status saved to: .windsurf-build-status"
