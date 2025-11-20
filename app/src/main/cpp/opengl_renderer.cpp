#include "opengl_renderer.h"
#include <android/log.h>
#include <cstring>
#include <string>
#include <vector>
#include <cstdint>

#include "game_engine/GameScene.h"
#include "game_engine/GameObject.h"
#include "game_engine/ModelData.h"
#include "game_engine/Transform.h"

#define LOG_TAG "OpenGLRenderer"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, LOG_TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)

namespace {

const GLfloat kSkyQuadVertices[] = {
    -1.0f, -1.0f, 0.0f, 0.0f, 0.0f,
     1.0f, -1.0f, 0.0f, 1.0f, 0.0f,
    -1.0f,  1.0f, 0.0f, 0.0f, 1.0f,
     1.0f,  1.0f, 0.0f, 1.0f, 1.0f
};

const float kIdentityMatrix[16] = {
    1.0f, 0.0f, 0.0f, 0.0f,
    0.0f, 1.0f, 0.0f, 0.0f,
    0.0f, 0.0f, 1.0f, 0.0f,
    0.0f, 0.0f, 0.0f, 1.0f
};

std::string preprocessShaderSource(const char* source) {
    if (!source) {
        return {};
    }

    std::string processed(source);
    if (processed.size() >= 3) {
        const unsigned char b0 = static_cast<unsigned char>(processed[0]);
        const unsigned char b1 = static_cast<unsigned char>(processed[1]);
        const unsigned char b2 = static_cast<unsigned char>(processed[2]);
        if (b0 == 0xEF && b1 == 0xBB && b2 == 0xBF) {
            processed.erase(0, 3);
        }
    }

    const auto firstNonWs = processed.find_first_not_of(" \t\r\n");
    if (firstNonWs == std::string::npos) {
        processed.clear();
    } else if (firstNonWs > 0) {
        processed.erase(0, firstNonWs);
    }

    return processed;
}

const char* kVertexShaderSrc = R"(
#version 300 es
layout(location = 0) in vec3 aPosition;
layout(location = 1) in vec2 aUV;
// Атрибуты костей опциональны - будут использоваться только если есть скелетная анимация
layout(location = 2) in vec4 aJointIndices;  // Индексы костей (4 на вершину)
layout(location = 3) in vec4 aJointWeights;  // Веса костей (4 на вершину)

uniform mat4 uMVP;
uniform mat4 uModel;
uniform float uAnimationTime;      // Текущее время анимации (в секундах)
uniform mat4 uBoneMatrices[278];    // Матрицы трансформации костей (максимум 278 костей)
uniform bool uHasAnimation;        // Флаг наличия скелетной анимации

out vec2 vUV;
out vec3 vWorldPos;

void main() {
    vec4 position = vec4(aPosition, 1.0);
    
    // Применяем скелетную анимацию, если она есть
    // ВАЖНО: Для работы скелетной анимации нужно передавать атрибуты aJointIndices и aJointWeights
    if (uHasAnimation) {
        // Вычисляем взвешенную сумму трансформаций костей
        // Каждая вершина может быть привязана к 4 костям с разными весами
        // ВАЖНО: Ограничиваем индексы костей до 277 (максимум 278 костей в массиве)
        int boneIdx0 = int(clamp(aJointIndices.x, 0.0, 277.0));
        int boneIdx1 = int(clamp(aJointIndices.y, 0.0, 277.0));
        int boneIdx2 = int(clamp(aJointIndices.z, 0.0, 277.0));
        int boneIdx3 = int(clamp(aJointIndices.w, 0.0, 277.0));
        
        mat4 boneTransform = 
            aJointWeights.x * uBoneMatrices[boneIdx0] +
            aJointWeights.y * uBoneMatrices[boneIdx1] +
            aJointWeights.z * uBoneMatrices[boneIdx2] +
            aJointWeights.w * uBoneMatrices[boneIdx3];
        
        // Применяем трансформацию кости к позиции вершины
        // Согласно glTF 2.0 спецификации (раздел 3.7.2 Skinning):
        // 1. Вершины в bind space (пространство привязки модели)
        // 2. boneMatrix[i] = globalTransform[i] * inverseBindMatrix[i]
        // 3. skinMatrix = sum(weights[i] * boneMatrix[i])
        // 4. vertexPosition_animated = skinMatrix * vertexPosition_bindSpace
        // 5. vertexPosition_world = modelMatrix * vertexPosition_animated
        //
        // ВАЖНО: boneTransform уже включает globalTransform * inverseBindMatrix
        // Применяем boneTransform к вершине в bind space
        position = boneTransform * position;
    }
    
    // Применяем матрицу модели для получения мировой позиции
    // Согласно glTF: vertexPosition_world = modelMatrix * vertexPosition_animated
    vec4 worldPos = uModel * position;
    vWorldPos = worldPos.xyz;
    
    // Вычисляем финальную позицию для отрисовки
    // uMVP = viewProjection * modelMatrix (уже вычислена на CPU)
    gl_Position = uMVP * position;
    vUV = aUV;
}
)";

const char* kFragmentShaderSrc = R"(
#version 300 es
precision mediump float;
uniform vec4 uColor;
uniform sampler2D uTexture;
uniform bool uHasTexture;
uniform bool uGridEnabled;
uniform float uGridSize;
uniform float uGridThickness;
uniform bool uIsSky;
uniform vec4 uSkyColorTop;
uniform vec4 uSkyColorBottom;
in vec2 vUV;
in vec3 vWorldPos;
out vec4 fragColor;
void main() {
    if (uIsSky) {
        float t = clamp(vUV.y, 0.0, 1.0);
        fragColor = mix(uSkyColorBottom, uSkyColorTop, t);
        return;
    }

    vec4 baseColor = uColor;
    if (uHasTexture) {
        baseColor = texture(uTexture, vUV);
    }

    if (uGridEnabled) {
        vec2 coord = vWorldPos.xz * uGridSize;
        vec2 grid = abs(fract(coord) - 0.5);
        float line = min(grid.x, grid.y);
        float gridLine = smoothstep(uGridThickness, uGridThickness + 0.01, line);
        vec4 gridColor = vec4(0.15, 0.7, 0.95, 1.0);
        baseColor = mix(gridColor, baseColor, gridLine);
    }

    fragColor = baseColor;
}
)";

} // namespace

OpenGLRenderer::OpenGLRenderer()
    : program_(0),
      vbo_(0),
      ibo_(0),
      skyVbo_(0),
      jointIndicesVbo_(0),
      jointWeightsVbo_(0),
      mvpLocation_(-1),
      colorLocation_(-1),
      modelMatrixLocation_(-1),
      positionAttribute_(0),
      uvAttribute_(-1),
      hasTextureLocation_(-1),
      textureSamplerLocation_(-1),
      gridEnabledLocation_(-1),
      gridSizeLocation_(-1),
      gridThicknessLocation_(-1),
      isSkyLocation_(-1),
      skyTopColorLocation_(-1),
      skyBottomColorLocation_(-1),
      animationTimeLocation_(-1),
      boneMatricesLocation_(-1),
      hasAnimationLocation_(-1),
      gameEngine_(nullptr),
      surfaceWidth_(0),
      surfaceHeight_(0),
      hasValidContext_(false) {}

OpenGLRenderer::~OpenGLRenderer() {
    // Only delete OpenGL resources if we have a valid context
    if (hasValidContext_) {
        if (vbo_ != 0) {
            glDeleteBuffers(1, &vbo_);
        }
        if (ibo_ != 0) {
            glDeleteBuffers(1, &ibo_);
        }
        if (skyVbo_ != 0) {
            glDeleteBuffers(1, &skyVbo_);
        }
        if (jointIndicesVbo_ != 0) {
            glDeleteBuffers(1, &jointIndicesVbo_);
        }
        if (jointWeightsVbo_ != 0) {
            glDeleteBuffers(1, &jointWeightsVbo_);
        }
        if (program_ != 0) {
            glDeleteProgram(program_);
        }
        clearTextureCache();
    }
}

void OpenGLRenderer::setGameEngine(GameEngine* engine) {
    gameEngine_ = engine;
    if (gameEngine_ && surfaceWidth_ > 0 && surfaceHeight_ > 0) {
        gameEngine_->setViewport(static_cast<float>(surfaceWidth_), static_cast<float>(surfaceHeight_));
    }
}

GLuint OpenGLRenderer::compileShader(GLenum type, const char* source) {
    std::string processedSource = preprocessShaderSource(source);
    if (processedSource.empty()) {
        LOGE("Shader source is empty after preprocessing");
        return 0;
    }
    const char* sourcePtr = processedSource.c_str();

    GLuint shader = glCreateShader(type);
    glShaderSource(shader, 1, &sourcePtr, nullptr);
    glCompileShader(shader);

    GLint compiled = GL_FALSE;
    glGetShaderiv(shader, GL_COMPILE_STATUS, &compiled);
    if (compiled != GL_TRUE) {
        GLint logLength = 0;
        glGetShaderiv(shader, GL_INFO_LOG_LENGTH, &logLength);
        std::string log(logLength, '\0');
        glGetShaderInfoLog(shader, logLength, nullptr, log.data());
        LOGE("Shader compilation failed: %s", log.c_str());
        glDeleteShader(shader);
        return 0;
    }
    return shader;
}

GLuint OpenGLRenderer::linkProgram(GLuint vertexShader, GLuint fragmentShader) {
    GLuint program = glCreateProgram();
    glAttachShader(program, vertexShader);
    glAttachShader(program, fragmentShader);
    glLinkProgram(program);

    GLint linked = GL_FALSE;
    glGetProgramiv(program, GL_LINK_STATUS, &linked);
    if (linked != GL_TRUE) {
        GLint logLength = 0;
        glGetProgramiv(program, GL_INFO_LOG_LENGTH, &logLength);
        std::string log(logLength, '\0');
        glGetProgramInfoLog(program, logLength, nullptr, log.data());
        LOGE("Program link failed: %s", log.c_str());
        glDeleteProgram(program);
        return 0;
    }
    return program;
}

bool OpenGLRenderer::ensureProgram() {
    if (program_ != 0) {
        return true;
    }

    GLuint vertexShader = compileShader(GL_VERTEX_SHADER, kVertexShaderSrc);
    GLuint fragmentShader = compileShader(GL_FRAGMENT_SHADER, kFragmentShaderSrc);
    if (vertexShader == 0 || fragmentShader == 0) {
        return false;
    }

    program_ = linkProgram(vertexShader, fragmentShader);
    glDeleteShader(vertexShader);
    glDeleteShader(fragmentShader);

    if (program_ == 0) {
        return false;
    }

    positionAttribute_ = glGetAttribLocation(program_, "aPosition");
    uvAttribute_ = glGetAttribLocation(program_, "aUV");
    mvpLocation_ = glGetUniformLocation(program_, "uMVP");
    modelMatrixLocation_ = glGetUniformLocation(program_, "uModel");
    colorLocation_ = glGetUniformLocation(program_, "uColor");
    hasTextureLocation_ = glGetUniformLocation(program_, "uHasTexture");
    textureSamplerLocation_ = glGetUniformLocation(program_, "uTexture");
    gridEnabledLocation_ = glGetUniformLocation(program_, "uGridEnabled");
    gridSizeLocation_ = glGetUniformLocation(program_, "uGridSize");
    gridThicknessLocation_ = glGetUniformLocation(program_, "uGridThickness");
    isSkyLocation_ = glGetUniformLocation(program_, "uIsSky");
    skyTopColorLocation_ = glGetUniformLocation(program_, "uSkyColorTop");
    skyBottomColorLocation_ = glGetUniformLocation(program_, "uSkyColorBottom");
    animationTimeLocation_ = glGetUniformLocation(program_, "uAnimationTime");
    boneMatricesLocation_ = glGetUniformLocation(program_, "uBoneMatrices");
    hasAnimationLocation_ = glGetUniformLocation(program_, "uHasAnimation");

    glGenBuffers(1, &vbo_);
    glGenBuffers(1, &ibo_);
    glGenBuffers(1, &jointIndicesVbo_);  // VBO для индексов костей
    glGenBuffers(1, &jointWeightsVbo_);  // VBO для весов костей
    if (skyVbo_ == 0) {
        glGenBuffers(1, &skyVbo_);
        glBindBuffer(GL_ARRAY_BUFFER, skyVbo_);
        glBufferData(GL_ARRAY_BUFFER, sizeof(kSkyQuadVertices), kSkyQuadVertices, GL_STATIC_DRAW);
        glBindBuffer(GL_ARRAY_BUFFER, 0);
    }
    return true;
}

void OpenGLRenderer::onSurfaceCreated() {
    hasValidContext_ = true;
    clearTextureCache();
    if (!ensureProgram()) {
        LOGE("Failed to initialize OpenGL program");
        hasValidContext_ = false;
        return;
    }

    glEnable(GL_DEPTH_TEST);
    glClearColor(0.05f, 0.05f, 0.08f, 1.0f);
}

void OpenGLRenderer::onSurfaceChanged(int width, int height) {
    surfaceWidth_ = width;
    surfaceHeight_ = height;
    glViewport(0, 0, width, height);
    if (gameEngine_) {
        gameEngine_->setViewport(static_cast<float>(width), static_cast<float>(height));
    }
}

void OpenGLRenderer::onDrawFrame() {
    if (!hasValidContext_) {
        return;
    }
    glClear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT);
    if (!ensureProgram()) {
        return;
    }
    glUseProgram(program_);
    renderSky();
    renderScene();
}

void OpenGLRenderer::renderSky() {
    if (skyVbo_ == 0 || program_ == 0 || positionAttribute_ < 0) {
        return;
    }

    glDisable(GL_DEPTH_TEST);
    glDepthMask(GL_FALSE);

    glBindBuffer(GL_ARRAY_BUFFER, skyVbo_);
    glEnableVertexAttribArray(static_cast<GLuint>(positionAttribute_));
    glVertexAttribPointer(static_cast<GLuint>(positionAttribute_), 3, GL_FLOAT, GL_FALSE,
                          5 * sizeof(GLfloat), reinterpret_cast<void*>(0));
    if (uvAttribute_ >= 0) {
        glEnableVertexAttribArray(static_cast<GLuint>(uvAttribute_));
        glVertexAttribPointer(static_cast<GLuint>(uvAttribute_), 2, GL_FLOAT, GL_FALSE,
                              5 * sizeof(GLfloat), reinterpret_cast<void*>(3 * sizeof(GLfloat)));
    }

    if (mvpLocation_ >= 0) {
        glUniformMatrix4fv(mvpLocation_, 1, GL_FALSE, kIdentityMatrix);
    }
    if (modelMatrixLocation_ >= 0) {
        glUniformMatrix4fv(modelMatrixLocation_, 1, GL_FALSE, kIdentityMatrix);
    }
    if (colorLocation_ >= 0) {
        glUniform4f(colorLocation_, 0.6f, 0.8f, 1.0f, 1.0f);
    }
    if (hasTextureLocation_ >= 0) {
        glUniform1i(hasTextureLocation_, 0);
    }
    if (gridEnabledLocation_ >= 0) {
        glUniform1i(gridEnabledLocation_, 0);
    }
    if (isSkyLocation_ >= 0) {
        glUniform1i(isSkyLocation_, 1);
    }
    
    // Для неба анимация не нужна
    if (hasAnimationLocation_ >= 0) {
        glUniform1i(hasAnimationLocation_, 0);
    }
    if (animationTimeLocation_ >= 0) {
        glUniform1f(animationTimeLocation_, 0.0f);
    }
    if (skyTopColorLocation_ >= 0) {
        glUniform4f(skyTopColorLocation_, 0.15f, 0.35f, 0.8f, 1.0f);
    }
    if (skyBottomColorLocation_ >= 0) {
        glUniform4f(skyBottomColorLocation_, 0.8f, 0.92f, 1.0f, 1.0f);
    }

    glDrawArrays(GL_TRIANGLE_STRIP, 0, 4);

    if (uvAttribute_ >= 0) {
        glDisableVertexAttribArray(static_cast<GLuint>(uvAttribute_));
    }
    glDisableVertexAttribArray(static_cast<GLuint>(positionAttribute_));
    glBindBuffer(GL_ARRAY_BUFFER, 0);

    glDepthMask(GL_TRUE);
    glEnable(GL_DEPTH_TEST);

    if (isSkyLocation_ >= 0) {
        glUniform1i(isSkyLocation_, 0);
    }
}

void OpenGLRenderer::renderScene() {
    if (!gameEngine_) {
        return;
    }

    GameScene* scene = gameEngine_->getScene();
    if (!scene) {
        return;
    }

    float viewMatrix[16];
    float projectionMatrix[16];
    gameEngine_->getViewMatrix(viewMatrix);
    gameEngine_->getProjectionMatrix(projectionMatrix);

    float vpMatrix[16];
    multiplyMat4(projectionMatrix, viewMatrix, vpMatrix);

    const auto& objects = scene->getObjects();
    for (const auto& objPtr : objects) {
        GameObject* object = objPtr.get();
        if (!object || !object->isVisible) {
            continue;
        }
        renderObject(object, vpMatrix);
    }
}

void OpenGLRenderer::renderObject(GameObject* object, const float* vpMatrix) {
    if (!object || !object->modelData) {
        return;
    }

    const ModelData* model = object->modelData.get();
    if (model->vertices.empty() || model->vertexStride < 3) {
        return;
    }

    float modelMatrix[16];
    object->transform.getMatrix(modelMatrix);

    float mvpMatrix[16];
    multiplyMat4(vpMatrix, modelMatrix, mvpMatrix);

    glUniformMatrix4fv(mvpLocation_, 1, GL_FALSE, mvpMatrix);
    if (modelMatrixLocation_ >= 0) {
        glUniformMatrix4fv(modelMatrixLocation_, 1, GL_FALSE, modelMatrix);
    }

    const char* objectName = object->getName();
    bool isWorld = objectName && std::strcmp(objectName, "World") == 0;
    
    if (isSkyLocation_ >= 0) {
        glUniform1i(isSkyLocation_, 0);
    }
    if (gridEnabledLocation_ >= 0) {
        if (isWorld) {
            glUniform1i(gridEnabledLocation_, 1);
            if (gridSizeLocation_ >= 0) {
                glUniform1f(gridSizeLocation_, 0.15f);
            }
            if (gridThicknessLocation_ >= 0) {
                glUniform1f(gridThicknessLocation_, 0.05f);
            }
        } else {
            glUniform1i(gridEnabledLocation_, 0);
        }
    }

    // ─────────────────────────────────────────────────────────────────────────────
    // Установка VBO для вершин (позиция и UV)
    // ─────────────────────────────────────────────────────────────────────────────
    
    glBindBuffer(GL_ARRAY_BUFFER, vbo_);
    glBufferData(GL_ARRAY_BUFFER, model->vertices.size() * sizeof(float), model->vertices.data(), GL_DYNAMIC_DRAW);

    // Устанавливаем атрибут позиции
    glEnableVertexAttribArray(static_cast<GLuint>(positionAttribute_));
    glVertexAttribPointer(static_cast<GLuint>(positionAttribute_), 3, GL_FLOAT, GL_FALSE,
                          model->vertexStride * sizeof(float), reinterpret_cast<void*>(0));

    bool hasTexture = false;
    if (model->hasUV() && model->hasTexture() && uvAttribute_ >= 0 &&
        hasTextureLocation_ >= 0 && textureSamplerLocation_ >= 0) {
        hasTexture = true;
        glEnableVertexAttribArray(static_cast<GLuint>(uvAttribute_));
        glVertexAttribPointer(static_cast<GLuint>(uvAttribute_), 2, GL_FLOAT, GL_FALSE,
                              model->vertexStride * sizeof(float), reinterpret_cast<void*>(3 * sizeof(float)));
        GLuint textureId = getTextureHandle(model);
        if (textureId != 0) {
            glActiveTexture(GL_TEXTURE0);
            glBindTexture(GL_TEXTURE_2D, textureId);
            glUniform1i(textureSamplerLocation_, 0);
            glUniform1i(hasTextureLocation_, 1);
        } else {
            hasTexture = false;
        }
    }

    if (!hasTexture && hasTextureLocation_ >= 0) {
        glUniform1i(hasTextureLocation_, 0);
        glActiveTexture(GL_TEXTURE0);
        glBindTexture(GL_TEXTURE_2D, 0);
        if (uvAttribute_ >= 0) {
            glDisableVertexAttribArray(static_cast<GLuint>(uvAttribute_));
        }
    }

    // ─────────────────────────────────────────────────────────────────────────────
    // Настройка скелетной анимации
    // ─────────────────────────────────────────────────────────────────────────────
    
    // Проверяем, есть ли у модели данные для скелетной анимации
    bool hasSkeleton = !model->jointIndices.empty() && !model->jointWeights.empty() && 
                       !model->currentAnimationName.empty();
    
    // Логируем информацию об анимации для отладки (только раз в секунду, чтобы не засорять логи)
    static int renderFrameCount = 0;
    renderFrameCount++;
    bool shouldLogRender = (renderFrameCount % 60 == 0); // Логируем раз в секунду при 60 FPS
    
    if (hasSkeleton && shouldLogRender) {
        __android_log_print(ANDROID_LOG_DEBUG, LOG_TAG, 
                          "[MediaRiseLog] renderObject: skeleton animation '%s', time=%.3f, bones=%zu, jointIndices=%zu, jointWeights=%zu",
                          model->currentAnimationName.c_str(), 
                          model->currentAnimationTime,
                          model->bones.size(),
                          model->jointIndices.size(),
                          model->jointWeights.size());
    }
    
    // Передаем время анимации в шейдер
    if (animationTimeLocation_ >= 0) {
        float animationTime = hasSkeleton ? model->currentAnimationTime : 0.0f;
        glUniform1f(animationTimeLocation_, animationTime);
    }
    
    // Передаем флаг наличия анимации
    if (hasAnimationLocation_ >= 0) {
        glUniform1i(hasAnimationLocation_, hasSkeleton ? 1 : 0);
    }
    
    // ─────────────────────────────────────────────────────────────────────────────
    // Вычисление и передача матриц костей для скелетной анимации
    // ─────────────────────────────────────────────────────────────────────────────
    
    // ВАЖНО: Для полной работы скелетной анимации нужно вычислять реальные матрицы костей
    // на основе времени анимации. Сейчас используются единичные матрицы (заглушка),
    // поэтому анимация не видна визуально, хотя данные загружаются и передаются.
    //
    // Для реализации полной скелетной анимации нужно:
    // 1. Парсить ключевые кадры анимации из GLB (animations -> samplers -> channels)
    // 2. Интерполировать трансформации костей (translation, rotation, scale) на основе currentAnimationTime
    // 3. Применять иерархию костей (parent-child relationships из bones)
    // 4. Вычислять финальные матрицы: boneMatrix = localTransform * parentTransform * inverseBindMatrix
    //
    // Алгоритм:
    // - Для каждой кости найти ключевые кадры до и после currentAnimationTime
    // - Интерполировать (lerp/slerp) между кадрами
    // - Построить матрицу трансформации из translation, rotation, scale
    // - Применить иерархию (умножить на матрицу родителя)
    // - Умножить на inverseBindMatrix для получения финальной матрицы
    
    if (hasSkeleton && boneMatricesLocation_ >= 0) {
        // Максимум 278 костей (ограничение шейдера)
        const int maxBones = 278;
        float boneMatrices[maxBones * 16]; // 16 float на матрицу 4x4
        
        // Вычисляем реальные матрицы костей на основе времени анимации
        if (gameEngine_) {
            gameEngine_->computeBoneMatrices(const_cast<ModelData*>(model), boneMatrices, maxBones);
            
            // Логируем вызов (раз в секунду)
            static int renderLogCounter = 0;
            if (renderLogCounter++ % 60 == 0) {
                __android_log_print(ANDROID_LOG_DEBUG, LOG_TAG, 
                                  "[MediaRiseLog] renderObject: calling computeBoneMatrices for '%s', time=%.3f",
                                  model->currentAnimationName.c_str(), model->currentAnimationTime);
            }
        } else {
            // Если движок не доступен, используем единичные матрицы
            for (int i = 0; i < maxBones; ++i) {
                for (int j = 0; j < 16; ++j) {
                    boneMatrices[i * 16 + j] = (j == 0 || j == 5 || j == 10 || j == 15) ? 1.0f : 0.0f;
                }
            }
        }
        
        // Передаем матрицы в шейдер
        glUniformMatrix4fv(boneMatricesLocation_, maxBones, GL_FALSE, boneMatrices);
    } else if (boneMatricesLocation_ >= 0) {
        // Если анимации нет, передаем единичные матрицы
        float identityMatrices[278 * 16];
        for (int i = 0; i < 278; ++i) {
            for (int j = 0; j < 16; ++j) {
                // Диагональ единичной матрицы: индексы 0, 5, 10, 15
                identityMatrices[i * 16 + j] = (j == 0 || j == 5 || j == 10 || j == 15) ? 1.0f : 0.0f;
            }
        }
        glUniformMatrix4fv(boneMatricesLocation_, 278, GL_FALSE, identityMatrices);
    }
    
    // ─────────────────────────────────────────────────────────────────────────────
    // Настройка атрибутов вершин (индексы и веса костей)
    // ─────────────────────────────────────────────────────────────────────────────
    
    // Передаем индексы и веса костей как отдельные атрибуты, если они есть
    // ВАЖНО: Шейдер ожидает vec4 для индексов и весов, поэтому нужно конвертировать
    if (hasSkeleton && !model->jointIndices.empty() && !model->jointWeights.empty() &&
        model->jointIndices.size() >= model->vertexCount * 4 &&
        model->jointWeights.size() >= model->vertexCount * 4) {
        
        // Проверяем, какие индексы костей используются вершинами (для диагностики)
        static int skeletonLogCounter = 0;
        if (skeletonLogCounter++ % 300 == 0) {  // Раз в 5 секунд (60 FPS * 5)
            uint16_t maxBoneIndex = 0;
            uint16_t minBoneIndex = UINT16_MAX;
            int bonesOver278 = 0;  // Количество вершин, использующих кости с индексом >= 278
            for (size_t i = 0; i < model->jointIndices.size(); ++i) {
                uint16_t idx = model->jointIndices[i];
                if (idx > maxBoneIndex) {
                    maxBoneIndex = idx;
                }
                if (idx < minBoneIndex) {
                    minBoneIndex = idx;
                }
                if (idx >= 278) {
                    bonesOver278++;
                }
            }
            __android_log_print(ANDROID_LOG_DEBUG, LOG_TAG,
                              "[MediaRiseLog] renderObject: skeleton data - vertices=%d, jointIndices=%zu, jointWeights=%zu, boneIndex range=[%d, %d], bonesOver278=%d/%zu (%.1f%%)",
                              model->vertexCount, model->jointIndices.size(), model->jointWeights.size(),
                              static_cast<int>(minBoneIndex), static_cast<int>(maxBoneIndex),
                              bonesOver278, model->jointIndices.size(),
                              (bonesOver278 * 100.0f) / model->jointIndices.size());
        }
        
        // Индексы костей: конвертируем uint16_t в float для передачи в шейдер
        // Шейдер ожидает vec4, поэтому передаем как float
        const int jointIndicesLocation = 2;  // location = 2 в шейдере
        std::vector<float> jointIndicesFloat(model->jointIndices.size());
        for (size_t i = 0; i < model->jointIndices.size(); ++i) {
            jointIndicesFloat[i] = static_cast<float>(model->jointIndices[i]);
        }
        
        glBindBuffer(GL_ARRAY_BUFFER, jointIndicesVbo_);
        glBufferData(GL_ARRAY_BUFFER,
                    jointIndicesFloat.size() * sizeof(float),
                    jointIndicesFloat.data(),
                    GL_DYNAMIC_DRAW);
        glEnableVertexAttribArray(jointIndicesLocation);
        // Передаем как vec4 (4 компоненты float на вершину)
        glVertexAttribPointer(jointIndicesLocation, 4, GL_FLOAT, GL_FALSE,
                            4 * sizeof(float), nullptr);
        
        // Веса костей (уже float, передаем как есть)
        const int jointWeightsLocation = 3;  // location = 3 в шейдере
        glBindBuffer(GL_ARRAY_BUFFER, jointWeightsVbo_);
        glBufferData(GL_ARRAY_BUFFER,
                    model->jointWeights.size() * sizeof(float),
                    model->jointWeights.data(),
                    GL_DYNAMIC_DRAW);
        glEnableVertexAttribArray(jointWeightsLocation);
        // Передаем как vec4 (4 компоненты float на вершину)
        glVertexAttribPointer(jointWeightsLocation, 4, GL_FLOAT, GL_FALSE,
                            4 * sizeof(float), nullptr);
    } else {
        // Если анимации нет, отключаем атрибуты костей
        // Шейдер будет использовать единичные матрицы (анимация не применяется)
        glDisableVertexAttribArray(2);  // jointIndices
        glDisableVertexAttribArray(3);  // jointWeights
        
        // Устанавливаем значения по умолчанию для атрибутов (чтобы избежать ошибок)
        // Индексы костей = 0, веса = (1, 0, 0, 0) - первая кость с весом 1.0
        glVertexAttrib4f(2, 0.0f, 0.0f, 0.0f, 0.0f);  // jointIndices = (0, 0, 0, 0)
        glVertexAttrib4f(3, 1.0f, 0.0f, 0.0f, 0.0f);  // jointWeights = (1, 0, 0, 0)
    }
    
    // ─────────────────────────────────────────────────────────────────────────────
    // Установка цвета
    // ─────────────────────────────────────────────────────────────────────────────
    
    // Устанавливаем цвет после проверки текстуры
    // Для мира без текстуры используем зеленый цвет (деревня людей)
    if (isWorld && !hasTexture) {
        // Зеленый цвет для деревни людей
        glUniform4f(colorLocation_, 0.2f, 0.6f, 0.3f, 1.0f);
    } else {
        // Обычный цвет для других объектов
        glUniform4f(colorLocation_, 0.7f, 0.9f, 1.0f, 1.0f);
    }

    if (model->hasIndices()) {
        glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, ibo_);
        glBufferData(GL_ELEMENT_ARRAY_BUFFER, model->indices.size() * sizeof(uint32_t),
                     model->indices.data(), GL_DYNAMIC_DRAW);
        glDrawElements(GL_TRIANGLES, static_cast<GLsizei>(model->indexCount), GL_UNSIGNED_INT, nullptr);
    } else {
        glDrawArrays(GL_TRIANGLES, 0, static_cast<GLsizei>(model->vertexCount));
    }
}

void OpenGLRenderer::multiplyMat4(const float* a, const float* b, float* out) {
    for (int col = 0; col < 4; ++col) {
        for (int row = 0; row < 4; ++row) {
            float value = 0.0f;
            for (int k = 0; k < 4; ++k) {
                value += a[k * 4 + row] * b[col * 4 + k];
            }
            out[col * 4 + row] = value;
        }
    }
}

GLuint OpenGLRenderer::getTextureHandle(const ModelData* model) {
    if (!model || !model->hasTexture()) {
        return 0;
    }

    auto it = textureCache_.find(model);
    if (it != textureCache_.end()) {
        return it->second;
    }

    GLuint textureId = 0;
    glGenTextures(1, &textureId);
    if (textureId == 0) {
        return 0;
    }

    glBindTexture(GL_TEXTURE_2D, textureId);
    glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR_MIPMAP_LINEAR);
    glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR);
    glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_REPEAT);
    glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_REPEAT);
    glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA, static_cast<GLsizei>(model->textureWidth),
                 static_cast<GLsizei>(model->textureHeight), 0, GL_RGBA, GL_UNSIGNED_BYTE,
                 model->textureData.data());
    glGenerateMipmap(GL_TEXTURE_2D);

    textureCache_[model] = textureId;
    return textureId;
}

void OpenGLRenderer::clearTextureCache() {
    if (textureCache_.empty()) {
        return;
    }
    // Only delete textures if we have a valid OpenGL context
    if (hasValidContext_) {
        for (const auto& entry : textureCache_) {
            if (entry.second != 0) {
                GLuint textureId = entry.second;
                glDeleteTextures(1, &textureId);
            }
        }
    }
    textureCache_.clear();
}
