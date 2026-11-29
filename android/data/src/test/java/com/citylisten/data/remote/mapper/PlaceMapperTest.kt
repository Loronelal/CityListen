package com.citylisten.data.remote.mapper

import com.citylisten.data.remote.dto.OverpassElementDto
import com.citylisten.domain.model.GeoPoint
import com.citylisten.domain.model.Place
import com.citylisten.domain.model.PlaceType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaceMapperTest {

    @Test
    fun `maps a named memorial with concrete facts`() {
        val element = OverpassElementDto(
            type = "node",
            id = 1808680334,
            lat = 56.3280567,
            lon = 43.8553248,
            tags = mapOf(
                "historic" to "memorial",
                "memorial" to "bust",
                "memorial:subject" to "Юрий Алексеевич Гагарин",
                "name" to "Ю. А. Гагарину"
            )
        )

        val place = element.toPlace()

        assertNotNull(place)
        assertEquals("osm:node/1808680334", place!!.id)
        assertEquals("Ю. А. Гагарину", place.name)
        assertEquals(PlaceType.MONUMENT, place.type)
        assertEquals(56.3280567, place.location.latitude, 0.0000001)
        assertTrue(place.facts.any { it.text == "Вид памятника: бюст" })
        assertTrue(place.facts.any { it.text == "Кому посвящён: Юрий Алексеевич Гагарин" })
        assertEquals(0, place.priority())
    }

    @Test
    fun `maps a college with its official name and type`() {
        val element = OverpassElementDto(
            type = "relation",
            id = 8350277,
            center = com.citylisten.data.remote.dto.OverpassCenterDto(56.3258753, 43.9479073),
            tags = mapOf(
                "amenity" to "college",
                "name" to "Нижегородский Губернский колледж",
                "official_name" to "ГБПОУ «Нижегородский Губернский колледж»",
                "operator" to "ГБПОУ НГК"
            )
        )

        val place = element.toPlace()

        assertNotNull(place)
        assertEquals(PlaceType.BUILDING, place!!.type)
        assertTrue(place.facts.any { it.text == "Тип: колледж" })
        assertTrue(place.facts.any { it.text.startsWith("Полное название:") })
    }

    @Test
    fun `english mapping prefers the english name and english fact labels`() {
        val element = OverpassElementDto(
            type = "way",
            id = 219812603,
            center = com.citylisten.data.remote.dto.OverpassCenterDto(56.32889, 44.0025),
            tags = mapOf(
                "historic" to "memorial",
                "memorial" to "obelisk",
                "memorial:subject" to "Минину и Пожарскому",
                "name" to "Обелиск Минину и Пожарскому",
                "name:en" to "Obelisk to Minin and Pozharsky"
            )
        )

        val place = element.toPlace("en")

        assertNotNull(place)
        assertEquals("Obelisk to Minin and Pozharsky", place!!.name)
        assertTrue(place.facts.any { it.text == "Memorial type: obelisk" })
        assertTrue(place.facts.none { it.text.startsWith("Вид памятника:") })
    }

    @Test
    fun `maps an institution with type and opening hours`() {
        val element = OverpassElementDto(
            type = "way",
            id = 42,
            center = com.citylisten.data.remote.dto.OverpassCenterDto(56.32, 43.94),
            tags = mapOf(
                "amenity" to "hospital",
                "name" to "Городская больница № 4",
                "name:en" to "City Hospital No. 4",
                "opening_hours" to "24/7",
                "building:levels" to "5"
            )
        )

        val place = element.toPlace("en")

        assertNotNull(place)
        assertEquals("City Hospital No. 4", place!!.name)
        assertTrue(place.facts.any { it.text == "Type: hospital" })
        assertTrue(place.facts.any { it.text == "Opening hours: 24/7" })
        assertTrue(place.facts.any { it.text == "Floors: 5" })
    }

    @Test
    fun `ignores unnamed elements`() {
        val element = OverpassElementDto(
            type = "node",
            id = 1,
            lat = 56.0,
            lon = 43.0,
            tags = mapOf("historic" to "memorial")
        )

        assertNull(element.toPlace())
    }

    @Test
    fun `uses center coordinates for ways`() {
        val element = OverpassElementDto(
            type = "way",
            id = 42,
            center = com.citylisten.data.remote.dto.OverpassCenterDto(56.3, 43.9),
            tags = mapOf("leisure" to "park", "name" to "Парк")
        )

        val place = element.toPlace()

        assertNotNull(place)
        assertEquals(PlaceType.PARK, place!!.type)
        assertEquals(56.3, place.location.latitude, 0.0000001)
    }

    @Test
    fun `nearby park outranks a monument a block away`() {
        val origin = GeoPoint(56.3108606, 43.9334479)
        val park = Place(
            id = "osm:way/1",
            name = "Парк имени 1 Мая",
            type = PlaceType.PARK,
            location = GeoPoint(56.3109000, 43.9335000),
            tags = mapOf("leisure" to "park")
        )
        val monument = Place(
            id = "osm:node/2",
            name = "В. И. Ленину",
            type = PlaceType.MONUMENT,
            location = GeoPoint(56.3118000, 43.9334479),
            tags = mapOf("historic" to "memorial")
        )

        assertTrue(park.rankScore(origin) < monument.rankScore(origin))
    }

    @Test
    fun `monument at the walker outranks a park across the street`() {
        val origin = GeoPoint(56.3108606, 43.9334479)
        val monument = Place(
            id = "osm:node/2",
            name = "В. И. Ленину",
            type = PlaceType.MONUMENT,
            location = origin,
            tags = mapOf("historic" to "memorial")
        )
        val park = Place(
            id = "osm:way/1",
            name = "Парк имени 1 Мая",
            type = PlaceType.PARK,
            location = GeoPoint(56.3118000, 43.9334479),
            tags = mapOf("leisure" to "park")
        )

        assertTrue(monument.rankScore(origin) < park.rankScore(origin))
    }

    @Test
    fun `a place with an article outranks a plain place at the same distance`() {
        val origin = GeoPoint(56.3108606, 43.9334479)
        val plain = Place(
            id = "osm:relation/1",
            name = "Мемориальная стена",
            type = PlaceType.MONUMENT,
            location = GeoPoint(56.3111000, 43.9334479),
            tags = mapOf("historic" to "memorial")
        )
        val withArticle = plain.copy(
            id = "osm:way/2",
            name = "Обелиск Минину и Пожарскому",
            tags = mapOf(
                "historic" to "memorial",
                "wikipedia" to "ru:Обелиск в честь Минина и Пожарского"
            )
        )

        assertTrue(withArticle.rankScore(origin) < plain.rankScore(origin))
    }

    @Test
    fun `park in front still beats a distant monument with an article`() {
        val origin = GeoPoint(56.3108606, 43.9334479)
        val park = Place(
            id = "osm:way/1",
            name = "Парк имени 1 Мая",
            type = PlaceType.PARK,
            location = GeoPoint(56.3109000, 43.9335000),
            tags = mapOf("leisure" to "park")
        )
        val monument = Place(
            id = "osm:node/2",
            name = "В. И. Ленину",
            type = PlaceType.MONUMENT,
            location = GeoPoint(56.3118000, 43.9334479),
            tags = mapOf(
                "historic" to "memorial",
                "wikipedia" to "ru:Памятник Ленину в Нижнем Новгороде"
            )
        )

        assertTrue(park.rankScore(origin) < monument.rankScore(origin))
    }
}
