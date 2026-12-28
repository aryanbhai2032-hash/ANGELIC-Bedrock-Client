cmake_minimum_required(VERSION 3.22)
project(discord_stub LANGUAGES C)
add_library(discord_partner_sdk SHARED discord_stub.c)
set_target_properties(discord_partner_sdk PROPERTIES
    OUTPUT_NAME "discord_partner_sdk"
    LINK_FLAGS "-Wl,-z,max-page-size=16384"
)
