cmake_minimum_required(VERSION 3.22.1)
project(ndk_pic LANGUAGES C)

add_library(ndk_pic SHARED native_image.c)

target_compile_options(ndk_pic PRIVATE -Wall -Wextra -Werror)

# Android 15+ devices may use 16 KB pages. LOAD segments must be aligned to match.
target_link_options(ndk_pic PRIVATE "-Wl,-z,max-page-size=16384")
