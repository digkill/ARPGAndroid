# Система героев

## Добавление новых героев

### 1. Разместите модель в assets
```
app/src/main/assets/models/heroes/[HeroName]/[HeroName].glb
```

### 2. Добавьте героя в MainActivity.kt

В функции `getAvailableHeroes()` добавьте нового героя:

```kotlin
private fun getAvailableHeroes(profession: Profession): List<Hero> {
    return when (profession) {
        Profession.WARRIOR -> listOf(
            Hero(
                id = "abyssus",
                name = "Abyssus",
                description = "Воин хаоса с темной силой",
                modelPath = "models/heroes/Abyssus/Abyssus.glb",
                profession = Profession.WARRIOR
            ),
            // Добавьте новых героев здесь
            Hero(
                id = "new_hero",
                name = "Новый герой",
                description = "Описание героя",
                modelPath = "models/heroes/NewHero/NewHero.glb",
                profession = Profession.WARRIOR
            )
        )
        Profession.MAGE -> listOf(
            // Герои для мага
        )
        // ... другие профессии
        else -> emptyList()
    }
}
```

## Текущие герои

### Воины:
- **Abyssus** - Воин хаоса с темной силой
  - Модель: `models/heroes/Abyssus/Abyssus.glb`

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

