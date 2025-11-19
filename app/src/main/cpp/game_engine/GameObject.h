#ifndef GAME_OBJECT_H
#define GAME_OBJECT_H

#include "Transform.h"
#include "ModelData.h"
#include <string>
#include <memory>

class GameObject {
public:
    GameObject(const char* name);
    ~GameObject();
    
    Transform transform;
    std::unique_ptr<ModelData> modelData;
    bool isVisible = true;
    
    const char* getName() const { return name.c_str(); }
    
    virtual void update(float deltaTime);
    
private:
    std::string name;
};

#endif // GAME_OBJECT_H

