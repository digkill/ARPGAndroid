#include "GameScene.h"

GameScene::GameScene() {
}

GameScene::~GameScene() {
    clear();
}

void GameScene::addObject(std::unique_ptr<GameObject> obj) {
    if (obj) {
        gameObjects.push_back(std::move(obj));
    }
}

void GameScene::removeObject(GameObject* obj) {
    gameObjects.erase(
        std::remove_if(gameObjects.begin(), gameObjects.end(),
            [obj](const std::unique_ptr<GameObject>& ptr) {
                return ptr.get() == obj;
            }),
        gameObjects.end()
    );
}

void GameScene::clear() {
    gameObjects.clear();
}

void GameScene::update(float deltaTime) {
    for (auto& obj : gameObjects) {
        if (obj) {
            obj->update(deltaTime);
        }
    }
}

