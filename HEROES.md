# Система героев

## Добавление новых героев

### 1. Разместите модель и анимации в assets

Структура папок для героя (поддерживаются форматы GLB и FBX):
```
app/src/main/assets/models/heroes/[HeroName]/
  ├── [HeroName].glb или [HeroName].fbx    # Основная модель героя
  └── animations/
      ├── idle.glb (или .fbx)
      ├── walking.glb (или .fbx)
      ├── run.glb (или .fbx)
      ├── skill1.glb (или .fbx)
      ├── skill2.glb (или .fbx)
      ├── skill3.glb (или .fbx)
      ├── skill4.glb (или .fbx)
      ├── ult.glb (или .fbx)
      ├── death.glb (или .fbx)
      ├── wakeup.glb (или .fbx)
      ├── stun.glb (или .fbx)
      ├── take.glb (или .fbx)
      ├── talking.glb (или .fbx)
      ├── idle_fight.glb (или .fbx)
      ├── jump.glb (или .fbx)
      ├── won.glb (или .fbx)
      ├── lose.glb (или .fbx)
      ├── heal.glb (или .fbx)
      ├── debaf.glb (или .fbx)
      ├── scary.glb (или .fbx)
      └── dance.glb (или .fbx)
```

**Важно:** Все файлы анимаций для одного героя должны быть в одном формате (все GLB или все FBX).

### 2. Добавьте героя в MainActivity.kt

В функции `getAvailableHeroes()` добавьте нового героя:

```kotlin
private fun getAvailableHeroes(profession: Profession): List<Hero> {
    return when (profession) {
        Profession.WARRIOR -> listOf(
            // Герой с GLB форматом (по умолчанию)
            Hero(
                id = "new_hero",
                name = "Новый герой",
                description = "Описание героя",
                modelPath = "models/heroes/NewHero/NewHero.glb",
                profession = Profession.WARRIOR,
                animations = createHeroAnimations("NewHero") // По умолчанию GLB
            ),
            // Герой с FBX форматом
            Hero(
                id = "fbx_hero",
                name = "FBX Герой",
                description = "Герой с FBX моделями",
                modelPath = "models/heroes/FbxHero/FbxHero.fbx",
                profession = Profession.WARRIOR,
                animations = createHeroAnimations("FbxHero", ModelFormat.FBX)
            )
        )
        // ... другие профессии
        else -> emptyList()
    }
}
```

Функция `createHeroAnimations()` автоматически создаст пути ко всем анимациям на основе имени папки героя.
- По умолчанию используется формат GLB
- Для FBX формата передайте второй параметр: `createHeroAnimations("HeroName", ModelFormat.FBX)`

## Поддерживаемые форматы моделей

Система поддерживает следующие форматы 3D моделей:
- **GLB** (бинарный glTF) - рекомендуется, компактный формат
- **FBX** - популярный формат от Autodesk, поддерживает анимации и материалы

**Примечание:** Для полной поддержки FBX может потребоваться библиотека для парсинга (например, Assimp). Текущая реализация определяет формат файла и готовится к загрузке.

## Система анимаций

Каждый герой имеет набор анимаций:
- **idle** - Простой покой
- **walking** - Ходьба
- **run** - Бег
- **skill1, skill2, skill3, skill4** - Навыки
- **ult** - Ультимативная способность
- **death** - Смерть
- **wakeup** - Пробуждение
- **stun** - Оглушение
- **take** - Взятие предмета
- **talking** - Разговор
- **idle_fight** - Покой в боевой стойке
- **jump** - Прыжок
- **won** - Победа
- **lose** - Поражение
- **heal** - Лечение
- **debaf** - Дебаф
- **scary** - Страх
- **dance** - Танец

## Текущие герои

### Воины:
- **Abyssus** - Воин хаоса с темной силой
  - Модель: `models/heroes/Abyssus/Abyssus.glb`
  - Анимации: `models/heroes/Abyssus/animations/`

- **SunBreaker Woman** - Воин света с солнечной силой
  - Модель: `models/heroes/SunBreakerWoman/SunBreakerWoman.glb`
  - Анимации: `models/heroes/SunBreakerWoman/animations/`

## Расы

- **Человек** - Универсальная раса
- **Эльф** - Высокий интеллект
- **Гном** - Высокая сила
- **Орк** - Высокая ловкость
- **Хаос** - Темная сила (новая)

## Профессии

- **Воин** - Высокая сила (доступен Abyssus)
- **Маг** - Высокий интеллект
- **Разбойник** - Высокая ловкость
- **Паладин** - Сбалансированный

## Процесс создания персонажа

1. Выбор расы → Выбор профессии → Выбор героя (если доступен) → Игра

Если для профессии нет доступных героев, персонаж создается без модели.

