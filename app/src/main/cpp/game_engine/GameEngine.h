#ifndef GAME_ENGINE_H
#define GAME_ENGINE_H

#include "GameScene.h"
#include <memory>
#include <cstdint>

class GameEngine {
public:
    GameEngine();
    ~GameEngine();
    
    // Инициализация движка
    bool initialize();
    void shutdown();
    
    // Обновление игровой логики
    void update(float deltaTime);
    
    // Управление сценой
    GameScene* getScene() { return scene.get(); }
    
    // Камера
    void setCameraTarget(float x, float y, float z);
    void rotateCamera(float deltaAngle);
    void adjustCameraPitch(float deltaPitch);
    void zoomCamera(float deltaZoom);
    
    void getViewMatrix(float* outMatrix);
    void getProjectionMatrix(float* outMatrix);
    
    // Получить данные для рендеринга
    uint32_t getObjectCount() const;
    void getObjectTransform(uint32_t index, float* outMatrix);
    bool isObjectVisible(uint32_t index) const;
    ModelData* getObjectModelData(uint32_t index);
    
private:
    std::unique_ptr<GameScene> scene;
    
    // Параметры камеры
    float cameraDistance = 22.5f;
    float cameraHeight = 15.0f;
    float cameraAngle = 0.0f;
    float cameraPitch = 45.0f;
    float targetX = 0.0f;
    float targetY = 0.0f;
    float targetZ = 0.0f;
    
    float viewMatrix[16];
    float projectionMatrix[16];
    
    void updateViewMatrix();
    void updateProjectionMatrix(float width, float height);
};

#endif // GAME_ENGINE_H

