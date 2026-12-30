cmake_minimum_required(VERSION 3.22.1)
project(tinyasr_jni LANGUAGES C CXX)

set(TINYASR_LIB "${CMAKE_CURRENT_SOURCE_DIR}/prebuilt/${ANDROID_ABI}/libtinyasr.a")

if(EXISTS "${TINYASR_LIB}")
    add_library(tinyasr STATIC IMPORTED)
    set_target_properties(tinyasr PROPERTIES IMPORTED_LOCATION "${TINYASR_LIB}")

    add_library(tinyasr_jni SHARED tinyasr_jni.cpp)
    target_include_directories(tinyasr_jni PRIVATE "${CMAKE_CURRENT_SOURCE_DIR}/include")
    target_link_libraries(tinyasr_jni tinyasr m dl log)
    target_compile_options(tinyasr_jni PRIVATE -Wall -Wextra -O2)
    target_link_options(tinyasr_jni PRIVATE -Wl,-z,max-page-size=16384)
else()
    message(STATUS "Prebuilt libtinyasr.a not found for ABI ${ANDROID_ABI}; skipping tinyasr_jni.")
endif()
