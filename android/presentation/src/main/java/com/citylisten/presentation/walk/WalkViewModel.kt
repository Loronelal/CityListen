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
     * The address and the story are generated in the selected language. When the
     * walker changes the language mid-walk, the old Russian address and story
     * must not stay on screen next to English labels.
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

    val locationState: StateFlow<WalkLocationUiState> = _locationState.asStateFlow()

    val addressState: StateFlow<WalkAddressUiState> = _addressState.asStateFlow()

    val placeState: StateFlow<WalkPlaceUiState> = _placeState.asStateFlow()

    val narrationState: StateFlow<TtsState> = speakStoryUseCase.observeState()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = TtsState.IDLE
        )

    fun playStory() {
        val story = when (val placeState = _placeState.value) {
            is WalkPlaceUiState.Ready -> placeState.story
            else -> (uiState.value as? WalkUiState.Content)?.story
        } ?: return
        viewModelScope.launch {
            speakStoryUseCase(story)
        }
    }

    fun pauseStory() = speakStoryUseCase.pause()

    fun resumeStory() = speakStoryUseCase.resume()

    fun stopStory() = speakStoryUseCase.stop()

    fun startWalk() {
        if (_locationState.value.isWalking) return

        _locationState.value = WalkLocationUiState(isWalking = true)
        subscribeToLocation()
    }

    fun pauseWalk() {
        if (!_locationState.value.isWalking) return

        locationJob?.cancel()
        locationJob = null
    }

    fun resumeWalk() {
        if (!_locationState.value.isWalking || locationJob != null) return

        _locationState.update { it.copy(error = null) }
        subscribeToLocation()
    }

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
                            if (result.data.namedPoiName() != null) {
                                generateAddressPlace(point, result.data)
                            } else {
                                pendingAddressFallbackPoint = null
                            }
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
                        generatePlaceStory(place)
                    } else {
                        onNoPlaceFound(point)
                    }
                }
                is DomainResult.Failure -> {
                    val address = (_addressState.value as? WalkAddressUiState.Content)?.address
                    when {
                        address == null ->
                            _placeState.value = WalkPlaceUiState.Error(result.error.toWalkError())
                        address.namedPoiName() != null ->
                            generateAddressPlace(point, address)
                        else ->
                            // The address is known, so the walker is not lost:
                            // the honest "no known places" hint fits better than
                            // a network error for a failed place lookup.
                            _placeState.value = WalkPlaceUiState.Empty
                    }
                }
            }
        }
    }

    private fun onNoPlaceFound(point: GeoPoint) {
        _placeState.value = WalkPlaceUiState.Empty
        val address = (_addressState.value as? WalkAddressUiState.Content)?.address
        if (address != null) {
            if (address.namedPoiName() != null) {
                generateAddressPlace(point, address)
            } else {
                pendingAddressFallbackPoint = null
            }
        } else {
            pendingAddressFallbackPoint = point
        }
    }

    /**
     * Last-resort place from the reverse-geocoded address. Nominatim often
     * knows the nearest named OSM feature (a monument, a park, a school).
     * Only a named feature makes a useful story: a bare address would turn
     * into generic filler, so the walk keeps the honest "no known places"
     * hint instead.
     */
    private fun generateAddressPlace(point: GeoPoint, address: Address) {
        val poiName = address.namedPoiName() ?: return
        pendingAddressFallbackPoint = null
        val type = address.poiType()
        val id = "nominatim:$poiName:${point.latitude},${point.longitude}"
        val tags = buildMap {
            address.road?.takeIf { it.isNotBlank() }?.let { put("addr:street", it) }
            address.houseNumber?.takeIf { it.isNotBlank() }?.let { put("addr:housenumber", it) }
            address.city?.takeIf { it.isNotBlank() }?.let { put("addr:city", it) }
            address.district?.takeIf { it.isNotBlank() }?.let { put("addr:district", it) }
            when (type) {
                PlaceType.MONUMENT -> put("historic", "memorial")
                PlaceType.PARK -> put("leisure", "park")
                PlaceType.STREET -> put("highway", "residential")
                else -> put("tourism", "attraction")
            }
        }
        val facts = buildList {
            val addressLabel = if (language.startsWith("en")) "Address" else "Адрес"
            val districtLabel = if (language.startsWith("en")) "District" else "Район"
            add(Fact("$addressLabel: ${address.shortName}", FactSource.OSM))
            address.district?.takeIf { it.isNotBlank() }?.let {
                add(Fact("$districtLabel: $it", FactSource.OSM))
            }
        }
        val place = Place(
            id = id,
            name = poiName,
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

    private fun generatePlaceStory(place: Place) {
        if (place.id == lastPlaceId && _placeState.value is WalkPlaceUiState.Ready) return

        val contextualPlace = place.withAddressContext()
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

    fun retryAddress() {
        val point = pendingPoint ?: return
        requestAddress(point)
    }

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
        const val STOP_TIMEOUT_MILLIS = 5_000L
        const val ADDRESS_REFRESH_METERS = 100.0
        const val PLACE_REFRESH_METERS = 40.0
        private const val DEFAULT_LANGUAGE = "ru"
    }
}
