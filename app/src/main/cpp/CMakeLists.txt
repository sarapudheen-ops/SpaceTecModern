cmake_minimum_required(VERSION 3.10.2)

project("j2534")

add_library(
        j2534
        SHARED
        j2534-interface.cpp)

find_library(
        log-lib
        log)

target_link_libraries(
        j2534
        ${log-lib})
