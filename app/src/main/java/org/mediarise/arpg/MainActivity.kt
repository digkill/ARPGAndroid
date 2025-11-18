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

    /**
     * Helper function to create animation paths for a hero
     * @param heroFolderName Name of the hero folder
     * @param format Model format (GLB or FBX), defaults to GLB
     */
    private fun createHeroAnimations(
        heroFolderName: String,
        format: ModelFormat = ModelFormat.GLB
    ): HeroAnimations {
        val basePath = "models/heroes/$heroFolderName/animations"
        val extension = when (format) {
            ModelFormat.GLB -> "glb"
            ModelFormat.FBX -> "fbx"
        }
        return HeroAnimations(
            idle = "$basePath/idle.$extension",
            walking = "$basePath/walking.$extension",
            run = "$basePath/run.$extension",
            skill1 = "$basePath/skill1.$extension",
            skill2 = "$basePath/skill2.$extension",
            skill3 = "$basePath/skill3.$extension",
            skill4 = "$basePath/skill4.$extension",
            ult = "$basePath/ult.$extension",
            death = "$basePath/death.$extension",
            wakeup = "$basePath/wakeup.$extension",
            stun = "$basePath/stun.$extension",
            take = "$basePath/take.$extension",
            talking = "$basePath/talking.$extension",
            idleFight = "$basePath/idle_fight.$extension",
            jump = "$basePath/jump.$extension",
            won = "$basePath/won.$extension",
            lose = "$basePath/lose.$extension",
            heal = "$basePath/heal.$extension",
            debaf = "$basePath/debaf.$extension",
            scary = "$basePath/scary.$extension",
            dance = "$basePath/dance.$extension"
        )
    }

    private fun getAvailableHeroes(profession: Profession): List<Hero> {
        return when (profession) {
            Profession.WARRIOR -> listOf(
                Hero(
                    id = "abyssus",
                    name = "Abyssus",
                    description = "Воин хаоса с темной силой",
                    modelPath = "models/heroes/Abyssus/Abyssus.glb",
                    profession = Profession.WARRIOR,
                    animations = createHeroAnimations("Abyssus")
                ),
                Hero(
                    id = "sunbreaker_woman",
                    name = "SunBreaker",
                    description = "Воин света с солнечной силой",
                    modelPath = "models/heroes/SunBreaker/monkit.glb", // Основная модель для героя
                    profession = Profession.WARRIOR,
                    animations = HeroAnimations(
                        idle = "models/heroes/SunBreaker/monkit.glb",
                        walking = "models/heroes/SunBreaker/monkit.glb",
                        run = null,
                        skill1 = null,
                        skill2 = null,
                        skill3 = null,
                        skill4 = null,
                        ult = null,
                        death = null,
                        wakeup = null,
                        stun = null,
                        take = null,
                        talking = null,
                        idleFight = null,
                        jump = null,
                        won = null,
                        lose = null,
                        heal = null,
                        debaf = null,
                        scary = null,
                        dance = null
                    )
                )
            )
            else -> emptyList()
        }
    }

    private fun createCharacter(race: Race, profession: Profession, hero: Hero?, world: World?): Character {
        // Use default world for race if no world selected
        val selectedWorld = world ?: Worlds.getDefaultWorldForRace(race)
        val baseStats = when (race) {
            Race.HUMAN -> CharacterStats(
                strength = 10,
                agility = 10,
                intelligence = 10
            )
            Race.ELF -> CharacterStats(
                strength = 8,
                agility = 12,
                intelligence = 15
            )
            Race.DWARF -> CharacterStats(
                strength = 15,
                agility = 8,
                intelligence = 10
            )
            Race.ORC -> CharacterStats(
                strength = 12,
                agility = 15,
                intelligence = 8
            )
            Race.CHAOS -> CharacterStats(
                strength = 14,
                agility = 12,
                intelligence = 12
            )
        }

        val professionBonus = when (profession) {
            Profession.WARRIOR -> CharacterStats(
                strength = 5,
                agility = 2,
                intelligence = 1
            )
            Profession.MAGE -> CharacterStats(
                strength = 1,
                agility = 2,
                intelligence = 8
            )
            Profession.ROGUE -> CharacterStats(
                strength = 2,
                agility = 8,
                intelligence = 3
            )
            Profession.PALADIN -> CharacterStats(
                strength = 4,
                agility = 3,
                intelligence = 4
            )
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


