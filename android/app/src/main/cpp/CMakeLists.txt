cmake_minimum_required(VERSION 3.22)
project(orre_diagnostics LANGUAGES C)

add_library(orre_diagnostics SHARED diagnostics.c)
target_compile_features(orre_diagnostics PRIVATE c_std_11)
target_compile_options(orre_diagnostics PRIVATE -Wall -Wextra -Werror)
target_link_libraries(orre_diagnostics PRIVATE log)
