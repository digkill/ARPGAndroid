package org.mediarise.arpg.framework.engine

import android.util.Log
import java.nio.FloatBuffer
import java.nio.IntBuffer
import org.mediarise.arpg.framework.assets.AssetManager

/**
 * Kotlin обертка для C++ игрового движка
 * 
 * Этот класс является мостом между Kotlin/Java кодом и нативным C++ игровым движком.
 * Вся игровая логика, физика, рендеринг и управление объектами находятся в C++ коде
 * для максимальной производительности.
 * 
 * Основные возможности:
 * - Управление игровой сценой (создание, обновление объектов)
 * - Управление камерой (позиция, поворот, зум)
 * - Работа с 3D моделями (загрузка, анимации, текстуры)
 * - Получение данных для рендеринга (матрицы, геометрия)
 * 
 * Все методы вызывают соответствующие нативные функции через JNI (Java Native Interface).
 */
class GameEngine {
    companion object {
        /**
         * Тег для логирования в Android Logcat
         */
        private const val TAG = "GameEngine"
        
        /**
         * Инициализация нативной библиотеки
         * 
         * Загружает нативную библиотеку "game_engine" при первом обращении к классу.
         * Библиотека должна быть скомпилирована и включена в APK.
         */
        init {
            System.loadLibrary("game_engine")
        }
    }
    
    /**
     * Указатель на нативный объект GameEngine в C++ коде
     * 
     * Хранится как 64-битное число (Long), которое представляет адрес памяти
     * нативного объекта. Используется для всех вызовов нативных функций.
     * Значение 0 означает, что движок не инициализирован или был уничтожен.
     */
    private var nativeHandle: Long = 0
    
    /**
     * Инициализация игрового движка
     * 
     * Создает нативный объект GameEngine в C++ коде и сохраняет его указатель.
     * Вызывается автоматически при создании экземпляра класса.
     */
    init {
        nativeHandle = nativeCreate()
        if (nativeHandle == 0L) {
            Log.e(TAG, "Failed to create native game engine")
        } else {
            Log.d(TAG, "Game engine created: $nativeHandle")
        }
    }
    
    /**
     * Уничтожает игровой движок и освобождает все ресурсы
     * 
     * Вызывает нативную функцию для очистки всех объектов сцены,
     * освобождения памяти и других ресурсов. Должен вызываться
     * перед уничтожением объекта для предотвращения утечек памяти.
     */
    fun destroy() {
        if (nativeHandle != 0L) {
            nativeDestroy(nativeHandle)
            nativeHandle = 0L
        }
    }
    
    /**
     * Обновляет состояние игрового движка
     * 
     * Вызывается каждый кадр для обновления игровой логики:
     * - Обновление позиций и поворотов объектов
     * - Обновление анимаций
     * - Пересчет матриц камеры
     * 
     * @param deltaTime Время, прошедшее с предыдущего кадра (в секундах)
     *                  Используется для frame-rate независимых вычислений
     */
    fun update(deltaTime: Float) {
        if (nativeHandle != 0L) {
            nativeUpdate(nativeHandle, deltaTime)
        }
    }
    
    // ─────────────────────────────────────────────────────────────────────────────
    // Управление камерой
    // ─────────────────────────────────────────────────────────────────────────────
    
    /**
     * Устанавливает целевую точку, на которую смотрит камера
     * 
     * Камера всегда направлена на эту точку и вращается вокруг нее.
     * Используется для следования камеры за героем или другими объектами.
     * 
     * @param x Координата X целевой точки в мировых координатах
     * @param y Координата Y целевой точки в мировых координатах
     * @param z Координата Z целевой точки в мировых координатах
     */
    fun setCameraTarget(x: Float, y: Float, z: Float) {
        nativeSetCameraTarget(nativeHandle, x, y, z)
    }
    
    /**
     * Вращает камеру вокруг целевой точки по горизонтали
     * 
     * Камера движется по кругу вокруг целевой точки.
     * Используется для обзора сцены с разных сторон.
     * 
     * @param deltaAngle Изменение угла поворота в градусах
     *                  Положительное значение - против часовой стрелки (влево)
     *                  Отрицательное значение - по часовой стрелке (вправо)
     */
    fun rotateCamera(deltaAngle: Float) {
        nativeRotateCamera(nativeHandle, deltaAngle)
    }
    
    /**
     * Изменяет вертикальный угол наклона камеры (pitch)
     * 
     * Контролирует, насколько высоко или низко смотрит камера.
     * Используется для изменения угла обзора сверху/снизу.
     * 
     * @param deltaPitch Изменение угла наклона в градусах
     *                  Положительное значение - камера смотрит выше
     *                  Отрицательное значение - камера смотрит ниже
     */
    fun adjustCameraPitch(deltaPitch: Float) {
        nativeAdjustCameraPitch(nativeHandle, deltaPitch)
    }
    
    /**
     * Изменяет расстояние от камеры до целевой точки (зум)
     * 
     * Управляет тем, насколько близко или далеко находится камера.
     * Используется для приближения/отдаления обзора.
     * 
     * @param deltaZoom Изменение зума
     *                 Положительное значение - приближение (уменьшение расстояния)
     *                 Отрицательное значение - отдаление (увеличение расстояния)
     */
    fun zoomCamera(deltaZoom: Float) {
        nativeZoomCamera(nativeHandle, deltaZoom)
    }
    
    /**
     * Получает матрицу вида (view matrix) для передачи в шейдер
     * 
     * Матрица вида описывает положение и ориентацию камеры в пространстве.
     * Используется в шейдерах OpenGL для преобразования координат из мировых
     * в пространство камеры.
     * 
     * @return Массив из 16 элементов (матрица 4x4) в формате column-major
     */
    fun getViewMatrix(): FloatArray {
        val matrix = FloatArray(16)
        nativeGetViewMatrix(nativeHandle, matrix)
        return matrix
    }
    
    /**
     * Получает матрицу проекции (projection matrix) для передачи в шейдер
     * 
     * Матрица проекции описывает перспективную проекцию (как 3D преобразуется в 2D).
     * Используется в шейдерах OpenGL для преобразования координат из пространства
     * камеры в экранные координаты.
     * 
     * @return Массив из 16 элементов (матрица 4x4) в формате column-major
     */
    fun getProjectionMatrix(): FloatArray {
        val matrix = FloatArray(16)
        nativeGetProjectionMatrix(nativeHandle, matrix)
        return matrix
    }
    
    // ─────────────────────────────────────────────────────────────────────────────
    // Работа с объектами сцены
    // ─────────────────────────────────────────────────────────────────────────────
    
    /**
     * Возвращает количество объектов в сцене
     * 
     * Используется для итерации по всем объектам при рендеринге или отладке.
     * 
     * @return Количество игровых объектов в сцене
     */
    fun getObjectCount(): Int {
        return nativeGetObjectCount(nativeHandle).toInt()
    }
    
    /**
     * Получает матрицу трансформации объекта (позиция, поворот, масштаб)
     * 
     * Матрица трансформации описывает, где находится объект и как он ориентирован.
     * Используется для передачи в шейдеры OpenGL при рендеринге.
     * 
     * @param index Индекс объекта в массиве объектов сцены (начинается с 0)
     * @return Массив из 16 элементов (матрица 4x4) в формате column-major
     */
    fun getObjectTransform(index: Int): FloatArray {
        val matrix = FloatArray(16)
        nativeGetObjectTransform(nativeHandle, index, matrix)
        return matrix
    }
    
    /**
     * Проверяет, видим ли объект (должен ли он отрисовываться)
     * 
     * Невидимые объекты пропускаются при рендеринге для оптимизации.
     * 
     * @param index Индекс объекта в массиве объектов сцены
     * @return true если объект видим и должен отрисовываться, false если скрыт
     */
    fun isObjectVisible(index: Int): Boolean {
        return nativeIsObjectVisible(nativeHandle, index)
    }
    
    /**
     * Создает новый игровой объект и добавляет его в сцену
     * 
     * Создает объект с заданным именем и добавляет его в сцену.
     * Возвращает указатель на объект для последующего управления им.
     * 
     * @param name Имя объекта (используется для идентификации и логирования)
     * @return Указатель на созданный объект, преобразованный в Long
     *         Возвращает 0 если создание не удалось
     */
    fun createGameObject(name: String): Long {
        return nativeCreateGameObject(nativeHandle, name)
    }
    
    /**
     * Устанавливает данные модели для объекта
     * 
     * Загружает геометрию модели (вершины, индексы) и данные скелетной анимации
     * в объект. Это основная функция для привязки 3D моделей к игровым объектам.
     * 
     * @param objectHandle Указатель на GameObject, полученный из createGameObject()
     * @param vertices Массив вершин модели [x, y, z, u, v, ...] или [x, y, z, ...]
     * @param vertexCount Количество вершин в модели
     * @param vertexStride Количество float на одну вершину (3 или 5)
     * @param jointIndices Индексы костей для вершин (для скелетной анимации, опционально)
     * @param jointWeights Веса костей для вершин (для скелетной анимации, опционально)
     * @param inverseBindMatrices Обратные матрицы привязки костей (опционально)
     * @param boneNames Массив имен костей (опционально)
     * @param indices Массив индексов вершин для построения треугольников (опционально)
     * @param indexCount Количество индексов
     */
    fun setObjectModelData(
        objectHandle: Long,
        vertices: FloatArray,
        vertexCount: Int,
        vertexStride: Int,
        jointIndices: ShortArray? = null,
        jointWeights: FloatArray? = null,
        inverseBindMatrices: FloatArray? = null,
        boneNames: Array<String>? = null,
        indices: IntArray?,
        indexCount: Int
    ) {
        nativeSetObjectModelData(
            nativeHandle,
            objectHandle,
            vertices,
            vertexCount,
            vertexStride,
            jointIndices,
            jointWeights,
            inverseBindMatrices,
            boneNames,
            indices,
            indexCount
        )
    }
    
    /**
     * Устанавливает позицию объекта в мировых координатах
     * 
     * @param objectHandle Указатель на GameObject
     * @param x Координата X позиции объекта
     * @param y Координата Y позиции объекта
     * @param z Координата Z позиции объекта
     */
    fun setObjectPosition(objectHandle: Long, x: Float, y: Float, z: Float) {
        nativeSetObjectPosition(nativeHandle, objectHandle, x, y, z)
    }
    
    /**
     * Устанавливает поворот объекта (углы Эйлера в градусах)
     * 
     * @param objectHandle Указатель на GameObject
     * @param x Угол поворота вокруг оси X в градусах
     * @param y Угол поворота вокруг оси Y в градусах (основной для горизонтального поворота)
     * @param z Угол поворота вокруг оси Z в градусах
     */
    fun setObjectRotation(objectHandle: Long, x: Float, y: Float, z: Float) {
        nativeSetObjectRotation(nativeHandle, objectHandle, x, y, z)
    }
    
    /**
     * Устанавливает равномерный масштаб объекта по всем осям
     * 
     * @param objectHandle Указатель на GameObject
     * @param scale Масштаб (1.0 = нормальный размер, 2.0 = в 2 раза больше)
     */
    fun setObjectScale(objectHandle: Long, scale: Float) {
        nativeSetObjectScale(nativeHandle, objectHandle, scale)
    }
    
    /**
     * Устанавливает видимость объекта
     * 
     * Невидимые объекты не отрисовываются, что используется для оптимизации.
     * 
     * @param objectHandle Указатель на GameObject
     * @param visible true для отображения объекта, false для скрытия
     */
    fun setObjectVisible(objectHandle: Long, visible: Boolean) {
        nativeSetObjectVisible(nativeHandle, objectHandle, visible)
    }

    /**
     * Устанавливает список клипов анимации для объекта
     * 
     * Загружает все доступные анимации модели (например, "Idle", "Walk", "Run").
     * После этого можно переключаться между анимациями с помощью setObjectAnimationClip().
     * 
     * @param objectHandle Указатель на GameObject
     * @param animationClips Список клипов анимации с именами и временными диапазонами
     */
    fun setObjectAnimationClips(objectHandle: Long, animationClips: List<AssetManager.AnimationClip>) {
        if (animationClips.isEmpty()) return
        
        // Преобразуем список клипов в массивы для передачи в нативный код
        val names = animationClips.map { it.name }.toTypedArray()
        val starts = FloatArray(animationClips.size) { animationClips[it].start }
        val ends = FloatArray(animationClips.size) { animationClips[it].end }
        
        nativeSetObjectAnimationClips(nativeHandle, objectHandle, names, starts, ends)
    }

    /**
     * Устанавливает текущий клип анимации для объекта
     * 
     * Переключает анимацию объекта на указанный клип (например, "Idle", "Walk", "Run").
     * Анимация будет проигрываться в цикле до следующего переключения.
     * 
     * @param objectHandle Указатель на GameObject
     * @param clipName Имя клипа анимации (должен быть установлен через setObjectAnimationClips())
     */
    fun setObjectAnimationClip(objectHandle: Long, clipName: String) {
        nativeSetObjectAnimationClip(nativeHandle, objectHandle, clipName)
    }
    
    /**
     * Устанавливает каналы анимации (ключевые кадры) для объекта
     * 
     * Передает ключевые кадры анимации для указанной анимации в движок.
     * Каналы содержат ключевые кадры для трансформаций костей (translation, rotation, scale).
     * 
     * @param objectHandle Указатель на GameObject
     * @param animationName Имя анимации (например, "metarig|idol")
     * @param channels Список каналов анимации для этой анимации
     */
    fun setObjectAnimationChannels(
        objectHandle: Long,
        animationName: String,
        channels: List<AssetManager.AnimationChannel>
    ) {
        if (channels.isEmpty()) return
        
        // Преобразуем каналы в уплощенные массивы для передачи в C++
        val channelCount = channels.size
        val boneIndices = IntArray(channelCount)
        val pathTypes = IntArray(channelCount) // 0=TRANSLATION, 1=ROTATION, 2=SCALE
        val keyframeCounts = IntArray(channelCount)
        
        // Подсчитываем общее количество ключевых кадров
        var totalKeyframes = 0
        channels.forEachIndexed { i, channel ->
            boneIndices[i] = channel.boneIndex
            pathTypes[i] = when (channel.path) {
                AssetManager.AnimationPath.TRANSLATION -> 0
                AssetManager.AnimationPath.ROTATION -> 1
                AssetManager.AnimationPath.SCALE -> 2
            }
            keyframeCounts[i] = channel.keyframes.size
            totalKeyframes += channel.keyframes.size
        }
        
        // Создаем уплощенные массивы для времен и значений
        val times = FloatArray(totalKeyframes)
        val values = FloatArray(totalKeyframes * 4) // По 4 float на кадр
        
        var timeIndex = 0
        var valueIndex = 0
        channels.forEach { channel ->
            channel.keyframes.forEach { keyframe ->
                times[timeIndex++] = keyframe.time
                // Копируем значения (всегда 4 float)
                for (j in 0 until 4) {
                    values[valueIndex++] = keyframe.values.getOrElse(j) { 0.0f }
                }
            }
        }
        
        nativeSetObjectAnimationChannels(
            nativeHandle,
            objectHandle,
            animationName,
            boneIndices,
            pathTypes,
            keyframeCounts,
            times,
            values
        )
    }

    /**
     * Устанавливает текстуру для объекта
     * 
     * Загружает текстуру из данных пикселей и привязывает ее к объекту.
     * Текстура будет использоваться при рендеринге объекта.
     * 
     * @param objectHandle Указатель на GameObject
     * @param textureData Данные текстуры (пиксели в формате RGBA, ширина, высота)
     */
    fun setObjectTexture(objectHandle: Long, textureData: org.mediarise.arpg.framework.assets.AssetManager.TextureData) {
        nativeSetObjectTexture(
            nativeHandle,
            objectHandle,
            textureData.pixels,
            textureData.width,
            textureData.height
        )
    }

    /**
     * Включает или выключает отображение сетки для объекта
     * 
     * Сетка помогает визуализировать поверхность объекта (например, для мира).
     * 
     * @param objectHandle Указатель на GameObject
     * @param visible true для отображения сетки, false для скрытия
     */
    fun setObjectGridVisible(objectHandle: Long, visible: Boolean) {
        nativeSetObjectGridVisible(nativeHandle, objectHandle, visible)
    }
    
    /**
     * Очищает сцену от всех объектов
     * 
     * Удаляет все объекты из сцены и освобождает память.
     * Используется при переходе между уровнями или перезагрузке сцены.
     */
    fun clearScene() {
        nativeClearScene(nativeHandle)
    }
    
    // ─────────────────────────────────────────────────────────────────────────────
    // Получение данных модели для рендеринга
    // ─────────────────────────────────────────────────────────────────────────────
    
    /**
     * Получает указатель на данные модели объекта
     * 
     * Используется для доступа к геометрии и другим данным модели.
     * Возвращаемый указатель можно использовать для получения вершин, индексов и т.д.
     * 
     * @param index Индекс объекта в массиве объектов сцены
     * @return Указатель на ModelData, преобразованный в Long
     *         Возвращает 0 если объект не найден или не имеет модели
     */
    fun getObjectModelData(index: Int): Long {
        return nativeGetObjectModelData(nativeHandle, index)
    }
    
    /**
     * Получает количество вершин в модели
     * 
     * @param modelDataHandle Указатель на ModelData, полученный из getObjectModelData()
     * @return Количество вершин в модели
     */
    fun getModelVertexCount(modelDataHandle: Long): Int {
        return nativeGetModelVertexCount(nativeHandle, modelDataHandle).toInt()
    }
    
    /**
     * Получает количество индексов в модели
     * 
     * @param modelDataHandle Указатель на ModelData
     * @return Количество индексов (должно быть кратно 3, так как каждый треугольник = 3 индекса)
     */
    fun getModelIndexCount(modelDataHandle: Long): Int {
        return nativeGetModelIndexCount(nativeHandle, modelDataHandle).toInt()
    }
    
    /**
     * Получает массив вершин модели
     * 
     * Вершины хранятся в формате: [x, y, z, u, v, x, y, z, u, v, ...]
     * или [x, y, z, x, y, z, ...] если нет текстурных координат.
     * 
     * @param modelDataHandle Указатель на ModelData
     * @return Массив вершин модели
     */
    fun getModelVertices(modelDataHandle: Long): FloatArray {
        val vertexCount = getModelVertexCount(modelDataHandle)
        val vertexStride = getModelVertexStride(modelDataHandle)
        val vertices = FloatArray(vertexCount * vertexStride)
        nativeGetModelVertices(nativeHandle, modelDataHandle, vertices)
        return vertices
    }
    
    /**
     * Получает шаг вершин (количество float на одну вершину)
     * 
     * @param modelDataHandle Указатель на ModelData
     * @return Шаг вершин (3 или 5)
     */
    fun getModelVertexStride(modelDataHandle: Long): Int {
        return nativeGetModelVertexStride(nativeHandle, modelDataHandle).toInt()
    }
    
    /**
     * Получает массив индексов вершин для построения треугольников
     * 
     * Индексы указывают, какие вершины из массива вершин использовать
     * для построения треугольников.
     * 
     * @param modelDataHandle Указатель на ModelData
     * @return Массив индексов вершин
     */
    fun getModelIndices(modelDataHandle: Long): IntArray {
        val indexCount = getModelIndexCount(modelDataHandle)
        val indices = IntArray(indexCount)
        nativeGetModelIndices(nativeHandle, modelDataHandle, indices)
        return indices
    }
    
    /**
     * Получает указатель на нативный объект GameEngine
     * 
     * Используется для передачи в другие компоненты (например, OpenGLRenderer).
     * 
     * @return Указатель на нативный GameEngine, преобразованный в Long
     */
    fun getNativeHandle(): Long = nativeHandle
    
    // JNI методы
    private external fun nativeCreate(): Long
    private external fun nativeDestroy(handle: Long)
    private external fun nativeUpdate(handle: Long, deltaTime: Float)
    private external fun nativeSetCameraTarget(handle: Long, x: Float, y: Float, z: Float)
    private external fun nativeRotateCamera(handle: Long, deltaAngle: Float)
    private external fun nativeAdjustCameraPitch(handle: Long, deltaPitch: Float)
    private external fun nativeZoomCamera(handle: Long, deltaZoom: Float)
    private external fun nativeGetViewMatrix(handle: Long, outMatrix: FloatArray)
    private external fun nativeGetProjectionMatrix(handle: Long, outMatrix: FloatArray)
    private external fun nativeGetObjectCount(handle: Long): Int
    private external fun nativeGetObjectTransform(handle: Long, index: Int, outMatrix: FloatArray)
    private external fun nativeIsObjectVisible(handle: Long, index: Int): Boolean
    private external fun nativeCreateGameObject(handle: Long, name: String): Long
    private external fun nativeSetObjectModelData(
        handle: Long,
        objectHandle: Long,
        vertices: FloatArray,
        vertexCount: Int,
        vertexStride: Int,
        jointIndices: ShortArray?,
        jointWeights: FloatArray?,
        inverseBindMatrices: FloatArray?,
        boneNames: Array<String>?,
        indices: IntArray?,
        indexCount: Int
    )
    private external fun nativeSetObjectPosition(handle: Long, objectHandle: Long, x: Float, y: Float, z: Float)
    private external fun nativeSetObjectRotation(handle: Long, objectHandle: Long, x: Float, y: Float, z: Float)
    private external fun nativeSetObjectScale(handle: Long, objectHandle: Long, scale: Float)
    private external fun nativeSetObjectVisible(handle: Long, objectHandle: Long, visible: Boolean)
    private external fun nativeSetObjectTexture(handle: Long, objectHandle: Long, pixels: ByteArray, width: Int, height: Int)
    private external fun nativeSetObjectAnimationClips(
        handle: Long,
        objectHandle: Long,
        names: Array<String>,
        starts: FloatArray,
        ends: FloatArray
    )
    private external fun nativeSetObjectAnimationClip(handle: Long, objectHandle: Long, clipName: String)
    private external fun nativeSetObjectAnimationChannels(
        handle: Long,
        objectHandle: Long,
        animationName: String,
        boneIndices: IntArray,
        pathTypes: IntArray,
        keyframeCounts: IntArray,
        times: FloatArray,
        values: FloatArray
    )
    private external fun nativeSetObjectGridVisible(handle: Long, objectHandle: Long, visible: Boolean)
    private external fun nativeClearScene(handle: Long)
    private external fun nativeGetObjectModelData(handle: Long, index: Int): Long
    private external fun nativeGetModelVertexCount(handle: Long, modelDataHandle: Long): Int
    private external fun nativeGetModelVertexStride(handle: Long, modelDataHandle: Long): Int
    private external fun nativeGetModelIndexCount(handle: Long, modelDataHandle: Long): Int
    private external fun nativeGetModelVertices(handle: Long, modelDataHandle: Long, outVertices: FloatArray)
    private external fun nativeGetModelIndices(handle: Long, modelDataHandle: Long, outIndices: IntArray)
}
