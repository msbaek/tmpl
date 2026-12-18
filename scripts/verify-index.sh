#!/usr/bin/env bash
# Verifies the file links and commit links of a markdown technique index.
#
# Usage: scripts/verify-index.sh [index-file]
#   default index: <repo root>/docs/technique-index.md
#
# - File link: a `](target)` whose target does not start with http://, https://, # or mailto:.
#   The `#anchor` part is stripped; relative targets resolve against the index file's directory.
# - Commit link: https://github.com/msbaek/tmpl/commit/<7-40 hex>, checked with
#   `git merge-base --is-ancestor <hash> origin/main` (local refs only, no fetch).
# - Any other URL is ignored. Duplicate targets are counted once.
#
# Exit code: 0 = all links valid, 1 = at least one missing, 2 = index file not found.
set -u

repo_root="$(cd "$(dirname "$0")/.." && pwd)"
index="${1:-$repo_root/docs/technique-index.md}"

if [ ! -f "$index" ]; then
  echo "index not found: $index" >&2
  exit 2
fi

index_dir="$(cd "$(dirname "$index")" && pwd)"
commit_prefix='https://github.com/msbaek/tmpl/commit/'

# All link targets, one per line: `](target)` -> `target`.
targets="$(grep -oE '\]\([^)]+\)' "$index" | sed -E 's/^\]\((.*)\)$/\1/')"

files=""
commits=""
while IFS= read -r target; do
  [ -n "$target" ] || continue
  case "$target" in
    "$commit_prefix"*)
      hash="$(printf '%s' "$target" | sed -nE 's#^https://github\.com/msbaek/tmpl/commit/([0-9a-fA-F]{7,40})(\#.*)?$#\1#p')"
      [ -n "$hash" ] && commits="$commits$hash"$'\n'
      ;;
    http://* | https://* | '#'* | mailto:*)
      ;;
    *)
      files="$files${target%%#*}"$'\n'
      ;;
  esac
done <<EOF
$targets
EOF

files="$(printf '%s' "$files" | sort -u)"
commits="$(printf '%s' "$commits" | sort -u)"

file_count=0
commit_count=0
failed=0

while IFS= read -r path; do
  [ -n "$path" ] || continue
  file_count=$((file_count + 1))
  case "$path" in
    /*) resolved="$path" ;;
    *) resolved="$index_dir/$path" ;;
  esac
  if [ ! -e "$resolved" ]; then
    echo "MISSING FILE: $path"
    failed=$((failed + 1))
  fi
done <<EOF
$files
EOF

while IFS= read -r hash; do
  [ -n "$hash" ] || continue
  commit_count=$((commit_count + 1))
  if ! git -C "$repo_root" merge-base --is-ancestor "$hash" origin/main 2>/dev/null; then
    echo "MISSING COMMIT: $hash"
    failed=$((failed + 1))
  fi
done <<EOF
$commits
EOF

echo "checked: $file_count files, $commit_count commits, $failed failed"
[ "$failed" -eq 0 ]
