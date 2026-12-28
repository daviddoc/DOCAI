#!/bin/bash
set -eu
cd "$(dirname "$0")"
export PATH="$ANDROID_HOME/cmake/3.22.1/bin:$PATH"
mkdir -p out/lib/arm64-v8a
cmake -S native ${CMAKE_ARGS:-} -B out/native -G Ninja -DCMAKE_TOOLCHAIN_FILE="$ANDROID_HOME/ndk/26.3.11579264/build/cmake/android.toolchain.cmake" -DANDROID_ABI=arm64-v8a -DANDROID_PLATFORM=android-29 -DANDROID_STL=c++_static -DCMAKE_BUILD_TYPE=Release -DCMAKE_CXX_FLAGS_RELEASE="-O2 -DNDEBUG" -DCMAKE_C_FLAGS_RELEASE="-O2 -DNDEBUG"
cmake --build out/native --target docia -j "${JOBS:-5}"
cp out/native/libdocia.so out/lib/arm64-v8a/
