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
import org.mediarise.arpg.ui.shaders.ShaderLoadingScreen
import org.mediarise.arpg.data.World
import org.mediarise.arpg.data.Worlds
import androidx.compose.ui.platform.LocalContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ARPGTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val navController = rememberNavController()
                    var selectedRace by remember { mutableStateOf<Race?>(null) }
                    var selectedWorld by remember { mutableStateOf<World?>(null) }
                    var selectedProfession by remember { mutableStateOf<Profession?>(null) }
                    var selectedHero by remember { mutableStateOf<Hero?>(null) }

                    NavHost(
                        navController = navController,
                        startDestination = "splash"
                    ) {
                        composable("splash") {
                            SplashScreen(
                                onNavigateToMenu = {
                                    navController.navigate("menu") {
                                        popUpTo("splash") { inclusive = true }
                                    }
                                },
                                onNavigateToShaderLoading = {
                                    navController.navigate("shader_loading") {
                                        popUpTo("splash") { inclusive = true }
                                    }
                                }
                            )
                        }
                        
                        composable("shader_loading") {
                            val context = LocalContext.current
                            ShaderLoadingScreen(
                                context = context,
                                onShadersReady = {
                                    navController.navigate("menu") {
                                        popUpTo("shader_loading") { inclusive = true }
                                    }
                                }
                            )
                        }

                        composable("menu") {
                            MenuScreen(
                                onNewGame = {
                                    navController.navigate("race_selection")
                                },
                                onContinue = {
                                    // TODO: Load saved game
                                    navController.navigate("game")
                                },
                                onSettings = {
                                    // TODO: Open settings
                                },
                                onExit = {
                                    finish()
                                }
                            )
                        }

                        composable("race_selection") {
                            RaceSelectionScreen(
                                onRaceSelected = { race ->
                                    selectedRace = race
                                    // Automatically select world based on race
                                    selectedWorld = Worlds.getDefaultWorldForRace(race)
                                    navController.navigate("profession_selection")
                                },
                                onBack = {
                                    navController.popBackStack()
                                }
                            )
                        }

                        composable("profession_selection") {
                            ProfessionSelectionScreen(
                                onProfessionSelected = { profession ->
                                    selectedProfession = profession
                                    val availableHeroes = getAvailableHeroes(profession)
                                    if (availableHeroes.isNotEmpty()) {
                                        navController.navigate("hero_selection")
                                    } else {
                                        // Create character without hero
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
                                    navController.popBackStack()
                                }
                            )
                        }

                        composable("hero_selection") {
                            val profession = selectedProfession ?: Profession.WARRIOR
                            val availableHeroes = getAvailableHeroes(profession)
                            HeroSelectionScreen(
                                profession = profession,
                                availableHeroes = availableHeroes,
                                onHeroSelected = { hero ->
                                    selectedHero = hero
                                    // Character will be created in game screen
                                    navController.navigate("game") {
                                        popUpTo("menu") { inclusive = true }
                                    }
                                },
                                onBack = {
                                    navController.popBackStack()
                                }
                            )
                        }

                        composable("game") {
                            val character = createCharacter(
                                selectedRace ?: Race.HUMAN,
                                selectedProfession ?: Profession.WARRIOR,
                                selectedHero,
                                selectedWorld
                            )
                            GameScreen(
                                character = character,
                                onBack = {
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
    
    private fun getAvailableHeroes(profession: Profession): List<Hero> {
        val wyvernModelPath = "models/heroes/wyvern_animated.glb"
        val wyvernAnimations = HeroAnimations(
            idle = wyvernModelPath, walking = wyvernModelPath, run = wyvernModelPath,
            skill1 = wyvernModelPath, skill2 = wyvernModelPath, skill3 = wyvernModelPath,
            skill4 = wyvernModelPath, ult = wyvernModelPath, death = wyvernModelPath,
            wakeup = wyvernModelPath, stun = wyvernModelPath, take = wyvernModelPath,
            talking = wyvernModelPath, idleFight = wyvernModelPath, jump = wyvernModelPath,
            won = wyvernModelPath, lose = wyvernModelPath, heal = wyvernModelPath,
            debaf = wyvernModelPath, scary = wyvernModelPath, dance = wyvernModelPath
        )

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
            // For other professions, we can also return wyverns or_ an empty list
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

    private fun createCharacter(race: Race, profession: Profession, hero: Hero?, world: World?): Character {
        val selectedWorld = world ?: Worlds.getDefaultWorldForRace(race)
        val baseStats = when (race) {
            Race.HUMAN -> CharacterStats(strength = 10, agility = 10, intelligence = 10)
            Race.ELF -> CharacterStats(strength = 8, agility = 12, intelligence = 15)
            Race.DWARF -> CharacterStats(strength = 15, agility = 8, intelligence = 10)
            Race.ORC -> CharacterStats(strength = 12, agility = 15, intelligence = 8)
            Race.CHAOS -> CharacterStats(strength = 14, agility = 12, intelligence = 12)
        }

        val professionBonus = when (profession) {
            Profession.WARRIOR -> CharacterStats(strength = 5, agility = 2, intelligence = 1)
            Profession.MAGE -> CharacterStats(strength = 1, agility = 2, intelligence = 8)
            Profession.ROGUE -> CharacterStats(strength = 2, agility = 8, intelligence = 3)
            Profession.PALADIN -> CharacterStats(strength = 4, agility = 3, intelligence = 4)
        }

        val finalStats = CharacterStats(
            health = 100 + baseStats.strength * 5,
            maxHealth = 100 + baseStats.strength * 5,
            mana = 50 + baseStats.intelligence * 3,
            maxMana = 50 + baseStats.intelligence * 3,
            strength = baseStats.strength + professionBonus.strength,
            agility = baseStats.agility + professionBonus.agility,
            intelligence = baseStats.intelligence + professionBonus.intelligence
        )

        return Character(race, profession, hero, finalStats, selectedWorld)
    }
}
