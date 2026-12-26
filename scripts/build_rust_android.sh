#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
REPO_ROOT="$(cd "$SCRIPT_DIR/.." && pwd)"
CRATE_DIR="$REPO_ROOT/rust/zelton_native"
JNILIBS_DIR="$REPO_ROOT/core/src/main/jniLibs"

if [ -z "${ANDROID_HOME:-}" ]; then
  ANDROID_HOME="$HOME/.local/share/zelton-toolchain/android-sdk"
fi

if [ ! -d "$ANDROID_HOME/ndk" ]; then
  echo "Error: NDK directory not found under $ANDROID_HOME/ndk" >&2
  exit 1
fi

NDK_DIR="$(ls -1d "$ANDROID_HOME/ndk"/* | sort -V | tail -n 1)"
echo "Using NDK: $NDK_DIR"

HOST_OS="$(uname -s)"
HOST_ARCH="$(uname -m)"
if [ "$HOST_OS" = "Darwin" ]; then
  if [ "$HOST_ARCH" = "arm64" ] && [ -d "$NDK_DIR/toolchains/llvm/prebuilt/darwin-arm64" ]; then
    PREBUILT_TAG="darwin-arm64"
  else
    PREBUILT_TAG="darwin-x86_64"
  fi
else
  PREBUILT_TAG="linux-x86_64"
fi

TOOLCHAIN_BIN="$NDK_DIR/toolchains/llvm/prebuilt/$PREBUILT_TAG/bin"
if [ ! -d "$TOOLCHAIN_BIN" ]; then
  echo "Error: LLVM toolchain bin not found at $TOOLCHAIN_BIN" >&2
  exit 1
fi

export CC_aarch64_linux_android="$TOOLCHAIN_BIN/aarch64-linux-android26-clang"
export CARGO_TARGET_AARCH64_LINUX_ANDROID_LINKER="$CC_aarch64_linux_android"

export CC_armv7_linux_androideabi="$TOOLCHAIN_BIN/armv7a-linux-androideabi26-clang"
export CARGO_TARGET_ARMV7_LINUX_ANDROID_LINKER="$CC_armv7_linux_androideabi"
export CARGO_TARGET_ARMV7_LINUX_ANDROIDEABI_LINKER="$CC_armv7_linux_androideabi"

export CC_x86_64_linux_android="$TOOLCHAIN_BIN/x86_64-linux-android26-clang"
export CARGO_TARGET_X86_64_LINUX_ANDROID_LINKER="$CC_x86_64_linux_android"

export AR_aarch64_linux_android="$TOOLCHAIN_BIN/llvm-ar"
export AR_armv7_linux_androideabi="$TOOLCHAIN_BIN/llvm-ar"
export AR_x86_64_linux_android="$TOOLCHAIN_BIN/llvm-ar"

cd "$CRATE_DIR"

cargo build --release --target aarch64-linux-android
cargo build --release --target armv7-linux-androideabi
cargo build --release --target x86_64-linux-android

mkdir -p "$JNILIBS_DIR/arm64-v8a" "$JNILIBS_DIR/armeabi-v7a" "$JNILIBS_DIR/x86_64"
cp "$CRATE_DIR/target/aarch64-linux-android/release/libzelton_native.so" "$JNILIBS_DIR/arm64-v8a/libzelton_native.so"
cp "$CRATE_DIR/target/armv7-linux-androideabi/release/libzelton_native.so" "$JNILIBS_DIR/armeabi-v7a/libzelton_native.so"
cp "$CRATE_DIR/target/x86_64-linux-android/release/libzelton_native.so" "$JNILIBS_DIR/x86_64/libzelton_native.so"

echo "Built and copied libzelton_native.so to $JNILIBS_DIR"
ls -lh "$JNILIBS_DIR"/*/libzelton_native.so
