/**
 * JNI мост между Java/Kotlin и C++ кодом
 * 
 * Этот файл содержит функции, которые вызываются из Java/Kotlin кода
 * и обращаются к C++ игровому движку и рендереру OpenGL
 * 
 * Все функции должны быть объявлены как extern "C" для совместимости с JNI
 * Имена функций должны точно соответствовать именам методов в Java/Kotlin
 */

#include <jni.h>
#include <android/log.h>
#include <memory>
#include <vector>
#include <cstring>
#include <algorithm>

#include "opengl_renderer.h"
#include "game_engine/GameEngine.h"
#include "game_engine/GameObject.h"
#include "game_engine/GameScene.h"
#include "game_engine/ModelData.h"

// ─────────────────────────────────────────────────────────────────────────────
// Макросы для логирования в Android
// ─────────────────────────────────────────────────────────────────────────────

#define LOG_TAG "GameEngineJNI"  // Тег для фильтрации логов в logcat
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, LOG_TAG, __VA_ARGS__)    // Логирование информации
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)  // Логирование ошибок

// ─────────────────────────────────────────────────────────────────────────────
// Глобальные переменные (singleton паттерн)
// ─────────────────────────────────────────────────────────────────────────────

/**
 * Глобальный экземпляр игрового движка
 * Создается один раз при инициализации и используется на протяжении жизни приложения
 */
static std::unique_ptr<GameEngine> g_engine = nullptr;

/**
 * Глобальный экземпляр OpenGL рендерера
 * Создается при создании OpenGL поверхности и используется для отрисовки
 */
static std::unique_ptr<OpenGLRenderer> g_renderer = nullptr;

/**
 * Указатель на игровой движок, привязанный к рендереру
 * Используется для связи рендерера с движком после их создания
 */
static GameEngine* g_boundGameEngine = nullptr;

/**
 * Блок extern "C" необходим для правильной линковки с JNI
 * JNI требует C-совместимые имена функций (без name mangling)
 */
extern "C" {

// ─────────────────────────────────────────────────────────────────────────────
// Мост между Java/Kotlin и OpenGL рендерером
// ─────────────────────────────────────────────────────────────────────────────
/**
 * Вызывается при создании OpenGL поверхности
 * 
 * Создает OpenGL контекст и инициализирует рендерер
 * Вызывается автоматически системой Android при создании GLSurfaceView
 * 
 * @param env Указатель на JNI окружение (не используется в этой функции)
 * @param thiz Ссылка на Java объект, вызвавший функцию (не используется)
 */
JNIEXPORT void JNICALL
Java_org_mediarise_arpg_framework_graphics_opengl_OpenGLRenderer_nativeOnSurfaceCreated(JNIEnv *env, jobject thiz) {
    // Создаем рендерер, если он еще не создан
    if (!g_renderer) {
        g_renderer = std::make_unique<OpenGLRenderer>();
    }
    
    // Инициализируем OpenGL контекст (компилируем шейдеры, создаем буферы и т.д.)
    g_renderer->onSurfaceCreated();
    
    // Если игровой движок уже был создан, привязываем его к рендереру
    // Это нужно, так как движок может быть создан раньше, чем OpenGL поверхность
    if (g_boundGameEngine) {
        g_renderer->setGameEngine(g_boundGameEngine);
    }
}

/**
 * Вызывается при изменении размера OpenGL поверхности
 * 
 * Происходит при повороте устройства, изменении размера окна и т.д.
 * Пересчитывает viewport и матрицу проекции для нового размера экрана
 * 
 * @param env Указатель на JNI окружение (не используется)
 * @param thiz Ссылка на Java объект (не используется)
 * @param width Новая ширина поверхности в пикселях
 * @param height Новая высота поверхности в пикселях
 */
JNIEXPORT void JNICALL
Java_org_mediarise_arpg_framework_graphics_opengl_OpenGLRenderer_nativeOnSurfaceChanged(JNIEnv *env, jobject thiz, jint width, jint height) {
    if (g_renderer) {
        // Обновляем viewport и матрицу проекции для нового размера
        g_renderer->onSurfaceChanged(width, height);
    }
}

/**
 * Вызывается каждый кадр для отрисовки сцены
 * 
 * Это основной цикл рендеринга - вызывается непрерывно пока активна OpenGL поверхность
 * Отрисовывает все объекты в сцене через OpenGL
 * 
 * @param env Указатель на JNI окружение (не используется)
 * @param thiz Ссылка на Java объект (не используется)
 */
JNIEXPORT void JNICALL
Java_org_mediarise_arpg_framework_graphics_opengl_OpenGLRenderer_nativeOnDrawFrame(JNIEnv *env, jobject thiz) {
    if (g_renderer) {
        // Отрисовываем один кадр (небо, все объекты сцены)
        g_renderer->onDrawFrame();
    }
}

/**
 * Вызывается при уничтожении OpenGL поверхности
 * 
 * Освобождает все ресурсы OpenGL (шейдеры, буферы, текстуры)
 * Вызывается автоматически при закрытии приложения или уничтожении GLSurfaceView
 * 
 * @param env Указатель на JNI окружение (не используется)
 * @param thiz Ссылка на Java объект (не используется)
 */
JNIEXPORT void JNICALL
Java_org_mediarise_arpg_framework_graphics_opengl_OpenGLRenderer_nativeCleanup(JNIEnv* env, jobject thiz) {
    // Освобождаем рендерер и все его ресурсы
    g_renderer.reset();
}

/**
 * Привязывает игровой движок к рендереру
 * 
 * Связывает движок с рендерером, чтобы рендерер мог получать данные для отрисовки
 * Вызывается из Kotlin кода после создания движка
 * 
 * @param env Указатель на JNI окружение (не используется)
 * @param thiz Ссылка на Java объект (не используется)
 * @param handle Указатель на GameEngine, переданный как jlong (64-битное число)
 *               Преобразуется обратно в указатель через reinterpret_cast
 */
JNIEXPORT void JNICALL
Java_org_mediarise_arpg_framework_graphics_opengl_OpenGLRenderer_nativeSetGameEngine(JNIEnv *env, jobject thiz, jlong handle) {
    // Преобразуем jlong обратно в указатель на GameEngine
    // jlong используется для передачи указателей через JNI (64-битное число)
    g_boundGameEngine = reinterpret_cast<GameEngine*>(handle);
    
    // Если рендерер уже создан, сразу привязываем движок
    if (g_renderer) {
        g_renderer->setGameEngine(g_boundGameEngine);
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Мост между Java/Kotlin и игровым движком
// ─────────────────────────────────────────────────────────────────────────────

/**
 * Создает новый экземпляр игрового движка
 * 
 * Вызывается из Kotlin кода при создании GameEngine
 * Создает движок, инициализирует его и возвращает указатель как jlong
 * 
 * @param env Указатель на JNI окружение (не используется)
 * @param thiz Ссылка на Java объект GameEngine (не используется)
 * @return Указатель на GameEngine, преобразованный в jlong (64-битное число)
 *         Возвращает 0 если создание или инициализация не удались
 */
JNIEXPORT jlong JNICALL
Java_org_mediarise_arpg_framework_engine_GameEngine_nativeCreate(JNIEnv *env, jobject thiz) {
    LOGI("Creating game engine");
    
    // Создаем новый экземпляр игрового движка
    g_engine = std::make_unique<GameEngine>();
    
    // Инициализируем движок (настраиваем матрицы камеры и проекции)
    if (g_engine && g_engine->initialize()) {
        // Преобразуем указатель в jlong для передачи в Java/Kotlin
        // jlong - это 64-битное число, достаточное для хранения указателя
        return reinterpret_cast<jlong>(g_engine.get());
    }
    
    // Если инициализация не удалась, логируем ошибку и освобождаем ресурсы
    LOGE("Failed to create game engine");
    g_engine.reset();
    return 0;  // Возвращаем 0 как признак ошибки
}

/**
 * Уничтожает игровой движок и освобождает все ресурсы
 * 
 * Вызывается из Kotlin кода при уничтожении GameEngine
 * Очищает сцену, освобождает память и отвязывает движок от рендерера
 * 
 * @param env Указатель на JNI окружение (не используется)
 * @param thiz Ссылка на Java объект (не используется)
 * @param handle Указатель на GameEngine (не используется, так как используем глобальный g_engine)
 */
JNIEXPORT void JNICALL
Java_org_mediarise_arpg_framework_engine_GameEngine_nativeDestroy(JNIEnv *env, jobject thiz, jlong handle) {
    LOGI("Destroying game engine");
    
    // Освобождаем движок и все его ресурсы (сцена, объекты и т.д.)
    g_engine.reset();
    
    // Отвязываем движок от рендерера (если рендерер еще существует)
    if (g_renderer) {
        g_renderer->setGameEngine(nullptr);
    }
    
    // Очищаем указатель на привязанный движок
    g_boundGameEngine = nullptr;
}

/**
 * Обновляет состояние игрового движка
 * 
 * Вызывается каждый кадр из Kotlin кода для обновления игровой логики
 * Обновляет все объекты в сцене, анимации и матрицы камеры
 * 
 * @param env Указатель на JNI окружение (не используется)
 * @param thiz Ссылка на Java объект (не используется)
 * @param handle Указатель на GameEngine (не используется, так как используем глобальный g_engine)
 * @param deltaTime Время, прошедшее с предыдущего кадра (в секундах)
 *                  Используется для frame-rate независимых вычислений
 */
JNIEXPORT void JNICALL
Java_org_mediarise_arpg_framework_engine_GameEngine_nativeUpdate(JNIEnv *env, jobject thiz, jlong handle, jfloat deltaTime) {
    if (g_engine) {
        // Обновляем движок (объекты, анимации, камера)
        g_engine->update(deltaTime);
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Управление камерой
// ─────────────────────────────────────────────────────────────────────────────

/**
 * Устанавливает целевую точку, на которую смотрит камера
 * 
 * Камера всегда направлена на эту точку и вращается вокруг нее
 * Используется для следования камеры за героем или другими объектами
 * 
 * @param env Указатель на JNI окружение (не используется)
 * @param thiz Ссылка на Java объект (не используется)
 * @param handle Указатель на GameEngine (не используется)
 * @param x Координата X целевой точки в мировых координатах
 * @param y Координата Y целевой точки в мировых координатах
 * @param z Координата Z целевой точки в мировых координатах
 */
JNIEXPORT void JNICALL
Java_org_mediarise_arpg_framework_engine_GameEngine_nativeSetCameraTarget(JNIEnv *env, jobject thiz, jlong handle, jfloat x, jfloat y, jfloat z) {
    if (g_engine) {
        g_engine->setCameraTarget(x, y, z);
    }
}

/**
 * Вращает камеру вокруг целевой точки по горизонтали
 * 
 * Камера движется по кругу вокруг целевой точки
 * Используется для обзора сцены с разных сторон
 * 
 * @param env Указатель на JNI окружение (не используется)
 * @param thiz Ссылка на Java объект (не используется)
 * @param handle Указатель на GameEngine (не используется)
 * @param deltaAngle Изменение угла поворота в градусах
 *                  Положительное значение - против часовой стрелки (влево)
 *                  Отрицательное значение - по часовой стрелке (вправо)
 */
JNIEXPORT void JNICALL
Java_org_mediarise_arpg_framework_engine_GameEngine_nativeRotateCamera(JNIEnv *env, jobject thiz, jlong handle, jfloat deltaAngle) {
    if (g_engine) {
        g_engine->rotateCamera(deltaAngle);
    }
}

/**
 * Изменяет вертикальный угол наклона камеры (pitch)
 * 
 * Контролирует, насколько высоко или низко смотрит камера
 * Используется для изменения угла обзора сверху/снизу
 * 
 * @param env Указатель на JNI окружение (не используется)
 * @param thiz Ссылка на Java объект (не используется)
 * @param handle Указатель на GameEngine (не используется)
 * @param deltaPitch Изменение угла наклона в градусах
 *                  Положительное значение - камера смотрит выше
 *                  Отрицательное значение - камера смотрит ниже
 */
JNIEXPORT void JNICALL
Java_org_mediarise_arpg_framework_engine_GameEngine_nativeAdjustCameraPitch(JNIEnv *env, jobject thiz, jlong handle, jfloat deltaPitch) {
    if (g_engine) {
        g_engine->adjustCameraPitch(deltaPitch);
    }
}

/**
 * Изменяет расстояние от камеры до целевой точки (зум)
 * 
 * Управляет тем, насколько близко или далеко находится камера
 * Используется для приближения/отдаления обзора
 * 
 * @param env Указатель на JNI окружение (не используется)
 * @param thiz Ссылка на Java объект (не используется)
 * @param handle Указатель на GameEngine (не используется)
 * @param deltaZoom Изменение зума
 *                 Положительное значение - приближение (уменьшение расстояния)
 *                 Отрицательное значение - отдаление (увеличение расстояния)
 */
JNIEXPORT void JNICALL
Java_org_mediarise_arpg_framework_engine_GameEngine_nativeZoomCamera(JNIEnv *env, jobject thiz, jlong handle, jfloat deltaZoom) {
    if (g_engine) {
        g_engine->zoomCamera(deltaZoom);
    }
}

/**
 * Получает матрицу вида (view matrix) для передачи в шейдер
 * 
 * Матрица вида описывает положение и ориентацию камеры в пространстве
 * Используется в шейдерах OpenGL для преобразования координат из мировых в пространство камеры
 * 
 * @param env Указатель на JNI окружение (используется для работы с массивами)
 * @param thiz Ссылка на Java объект (не используется)
 * @param handle Указатель на GameEngine (не используется)
 * @param outMatrix Java массив из 16 float для записи матрицы 4x4
 *                 Массив должен быть создан в Java/Kotlin коде
 */
JNIEXPORT void JNICALL
Java_org_mediarise_arpg_framework_engine_GameEngine_nativeGetViewMatrix(JNIEnv *env, jobject thiz, jlong handle, jfloatArray outMatrix) {
    if (!g_engine) return;

    // Получаем матрицу вида из движка
    float matrix[16];
    g_engine->getViewMatrix(matrix);

    // Получаем доступ к элементам Java массива
    // GetFloatArrayElements возвращает указатель на данные массива
    jfloat* elements = env->GetFloatArrayElements(outMatrix, nullptr);
    if (elements) {
        // Копируем данные матрицы в Java массив
        memcpy(elements, matrix, 16 * sizeof(float));
        
        // Освобождаем доступ к массиву
        // Второй параметр 0 означает, что изменения нужно сохранить в Java массиве
        env->ReleaseFloatArrayElements(outMatrix, elements, 0);
    }
}

/**
 * Получает матрицу проекции (projection matrix) для передачи в шейдер
 * 
 * Матрица проекции описывает перспективную проекцию (как 3D преобразуется в 2D)
 * Используется в шейдерах OpenGL для преобразования координат из пространства камеры в экранные
 * 
 * @param env Указатель на JNI окружение (используется для работы с массивами)
 * @param thiz Ссылка на Java объект (не используется)
 * @param handle Указатель на GameEngine (не используется)
 * @param outMatrix Java массив из 16 float для записи матрицы 4x4
 *                 Массив должен быть создан в Java/Kotlin коде
 */
JNIEXPORT void JNICALL
Java_org_mediarise_arpg_framework_engine_GameEngine_nativeGetProjectionMatrix(JNIEnv *env, jobject thiz, jlong handle, jfloatArray outMatrix) {
    if (!g_engine) return;

    // Получаем матрицу проекции из движка
    float matrix[16];
    g_engine->getProjectionMatrix(matrix);

    // Получаем доступ к элементам Java массива и копируем данные
    jfloat* elements = env->GetFloatArrayElements(outMatrix, nullptr);
    if (elements) {
        memcpy(elements, matrix, 16 * sizeof(float));
        env->ReleaseFloatArrayElements(outMatrix, elements, 0);
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Работа с объектами сцены
// ─────────────────────────────────────────────────────────────────────────────

/**
 * Возвращает количество объектов в сцене
 * 
 * Используется для итерации по всем объектам при рендеринге или отладке
 * 
 * @param env Указатель на JNI окружение (не используется)
 * @param thiz Ссылка на Java объект (не используется)
 * @param handle Указатель на GameEngine (не используется)
 * @return Количество игровых объектов в сцене
 */
JNIEXPORT jint JNICALL
Java_org_mediarise_arpg_framework_engine_GameEngine_nativeGetObjectCount(JNIEnv *env, jobject thiz, jlong handle) {
    if (!g_engine) return 0;
    return static_cast<jint>(g_engine->getObjectCount());
}

/**
 * Получает матрицу трансформации объекта (позиция, поворот, масштаб)
 * 
 * Матрица трансформации описывает, где находится объект и как он ориентирован
 * Используется для передачи в шейдеры OpenGL при рендеринге
 * 
 * @param env Указатель на JNI окружение (используется для работы с массивами)
 * @param thiz Ссылка на Java объект (не используется)
 * @param handle Указатель на GameEngine (не используется)
 * @param index Индекс объекта в массиве объектов сцены (начинается с 0)
 * @param outMatrix Java массив из 16 float для записи матрицы 4x4
 */
JNIEXPORT void JNICALL
Java_org_mediarise_arpg_framework_engine_GameEngine_nativeGetObjectTransform(JNIEnv *env, jobject thiz, jlong handle, jint index, jfloatArray outMatrix) {
    if (!g_engine) return;

    // Получаем матрицу трансформации из движка
    float matrix[16];
    g_engine->getObjectTransform(index, matrix);

    // Копируем матрицу в Java массив
    jfloat* elements = env->GetFloatArrayElements(outMatrix, nullptr);
    if (elements) {
        memcpy(elements, matrix, 16 * sizeof(float));
        env->ReleaseFloatArrayElements(outMatrix, elements, 0);
    }
}

/**
 * Проверяет, видим ли объект (должен ли он отрисовываться)
 * 
 * Невидимые объекты пропускаются при рендеринге для оптимизации
 * 
 * @param env Указатель на JNI окружение (не используется)
 * @param thiz Ссылка на Java объект (не используется)
 * @param handle Указатель на GameEngine (не используется)
 * @param index Индекс объекта в массиве объектов сцены
 * @return JNI_TRUE если объект видим, JNI_FALSE если скрыт или не найден
 */
JNIEXPORT jboolean JNICALL
Java_org_mediarise_arpg_framework_engine_GameEngine_nativeIsObjectVisible(JNIEnv *env, jobject thiz, jlong handle, jint index) {
    if (!g_engine) return JNI_FALSE;
    return g_engine->isObjectVisible(index) ? JNI_TRUE : JNI_FALSE;
}

/**
 * Создает новый игровой объект и добавляет его в сцену
 * 
 * Создает объект с заданным именем и добавляет его в сцену
 * Возвращает указатель на объект для последующего управления им
 * 
 * @param env Указатель на JNI окружение (используется для работы со строками)
 * @param thiz Ссылка на Java объект (не используется)
 * @param handle Указатель на GameEngine (не используется)
 * @param name Имя объекта (Java строка, преобразуется в C строку)
 * @return Указатель на созданный объект, преобразованный в jlong
 *         Возвращает 0 если создание не удалось
 */
JNIEXPORT jlong JNICALL
Java_org_mediarise_arpg_framework_engine_GameEngine_nativeCreateGameObject(JNIEnv *env, jobject thiz, jlong handle, jstring name) {
    if (!g_engine) return 0;

    // Преобразуем Java строку в C строку
    // GetStringUTFChars возвращает указатель на UTF-8 представление строки
    const char* nameStr = env->GetStringUTFChars(name, nullptr);
    if (!nameStr) return 0;  // Если преобразование не удалось, возвращаем 0

    // Создаем новый игровой объект с заданным именем
    auto obj = std::make_unique<GameObject>(nameStr);
    GameObject* objPtr = obj.get();  // Сохраняем указатель до передачи владения

    // Получаем сцену из движка и добавляем объект
    GameScene* scene = g_engine->getScene();
    if (scene) {
        // Передаем владение объектом сцене (std::move)
        scene->addObject(std::move(obj));
    }

    // Освобождаем память, выделенную для C строки
    env->ReleaseStringUTFChars(name, nameStr);
    
    // Возвращаем указатель на объект как jlong
    // После добавления в сцену объект принадлежит сцене, но указатель остается валидным
    return reinterpret_cast<jlong>(objPtr);
}

JNIEXPORT void JNICALL
Java_org_mediarise_arpg_framework_engine_GameEngine_nativeSetObjectModelData(JNIEnv *env, jobject thiz, jlong handle, jlong objectHandle, jfloatArray vertices, jint vertexCount, jint vertexStride, jshortArray jointIndices, jfloatArray jointWeights, jfloatArray inverseBindMatrices, jobjectArray boneNames, jintArray indices, jint indexCount) {
    if (!g_engine) return;

    GameObject* obj = reinterpret_cast<GameObject*>(objectHandle);
    if (!obj) {
        LOGE("Invalid object handle");
        return;
    }

    auto modelData = std::make_unique<ModelData>();

    // Copy vertices (with stride)
    if (vertices && vertexCount > 0) {
        jfloat* verts = env->GetFloatArrayElements(vertices, nullptr);
        if (verts) {
            int totalFloats = vertexCount * vertexStride;
            modelData->vertices.assign(verts, verts + totalFloats);
            modelData->vertexCount = vertexCount;
            modelData->vertexStride = vertexStride;
            env->ReleaseFloatArrayElements(vertices, verts, JNI_ABORT);
        }
    }

    // Copy indices if present
    if (indices && indexCount > 0) {
        jint* inds = env->GetIntArrayElements(indices, nullptr);
        if (inds) {
            modelData->indices.assign(inds, inds + indexCount);
            modelData->indexCount = indexCount;
            env->ReleaseIntArrayElements(indices, inds, JNI_ABORT);
        }
    }

    // ─────────────────────────────────────────────────────────────────────────────
    // Копируем данные скелетной анимации (если есть)
    // ─────────────────────────────────────────────────────────────────────────────
    
    // Индексы костей для вершин (по 4 индекса на вершину)
    if (jointIndices && vertexCount > 0) {
        const jsize len = env->GetArrayLength(jointIndices);
        if (len > 0) {
            jshort* data = env->GetShortArrayElements(jointIndices, nullptr);
            if (data) {
                // Копируем индексы костей (jshort преобразуется в uint16_t)
                modelData->jointIndices.assign(reinterpret_cast<uint16_t*>(data), reinterpret_cast<uint16_t*>(data) + len);
                env->ReleaseShortArrayElements(jointIndices, data, JNI_ABORT);
                LOGI("[MediaRiseLog] nativeSetObjectModelData: loaded %d joint indices", static_cast<int>(len));
            }
        }
    } else {
        LOGI("[MediaRiseLog] nativeSetObjectModelData: no jointIndices provided (vertexCount=%d)", vertexCount);
    }

    // Веса костей для вершин (по 4 веса на вершину, должны суммироваться в 1.0)
    if (jointWeights && vertexCount > 0) {
        const jsize len = env->GetArrayLength(jointWeights);
        if (len > 0) {
            jfloat* data = env->GetFloatArrayElements(jointWeights, nullptr);
            if (data) {
                // Копируем веса костей
                modelData->jointWeights.assign(data, data + len);
                env->ReleaseFloatArrayElements(jointWeights, data, JNI_ABORT);
                LOGI("[MediaRiseLog] nativeSetObjectModelData: loaded %d joint weights", static_cast<int>(len));
            }
        }
    } else {
        LOGI("[MediaRiseLog] nativeSetObjectModelData: no jointWeights provided (vertexCount=%d)", vertexCount);
    }

    // Обратные матрицы привязки костей (по 16 float на кость = матрица 4x4)
    if (inverseBindMatrices) {
        const jsize len = env->GetArrayLength(inverseBindMatrices);
        if (len > 0) {
            jfloat* data = env->GetFloatArrayElements(inverseBindMatrices, nullptr);
            if (data) {
                // Копируем обратные матрицы привязки
                modelData->inverseBindMatrices.assign(data, data + len);
                env->ReleaseFloatArrayElements(inverseBindMatrices, data, JNI_ABORT);
                LOGI("[MediaRiseLog] nativeSetObjectModelData: loaded %d inverse bind matrices (%d bones)", 
                     static_cast<int>(len / 16), static_cast<int>(len / 16));
            }
        }
    } else {
        LOGI("[MediaRiseLog] nativeSetObjectModelData: no inverseBindMatrices provided");
    }

    // Имена костей (массив строк)
    if (boneNames) {
        jsize boneCount = env->GetArrayLength(boneNames);
        if (boneCount > 0) {
            modelData->bones.clear();
            modelData->bones.reserve(static_cast<size_t>(boneCount));  // Резервируем память заранее
            
            // Итерируемся по всем именам костей
            for (jsize i = 0; i < boneCount; ++i) {
                // Получаем строку из массива
                jstring name = static_cast<jstring>(env->GetObjectArrayElement(boneNames, i));
                if (!name) continue;
                
                // Преобразуем Java строку в C строку
                const char* chars = env->GetStringUTFChars(name, nullptr);
                if (chars) {
                    // Создаем структуру Bone и добавляем в список
                    ModelData::Bone bone;
                    bone.name = chars;
                    bone.parentIndex = -1;  // Будет установлен реальным парсером позже
                    modelData->bones.emplace_back(std::move(bone));
                    env->ReleaseStringUTFChars(name, chars);
                }
                env->DeleteLocalRef(name);  // Освобождаем локальную ссылку
            }
            LOGI("[MediaRiseLog] nativeSetObjectModelData: loaded %d bones", static_cast<int>(boneCount));
        }
    } else {
        LOGI("[MediaRiseLog] nativeSetObjectModelData: no boneNames provided");
    }

    // Сохраняем количество вершин и индексов для логирования
    auto savedVertexCount = modelData->vertexCount;
    auto savedIndexCount = modelData->indexCount;
    
    // Привязываем данные модели к объекту (передаем владение)
    obj->modelData = std::move(modelData);
    
    // Логируем успешную загрузку данных модели
    LOGI("Model data set for object: %s, vertices=%d, indices=%d", obj->getName(), savedVertexCount, savedIndexCount);
}

// ─────────────────────────────────────────────────────────────────────────────
// Управление трансформацией объектов
// ─────────────────────────────────────────────────────────────────────────────

/**
 * Устанавливает позицию объекта в мировых координатах
 * 
 * @param env Указатель на JNI окружение (не используется)
 * @param thiz Ссылка на Java объект (не используется)
 * @param handle Указатель на GameEngine (не используется)
 * @param objectHandle Указатель на GameObject, преобразованный в jlong
 * @param x Координата X позиции объекта
 * @param y Координата Y позиции объекта
 * @param z Координата Z позиции объекта
 */
JNIEXPORT void JNICALL
Java_org_mediarise_arpg_framework_engine_GameEngine_nativeSetObjectPosition(JNIEnv *env, jobject thiz, jlong handle, jlong objectHandle, jfloat x, jfloat y, jfloat z) {
    GameObject* obj = reinterpret_cast<GameObject*>(objectHandle);
    if (obj) {
        obj->transform.setPosition(x, y, z);
    }
}

/**
 * Устанавливает поворот объекта (углы Эйлера в градусах)
 * 
 * @param env Указатель на JNI окружение (не используется)
 * @param thiz Ссылка на Java объект (не используется)
 * @param handle Указатель на GameEngine (не используется)
 * @param objectHandle Указатель на GameObject, преобразованный в jlong
 * @param x Угол поворота вокруг оси X в градусах
 * @param y Угол поворота вокруг оси Y в градусах (основной для горизонтального поворота)
 * @param z Угол поворота вокруг оси Z в градусах
 */
JNIEXPORT void JNICALL
Java_org_mediarise_arpg_framework_engine_GameEngine_nativeSetObjectRotation(JNIEnv *env, jobject thiz, jlong handle, jlong objectHandle, jfloat x, jfloat y, jfloat z) {
    GameObject* obj = reinterpret_cast<GameObject*>(objectHandle);
    if (obj) {
        obj->transform.setRotation(x, y, z);
    }
}

/**
 * Устанавливает равномерный масштаб объекта по всем осям
 * 
 * @param env Указатель на JNI окружение (не используется)
 * @param thiz Ссылка на Java объект (не используется)
 * @param handle Указатель на GameEngine (не используется)
 * @param objectHandle Указатель на GameObject, преобразованный в jlong
 * @param scale Масштаб (1.0 = нормальный размер, 2.0 = в 2 раза больше)
 */
JNIEXPORT void JNICALL
Java_org_mediarise_arpg_framework_engine_GameEngine_nativeSetObjectScale(JNIEnv *env, jobject thiz, jlong handle, jlong objectHandle, jfloat scale) {
    GameObject* obj = reinterpret_cast<GameObject*>(objectHandle);
    if (obj) {
        obj->transform.setScale(scale);
    }
}

/**
 * Устанавливает видимость объекта
 * 
 * Невидимые объекты не отрисовываются, что используется для оптимизации
 * 
 * @param env Указатель на JNI окружение (не используется)
 * @param thiz Ссылка на Java объект (не используется)
 * @param handle Указатель на GameEngine (не используется)
 * @param objectHandle Указатель на GameObject, преобразованный в jlong
 * @param visible JNI_TRUE для отображения объекта, JNI_FALSE для скрытия
 */
JNIEXPORT void JNICALL
Java_org_mediarise_arpg_framework_engine_GameEngine_nativeSetObjectVisible(JNIEnv *env, jobject thiz, jlong handle, jlong objectHandle, jboolean visible) {
    GameObject* obj = reinterpret_cast<GameObject*>(objectHandle);
    if (obj) {
        obj->isVisible = (visible == JNI_TRUE);
    }
}

JNIEXPORT void JNICALL
Java_org_mediarise_arpg_framework_engine_GameEngine_nativeSetObjectAnimationClips(JNIEnv *env, jobject thiz, jlong handle, jlong objectHandle, jobjectArray names, jfloatArray starts, jfloatArray ends) {
    if (!names || !starts || !ends) {
        LOGE("[MediaRiseLog] nativeSetObjectAnimationClips: null arrays");
        return;
    }
    jsize count = env->GetArrayLength(names);
    if (count <= 0) {
        LOGE("[MediaRiseLog] nativeSetObjectAnimationClips: empty arrays");
        return;
    }

    if (env->GetArrayLength(starts) < count || env->GetArrayLength(ends) < count) {
        LOGE("[MediaRiseLog] nativeSetObjectAnimationClips: array size mismatch");
        return;
    }

    GameObject* obj = reinterpret_cast<GameObject*>(objectHandle);
    if (!obj || !obj->modelData) {
        LOGE("[MediaRiseLog] nativeSetObjectAnimationClips: invalid object or no model data");
        return;
    }

    jfloat* startElems = env->GetFloatArrayElements(starts, nullptr);
    jfloat* endElems = env->GetFloatArrayElements(ends, nullptr);
    if (!startElems || !endElems) {
        LOGE("[MediaRiseLog] nativeSetObjectAnimationClips: failed to get array elements");
        return;
    }

    obj->modelData->animationClips.clear();
    obj->modelData->animationClips.reserve(static_cast<size_t>(count));

    LOGI("[MediaRiseLog] nativeSetObjectAnimationClips: setting %d clips for object", count);

    for (jsize i = 0; i < count; ++i) {
        jstring name = static_cast<jstring>(env->GetObjectArrayElement(names, i));
        if (!name) {
            continue;
        }
        const char* nameChars = env->GetStringUTFChars(name, nullptr);
        if (nameChars) {
            ModelData::AnimationClip clip;
            clip.name = nameChars;
            clip.start = startElems[i];
            clip.end = endElems[i];
            obj->modelData->animationClips.push_back(std::move(clip));
            LOGI("[MediaRiseLog] nativeSetObjectAnimationClips: added clip '%s' (%.3f - %.3f)", 
                 nameChars, startElems[i], endElems[i]);
        }
        env->ReleaseStringUTFChars(name, nameChars);
        env->DeleteLocalRef(name);
    }

    env->ReleaseFloatArrayElements(starts, startElems, JNI_ABORT);
    env->ReleaseFloatArrayElements(ends, endElems, JNI_ABORT);
}

JNIEXPORT void JNICALL
Java_org_mediarise_arpg_framework_engine_GameEngine_nativeSetObjectAnimationClip(JNIEnv *env, jobject thiz, jlong handle, jlong objectHandle, jstring clipName) {
    if (!clipName) {
        LOGE("[MediaRiseLog] nativeSetObjectAnimationClip: null clipName");
        return;
    }

    GameObject* obj = reinterpret_cast<GameObject*>(objectHandle);
    if (!obj || !obj->modelData) {
        LOGE("[MediaRiseLog] nativeSetObjectAnimationClip: invalid object or no model data");
        return;
    }

    ModelData* modelData = obj->modelData.get();
    if (!modelData) {
        LOGE("[MediaRiseLog] nativeSetObjectAnimationClip: modelData is null");
        return;
    }

    const char* nameChars = env->GetStringUTFChars(clipName, nullptr);
    if (!nameChars) {
        LOGE("[MediaRiseLog] nativeSetObjectAnimationClip: failed to get string");
        return;
    }

    LOGI("[MediaRiseLog] nativeSetObjectAnimationClip: setting animation '%s' for object (available clips: %zu)", 
         nameChars, modelData->animationClips.size());

    modelData->currentAnimationName = nameChars;
    modelData->currentAnimationTime = 0.0f;

    auto it = std::find_if(modelData->animationClips.begin(), modelData->animationClips.end(),
        [&nameChars](const ModelData::AnimationClip& clip) {
            return clip.name == nameChars;
        });
    if (it != modelData->animationClips.end()) {
        modelData->currentAnimationStart = it->start;
        modelData->currentAnimationEnd = it->end;
        LOGI("[MediaRiseLog] nativeSetObjectAnimationClip: found clip '%s', time range: %.3f - %.3f", 
             nameChars, it->start, it->end);
    } else {
        LOGE("[MediaRiseLog] nativeSetObjectAnimationClip: clip '%s' not found in animationClips!", nameChars);
        // Выводим список доступных клипов для отладки
        LOGI("[MediaRiseLog] Available clips:");
        for (const auto& clip : modelData->animationClips) {
            LOGI("[MediaRiseLog]   - '%s' (%.3f - %.3f)", clip.name.c_str(), clip.start, clip.end);
        }
    }

    env->ReleaseStringUTFChars(clipName, nameChars);
}

/**
 * Устанавливает каналы анимации (ключевые кадры) для объекта
 * 
 * Принимает уплощенные массивы из Kotlin и распаковывает их в структуры AnimationChannel.
 * Каналы сохраняются в ModelData->animationChannels[animationName] для использования при вычислении матриц костей.
 * 
 * @param env JNI окружение
 * @param thiz Java объект
 * @param handle Указатель на GameEngine
 * @param objectHandle Указатель на GameObject
 * @param animationName Имя анимации (например, "metarig|idol")
 * @param boneIndices Массив индексов костей для каждого канала
 * @param pathTypes Массив типов трансформации (0=TRANSLATION, 1=ROTATION, 2=SCALE)
 * @param keyframeCounts Массив количества ключевых кадров для каждого канала
 * @param times Уплощенный массив времен ключевых кадров (все каналы подряд)
 * @param values Уплощенный массив значений (по 4 float на кадр, все каналы подряд)
 */
JNIEXPORT void JNICALL
Java_org_mediarise_arpg_framework_engine_GameEngine_nativeSetObjectAnimationChannels(
    JNIEnv *env, jobject thiz, jlong handle, jlong objectHandle, jstring animationName,
    jintArray boneIndices, jintArray pathTypes, jintArray keyframeCounts,
    jfloatArray times, jfloatArray values
) {
    if (!animationName || !boneIndices || !pathTypes || !keyframeCounts || !times || !values) {
        LOGE("[MediaRiseLog] nativeSetObjectAnimationChannels: null parameters");
        return;
    }
    
    GameObject* obj = reinterpret_cast<GameObject*>(objectHandle);
    if (!obj || !obj->modelData) {
        LOGE("[MediaRiseLog] nativeSetObjectAnimationChannels: invalid object or no model data");
        return;
    }
    
    ModelData* modelData = obj->modelData.get();
    if (!modelData) {
        LOGE("[MediaRiseLog] nativeSetObjectAnimationChannels: modelData is null");
        return;
    }
    
    const char* animNameChars = env->GetStringUTFChars(animationName, nullptr);
    if (!animNameChars) {
        LOGE("[MediaRiseLog] nativeSetObjectAnimationChannels: failed to get animation name");
        return;
    }
    
    std::string animName(animNameChars);
    env->ReleaseStringUTFChars(animationName, animNameChars);
    
    jsize channelCount = env->GetArrayLength(boneIndices);
    if (channelCount <= 0 || 
        env->GetArrayLength(pathTypes) < channelCount ||
        env->GetArrayLength(keyframeCounts) < channelCount) {
        LOGE("[MediaRiseLog] nativeSetObjectAnimationChannels: invalid array sizes");
        return;
    }
    
    // Получаем массивы
    jint* boneIndicesData = env->GetIntArrayElements(boneIndices, nullptr);
    jint* pathTypesData = env->GetIntArrayElements(pathTypes, nullptr);
    jint* keyframeCountsData = env->GetIntArrayElements(keyframeCounts, nullptr);
    jfloat* timesData = env->GetFloatArrayElements(times, nullptr);
    jfloat* valuesData = env->GetFloatArrayElements(values, nullptr);
    
    if (!boneIndicesData || !pathTypesData || !keyframeCountsData || !timesData || !valuesData) {
        LOGE("[MediaRiseLog] nativeSetObjectAnimationChannels: failed to get array elements");
        if (boneIndicesData) env->ReleaseIntArrayElements(boneIndices, boneIndicesData, JNI_ABORT);
        if (pathTypesData) env->ReleaseIntArrayElements(pathTypes, pathTypesData, JNI_ABORT);
        if (keyframeCountsData) env->ReleaseIntArrayElements(keyframeCounts, keyframeCountsData, JNI_ABORT);
        if (timesData) env->ReleaseFloatArrayElements(times, timesData, JNI_ABORT);
        if (valuesData) env->ReleaseFloatArrayElements(values, valuesData, JNI_ABORT);
        return;
    }
    
    // Создаем список каналов для этой анимации
    std::vector<ModelData::AnimationChannel> channels;
    channels.reserve(static_cast<size_t>(channelCount));
    
    int timeIndex = 0;
    int valueIndex = 0;
    
    for (jsize i = 0; i < channelCount; ++i) {
        ModelData::AnimationChannel channel;
        channel.boneIndex = boneIndicesData[i];
        
        // Преобразуем тип пути
        int pathType = pathTypesData[i];
        switch (pathType) {
            case 0: channel.path = ModelData::AnimationPath::TRANSLATION; break;
            case 1: channel.path = ModelData::AnimationPath::ROTATION; break;
            case 2: channel.path = ModelData::AnimationPath::SCALE; break;
            default:
                LOGE("[MediaRiseLog] nativeSetObjectAnimationChannels: invalid path type %d", pathType);
                continue;
        }
        
        // Читаем ключевые кадры для этого канала
        int keyframeCount = keyframeCountsData[i];
        channel.keyframes.reserve(static_cast<size_t>(keyframeCount));
        
        for (int j = 0; j < keyframeCount; ++j) {
            ModelData::AnimationKeyframe keyframe;
            keyframe.time = timesData[timeIndex++];
            
            // Копируем значения (всегда 4 float)
            for (int k = 0; k < 4; ++k) {
                keyframe.values[k] = valuesData[valueIndex++];
            }
            
            channel.keyframes.push_back(keyframe);
        }
        
        channels.push_back(std::move(channel));
    }
    
    // Сохраняем размер до move (после move вектор станет пустым)
    size_t savedChannelCount = channels.size();
    
    // Сохраняем каналы в ModelData
    modelData->animationChannels[animName] = std::move(channels);
    
    // Проверяем, что каналы действительно сохранились
    size_t actualSavedCount = modelData->animationChannels[animName].size();
    
    LOGI("[MediaRiseLog] nativeSetObjectAnimationChannels: saved %d channels for animation '%s' in ModelData (actual: %d)", 
         static_cast<int>(savedChannelCount), animName.c_str(), static_cast<int>(actualSavedCount));
    
    // Освобождаем массивы
    env->ReleaseIntArrayElements(boneIndices, boneIndicesData, JNI_ABORT);
    env->ReleaseIntArrayElements(pathTypes, pathTypesData, JNI_ABORT);
    env->ReleaseIntArrayElements(keyframeCounts, keyframeCountsData, JNI_ABORT);
    env->ReleaseFloatArrayElements(times, timesData, JNI_ABORT);
    env->ReleaseFloatArrayElements(values, valuesData, JNI_ABORT);
    
    LOGI("[MediaRiseLog] nativeSetObjectAnimationChannels: set %d channels for animation '%s'", 
         channelCount, animName.c_str());
}

JNIEXPORT void JNICALL
Java_org_mediarise_arpg_framework_engine_GameEngine_nativeSetObjectTexture(JNIEnv *env, jobject thiz, jlong handle, jlong objectHandle, jbyteArray pixels, jint width, jint height) {
    if (!pixels || width <= 0 || height <= 0) {
        return;
    }

    GameObject* obj = reinterpret_cast<GameObject*>(objectHandle);
    if (!obj) {
        return;
    }

    if (!obj->modelData) {
        obj->modelData = std::make_unique<ModelData>();
    }

    ModelData* modelData = obj->modelData.get();
    if (!modelData) {
        return;
    }

    const jsize length = env->GetArrayLength(pixels);
    if (length <= 0) {
        return;
    }

    modelData->textureData.resize(static_cast<size_t>(length));
    env->GetByteArrayRegion(pixels, 0, length, reinterpret_cast<jbyte*>(modelData->textureData.data()));
    modelData->textureWidth = static_cast<uint32_t>(width);
    modelData->textureHeight = static_cast<uint32_t>(height);
}

JNIEXPORT void JNICALL
Java_org_mediarise_arpg_framework_engine_GameEngine_nativeSetObjectGridVisible(JNIEnv *env, jobject thiz, jlong handle, jlong objectHandle, jboolean visible) {
    GameObject* obj = reinterpret_cast<GameObject*>(objectHandle);
    if (!obj) {
        return;
    }
    obj->showGrid = (visible == JNI_TRUE);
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
Java_org_mediarise_arpg_framework_engine_GameEngine_nativeGetModelVertexStride(JNIEnv *env, jobject thiz, jlong handle, jlong modelDataHandle) {
    ModelData* modelData = reinterpret_cast<ModelData*>(modelDataHandle);
    if (!modelData) return 3;
    return static_cast<jint>(modelData->vertexStride);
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
