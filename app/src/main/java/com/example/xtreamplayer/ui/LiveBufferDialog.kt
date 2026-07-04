package com.example.xtreamplayer.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.example.xtreamplayer.settings.LiveBufferMode
import com.example.xtreamplayer.ui.theme.AppTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val LIVE_BUFFER_DESCRIPTIONS = mapOf(
    LiveBufferMode.NORMAL to "No added live delay. Uses the stream's default live edge.",
    LiveBufferMode.HIGH to "Target live delay: 15 seconds. Allowed range: 10-30 seconds.",
    LiveBufferMode.VERY_HIGH to "Target live delay: 30 seconds. Allowed range: 20-60 seconds."
)

@Composable
fun LiveBufferDialog(
    current: LiveBufferMode,
    onModeSelected: (LiveBufferMode) -> Unit,
    onDismiss: () -> Unit
) {
    val modes = LiveBufferMode.entries
    val colors = AppTheme.colors
    val coroutineScope = rememberCoroutineScope()
    val closeFocusRequester = remember { FocusRequester() }
    val itemFocusRequesters = remember { List(modes.size) { FocusRequester() } }
    val selectedIndex = modes.indexOf(current).coerceAtLeast(0)
    val listState = rememberLazyListState()

    LaunchedEffect(selectedIndex, listState) {
        listState.scrollToItem(selectedIndex)
        delay(16)
        itemFocusRequesters.getOrNull(selectedIndex)?.requestFocus()
            ?: itemFocusRequesters.firstOrNull()?.requestFocus()
    }

    AppDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.5f)
                .clip(RoundedCornerShape(12.dp))
                .background(colors.background)
                .border(1.dp, colors.borderStrong, RoundedCornerShape(12.dp))
                .padding(24.dp)
        ) {
            Column {
                Text(
                    text = "Live Buffer",
                    color = colors.textPrimary,
                    fontSize = 20.sp,
                    fontFamily = AppTheme.fontFamily,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(16.dp))

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    state = listState,
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    itemsIndexed(modes) { index, mode ->
                        val interactionSource = remember { MutableInteractionSource() }
                        val isFocused by interactionSource.collectIsFocusedAsState()
                        var keyDownArmed by remember { mutableStateOf(false) }
                        var keyClickHandled by remember { mutableStateOf(false) }
                        val isSelected = mode == current
                        val borderColor = when {
                            isFocused && isSelected -> colors.focus
                            isFocused -> colors.accentAlt
                            isSelected -> colors.accentSelected
                            else -> colors.borderStrong
                        }
                        val backgroundColor = when {
                            isFocused && isSelected -> colors.panelBackground
                            isFocused -> colors.surfaceAlt
                            isSelected -> colors.panelBackground
                            else -> colors.surface
                        }
                        LaunchedEffect(isFocused) {
                            if (!isFocused) {
                                keyDownArmed = false
                                keyClickHandled = false
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(backgroundColor)
                                .border(1.dp, borderColor, RoundedCornerShape(8.dp))
                                .focusRequester(itemFocusRequesters[index])
                                .focusable(interactionSource = interactionSource)
                                .onKeyEvent {
                                    val isSelectKey =
                                        it.key == Key.Enter ||
                                            it.key == Key.NumPadEnter ||
                                            it.key == Key.DirectionCenter
                                    when (it.type) {
                                        KeyEventType.KeyDown -> {
                                            if (isSelectKey) {
                                                keyDownArmed = true
                                                true
                                            } else false
                                        }
                                        KeyEventType.KeyUp -> {
                                            if (isSelectKey && keyDownArmed) {
                                                keyDownArmed = false
                                                keyClickHandled = true
                                                onModeSelected(mode)
                                                onDismiss()
                                                coroutineScope.launch {
                                                    delay(120)
                                                    keyClickHandled = false
                                                }
                                                true
                                            } else false
                                        }
                                        else -> false
                                    }
                                }
                                .clickable(
                                    interactionSource = interactionSource,
                                    indication = null
                                ) {
                                    if (keyClickHandled) {
                                        keyClickHandled = false
                                    } else {
                                        onModeSelected(mode)
                                        onDismiss()
                                    }
                                }
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (isSelected) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .background(colors.success, CircleShape)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                            }

                            Column {
                                Text(
                                    text = mode.label,
                                    color = colors.textPrimary,
                                    fontSize = 14.sp,
                                    fontFamily = AppTheme.fontFamily,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = LIVE_BUFFER_DESCRIPTIONS[mode] ?: "",
                                    color = colors.textSecondary,
                                    fontSize = 12.sp,
                                    fontFamily = AppTheme.fontFamily,
                                    fontWeight = FontWeight.Normal
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                DialogCloseButton(
                    focusRequester = closeFocusRequester,
                    onDismiss = onDismiss
                )
            }
        }
    }
}
