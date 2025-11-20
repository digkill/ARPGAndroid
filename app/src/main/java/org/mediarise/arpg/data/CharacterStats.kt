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

enum class ModelFormat {
    GLB,
    FBX
}

/**
 * Описание скелета и опорных данных для будущего Animator.
 * Пока используется только для хранения метаданных, загрузка суставов/весов идёт на нативном уровне.
 */
data class SkeletonInfo(
    val jointNames: List<String> = emptyList(),
    val inverseBindMatrices: List<FloatArray> = emptyList(),
    val rootJoint: String? = null
)

enum class HeroAnimation {
    IDLE,
    WALKING,
    RUN,
    SKILL1,
    SKILL2,
    SKILL3,
    SKILL4,
    ULT,
    DEATH,
    WAKEUP,
    STUN,
    TAKE,
    TALKING,
    IDLE_FIGHT,
    JUMP,
    WON,
    LOSE,
    HEAL,
    DEBAF,
    SCARY,
    DANCE
}

data class HeroAnimations(
    val idle: String? = null,
    val walking: String? = null,
    val run: String? = null,
    val skill1: String? = null,
    val skill2: String? = null,
    val skill3: String? = null,
    val skill4: String? = null,
    val ult: String? = null,
    val death: String? = null,
    val wakeup: String? = null,
    val stun: String? = null,
    val take: String? = null,
    val talking: String? = null,
    val idleFight: String? = null,
    val jump: String? = null,
    val won: String? = null,
    val lose: String? = null,
    val heal: String? = null,
    val debaf: String? = null,
    val scary: String? = null,
    val dance: String? = null
) {
    fun getAnimationPath(animation: HeroAnimation): String? {
        return when (animation) {
            HeroAnimation.IDLE -> idle
            HeroAnimation.WALKING -> walking
            HeroAnimation.RUN -> run
            HeroAnimation.SKILL1 -> skill1
            HeroAnimation.SKILL2 -> skill2
            HeroAnimation.SKILL3 -> skill3
            HeroAnimation.SKILL4 -> skill4
            HeroAnimation.ULT -> ult
            HeroAnimation.DEATH -> death
            HeroAnimation.WAKEUP -> wakeup
            HeroAnimation.STUN -> stun
            HeroAnimation.TAKE -> take
            HeroAnimation.TALKING -> talking
            HeroAnimation.IDLE_FIGHT -> idleFight
            HeroAnimation.JUMP -> jump
            HeroAnimation.WON -> won
            HeroAnimation.LOSE -> lose
            HeroAnimation.HEAL -> heal
            HeroAnimation.DEBAF -> debaf
            HeroAnimation.SCARY -> scary
            HeroAnimation.DANCE -> dance
        }
    }
}

data class Hero(
    val id: String,
    val name: String,
    val description: String = "",
    val modelPath: String,
    val profession: Profession,
    val animations: HeroAnimations = HeroAnimations()
)

data class Character(
    val race: Race,
    val profession: Profession,
    val hero: Hero? = null,
    val stats: CharacterStats,
    val world: org.mediarise.arpg.data.World? = null
)
