package com.example.xtreamplayer.ui

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.example.xtreamplayer.ui.theme.AppTheme
import com.example.xtreamplayer.update.ReleaseNoteLine
import com.example.xtreamplayer.update.UpdateRelease
import com.example.xtreamplayer.update.releaseNoteLines
import kotlin.math.max
import kotlin.math.min
import kotlinx.coroutines.launch

@Composable
internal fun UpdatePromptDialog(
    release: UpdateRelease,
    isDownloading: Boolean,
    onUpdate: () -> Unit,
    onLater: () -> Unit
) {
    val colors = AppTheme.colors
    val shape = RoundedCornerShape(16.dp)
    val updateFocusRequester = remember { FocusRequester() }
    val laterFocusRequester = remember { FocusRequester() }
    val notesFocusRequester = remember { FocusRequester() }
    val noteLines = remember(release.notes) { releaseNoteLines(release.notes) }
    val notesScroll = rememberScrollState()
    var notesFocused by remember { mutableStateOf(false) }
    val notesScrollable = notesScroll.maxValue > 0 && notesScroll.maxValue < Int.MAX_VALUE

    LaunchedEffect(isDownloading) {
        if (!isDownloading) {
            updateFocusRequester.requestFocus()
        }
    }
    AppDialog(
        // Back from inside the notes goes to the buttons first; from a button it closes.
        onDismissRequest = {
            if (notesFocused) updateFocusRequester.requestFocus() else onLater()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        // Read inside the dialog, so it follows the app's UI scale.
        val maxHeight =
            with(LocalDensity.current) {
                (LocalContext.current.resources.displayMetrics.heightPixels * 0.85f).toDp()
            }
        Column(
            modifier = Modifier
                // Keep this dialog narrower so it feels centered on large TV screens.
                // Follow-up tune to keep the popup visually compact on wide displays.
                .fillMaxWidth(0.40f)
                .widthIn(min = 360.dp, max = 680.dp)
                .heightIn(max = maxHeight)
                .clip(shape)
                .background(colors.surface)
                .border(1.dp, colors.borderStrong, shape)
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Update available",
                color = colors.textPrimary,
                fontSize = 22.sp,
                fontFamily = AppTheme.fontFamily,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Version ${release.versionName} is ready to install.",
                color = colors.textSecondary,
                fontSize = 14.sp,
                fontFamily = AppTheme.fontFamily
            )
            if (noteLines.isNotEmpty()) {
                // Takes only what it needs, and gives way to the buttons when it is long.
                ReleaseNotesBox(
                    lines = noteLines,
                    scrollState = notesScroll,
                    focusRequester = notesFocusRequester,
                    onFocusChange = { notesFocused = it },
                    modifier = Modifier.weight(1f, fill = false)
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            if (isDownloading) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.backgroundAlt)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Downloading update...",
                        color = colors.textSecondary,
                        fontSize = 13.sp,
                        fontFamily = AppTheme.fontFamily
                    )
                    LinearProgressIndicator(
                        progress = { 0.35f },
                        modifier = Modifier.fillMaxWidth(),
                        color = colors.accent,
                        trackColor = colors.surfaceAlt
                    )
                }
            } else {
                Text(
                    text = "Install now or choose Later.",
                    color = colors.textTertiary,
                    fontSize = 13.sp,
                    fontFamily = AppTheme.fontFamily
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FocusableButton(
                    onClick = onUpdate,
                    enabled = !isDownloading,
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .focusRequester(updateFocusRequester)
                        .focusProperties {
                            if (notesScrollable) up = notesFocusRequester
                        },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = colors.textOnAccent,
                        disabledContainerColor = colors.surfaceAlt,
                        disabledContentColor = colors.textTertiary
                    ),
                    shape = RoundedCornerShape(12.dp),
                    focusBorderWidth = 1.dp,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = if (isDownloading) "Updating..." else "Update now",
                        fontFamily = AppTheme.fontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                FocusableButton(
                    onClick = onLater,
                    enabled = !isDownloading,
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .focusRequester(laterFocusRequester)
                        .focusProperties {
                            if (notesScrollable) up = notesFocusRequester
                        },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.surfaceAlt,
                        contentColor = colors.textPrimary,
                        disabledContainerColor = colors.surfaceAlt,
                        disabledContentColor = colors.textTertiary
                    ),
                    shape = RoundedCornerShape(12.dp),
                    focusBorderWidth = 1.dp,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = "Later",
                        fontFamily = AppTheme.fontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}


@Composable
private fun ReleaseNotesBox(
    lines: List<ReleaseNoteLine>,
    scrollState: ScrollState,
    focusRequester: FocusRequester,
    onFocusChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AppTheme.colors
    val scope = rememberCoroutineScope()
    var isFocused by remember { mutableStateOf(false) }
    val scrollable = scrollState.maxValue > 0 && scrollState.maxValue < Int.MAX_VALUE
    val step = with(LocalDensity.current) { 60.dp.toPx() }
    val shape = RoundedCornerShape(10.dp)

    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(shape)
                .background(colors.backgroundAlt)
                .border(1.dp, if (isFocused) colors.accent else colors.backgroundAlt, shape)
                .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "What's new",
            color = colors.textPrimary,
            fontSize = 14.sp,
            fontFamily = AppTheme.fontFamily,
            fontWeight = FontWeight.SemiBold
        )
        Column(
            modifier =
                Modifier
                    .weight(1f, fill = false)
                    .focusRequester(focusRequester)
                    .onFocusChanged {
                        isFocused = it.isFocused
                        onFocusChange(it.isFocused)
                    }
                    // Up and down scroll until an end is reached, then move on as usual.
                    .onPreviewKeyEvent { event ->
                        val direction =
                            when (event.key) {
                                Key.DirectionDown -> if (scrollState.canScrollForward) 1 else 0
                                Key.DirectionUp -> if (scrollState.canScrollBackward) -1 else 0
                                else -> 0
                            }
                        if (direction != 0 && event.type == KeyEventType.KeyDown) {
                            scope.launch { scrollState.animateScrollBy(direction * step) }
                        }
                        direction != 0
                    }
                    .focusable(enabled = scrollable)
                    // A bar on the right shows there is more to read.
                    .drawWithContent {
                        drawContent()
                        if (scrollable) {
                            val width = 3.dp.toPx()
                            val full = size.height + scrollState.maxValue
                            val thumb = size.height * size.height / full
                            val top = size.height * scrollState.value / full
                            drawRoundRect(
                                color = colors.textTertiary,
                                topLeft = Offset(size.width - width, top),
                                size = Size(width, thumb),
                                cornerRadius = CornerRadius(width / 2)
                            )
                        }
                    }
                    .verticalScroll(scrollState)
                    .padding(end = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            lines.forEach { line ->
                Row {
                    if (line.isBullet) {
                        Text(
                            text = "\u2022",
                            color = colors.textSecondary,
                            fontSize = 13.sp,
                            modifier = Modifier.width(14.dp)
                        )
                    }
                    Text(
                        text = line.text,
                        color = if (line.isHeading) colors.textPrimary else colors.textSecondary,
                        fontSize = 13.sp,
                        fontFamily = AppTheme.fontFamily,
                        fontWeight = if (line.isHeading) FontWeight.SemiBold else FontWeight.Normal
                    )
                }
            }
        }
    }
}
