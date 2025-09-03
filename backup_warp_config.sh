#!/bin/bash

# Warp Terminal Configuration Backup Script
echo "=== Backing up Warp Terminal Configuration ==="

BACKUP_DIR="/media/natta/SPACETEC/SpaceTecModern_Backup_20250725_072627/warp_config_backup"
echo "Creating Warp backup directory: $BACKUP_DIR"
sudo mkdir -p "$BACKUP_DIR"

# Backup ~/.warp directory (MCP configurations)
if [ -d "$HOME/.warp" ]; then
    echo "Backing up ~/.warp directory..."
    sudo cp -r "$HOME/.warp" "$BACKUP_DIR/.warp"
fi

# Backup ~/.config/warp-terminal directory (user preferences, keybindings, MCP servers)
if [ -d "$HOME/.config/warp-terminal" ]; then
    echo "Backing up ~/.config/warp-terminal directory..."
    sudo cp -r "$HOME/.config/warp-terminal" "$BACKUP_DIR/.config_warp-terminal"
fi

# Backup ~/.config/warp directory (if exists)
if [ -d "$HOME/.config/warp" ]; then
    echo "Backing up ~/.config/warp directory..."
    sudo cp -r "$HOME/.config/warp" "$BACKUP_DIR/.config_warp"
fi

# Create restore script for Warp
cat > "$BACKUP_DIR/restore_warp_config.sh" << 'EOF'
#!/bin/bash

# Warp Terminal Configuration Restore Script
echo "=== Warp Terminal Configuration Restore Script ==="
echo "This script will restore your Warp terminal settings and MCP configurations"

# Get the directory where this script is located
SCRIPT_DIR="$( cd "$( dirname "${BASH_SOURCE[0]}" )" && pwd )"

# Restore ~/.warp directory
if [ -d "$SCRIPT_DIR/.warp" ]; then
    echo "Restoring ~/.warp directory..."
    mkdir -p "$HOME/.warp"
    cp -r "$SCRIPT_DIR/.warp"/* "$HOME/.warp/" 2>/dev/null || true
fi

# Restore ~/.config/warp-terminal directory
if [ -d "$SCRIPT_DIR/.config_warp-terminal" ]; then
    echo "Restoring ~/.config/warp-terminal directory..."
    mkdir -p "$HOME/.config/warp-terminal"
    cp -r "$SCRIPT_DIR/.config_warp-terminal"/* "$HOME/.config/warp-terminal/" 2>/dev/null || true
fi

# Restore ~/.config/warp directory
if [ -d "$SCRIPT_DIR/.config_warp" ]; then
    echo "Restoring ~/.config/warp directory..."
    mkdir -p "$HOME/.config/warp"
    cp -r "$SCRIPT_DIR/.config_warp"/* "$HOME/.config/warp/" 2>/dev/null || true
fi

echo ""
echo "=== Warp Configuration Restored ==="
echo "The following have been restored:"
echo "- MCP server configurations"
echo "- Keybindings"
echo "- User preferences"
echo "- Warp terminal settings"
echo ""
echo "Note: You'll need to install Warp Terminal first from https://warp.dev"
echo "After installing Warp, restart it to load the restored configurations."
EOF

sudo chmod +x "$BACKUP_DIR/restore_warp_config.sh"

# Create documentation
cat > "$BACKUP_DIR/WARP_BACKUP_INFO.md" << EOF
# Warp Terminal Configuration Backup

This backup contains your Warp terminal configurations including:

## Backed Up Files:
- **~/.warp/** - MCP (Model Context Protocol) configurations
  - mcp_config.json - MCP server definitions
- **~/.config/warp-terminal/** - Warp terminal settings
  - user_preferences.json - Terminal preferences and settings
  - keybindings.yaml - Custom keybindings
  - mcp_servers.json - MCP server configurations
- **~/.config/warp/** - Additional Warp configurations (if exists)

## Restoration Process:
1. Install Warp Terminal on your new OS from https://warp.dev
2. Run the included restore_warp_config.sh script
3. Restart Warp Terminal

## Important MCP Servers Configured:
$(cat $HOME/.config/warp-terminal/mcp_servers.json 2>/dev/null | grep -o '"name":[^,]*' | head -5 || echo "Could not read MCP servers")

## Backup Created: $(date)
EOF

echo ""
echo "=== Warp Backup Complete ==="
echo "Backup location: $BACKUP_DIR"
echo "Files backed up:"
[ -d "$HOME/.warp" ] && echo "  ✓ ~/.warp directory"
[ -d "$HOME/.config/warp-terminal" ] && echo "  ✓ ~/.config/warp-terminal directory"
[ -d "$HOME/.config/warp" ] && echo "  ✓ ~/.config/warp directory"
echo ""
echo "A restore script has been created in the backup directory."
