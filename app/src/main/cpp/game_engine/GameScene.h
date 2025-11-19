#ifndef GAME_SCENE_H
#define GAME_SCENE_H

#include "GameObject.h"
#include "Transform.h"
#include <vector>
#include <memory>

class GameScene {
public:
    GameScene();
    ~GameScene();
    
    void addObject(std::unique_ptr<GameObject> obj);
    void removeObject(GameObject* obj);
    void clear();
    
    const std::vector<std::unique_ptr<GameObject>>& getObjects() const { return gameObjects; }
    
    void update(float deltaTime);
    
    Transform cameraTransform;
    
private:
    std::vector<std::unique_ptr<GameObject>> gameObjects;
};

#endif // GAME_SCENE_H

