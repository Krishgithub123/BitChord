package com.music.bitchord.data.lyrics

import com.music.bitchord.data.lyrics.KuGou.stripCredits
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class LyricsOffsetAndMatchTest {

    @Test
    fun lrcLibParseHonorsPositiveAndNegativeOffsetTags() {
        val earlier = LrcLib.parseLrc(
            """
            [offset:+1500]
            [00:10.00]First line
            [00:12.50]Second line
            [bg:<00:13.00>(echo)<00:14.00>]
            """.trimIndent(),
        ).filterNot { it.isGap }
        assertEquals(8_500L, earlier[0].timeMs)
        assertEquals(11_000L, earlier[1].timeMs)
        assertEquals(11_500L, earlier[1].background?.timeMs)
        assertEquals(11_500L, earlier[1].background?.words?.first()?.startMs)

        val later = LrcLib.parseLrc(
            """
            [offset:-1200]
            [00:05.00]Delayed line
            """.trimIndent(),
        ).filterNot { it.isGap }
        assertEquals(6_200L, later.single().timeMs)

        val clamped = LrcLib.parseLrc(
            """
            [offset:+5000]
            [00:01.00]Clamped line
            """.trimIndent(),
        ).filterNot { it.isGap }
        assertEquals(0L, clamped.single().timeMs)
    }

    @Test
    fun enhancedLrcAppliesOffsetAndStartsAtFirstWord() {
        val lines = EnhancedLrc.parse(
            """
            [offset:-500]
            [00:08.00]<00:09.20>Hello <00:09.70>world
            """.trimIndent(),
        )
        val line = lines.single { !it.isGap }
        assertEquals(9_700L, line.timeMs)
        assertEquals(9_700L, line.words.first().startMs)
        assertEquals(10_200L, line.words.last().startMs)
    }

    @Test
    fun kuGouStripCreditsPreservesOffsetHeader() {
        val raw = """
            [offset:-750]
            [00:00.00]Lyricist: Test
            [00:10.00]Real lyric line
        """.trimIndent()
        val parsed = LrcLib.parseLrc(raw.stripCredits())
        assertEquals(10_750L, parsed.single { !it.isGap }.timeMs)
    }

    @Test
    fun lrcLibRejectsMismatchedDurationsAndPicksClosestWithinTolerance() {
        val mismatched = JsonArray(
            listOf(
                buildJsonObject {
                    put("duration", 240.0)
                    put("syncedLyrics", "[00:10.00]Wrong cut")
                },
                buildJsonObject {
                    put("duration", 0.0)
                    put("syncedLyrics", "[00:10.00]Unknown duration")
                },
            ),
        )
        assertNull(LrcLib.selectBestSearchHit(mismatched, seconds = 210))

        val candidates = JsonArray(
            listOf(
                buildJsonObject {
                    put("duration", 214.0)
                    put("syncedLyrics", "[00:10.00]Further")
                },
                buildJsonObject {
                    put("duration", 211.0)
                    put("syncedLyrics", "[00:10.00]Closest")
                },
                buildJsonObject {
                    put("duration", 230.0)
                    put("syncedLyrics", "[00:10.00]Too far")
                },
            ),
        )
        assertEquals("[00:10.00]Closest", LrcLib.selectBestSearchHit(candidates, seconds = 210))
    }

    @Test
    fun kuGouSelectCandidatePrefersClosestDurationWithinTolerance() {
        val wrong = KuGou.Candidate(id = "1", accesskey = "a", duration = 240_000L)
        val ok = KuGou.Candidate(id = "2", accesskey = "b", duration = 213_000L)
        val best = KuGou.Candidate(id = "3", accesskey = "c", duration = 209_000L)

        assertEquals(best, KuGou.selectCandidate(listOf(wrong, ok, best), seconds = 210))
        assertNull(KuGou.selectCandidate(listOf(wrong), seconds = 210))
    }

    @Test
    fun ttmlWordSyncedLineStartsAtFirstWord() {
        val xml = """
            <tt xmlns="http://www.w3.org/ns/ttml">
              <body>
                <div>
                  <p begin="00:10.000" end="00:15.000">
                    <span begin="00:11.200" end="00:11.800">Hello </span>
                    <span begin="00:11.800" end="00:12.500">world</span>
                  </p>
                </div>
              </body>
            </tt>
        """.trimIndent()
        val line = TtmlLyrics.parse(xml).single { !it.isGap }
        assertEquals(11_200L, line.timeMs)
    }
}
