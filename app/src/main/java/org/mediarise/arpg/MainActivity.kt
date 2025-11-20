package org.mediarise.arpg

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import org.mediarise.arpg.data.Character
import org.mediarise.arpg.data.CharacterStats
import org.mediarise.arpg.data.Hero
import org.mediarise.arpg.data.HeroAnimations
import org.mediarise.arpg.data.ModelFormat
import org.mediarise.arpg.data.Profession
import org.mediarise.arpg.data.Race
import org.mediarise.arpg.ui.game.GameScreen
import org.mediarise.arpg.ui.hero.HeroSelectionScreen
import org.mediarise.arpg.ui.menu.MenuScreen
import org.mediarise.arpg.ui.profession.ProfessionSelectionScreen
import org.mediarise.arpg.ui.race.RaceSelectionScreen
import org.mediarise.arpg.ui.splash.SplashScreen
import org.mediarise.arpg.ui.theme.ARPGTheme
import org.mediarise.arpg.ui.world.WorldSelectionScreen
import org.mediarise.arpg.data.World
import org.mediarise.arpg.data.Worlds

/**
 * Главная Activity приложения ARPG
 * 
 * Управляет навигацией между экранами приложения и созданием персонажа.
 * Использует Jetpack Compose для UI и Navigation Compose для навигации.
 * 
 * Структура навигации:
 * 1. Splash Screen (заставка) -> Menu Screen (главное меню)
 * 2. Menu Screen -> Race Selection (выбор расы)
 * 3. Race Selection -> World Selection (выбор мира)
 * 4. World Selection -> Profession Selection (выбор профессии)
 * 5. Profession Selection -> Hero Selection (выбор героя, опционально)
 * 6. Hero Selection -> Game Screen (игровой экран)
 * 
 * Выбранные параметры персонажа сохраняются в состоянии Activity
 * и используются при создании финального персонажа.
 */
class MainActivity : ComponentActivity() {
    /**
     * Инициализация Activity и настройка UI
     * 
     * Создает Compose UI с навигацией между экранами.
     * Сохраняет выбранные параметры персонажа в состоянии.
     */
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            // Применяем тему приложения
            ARPGTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    /**
                     * Контроллер навигации для управления переходами между экранами
                     */
                    val navController = rememberNavController()
                    
                    /**
                     * Состояние выбранных параметров персонажа
                     * 
                     * Эти значения сохраняются при навигации между экранами
                     * и используются при создании финального персонажа.
                     */
                    var selectedRace by remember { mutableStateOf<Race?>(null) }
                    var selectedWorld by remember { mutableStateOf<World?>(null) }
                    var selectedProfession by remember { mutableStateOf<Profession?>(null) }
                    var selectedHero by remember { mutableStateOf<Hero?>(null) }

                    /**
                     * Навигационный граф приложения
                     * 
                     * Определяет все возможные экраны и переходы между ними.
                     * startDestination указывает начальный экран (splash screen).
                     */
                    NavHost(
                        navController = navController,
                        startDestination = "splash"
                    ) {
                        /**
                         * Экран заставки (Splash Screen)
                         * 
                         * Первый экран, который видит пользователь при запуске приложения.
                         * Обычно показывает логотип или анимацию загрузки.
                         */
                        composable("splash") {
                            SplashScreen(
                                onNavigateToMenu = {
                                    // Переход к главному меню с удалением splash screen из стека
                                    navController.navigate("menu") {
                                        popUpTo("splash") { inclusive = true }
                                    }
                                }
                            )
                        }

                        /**
                         * Главное меню (Menu Screen)
                         * 
                         * Предоставляет основные опции:
                         * - Новая игра
                         * - Продолжить (загрузить сохранение)
                         * - Настройки
                         * - Выход
                         */
                        composable("menu") {
                            MenuScreen(
                                onNewGame = {
                                    // Начать новую игру - переход к выбору расы
                                    navController.navigate("race_selection")
                                },
                                onContinue = {
                                    // TODO: Загрузить сохраненную игру
                                    navController.navigate("game")
                                },
                                onSettings = {
                                    // TODO: Открыть настройки
                                },
                                onExit = {
                                    // Закрыть приложение
                                    finish()
                                }
                            )
                        }

                        /**
                         * Экран выбора расы (Race Selection)
                         * 
                         * Позволяет пользователю выбрать расу персонажа.
                         * При выборе расы автоматически выбирается мир по умолчанию для этой расы.
                         */
                        composable("race_selection") {
                            RaceSelectionScreen(
                                onRaceSelected = { race ->
                                    // Сохраняем выбранную расу и устанавливаем мир по умолчанию
                                    selectedRace = race
                                    selectedWorld = Worlds.getDefaultWorldForRace(race)
                                    // Переход к выбору мира
                                    navController.navigate("world_selection")
                                },
                                onBack = {
                                    // Возврат к предыдущему экрану (меню)
                                    navController.popBackStack()
                                }
                            )
                        }

                        /**
                         * Экран выбора мира (World Selection)
                         * 
                         * Позволяет выбрать мир для игры на основе выбранной расы.
                         * Показывает только миры, доступные для выбранной расы.
                         */
                        composable("world_selection") {
                            val race = selectedRace ?: Race.HUMAN
                            WorldSelectionScreen(
                                race = race,
                                onWorldSelected = { world ->
                                    // Сохраняем выбранный мир
                                    selectedWorld = world
                                    // Переход к выбору профессии с удалением экрана выбора мира из стека
                                    navController.navigate("profession_selection") {
                                        popUpTo("world_selection") { inclusive = true }
                                    }
                                },
                                onBack = {
                                    // Возврат к выбору расы
                                    navController.popBackStack()
                                }
                            )
                        }

                        /**
                         * Экран выбора профессии (Profession Selection)
                         * 
                         * Позволяет выбрать профессию персонажа.
                         * После выбора профессии проверяется наличие доступных героев.
                         * Если герои есть - переход к выбору героя, иначе создание персонажа без героя.
                         */
                        composable("profession_selection") {
                            ProfessionSelectionScreen(
                                onProfessionSelected = { profession ->
                                    // Сохраняем выбранную профессию
                                    selectedProfession = profession
                                    // Получаем список доступных героев для профессии
                                    val availableHeroes = getAvailableHeroes(profession)
                                    
                                    if (availableHeroes.isNotEmpty()) {
                                        // Если есть доступные герои - переход к выбору героя
                                        navController.navigate("hero_selection")
                                    } else {
                                        // Если героев нет - создаем персонажа без героя и переходим к игре
                                        createCharacter(
                                            selectedRace ?: Race.HUMAN,
                                            profession,
                                            null,
                                            selectedWorld
                                        )
                                        navController.navigate("game") {
                                            popUpTo("menu") { inclusive = true }
                                        }
                                    }
                                },
                                onBack = {
                                    // Возврат к выбору мира
                                    navController.popBackStack()
                                }
                            )
                        }

                        /**
                         * Экран выбора героя (Hero Selection)
                         * 
                         * Позволяет выбрать конкретного героя из списка доступных для профессии.
                         * После выбора героя происходит переход к игровому экрану.
                         */
                        composable("hero_selection") {
                            val profession = selectedProfession ?: Profession.WARRIOR
                            val availableHeroes = getAvailableHeroes(profession)
                            HeroSelectionScreen(
                                profession = profession,
                                availableHeroes = availableHeroes,
                                onHeroSelected = { hero ->
                                    // Сохраняем выбранного героя
                                    selectedHero = hero
                                    // Персонаж будет создан в игровом экране
                                    // Переход к игровому экрану с очисткой стека до меню
                                    navController.navigate("game") {
                                        popUpTo("menu") { inclusive = true }
                                    }
                                },
                                onBack = {
                                    // Возврат к выбору профессии
                                    navController.popBackStack()
                                }
                            )
                        }

                        /**
                         * Игровой экран (Game Screen)
                         * 
                         * Основной экран игры, где происходит игровой процесс.
                         * Создает персонажа на основе всех выбранных параметров
                         * и отображает 3D сцену с управлением.
                         */
                        composable("game") {
                            // Создаем персонажа на основе всех выбранных параметров
                            val character = createCharacter(
                                selectedRace ?: Race.HUMAN,
                                selectedProfession ?: Profession.WARRIOR,
                                selectedHero,
                                selectedWorld
                            )
                            GameScreen(
                                character = character,
                                onBack = {
                                    // Возврат к главному меню с удалением игрового экрана из стека
                                    navController.navigate("menu") {
                                        popUpTo("game") { inclusive = true }
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
    
    /**
     * Получает список доступных героев для профессии
     * 
     * Возвращает список героев, которые могут быть выбраны для указанной профессии.
     * В текущей реализации используются виверны (wyvern) для разных профессий.
     * 
     * @param profession Профессия, для которой нужно получить список героев
     * @return Список доступных героев для профессии
     */
    private fun getAvailableHeroes(profession: Profession): List<Hero> {
        // Путь к модели героя (используется для всех героев)
        val wyvernModelPath = "models/heroes/female_rigged_base_mesh_catwalking_free.glb"
        
        // Анимации виверна (все анимации используют одну и ту же модель)
        val wyvernAnimations = HeroAnimations(
            idle = wyvernModelPath, walking = wyvernModelPath, run = wyvernModelPath,
            skill1 = wyvernModelPath, skill2 = wyvernModelPath, skill3 = wyvernModelPath,
            skill4 = wyvernModelPath, ult = wyvernModelPath, death = wyvernModelPath,
            wakeup = wyvernModelPath, stun = wyvernModelPath, take = wyvernModelPath,
            talking = wyvernModelPath, idleFight = wyvernModelPath, jump = wyvernModelPath,
            won = wyvernModelPath, lose = wyvernModelPath, heal = wyvernModelPath,
            debaf = wyvernModelPath, scary = wyvernModelPath, dance = wyvernModelPath
        )

        // Возвращаем список героев в зависимости от профессии
        return when (profession) {
            Profession.WARRIOR -> listOf(
                Hero(
                    id = "abyssus_wyvern",
                    name = "Wyvern Rider Abyssus",
                    description = "A mighty wyvern, ready for battle.",
                    modelPath = wyvernModelPath,
                    profession = Profession.WARRIOR,
                    animations = wyvernAnimations
                ),
                Hero(
                    id = "sunbreaker_wyvern",
                    name = "Wyvern Rider SunBreaker",
                    description = "A radiant wyvern, ready for battle.",
                    modelPath = wyvernModelPath,
                    profession = Profession.WARRIOR,
                    animations = wyvernAnimations
                )
            )
            // Для других профессий также можно вернуть вивернов или пустой список
            Profession.MAGE -> listOf(
                 Hero(
                    id = "mage_wyvern",
                    name = "Arcane Wyvern",
                    description = "A magical wyvern, ready for battle.",
                    modelPath = wyvernModelPath,
                    profession = Profession.MAGE,
                    animations = wyvernAnimations
                )
            )
            else -> emptyList()
        }
    }

    /**
     * Создает персонажа на основе выбранных параметров
     * 
     * Вычисляет финальные характеристики персонажа на основе расы и профессии,
     * создает объект Character с выбранными параметрами.
     * 
     * Формула характеристик:
     * - Базовые характеристики зависят от расы
     * - Бонусы профессии добавляются к базовым характеристикам
     * - Здоровье = 100 + сила * 5
     * - Мана = 50 + интеллект * 3
     * 
     * @param race Раса персонажа
     * @param profession Профессия персонажа
     * @param hero Выбранный герой (может быть null)
     * @param world Выбранный мир (может быть null, тогда используется мир по умолчанию для расы)
     * @return Созданный персонаж с вычисленными характеристиками
     */
    private fun createCharacter(race: Race, profession: Profession, hero: Hero?, world: World?): Character {
        // Используем выбранный мир или мир по умолчанию для расы
        val selectedWorld = world ?: Worlds.getDefaultWorldForRace(race)
        
        /**
         * Базовые характеристики в зависимости от расы
         * 
         * Каждая раса имеет свои сильные и слабые стороны:
         * - Человек: сбалансированные характеристики
         * - Эльф: высокая ловкость и интеллект, низкая сила
         * - Гном: высокая сила, низкая ловкость
         * - Орк: высокая сила и ловкость, низкий интеллект
         * - Хаос: сбалансированные характеристики с небольшим преимуществом
         */
        val baseStats = when (race) {
            Race.HUMAN -> CharacterStats(strength = 10, agility = 10, intelligence = 10)
            Race.ELF -> CharacterStats(strength = 8, agility = 12, intelligence = 15)
            Race.DWARF -> CharacterStats(strength = 15, agility = 8, intelligence = 10)
            Race.ORC -> CharacterStats(strength = 12, agility = 15, intelligence = 8)
            Race.CHAOS -> CharacterStats(strength = 14, agility = 12, intelligence = 12)
        }

        /**
         * Бонусы профессии к характеристикам
         * 
         * Каждая профессия добавляет бонусы к определенным характеристикам:
         * - Воин: бонус к силе
         * - Маг: бонус к интеллекту
         * - Разбойник: бонус к ловкости
         * - Паладин: сбалансированные бонусы
         */
        val professionBonus = when (profession) {
            Profession.WARRIOR -> CharacterStats(strength = 5, agility = 2, intelligence = 1)
            Profession.MAGE -> CharacterStats(strength = 1, agility = 2, intelligence = 8)
            Profession.ROGUE -> CharacterStats(strength = 2, agility = 8, intelligence = 3)
            Profession.PALADIN -> CharacterStats(strength = 4, agility = 3, intelligence = 4)
        }

        /**
         * Финальные характеристики персонажа
         * 
         * Вычисляются на основе базовых характеристик расы и бонусов профессии.
         * Здоровье и мана вычисляются по формулам:
         * - Здоровье = 100 + сила * 5
         * - Мана = 50 + интеллект * 3
         */
        val finalStats = CharacterStats(
            health = 100 + baseStats.strength * 5,
            maxHealth = 100 + baseStats.strength * 5,
            mana = 50 + baseStats.intelligence * 3,
            maxMana = 50 + baseStats.intelligence * 3,
            strength = baseStats.strength + professionBonus.strength,
            agility = baseStats.agility + professionBonus.agility,
            intelligence = baseStats.intelligence + professionBonus.intelligence
        )

        // Создаем и возвращаем персонажа с вычисленными характеристиками
        return Character(race, profession, hero, finalStats, selectedWorld)
    }
}
