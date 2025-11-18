# Assets Directory

Эта папка содержит ресурсы игры, которые загружаются программно.

## Структура:

### models/
Здесь размещайте 3D модели в форматах:
- `.glb` - бинарный glTF (рекомендуется)
- `.gltf` - текстовый glTF
- `.fbx` - формат Autodesk (поддерживается)
- `.obj` - простой формат (легко парсится)

**Пример:**
- `models/characters/hero.glb`
- `models/characters/enemy.fbx`
- `models/environment/tree.glb`

**Примечание:** Система автоматически определяет формат файла по расширению. Для полной поддержки FBX может потребоваться библиотека для парсинга (например, Assimp).

### textures/
Здесь размещайте текстуры для моделей:
- `.png` - рекомендуется (с прозрачностью)
- `.jpg` - для текстур без прозрачности
- `.ktx` - сжатый формат для Android (оптимально)

**Пример:**
- `textures/characters/hero_diffuse.png`
- `textures/characters/hero_normal.png`
- `textures/environment/grass.jpg`

### sounds/
Здесь размещайте звуковые файлы:
- `.ogg` - рекомендуется (лучшее сжатие)
- `.mp3` - альтернатива
- `.wav` - несжатый формат (большой размер)

**Пример:**
- `sounds/music/background_music.ogg`
- `sounds/effects/sword_hit.ogg`
- `sounds/effects/magic_cast.ogg`

## Загрузка в коде:

```kotlin
// Загрузка модели
val inputStream = context.assets.open("models/characters/hero.glb")

// Загрузка текстуры
val textureStream = context.assets.open("textures/characters/hero_diffuse.png")

// Загрузка звука
val soundStream = context.assets.open("sounds/effects/sword_hit.ogg")
```

## Примечания:

- Все файлы в `assets/` копируются в APK как есть
- Можно создавать подпапки для организации
- Файлы доступны только через `AssetManager`
- Размер файлов влияет на размер APK

