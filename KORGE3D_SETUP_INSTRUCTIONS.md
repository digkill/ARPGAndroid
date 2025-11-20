# Инструкции по настройке KorGE3D

## Проблема

Зависимости KorGE3D не найдены в стандартных Maven репозиториях.

## Возможные решения

### Вариант 1: Проверить правильный groupId и версию

KorGE может использовать другой groupId. Попробуйте:

```kotlin
// Вариант A
implementation("com.soywiz.korge:korge:3.0.0")
implementation("com.soywiz.korge:korge-android:3.0.0")
implementation("com.soywiz.korge:korge-3d:3.0.0")

// Вариант B
implementation("com.soywiz.korlibs:korge:3.0.0")
implementation("com.soywiz.korlibs:korge-android:3.0.0")
implementation("com.soywiz.korlibs:korge-3d:3.0.0")
```

### Вариант 2: Использовать Kotlin Multiplatform структуру

KorGE может требовать Kotlin Multiplatform проект. В этом случае нужно:
1. Преобразовать проект в Kotlin Multiplatform
2. Настроить общие модули для Android/iOS
3. Использовать KorGE плагин

### Вариант 3: Использовать другой 3D движок

Если KorGE3D не подходит для Android проекта, рассмотрите альтернативы:

1. **Google Filament** - полнофункциональный 3D движок с поддержкой GLB
   - `implementation("com.google.android.filament:filament-android:1.45.0")`
   - Отличная поддержка скелетной анимации
   - Нативный Android

2. **Rajawali** - 3D движок для Android
   - `implementation("org.rajawali3d:rajawali:1.2.1970")`
   - Хорошая поддержка Android

3. **Вернуться к OpenGL/C++** - исправить текущую реализацию
   - Уже есть рабочая база
   - Нужно только исправить проблемы с анимацией

## Рекомендация

**Рекомендую использовать Google Filament** - это проверенное решение для Android с отличной поддержкой:
- GLB/glTF модели
- Скелетная анимация
- PBR материалы
- Нативная производительность

## Следующие шаги

1. Решить, какой вариант использовать (KorGE3D, Filament, или исправить текущий OpenGL)
2. Если KorGE3D - найти правильный способ установки
3. Если Filament - начать миграцию на Filament
4. Если OpenGL - исправить текущую реализацию анимации

