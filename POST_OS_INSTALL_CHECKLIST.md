# Post-OS Installation Checklist for SpaceTec Project

## 🔧 Required Software to Install

### 1. Development Tools
- [ ] **Git** - Version control
  ```bash
  sudo apt update
  sudo apt install git
  ```

- [ ] **Node.js & npm** - For MCP servers and dependencies
  ```bash
  # Install Node.js 18.x or later
  curl -fsSL https://deb.nodesource.com/setup_18.x | sudo -E bash -
  sudo apt install nodejs
  ```

- [ ] **Java JDK 11 or 17** - For Android development
  ```bash
  sudo apt install openjdk-11-jdk
  # or
  sudo apt install openjdk-17-jdk
  ```

### 2. Android Development
- [ ] **Android Studio** - Download from https://developer.android.com/studio
  - After installation, open Android Studio and:
    - Install Android SDK
    - Install Android SDK Build-Tools
    - Install Android SDK Platform-Tools
    - Configure ANDROID_HOME environment variable

### 3. Additional Tools (Optional but Recommended)
- [ ] **VS Code** or **Windsurf** - Code editor
- [ ] **Docker** - If you plan to use containerized services
- [ ] **Python 3** - For various scripts
  ```bash
  sudo apt install python3 python3-pip
  ```

## 📦 Project-Specific Dependencies

### 1. MCP (Model Context Protocol) Dependencies
After restoring the project, the MCP servers need:
- Node.js modules (automatically installed by restore script)
- Python packages for knowledge-graph-server:
  ```bash
  pip3 install networkx matplotlib
  ```

### 2. Android Build Dependencies
- Gradle (comes with Android Studio)
- Android NDK (if using native code)
- CMake (for native builds)

## 🚀 Restoration Steps

1. **Install basic tools first** (Git, Node.js)
2. **Run the restore script** from the backup
3. **Install Android Studio**
4. **Open the project** in Android Studio
5. **Sync Gradle** files
6. **Update local.properties** with your SDK path
7. **Test the build** with `./gradlew build`

## 🔐 Environment Variables to Set

Add these to your `~/.bashrc` or `~/.zshrc`:
```bash
# Android SDK
export ANDROID_HOME=$HOME/Android/Sdk
export PATH=$PATH:$ANDROID_HOME/emulator
export PATH=$PATH:$ANDROID_HOME/tools
export PATH=$PATH:$ANDROID_HOME/tools/bin
export PATH=$PATH:$ANDROID_HOME/platform-tools

# Java
export JAVA_HOME=/usr/lib/jvm/java-11-openjdk-amd64
```

## 📝 Project Configuration Files to Update

1. **local.properties** - Update Android SDK path
2. **.env** - Add any environment-specific variables
3. **mcp-config.json** - Verify paths are correct

## ✅ Verification Checklist

After everything is installed:
- [ ] Git is working: `git --version`
- [ ] Node.js is installed: `node --version`
- [ ] npm is installed: `npm --version`
- [ ] Java is installed: `java --version`
- [ ] Android SDK is configured: `adb --version`
- [ ] Project builds: `./gradlew build`
- [ ] MCP servers start: `./start-mcp-unified.sh`

## 🆘 Troubleshooting

### If Gradle build fails:
1. Check Java version (needs 11 or higher)
2. Verify Android SDK is installed
3. Run `./gradlew clean` then `./gradlew build`

### If MCP servers fail:
1. Check Node.js version (needs 16+)
2. Run `npm install` in project root
3. Check logs in `mcp-logs/` directory

### If Android Studio can't find SDK:
1. File → Project Structure → SDK Location
2. Set the Android SDK path manually
3. Sync project with Gradle files

## 📱 Testing the App

Once everything is set up:
1. Connect an Android device or start an emulator
2. Run `./build_apk.sh` or use Android Studio's Run button
3. Check device connection with `adb devices`

---

Remember: The backup includes all your source code and configurations, but the development environment (Android Studio, SDKs, etc.) needs to be reinstalled on your new OS.
