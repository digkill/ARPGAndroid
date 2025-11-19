#include "GameObject.h"
#include <cstring>

GameObject::GameObject(const char* name) : name(name ? name : "") {
}

GameObject::~GameObject() {
}

void GameObject::update(float deltaTime) {
    // Базовая реализация - переопределить в наследниках
}

