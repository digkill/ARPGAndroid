cmake_minimum_required(VERSION 3.22.1)
project("vulkan_renderer")

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

# Find Vulkan
find_library(log-lib log)
find_library(android-lib android)

# Vulkan headers are included in Android NDK
include_directories(${ANDROID_NDK}/sources/third_party/vulkan/src/include)

add_library(vulkan_renderer SHARED
    vulkan_renderer.cpp
    vulkan_instance.cpp
    vulkan_device.cpp
    vulkan_swapchain.cpp
    vulkan_pipeline.cpp
    vulkan_buffers.cpp
    game_engine_jni.cpp
    game_engine/Transform.cpp
    game_engine/GameObject.cpp
    game_engine/GameScene.cpp
    game_engine/GameEngine.cpp
)

# Include directories for headers
target_include_directories(vulkan_renderer PRIVATE ${CMAKE_CURRENT_SOURCE_DIR})

# Add linker flag for 16KB page size compatibility
target_link_options(vulkan_renderer PRIVATE "-Wl,-z,max-page-size=16384")

target_link_libraries(vulkan_renderer
    ${log-lib}
    ${android-lib}
    vulkan
)

