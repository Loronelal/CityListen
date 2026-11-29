package com.citylisten.presentation.walk

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.citylisten.domain.model.GeoPoint
import com.citylisten.domain.model.Story
import com.citylisten.domain.repository.TtsState
import com.citylisten.presentation.R
import com.citylisten.presentation.components.ErrorOverlayDialog
import com.citylisten.presentation.components.NarrationControls
import com.citylisten.presentation.components.OfflineBadge
import com.citylisten.presentation.components.PlaceMap
import com.citylisten.presentation.permission.hasLocationPermission
import com.citylisten.presentation.ui.adaptive.LocalAppWindowLayout
import com.citylisten.presentation.ui.messageRes
import com.citylisten.presentation.ui.theme.CityListenTheme
import java.time.Instant

/**
 * Точка входа экрана прогулки с состоянием; связывает состояние местоположения, адреса, места и озвучки с [WalkScreen].
 */
@Composable
fun WalkRoute(
    onRequestPermission: () -> Unit,
    viewModel: WalkViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val locationState by viewModel.locationState.collectAsStateWithLifecycle()
    val addressState by viewModel.addressState.collectAsStateWithLifecycle()
    val placeState by viewModel.placeState.collectAsStateWithLifecycle()
    val narrationState by viewModel.narrationState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LifecycleResumeEffect(viewModel) {
        viewModel.resumeWalk()
        onPauseOrDispose { viewModel.pauseWalk() }
    }

    WalkScreen(
        uiState = uiState,
        locationState = locationState,
        addressState = addressState,
        placeState = placeState,
        narrationState = narrationState,
        onRetry = viewModel::retry,
        onRetryAddress = viewModel::retryAddress,
        onRetryPlace = viewModel::retryPlace,
        onPlayStory = viewModel::playStory,
        onPauseStory = viewModel::pauseStory,
        onResumeStory = viewModel::resumeStory,
        onStopStory = viewModel::stopStory,
        onStartWalk = {
            val hasConsent = when (val state = uiState) {
                is WalkUiState.Empty -> state.locationConsent
                is WalkUiState.Content -> state.locationConsent
                else -> false
            }
            if (!hasConsent || !context.hasLocationPermission()) {
                onRequestPermission()
            } else {
                viewModel.startWalk()
            }
        },
        onStopWalk = viewModel::stopWalk
    )
}

/**
 * Экран прогулки с живой картой, историей ближайшего места, элементами управления озвучкой и действиями запуска и остановки прогулки.
 */
@Composable
fun WalkScreen(
    uiState: WalkUiState,
    locationState: WalkLocationUiState,
    addressState: WalkAddressUiState,
    placeState: WalkPlaceUiState,
    narrationState: TtsState,
    onRetry: () -> Unit,
    onRetryAddress: () -> Unit,
    onRetryPlace: () -> Unit,
    onPlayStory: () -> Unit,
    onPauseStory: () -> Unit,
    onResumeStory: () -> Unit,
    onStopStory: () -> Unit,
    onStartWalk: () -> Unit,
    onStopWalk: () -> Unit,
    modifier: Modifier = Modifier
) {
    val errorState = uiState as? WalkUiState.Error
    val windowLayout = LocalAppWindowLayout.current
    val wide = windowLayout.hasSideNavigation
    var showErrorOverlay by remember(uiState) {
        mutableStateOf(errorState != null)
    }

    val readyPlace = placeState as? WalkPlaceUiState.Ready
    val currentStory = readyPlace?.story
    val lastStory = (uiState as? WalkUiState.Content)?.story
    val story = currentStory ?: lastStory
    val isLastStory = currentStory == null && lastStory != null
    val placeName = readyPlace?.place?.name
    val addressName = (addressState as? WalkAddressUiState.Content)?.address?.shortName
    val mapLabel = placeName ?: addressName

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        when {
            uiState is WalkUiState.Loading && placeState is WalkPlaceUiState.Idle ->
                LoadingContent(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .widthIn(max = CONTENT_MAX_WIDTH)
                        .fillMaxSize()
                        .padding(16.dp)
                )

            errorState != null && placeState is WalkPlaceUiState.Idle ->
                ErrorContent(
                    error = errorState.error,
                    onRetry = onRetry,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .widthIn(max = CONTENT_MAX_WIDTH)
                        .fillMaxSize()
                        .padding(16.dp)
                )

            wide -> WideWalkLayout(
                point = locationState.point,
                mapLabel = mapLabel,
                locationState = locationState,
                addressState = addressState,
                locationConsent = when (uiState) {
                    is WalkUiState.Empty -> uiState.locationConsent
                    is WalkUiState.Content -> uiState.locationConsent
                    else -> true
                },
                onRetryAddress = onRetryAddress,
                onStartWalk = onStartWalk,
                onStopWalk = onStopWalk,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp)
            ) {
                WalkBody(
                    story = story,
                    placeName = placeName,
                    isLastStory = isLastStory,
                    placeState = placeState,
                    locationState = locationState,
                    narrationState = narrationState,
                    onPlayStory = onPlayStory,
                    onPauseStory = onPauseStory,
                    onResumeStory = onResumeStory,
                    onStopStory = onStopStory,
                    onRetryPlace = onRetryPlace
                )
            }

            else -> CompactWalkLayout(
                point = locationState.point,
                mapLabel = mapLabel,
                locationState = locationState,
                addressState = addressState,
                locationConsent = when (uiState) {
                    is WalkUiState.Empty -> uiState.locationConsent
                    is WalkUiState.Content -> uiState.locationConsent
                    else -> true
                },
                onRetryAddress = onRetryAddress,
                onStartWalk = onStartWalk,
                onStopWalk = onStopWalk,
                modifier = Modifier
                    .align(Alignment.Center)
                    .widthIn(max = CONTENT_MAX_WIDTH)
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                WalkBody(
                    story = story,
                    placeName = placeName,
                    isLastStory = isLastStory,
                    placeState = placeState,
                    locationState = locationState,
                    narrationState = narrationState,
                    onPlayStory = onPlayStory,
                    onPauseStory = onPauseStory,
                    onResumeStory = onResumeStory,
                    onStopStory = onStopStory,
                    onRetryPlace = onRetryPlace
                )
            }
        }

        if (errorState != null && showErrorOverlay) {
            ErrorOverlayDialog(
                message = stringResource(errorState.error.messageRes()),
                onRetry = {
                    showErrorOverlay = false
                    onRetry()
                },
                onDismiss = { showErrorOverlay = false }
            )
        }
    }
}

@Composable
private fun WalkBody(
    story: Story?,
    placeName: String?,
    isLastStory: Boolean,
    placeState: WalkPlaceUiState,
    locationState: WalkLocationUiState,
    narrationState: TtsState,
    onPlayStory: () -> Unit,
    onPauseStory: () -> Unit,
    onResumeStory: () -> Unit,
    onStopStory: () -> Unit,
    onRetryPlace: () -> Unit
) {
    val showPlaceStatus = placeState is WalkPlaceUiState.Searching ||
        placeState is WalkPlaceUiState.Generating ||
        placeState is WalkPlaceUiState.Empty ||
        placeState is WalkPlaceUiState.Error ||
        (placeState is WalkPlaceUiState.Idle && locationState.isWalking)

    if (showPlaceStatus) {
        PlaceStatusCard(
            state = placeState,
            isWalking = locationState.isWalking,
            onRetry = onRetryPlace
        )
    }

    if (story != null) {
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = stringResource(
                if (isLastStory) R.string.walk_last_story else R.string.walk_nearby_label
            ),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(8.dp))
        CurrentStoryCard(
            story = story,
            title = placeName ?: story.title,
            narrationState = narrationState,
            onPlay = onPlayStory,
            onPause = onPauseStory,
            onResume = onResumeStory,
            onStop = onStopStory
        )
    } else if (!showPlaceStatus) {
        Spacer(modifier = Modifier.height(20.dp))
        StartPrompt()
    }
}

@Composable
private fun CompactWalkLayout(
    point: GeoPoint?,
    mapLabel: String?,
    locationState: WalkLocationUiState,
    addressState: WalkAddressUiState,
    locationConsent: Boolean,
    onRetryAddress: () -> Unit,
    onStartWalk: () -> Unit,
    onStopWalk: () -> Unit,
    modifier: Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val compact = LocalConfiguration.current.screenHeightDp < COMPACT_HEIGHT_DP
    Column(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
        ) {
            if (!locationConsent) {
                ConsentBanner()
                Spacer(modifier = Modifier.height(12.dp))
            }
            PlaceMap(
                point = point,
                placeName = mapLabel,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (compact) 150.dp else 210.dp),
                showRecenterButton = point != null
            )
            if (locationState.error != null) {
                Spacer(modifier = Modifier.height(12.dp))
                LocationErrorCard(state = locationState)
            }
            if (addressState !is WalkAddressUiState.Idle) {
                Spacer(modifier = Modifier.height(12.dp))
                AddressStatusCard(state = addressState, onRetry = onRetryAddress)
            }
            Spacer(modifier = Modifier.height(4.dp))
            content()
        }
        Spacer(modifier = Modifier.height(16.dp))
        StartWalkButton(
            isWalking = locationState.isWalking,
            onClick = if (locationState.isWalking) onStopWalk else onStartWalk
        )
    }
}

@Composable
private fun WideWalkLayout(
    point: GeoPoint?,
    mapLabel: String?,
    locationState: WalkLocationUiState,
    addressState: WalkAddressUiState,
    locationConsent: Boolean,
    onRetryAddress: () -> Unit,
    onStartWalk: () -> Unit,
    onStopWalk: () -> Unit,
    modifier: Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val configuration = LocalConfiguration.current
    val landscape = configuration.screenWidthDp >= configuration.screenHeightDp
    val compactHeight = configuration.screenHeightDp < COMPACT_HEIGHT_DP

    if (landscape) {
        Row(
            modifier = modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1.1f)
                    .fillMaxHeight()
            ) {
                val mapMinHeight = (maxHeight * 0.45f).coerceAtLeast(220.dp)
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (!locationConsent) {
                        ConsentBanner()
                    }
                    PlaceMap(
                        point = point,
                        placeName = mapLabel,
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (compactHeight) {
                                    Modifier.height(160.dp)
                                } else {
                                    Modifier.heightIn(min = mapMinHeight)
                                }
                            ),
                        showRecenterButton = point != null
                    )
                    if (locationState.error != null) {
                        LocationErrorCard(state = locationState)
                    }
                    if (addressState !is WalkAddressUiState.Idle) {
                        AddressStatusCard(state = addressState, onRetry = onRetryAddress)
                    }
                    // On a phone in landscape the right column is short. Keep the
                    // walk control under the map so the story and its narration
                    // controls are not clipped.
                    Spacer(modifier = Modifier.height(4.dp))
                    StartWalkButton(
                        isWalking = locationState.isWalking,
                        onClick = if (locationState.isWalking) onStopWalk else onStartWalk
                    )
                }
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState()),
                content = content
            )
        }
    } else {
        BoxWithConstraints(modifier = modifier.fillMaxSize()) {
            val mapHeight = (maxHeight * 0.42f).coerceAtLeast(220.dp)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!locationConsent) {
                    ConsentBanner()
                }
                PlaceMap(
                    point = point,
                    placeName = mapLabel,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(mapHeight),
                    showRecenterButton = point != null
                )
                if (locationState.error != null) {
                    LocationErrorCard(state = locationState)
                }
                if (addressState !is WalkAddressUiState.Idle) {
                    AddressStatusCard(state = addressState, onRetry = onRetryAddress)
                }
                Spacer(modifier = Modifier.height(4.dp))
                content()
                Spacer(modifier = Modifier.height(4.dp))
                StartWalkButton(
                    isWalking = locationState.isWalking,
                    onClick = if (locationState.isWalking) onStopWalk else onStartWalk
                )
            }
        }
    }
}

@Composable
private fun LoadingContent(modifier: Modifier) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CircularProgressIndicator()
            Text(
                text = stringResource(R.string.walk_loading),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun StartPrompt() {
    Text(
        text = stringResource(R.string.walk_empty_title),
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onBackground
    )
    Spacer(modifier = Modifier.height(8.dp))
    Text(
        text = stringResource(R.string.walk_empty_subtitle),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun ErrorContent(
    error: WalkError,
    onRetry: () -> Unit,
    modifier: Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.Warning,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(48.dp)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.walk_error_title),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(error.messageRes()),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(16.dp))
        Button(onClick = onRetry) {
            Text(text = stringResource(R.string.walk_retry))
        }
    }
}

@Composable
private fun ConsentBanner() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Warning,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = stringResource(R.string.walk_consent_disabled),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onErrorContainer
            )
        }
    }
}

@Composable
private fun PlaceStatusCard(
    state: WalkPlaceUiState,
    isWalking: Boolean,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val error = state is WalkPlaceUiState.Error
    val container = if (error) {
        MaterialTheme.colorScheme.errorContainer
    } else {
        MaterialTheme.colorScheme.secondaryContainer
    }
    val content = if (error) {
        MaterialTheme.colorScheme.onErrorContainer
    } else {
        MaterialTheme.colorScheme.onSecondaryContainer
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = container)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            when (state) {
                WalkPlaceUiState.Searching,
                WalkPlaceUiState.Idle,
                is WalkPlaceUiState.Generating -> CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.primary
                )
                else -> Icon(
                    imageVector = if (error) Icons.Default.Warning else Icons.Default.Place,
                    contentDescription = null,
                    tint = if (error) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = when (state) {
                        WalkPlaceUiState.Searching,
                        WalkPlaceUiState.Idle -> stringResource(R.string.walk_place_searching)
                        is WalkPlaceUiState.Generating -> stringResource(
                            R.string.walk_place_generating,
                            state.place.name.orEmpty()
                        )
                        WalkPlaceUiState.Empty -> stringResource(R.string.walk_place_empty_title)
                        is WalkPlaceUiState.Error -> stringResource(R.string.walk_place_error_title)
                        is WalkPlaceUiState.Ready -> ""
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = content
                )
                if (state is WalkPlaceUiState.Empty) {
                    Text(
                        text = stringResource(R.string.walk_place_empty_message),
                        style = MaterialTheme.typography.bodySmall,
                        color = content
                    )
                }
                if (state is WalkPlaceUiState.Error) {
                    Text(
                        text = stringResource(state.error.messageRes()),
                        style = MaterialTheme.typography.bodySmall,
                        color = content
                    )
                }
                if ((state is WalkPlaceUiState.Error || state is WalkPlaceUiState.Empty) &&
                    isWalking
                ) {
                    TextButton(
                        onClick = onRetry,
                        contentPadding = PaddingValues(horizontal = 0.dp, vertical = 2.dp)
                    ) {
                        Text(text = stringResource(R.string.action_retry))
                    }
                }
            }
        }
    }
}

@Composable
private fun AddressStatusCard(
    state: WalkAddressUiState,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isError = state is WalkAddressUiState.Error
    val contentColor = if (isError) {
        MaterialTheme.colorScheme.onErrorContainer
    } else {
        MaterialTheme.colorScheme.onSecondaryContainer
    }
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isError) {
                MaterialTheme.colorScheme.errorContainer
            } else {
                MaterialTheme.colorScheme.secondaryContainer
            }
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Default.Place,
                contentDescription = null,
                tint = if (isError) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.primary
                },
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.walk_address_title),
                    style = MaterialTheme.typography.labelLarge,
                    color = contentColor
                )
                Spacer(modifier = Modifier.height(2.dp))
                when (state) {
                    WalkAddressUiState.Idle -> Unit
                    WalkAddressUiState.Loading -> Text(
                        text = stringResource(R.string.walk_address_loading),
                        style = MaterialTheme.typography.bodyMedium,
                        color = contentColor
                    )
                    is WalkAddressUiState.Content -> Text(
                        text = state.address.shortName,
                        style = MaterialTheme.typography.bodyMedium,
                        color = contentColor
                    )
                    is WalkAddressUiState.Error -> {
                        Text(
                            text = stringResource(state.error.messageRes()),
                            style = MaterialTheme.typography.bodyMedium,
                            color = contentColor
                        )
                        TextButton(
                            onClick = onRetry,
                            contentPadding = PaddingValues(horizontal = 0.dp, vertical = 4.dp)
                        ) {
                            Text(text = stringResource(R.string.action_retry))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LocationErrorCard(
    state: WalkLocationUiState,
    modifier: Modifier = Modifier
) {
    val message = when (state.error) {
        WalkLocationError.PERMISSION -> stringResource(R.string.walk_location_permission_error)
        else -> stringResource(R.string.walk_location_unavailable)
    }
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Warning,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onErrorContainer
            )
        }
    }
}

@Composable
private fun CurrentStoryCard(
    story: Story,
    title: String,
    narrationState: TtsState,
    onPlay: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit
) {
    var expanded by rememberSaveable(story.id) { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.weight(1f)
                )
                // A cached server story is still a full LLM story. Only the
                // locally composed fallback is genuinely offline.
                if (story.isLocalFallback) {
                    OfflineBadge()
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = story.text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                maxLines = if (expanded) Int.MAX_VALUE else 3,
                overflow = TextOverflow.Ellipsis
            )
            if (story.text.length > TEXT_PREVIEW_LENGTH) {
                TextButton(
                    onClick = { expanded = !expanded },
                    contentPadding = PaddingValues(horizontal = 0.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = stringResource(
                            if (expanded) R.string.story_hide_text else R.string.story_show_text
                        )
                    )
                }
            }
            if (narrationState == TtsState.ERROR) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.story_narration_error),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            NarrationControls(
                state = narrationState,
                onPlay = onPlay,
                onPause = onPause,
                onResume = onResume,
                onStop = onStop
            )
        }
    }
}

@Composable
private fun StartWalkButton(
    isWalking: Boolean,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp),
        shape = RoundedCornerShape(14.dp)
    ) {
        Text(
            text = stringResource(
                if (isWalking) R.string.walk_stop else R.string.walk_start
            ),
            style = MaterialTheme.typography.labelLarge
        )
    }
}

private fun WalkError.messageRes(): Int = when (this) {
    WalkError.NETWORK -> R.string.walk_error_network
    WalkError.TIMEOUT -> R.string.walk_error_timeout
    WalkError.SERVER -> R.string.walk_error_server
    WalkError.UNKNOWN -> R.string.walk_error_unknown
}

private val CONTENT_MAX_WIDTH = 640.dp
private const val COMPACT_HEIGHT_DP = 500
private const val TEXT_PREVIEW_LENGTH = 180

private val previewStory = Story(
    id = "preview",
    placeId = "osm:1",
    title = "Административная, 8",
    text = "Вы находитесь у здания по адресу Административная улица, 8. " +
        "Типичная городская застройка начала XX века.",
    language = "ru",
    createdAt = Instant.parse("2026-11-17T10:00:00Z"),
    cached = true
)

@Preview(name = "Walk · Empty", showBackground = true)
@Composable
private fun WalkEmptyPreview() {
    CityListenTheme {
        WalkScreen(
            uiState = WalkUiState.Empty(locationConsent = true),
            locationState = WalkLocationUiState(),
            addressState = WalkAddressUiState.Idle,
            placeState = WalkPlaceUiState.Idle,
            narrationState = TtsState.IDLE,
            onRetry = {},
            onRetryAddress = {},
            onRetryPlace = {},
            onPlayStory = {},
            onPauseStory = {},
            onResumeStory = {},
            onStopStory = {},
            onStartWalk = {},
            onStopWalk = {}
        )
    }
}

@Preview(name = "Walk · Content", showBackground = true)
@Composable
private fun WalkContentPreview() {
    CityListenTheme {
        WalkScreen(
            uiState = WalkUiState.Content(previewStory, locationConsent = true),
            locationState = WalkLocationUiState(),
            addressState = WalkAddressUiState.Idle,
            placeState = WalkPlaceUiState.Idle,
            narrationState = TtsState.IDLE,
            onRetry = {},
            onRetryAddress = {},
            onRetryPlace = {},
            onPlayStory = {},
            onPauseStory = {},
            onResumeStory = {},
            onStopStory = {},
            onStartWalk = {},
            onStopWalk = {}
        )
    }
}

@Preview(name = "Walk · Error", showBackground = true)
@Composable
private fun WalkErrorPreview() {
    CityListenTheme {
        WalkScreen(
            uiState = WalkUiState.Error(WalkError.NETWORK),
            locationState = WalkLocationUiState(),
            addressState = WalkAddressUiState.Idle,
            placeState = WalkPlaceUiState.Idle,
            narrationState = TtsState.IDLE,
            onRetry = {},
            onRetryAddress = {},
            onRetryPlace = {},
            onPlayStory = {},
            onPauseStory = {},
            onResumeStory = {},
            onStopStory = {},
            onStartWalk = {},
            onStopWalk = {}
        )
    }
}
