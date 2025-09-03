# 🤖 AI-Powered Coding & Debugging Guide for SpaceTech Modern

## Configured AI Models

### 1. **Claude 3 Opus** (Primary Coding Assistant)
- **Best for:** Complex code generation, architectural decisions, refactoring
- **How to use:** 
  - Press `Ctrl+K` to open inline chat
  - Type your coding request
  - Use `@workspace` to include project context

### 2. **GPT-4 Turbo** (Cascade Flow)
- **Best for:** Android/Java debugging, build error fixes
- **How to use:**
  - Open Cascade panel (`Ctrl+Shift+C`)
  - Describe your issue or paste error logs
  - Let it analyze and suggest fixes

### 3. **Claude 3 Sonnet** (Debug Assistant)
- **Best for:** Quick debugging, error explanations
- **How to use:**
  - Highlight error in code
  - Press `Alt+D` for debug suggestions

### 4. **Codeium** (Free AI Autocomplete)
- **Best for:** Real-time code completion
- **Already enabled** - just start typing!

## Quick Commands for SpaceTech Modern

### 🚀 Build & Fix Commands

1. **Auto-fix build errors:**
   ```
   Cascade: "Fix all build errors in SpaceTech Modern Android project"
   ```

2. **Generate missing resources:**
   ```
   AI: "Generate missing Android resources for @workspace"
   ```

3. **Fix Gradle issues:**
   ```
   AI: "Analyze and fix gradle build configuration in build.gradle"
   ```

### 🐛 Debugging Commands

1. **Analyze crash logs:**
   ```
   Debug: "Analyze this stack trace and suggest fix: [paste error]"
   ```

2. **Fix resource not found:**
   ```
   AI: "Fix Android resource not found error in @file"
   ```

3. **Memory leak detection:**
   ```
   Cascade: "Check for memory leaks in current Java/Kotlin files"
   ```

### 🏗️ Code Generation

1. **Generate OBD2 interface:**
   ```
   AI: "Generate Android code for OBD2 Bluetooth communication"
   ```

2. **Create diagnostic screens:**
   ```
   AI: "Create Android activity for vehicle diagnostic display"
   ```

3. **Generate test cases:**
   ```
   Cascade: "Generate unit tests for SpaceTech diagnostic functions"
   ```

## Keyboard Shortcuts

- `Ctrl+K`: Open inline AI chat
- `Ctrl+Shift+C`: Open Cascade panel
- `Alt+D`: Quick debug suggestion
- `Ctrl+I`: AI code generation
- `Tab`: Accept AI suggestion
- `Esc`: Dismiss AI suggestion

## Best Practices

1. **Context is King**
   - Always use `@workspace` or `@file` to include context
   - Paste relevant error messages

2. **Be Specific**
   - Instead of: "Fix error"
   - Use: "Fix NullPointerException in MainActivity.java line 45"

3. **Iterative Approach**
   - Start with high-level fixes
   - Then drill down to specific issues

4. **Use the Right Model**
   - Claude 3 Opus: Complex logic, architecture
   - GPT-4 Turbo: Android-specific issues
   - Claude 3 Sonnet: Quick fixes, explanations

## Example Workflow

1. **Start build:**
   ```bash
   ./auto-build-fix.sh
   ```

2. **If build fails, open Cascade:**
   - Copy error from `build_debug.log`
   - Paste in Cascade with: "Fix this Android build error"

3. **Apply suggested fixes:**
   - Let AI generate the fix
   - Review and apply changes

4. **Verify fix:**
   ```bash
   ./gradlew assembleDebug
   ```

## Troubleshooting AI

If AI suggestions aren't working well:

1. **Clear AI cache:**
   ```bash
   rm -rf ~/.config/Windsurf/AI/cache/*
   ```

2. **Restart Windsurf with fresh AI:**
   ```bash
   pkill windsurf && ./windsurf-performance.sh
   ```

3. **Check AI status:**
   - View > Output > AI Language Server

## Pro Tips

1. **Multi-model approach:**
   - Use Claude for initial code
   - Use GPT-4 for Android-specific refinements
   - Use Codeium for quick completions

2. **Context switching:**
   - Switch models based on task
   - Use lighter models for simple tasks

3. **Batch operations:**
   - Group similar fixes together
   - Use Cascade for multi-file refactoring

Remember: AI is your coding partner, not a replacement for understanding your code!
