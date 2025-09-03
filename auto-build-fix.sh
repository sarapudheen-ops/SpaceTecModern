#!/bin/bash

# SpaceTech Modern Auto Build & Fix Script
# This script automates the cascade process for building and fixing the project

echo "🚀 SpaceTech Modern Auto Build & Fix Script"
echo "==========================================="
echo ""

# Colors for output
GREEN='\033[0;32m'
RED='\033[0;31m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
NC='\033[0m' # No Color

# Function to print status
print_status() {
    echo -e "${BLUE}[$(date +'%H:%M:%S')]${NC} $1"
}

print_success() {
    echo -e "${GREEN}[SUCCESS]${NC} $1"
}

print_error() {
    echo -e "${RED}[ERROR]${NC} $1"
}

print_warning() {
    echo -e "${YELLOW}[WARNING]${NC} $1"
}

# 1. Environment Setup
print_status "Phase 1: Environment Setup"
echo "----------------------------------------"

# Check Java version
print_status "Checking Java version..."
java -version 2>&1 | head -n 1

# Check Android SDK
if [ -z "$ANDROID_HOME" ]; then
    print_warning "ANDROID_HOME not set. Attempting to set it..."
    export ANDROID_HOME=$HOME/Android/Sdk
    export PATH=$PATH:$ANDROID_HOME/platform-tools:$ANDROID_HOME/tools
fi

# 2. Clean Previous Builds
print_status "Phase 2: Cleaning previous builds"
echo "----------------------------------------"

print_status "Cleaning build directories..."
./gradlew clean > clean_build.log 2>&1
if [ $? -eq 0 ]; then
    print_success "Build directories cleaned"
else
    print_error "Failed to clean build directories. Check clean_build.log"
fi

# Clean gradle cache if needed
print_status "Cleaning gradle cache..."
rm -rf .gradle/caches/build-cache-* 2>/dev/null
print_success "Gradle cache cleaned"

# 3. Install Dependencies
print_status "Phase 3: Installing dependencies"
echo "----------------------------------------"

# NPM dependencies for MCP servers
if [ -f "package.json" ]; then
    print_status "Installing NPM dependencies..."
    npm install > npm_install.log 2>&1
    if [ $? -eq 0 ]; then
        print_success "NPM dependencies installed"
    else
        print_warning "NPM install had issues. Check npm_install.log"
    fi
fi

# 4. Fix Common Issues
print_status "Phase 4: Fixing common issues"
echo "----------------------------------------"

# Fix gradle wrapper permissions
print_status "Fixing gradle wrapper permissions..."
chmod +x gradlew
chmod +x gradlew.bat 2>/dev/null

# Fix local.properties if missing
if [ ! -f "local.properties" ]; then
    print_status "Creating local.properties..."
    echo "sdk.dir=$ANDROID_HOME" > local.properties
    print_success "local.properties created"
fi

# 5. Update Dependencies
print_status "Phase 5: Updating dependencies"
echo "----------------------------------------"

print_status "Updating gradle dependencies..."
./gradlew dependencies --refresh-dependencies > dependency_update.log 2>&1
if [ $? -eq 0 ]; then
    print_success "Dependencies updated"
else
    print_warning "Dependency update had issues. Check dependency_update.log"
fi

# 6. Build Project
print_status "Phase 6: Building project"
echo "----------------------------------------"

# First attempt: Build debug variant
print_status "Building debug variant..."
./gradlew assembleDebug > build_debug.log 2>&1

if [ $? -eq 0 ]; then
    print_success "Debug build successful!"
    APK_PATH=$(find app/build/outputs/apk/debug -name "*.apk" | head -n 1)
    if [ -n "$APK_PATH" ]; then
        print_success "APK generated at: $APK_PATH"
        echo "APK size: $(du -h "$APK_PATH" | cut -f1)"
    fi
else
    print_error "Debug build failed. Attempting fixes..."
    
    # 7. Auto-fix common build errors
    print_status "Phase 7: Auto-fixing build errors"
    echo "----------------------------------------"
    
    # Fix R8/ProGuard issues
    print_status "Checking for R8/ProGuard issues..."
    if grep -q "R8" build_debug.log || grep -q "ProGuard" build_debug.log; then
        print_status "Fixing R8/ProGuard configuration..."
        echo "-dontwarn **" >> app/proguard-rules.pro
        echo "-keep class com.spacetec.** { *; }" >> app/proguard-rules.pro
    fi
    
    # Fix resource compilation issues
    if grep -q "AAPT" build_debug.log || grep -q "resource" build_debug.log; then
        print_status "Fixing resource issues..."
        ./gradlew clean > /dev/null 2>&1
        find . -name "*.xml" -path "*/build/*" -delete 2>/dev/null
    fi
    
    # Fix duplicate class issues
    if grep -q "duplicate class" build_debug.log; then
        print_status "Fixing duplicate class issues..."
        ./gradlew clean > /dev/null 2>&1
        rm -rf ~/.gradle/caches/modules-2/files-2.1/* 2>/dev/null
    fi
    
    # Retry build
    print_status "Retrying build after fixes..."
    ./gradlew assembleDebug > build_debug_retry.log 2>&1
    
    if [ $? -eq 0 ]; then
        print_success "Build successful after fixes!"
    else
        print_error "Build still failing. Manual intervention required."
        print_status "Check build_debug_retry.log for details"
    fi
fi

# 8. Run Tests (optional)
print_status "Phase 8: Running tests"
echo "----------------------------------------"

print_status "Running unit tests..."
./gradlew test > test_results.log 2>&1
if [ $? -eq 0 ]; then
    print_success "All tests passed"
else
    print_warning "Some tests failed. Check test_results.log"
fi

# 9. Generate Build Report
print_status "Phase 9: Generating build report"
echo "----------------------------------------"

cat > build_report.txt << EOF
SpaceTech Modern Build Report
Generated: $(date)
========================================

Project: SpaceTecModern
Build Type: Debug

Build Status:
$(if [ -f "app/build/outputs/apk/debug/*.apk" ]; then echo "✓ SUCCESS"; else echo "✗ FAILED"; fi)

Logs Generated:
- clean_build.log
- npm_install.log (if applicable)
- dependency_update.log
- build_debug.log
- test_results.log

Next Steps:
1. Review any warning/error logs
2. Test the APK on a device
3. Run integration tests
4. Deploy to testing environment

EOF

print_success "Build report generated: build_report.txt"

# 10. Summary
echo ""
echo "=========================================="
print_status "Build & Fix Process Complete!"
echo "=========================================="
echo ""

# Show final status
if [ -f "app/build/outputs/apk/debug/*.apk" 2>/dev/null ]; then
    print_success "✓ APK built successfully"
    print_status "  Location: app/build/outputs/apk/debug/"
else
    print_error "✗ Build failed - check logs for details"
fi

echo ""
print_status "All logs saved in project directory"
print_status "Run './gradlew installDebug' to install on connected device"
