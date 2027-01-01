#!/usr/bin/env bash
# Tacet Standalone ADB Debloating Script
# Applies package actions safely to Android user 0 only (never modifies /system).
# Defaults to --mode dry-run so nothing is changed unless you opt in.

set -euo pipefail

MODE="dry-run"
PRESET_FILE=""
LIST_FILE=""
SERIAL=""
BACKUP_FILE=""
INCLUDE_DEVELOPER=0

DEVELOPER_PACKAGES=(
  "com.rootlocalghost.tacet"
  "com.rootlocalghost.speech"
  "com.rootlocalghost.finflow"
  "com.rootlocalghost.metashred"
  "com.rootlocalghost.rook"
  "com.arca.expressive"
  "com.example.papers"
)

usage() {
  cat <<'EOF'
Usage: scripts/tacet-debloat.sh [options]

Options:
  --preset <file.json>    Read target packages from a Tacet exported JSON preset.
  --list <file.txt>       Read target packages from a text file (one package per line; # comments ignored).
  --mode <mode>           One of: dry-run (default), freeze, uninstall, restore.
  --serial <id>           Target a specific ADB device serial.
  --backup <file.txt>     Write matched package states to a backup file before applying changes.
  --include-developer     Do not skip rootLocalGhost Developer-tagged apps.
  -h, --help              Show this help message.

Examples:
  # Preview actions from a Tacet JSON preset
  ./scripts/tacet-debloat.sh --preset tacet_preset.json

  # Freeze packages listed in a text file
  ./scripts/tacet-debloat.sh --list bloat.txt --mode freeze

  # Uninstall for user 0 (reversible with restore)
  ./scripts/tacet-debloat.sh --preset tacet_preset.json --mode uninstall --backup backup.txt

  # Restore previously uninstalled/frozen packages
  ./scripts/tacet-debloat.sh --list bloat.txt --mode restore
EOF
}

is_developer_pkg() {
  local pkg="$1"
  for dev in "${DEVELOPER_PACKAGES[@]}"; do
    if [[ "$pkg" == "$dev" ]]; then
      return 0
    fi
  done
  return 1
}

while [[ $# -gt 0 ]]; do
  case "$1" in
    --preset)
      PRESET_FILE="${2:-}"
      shift 2
      ;;
    --list)
      LIST_FILE="${2:-}"
      shift 2
      ;;
    --mode)
      MODE="${2:-}"
      shift 2
      ;;
    --serial)
      SERIAL="${2:-}"
      shift 2
      ;;
    --backup)
      BACKUP_FILE="${2:-}"
      shift 2
      ;;
    --include-developer)
      INCLUDE_DEVELOPER=1
      shift
      ;;
    -h|--help)
      usage
      exit 0
      ;;
    *)
      echo "Unknown option: $1" >&2
      usage >&2
      exit 1
      ;;
  esac
done

case "$MODE" in
  dry-run|freeze|uninstall|restore) ;;
  *)
    echo "Invalid --mode '$MODE'. Expected: dry-run, freeze, uninstall, restore." >&2
    exit 1
    ;;
esac

if [[ -z "$PRESET_FILE" && -z "$LIST_FILE" ]]; then
  echo "Error: Provide --preset <file.json> or --list <file.txt>." >&2
  usage >&2
  exit 1
fi

if ! command -v adb >/dev/null 2>&1; then
  echo "Error: 'adb' not found in PATH." >&2
  exit 1
fi

ADB=(adb)
if [[ -n "$SERIAL" ]]; then
  ADB+=(-s "$SERIAL")
fi

# Collect target package names
PACKAGES=()
if [[ -n "$PRESET_FILE" ]]; then
  if [[ ! -f "$PRESET_FILE" ]]; then
    echo "Error: Preset file not found: $PRESET_FILE" >&2
    exit 1
  fi
  if command -v jq >/dev/null 2>&1; then
    while IFS= read -r line; do
      [[ -n "$line" ]] && PACKAGES+=("$line")
    done < <(jq -r '.packages[]?.packageName // empty' "$PRESET_FILE")
  elif command -v python3 >/dev/null 2>&1; then
    while IFS= read -r line; do
      [[ -n "$line" ]] && PACKAGES+=("$line")
    done < <(python3 -c '
import json, sys
with open(sys.argv[1], "r", encoding="utf-8") as f:
    data = json.load(f)
for entry in data.get("packages", []):
    pkg = entry.get("packageName", "").strip()
    if pkg:
        print(pkg)
' "$PRESET_FILE")
  else
    echo "Error: Install 'jq' or 'python3' to parse JSON presets." >&2
    exit 1
  fi
fi

if [[ -n "$LIST_FILE" ]]; then
  if [[ ! -f "$LIST_FILE" ]]; then
    echo "Error: List file not found: $LIST_FILE" >&2
    exit 1
  fi
  while IFS= read -r raw_line || [[ -n "$raw_line" ]]; do
    line="$(echo "$raw_line" | sed 's/#.*//' | xargs)"
    [[ -n "$line" ]] && PACKAGES+=("$line")
  done < "$LIST_FILE"
fi

if [[ ${#PACKAGES[@]} -eq 0 ]]; then
  echo "No packages found to process."
  exit 0
fi

# Deduplicate while preserving order
UNIQUE_PACKAGES=()
for pkg in "${PACKAGES[@]}"; do
  seen=0
  for existing in "${UNIQUE_PACKAGES[@]+"${UNIQUE_PACKAGES[@]}"}"; do
    if [[ "$existing" == "$pkg" ]]; then
      seen=1
      break
    fi
  done
  if [[ $seen -eq 0 ]]; then
    UNIQUE_PACKAGES+=("$pkg")
  fi
done

echo "Mode: $MODE | Targets: ${#UNIQUE_PACKAGES[@]}"

if [[ "$MODE" != "dry-run" ]]; then
  "${ADB[@]}" get-state >/dev/null
fi

if [[ -n "$BACKUP_FILE" && "$MODE" != "dry-run" ]]; then
  : > "$BACKUP_FILE"
  echo "# Tacet ADB backup ($(date -u +"%Y-%m-%dT%H:%M:%SZ"))" >> "$BACKUP_FILE"
  for pkg in "${UNIQUE_PACKAGES[@]}"; do
    echo "$pkg" >> "$BACKUP_FILE"
  done
  echo "Saved target list backup to: $BACKUP_FILE"
fi

applied=0
skipped=0
failed=0

for pkg in "${UNIQUE_PACKAGES[@]}"; do
  if [[ $INCLUDE_DEVELOPER -eq 0 ]] && is_developer_pkg "$pkg"; then
    echo "[SKIP] $pkg (rootLocalGhost Developer app)"
    skipped=$((skipped + 1))
    continue
  fi

  case "$MODE" in
    dry-run)
      echo "[DRY-RUN] Would process: $pkg"
      applied=$((applied + 1))
      ;;
    freeze)
      if "${ADB[@]}" shell pm disable-user --user 0 "$pkg" >/dev/null 2>&1; then
        echo "[FROZEN] $pkg"
        applied=$((applied + 1))
      else
        echo "[FAIL] Could not freeze: $pkg" >&2
        failed=$((failed + 1))
      fi
      ;;
    uninstall)
      if "${ADB[@]}" shell pm uninstall -k --user 0 "$pkg" >/dev/null 2>&1; then
        echo "[UNINSTALLED] $pkg"
        applied=$((applied + 1))
      else
        echo "[FAIL] Could not uninstall: $pkg" >&2
        failed=$((failed + 1))
      fi
      ;;
    restore)
      ok=0
      if "${ADB[@]}" shell cmd package install-existing --user 0 "$pkg" >/dev/null 2>&1; then
        ok=1
      fi
      if "${ADB[@]}" shell pm enable --user 0 "$pkg" >/dev/null 2>&1; then
        ok=1
      fi
      if [[ $ok -eq 1 ]]; then
        echo "[RESTORED] $pkg"
        applied=$((applied + 1))
      else
        echo "[FAIL] Could not restore: $pkg" >&2
        failed=$((failed + 1))
      fi
      ;;
  esac
done

echo "Done — applied: $applied, skipped: $skipped, failed: $failed"
