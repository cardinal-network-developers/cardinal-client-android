#!/bin/sh
# Builds the service for phones and puts it where the app picks it up.
set -eu
here=$(cd "$(dirname "$0")/.." && pwd)
node=${CARDINAL_NODE:-$here/../node}
ndk=${ANDROID_NDK:-$here/../.tools/android-ndk-r27c}/toolchains/llvm/prebuilt/linux-x86_64/bin
export CARGO_TARGET_X86_64_LINUX_ANDROID_LINKER=$ndk/x86_64-linux-android29-clang
export CC_x86_64_linux_android=$ndk/x86_64-linux-android29-clang
export AR_x86_64_linux_android=$ndk/llvm-ar
export CARGO_TARGET_AARCH64_LINUX_ANDROID_LINKER=$ndk/aarch64-linux-android29-clang
export CC_aarch64_linux_android=$ndk/aarch64-linux-android29-clang
export AR_aarch64_linux_android=$ndk/llvm-ar
for pair in x86_64-linux-android:x86_64 aarch64-linux-android:arm64-v8a; do
    target=${pair%:*}
    abi=${pair#*:}
    (cd "$node" && cargo build --release -p cardinald --no-default-features --bin cardinald --target "$target")
    mkdir -p "$here/app/src/main/jniLibs/$abi"
    cp "$node/target/$target/release/cardinald" "$here/app/src/main/jniLibs/$abi/libcardinald.so"
done
