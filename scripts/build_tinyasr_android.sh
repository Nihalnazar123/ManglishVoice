#!/usr/bin/env bash
set -euo pipefail

# Builds TinyASR C API static libraries (Apache-2.0) for Android arm64-v8a and x86_64.
# Usage: scripts/build_tinyasr_android.sh [path-to-tinyasr-repo]

REPO_ROOT="$(cd "$(dirname "$0")/.." && pwd)"
TINYASR_SRC="${1:-$REPO_ROOT/../tinyasr-src}"
OUT_DIR="$REPO_ROOT/app/src/main/cpp"
NDK_DIR="${ANDROID_NDK_HOME:-$HOME/Android/Sdk/ndk/27.2.12479018}"
NDK_BIN="$NDK_DIR/toolchains/llvm/prebuilt/linux-x86_64/bin"
API_LEVEL="${ANDROID_API_LEVEL:-26}"

export PATH="$HOME/.cargo/bin:$PATH"

if [ ! -d "$TINYASR_SRC/.git" ]; then
  git clone --depth 1 --filter=blob:none --sparse https://github.com/dkaraush/tinyasr.git "$TINYASR_SRC"
  git -C "$TINYASR_SRC" sparse-checkout set src include
fi

mkdir -p "$OUT_DIR/include" "$OUT_DIR/prebuilt/arm64-v8a" "$OUT_DIR/prebuilt/x86_64"
cp "$TINYASR_SRC/include/tinyasr.h" "$OUT_DIR/include/tinyasr.h"

cd "$TINYASR_SRC"

echo "Building TinyASR $(git rev-parse --short HEAD) for aarch64-linux-android (API $API_LEVEL)..."
CC_aarch64_linux_android="$NDK_BIN/aarch64-linux-android${API_LEVEL}-clang" \
AR_aarch64_linux_android="$NDK_BIN/llvm-ar" \
CARGO_TARGET_AARCH64_LINUX_ANDROID_LINKER="$NDK_BIN/aarch64-linux-android${API_LEVEL}-clang" \
cargo build --release --features c-api --target aarch64-linux-android
cp target/aarch64-linux-android/release/libtinyasr.a "$OUT_DIR/prebuilt/arm64-v8a/libtinyasr.a"

echo "Building TinyASR $(git rev-parse --short HEAD) for x86_64-linux-android (API $API_LEVEL)..."
CC_x86_64_linux_android="$NDK_BIN/x86_64-linux-android${API_LEVEL}-clang" \
AR_x86_64_linux_android="$NDK_BIN/llvm-ar" \
CARGO_TARGET_X86_64_LINUX_ANDROID_LINKER="$NDK_BIN/x86_64-linux-android${API_LEVEL}-clang" \
cargo build --release --features c-api --target x86_64-linux-android
cp target/x86_64-linux-android/release/libtinyasr.a "$OUT_DIR/prebuilt/x86_64/libtinyasr.a"

ls -lh "$OUT_DIR/prebuilt/arm64-v8a/libtinyasr.a" "$OUT_DIR/prebuilt/x86_64/libtinyasr.a"
