#include "opengl_renderer.h"
#include <android/log.h>

#define LOG_TAG "OpenGLRenderer"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, LOG_TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)

OpenGLRenderer::OpenGLRenderer() : program_(0), vbo_(0), ibo_(0) {}

OpenGLRenderer::~OpenGLRenderer() {}

void OpenGLRenderer::onSurfaceCreated() {
    LOGI("onSurfaceCreated");
    glClearColor(0.1f, 0.1f, 0.1f, 1.0f);

    // Здесь будет создание шейдеров, программ и т.д.
}

void OpenGLRenderer::onSurfaceChanged(int width, int height) {
    LOGI("onSurfaceChanged: %dx%d", width, height);
    glViewport(0, 0, width, height);
}

void OpenGLRenderer::onDrawFrame() {
    glClear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT);

    // Здесь будет отрисовка сцены
}
