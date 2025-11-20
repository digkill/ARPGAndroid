package org.mediarise.arpg.ui.game.scene

import org.mediarise.arpg.data.HeroAnimation
import org.mediarise.arpg.framework.assets.AssetManager.AnimationClip

internal object AnimationResolver {
    private val keywordMap: Map<HeroAnimation, List<String>> = mapOf(
        HeroAnimation.IDLE to listOf("metarig", "idle", "stand", "metarig|idol"),
        HeroAnimation.WALKING to listOf("walk", "walking", "step"),
        HeroAnimation.RUN to listOf("run", "running", "dash"),
        HeroAnimation.SKILL1 to listOf("skill1", "flap", "flapping", "wind"),
        HeroAnimation.SKILL2 to listOf("skill2", "throw", "strike"),
        HeroAnimation.SKILL3 to listOf("skill3", "fly", "flying"),
        HeroAnimation.SKILL4 to listOf("skill4", "wing", "flap"),
        HeroAnimation.ULT to listOf("ult", "ultimate", "flying"),
        HeroAnimation.JUMP to listOf("jump", "leap", "take off"),
        HeroAnimation.HEAL to listOf("heal", "restore"),
        HeroAnimation.DEBAF to listOf("debuff", "de-buff"),
        HeroAnimation.SCARY to listOf("scary", "fear"),
        HeroAnimation.DANCE to listOf("dance", "ballet"),
        HeroAnimation.DEATH to listOf("death", "die"),
        HeroAnimation.WAKEUP to listOf("wake", "wakeup"),
        HeroAnimation.STUN to listOf("stun", "shock"),
        HeroAnimation.TAKE to listOf("take", "grab"),
        HeroAnimation.TALKING to listOf("talk", "speak"),
        HeroAnimation.IDLE_FIGHT to listOf("fight", "idle fight"),
        HeroAnimation.WON to listOf("win", "victory"),
        HeroAnimation.LOSE to listOf("lose", "defeat")
    )

    private val keywordRegexes: Map<HeroAnimation, List<Regex>> = keywordMap.mapValues { entry ->
        entry.value.map(::buildRegex)
    }

    fun buildClipMap(clips: List<AnimationClip>): Map<HeroAnimation, String> {
        if (clips.isEmpty()) return emptyMap()
        val normalizedClips = clips.map { clip ->
            clip.name to clip.name.lowercase().replace('_', ' ').trim()
        }

        return HeroAnimation.values().mapNotNull { animation ->
            resolveClipName(animation, normalizedClips)?.let { animation to it }
        }.toMap()
    }

    private fun resolveClipName(
        animation: HeroAnimation,
        normalizedClips: List<Pair<String, String>>
    ): String? {
        val animationToken = animation.name.lowercase().replace('_', ' ')

        normalizedClips.firstOrNull { it.second == animationToken }?.let { return it.first }
        normalizedClips.firstOrNull { it.second.contains(animationToken) }?.let { return it.first }

        val regexes = keywordRegexes[animation] ?: listOf(buildRegex(animationToken))
        for (regex in regexes) {
            normalizedClips.firstOrNull { regex.containsMatchIn(it.second) }?.let {
                return it.first
            }
        }

        return null
    }

    private fun buildRegex(keyword: String): Regex {
        val sanitized = keyword.lowercase().replace('_', ' ').trim()
        val escaped = Regex.escape(sanitized)
        return Regex(".*$escaped.*", RegexOption.IGNORE_CASE)
    }
}
