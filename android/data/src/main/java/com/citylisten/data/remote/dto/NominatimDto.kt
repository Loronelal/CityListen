package com.citylisten.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Ответ обратного геокодирования Nominatim с отображаемым именем и структурированным адресом.
 */
@Serializable
data class NominatimResponseDto(
    @SerialName("display_name") val displayName: String = "",
    val address: NominatimAddressDto? = null,
    val error: String? = null
)

/**
 * Структурированные компоненты адреса, возвращаемые Nominatim.
 */
@Serializable
data class NominatimAddressDto(
    val road: String? = null,
    val pedestrian: String? = null,
    @SerialName("house_number") val houseNumber: String? = null,
    val city: String? = null,
    val town: String? = null,
    val village: String? = null,
    val municipality: String? = null,
    val suburb: String? = null,
    @SerialName("city_district") val cityDistrict: String? = null,
    val historic: String? = null,
    val tourism: String? = null,
    val leisure: String? = null,
    val amenity: String? = null,
    val shop: String? = null,
    val office: String? = null
)
