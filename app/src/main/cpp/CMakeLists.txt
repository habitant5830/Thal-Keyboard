cmake_minimum_required(VERSION 3.22.1)

project(thalkeyboard LANGUAGES C)

set(GOVARNAM_INCLUDE_DIR
    "${CMAKE_CURRENT_SOURCE_DIR}/include/${ANDROID_ABI}"
)

add_library(govarnam SHARED IMPORTED)

set_target_properties(govarnam PROPERTIES
    IMPORTED_LOCATION
    "${CMAKE_CURRENT_SOURCE_DIR}/../jniLibs/${ANDROID_ABI}/libgovarnam.so"
    IMPORTED_NO_SONAME TRUE
)

add_library(govarnam_jni SHARED
    jni.c
)

target_include_directories(govarnam_jni PRIVATE
    "${GOVARNAM_INCLUDE_DIR}"
)

find_library(log-lib log)

target_link_libraries(govarnam_jni
    govarnam
    ${log-lib}
)