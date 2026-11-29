package com.citylisten.presentation.walk

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.citylisten.domain.model.Address
import com.citylisten.domain.model.Fact
import com.citylisten.domain.model.FactSource
import com.citylisten.domain.model.GeoPoint
import com.citylisten.domain.model.Place
import com.citylisten.domain.model.PlaceType
import com.citylisten.domain.repository.TtsState
import com.citylisten.domain.result.DomainError
import com.citylisten.domain.result.DomainErrorType
import com.citylisten.domain.result.DomainResult
import com.citylisten.domain.result.LocationUnavailableException
import com.citylisten.domain.usecase.DetectNearbyPlaceUseCase
import com.citylisten.domain.usecase.GenerateStoryUseCase
import com.citylisten.domain.usecase.GetAddressUseCase
import com.citylisten.domain.usecase.GetLastStoryUseCase
import com.citylisten.domain.usecase.ObserveLanguageUseCase
import com.citylisten.domain.usecase.ObserveLocationConsentUseCase
import com.citylisten.domain.usecase.SpeakStoryUseCase
import com.citylisten.domain.usecase.StartWalkUseCase
import com.citylisten.presentation.ui.toUiError
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.IOException
import java.net.SocketTimeoutException
import javax.inject.Inject
import kotlin.math.roundToInt

/**
 * Управляет процессом прогулки: отслеживает местоположение пользователя, выполняет его обратное геокодирование,
 * обнаруживает ближайшие места, генерирует их истории и озвучивает их.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class WalkViewModel @Inject constructor(
    private val getLastStory: GetLastStoryUseCase,
    private val observeLocationConsent: ObserveLocationConsentUseCase,
    private val startWalkUseCase: StartWalkUseCase,
    private val getAddress: GetAddressUseCase,
    private val detectNearbyPlace: DetectNearbyPlaceUseCase,
    private val generateStory: GenerateStoryUseCase,
    private val speakStoryUseCase: SpeakStoryUseCase,
    observeLanguage: ObserveLanguageUseCase
) : ViewModel() {

    private val retryTrigger = MutableStateFlow(0)
    private val _locationState = MutableStateFlow(WalkLocationUiState())
    private val _addressState = MutableStateFlow<WalkAddressUiState>(WalkAddressUiState.Idle)
    private val _placeState = MutableStateFlow<WalkPlaceUiState>(WalkPlaceUiState.Idle)
    private var locationJob: Job? = null
    private var addressJob: Job? = null
    private var placeJob: Job? = null
    private var storyJob: Job? = null
    private var lastRequestedPoint: GeoPoint? = null
    private var lastDetectedPoint: GeoPoint? = null
    private var pendingPoint: GeoPoint? = null
    private var pendingAddressFallbackPoint: GeoPoint? = null
    private var lastPlaceId: String? = null
    private var lastAutoPlayedPlaceId: String? = null
    private var language: String = DEFAULT_LANGUAGE
    private var currentLanguage: String? = null

    init {
        viewModelScope.launch {
            observeLanguage().collect { observed ->
                val changed = currentLanguage != null && currentLanguage != observed
                currentLanguage = observed
                language = observed
                if (changed) refreshForLanguage()
            }
        }
    }

    /**
     * Адрес и история генерируются на выбранном языке. Когда
     * пользователь меняет язык во время прогулки, адрес и история на русском
     * не должны оставаться на экране рядом с английскими подписями.
     */
    private fun refreshForLanguage() {
        speakStoryUseCase.stop()
        val point = _locationState.value.point ?: return
        lastRequestedPoint = null
        lastDetectedPoint = null
        lastPlaceId = null
        lastAutoPlayedPlaceId = null
        pendingAddressFallbackPoint = null
        requestAddress(point)
        detectPlace(point)
    }

    /**
     * Последняя сохранённая история и флаг согласия на местоположение.
     */
    val uiState: StateFlow<WalkUiState> = retryTrigger
        .flatMapLatest {
            combine(
                getLastStory(),
                observeLocationConsent()
            ) { story, consent ->
                if (story == null) {
                    WalkUiState.Empty(locationConsent = consent)
                } else {
                    WalkUiState.Content(story = story, locationConsent = consent)
                }
            }
                .onStart { emit(WalkUiState.Loading) }
                .catch { throwable -> emit(WalkUiState.Error(throwable.toWalkError())) }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = WalkUiState.Loading
        )

    /**
     * Текущее состояние прогулки и местоположения.
     */
    val locationState: StateFlow<WalkLocationUiState> = _locationState.asStateFlow()

    /**
     * Текущее состояние обратного геокодирования адреса.
     */
    val addressState: StateFlow<WalkAddressUiState> = _addressState.asStateFlow()

    /**
     * Текущее состояние обнаружения ближайшего места и генерации истории.
     */
    val placeState: StateFlow<WalkPlaceUiState> = _placeState.asStateFlow()

    /**
     * Текущее состояние воспроизведения озвучки.
     */
    val narrationState: StateFlow<TtsState> = speakStoryUseCase.observeState()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = TtsState.IDLE
        )

    /**
     * Озвучивает текущую готовую или последнюю показанную историю.
     */
    fun playStory() {
        val story = when (val placeState = _placeState.value) {
            is WalkPlaceUiState.Ready -> placeState.story
            else -> (uiState.value as? WalkUiState.Content)?.story
        } ?: return
        viewModelScope.launch {
            speakStoryUseCase(story)
        }
    }

    /**
     * Приостанавливает текущую озвучку.
     */
    fun pauseStory() = speakStoryUseCase.pause()

    /**
     * Возобновляет приостановленную озвучку.
     */
    fun resumeStory() = speakStoryUseCase.resume()

    /**
     * Останавливает озвучку и сбрасывает её в начало.
     */
    fun stopStory() = speakStoryUseCase.stop()

    /**
     * Начинает отслеживание местоположения устройства.
     */
    fun startWalk() {
        if (_locationState.value.isWalking) return

        _locationState.value = WalkLocationUiState(isWalking = true)
        subscribeToLocation()
    }

    /**
     * Приостанавливает обновление местоположения, сохраняя сеанс прогулки активным.
     */
    fun pauseWalk() {
        if (!_locationState.value.isWalking) return

        locationJob?.cancel()
        locationJob = null
    }

    /**
     * Возобновляет обновление местоположения после паузы.
     */
    fun resumeWalk() {
        if (!_locationState.value.isWalking || locationJob != null) return

        _locationState.update { it.copy(error = null) }
        subscribeToLocation()
    }

    /**
     * Завершает прогулку, отменяет незавершённую работу и очищает состояние истории, адреса и местоположения.
     */
    fun stopWalk() {
        locationJob?.cancel()
        locationJob = null
        addressJob?.cancel()
        addressJob = null
        placeJob?.cancel()
        placeJob = null
        storyJob?.cancel()
        storyJob = null
        lastRequestedPoint = null
        lastDetectedPoint = null
        pendingPoint = null
        pendingAddressFallbackPoint = null
        lastPlaceId = null
        lastAutoPlayedPlaceId = null
        _addressState.value = WalkAddressUiState.Idle
        _placeState.value = WalkPlaceUiState.Idle
        _locationState.value = WalkLocationUiState()
        speakStoryUseCase.stop()
    }

    /**
     * Повторно запускает обнаружение места по текущему местоположению.
     */
    fun retryPlace() {
        val point = _locationState.value.point ?: return
        lastDetectedPoint = null
        pendingAddressFallbackPoint = null
        detectPlace(point)
    }

    private fun subscribeToLocation() {
        locationJob?.cancel()
        locationJob = viewModelScope.launch {
            startWalkUseCase()
                .catch { throwable ->
                    _locationState.update {
                        it.copy(
                            isWalking = false,
                            error = throwable.toLocationError()
                        )
                    }
                }
                .onCompletion { cause ->
                    if (cause == null) {
                        _locationState.update { it.copy(isWalking = false) }
                    }
                }
                .collect { point ->
                    _locationState.update {
                        it.copy(point = point, error = null)
                    }
                    loadAddress(point)
                    detectPlace(point)
                }
        }
    }

    private fun loadAddress(point: GeoPoint) {
        val last = lastRequestedPoint
        if (last != null && last.distanceTo(point) < ADDRESS_REFRESH_METERS) return
        requestAddress(point)
    }

    private fun requestAddress(point: GeoPoint) {
        pendingPoint = point
        lastRequestedPoint = point
        addressJob?.cancel()
        addressJob = viewModelScope.launch {
            _addressState.value = WalkAddressUiState.Loading
            when (val result = getAddress(point, language)) {
                is DomainResult.Success -> {
                    _addressState.value = WalkAddressUiState.Content(result.data)
                    if (_placeState.value is WalkPlaceUiState.Empty) {
                        pendingAddressFallbackPoint?.let { point ->
                            pendingAddressFallbackPoint = null
                            generateAddressPlace(point, result.data)
                        }
                    }
                }
                is DomainResult.Failure ->
                    _addressState.value = WalkAddressUiState.Error(result.error.toUiError())
            }
        }
    }

    private fun detectPlace(point: GeoPoint) {
        val last = lastDetectedPoint
        if (last != null && last.distanceTo(point) < PLACE_REFRESH_METERS) return
        lastDetectedPoint = point
        placeJob?.cancel()
        placeJob = viewModelScope.launch {
            _placeState.value = WalkPlaceUiState.Searching
            when (val result = detectNearbyPlace(point, language)) {
                is DomainResult.Success -> {
                    val place = result.data.firstOrNull()
                    if (place != null) {
                        val address = (_addressState.value as? WalkAddressUiState.Content)?.address
                        val useAddressAnchor = place.type == PlaceType.BUILDING &&
                            place.tags["wikipedia"] == null &&
                            place.location.distanceTo(point) > ON_SITE_BUILDING_RADIUS_METERS
                        if (useAddressAnchor && address != null) {
                            generateAddressPlace(point, address)
                        } else {
                            generatePlaceStory(place, result.data.drop(1))
                        }
                    } else {
                        onNoPlaceFound(point)
                    }
                }
                is DomainResult.Failure -> {
                    val address = (_addressState.value as? WalkAddressUiState.Content)?.address
                    if (address == null) {
                        _placeState.value = WalkPlaceUiState.Error(result.error.toWalkError())
                    } else {
                        generateAddressPlace(point, address)
                    }
                }
            }
        }
    }

    private suspend fun onNoPlaceFound(point: GeoPoint) {
        val address = (_addressState.value as? WalkAddressUiState.Content)?.address
        if (address != null) {
            generateAddressPlace(point, address)
        } else {
            _placeState.value = WalkPlaceUiState.Empty
            pendingAddressFallbackPoint = point
        }
    }

    /**
     * Место для аудиогида, построенное по адресу из обратного геокодирования.
     *
     * Обычный дом тоже заслуживает рассказа: в истории говорится, чем
     * является здание и какие именованные места находятся рядом. Для именованного POI адреса
     * (школа, больница, памятник) место сохраняет собственное имя и тип.
     */
    private suspend fun generateAddressPlace(point: GeoPoint, address: Address) {
        pendingAddressFallbackPoint = null
        val english = language.startsWith("en")
        val poiName = address.namedPoiName()
        val name = poiName ?: address.shortName
        val type = if (poiName != null) address.poiType() else PlaceType.BUILDING
        val nearby = when (
            val result = detectNearbyPlace(
                point,
                language,
                NEIGHBORHOOD_RADIUS_METERS
            )
        ) {
            is DomainResult.Success -> result.data
            is DomainResult.Failure -> emptyList()
        }
        val id = "nominatim:$name:${point.latitude},${point.longitude}"
        val tags = buildMap {
            address.road?.takeIf { it.isNotBlank() }?.let { put("addr:street", it) }
            address.houseNumber?.takeIf { it.isNotBlank() }?.let { put("addr:housenumber", it) }
            address.city?.takeIf { it.isNotBlank() }?.let { put("addr:city", it) }
            address.district?.takeIf { it.isNotBlank() }?.let { put("addr:district", it) }
            when (type) {
                PlaceType.MONUMENT -> put("historic", "memorial")
                PlaceType.PARK -> put("leisure", "park")
                PlaceType.STREET -> put("highway", "residential")
                PlaceType.SHOP -> put("shop", "yes")
                PlaceType.CAFE -> put("amenity", "cafe")
                PlaceType.BUILDING -> if (poiName == null) put("building", "yes")
                PlaceType.UNKNOWN -> Unit
            }
        }
        val facts = buildList {
            val addressLabel = if (english) "Address" else "Адрес"
            val districtLabel = if (english) "District" else "Район"
            val nearbyLabel = if (english) "Nearby" else "Рядом"
            add(Fact("$addressLabel: ${address.shortName}", FactSource.OSM))
            address.district?.takeIf { it.isNotBlank() }?.let {
                add(Fact("$districtLabel: $it", FactSource.OSM))
            }
            nearby
                .filter { it.location.distanceTo(point) <= NEIGHBORHOOD_RADIUS_METERS }
                .filter { it.name != null && it.name != poiName }
                .sortedBy { it.location.distanceTo(point) }
                .take(MAX_NEARBY_FACTS)
                .forEach { nearbyPlace ->
                    val distance = nearbyPlace.location.distanceTo(point).roundToInt()
                    val unit = if (english) "m" else "м"
                    add(
                        Fact(
                            "$nearbyLabel: ${nearbyPlace.name} ($distance $unit)",
                            FactSource.OSM
                        )
                    )
                }
        }
        val place = Place(
            id = id,
            name = name,
            type = type,
            location = point,
            facts = facts,
            tags = tags
        )
        generatePlaceStory(place)
    }

    private fun Address.namedPoiName(): String? {
        val name = poiName?.takeIf { it.isNotBlank() } ?: return null
        if (name.equals(road, ignoreCase = true)) return null
        if (name.equals(city, ignoreCase = true)) return null
        return name
    }

    private fun Address.poiType(): PlaceType = when (poiKind) {
        "historic" -> PlaceType.MONUMENT
        "leisure" -> PlaceType.PARK
        "shop" -> PlaceType.SHOP
        "amenity" -> when {
            poiName?.contains("кафе", ignoreCase = true) == true ||
                poiName?.contains("ресторан", ignoreCase = true) == true ||
                poiName?.contains("cafe", ignoreCase = true) == true ||
                poiName?.contains("restaurant", ignoreCase = true) == true -> PlaceType.CAFE
            else -> PlaceType.BUILDING
        }
        else -> PlaceType.BUILDING
    }

    private fun generatePlaceStory(place: Place, nearby: List<Place> = emptyList()) {
        if (place.id == lastPlaceId && _placeState.value is WalkPlaceUiState.Ready) return

        val point = _locationState.value.point ?: place.location
        val contextualPlace = place
            .withAddressContext()
            .withNearbyContext(nearby, point)
        lastPlaceId = place.id
        pendingAddressFallbackPoint = null
        _placeState.value = WalkPlaceUiState.Generating(place)
        storyJob?.cancel()
        storyJob = viewModelScope.launch {
            when (val result = generateStory(contextualPlace, language)) {
                is DomainResult.Success -> {
                    _placeState.value = WalkPlaceUiState.Ready(place, result.data)
                    if (lastAutoPlayedPlaceId != place.id) {
                        lastAutoPlayedPlaceId = place.id
                        speakStoryUseCase(result.data)
                    }
                }
                is DomainResult.Failure -> {
                    _placeState.value = WalkPlaceUiState.Error(result.error.toWalkError())
                }
            }
        }
    }

    private fun Place.withAddressContext(): Place {
        val address = (_addressState.value as? WalkAddressUiState.Content)?.address
            ?: return this
        val extraTags = buildMap {
            if (!tags.containsKey("addr:city")) {
                address.city?.takeIf { it.isNotBlank() }?.let { put("addr:city", it) }
            }
            if (!tags.containsKey("addr:district")) {
                address.district?.takeIf { it.isNotBlank() }?.let { put("addr:district", it) }
            }
        }
        val extraFacts = if (facts.any { it.text.startsWith("Адрес:") || it.text.startsWith("Address:") }) {
            emptyList()
        } else {
            val nearbyLabel = if (language.startsWith("en")) "Nearby" else "Рядом"
            listOf(Fact("$nearbyLabel: ${address.shortName}", FactSource.OSM))
        }
        return copy(tags = tags + extraTags, facts = facts + extraFacts)
    }

    /**
     * Добавляет сведения о том, что ещё находится рядом с гуляющим. У памятника со статьёй уже
     * есть богатый материал; обычному зданию или небольшому учреждению полезны
     * факты вида «Рядом: школа, парк, остановка».
     */
    private fun Place.withNearbyContext(nearby: List<Place>, point: GeoPoint): Place {
        if (tags["wikipedia"] != null || nearby.isEmpty()) return this
        val label = if (language.startsWith("en")) "Nearby" else "Рядом"
        val unit = if (language.startsWith("en")) "m" else "м"
        val extra = nearby
            .filter { it.name != null && it.name != name }
            .sortedBy { it.location.distanceTo(point) }
            .take(MAX_NEARBY_FACTS)
            .map { nearbyPlace ->
                val distance = nearbyPlace.location.distanceTo(point).roundToInt()
                Fact("$label: ${nearbyPlace.name} ($distance $unit)", FactSource.OSM)
            }
        return copy(facts = facts + extra)
    }

    /**
     * Повторно выполняет обратное геокодирование для последней запрошенной точки.
     */
    fun retryAddress() {
        val point = pendingPoint ?: return
        requestAddress(point)
    }

    /**
     * Повторно загружает последнюю историю и согласие на местоположение после ошибки.
     */
    fun retry() {
        retryTrigger.update { attempt -> attempt + 1 }
    }

    private fun Throwable.toWalkError(): WalkError = when (this) {
        is SocketTimeoutException -> WalkError.TIMEOUT
        is IOException -> WalkError.NETWORK
        else -> WalkError.UNKNOWN
    }

    private fun DomainError.toWalkError(): WalkError = when (type) {
        DomainErrorType.NETWORK -> WalkError.NETWORK
        DomainErrorType.TIMEOUT -> WalkError.TIMEOUT
        DomainErrorType.SERVER -> WalkError.SERVER
        else -> WalkError.UNKNOWN
    }

    private fun Throwable.toLocationError(): WalkLocationError = when (this) {
        is SecurityException -> WalkLocationError.PERMISSION
        is LocationUnavailableException -> WalkLocationError.UNAVAILABLE
        else -> WalkLocationError.UNAVAILABLE
    }

    companion object {
        /**
         * Как долго потоки состояния остаются подписанными после того, как экран перестаёт собирать данные.
         */
        const val STOP_TIMEOUT_MILLIS = 5_000L
        /**
         * Минимальное перемещение до повторного запроса адреса.
         */
        const val ADDRESS_REFRESH_METERS = 100.0
        /**
         * Минимальное перемещение до повторного запуска обнаружения места.
         */
        const val PLACE_REFRESH_METERS = 40.0
        /**
         * Радиус сбора фактов о ближайших местах для сгенерированных историй.
         */
        const val NEIGHBORHOOD_RADIUS_METERS = 600
        /**
         * Расстояние, в пределах которого обнаруженное здание считается текущим местоположением пользователя.
         */
        const val ON_SITE_BUILDING_RADIUS_METERS = 50.0
        private const val MAX_NEARBY_FACTS = 3
        private const val DEFAULT_LANGUAGE = "ru"
    }
}
