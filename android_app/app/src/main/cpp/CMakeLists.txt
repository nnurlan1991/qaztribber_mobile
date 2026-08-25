cmake_minimum_required(VERSION 3.22.1)
project(mel_native)

add_library(kissfft STATIC
    kiss_fft/kiss_fft.c
    kiss_fft/kiss_fftr.c
)
target_include_directories(kissfft PUBLIC kiss_fft)
target_compile_options(kissfft PRIVATE -O3 -DNDEBUG)

add_library(mel_native SHARED
    mel_native.cpp
)
target_link_libraries(mel_native
    kissfft
    log
)
target_compile_options(mel_native PRIVATE -O3)
