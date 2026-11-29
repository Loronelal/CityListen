package com.citylisten.data.repository

import com.citylisten.domain.model.Fact
import com.citylisten.domain.model.FactSource
import com.citylisten.domain.model.GeoPoint
import com.citylisten.domain.model.Place
import com.citylisten.domain.model.PlaceType
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalStoryComposerTest {

    private val composer = LocalStoryComposer()

    @Test
    fun `uses wikipedia facts instead of a generic monument phrase`() {
        val place = Place(
            id = "osm:node/1808680334",
            name = "Ю. А. Гагарину",
            type = PlaceType.MONUMENT,
            location = GeoPoint(56.3280567, 43.8553248),
            facts = listOf(
                Fact("Вид памятника: бюст", FactSource.OSM),
                Fact(
                    "Юрий Алексеевич Гагарин — первый человек, совершивший полёт в космос.",
                    FactSource.WIKIPEDIA
                )
            )
        )

        val story = composer.compose(place, "ru")

        assertTrue(story.text.contains("Гагарин"))
        assertTrue(story.text.contains("первый человек"))
        assertFalse(story.text.startsWith("Вы находитесь у места"))
        assertTrue(story.isLocalFallback)
        assertTrue(story.text.length <= LocalStoryComposer.MAX_TEXT_LENGTH)
    }

    @Test
    fun `address fallback mentions the district and city`() {
        val place = Place(
            id = "address:улица Ярошенко, Нижний Новгород",
            name = "улица Ярошенко, Нижний Новгород",
            type = PlaceType.BUILDING,
            location = GeoPoint(56.32, 43.94),
            facts = listOf(Fact("Адрес: улица Ярошенко", FactSource.OSM)),
            tags = mapOf(
                "addr:city" to "Нижний Новгород",
                "addr:district" to "Московский район"
            )
        )

        val story = composer.compose(place, "ru")

        assertTrue(story.text.contains("Московский район"))
        assertTrue(story.text.contains("Нижний Новгород"))
        assertTrue(story.isLocalFallback)
    }

    @Test
    fun `composes english text when english is requested`() {
        val place = Place(
            id = "osm:node/1",
            name = "City Park",
            type = PlaceType.PARK,
            location = GeoPoint(56.0, 43.0)
        )

        val story = composer.compose(place, "en")

        assertTrue(story.text.startsWith("You are at City Park"))
        assertTrue(story.text.contains("park"))
        assertTrue(story.language == "en")
    }

    @Test
    fun `english fallback does not leak russian facts or names`() {
        val place = Place(
            id = "osm:relation/2906868",
            name = "Мемориальная стена",
            type = PlaceType.MONUMENT,
            location = GeoPoint(56.3287, 44.0020),
            facts = listOf(
                Fact(
                    "«Горьковчане в Великой Отечественной войне» — мемориал.",
                    FactSource.WIKIPEDIA
                ),
                Fact("Вид памятника: стена", FactSource.OSM)
            )
        )

        val story = composer.compose(place, "en")

        assertFalse(story.text.any { it in '\u0400'..'\u04FF' })
        assertFalse(story.title.any { it in '\u0400'..'\u04FF' })
        assertTrue(story.text.contains("monument"))
        assertTrue(story.language == "en")
    }
}
