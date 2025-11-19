#ifndef TRANSFORM_H
#define TRANSFORM_H

#include <cstdint>

class Transform {
public:
    float posX = 0.0f;
    float posY = 0.0f;
    float posZ = 0.0f;
    
    float rotX = 0.0f;
    float rotY = 0.0f;
    float rotZ = 0.0f;
    
    float scaleX = 1.0f;
    float scaleY = 1.0f;
    float scaleZ = 1.0f;
    
    void setPosition(float x, float y, float z);
    void setRotation(float x, float y, float z);
    void setScale(float scale);
    void setScale(float x, float y, float z);
    
    // Получить матрицу модели (4x4, 16 элементов)
    void getMatrix(float* outMatrix);
};

#endif // TRANSFORM_H

