cmake_minimum_required(VERSION 3.22)
project(discord_stub LANGUAGES C)

# Export real LLVM emulated TLS (__emutls_get_address) from the NDK's compiler-rt
# so prebuilt libgxcore.so resolves its DT_NEEDED symbol table cleanly.
execute_process(
    COMMAND ${CMAKE_C_COMPILER} --target=aarch64-none-linux-android${ANDROID_PLATFORM_LEVEL} -print-file-name=libclang_rt.builtins-aarch64-android.a
    OUTPUT_VARIABLE BUILTINS_LIB
    OUTPUT_STRIP_TRAILING_WHITESPACE
)
if(NOT EXISTS "${BUILTINS_LIB}")
    get_filename_component(NDK_BIN_DIR "${CMAKE_C_COMPILER}" DIRECTORY)
    file(GLOB BUILTINS_CANDIDATES "${NDK_BIN_DIR}/../lib/clang/*/lib/linux/libclang_rt.builtins-aarch64-android.a")
    list(GET BUILTINS_CANDIDATES 0 BUILTINS_LIB)
endif()
if(NOT EXISTS "${BUILTINS_LIB}")
    message(FATAL_ERROR "Could not locate libclang_rt.builtins-aarch64-android.a (checked via ${CMAKE_C_COMPILER})")
endif()

set(EMUTLS_OBJ "${CMAKE_CURRENT_BINARY_DIR}/emutls.c.o")
execute_process(
    COMMAND ${CMAKE_AR} x "${BUILTINS_LIB}" emutls.c.o
    WORKING_DIRECTORY "${CMAKE_CURRENT_BINARY_DIR}"
    RESULT_VARIABLE EMUTLS_RES
)
if(NOT EMUTLS_RES EQUAL 0 OR NOT EXISTS "${EMUTLS_OBJ}")
    message(FATAL_ERROR "Failed to extract emutls.c.o from ${BUILTINS_LIB}")
endif()

add_library(discord_partner_sdk SHARED discord_stub.c "${EMUTLS_OBJ}")
set_source_files_properties("${EMUTLS_OBJ}" PROPERTIES EXTERNAL_OBJECT TRUE GENERATED TRUE)
set_target_properties(discord_partner_sdk PROPERTIES
    OUTPUT_NAME "discord_partner_sdk"
    LINK_FLAGS "-Wl,-z,max-page-size=16384 -Wl,-u,__emutls_get_address"
)
