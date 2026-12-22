package com.turtlenook.app.domain

/** What may have set a hard moment off. Plain facts, never blame. */
enum class EpisodeTrigger { NOISE, CROWD, CHANGE, TRANSITION, WAITING, HUNGRY, TIRED, SCREEN_END, NOT_HEARD, PAIN, OTHER }

/** What seemed to help. Touch or pressure is only ever something the child asked for. */
enum class EpisodeHelp { QUIET_SPACE, FEWER_WORDS, CALM_MODE, MUSIC_OR_SOUNDS, CHILD_ASKED_HUG, SNACK_OR_WATER, TIME, FAVOURITE_THING, OTHER }

object EpisodeCodec {
    fun <E : Enum<E>> encode(items: Collection<E>): String = items.joinToString(",") { it.name }

    inline fun <reified E : Enum<E>> decode(text: String): List<E> =
        text.split(',').mapNotNull { key -> enumValues<E>().firstOrNull { it.name == key.trim() } }
}

/** Counts across journal entries: which triggers and helpers show up most. */
object EpisodeSummary {
    const val NOTE_MAX = 300
    val MINUTE_CHOICES = listOf(5, 10, 20, 30)

    fun <E : Enum<E>> top(lists: List<List<E>>, limit: Int = 3): List<Pair<E, Int>> =
        lists.flatten().groupingBy { it }.eachCount().entries
            .sortedWith(compareByDescending<Map.Entry<E, Int>> { it.value }.thenBy { it.key.ordinal })
            .take(limit).map { it.key to it.value }
}
