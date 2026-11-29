package com.citylisten.data.text

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TransliterationTest {

    @Test
    fun `transliterates a russian street name`() {
        assertEquals(
            "Ivanovskiy sezd",
            "Ивановский съезд".transliterateCyrillic()
        )
    }

    @Test
    fun `keeps english text unchanged`() {
        val english = "Nizhny Novgorod Kremlin"
        assertEquals(english, english.transliterateCyrillic())
        assertFalse(english.hasCyrillic())
    }

    @Test
    fun `detects cyrillic letters`() {
        assertTrue("Кремль".hasCyrillic())
        assertFalse("Kremlin".hasCyrillic())
    }
}
