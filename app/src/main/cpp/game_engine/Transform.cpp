#include "Transform.h"
#include <cmath>
#include <cstring>

#ifndef M_PI
#define M_PI 3.14159265358979323846
#endif

void Transform::setPosition(float x, float y, float z) {
    posX = x;
    posY = y;
    posZ = z;
}

void Transform::setRotation(float x, float y, float z) {
    rotX = x;
    rotY = y;
    rotZ = z;
}

void Transform::setScale(float scale) {
    scaleX = scale;
    scaleY = scale;
    scaleZ = scale;
}

void Transform::setScale(float x, float y, float z) {
    scaleX = x;
    scaleY = y;
    scaleZ = z;
}

void Transform::getMatrix(float* outMatrix) {
    // Инициализация единичной матрицы
    memset(outMatrix, 0, 16 * sizeof(float));
    outMatrix[0] = 1.0f;
    outMatrix[5] = 1.0f;
    outMatrix[10] = 1.0f;
    outMatrix[15] = 1.0f;
    
    // Применяем трансформации: T * R * S
    // Упрощенная версия - в реальности нужны правильные матричные операции
    
    // Масштаб
    outMatrix[0] *= scaleX;
    outMatrix[5] *= scaleY;
    outMatrix[10] *= scaleZ;
    
    // Вращение (упрощенно, в реальности нужны матрицы вращения)
    // Пока используем простую реализацию
    
    // Позиция
    outMatrix[12] = posX;
    outMatrix[13] = posY;
    outMatrix[14] = posZ;
}

