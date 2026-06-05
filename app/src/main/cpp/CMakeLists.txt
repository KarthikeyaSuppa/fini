cmake_minimum_required(VERSION 3.22.1)
project(fini_llama_jni)

# ── Prebuilt core libraries (llama.cpp b9482) ─────────────────────────────────
# Only libllama.so + libggml.so + libggml-base.so are real link-time deps of the
# bridge. The CPU backend variants (libggml-cpu-android_armvX.so) are dlopen'd at
# runtime by libggml.so and pre-registered from Kotlin via System.loadLibrary.
add_library(ggml-base SHARED IMPORTED)
set_target_properties(ggml-base PROPERTIES
    IMPORTED_LOCATION "${CMAKE_SOURCE_DIR}/../jniLibs/${ANDROID_ABI}/libggml-base.so"
)

add_library(ggml SHARED IMPORTED)
set_target_properties(ggml PROPERTIES
    IMPORTED_LOCATION "${CMAKE_SOURCE_DIR}/../jniLibs/${ANDROID_ABI}/libggml.so"
)

add_library(llama SHARED IMPORTED)
set_target_properties(llama PROPERTIES
    IMPORTED_LOCATION "${CMAKE_SOURCE_DIR}/../jniLibs/${ANDROID_ABI}/libllama.so"
)

# ── JNI bridge (compiled into libfini_llama_jni.so) ──────────────────────────
add_library(fini_llama_jni SHARED llama_jni.cpp)

# Official b9482 headers are vendored here (must match the bundled .so ABI).
target_include_directories(fini_llama_jni PRIVATE ${CMAKE_SOURCE_DIR}/include)

target_link_libraries(fini_llama_jni
    llama
    ggml
    ggml-base
    android
    log
)

target_compile_features(fini_llama_jni PRIVATE cxx_std_17)
target_compile_options(fini_llama_jni PRIVATE -O2 -fvisibility=hidden)
