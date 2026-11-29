package com.citylisten.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.citylisten.domain.repository.TtsState
import com.citylisten.presentation.R

/**
 * Элементы управления воспроизведением озвучки истории.
 *
 * Набор видимых действий зависит от [state]: «Слушать» в состоянии покоя, «Пауза»/«Стоп» при
 * воспроизведении и «Продолжить»/«Стоп» на паузе.
 */
@Composable
fun NarrationControls(
    state: TtsState,
    onPlay: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier
) {
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        when (state) {
            TtsState.SPEAKING -> {
                NarrationButton(
                    text = stringResource(R.string.story_action_pause),
                    icon = PauseIcon,
                    onClick = onPause
                )
                NarrationButton(
                    text = stringResource(R.string.story_action_stop),
                    icon = StopIcon,
                    onClick = onStop,
                    outlined = true
                )
            }
            TtsState.PAUSED -> {
                NarrationButton(
                    text = stringResource(R.string.story_action_resume),
                    icon = Icons.Default.PlayArrow,
                    onClick = onResume
                )
                NarrationButton(
                    text = stringResource(R.string.story_action_stop),
                    icon = StopIcon,
                    onClick = onStop,
                    outlined = true
                )
            }
            TtsState.IDLE, TtsState.ERROR -> {
                NarrationButton(
                    text = stringResource(R.string.story_action_listen),
                    icon = Icons.Default.PlayArrow,
                    onClick = onPlay
                )
            }
        }
    }
}

@Composable
private fun NarrationButton(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    outlined: Boolean = false
) {
    val content: @Composable RowScope.() -> Unit = {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = text)
    }
    if (outlined) {
        OutlinedButton(onClick = onClick, content = content)
    } else {
        Button(onClick = onClick, content = content)
    }
}
