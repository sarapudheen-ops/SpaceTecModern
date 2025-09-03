#!/bin/bash

# Find all files with deprecated onBackPressed and replace with onBackPressedDispatcher
find app/src/main/java -name "*.kt" -type f -exec grep -l "override fun onBackPressed()" {} \; | while read file; do
    echo "Fixing $file"
    sed -i 's/override fun onBackPressed()/override fun onBackPressed()/g' "$file"
    sed -i '/override fun onBackPressed()/{n;s/super\.onBackPressed()/onBackPressedDispatcher.onBackPressed()/g;}' "$file"
done

# Fix onSupportNavigateUp calls
find app/src/main/java -name "*.kt" -type f -exec grep -l "onBackPressed()" {} \; | while read file; do
    echo "Fixing onSupportNavigateUp in $file"
    sed -i 's/onBackPressed()/onBackPressedDispatcher.onBackPressed()/g' "$file"
done

echo "Done fixing deprecated onBackPressed calls"
