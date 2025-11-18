package org.mediarise.arpg.data

data class CharacterStats(
    val health: Int = 100,
    val maxHealth: Int = 100,
    val mana: Int = 50,
    val maxMana: Int = 50,
    val strength: Int = 10,
    val agility: Int = 10,
    val intelligence: Int = 10
)

enum class Race {
    HUMAN,
    ELF,
    DWARF,
    ORC,
    CHAOS
}

enum class Profession {
    WARRIOR,
    MAGE,
    ROGUE,
    PALADIN
}

data class Hero(
    val id: String,
    val name: String,
    val description: String = "",
    val modelPath: String,
    val profession: Profession
)

data class Character(
    val race: Race,
    val profession: Profession,
    val hero: Hero? = null,
    val stats: CharacterStats
)

