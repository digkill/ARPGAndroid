#include "GameEngine.h"
#include <cmath>
#include <cstring>

#ifndef M_PI
#define M_PI 3.14159265358979323846
#endif

GameEngine::GameEngine() {
    scene = std::make_unique<GameScene>();
    memset(viewMatrix, 0, sizeof(viewMatrix));
    memset(projectionMatrix, 0, sizeof(projectionMatrix));
}

GameEngine::~GameEngine() {
    shutdown();
}

bool GameEngine::initialize() {
    // Инициализация матриц
    updateViewMatrix();
    updateProjectionMatrix(1920.0f, 1080.0f); // Default resolution
    return true;
}

void GameEngine::shutdown() {
    if (scene) {
        scene->clear();
    }
}

void GameEngine::update(float deltaTime) {
    if (scene) {
        scene->update(deltaTime);
        updateViewMatrix();
    }
}

void GameEngine::setCameraTarget(float x, float y, float z) {
    targetX = x;
    targetY = y;
    targetZ = z;
    updateViewMatrix();
}

void GameEngine::rotateCamera(float deltaAngle) {
    cameraAngle += deltaAngle;
    updateViewMatrix();
}

void GameEngine::adjustCameraPitch(float deltaPitch) {
    cameraPitch += deltaPitch;
    if (cameraPitch < 10.0f) cameraPitch = 10.0f;
    if (cameraPitch > 80.0f) cameraPitch = 80.0f;
    updateViewMatrix();
}

void GameEngine::zoomCamera(float deltaZoom) {
    cameraDistance *= (1.0f - deltaZoom);
    if (cameraDistance < 5.0f) cameraDistance = 5.0f;
    if (cameraDistance > 50.0f) cameraDistance = 50.0f;
    updateViewMatrix();
}

void GameEngine::getViewMatrix(float* outMatrix) {
    memcpy(outMatrix, viewMatrix, 16 * sizeof(float));
}

void GameEngine::getProjectionMatrix(float* outMatrix) {
    memcpy(outMatrix, projectionMatrix, 16 * sizeof(float));
}

uint32_t GameEngine::getObjectCount() const {
    if (!scene) return 0;
    return static_cast<uint32_t>(scene->getObjects().size());
}

void GameEngine::getObjectTransform(uint32_t index, float* outMatrix) {
    if (!scene || index >= scene->getObjects().size()) {
        memset(outMatrix, 0, 16 * sizeof(float));
        return;
    }
    scene->getObjects()[index]->transform.getMatrix(outMatrix);
}

bool GameEngine::isObjectVisible(uint32_t index) const {
    if (!scene || index >= scene->getObjects().size()) {
        return false;
    }
    return scene->getObjects()[index]->isVisible;
}

ModelData* GameEngine::getObjectModelData(uint32_t index) {
    if (!scene || index >= scene->getObjects().size()) {
        return nullptr;
    }
    return scene->getObjects()[index]->modelData.get();
}

void GameEngine::updateViewMatrix() {
    // Вычисляем позицию камеры
    float angleRad = cameraAngle * M_PI / 180.0f;
    float pitchRad = cameraPitch * M_PI / 180.0f;
    
    float hDist = cameraDistance * cosf(pitchRad);
    float vDist = cameraDistance * sinf(pitchRad);
    
    float camX = targetX + hDist * sinf(angleRad);
    float camY = targetY + vDist;
    float camZ = targetZ + hDist * cosf(angleRad);
    
    // Создаем матрицу вида (lookAt)
    // Упрощенная версия - в реальности нужна полная реализация lookAt
    memset(viewMatrix, 0, 16 * sizeof(float));
    viewMatrix[0] = 1.0f;
    viewMatrix[5] = 1.0f;
    viewMatrix[10] = 1.0f;
    viewMatrix[15] = 1.0f;
    
    // Пока используем упрощенную версию
    // В реальности нужна полная реализация lookAt матрицы
}

void GameEngine::updateProjectionMatrix(float width, float height) {
    float ratio = width / height;
    float near = 1.0f;
    float far = 100.0f;
    float fov = 45.0f * M_PI / 180.0f;
    float f = 1.0f / tanf(fov / 2.0f);
    
    memset(projectionMatrix, 0, 16 * sizeof(float));
    projectionMatrix[0] = f / ratio;
    projectionMatrix[5] = f;
    projectionMatrix[10] = (far + near) / (near - far);
    projectionMatrix[11] = -1.0f;
    projectionMatrix[14] = (2.0f * far * near) / (near - far);
}

