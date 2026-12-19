#!/usr/bin/env bash
# Tests for scripts/verify-catalog.sh.
# Fixtures live under a mktemp -d directory; the repo working tree is never modified.
set -u

test_dir="$(cd "$(dirname "$0")" && pwd)"
repo_root="$(cd "$test_dir/.." && pwd)"
script="$test_dir/verify-catalog.sh"
readme="$repo_root/README.md"
commit_url="https://github.com/msbaek/tmpl/commit"

tmp="$(mktemp -d)"
trap 'rm -rf "$tmp"' EXIT

passed=0
failed=0

# write_fixture <name> <content>: creates $tmp/<name>.md and prints its path.
write_fixture() {
  printf '%s\n' "$2" > "$tmp/$1.md"
  printf '%s' "$tmp/$1.md"
}

# check <name> <expected exit> <expected output substring or empty> <command...>
check() {
  local name="$1" want_code="$2" want_out="$3"
  shift 3
  local out code
  out="$("$@" 2>&1)"
  code=$?
  if [ "$code" -ne "$want_code" ]; then
    echo "FAIL: $name (exit $code, expected $want_code)"
    failed=$((failed + 1))
    return
  fi
  if [ -n "$want_out" ]; then
    case "$out" in
      *"$want_out"*) ;;
      *)
        echo "FAIL: $name (output missing '$want_out')"
        failed=$((failed + 1))
        return
        ;;
    esac
  fi
  passed=$((passed + 1))
}

f="$(write_fixture existing "[r]($readme)")"
check existing_file_passes 0 "1 files, 0 commits, 0 failed" bash "$script" "$f"

f="$(write_fixture missing "[x](./no-such-file.md)")"
check missing_file_fails 1 "MISSING FILE: ./no-such-file.md" bash "$script" "$f"

f="$(write_fixture anchor "[r]($readme#L10)")"
check anchor_is_stripped 0 "" bash "$script" "$f"

f="$(write_fixture pushed "[c]($commit_url/85fc300)")"
check pushed_commit_passes 0 "0 files, 1 commits, 0 failed" bash "$script" "$f"

f="$(write_fixture unknown "[c]($commit_url/0000000)")"
check unknown_commit_fails 1 "MISSING COMMIT: 0000000" bash "$script" "$f"

f="$(write_fixture malformed "[c]($commit_url/85fc3g0)")"
check malformed_commit_fails 1 "MALFORMED COMMIT: $commit_url/85fc3g0" bash "$script" "$f"

f="$(write_fixture duplicates "[a]($readme) [b]($readme)
[c]($commit_url/85fc300) [d]($commit_url/85fc300)")"
check duplicates_counted_once 0 "1 files, 1 commits, 0 failed" bash "$script" "$f"

f="$(write_fixture external "[p](https://github.com/msbaek/msbaek-claude-plugins)")"
check external_url_ignored 0 "0 files, 0 commits, 0 failed" bash "$script" "$f"

f="$(write_fixture other_cwd "[r]($readme)")"
check runs_from_other_cwd 0 "" bash -c 'cd / && bash "$1" "$2"' _ "$script" "$f"

check missing_catalog_exits_2 2 "" bash "$script" "$tmp/no-such-catalog.md"

echo "$passed passed, $failed failed"
[ "$failed" -eq 0 ]
