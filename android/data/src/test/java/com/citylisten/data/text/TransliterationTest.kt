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

    @Test
    fun `transliterates uppercase and multi letter characters`() {
        assertEquals("Kreml", "Кремль".transliterateCyrillic())
        assertEquals("Shchuka", "Щука".transliterateCyrillic())
        assertEquals("Yuriy", "Юрий".transliterateCyrillic())
    }

    @Test
    fun `keeps punctuation digits and spaces`() {
        assertEquals(
            "ulitsa Lenina, 1",
            "улица Ленина, 1".transliterateCyrillic()
        )
    }

    @Test
    fun `transliterates ukrainian letters`() {
        assertEquals("Kiyiv", "Київ".transliterateCyrillic())
    }

    @Test
    fun `handles an empty string`() {
        assertEquals("", "".transliterateCyrillic())
        assertFalse("".hasCyrillic())
    }

    @Test
    fun `transliterates the full russian alphabet`() {
        assertEquals(
            "abvgdeezhziyklmnoprstufkhtschshshchyeyuya",
            "абвгдеёжзийклмнопрстуфхцчшщъыьэюя".transliterateCyrillic()
        )
        assertEquals(
            "ABVGDEEZhZIYKLMNOPRSTUFKhTsChShShchYEYuYa",
            "АБВГДЕЁЖЗИЙКЛМНОПРСТУФХЦЧШЩЪЫЬЭЮЯ".transliterateCyrillic()
        )
    }

    @Test
    fun `transliterates the full ukrainian alphabet`() {
        assertEquals(
            "iyiyegIYiYeG",
            "іїєґІЇЄҐ".transliterateCyrillic()
        )
    }
}
