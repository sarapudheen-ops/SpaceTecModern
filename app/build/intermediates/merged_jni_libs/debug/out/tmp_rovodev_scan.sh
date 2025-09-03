#!/usr/bin/env bash
set -euo pipefail

OUT_JSON="tmp_rovodev_inventory.json"
OUT_TXT="tmp_rovodev_report.txt"
DIR="armeabi-v7a"

jq_available() {
  command -v jq >/dev/null 2>&1
}

echo "[]" > "$OUT_JSON"
: > "$OUT_TXT"

scan_file() {
  local f="$1"
  local base
  base=$(basename "$f")

  local ftype arch abi soname needed exports sha1 size
  ftype=$(file -b "$f" || true)
  sha1=$(sha1sum "$f" | awk '{print $1}')
  size=$(stat -c %s "$f")

  # ELF header
  arch=""
  abi=""
  if [[ "$ftype" == ELF* ]]; then
    arch=$(readelf -h "$f" 2>/dev/null | awk -F: '/Machine:/ {gsub(/^ +/, "", $2); print $2}')
    abi=$(readelf -h "$f" 2>/dev/null | awk -F: '/OS\/ABI:/ {gsub(/^ +/, "", $2); print $2}')
  fi

  # Dynamic section: SONAME & NEEDED
  soname=""
  needed=()
  if readelf -d "$f" >/tmp/tmp_rovodev_dyn.$$ 2>&1; then
    soname=$(awk -F'[][]' '/SONAME/ {print $2}' /tmp/tmp_rovodev_dyn.$$ | head -n1)
    while IFS= read -r line; do
      n=$(echo "$line" | awk -F'[][]' '{print $2}')
      [[ -n "$n" ]] && needed+=("$n")
    done < <(grep NEEDED /tmp/tmp_rovodev_dyn.$$ || true)
  fi
  rm -f /tmp/tmp_rovodev_dyn.$$ || true

  # Exported symbols count (global functions)
  exports=$(readelf -Ws "$f" 2>/dev/null | awk '$4=="FUNC" && $7!="UND" {cnt++} END {print cnt+0}')

  # Interesting strings (top few)
  local interesting_strings
  interesting_strings=$(strings -n 6 "$f" 2>/dev/null | grep -i -E "(openssl|libssl|libcrypto|magisk|root|j2534|maxidas|bluetooth|pdf|sqlite|zip|unzip|proto|protobuf|json|fresco|pdfium|stl|gnustl|libc\+\+|dex|multidex|passthru)" | head -n 25 | sed 's/"/\\"/g')

  # Embedded signatures
  local has_zip has_sqlite has_pdf has_png has_7z has_rar zip_off sqlite_off pdf_off png_off
  has_zip=0; has_sqlite=0; has_pdf=0; has_png=0; has_7z=0; has_rar=0
  zip_off=""; sqlite_off=""; pdf_off=""; png_off=""

  if grep -aobP '\x50\x4B\x03\x04' "$f" >/tmp/tmp_rovodev_zip.$$ 2>/dev/null; then
    has_zip=1
    zip_off=$(head -n1 /tmp/tmp_rovodev_zip.$$ | cut -d: -f1)
  fi
  rm -f /tmp/tmp_rovodev_zip.$$ || true

  if grep -aob "SQLite format 3" "$f" >/tmp/tmp_rovodev_sqlite.$$ 2>/dev/null; then
    has_sqlite=1
    sqlite_off=$(head -n1 /tmp/tmp_rovodev_sqlite.$$ | cut -d: -f1)
  fi
  rm -f /tmp/tmp_rovodev_sqlite.$$ || true

  if grep -aob "%PDF-" "$f" >/tmp/tmp_rovodev_pdf.$$ 2>/dev/null; then
    has_pdf=1
    pdf_off=$(head -n1 /tmp/tmp_rovodev_pdf.$$ | cut -d: -f1)
  fi
  rm -f /tmp/tmp_rovodev_pdf.$$ || true

  if grep -aobP '\x89\x50\x4E\x47\x0D\x0A\x1A\x0A' "$f" >/tmp/tmp_rovodev_png.$$ 2>/dev/null; then
    has_png=1
    png_off=$(head -n1 /tmp/tmp_rovodev_png.$$ | cut -d: -f1)
  fi
  rm -f /tmp/tmp_rovodev_png.$$ || true

  if grep -aob "7z\xBC\xAF'\x1C" "$f" >/dev/null 2>&1; then has_7z=1; fi
  if grep -aob "Rar!" "$f" >/dev/null 2>&1; then has_rar=1; fi

  # Write to text report
  {
    echo "=== $base ==="
    echo "type: $ftype"
    echo "sha1: $sha1 size: $size bytes"
    [[ -n "$arch" ]] && echo "arch: $arch" || true
    [[ -n "$abi" ]] && echo "abi: $abi" || true
    [[ -n "$soname" ]] && echo "soname: $soname" || true
    if ((${#needed[@]})); then
      echo "needed: ${needed[*]}"
    fi
    echo "exported_funcs: $exports"
    echo "strings:"
    echo "$interesting_strings" | sed 's/^/  /'
    echo "embeds: zip=$has_zip(off=$zip_off) sqlite=$has_sqlite(off=$sqlite_off) pdf=$has_pdf(off=$pdf_off) png=$has_png(off=$png_off) 7z=$has_7z rar=$has_rar"
    echo
  } >> "$OUT_TXT"

  # JSON append (manual to avoid requiring jq)
  local needed_json="[]"
  if ((${#needed[@]})); then
    needed_json="[\"$(IFS='\" ,\"'; echo "${needed[*]}")\"]"
  fi

  # Escape strings for JSON
  local esc_istrings
  esc_istrings=$(echo "$interesting_strings" | python3 -c 'import json,sys; print(json.dumps(sys.stdin.read().strip().split("\n")))' 2>/dev/null || echo '[]')

  local obj
  obj=$(cat <<JSON
{
  "file": "$base",
  "type": "$ftype",
  "sha1": "$sha1",
  "size": $size,
  "arch": "$arch",
  "abi": "$abi",
  "soname": "$soname",
  "needed": $needed_json,
  "exported_funcs": $exports,
  "strings": $esc_istrings,
  "embeds": {
    "zip": {"present": $has_zip, "offset": "${zip_off}"},
    "sqlite": {"present": $has_sqlite, "offset": "${sqlite_off}"},
    "pdf": {"present": $has_pdf, "offset": "${pdf_off}"},
    "png": {"present": $has_png, "offset": "${png_off}"},
    "7z": $has_7z,
    "rar": $has_rar
  }
}
JSON
)

  # Append to JSON array
  python3 - "$OUT_JSON" "$obj" <<'PY'
import json, sys
path, obj = sys.argv[1], sys.argv[2]
try:
    data = json.loads(open(path).read())
except Exception:
    data = []
data.append(json.loads(obj))
open(path, 'w').write(json.dumps(data, indent=2))
PY
}

for f in "$DIR"/*.so; do
  scan_file "$f"
done

echo "Scan complete. JSON: $OUT_JSON, Report: $OUT_TXT"