#!/bin/bash
set -eu
cd "$(dirname "$0")"
mkdir -p build/bin
cmake -S native -B build/vulkan -G Ninja -DCMAKE_BUILD_TYPE=Release -DGGML_VULKAN=ON -DCMAKE_CXX_FLAGS_RELEASE="-O2 -DNDEBUG"
cmake --build build/vulkan --target docai-vulkan -j "${JOBS:-3}"
cp build/vulkan/docai-vulkan build/bin/
