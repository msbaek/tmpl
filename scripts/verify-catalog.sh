#!/usr/bin/env bash
# Verifies the file links and commit links of a markdown technique catalog.
#
# Usage: scripts/verify-catalog.sh [catalog-file]
#   default catalog: <repo root>/docs/technique-catalog.md
#
# - File link: a `](target)` whose target does not start with http://, https://, # or mailto:.
#   The `#anchor` part is stripped; relative targets resolve against the catalog file's directory.
# - Commit link: https://github.com/msbaek/tmpl/commit/<7-40 hex>, checked with
#   `git merge-base --is-ancestor <hash> origin/main` (local refs only, no fetch).
#   The hash may be followed only by a `#anchor`.
# - Malformed commit link: a target that starts with the commit prefix but does not match the
#   form above (e.g. a 6-character hash, a non-hex character, a trailing `/` or `?query`).
#   It is reported as `MALFORMED COMMIT: <target>`, counts as a failure, and is not counted
#   in the "commits" number.
# - Any other URL is ignored. Duplicate targets are counted once.
#
# Limits:
# - Links are extracted textually. Reference-style links (`[x][ref]`) are not checked, and
#   link syntax inside code spans or code blocks is treated as a real link.
# - `commit_prefix` names the repository whose commit URLs are checked. A project copied from
#   this repository changes it to its own GitHub commit URL prefix.
#
# Exit code: 0 = all links valid, 1 = at least one missing or malformed, 2 = catalog file not found.
set -u

repo_root="$(cd "$(dirname "$0")/.." && pwd)"
catalog="${1:-$repo_root/docs/technique-catalog.md}"

if [ ! -f "$catalog" ]; then
  echo "catalog not found: $catalog" >&2
  exit 2
fi

catalog_dir="$(cd "$(dirname "$catalog")" && pwd)"
commit_prefix='https://github.com/msbaek/tmpl/commit/'

# All link targets, one per line: `](target)` -> `target`.
targets="$(grep -oE '\]\([^)]+\)' "$catalog" | sed -E 's/^\]\((.*)\)$/\1/')"

files=""
commits=""
malformed=""
while IFS= read -r target; do
  [ -n "$target" ] || continue
  case "$target" in
    "$commit_prefix"*)
      # Hash part: 7-40 hex characters, optionally followed by a `#anchor`.
      hash="$(printf '%s' "${target#"$commit_prefix"}" | sed -nE 's/^([0-9a-fA-F]{7,40})(#.*)?$/\1/p')"
      if [ -n "$hash" ]; then
        commits="$commits$hash"$'\n'
      else
        malformed="$malformed$target"$'\n'
      fi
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
malformed="$(printf '%s' "$malformed" | sort -u)"

file_count=0
commit_count=0
failed=0

while IFS= read -r target; do
  [ -n "$target" ] || continue
  echo "MALFORMED COMMIT: $target"
  failed=$((failed + 1))
done <<EOF
$malformed
EOF

while IFS= read -r path; do
  [ -n "$path" ] || continue
  file_count=$((file_count + 1))
  case "$path" in
    /*) resolved="$path" ;;
    *) resolved="$catalog_dir/$path" ;;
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
