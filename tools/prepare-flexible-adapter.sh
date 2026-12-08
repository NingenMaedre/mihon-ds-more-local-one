#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")/.."
revision=c80135339bcff5f7f8c2c2380329dfc155b26232
work=tools/flexible-adapter/build
checkout="$work/checkout"
sources="$work/upstream"
mkdir -p "$checkout" "$sources"
if ! git -C "$checkout" cat-file -e "${revision}^{commit}" 2>/dev/null; then
    git -C "$checkout" init -q
    git -C "$checkout" fetch --no-tags --depth=1 https://github.com/arkon/FlexibleAdapter.git "$revision"
fi
git -C "$checkout" archive "$revision" flexible-adapter/src/main |
    tar -x --directory="$sources" --strip-components=1
./gradlew --project-dir tools/flexible-adapter \
    -Pandroid.useAndroidX=true -Pandroid.nonTransitiveRClass=false publish "$@"
