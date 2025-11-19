#include <jni.h>
#include <android/log.h>
#include "game_engine/GameEngine.h"
#include "game_engine/GameObject.h"
#include "game_engine/ModelData.h"
#include <memory>
#include <vector>
#include <cstring>

#define LOG_TAG "GameEngineJNI"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, LOG_TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)

// Глобальный экземпляр движка
static std::unique_ptr<GameEngine> g_engine = nullptr;

extern "C" {

JNIEXPORT jlong JNICALL
Java_org_mediarise_arpg_framework_engine_GameEngine_nativeCreate(JNIEnv *env, jobject thiz) {
    LOGI("Creating game engine");
    g_engine = std::make_unique<GameEngine>();
    if (g_engine && g_engine->initialize()) {
        return reinterpret_cast<jlong>(g_engine.get());
    }
    LOGE("Failed to create game engine");
    g_engine.reset();
    return 0;
}

JNIEXPORT void JNICALL
Java_org_mediarise_arpg_framework_engine_GameEngine_nativeDestroy(JNIEnv *env, jobject thiz, jlong handle) {
    LOGI("Destroying game engine");
    g_engine.reset();
}

JNIEXPORT void JNICALL
Java_org_mediarise_arpg_framework_engine_GameEngine_nativeUpdate(JNIEnv *env, jobject thiz, jlong handle, jfloat deltaTime) {
    if (g_engine) {
        g_engine->update(deltaTime);
    }
}

JNIEXPORT void JNICALL
Java_org_mediarise_arpg_framework_engine_GameEngine_nativeSetCameraTarget(JNIEnv *env, jobject thiz, jlong handle, jfloat x, jfloat y, jfloat z) {
    if (g_engine) {
        g_engine->setCameraTarget(x, y, z);
    }
}

JNIEXPORT void JNICALL
Java_org_mediarise_arpg_framework_engine_GameEngine_nativeRotateCamera(JNIEnv *env, jobject thiz, jlong handle, jfloat deltaAngle) {
    if (g_engine) {
        g_engine->rotateCamera(deltaAngle);
    }
}

JNIEXPORT void JNICALL
Java_org_mediarise_arpg_framework_engine_GameEngine_nativeAdjustCameraPitch(JNIEnv *env, jobject thiz, jlong handle, jfloat deltaPitch) {
    if (g_engine) {
        g_engine->adjustCameraPitch(deltaPitch);
    }
}

JNIEXPORT void JNICALL
Java_org_mediarise_arpg_framework_engine_GameEngine_nativeZoomCamera(JNIEnv *env, jobject thiz, jlong handle, jfloat deltaZoom) {
    if (g_engine) {
        g_engine->zoomCamera(deltaZoom);
    }
}

JNIEXPORT void JNICALL
Java_org_mediarise_arpg_framework_engine_GameEngine_nativeGetViewMatrix(JNIEnv *env, jobject thiz, jlong handle, jfloatArray outMatrix) {
    if (!g_engine) return;
    
    float matrix[16];
    g_engine->getViewMatrix(matrix);
    
    jfloat* elements = env->GetFloatArrayElements(outMatrix, nullptr);
    if (elements) {
        memcpy(elements, matrix, 16 * sizeof(float));
        env->ReleaseFloatArrayElements(outMatrix, elements, 0);
    }
}

JNIEXPORT void JNICALL
Java_org_mediarise_arpg_framework_engine_GameEngine_nativeGetProjectionMatrix(JNIEnv *env, jobject thiz, jlong handle, jfloatArray outMatrix) {
    if (!g_engine) return;
    
    float matrix[16];
    g_engine->getProjectionMatrix(matrix);
    
    jfloat* elements = env->GetFloatArrayElements(outMatrix, nullptr);
    if (elements) {
        memcpy(elements, matrix, 16 * sizeof(float));
        env->ReleaseFloatArrayElements(outMatrix, elements, 0);
    }
}

JNIEXPORT jint JNICALL
Java_org_mediarise_arpg_framework_engine_GameEngine_nativeGetObjectCount(JNIEnv *env, jobject thiz, jlong handle) {
    if (!g_engine) return 0;
    return static_cast<jint>(g_engine->getObjectCount());
}

JNIEXPORT void JNICALL
Java_org_mediarise_arpg_framework_engine_GameEngine_nativeGetObjectTransform(JNIEnv *env, jobject thiz, jlong handle, jint index, jfloatArray outMatrix) {
    if (!g_engine) return;
    
    float matrix[16];
    g_engine->getObjectTransform(index, matrix);
    
    jfloat* elements = env->GetFloatArrayElements(outMatrix, nullptr);
    if (elements) {
        memcpy(elements, matrix, 16 * sizeof(float));
        env->ReleaseFloatArrayElements(outMatrix, elements, 0);
    }
}

JNIEXPORT jboolean JNICALL
Java_org_mediarise_arpg_framework_engine_GameEngine_nativeIsObjectVisible(JNIEnv *env, jobject thiz, jlong handle, jint index) {
    if (!g_engine) return JNI_FALSE;
    return g_engine->isObjectVisible(index) ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT jlong JNICALL
Java_org_mediarise_arpg_framework_engine_GameEngine_nativeCreateGameObject(JNIEnv *env, jobject thiz, jlong handle, jstring name) {
    if (!g_engine) return 0;
    
    const char* nameStr = env->GetStringUTFChars(name, nullptr);
    if (!nameStr) return 0;
    
    auto obj = std::make_unique<GameObject>(nameStr);
    GameObject* objPtr = obj.get();
    
    GameScene* scene = g_engine->getScene();
    if (scene) {
        scene->addObject(std::move(obj));
    }
    
    env->ReleaseStringUTFChars(name, nameStr);
    return reinterpret_cast<jlong>(objPtr);
}

JNIEXPORT void JNICALL
Java_org_mediarise_arpg_framework_engine_GameEngine_nativeSetObjectModelData(JNIEnv *env, jobject thiz, jlong handle, jlong objectHandle, jfloatArray vertices, jint vertexCount, jintArray indices, jint indexCount) {
    if (!g_engine) return;
    
    GameObject* obj = reinterpret_cast<GameObject*>(objectHandle);
    if (!obj) {
        LOGE("Invalid object handle");
        return;
    }
    
    auto modelData = std::make_unique<ModelData>();
    
    // Копируем вершины
    if (vertices && vertexCount > 0) {
        jfloat* verts = env->GetFloatArrayElements(vertices, nullptr);
        if (verts) {
            modelData->vertices.assign(verts, verts + vertexCount * 3);
            modelData->vertexCount = vertexCount;
            env->ReleaseFloatArrayElements(vertices, verts, JNI_ABORT);
        }
    }
    
    // Копируем индексы
    if (indices && indexCount > 0) {
        jint* inds = env->GetIntArrayElements(indices, nullptr);
        if (inds) {
            modelData->indices.assign(inds, inds + indexCount);
            modelData->indexCount = indexCount;
            env->ReleaseIntArrayElements(indices, inds, JNI_ABORT);
        }
    }
    
    auto savedVertexCount = modelData->vertexCount;
    auto savedIndexCount = modelData->indexCount;
    obj->modelData = std::move(modelData);
    LOGI("Model data set for object: %s, vertices=%d, indices=%d", obj->getName(), savedVertexCount, savedIndexCount);
}

JNIEXPORT void JNICALL
Java_org_mediarise_arpg_framework_engine_GameEngine_nativeSetObjectPosition(JNIEnv *env, jobject thiz, jlong handle, jlong objectHandle, jfloat x, jfloat y, jfloat z) {
    GameObject* obj = reinterpret_cast<GameObject*>(objectHandle);
    if (obj) {
        obj->transform.setPosition(x, y, z);
    }
}

JNIEXPORT void JNICALL
Java_org_mediarise_arpg_framework_engine_GameEngine_nativeSetObjectRotation(JNIEnv *env, jobject thiz, jlong handle, jlong objectHandle, jfloat x, jfloat y, jfloat z) {
    GameObject* obj = reinterpret_cast<GameObject*>(objectHandle);
    if (obj) {
        obj->transform.setRotation(x, y, z);
    }
}

JNIEXPORT void JNICALL
Java_org_mediarise_arpg_framework_engine_GameEngine_nativeSetObjectScale(JNIEnv *env, jobject thiz, jlong handle, jlong objectHandle, jfloat scale) {
    GameObject* obj = reinterpret_cast<GameObject*>(objectHandle);
    if (obj) {
        obj->transform.setScale(scale);
    }
}

JNIEXPORT void JNICALL
Java_org_mediarise_arpg_framework_engine_GameEngine_nativeSetObjectVisible(JNIEnv *env, jobject thiz, jlong handle, jlong objectHandle, jboolean visible) {
    GameObject* obj = reinterpret_cast<GameObject*>(objectHandle);
    if (obj) {
        obj->isVisible = (visible == JNI_TRUE);
    }
}

JNIEXPORT void JNICALL
Java_org_mediarise_arpg_framework_engine_GameEngine_nativeClearScene(JNIEnv *env, jobject thiz, jlong handle) {
    if (g_engine) {
        GameScene* scene = g_engine->getScene();
        if (scene) {
            scene->clear();
        }
    }
}

JNIEXPORT jlong JNICALL
Java_org_mediarise_arpg_framework_engine_GameEngine_nativeGetObjectModelData(JNIEnv *env, jobject thiz, jlong handle, jint index) {
    if (!g_engine) return 0;
    ModelData* modelData = g_engine->getObjectModelData(index);
    return reinterpret_cast<jlong>(modelData);
}

JNIEXPORT jint JNICALL
Java_org_mediarise_arpg_framework_engine_GameEngine_nativeGetModelVertexCount(JNIEnv *env, jobject thiz, jlong handle, jlong modelDataHandle) {
    ModelData* modelData = reinterpret_cast<ModelData*>(modelDataHandle);
    if (!modelData) return 0;
    return static_cast<jint>(modelData->vertexCount);
}

JNIEXPORT jint JNICALL
Java_org_mediarise_arpg_framework_engine_GameEngine_nativeGetModelIndexCount(JNIEnv *env, jobject thiz, jlong handle, jlong modelDataHandle) {
    ModelData* modelData = reinterpret_cast<ModelData*>(modelDataHandle);
    if (!modelData) return 0;
    return static_cast<jint>(modelData->indexCount);
}

JNIEXPORT void JNICALL
Java_org_mediarise_arpg_framework_engine_GameEngine_nativeGetModelVertices(JNIEnv *env, jobject thiz, jlong handle, jlong modelDataHandle, jfloatArray outVertices) {
    ModelData* modelData = reinterpret_cast<ModelData*>(modelDataHandle);
    if (!modelData || modelData->vertices.empty()) return;
    
    jfloat* elements = env->GetFloatArrayElements(outVertices, nullptr);
    if (elements) {
        memcpy(elements, modelData->vertices.data(), modelData->vertices.size() * sizeof(float));
        env->ReleaseFloatArrayElements(outVertices, elements, 0);
    }
}

JNIEXPORT void JNICALL
Java_org_mediarise_arpg_framework_engine_GameEngine_nativeGetModelIndices(JNIEnv *env, jobject thiz, jlong handle, jlong modelDataHandle, jintArray outIndices) {
    ModelData* modelData = reinterpret_cast<ModelData*>(modelDataHandle);
    if (!modelData || modelData->indices.empty()) return;
    
    jint* elements = env->GetIntArrayElements(outIndices, nullptr);
    if (elements) {
        memcpy(elements, modelData->indices.data(), modelData->indices.size() * sizeof(uint32_t));
        env->ReleaseIntArrayElements(outIndices, elements, 0);
    }
}

} // extern "C"

