package org.mediarise.arpg.data

/**
 * Represents a game world/location
 */
data class World(
    val id: String,
    val name: String,
    val description: String = "",
    val modelPath: String? = null,  // Path to 3D model for this world
    val race: Race? = null,  // If specified, this world is specific to a race
    val isDefault: Boolean = false
)

/**
 * Available worlds
 */
object Worlds {
    val HUMAN_VILLAGE = World(
        id = "human_village",
        name = "Деревня людей",
        description = "Мирная деревня людей",
        modelPath = null,  // Используется зеленая плоскость
        race = Race.HUMAN,
        isDefault = true
    )
    
    val FOREST = World(
        id = "forest",
        name = "Лес",
        description = "Таинственный лес",
        modelPath = null
    )
    
    val MOUNTAINS = World(
        id = "mountains",
        name = "Горы",
        description = "Высокие горы",
        modelPath = null
    )
    
    val DESERT = World(
        id = "EndlessDesert",
        name = "Пустыня",
        description = "Бескрайняя пустыня",
        modelPath = "models/worlds/EndlessDesert.glb/EndlessDesert.glb"
    )
    
    val OCEAN = World(
        id = "ocean",
        name = "Океан",
        description = "Безбрежный океан",
        modelPath = null
    )
    
    val CAVES = World(
        id = "caves",
        name = "Пещеры",
        description = "Темные пещеры",
        modelPath = null
    )
    
    val CASTLE = World(
        id = "castle",
        name = "Замок",
        description = "Величественный замок",
        modelPath = null
    )
    
    val RUINS = World(
        id = "ruins",
        name = "Руины",
        description = "Древние руины",
        modelPath = null
    )
    
    val VOLCANO = World(
        id = "volcano",
        name = "Вулкан",
        description = "Огненный вулкан",
        modelPath = null
    )
    
    val ICE_LAND = World(
        id = "ice_land",
        name = "Ледяная земля",
        description = "Замороженная земля",
        modelPath = null
    )
    
    /**
     * Get all available worlds
     */
    fun getAllWorlds(): List<World> {
        return listOf(
            HUMAN_VILLAGE,
            FOREST,
            MOUNTAINS,
            DESERT,
            OCEAN,
            CAVES,
            CASTLE,
            RUINS,
            VOLCANO,
            ICE_LAND
        )
    }
    
    /**
     * Get worlds suitable for a specific race
     */
    fun getWorldsForRace(race: Race): List<World> {
        return getAllWorlds().filter { it.race == null || it.race == race }
    }
    
    /**
     * Get default world for a race
     */
    fun getDefaultWorldForRace(race: Race): World {
        return getWorldsForRace(race).firstOrNull { it.isDefault }
            ?: getWorldsForRace(race).firstOrNull()
            ?: FOREST
    }
}
