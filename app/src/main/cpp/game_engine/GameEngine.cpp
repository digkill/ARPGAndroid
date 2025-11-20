#include "GameEngine.h"
#include <android/log.h>
#include <cmath>
#include <cstring>
#include <unordered_map>

/**
 * Анонимное пространство имен для вспомогательных функций работы с векторами
 * Эти функции используются только внутри этого файла для построения матриц
 */
namespace {

/**
 * Нормализует 3D вектор (приводит его длину к 1.0)
 * Нормализованный вектор сохраняет направление, но имеет единичную длину
 * @param v Массив из 3 элементов [x, y, z], который будет нормализован
 */
void normalizeVec(float v[3]) {
    // Вычисляем длину вектора по формуле: sqrt(x² + y² + z²)
    float length = std::sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]);
    if (length > 0.0f) {
        // Делим каждую компоненту на длину для получения единичного вектора
        v[0] /= length;
        v[1] /= length;
        v[2] /= length;
    }
}

/**
 * Вычитает один 3D вектор из другого: out = a - b
 * @param a Первый вектор [x, y, z]
 * @param b Второй вектор [x, y, z]
 * @param out Результат вычитания [x, y, z]
 */
void subtractVec(const float a[3], const float b[3], float out[3]) {
    out[0] = a[0] - b[0];
    out[1] = a[1] - b[1];
    out[2] = a[2] - b[2];
}

/**
 * Вычисляет векторное произведение двух 3D векторов: out = a × b
 * Векторное произведение дает вектор, перпендикулярный обоим исходным векторам
 * Используется для построения базиса камеры (право, вверх, вперед)
 * @param a Первый вектор [x, y, z]
 * @param b Второй вектор [x, y, z]
 * @param out Результат векторного произведения [x, y, z]
 */
void crossVec(const float a[3], const float b[3], float out[3]) {
    // Формула векторного произведения:
    // out.x = a.y * b.z - a.z * b.y
    // out.y = a.z * b.x - a.x * b.z
    // out.z = a.x * b.y - a.y * b.x
    out[0] = a[1] * b[2] - a[2] * b[1];
    out[1] = a[2] * b[0] - a[0] * b[2];
    out[2] = a[0] * b[1] - a[1] * b[0];
}

/**
 * Вычисляет скалярное произведение двух 3D векторов: a · b
 * Скалярное произведение используется для вычисления углов и проекций
 * @param a Первый вектор [x, y, z]
 * @param b Второй вектор [x, y, z]
 * @return Скалярное значение (число)
 */
float dotVec(const float a[3], const float b[3]) {
    // Формула скалярного произведения: a.x*b.x + a.y*b.y + a.z*b.z
    return a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
}

/**
 * Умножает две матрицы 4x4: out = a * b
 * Матрицы хранятся в формате column-major (по столбцам)
 * @param a Первая матрица (16 float)
 * @param b Вторая матрица (16 float)
 * @param out Результат умножения (16 float)
 */
void multiplyMat4(const float* a, const float* b, float* out) {
    // Умножение матриц: out[i][j] = sum(k=0..3) a[i][k] * b[k][j]
    // В формате column-major: элемент [i][j] находится по индексу j*4 + i
    for (int col = 0; col < 4; ++col) {
        for (int row = 0; row < 4; ++row) {
            float value = 0.0f;
            for (int k = 0; k < 4; ++k) {
                // a[row][k] * b[k][col]
                value += a[k * 4 + row] * b[col * 4 + k];
            }
            out[col * 4 + row] = value;
        }
    }
}

/**
 * Линейная интерполяция между двумя значениями
 * @param a Первое значение
 * @param b Второе значение
 * @param t Параметр интерполяции [0, 1]
 * @return Интерполированное значение
 */
float lerp(float a, float b, float t) {
    return a + (b - a) * t;
}

/**
 * Линейная интерполяция между двумя векторами (3 компонента)
 * @param a Первый вектор [x, y, z]
 * @param b Второй вектор [x, y, z]
 * @param t Параметр интерполяции [0, 1]
 * @param out Результат интерполяции [x, y, z]
 */
void lerpVec3(const float a[3], const float b[3], float t, float out[3]) {
    out[0] = lerp(a[0], b[0], t);
    out[1] = lerp(a[1], b[1], t);
    out[2] = lerp(a[2], b[2], t);
}

/**
 * Сферическая линейная интерполяция (slerp) для quaternions
 * Используется для плавной интерполяции поворотов
 * @param a Первый quaternion [x, y, z, w]
 * @param b Второй quaternion [x, y, z, w]
 * @param t Параметр интерполяции [0, 1]
 * @param out Результат интерполяции [x, y, z, w]
 */
void slerpQuat(const float a[4], const float b[4], float t, float out[4]) {
    // Вычисляем скалярное произведение quaternions
    float dot = a[0] * b[0] + a[1] * b[1] + a[2] * b[2] + a[3] * b[3];
    
    // Если dot < 0, инвертируем один quaternion для кратчайшего пути
    float bSign = 1.0f;
    if (dot < 0.0f) {
        dot = -dot;
        bSign = -1.0f;
    }
    
    // Если quaternions очень близки, используем линейную интерполяцию
    const float threshold = 0.9995f;
    if (dot > threshold) {
        float t1 = 1.0f - t;
        out[0] = a[0] * t1 + b[0] * bSign * t;
        out[1] = a[1] * t1 + b[1] * bSign * t;
        out[2] = a[2] * t1 + b[2] * bSign * t;
        out[3] = a[3] * t1 + b[3] * bSign * t;
    } else {
        // Вычисляем угол между quaternions
        float theta = std::acos(dot);
        float sinTheta = std::sin(theta);
        float t1 = std::sin((1.0f - t) * theta) / sinTheta;
        float t2 = std::sin(t * theta) / sinTheta;
        
        out[0] = a[0] * t1 + b[0] * bSign * t2;
        out[1] = a[1] * t1 + b[1] * bSign * t2;
        out[2] = a[2] * t1 + b[2] * bSign * t2;
        out[3] = a[3] * t1 + b[3] * bSign * t2;
    }
    
    // Нормализуем результат
    float len = std::sqrt(out[0] * out[0] + out[1] * out[1] + out[2] * out[2] + out[3] * out[3]);
    if (len > 0.0001f) {
        float invLen = 1.0f / len;
        out[0] *= invLen;
        out[1] *= invLen;
        out[2] *= invLen;
        out[3] *= invLen;
    }
}

/**
 * Строит матрицу поворота из quaternion
 * @param quat Quaternion [x, y, z, w]
 * @param out Результат - матрица 4x4 (column-major)
 */
void quatToMatrix(const float quat[4], float* out) {
    float x = quat[0], y = quat[1], z = quat[2], w = quat[3];
    
    // Нормализуем quaternion
    float len = std::sqrt(x*x + y*y + z*z + w*w);
    if (len > 0.0001f) {
        float invLen = 1.0f / len;
        x *= invLen;
        y *= invLen;
        z *= invLen;
        w *= invLen;
    }
    
    // Строим матрицу поворота из quaternion
    // Формула для матрицы поворота из quaternion:
    // [1-2(y²+z²)  2(xy-wz)    2(xz+wy)    0]
    // [2(xy+wz)    1-2(x²+z²)  2(yz-wx)    0]
    // [2(xz-wy)    2(yz+wx)    1-2(x²+y²)  0]
    // [0           0           0           1]
    
    float xx = x * x, yy = y * y, zz = z * z;
    float xy = x * y, xz = x * z, yz = y * z;
    float wx = w * x, wy = w * y, wz = w * z;
    
    memset(out, 0, 16 * sizeof(float));
    out[0] = 1.0f - 2.0f * (yy + zz);  // [0][0]
    out[1] = 2.0f * (xy + wz);          // [0][1]
    out[2] = 2.0f * (xz - wy);          // [0][2]
    out[3] = 0.0f;                       // [0][3]
    
    out[4] = 2.0f * (xy - wz);          // [1][0]
    out[5] = 1.0f - 2.0f * (xx + zz);   // [1][1]
    out[6] = 2.0f * (yz + wx);          // [1][2]
    out[7] = 0.0f;                       // [1][3]
    
    out[8] = 2.0f * (xz + wy);          // [2][0]
    out[9] = 2.0f * (yz - wx);           // [2][1]
    out[10] = 1.0f - 2.0f * (xx + yy);  // [2][2]
    out[11] = 0.0f;                      // [2][3]
    
    out[12] = 0.0f;                      // [3][0]
    out[13] = 0.0f;                      // [3][1]
    out[14] = 0.0f;                      // [3][2]
    out[15] = 1.0f;                      // [3][3]
}

/**
 * Строит матрицу трансформации из translation, rotation (quaternion), scale
 * Формула: Matrix = Translation * Rotation * Scale
 * @param translation Вектор трансляции [x, y, z]
 * @param rotation Quaternion поворота [x, y, z, w]
 * @param scale Вектор масштаба [x, y, z]
 * @param out Результат - матрица 4x4 (column-major)
 */
void buildTransformMatrix(const float translation[3], const float rotation[4], const float scale[3], float* out) {
    // Строим матрицу масштаба
    float scaleMat[16];
    memset(scaleMat, 0, 16 * sizeof(float));
    scaleMat[0] = scale[0];
    scaleMat[5] = scale[1];
    scaleMat[10] = scale[2];
    scaleMat[15] = 1.0f;
    
    // Строим матрицу поворота из quaternion
    float rotMat[16];
    quatToMatrix(rotation, rotMat);
    
    // Строим матрицу трансляции
    float transMat[16];
    memset(transMat, 0, 16 * sizeof(float));
    transMat[0] = 1.0f;
    transMat[5] = 1.0f;
    transMat[10] = 1.0f;
    transMat[15] = 1.0f;
    transMat[12] = translation[0];
    transMat[13] = translation[1];
    transMat[14] = translation[2];
    
    // Умножаем: out = Translation * Rotation * Scale
    float temp[16];
    multiplyMat4(rotMat, scaleMat, temp);
    multiplyMat4(transMat, temp, out);
}

/**
 * Строит матрицу вида (view matrix) для камеры по алгоритму "look-at"
 * Матрица вида описывает, как камера смотрит на сцену
 * 
 * Алгоритм:
 * 1. Вычисляем направление "вперед" (от камеры к цели)
 * 2. Вычисляем направление "вправо" (перпендикулярно "вперед" и "вверх")
 * 3. Вычисляем направление "вверх" (перпендикулярно "вправо" и "вперед")
 * 4. Строим матрицу из этих трех векторов и позиции камеры
 * 
 * @param eye Позиция камеры [x, y, z]
 * @param center Точка, на которую смотрит камера [x, y, z]
 * @param up Вектор "вверх" в мировых координатах [x, y, z] (обычно [0, 1, 0])
 * @param outMatrix Массив из 16 элементов для записи матрицы 4x4
 */
void buildLookAtMatrix(const float eye[3], const float center[3], const float up[3], float* outMatrix) {
    // Шаг 1: Вычисляем вектор "вперед" (forward) - направление от камеры к цели
    float f[3];
    subtractVec(center, eye, f);  // f = center - eye
    normalizeVec(f);  // Нормализуем для получения единичного вектора

    // Шаг 2: Нормализуем вектор "вверх"
    float upNormalized[3] = { up[0], up[1], up[2] };
    normalizeVec(upNormalized);

    // Шаг 3: Вычисляем вектор "вправо" (right) - перпендикулярно "вперед" и "вверх"
    // Это векторное произведение: right = forward × up
    float s[3];
    crossVec(f, upNormalized, s);
    normalizeVec(s);

    // Шаг 4: Пересчитываем вектор "вверх" для ортогональности
    // Теперь up = right × forward (гарантирует, что все три вектора перпендикулярны)
    float u[3];
    crossVec(s, f, u);

    // Шаг 5: Заполняем матрицу вида
    // Матрица хранится в формате column-major (по столбцам)
    memset(outMatrix, 0, 16 * sizeof(float));
    
    // Первый столбец: вектор "вправо" (s)
    outMatrix[0] = s[0];
    outMatrix[4] = s[1];  // Индексация по столбцам: [0][1] = индекс 4
    outMatrix[8] = s[2];

    // Второй столбец: вектор "вверх" (u)
    outMatrix[1] = u[0];
    outMatrix[5] = u[1];
    outMatrix[9] = u[2];

    // Третий столбец: вектор "назад" (-f, так как в OpenGL Z направлен к нам)
    outMatrix[2] = -f[0];
    outMatrix[6] = -f[1];
    outMatrix[10] = -f[2];

    // Четвертый столбец: позиция камеры (трансляция)
    outMatrix[12] = -dotVec(s, eye);  // Смещение по оси X
    outMatrix[13] = -dotVec(u, eye);  // Смещение по оси Y
    outMatrix[14] = dotVec(f, eye);   // Смещение по оси Z
    
    // Элемент [3][3] всегда равен 1.0 для однородных координат
    outMatrix[15] = 1.0f;
}

} // namespace

#ifndef M_PI
#define M_PI 3.14159265358979323846  // Константа π для преобразования градусов в радианы
#endif

constexpr char kLogTag[] = "GameEngine";  // Тег для логирования в Android

// ─────────────────────────────────────────────────────────────────────────────
// Конструктор и деструктор
// ─────────────────────────────────────────────────────────────────────────────

/**
 * Конструктор игрового движка
 * Инициализирует сцену и обнуляет матрицы
 */
GameEngine::GameEngine() {
    // Создаем новую игровую сцену
    scene = std::make_unique<GameScene>();
    
    // Инициализируем матрицы нулями
    memset(viewMatrix, 0, sizeof(viewMatrix));
    memset(projectionMatrix, 0, sizeof(projectionMatrix));
}

/**
 * Деструктор игрового движка
 * Освобождает все ресурсы при уничтожении объекта
 */
GameEngine::~GameEngine() {
    shutdown();
}

// ─────────────────────────────────────────────────────────────────────────────
// Инициализация и завершение работы
// ─────────────────────────────────────────────────────────────────────────────

/**
 * Инициализирует игровой движок
 * Настраивает начальные матрицы камеры и проекции
 * @return true если инициализация прошла успешно
 */
bool GameEngine::initialize() {
    // Обновляем матрицу вида с начальными параметрами камеры
    updateViewMatrix();
    
    // Устанавливаем матрицу проекции для разрешения по умолчанию (Full HD)
    updateProjectionMatrix(1920.0f, 1080.0f);
    
    return true;
}

/**
 * Завершает работу движка
 * Очищает все объекты из сцены
 */
void GameEngine::shutdown() {
    if (scene) {
        scene->clear();  // Удаляем все объекты из сцены
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Обновление игровой логики
// ─────────────────────────────────────────────────────────────────────────────

/**
 * Обновляет состояние игрового движка
 * Вызывается каждый кадр для обновления всех систем
 * @param deltaTime Время, прошедшее с предыдущего кадра (в секундах)
 */
void GameEngine::update(float deltaTime) {
    if (scene) {
        // Обновляем все объекты в сцене (позиции, повороты и т.д.)
        scene->update(deltaTime);
        
        // Обновляем анимации всех объектов (увеличиваем время анимации)
        updateAnimations(deltaTime);
        
        // Пересчитываем матрицу вида (на случай изменения параметров камеры)
        updateViewMatrix();
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Управление камерой
// ─────────────────────────────────────────────────────────────────────────────

/**
 * Устанавливает целевую точку, на которую смотрит камера
 * Камера всегда направлена на эту точку и вращается вокруг нее
 * @param x Координата X целевой точки в мировых координатах
 * @param y Координата Y целевой точки в мировых координатах
 * @param z Координата Z целевой точки в мировых координатах
 */
void GameEngine::setCameraTarget(float x, float y, float z) {
    targetX = x;
    targetY = y;
    targetZ = z;
    // Пересчитываем матрицу вида, так как изменилась целевая точка
    updateViewMatrix();
}

/**
 * Вращает камеру вокруг целевой точки по горизонтали
 * Камера движется по кругу вокруг целевой точки
 * @param deltaAngle Изменение угла поворота в градусах
 *                  Положительное значение - против часовой стрелки (влево)
 *                  Отрицательное значение - по часовой стрелке (вправо)
 */
void GameEngine::rotateCamera(float deltaAngle) {
    cameraAngle += deltaAngle;
    // Пересчитываем матрицу вида с новым углом
    updateViewMatrix();
}

/**
 * Изменяет вертикальный угол наклона камеры (pitch)
 * Контролирует, насколько высоко или низко смотрит камера
 * @param deltaPitch Изменение угла наклона в градусах
 *                  Положительное значение - камера смотрит выше
 *                  Отрицательное значение - камера смотрит ниже
 */
void GameEngine::adjustCameraPitch(float deltaPitch) {
    cameraPitch += deltaPitch;
    // Ограничиваем угол наклона разумными пределами
    // Минимум 10° - чтобы камера не смотрела слишком низко
    if (cameraPitch < 10.0f) cameraPitch = 10.0f;
    // Максимум 80° - чтобы камера не смотрела слишком высоко (почти вертикально вверх)
    if (cameraPitch > 80.0f) cameraPitch = 80.0f;
    updateViewMatrix();
}

/**
 * Изменяет расстояние от камеры до целевой точки (зум)
 * Управляет тем, насколько близко или далеко находится камера
 * @param deltaZoom Изменение зума
 *                 Положительное значение - приближение (уменьшение расстояния)
 *                 Отрицательное значение - отдаление (увеличение расстояния)
 */
void GameEngine::zoomCamera(float deltaZoom) {
    // Умножаем расстояние на коэффициент (1.0 - deltaZoom)
    // Если deltaZoom положительный, расстояние уменьшается (приближение)
    cameraDistance *= (1.0f - deltaZoom);
    
    // Ограничиваем расстояние разумными пределами
    // Минимум 5 единиц - чтобы камера не была слишком близко
    if (cameraDistance < 5.0f) cameraDistance = 5.0f;
    // Максимум 50 единиц - чтобы камера не была слишком далеко
    if (cameraDistance > 50.0f) cameraDistance = 50.0f;
    updateViewMatrix();
}

/**
 * Получает матрицу вида для передачи в шейдер OpenGL
 * Матрица вида описывает положение и ориентацию камеры в пространстве
 * @param outMatrix Массив из 16 элементов (матрица 4x4) для записи результата
 *                 Матрица хранится в формате column-major (по столбцам)
 */
void GameEngine::getViewMatrix(float* outMatrix) {
    // Копируем матрицу вида в выходной массив
    memcpy(outMatrix, viewMatrix, 16 * sizeof(float));
}

/**
 * Получает матрицу проекции для передачи в шейдер OpenGL
 * Матрица проекции описывает перспективную проекцию (как 3D преобразуется в 2D)
 * @param outMatrix Массив из 16 элементов (матрица 4x4) для записи результата
 *                 Матрица хранится в формате column-major (по столбцам)
 */
void GameEngine::getProjectionMatrix(float* outMatrix) {
    // Копируем матрицу проекции в выходной массив
    memcpy(outMatrix, projectionMatrix, 16 * sizeof(float));
}

/**
 * Устанавливает размер области просмотра (viewport)
 * Используется для пересчета матрицы проекции при изменении размера экрана
 * или повороте устройства
 * @param width Ширина области просмотра в пикселях
 * @param height Высота области просмотра в пикселях
 */
void GameEngine::setViewport(float width, float height) {
    // Проверяем валидность размеров
    if (width <= 0.0f || height <= 0.0f) {
        return;  // Невалидные размеры - игнорируем
    }
    // Пересчитываем матрицу проекции с новыми размерами
    updateProjectionMatrix(width, height);
}

// ─────────────────────────────────────────────────────────────────────────────
// Работа с объектами сцены
// ─────────────────────────────────────────────────────────────────────────────

/**
 * Возвращает количество объектов в сцене
 * Используется для итерации по всем объектам при рендеринге
 * @return Количество игровых объектов в сцене
 */
uint32_t GameEngine::getObjectCount() const {
    if (!scene) return 0;
    return static_cast<uint32_t>(scene->getObjects().size());
}

/**
 * Получает матрицу трансформации объекта (позиция, поворот, масштаб)
 * Матрица трансформации описывает, где находится объект и как он ориентирован
 * @param index Индекс объекта в массиве объектов сцены
 * @param outMatrix Массив из 16 элементов (матрица 4x4) для записи результата
 */
void GameEngine::getObjectTransform(uint32_t index, float* outMatrix) {
    // Проверяем валидность индекса
    if (!scene || index >= scene->getObjects().size()) {
        // Если индекс невалиден, возвращаем нулевую матрицу
        memset(outMatrix, 0, 16 * sizeof(float));
        return;
    }
    // Получаем матрицу трансформации из объекта
    scene->getObjects()[index]->transform.getMatrix(outMatrix);
}

/**
 * Проверяет, видим ли объект (должен ли он отрисовываться)
 * Невидимые объекты пропускаются при рендеринге для оптимизации
 * @param index Индекс объекта в массиве объектов сцены
 * @return true если объект видим и должен отрисовываться, false если скрыт
 */
bool GameEngine::isObjectVisible(uint32_t index) const {
    if (!scene || index >= scene->getObjects().size()) {
        return false;  // Невалидный индекс - объект невидим
    }
    return scene->getObjects()[index]->isVisible;
}

/**
 * Получает данные модели объекта (вершины, индексы, текстуры, анимации)
 * Используется для доступа к геометрии и другим данным модели
 * @param index Индекс объекта в массиве объектов сцены
 * @return Указатель на ModelData или nullptr если объект не найден или не имеет модели
 */
ModelData* GameEngine::getObjectModelData(uint32_t index) {
    if (!scene || index >= scene->getObjects().size()) {
        return nullptr;  // Невалидный индекс
    }
    // Возвращаем указатель на данные модели объекта
    return scene->getObjects()[index]->modelData.get();
}

/**
 * Включает или выключает отображение сетки для объекта
 * Сетка помогает визуализировать поверхность объекта (например, для мира)
 * @param index Индекс объекта в массиве объектов сцены
 * @param visible true для отображения сетки, false для скрытия
 */
void GameEngine::setObjectGridVisible(uint32_t index, bool visible) {
    if (!scene || index >= scene->getObjects().size()) {
        return;  // Невалидный индекс - игнорируем
    }
    GameObject* object = scene->getObjects()[index].get();
    if (object) {
        object->showGrid = visible;  // Устанавливаем флаг отображения сетки
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Обновление матриц камеры и проекции
// ─────────────────────────────────────────────────────────────────────────────

/**
 * Пересчитывает матрицу вида на основе текущих параметров камеры
 * 
 * Используется орбитальная камера:
 * - Камера вращается вокруг целевой точки на заданном расстоянии
 * - Угол поворота (cameraAngle) определяет горизонтальное положение
 * - Угол наклона (cameraPitch) определяет вертикальное положение
 * 
 * Алгоритм:
 * 1. Преобразуем углы из градусов в радианы
 * 2. Вычисляем горизонтальное и вертикальное расстояние от цели
 * 3. Вычисляем позицию камеры в 3D пространстве
 * 4. Строим матрицу вида с помощью функции buildLookAtMatrix
 */
void GameEngine::updateViewMatrix() {
    // Преобразуем углы из градусов в радианы (для тригонометрических функций)
    float angleRad = cameraAngle * M_PI / 180.0f;    // Горизонтальный угол поворота
    float pitchRad = cameraPitch * M_PI / 180.0f;    // Вертикальный угол наклона
    
    // Вычисляем расстояние от целевой точки до камеры в горизонтальной плоскости
    // Используем косинус угла наклона для проекции на горизонтальную плоскость
    float hDist = cameraDistance * cosf(pitchRad);
    
    // Вычисляем вертикальное смещение камеры
    // Используем синус угла наклона для вертикальной компоненты
    float vDist = cameraDistance * sinf(pitchRad);
    
    // Вычисляем позицию камеры в 3D пространстве
    // Горизонтальная позиция: вращаемся вокруг целевой точки по кругу
    float camX = targetX + hDist * sinf(angleRad);  // X = центр + радиус * sin(угол)
    float camY = targetY + vDist;                    // Y = центр + вертикальное смещение
    float camZ = targetZ + hDist * cosf(angleRad);  // Z = центр + радиус * cos(угол)

    // Подготавливаем параметры для построения матрицы вида
    float eye[3] = { camX, camY, camZ };           // Позиция камеры
    float center[3] = { targetX, targetY, targetZ }; // Точка, на которую смотрит камера
    float up[3] = { 0.0f, 1.0f, 0.0f };            // Вектор "вверх" в мировых координатах (ось Y)
    
    // Строим матрицу вида с помощью алгоритма "look-at"
    buildLookAtMatrix(eye, center, up, viewMatrix);
}

/**
 * Пересчитывает матрицу проекции на основе размера области просмотра
 * 
 * Матрица проекции описывает перспективную проекцию:
 * - Преобразует 3D координаты в 2D координаты экрана
 * - Учитывает угол обзора (FOV), соотношение сторон и расстояния ближней/дальней плоскостей
 * 
 * @param width Ширина области просмотра в пикселях
 * @param height Высота области просмотра в пикселях
 */
void GameEngine::updateProjectionMatrix(float width, float height) {
    // Вычисляем соотношение сторон (aspect ratio)
    // Важно для правильного отображения без искажений
    float ratio = width / height;
    
    // Ближняя плоскость отсечения (near plane) - объекты ближе не отрисовываются
    float near = 1.0f;
    
    // Дальняя плоскость отсечения (far plane) - объекты дальше не отрисовываются
    float far = 100.0f;
    
    // Угол обзора (Field of View) в радианах
    // 45 градусов - стандартный угол обзора для игр
    float fov = 45.0f * M_PI / 180.0f;
    
    // Коэффициент перспективной проекции
    // f = 1 / tan(fov/2) - используется для масштабирования по оси Z
    float f = 1.0f / tanf(fov / 2.0f);
    
    // Инициализируем матрицу проекции нулями
    memset(projectionMatrix, 0, 16 * sizeof(float));
    
    // Заполняем матрицу проекции (формат column-major)
    // Элемент [0][0]: масштаб по оси X с учетом соотношения сторон
    projectionMatrix[0] = f / ratio;
    
    // Элемент [1][1]: масштаб по оси Y
    projectionMatrix[5] = f;
    
    // Элемент [2][2]: масштаб по оси Z для перспективы
    // Используется для преобразования Z координаты в диапазон [-1, 1]
    projectionMatrix[10] = (far + near) / (near - far);
    
    // Элемент [2][3]: флаг перспективной проекции (всегда -1 для перспективы)
    projectionMatrix[11] = -1.0f;
    
    // Элемент [2][3]: смещение для правильного масштабирования Z
    // Используется для корректного отображения глубины
    projectionMatrix[14] = (2.0f * far * near) / (near - far);
    
    // Элемент [3][3] остается 0 (не используется в перспективной проекции)
}

/**
 * Обновляет анимации всех объектов в сцене
 * 
 * Увеличивает время анимации для каждого объекта на deltaTime
 * Когда анимация достигает конца, она зацикливается (начинается сначала)
 * 
 * Алгоритм:
 * 1. Проходим по всем объектам в сцене
 * 2. Для каждого объекта с активной анимацией увеличиваем currentAnimationTime
 * 3. Если время вышло за пределы анимации, зацикливаем её
 * 
 * @param deltaTime Время, прошедшее с предыдущего кадра (в секундах)
 *                  Используется для frame-rate независимого проигрывания анимаций
 */
void GameEngine::updateAnimations(float deltaTime) {
    // Проверяем, что сцена существует
    if (!scene) {
        __android_log_print(ANDROID_LOG_WARN, kLogTag, "[MediaRiseLog] No scene found in updateAnimations");
        return;
    }

    // Получаем список объектов для отладки
    const auto& objects = scene->getObjects();
    size_t objectCount = objects.size();
    
    // Счетчики для статистики (логируем только один раз в секунду)
    static int frameCount = 0;
    frameCount++;
    bool shouldLog = (frameCount % 60 == 0); // Логируем раз в секунду при 60 FPS

    // Проходим по всем объектам в сцене
    int animatedCount = 0;
    for (size_t i = 0; i < objectCount; ++i) {
        const auto& object = objects[i];
        
        // Пропускаем объекты без модели или с невалидным указателем
        if (!object || !object->modelData) {
            continue;
        }

        // Получаем данные модели объекта
        ModelData* modelData = object->modelData.get();
        
        // Пропускаем объекты без активной анимации
        // Если currentAnimationName пустая, анимация не проигрывается
        if (!modelData || modelData->currentAnimationName.empty()) {
            continue; // Это нормально для статических объектов (например, мир)
        }
        
        animatedCount++;

        // Вычисляем длительность анимации (время от начала до конца)
        float span = modelData->currentAnimationEnd - modelData->currentAnimationStart;
        
        // Проверяем валидность диапазона анимации
        if (span <= 0.0f) {
            // Если диапазон невалиден, сбрасываем время на начало
            __android_log_print(ANDROID_LOG_WARN, kLogTag, "[MediaRiseLog] Object %zu: invalid animation span (start=%.3f, end=%.3f)", 
                               i, modelData->currentAnimationStart, modelData->currentAnimationEnd);
            modelData->currentAnimationTime = modelData->currentAnimationStart;
            continue;
        }

        // Увеличиваем текущее время анимации на время, прошедшее с предыдущего кадра
        modelData->currentAnimationTime += deltaTime;
        
        // Проверяем, не вышло ли время за пределы анимации
        if (modelData->currentAnimationTime > modelData->currentAnimationEnd) {
            // Вычисляем, насколько мы вышли за пределы (overshoot)
            float overshoot = modelData->currentAnimationTime - modelData->currentAnimationStart;
            
            // Зацикливаем анимацию: используем остаток от деления для возврата в начало
            // std::fmod возвращает остаток от деления, что позволяет зациклить анимацию
            modelData->currentAnimationTime = modelData->currentAnimationStart + std::fmod(overshoot, span);
            
            // Логируем зацикливание анимации только при необходимости (раз в секунду)
            if (shouldLog) {
                __android_log_print(ANDROID_LOG_DEBUG, kLogTag, "[MediaRiseLog] Looped animation '%s' for object %zu", 
                                   modelData->currentAnimationName.c_str(), i);
            }
        }
    }
    
    // Логируем статистику раз в секунду
    if (shouldLog && animatedCount > 0) {
        __android_log_print(ANDROID_LOG_DEBUG, kLogTag, "[MediaRiseLog] updateAnimations: %d/%zu objects animated", 
                           animatedCount, objectCount);
    }
}

/**
 * Вычисляет матрицы костей для скелетной анимации
 * 
 * Вычисляет финальные матрицы трансформации костей на основе:
 * - Текущего времени анимации
 * - Ключевых кадров анимации (если они загружены)
 * - Иерархии костей
 * - Обратных матриц привязки
 * 
 * Алгоритм:
 * 1. Для каждой кости находим ключевые кадры до и после currentAnimationTime
 * 2. Интерполируем (lerp/slerp) между кадрами для получения текущих значений
 * 3. Строим матрицу трансформации из translation, rotation, scale
 * 4. Применяем иерархию (умножаем на матрицу родителя)
 * 5. Умножаем на inverseBindMatrix для получения финальной матрицы
 * 
 * @param modelData Данные модели с анимацией
 * @param boneMatrices Выходной массив матриц костей (278 костей * 16 float, формат column-major)
 * @param maxBones Максимальное количество костей (обычно 278)
 */
void GameEngine::computeBoneMatrices(ModelData* modelData, float* boneMatrices, int maxBones) {
    if (!modelData || !boneMatrices || maxBones <= 0) {
        return;
    }
    
    // Инициализируем все матрицы единичными (на случай, если нет анимации)
    // ВАЖНО: Если анимация есть, эти матрицы будут перезаписаны вычисленными значениями
    for (int i = 0; i < maxBones; ++i) {
        for (int j = 0; j < 16; ++j) {
            boneMatrices[i * 16 + j] = (j == 0 || j == 5 || j == 10 || j == 15) ? 1.0f : 0.0f;
        }
    }
    
    // Проверяем, есть ли данные для скелетной анимации
    if (modelData->bones.empty() || modelData->inverseBindMatrices.empty()) {
        // Логируем только раз в секунду, чтобы не засорять логи
        static int logCounter = 0;
        if (logCounter++ % 60 == 0) {
            __android_log_print(ANDROID_LOG_WARN, kLogTag, 
                              "[MediaRiseLog] computeBoneMatrices: no skeleton data (bones=%zu, inverseBindMatrices=%zu, jointIndices=%zu, jointWeights=%zu)",
                              modelData->bones.size(), 
                              modelData->inverseBindMatrices.size(),
                              modelData->jointIndices.size(),
                              modelData->jointWeights.size());
        }
        return; // Нет данных о костях - используем единичные матрицы
    }
    
    // Логируем информацию о вычислении матриц (раз в секунду)
    static int computeLogCounter = 0;
    bool shouldLog = (computeLogCounter++ % 60 == 0);
    
    // Определяем количество каналов для текущей анимации
    size_t currentAnimChannelsCount = 0;
    auto channelsIt = modelData->animationChannels.find(modelData->currentAnimationName);
    if (channelsIt != modelData->animationChannels.end()) {
        currentAnimChannelsCount = channelsIt->second.size();
    }
    
    if (shouldLog) {
        __android_log_print(ANDROID_LOG_DEBUG, kLogTag, 
                          "[MediaRiseLog] computeBoneMatrices: anim='%s', time=%.3f, bones=%zu, channels=%zu",
                          modelData->currentAnimationName.c_str(),
                          modelData->currentAnimationTime,
                          modelData->bones.size(),
                          currentAnimChannelsCount);
    }
    
    const int boneCount = static_cast<int>(modelData->bones.size());
    const int actualBoneCount = (boneCount < maxBones) ? boneCount : maxBones;
    
    // Получаем текущее время анимации (нормализованное в диапазоне анимации)
    float animTime = modelData->currentAnimationTime;
    float animStart = modelData->currentAnimationStart;
    float animEnd = modelData->currentAnimationEnd;
    
    // Нормализуем время в диапазоне [0, animEnd - animStart]
    // Если анимация зациклена, используем остаток от деления
    float animSpan = animEnd - animStart;
    float normalizedTime = animTime - animStart;
    if (animSpan > 0.0f) {
        // Зацикливаем время, если оно вышло за пределы
        if (normalizedTime < 0.0f) {
            normalizedTime = 0.0f;
        } else if (normalizedTime >= animSpan) {
            normalizedTime = std::fmod(normalizedTime, animSpan);
        }
    } else {
        normalizedTime = 0.0f;
    }
    
    // Локальные матрицы трансформации для каждой кости (без учета иерархии)
    std::vector<float> localTransforms(boneCount * 16);
    
    // Инициализируем локальные матрицы единичными
    for (int i = 0; i < boneCount; ++i) {
        for (int j = 0; j < 16; ++j) {
            localTransforms[i * 16 + j] = (j == 0 || j == 5 || j == 10 || j == 15) ? 1.0f : 0.0f;
        }
    }
    
    // ─────────────────────────────────────────────────────────────────────────────
    // Интерполяция ключевых кадров анимации (если они загружены)
    // ─────────────────────────────────────────────────────────────────────────────
    
    // Ищем каналы для текущей анимации
    if (shouldLog) {
        __android_log_print(ANDROID_LOG_DEBUG, kLogTag, 
                          "[MediaRiseLog] computeBoneMatrices: Looking for anim '%s', total animations in map: %d",
                          modelData->currentAnimationName.c_str(), 
                          static_cast<int>(modelData->animationChannels.size()));
        for (const auto& pair : modelData->animationChannels) {
            __android_log_print(ANDROID_LOG_DEBUG, kLogTag, 
                              "[MediaRiseLog] computeBoneMatrices: Available anim: '%s' with %d channels",
                              pair.first.c_str(), static_cast<int>(pair.second.size()));
        }
    }
    
    auto animChannelsIt = modelData->animationChannels.find(modelData->currentAnimationName);
    
    // ВАЖНО: Логируем каждый раз, если каналы не найдены (не только раз в секунду)
    if (animChannelsIt == modelData->animationChannels.end() || animChannelsIt->second.empty()) {
        static int noChannelsLogCounter = 0;
        if (noChannelsLogCounter++ % 60 == 0) {
            __android_log_print(ANDROID_LOG_WARN, kLogTag, 
                              "[MediaRiseLog] computeBoneMatrices: No channels found for anim '%s' (map has %d animations)",
                              modelData->currentAnimationName.c_str(), 
                              static_cast<int>(modelData->animationChannels.size()));
        }
    }
    
    if (animChannelsIt != modelData->animationChannels.end() && !animChannelsIt->second.empty()) {
        const auto& channels = animChannelsIt->second;
        
        if (shouldLog) {
            __android_log_print(ANDROID_LOG_DEBUG, kLogTag, 
                              "[MediaRiseLog] computeBoneMatrices: Found %d channels for anim '%s'",
                              static_cast<int>(channels.size()), modelData->currentAnimationName.c_str());
        }
        
        // Группируем каналы по индексу кости
        std::unordered_map<int, std::vector<const ModelData::AnimationChannel*>> channelsByBone;
        for (const auto& channel : channels) {
            if (channel.boneIndex >= 0 && channel.boneIndex < boneCount) {
                channelsByBone[channel.boneIndex].push_back(&channel);
            } else if (shouldLog && channel.boneIndex >= 0) {
                __android_log_print(ANDROID_LOG_WARN, kLogTag, 
                                  "[MediaRiseLog] computeBoneMatrices: Channel has invalid boneIndex=%d (boneCount=%d)",
                                  channel.boneIndex, boneCount);
            }
        }
        
        if (shouldLog) {
            __android_log_print(ANDROID_LOG_DEBUG, kLogTag, 
                              "[MediaRiseLog] computeBoneMatrices: Grouped into %d bones with channels",
                              static_cast<int>(channelsByBone.size()));
        }
        
        // Для каждой кости вычисляем трансформацию
        // ВАЖНО: Обрабатываем ВСЕ кости с каналами, даже если их индекс >= maxBones,
        // потому что они могут быть родителями костей с индексами < maxBones и нужны для иерархии
        int processedBones = 0;
        int bonesWithNonIdentityTransform = 0;
        
        for (const auto& boneChannels : channelsByBone) {
            int boneIndex = boneChannels.first;
            // Проверяем только границы массива костей, но НЕ ограничиваем actualBoneCount
            // (actualBoneCount используется только для ограничения выходного массива)
            if (boneIndex < 0 || boneIndex >= boneCount) continue;
            
            float translation[3] = {0.0f, 0.0f, 0.0f};
            float rotation[4] = {0.0f, 0.0f, 0.0f, 1.0f}; // Единичный quaternion
            float scale[3] = {1.0f, 1.0f, 1.0f};
            
            // Обрабатываем каждый канал для этой кости
            for (const auto* channelPtr : boneChannels.second) {
                const auto& channel = *channelPtr;
                
                if (channel.keyframes.empty()) continue;
                
                // Находим ключевые кадры до и после normalizedTime
                int keyframeIndex = 0;
                
                // Если normalizedTime выходит за пределы, используем первый или последний кадр
                if (normalizedTime <= channel.keyframes[0].time) {
                    keyframeIndex = 0;
                } else if (normalizedTime >= channel.keyframes.back().time) {
                    keyframeIndex = static_cast<int>(channel.keyframes.size() - 1);
                } else {
                    // Ищем пару ключевых кадров, между которыми находится normalizedTime
                    for (size_t i = 0; i < channel.keyframes.size() - 1; ++i) {
                        if (channel.keyframes[i].time <= normalizedTime && 
                            channel.keyframes[i + 1].time >= normalizedTime) {
                            keyframeIndex = static_cast<int>(i);
                            break;
                        }
                    }
                }
                
                const auto& keyframe1 = channel.keyframes[keyframeIndex];
                const auto& keyframe2 = (keyframeIndex + 1 < static_cast<int>(channel.keyframes.size())) 
                    ? channel.keyframes[keyframeIndex + 1] 
                    : keyframe1;
                
                // Вычисляем параметр интерполяции
                float t = 0.0f;
                if (keyframe2.time > keyframe1.time) {
                    t = (normalizedTime - keyframe1.time) / (keyframe2.time - keyframe1.time);
                    if (t < 0.0f) t = 0.0f;
                    if (t > 1.0f) t = 1.0f;
                }
                
                // Интерполируем значения в зависимости от типа трансформации
                switch (channel.path) {
                    case ModelData::AnimationPath::TRANSLATION:
                    case ModelData::AnimationPath::SCALE: {
                        // Линейная интерполяция для translation и scale
                        float val1[3] = {keyframe1.values[0], keyframe1.values[1], keyframe1.values[2]};
                        float val2[3] = {keyframe2.values[0], keyframe2.values[1], keyframe2.values[2]};
                        float interp[3];
                        lerpVec3(val1, val2, t, interp);
                        
                        if (channel.path == ModelData::AnimationPath::TRANSLATION) {
                            translation[0] = interp[0];
                            translation[1] = interp[1];
                            translation[2] = interp[2];
                        } else {
                            scale[0] = interp[0];
                            scale[1] = interp[1];
                            scale[2] = interp[2];
                        }
                        break;
                    }
                    case ModelData::AnimationPath::ROTATION: {
                        // Сферическая интерполяция для rotation (quaternion)
                        float quat1[4] = {keyframe1.values[0], keyframe1.values[1], 
                                         keyframe1.values[2], keyframe1.values[3]};
                        float quat2[4] = {keyframe2.values[0], keyframe2.values[1], 
                                         keyframe2.values[2], keyframe2.values[3]};
                        slerpQuat(quat1, quat2, t, rotation);
                        break;
                    }
                }
            }
            
            // Строим матрицу трансформации из translation, rotation, scale
            buildTransformMatrix(translation, rotation, scale, &localTransforms[boneIndex * 16]);
            
            processedBones++;
            
            // Проверяем, не является ли матрица единичной
            bool isIdentity = true;
            for (int i = 0; i < 16; ++i) {
                float expected = (i % 5 == 0) ? 1.0f : 0.0f; // Единичная матрица: 1 на диагонали, 0 в остальных
                if (std::abs(localTransforms[boneIndex * 16 + i] - expected) > 0.001f) {
                    isIdentity = false;
                    break;
                }
            }
            if (!isIdentity) {
                bonesWithNonIdentityTransform++;
            }
        }
        
        if (shouldLog) {
            // Подсчитываем, сколько костей с каналами имеют индекс < maxBones (будут переданы в шейдер)
            int bonesForShader = 0;
            for (const auto& boneChannels : channelsByBone) {
                int boneIndex = boneChannels.first;
                if (boneIndex >= 0 && boneIndex < actualBoneCount) {
                    bonesForShader++;
                }
            }
            __android_log_print(ANDROID_LOG_DEBUG, kLogTag, 
                              "[MediaRiseLog] computeBoneMatrices: Processed %d bones (total with channels), %d with non-identity transforms, %d will be sent to shader (index < %d)",
                              processedBones, bonesWithNonIdentityTransform, bonesForShader, actualBoneCount);
        }
    }
    
    // ─────────────────────────────────────────────────────────────────────────────
    // Применение иерархии костей и вычисление финальных матриц
    // ─────────────────────────────────────────────────────────────────────────────
    
    // Вычисляем финальные матрицы с учетом иерархии
    // Используем итеративный подход: сначала вычисляем матрицы для корневых костей,
    // затем для их детей и так далее
    std::vector<float> globalTransforms(boneCount * 16);
    std::vector<bool> computed(boneCount, false);
    
    // Инициализируем глобальные матрицы единичными
    for (int i = 0; i < boneCount; ++i) {
        for (int j = 0; j < 16; ++j) {
            globalTransforms[i * 16 + j] = (j == 0 || j == 5 || j == 10 || j == 15) ? 1.0f : 0.0f;
        }
    }
    
    // Вспомогательная функция для рекурсивного вычисления глобальной матрицы кости
    auto computeGlobalTransform = [&](int boneIndex, auto& self) -> void {
        if (boneIndex < 0 || boneIndex >= boneCount || computed[boneIndex]) {
            return;
        }
        
        // Если есть родитель, сначала вычисляем его матрицу
        int parentIndex = modelData->bones[boneIndex].parentIndex;
        if (parentIndex >= 0 && parentIndex < boneCount && !computed[parentIndex]) {
            self(parentIndex, self);
        }
        
        // Копируем локальную матрицу
        float* globalMatrix = &globalTransforms[boneIndex * 16];
        for (int j = 0; j < 16; ++j) {
            globalMatrix[j] = localTransforms[boneIndex * 16 + j];
        }
        
        // Если есть родитель, умножаем на его глобальную матрицу
        // ВАЖНО: Правильный порядок для иерархии костей: globalTransform = parentGlobalTransform * localTransform
        // То есть сначала применяется родительская трансформация, затем локальная
        if (parentIndex >= 0 && parentIndex < boneCount) {
            float temp[16];
            multiplyMat4(&globalTransforms[parentIndex * 16], globalMatrix, temp);
            for (int j = 0; j < 16; ++j) {
                globalMatrix[j] = temp[j];
            }
        }
        
        computed[boneIndex] = true;
    };
    
    // Вычисляем глобальные матрицы для ВСЕХ костей (не только первых maxBones),
    // потому что кости с индексами >= maxBones могут быть родителями костей с индексами < maxBones
    // и их матрицы нужны для правильной иерархии
    for (int i = 0; i < boneCount; ++i) {
        computeGlobalTransform(i, computeGlobalTransform);
    }
    
    // Применяем обратные матрицы привязки и копируем в выходной массив
    // ВАЖНО: Копируем только первые maxBones матриц в выходной массив (для шейдера),
    // но глобальные матрицы вычислены для всех костей (для правильной иерархии)
    for (int i = 0; i < actualBoneCount; ++i) {
        float finalMatrix[16];
        
        // Копируем глобальную матрицу
        for (int j = 0; j < 16; ++j) {
            finalMatrix[j] = globalTransforms[i * 16 + j];
        }
        
        // Применяем обратную матрицу привязки: finalMatrix = globalTransform * inverseBindMatrix
        // ВАЖНО: Формула для bone matrix: boneMatrix = globalTransform * inverseBindMatrix
        // Это преобразует вершину из пространства привязки (bind space) в пространство анимации
        if (i * 16 + 15 < static_cast<int>(modelData->inverseBindMatrices.size())) {
            const float* inverseBind = &modelData->inverseBindMatrices[i * 16];
            float temp[16];
            // Правильный порядок: globalTransform * inverseBindMatrix
            multiplyMat4(finalMatrix, inverseBind, temp);
            for (int j = 0; j < 16; ++j) {
                finalMatrix[j] = temp[j];
            }
        } else if (shouldLog && i == 0) {
            // Логируем только для первой кости, если нет inverse bind matrix
            __android_log_print(ANDROID_LOG_WARN, kLogTag,
                              "[MediaRiseLog] computeBoneMatrices: No inverseBindMatrix for bone %d (size=%zu)",
                              i, modelData->inverseBindMatrices.size());
        }
        
        // Копируем финальную матрицу в выходной массив
        for (int j = 0; j < 16; ++j) {
            boneMatrices[i * 16 + j] = finalMatrix[j];
        }
    }
    
    // Логируем результат (раз в секунду)
    if (shouldLog && actualBoneCount > 0) {
        // Проверяем, что матрицы не все единичные (хотя бы одна должна отличаться)
        bool allIdentity = true;
        for (int i = 0; i < actualBoneCount && allIdentity; ++i) {
            for (int j = 0; j < 16; ++j) {
                float expected = (j == 0 || j == 5 || j == 10 || j == 15) ? 1.0f : 0.0f;
                if (std::abs(boneMatrices[i * 16 + j] - expected) > 0.001f) {
                    allIdentity = false;
                    break;
                }
            }
        }
        
        __android_log_print(ANDROID_LOG_DEBUG, kLogTag, 
                          "[MediaRiseLog] computeBoneMatrices: computed %d/%d bones, allIdentity=%d",
                          actualBoneCount, boneCount, allIdentity ? 1 : 0);
    }
}
