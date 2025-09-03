#!/bin/bash

# SpaceTecModern Code Analysis Script
# This script provides convenient commands for running code analysis tools

# Colors for output
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
NC='\033[0m' # No Color

# Function to print colored output
print_header() {
    echo -e "${BLUE}========================================${NC}"
    echo -e "${BLUE}$1${NC}"
    echo -e "${BLUE}========================================${NC}"
}

print_success() {
    echo -e "${GREEN}✓ $1${NC}"
}

print_error() {
    echo -e "${RED}✗ $1${NC}"
}

print_warning() {
    echo -e "${YELLOW}⚠ $1${NC}"
}

# Run Detekt analysis
run_detekt() {
    print_header "Running Detekt Code Analysis"
    ./gradlew detekt
    if [ $? -eq 0 ]; then
        print_success "Detekt analysis completed successfully"
        echo -e "${GREEN}Check the report at: app/build/reports/detekt/detekt.html${NC}"
    else
        print_error "Detekt found issues. Check the report for details."
    fi
}

# Run Detekt with auto-correct
run_detekt_fix() {
    print_header "Running Detekt with Auto-correct"
    ./gradlew detektAutoCorrect
    if [ $? -eq 0 ]; then
        print_success "Detekt auto-correct completed"
    else
        print_error "Detekt auto-correct encountered issues"
    fi
}

# Run ktlint check
run_ktlint() {
    print_header "Running Ktlint Code Style Check"
    ./gradlew ktlintCheck
    if [ $? -eq 0 ]; then
        print_success "Ktlint check passed"
    else
        print_error "Ktlint found style issues"
    fi
}

# Run ktlint format
run_ktlint_format() {
    print_header "Running Ktlint Format"
    ./gradlew ktlintFormat
    if [ $? -eq 0 ]; then
        print_success "Ktlint formatting completed"
    else
        print_error "Ktlint formatting encountered issues"
    fi
}

# Run Android Lint
run_android_lint() {
    print_header "Running Android Lint"
    ./gradlew lint
    if [ $? -eq 0 ]; then
        print_success "Android Lint completed"
        echo -e "${GREEN}Check the report at: app/build/reports/lint-results.html${NC}"
    else
        print_warning "Android Lint found issues"
    fi
}

# Run all checks
run_all_checks() {
    print_header "Running All Code Analysis Tools"
    
    run_ktlint
    echo ""
    
    run_detekt
    echo ""
    
    run_android_lint
    echo ""
    
    print_header "Code Analysis Complete"
}

# Fix all issues
fix_all() {
    print_header "Auto-fixing Code Issues"
    
    run_ktlint_format
    echo ""
    
    run_detekt_fix
    echo ""
    
    print_header "Auto-fix Complete"
}

# Generate baseline for Detekt
generate_detekt_baseline() {
    print_header "Generating Detekt Baseline"
    ./gradlew detektBaseline
    if [ $? -eq 0 ]; then
        print_success "Detekt baseline generated at: app/detekt-baseline.xml"
    else
        print_error "Failed to generate Detekt baseline"
    fi
}

# Main menu
case "$1" in
    "check")
        run_all_checks
        ;;
    "fix")
        fix_all
        ;;
    "detekt")
        run_detekt
        ;;
    "detekt-fix")
        run_detekt_fix
        ;;
    "ktlint")
        run_ktlint
        ;;
    "ktlint-format")
        run_ktlint_format
        ;;
    "lint")
        run_android_lint
        ;;
    "baseline")
        generate_detekt_baseline
        ;;
    *)
        echo "SpaceTecModern Code Analysis Tool"
        echo ""
        echo "Usage: ./code-analysis.sh [command]"
        echo ""
        echo "Commands:"
        echo "  check          - Run all code analysis tools"
        echo "  fix            - Auto-fix all fixable issues"
        echo "  detekt         - Run Detekt analysis only"
        echo "  detekt-fix     - Run Detekt with auto-correct"
        echo "  ktlint         - Run ktlint check only"
        echo "  ktlint-format  - Format code with ktlint"
        echo "  lint           - Run Android Lint only"
        echo "  baseline       - Generate Detekt baseline"
        ;;
esac
