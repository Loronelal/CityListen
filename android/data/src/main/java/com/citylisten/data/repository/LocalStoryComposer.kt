package com.citylisten.data.repository

import com.citylisten.domain.model.FactSource
import com.citylisten.domain.model.Place
import com.citylisten.domain.model.PlaceType
import com.citylisten.domain.model.Story
import java.time.Instant
import javax.inject.Inject

/**
 * Собирает историю из фактов Wikipedia/OSM без участия LLM.
 *
 * Используется как запасной вариант, когда сервис историй недоступен. Он сохраняет
 * полезность основного сценария прогулки: если факты о месте загружены, повествование
 * остаётся содержательным. Текст не придумывает даты и события.
 */
class LocalStoryComposer @Inject constructor() {

    /**
     * Составляет локализованную запасную историю из фактов места, полученных из OSM и Wikipedia.
     */
    fun compose(place: Place, language: String): Story {
        val english = language.startsWith("en")
        val rawName = place.name?.takeIf { it.isNotBlank() }
        val name = rawName?.takeIf { !english || !it.hasCyrillic() }
            ?: if (english) "this place" else "это место"
        val wikipedia = place.facts
            .filter {
                it.source == FactSource.WIKIPEDIA &&
                    (!english || !it.text.hasCyrillic())
            }
            .joinToString(" ") { it.text }
        val address = place.facts
            .firstOrNull { it.text.startsWith(ADDRESS_PREFIX) || it.text.startsWith(EN_ADDRESS_PREFIX) }
            ?.text
            ?.substringAfter(':')
            ?.trim()
        val osmFacts = place.facts
            .filter {
                it.source != FactSource.WIKIPEDIA &&
                    !it.text.startsWith(ADDRESS_PREFIX) &&
                    !it.text.startsWith(EN_ADDRESS_PREFIX) &&
                    !it.text.startsWith(CITY_PREFIX) &&
                    !it.text.startsWith(EN_CITY_PREFIX) &&
                    (!english || !it.text.hasCyrillic())
            }
            .joinToString(" ") { it.text }

        val body = when {
            wikipedia.isNotBlank() -> wikipedia
            osmFacts.isNotBlank() -> osmFacts
            else -> fallbackBody(place, english, address)
        }
        val opening = when {
            wikipedia.isNotBlank() -> ""
            address != null && place.type == PlaceType.BUILDING ->
                if (english) "You are at $name. " else "Вы находитесь по адресу: $name. "
            place.type == PlaceType.MONUMENT ->
                if (english) "You are at $name. " else "Перед вами — $name. "
            else -> if (english) "You are at $name. " else "Вы находитесь у места «$name». "
        }
        val closing = closingFor(place.type, english)
        val text = clean("$opening$body$closing").takeAtSentence(MAX_TEXT_LENGTH)

        return Story(
            id = "local:${place.id}:$language",
            placeId = place.id,
            title = rawName?.takeIf { !english || !it.hasCyrillic() }
                ?: if (english) "A place in the city" else "Место в городе",
            text = text,
            language = if (english) "en" else "ru",
            createdAt = Instant.now(),
            location = place.location
        )
    }

    private fun fallbackBody(
        place: Place,
        english: Boolean,
        address: String?
    ): String {
        val city = place.tags["addr:city"]?.takeIf {
            it.isNotBlank() && (!english || !it.hasCyrillic())
        }
        val district = place.tags["addr:district"]?.takeIf {
            it.isNotBlank() && (!english || !it.hasCyrillic())
        }
        val location = listOfNotNull(district, city).joinToString(", ")

        if (place.id.startsWith("address:")) {
            return when {
                english && location.isNotBlank() ->
                    "This address is part of $location — one of the everyday points " +
                        "that make up the city's daily routes."
                english ->
                    "This address is one of the everyday points that make up the city's daily routes."
                location.isNotBlank() ->
                    "Этот адрес — часть повседневного маршрута: $location. " +
                        "Здесь начинаются чьи-то утра и заканчиваются длинные дни."
                else ->
                    "Этот адрес — точка на карте города, у которой тоже есть своя история."
            }
        }

        val detail = when {
            place.tags["memorial"] == "bust" ->
                if (english) {
                    "A bust is an intimate kind of monument: it keeps a person close " +
                        "rather than lifting them above the square."
                } else {
                    "Бюст — камерная форма памятника: он держит человека ближе, " +
                        "чем монумент на площади."
                }
            place.tags["memorial"] == "statue" ->
                if (english) {
                    "A statue turns a person or an event into a silhouette that the " +
                        "whole street can read."
                } else {
                    "Статуя превращает человека или событие в силуэт, который читает вся улица."
                }
            place.type == PlaceType.MONUMENT ->
                if (english) {
                    "This monument is a point where the city's memory becomes visible " +
                        "in stone, bronze or concrete."
                } else {
                    "Этот памятник — точка, где память города становится видимой " +
                        "в камне, бронзе или бетоне."
                }
            place.type == PlaceType.PARK ->
                if (english) {
                    "A park is the city's breathing space: trees, paths and benches " +
                        "slow the rhythm down."
                } else {
                    "Парк — дыхание города: деревья, дорожки и скамейки замедляют ритм."
                }
            place.type == PlaceType.STREET ->
                if (english) {
                    "A street is made of houses, trees and people; its character " +
                        "shows up in the details."
                } else {
                    "Улица складывается из домов, деревьев и людей, а её характер " +
                        "проявляется в деталях."
                }
            place.type == PlaceType.CAFE || place.type == PlaceType.SHOP ->
                if (english) {
                    "Small everyday places like this are what make a neighbourhood " +
                        "feel alive."
                } else {
                    "Из таких небольших повседневных мест и складывается живой район."
                }
            else ->
                if (english) {
                    "This building is part of the local streetscape: its facade, " +
                        "windows and proportions keep the memory of the city's building traditions."
                } else {
                    "Это здание — часть местной застройки: его фасад, окна и пропорции " +
                        "сохраняют память о строительных традициях города."
                }
        }

        return if (location.isNotBlank()) {
            if (english) "$detail It stands in $location." else "$detail Это $location."
        } else {
            detail
        }
    }

    private fun closingFor(type: PlaceType, english: Boolean): String = when (type) {
        PlaceType.MONUMENT -> if (english) {
            " Stop for a moment and look at the details — they often say more than a guidebook."
        } else {
            " Остановитесь на минуту и рассмотрите детали — они часто говорят больше путеводителя."
        }
        PlaceType.PARK -> if (english) {
            " Stay here a little longer: the city sounds different among the trees."
        } else {
            " Задержитесь здесь немного — среди деревьев город звучит иначе."
        }
        PlaceType.STREET -> if (english) {
            " Walk a little further: the street reveals itself gradually."
        } else {
            " Пройдитесь немного — улица раскрывается постепенно."
        }
        PlaceType.CAFE, PlaceType.SHOP -> if (english) {
            " Look inside if it is open — everyday places keep their own stories."
        } else {
            " Загляните внутрь, если открыто, — у повседневных мест свои истории."
        }
        PlaceType.BUILDING, PlaceType.UNKNOWN -> if (english) {
            " Look up: the facade and windows keep traces of time."
        } else {
            " Поднимите голову: фасад и окна хранят следы времени."
        }
    }

    private fun clean(text: String): String = text
        .replace("\u0301", "")
        .replace(Regex("\\[\\d+]"), "")
        .replace(Regex("\\s+"), " ")
        .trim()

    private fun String.takeAtSentence(limit: Int): String {
        if (length <= limit) return this
        val cut = lastIndexOf('.', startIndex = limit)
        return if (cut > limit / 2) substring(0, cut + 1) else substring(0, limit)
    }

    companion object {
        const val MAX_TEXT_LENGTH = 1_400
        private const val ADDRESS_PREFIX = "Адрес:"
        private const val CITY_PREFIX = "Город:"
        private const val EN_ADDRESS_PREFIX = "Address:"
        private const val EN_CITY_PREFIX = "City:"
    }
}

private fun String.hasCyrillic(): Boolean = any { it in '\u0400'..'\u04FF' }
