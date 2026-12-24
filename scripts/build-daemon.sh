#!/bin/sh
# Builds the service for phones and puts it where the app picks it up: the
# 2 line's (`cardinald2`, node fresh-start), as libcardinald2.so; and the
# library Apps is drawn by (native/), which takes the node from ../node.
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
# Android 15 and later phones may use 16 KB memory pages, and warn about
# (or refuse) a library laid out for 4 KB ones.
export CARGO_TARGET_X86_64_LINUX_ANDROID_RUSTFLAGS="-C link-arg=-Wl,-z,max-page-size=16384"
export CARGO_TARGET_AARCH64_LINUX_ANDROID_RUSTFLAGS="-C link-arg=-Wl,-z,max-page-size=16384"
for pair in x86_64-linux-android:x86_64 aarch64-linux-android:arm64-v8a; do
    target=${pair%:*}
    abi=${pair#*:}
    (cd "$node" && cargo build --release -p cardinald --no-default-features --bin cardinald2 --target "$target")
    mkdir -p "$here/app/src/main/jniLibs/$abi"
    rm -f "$here/app/src/main/jniLibs/$abi/libcardinald.so"
    cp "$node/target/$target/release/cardinald2" "$here/app/src/main/jniLibs/$abi/libcardinald2.so"
    (cd "$here/native" && cargo build --release --target "$target")
    cp "$here/native/target/$target/release/libcardinal_window.so" "$here/app/src/main/jniLibs/$abi/"
    # Every segment must be aligned to 16 KB at least.
    for lib in libcardinald2.so libcardinal_window.so; do
        for align in $("$ndk/llvm-readelf" -lW "$here/app/src/main/jniLibs/$abi/$lib" |
            awk '$1 == "LOAD" { print $NF }'); do
            if [ $((align)) -lt 16384 ]; then
                echo "$lib for $abi is aligned to $align, not 16 KB pages" >&2
                exit 1
            fi
        done
    done
done
# For the drive's apps part: the node's command-line calendar, a program of
# the application interface, among the app's own libraries twice (two
# programs), which a debuggable build runs when a drive asks
# (TestPrograms.kt). Never for a build that is given to anyone.
if [ "${CARDINAL_TEST_PROGRAMS:-}" = 1 ]; then
    (cd "$node" && cargo build --release -p cardinal-calendar --target x86_64-linux-android)
    for p in a b; do
        cp "$node/target/x86_64-linux-android/release/cardinal-calendar" "$here/app/src/main/jniLibs/x86_64/libcalendar_$p.so"
    done
else
    rm -f "$here"/app/src/main/jniLibs/*/libcalendar_*.so
fi
