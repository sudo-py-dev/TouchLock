#!/usr/bin/env bash
set -euo pipefail

cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.."

flags=(--kotlinlang-style --do-not-remove-unused-imports)
case "${1:-}" in
  '') ;;
  --check) flags+=(--dry-run --set-exit-if-changed) ;;
  *) printf 'Usage: %s [--check]\n' "$0" >&2; exit 2 ;;
esac

version=0.64
checksum=5b3d5286fd2defcc7dc8e28c21ddf156cc6b2d8682bdcd929ce4333e7a6201f2
if [[ -n ${KTFMT_JAR:-} ]]; then
  tool=$KTFMT_JAR
else
  tmp=$(mktemp -d)
  trap 'rm -rf -- "$tmp"' EXIT
  tool="$tmp/ktfmt.jar"
  curl -fsSLo "$tool" "https://repo.maven.apache.org/maven2/com/facebook/ktfmt/$version/ktfmt-$version-with-dependencies.jar"
fi
printf '%s  %s\n' "$checksum" "$tool" | sha256sum --check

git ls-files -z -- '*.kt' '*.kts' | xargs -0 -r java -jar "$tool" "${flags[@]}"
