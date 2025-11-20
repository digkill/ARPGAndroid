#ifndef OPENGL_RENDERER_H
#define OPENGL_RENDERER_H

#include <EGL/egl.h>
#include <GLES3/gl3.h>
#include <unordered_map>

#include "game_engine/GameEngine.h"
#include "game_engine/GameObject.h"

class OpenGLRenderer {
public:
    OpenGLRenderer();
    ~OpenGLRenderer();

    void setGameEngine(GameEngine* engine);
    void onSurfaceCreated();
    void onSurfaceChanged(int width, int height);
    void onDrawFrame();

private:
    GLuint program_;
    GLuint vbo_;
    GLuint ibo_;
    GLuint skyVbo_;
    GLuint jointIndicesVbo_;  // VBO для индексов костей
    GLuint jointWeightsVbo_;  // VBO для весов костей
    GLint mvpLocation_;
    GLint colorLocation_;
    GLint modelMatrixLocation_;
    GLint positionAttribute_;
    GLint uvAttribute_;
    GLint hasTextureLocation_;
    GLint textureSamplerLocation_;
    GLint gridEnabledLocation_;
    GLint gridSizeLocation_;
    GLint gridThicknessLocation_;
    GLint isSkyLocation_;
    GLint skyTopColorLocation_;
    GLint skyBottomColorLocation_;
    GLint animationTimeLocation_;  // Uniform для времени анимации
    GLint boneMatricesLocation_;   // Uniform для матриц костей (массив матриц 4x4)
    GLint hasAnimationLocation_;   // Uniform для флага наличия анимации
    GameEngine* gameEngine_;
    int surfaceWidth_;
    int surfaceHeight_;
    std::unordered_map<const ModelData*, GLuint> textureCache_;
    bool hasValidContext_;

    bool ensureProgram();
    GLuint compileShader(GLenum type, const char* source);
    GLuint linkProgram(GLuint vertexShader, GLuint fragmentShader);
    void renderScene();
    void renderSky();
    void renderObject(GameObject* object, const float* vpMatrix);
    void multiplyMat4(const float* a, const float* b, float* out);
    GLuint getTextureHandle(const ModelData* model);
    void clearTextureCache();
};

#endif // OPENGL_RENDERER_H
