package com.turtlenook.app

import com.turtlenook.app.domain.EpisodeCodec
import com.turtlenook.app.domain.EpisodeSummary
import com.turtlenook.app.domain.EpisodeTrigger
import org.junit.Assert.assertEquals
import org.junit.Test

class EpisodeSummaryTest {
    @Test fun codecRoundTripsAndIgnoresUnknownKeys() {
        val text = EpisodeCodec.encode(listOf(EpisodeTrigger.NOISE, EpisodeTrigger.TIRED))
        assertEquals(listOf(EpisodeTrigger.NOISE, EpisodeTrigger.TIRED), EpisodeCodec.decode<EpisodeTrigger>(text))
        assertEquals(listOf(EpisodeTrigger.NOISE), EpisodeCodec.decode<EpisodeTrigger>("NOISE,GONE"))
        assertEquals(emptyList<EpisodeTrigger>(), EpisodeCodec.decode<EpisodeTrigger>(""))
    }

    @Test fun topCountsMostCommonFirst() {
        val lists = listOf(
            listOf(EpisodeTrigger.TIRED, EpisodeTrigger.NOISE),
            listOf(EpisodeTrigger.TIRED),
            listOf(EpisodeTrigger.NOISE, EpisodeTrigger.WAITING),
            listOf(EpisodeTrigger.TIRED),
        )
        assertEquals(
            listOf(EpisodeTrigger.NOISE to 2, EpisodeTrigger.TIRED to 3).sortedByDescending { it.second },
            EpisodeSummary.top(lists, 2),
        )
    }
}
