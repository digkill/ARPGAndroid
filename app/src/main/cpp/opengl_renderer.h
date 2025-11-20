#ifndef OPENGL_RENDERER_H
#define OPENGL_RENDERER_H

#include <EGL/egl.h>
#include <GLES3/gl3.h>

class OpenGLRenderer {
public:
    OpenGLRenderer();
    ~OpenGLRenderer();

    void onSurfaceCreated();
    void onSurfaceChanged(int width, int height);
    void onDrawFrame();

private:
    GLuint program_;
    GLuint vbo_;
    GLuint ibo_;
    // ... другие переменные для OpenGL
};

#endif // OPENGL_RENDERER_H
