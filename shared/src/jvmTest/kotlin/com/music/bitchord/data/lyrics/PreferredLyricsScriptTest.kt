package com.music.bitchord.data.lyrics

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PreferredLyricsScriptTest {
    @Test
    fun allowsEnglishHinglishAndDevanagari() {
        assertFalse(LyricsTranslation.hasDisallowedScript("Tere Bina Na Guzara E"))
        assertFalse(LyricsTranslation.hasDisallowedScript("I'm right here, 2026! (oh-yeah)"))
        assertFalse(LyricsTranslation.hasDisallowedScript("हर सुकून मुझको मिला, तुमसे"))
        assertFalse(LyricsTranslation.hasDisallowedScript("Baby हर पल तू रहा।"))
    }

    @Test
    fun flagsPunjabiUrduAndOtherScripts() {
        assertTrue(LyricsTranslation.hasDisallowedScript("ਮੋਰਾਂ ਵਰਗੀ ਤੋਰਾਂ ਤੁਰਦੀ, ਹਿਰਨੀ ਵਰਗੀਏ, ਕੁੜੀਏ ਨੀ"))
        assertTrue(LyricsTranslation.hasDisallowedScript("تیرے بنا نہ گزارا اے"))
        assertTrue(LyricsTranslation.hasDisallowedScript("கண்ணே கலைமானே"))
        assertTrue(LyricsTranslation.hasDisallowedScript("사랑해 너를 기억해"))
        assertTrue(LyricsTranslation.hasDisallowedScript("Baby ਮੈਂ ਤੈਨੂੰ ਪਿਆਰ ਕਰਦਾ ਹਾਂ"))
    }

    @Test
    fun checksBackgroundVocalsToo() {
        val lines = listOf(
            LyricLine(
                timeMs = 0L,
                text = "Tere bina",
                background = LyricLine(timeMs = 1_000L, text = "ਮੋਰਾਂ ਵਰਗੀ"),
            ),
        )
        assertTrue(LyricsTranslation.hasDisallowedScript(lines))
    }

    @Test
    fun stripsTransliterationDiacriticsCleanly() {
        assertEquals(
            "Moran varagi toran turadi, hirani varagi'e, kuri'e ni",
            LyricsTranslation.stripLatinDiacritics("Mōrāṁ varagī tōrāṁ turadī, hiranī varagī'ē, kuṛī'ē nī"),
        )
        assertEquals(
            "Baby main tainu pi'ara karada han",
            LyricsTranslation.stripLatinDiacritics("Baby maiṁ tainū pi'āra karadā hāṁ"),
        )
        assertEquals(
            "tire bana na guzara aye",
            LyricsTranslation.stripLatinDiacritics("tire bana na guzara aye"),
        )
    }
}
