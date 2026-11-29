package com.citylisten.data.repository

import com.citylisten.data.remote.api.OverpassApi
import com.citylisten.data.remote.api.WikipediaApi
import com.citylisten.data.remote.dto.WikipediaGeoSearchItemDto
import com.citylisten.data.remote.dto.WikipediaSummaryDto
import com.citylisten.data.remote.mapper.priority
import com.citylisten.data.remote.mapper.rankScore
import com.citylisten.data.remote.mapper.toPlace
import com.citylisten.data.remote.safeApiCall
import com.citylisten.domain.model.Fact
import com.citylisten.domain.model.FactSource
import com.citylisten.domain.model.GeoPoint
import com.citylisten.domain.model.Place
import com.citylisten.domain.model.PlaceType
import com.citylisten.domain.repository.PlaceRepository
import com.citylisten.domain.result.DomainResult
import java.io.IOException
import java.net.URLEncoder
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Репозиторий мест, который находит ближайшие объекты через Overpass и обогащает их данными Wikipedia.
 */
@Singleton
class PlaceRepositoryImpl @Inject constructor(
    private val overpassApi: OverpassApi,
    private val wikipediaApi: WikipediaApi
) : PlaceRepository {

    /**
     * Находит ближайшие места, достойные истории, объединяя результаты Overpass и Wikipedia
     * и ранжируя их по близости и значимости.
     */
    override suspend fun findNearby(
        point: GeoPoint,
        radiusMeters: Int,
        language: String
    ): List<Place> {
        val lang = language.take(2).lowercase().ifBlank { DEFAULT_LANGUAGE }
        var lastError: Throwable? = null
        var overpassResponded = false
        var overpassPlaces: List<Place> = emptyList()

        val query = buildOverpassQuery(point, radiusMeters)
        for (endpoint in OVERPASS_ENDPOINTS) {
            when (val result = safeApiCall { overpassApi.query(endpoint, query) }) {
                is DomainResult.Success -> {
                    overpassResponded = true
                    overpassPlaces = result.data.elements
                        .mapNotNull { it.toPlace(lang) }
                        .distinctBy { it.id }
                    if (overpassPlaces.isNotEmpty()) break
                }
                is DomainResult.Failure -> lastError =
                    result.error.cause ?: IOException(result.error.message)
            }
        }

        // Wikipedia geosearch is not only a fallback for overloaded Overpass
        // mirrors. It is also the quality signal: a place with an article gets
        // a concrete story instead of generic filler. Match Overpass objects to
        // their articles and keep article-only places as additional candidates.
        val wikiItems = findWikipediaItems(point, lang, radiusMeters)
        val matchedTitles = mutableSetOf<String>()
        val matchedPlaces = overpassPlaces.map { place ->
            val existing = place.tags["wikipedia"]
            if (existing != null) {
                matchedTitles += existing.substringAfter(':')
                return@map place
            }
            val article = wikiItems.firstOrNull { matchesArticle(place, it) }
                ?: return@map place
            matchedTitles += article.title
            place.copy(
                tags = place.tags + ("wikipedia" to "$lang:${article.title}")
            )
        }
        val articleOnlyPlaces = wikiItems
            .filterNot { it.title in matchedTitles }
            .map { it.toPlace(lang) }

        val places = (matchedPlaces + articleOnlyPlaces)
            .distinctBy { it.id }
            .sortedWith(
                compareBy<Place> { it.rankScore(point) }
                    .thenBy { it.priority() }
            )
            .take(MAX_PLACES)

        if (places.isNotEmpty()) return places

        // A successful Overpass response with no named objects is not a network
        // error: the walker is simply in a place without a known story. Return
        // an empty list so the UI can show the honest "no places nearby" hint.
        if (overpassResponded) return emptyList()

        throw lastError ?: IOException("Не удалось найти места рядом")
    }

    /**
     * Обогащает место текстом из Wikipedia, а для мест только с адресом добавляет контекст города.
     */
    override suspend fun enrich(place: Place, language: String): Place {
        val lang = language.take(2).lowercase().ifBlank { DEFAULT_LANGUAGE }
        if (place.id.startsWith(ADDRESS_PREFIX)) {
            return enrichAddress(place, lang)
        }

        val summary = findSummary(place, lang) ?: return place
        val extract = summary.extract.trim()
        if (extract.length < MIN_FACT_LENGTH) return place

        return place.copy(
            name = place.name?.takeIf { it.isNotBlank() } ?: summary.title,
            facts = place.facts + Fact(extract, FactSource.WIKIPEDIA)
        )
    }

    private suspend fun enrichAddress(place: Place, language: String): Place {
        val street = place.tags["addr:street"]?.takeIf { it.isNotBlank() }
        val city = place.tags["addr:city"]?.takeIf { it.isNotBlank() }

        val streetSummary = if (street != null) {
            searchSummary(
                query = listOfNotNull(street, city).joinToString(" "),
                expectedName = street,
                language = language
            )
        } else {
            null
        }
        if (streetSummary != null) {
            return place.copy(
                facts = place.facts + Fact(
                    "Улица: ${streetSummary.extract.trim()}",
                    FactSource.WIKIPEDIA
                )
            )
        }

        // No article about the street: add short city context so the story is
        // not just a bare address line.
        val citySummary = city?.let { summary(language, it) } ?: return place
        val extract = citySummary.extract.trim()
        if (extract.length < MIN_FACT_LENGTH) return place
        return place.copy(
            facts = place.facts + Fact("Город: $extract", FactSource.WIKIPEDIA)
        )
    }

    private suspend fun findSummary(place: Place, language: String): WikipediaSummaryDto? {
        val wikiTag = place.tags["wikipedia"]
        if (wikiTag != null) {
            val (tagLanguage, title) = splitWikiTag(wikiTag)
            if (tagLanguage == language) {
                summary(language, title)?.let { return it }
            }
        }

        val wikidataId = place.tags["wikidata"]
        if (wikidataId != null) {
            val title = wikidataTitle(wikidataId, language)
            if (title != null) {
                summary(language, title)?.let { return it }
            }
        }

        searchSummary(place, language)?.let { return it }
        geoSummary(place, language)?.let { return it }

        // Last resort: an article in another language. The LLM can translate it,
        // and local composition still has something concrete to say.
        if (wikiTag != null) {
            val (tagLanguage, title) = splitWikiTag(wikiTag)
            if (tagLanguage != language) {
                return summary(tagLanguage, title)
            }
        }
        return null
    }

    private suspend fun searchSummary(
        place: Place,
        language: String
    ): WikipediaSummaryDto? {
        val name = place.name?.takeIf { it.isNotBlank() } ?: return null
        val query = buildString {
            append(name)
            place.tags["addr:city"]?.takeIf { it.isNotBlank() }?.let {
                append(' ')
                append(it)
            }
        }
        return searchSummary(query, name, language)
    }

    private suspend fun searchSummary(
        query: String,
        expectedName: String,
        language: String
    ): WikipediaSummaryDto? {
        val url = "https://$language.wikipedia.org/w/api.php" +
            "?action=query&list=search&srsearch=${encode(query)}" +
            "&srlimit=5&format=json"
        val items = when (val result = safeApiCall { wikipediaApi.search(url) }) {
            is DomainResult.Success -> result.data.query?.search.orEmpty()
            is DomainResult.Failure -> return null
        }
        val best = items.firstOrNull { titleMatches(expectedName, it.title) } ?: return null
        return summary(language, best.title)
    }

    private suspend fun geoSummary(place: Place, language: String): WikipediaSummaryDto? {
        val url = "https://$language.wikipedia.org/w/api.php" +
            "?action=query&list=geosearch" +
            "&gscoord=${place.location.latitude}%7C${place.location.longitude}" +
            "&gsradius=$GEO_SEARCH_RADIUS_METERS&gslimit=5&format=json"
        val items = when (val result = safeApiCall { wikipediaApi.geoSearch(url) }) {
            is DomainResult.Success -> result.data.query?.geosearch.orEmpty()
            is DomainResult.Failure -> emptyList()
        }
        val match = items
            .sortedBy { it.dist }
            .firstOrNull { titleMatches(place.name.orEmpty(), it.title) }
            ?: return null
        return summary(language, match.title)
    }

    private suspend fun findWikipediaItems(
        point: GeoPoint,
        language: String,
        radiusMeters: Int
    ): List<WikipediaGeoSearchItemDto> {
        val radius = radiusMeters.coerceIn(MIN_WIKI_RADIUS, MAX_WIKI_RADIUS)
        val url = "https://$language.wikipedia.org/w/api.php" +
            "?action=query&list=geosearch" +
            "&gscoord=${point.latitude}%7C${point.longitude}" +
            "&gsradius=$radius&gslimit=$MAX_WIKI_RESULTS&format=json"
        val items = when (val result = safeApiCall { wikipediaApi.geoSearch(url) }) {
            is DomainResult.Success -> result.data.query?.geosearch.orEmpty()
            is DomainResult.Failure -> return emptyList()
        }
        return items.filter { it.dist <= radius }
    }

    private fun WikipediaGeoSearchItemDto.toPlace(language: String): Place {
        val placeType = inferType(title)
        val tags = buildMap {
            put("wikipedia", "$language:$title")
            when (placeType) {
                PlaceType.MONUMENT -> put("historic", "memorial")
                PlaceType.PARK -> put("leisure", "park")
                else -> put("tourism", "attraction")
            }
        }
        return Place(
            id = "wiki:$pageid",
            name = title,
            type = placeType,
            location = GeoPoint(lat, lon),
            tags = tags
        )
    }

    private fun inferType(title: String): PlaceType {
        val lower = title.lowercase()
        return when {
            MONUMENT_WORDS.any { lower.contains(it) } -> PlaceType.MONUMENT
            PARK_WORDS.any { lower.contains(it) } -> PlaceType.PARK
            STREET_WORDS.any { lower.contains(it) } -> PlaceType.STREET
            CAFE_WORDS.any { lower.contains(it) } -> PlaceType.CAFE
            else -> PlaceType.BUILDING
        }
    }

    private suspend fun wikidataTitle(wikidataId: String, language: String): String? {
        val url = "https://www.wikidata.org/w/api.php" +
            "?action=wbgetentities&ids=${encode(wikidataId)}&props=sitelinks&format=json"
        return when (val result = safeApiCall { wikipediaApi.wikidataEntity(url) }) {
            is DomainResult.Success -> result.data.entities[wikidataId]
                ?.sitelinks
                ?.get("${language}wiki")
                ?.title
                ?.takeIf { it.isNotBlank() }
            is DomainResult.Failure -> null
        }
    }

    private suspend fun summary(language: String, title: String): WikipediaSummaryDto? {
        val url = "https://$language.wikipedia.org/api/rest_v1/page/summary/${encode(title)}"
        val summary = when (val result = safeApiCall { wikipediaApi.summary(url) }) {
            is DomainResult.Success -> result.data
            is DomainResult.Failure -> return null
        }
        if (summary.type == "disambiguation") return null
        if (summary.extract.isBlank()) return null
        return summary
    }

    private fun splitWikiTag(tag: String): Pair<String, String> {
        val separator = tag.indexOf(':')
        if (separator <= 0) return DEFAULT_LANGUAGE to tag
        return tag.substring(0, separator).lowercase() to tag.substring(separator + 1)
    }

    private fun titleMatches(name: String, title: String): Boolean {
        val nameTokens = tokens(name)
        val titleTokens = tokens(title)
        if (nameTokens.isEmpty() || titleTokens.isEmpty()) return false
        return nameTokens.any { nameToken ->
            titleTokens.any { titleToken ->
                nameToken == titleToken ||
                    (
                        nameToken.length >= MIN_STEM_LENGTH &&
                            titleToken.length >= MIN_STEM_LENGTH &&
                            (nameToken.startsWith(titleToken) || titleToken.startsWith(nameToken))
                        )
            }
        }
    }

    /**
     * Одного совпадения названий недостаточно: «Администрация Нижнего Новгорода» и
     * «Михайло-Архангельский собор (Нижний Новгород)» содержат название города, но
     * являются разными объектами. Статья также должна находиться рядом с самим местом.
     */
    private fun matchesArticle(
        place: Place,
        item: WikipediaGeoSearchItemDto
    ): Boolean {
        if (!titleMatches(place.name.orEmpty(), item.title)) return false
        val articlePoint = GeoPoint(item.lat, item.lon)
        return place.location.distanceTo(articlePoint) <= ARTICLE_MATCH_RADIUS_METERS
    }

    private fun tokens(value: String): List<String> = value
        .lowercase()
        .replace(Regex("[^\\p{L}\\p{N}]+"), " ")
        .split(' ')
        .map { it.trim() }
        .filter { it.length >= MIN_TOKEN_LENGTH && it !in STOP_WORDS }

    private fun buildOverpassQuery(point: GeoPoint, radiusMeters: Int): String {
        val around = "around:$radiusMeters,${point.latitude},${point.longitude}"
        return """
            [out:json][timeout:15];
            (
              nwr($around)["name"]["tourism"~"^(attraction|museum|monument|viewpoint|gallery|zoo|theme_park|artwork)$"];
              nwr($around)["name"]["historic"];
              nwr($around)["name"]["leisure"~"^(park|garden|nature_reserve)$"];
              nwr($around)["name"]["amenity"~"^(place_of_worship|theatre|library|townhall|marketplace|university|college|school|hospital|clinic|doctors|kindergarten|community_centre|police|fire_station|post_office|courthouse)$"];
              nwr($around)["name"]["building"~"^(college|university|school|hospital|kindergarten)$"];
              nwr($around)["name"]["building"]["wikidata"];
            );
            out center 60;
        """.trimIndent()
    }

    private fun encode(value: String): String =
        URLEncoder.encode(value, "UTF-8").replace("+", "%20")

    companion object {
        private const val DEFAULT_LANGUAGE = "ru"
        private const val ADDRESS_PREFIX = "address:"
        private const val GEO_SEARCH_RADIUS_METERS = 150.0
        private const val MIN_WIKI_RADIUS = 100
        private const val MAX_WIKI_RADIUS = 300
        private const val MAX_WIKI_RESULTS = 10
        private const val MAX_PLACES = 5
        private const val MIN_FACT_LENGTH = 40
        private const val MIN_TOKEN_LENGTH = 3
        private const val MIN_STEM_LENGTH = 4
        private const val ARTICLE_MATCH_RADIUS_METERS = 150.0

        private val STOP_WORDS = setOf(
            "улица", "проспект", "площадь", "переулок", "бульвар", "шоссе",
            "набережная", "дом", "город", "имени", "памятник", "бюст",
            "монумент", "парк", "сад", "сквер", "станция", "метро", "вокзал",
            "the", "and", "park", "street", "square", "monument"
        )

        private val MONUMENT_WORDS = listOf(
            "памятник", "монумент", "бюст", "мемориал", "обелиск", "стела",
            "memorial", "monument", "bust"
        )
        private val PARK_WORDS = listOf("парк", "сад", "сквер", "park", "garden")
        private val STREET_WORDS = listOf(
            "улица", "проспект", "площадь", "переулок", "бульвар", "шоссе",
            "набережная", "street", "avenue", "square"
        )
        private val CAFE_WORDS = listOf("кафе", "ресторан", "кофейня", "cafe", "restaurant")

        private val OVERPASS_ENDPOINTS = listOf(
            "https://maps.mail.ru/osm/tools/overpass/api/interpreter",
            "https://overpass.private.coffee/api/interpreter",
            "https://overpass.kumi.systems/api/interpreter",
            "https://overpass-api.de/api/interpreter"
        )
    }
}
