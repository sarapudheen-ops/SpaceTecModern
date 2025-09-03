#!/bin/bash

# SpaceTec Project Backup Script
# This script creates a comprehensive backup for OS reinstallation

BACKUP_DIR="/media/natta/SPACETEC/SpaceTecModern_Backup_$(date +%Y%m%d_%H%M%S)"
SOURCE_DIR="/home/natta/Desktop/spacetec/SpaceTecModern"

echo "=== SpaceTec Project Backup Script ==="
echo "Creating backup directory: $BACKUP_DIR"
mkdir -p "$BACKUP_DIR"

# Create exclude file for rsync
cat > /tmp/backup_exclude.txt << EOF
# Version control
.git/objects/
.git/lfs/

# Build artifacts
.gradle/
build/
out/
bin/
gen/
*.apk
*.aab
*.dex
*.class

# Large files
*.7z
*.iso
*.exe
node_modules/
kapt-debug-full.log
kapt-debug-log.txt
kapt_debug_output.log
kapt-detailed.log

# Temporary files
temp_*/
*.swp
*~
*.bak
*.tmp
*.log

# IDE specific
.idea/workspace.xml
.idea/tasks.xml
.idea/caches/
*.iml

# Database files that will be recreated
knowledge-memory/
knowledge-graph.db
automotive-diagnostics.db
EOF

echo "Starting backup process..."
echo "This will backup approximately 500MB of essential project files"

# Use rsync for efficient copying with progress
rsync -av --progress \
    --exclude-from=/tmp/backup_exclude.txt \
    "$SOURCE_DIR/" "$BACKUP_DIR/" \
    --info=progress2

# Create a project info file
cat > "$BACKUP_DIR/PROJECT_INFO.txt" << EOF
SpaceTec Modern Project Backup
Created: $(date)
Original Path: $SOURCE_DIR
Git Branch: $(cd "$SOURCE_DIR" && git branch --show-current 2>/dev/null || echo "unknown")
Git Commit: $(cd "$SOURCE_DIR" && git rev-parse HEAD 2>/dev/null || echo "unknown")

Important Notes:
- This backup excludes node_modules, build artifacts, and large binary files
- Run 'npm install' after restoring to reinstall node dependencies
- The project signing key is included: spacetec-release-key.jks
- All source code, configurations, and documentation are included
EOF

# Copy .git config separately to preserve remotes
echo "Backing up git configuration..."
mkdir -p "$BACKUP_DIR/.git"
cp -r "$SOURCE_DIR/.git/config" "$BACKUP_DIR/.git/" 2>/dev/null || true
cp -r "$SOURCE_DIR/.git/HEAD" "$BACKUP_DIR/.git/" 2>/dev/null || true
cp -r "$SOURCE_DIR/.git/refs" "$BACKUP_DIR/.git/" 2>/dev/null || true

# Create restore script
cat > "$BACKUP_DIR/restore_project.sh" << 'EOF'
#!/bin/bash

# SpaceTec Project Restore Script
echo "=== SpaceTec Project Restore Script ==="
echo "This script will help you restore the SpaceTec project on your new OS"

# Get the directory where this script is located
SCRIPT_DIR="$( cd "$( dirname "${BASH_SOURCE[0]}" )" && pwd )"

# Ask where to restore
read -p "Enter the full path where you want to restore the project (e.g., /home/username/Desktop/spacetec): " RESTORE_PATH

# Create directory if it doesn't exist
mkdir -p "$RESTORE_PATH"

echo "Restoring project files..."
cp -r "$SCRIPT_DIR"/* "$RESTORE_PATH/"
cp -r "$SCRIPT_DIR"/.* "$RESTORE_PATH/" 2>/dev/null || true

# Remove the restore script from the destination
rm -f "$RESTORE_PATH/restore_project.sh"
rm -f "$RESTORE_PATH/PROJECT_INFO.txt"

echo "Setting up the project..."
cd "$RESTORE_PATH"

# Initialize git if needed
if [ -d ".git" ]; then
    echo "Git repository detected, initializing..."
    git init
    git remote add origin $(git config --get remote.origin.url 2>/dev/null || echo "https://github.com/yourusername/SpaceTecModern.git")
fi

# Install dependencies
echo "Installing project dependencies..."
echo "Please make sure you have the following installed:"
echo "- Node.js and npm"
echo "- Android Studio and Android SDK"
echo "- Java JDK 11 or higher"
echo ""
read -p "Press Enter when ready to install npm dependencies..."

npm install

echo ""
echo "=== Restoration Complete ==="
echo "Project restored to: $RESTORE_PATH"
echo ""
echo "Next steps:"
echo "1. Open Android Studio and sync the project"
echo "2. Update local.properties with your Android SDK path"
echo "3. Run './gradlew build' to verify everything works"
echo "4. The signing key 'spacetec-release-key.jks' is available for release builds"
echo ""
echo "MCP Server setup:"
echo "Run './start-mcp-unified.sh' to start the MCP servers"
EOF

chmod +x "$BACKUP_DIR/restore_project.sh"

# Create a README for the backup
cat > "$BACKUP_DIR/README_BACKUP.md" << EOF
# SpaceTec Modern Project Backup

This backup was created on $(date) for OS reinstallation.

## Contents
- All source code (app/, src/)
- Configuration files (gradle, package.json, etc.)
- Documentation and guides
- Scripts and tools
- Project signing key
- Git configuration

## Excluded Files
- node_modules/ (run 'npm install' to restore)
- Build artifacts (.gradle/, build/)
- Large binary files (*.7z)
- Log files
- Temporary files

## How to Restore
1. Copy this backup to your new system
2. Run the included 'restore_project.sh' script
3. Follow the on-screen instructions

## Project Requirements
- Android Studio
- Android SDK
- Node.js and npm
- Java JDK 11+
- Git

## Important Files
- spacetec-release-key.jks - Signing key for release builds
- mcp-config.json - MCP server configuration
- All AI instruction files are preserved
EOF

# Clean up
rm -f /tmp/backup_exclude.txt

echo ""
echo "=== Backup Complete ==="
echo "Backup location: $BACKUP_DIR"
echo "Backup size: $(du -sh "$BACKUP_DIR" | cut -f1)"
echo ""
echo "The backup includes a restore script that will help you set up the project on your new OS."
echo "Safe to reinstall your OS now!"
