cmake_minimum_required(VERSION 3.22.1)

# Проект теперь называется game_engine
project("game_engine")

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

# Находим библиотеки OpenGL ES 3 и EGL
find_library(log-lib log)
find_library(android-lib android)
find_library(gles3-lib GLESv3)
find_library(egl-lib EGL)

# Создаем библиотеку движка
add_library(game_engine SHARED
    game_engine_jni.cpp
    opengl_renderer.cpp
    game_engine/GameEngine.cpp
    game_engine/GameScene.cpp
    game_engine/GameObject.cpp
    game_engine/Transform.cpp
)

# Линкуем библиотеки OpenGL
target_link_libraries(game_engine
    ${log-lib}
    ${android-lib}
    ${egl-lib}
    ${gles3-lib}
)

# Ensure load segments are aligned for 16 KB page-size devices (Android 15 requirement)
target_link_options(game_engine PRIVATE
    -Wl,-z,common-page-size=16384
    -Wl,-z,max-page-size=16384
)
