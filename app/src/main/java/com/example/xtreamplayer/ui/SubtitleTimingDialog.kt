package com.example.xtreamplayer.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.example.xtreamplayer.ui.theme.AppTheme
import java.util.Locale
import kotlinx.coroutines.delay

private const val SLIDER_LIMIT_MS = 30_000L
private const val SLIDER_STEP_MS = 100L
private val JUMP_STEPS_MS = listOf(-1_000L, -500L, -250L, 250L, 500L, 1_000L)

/** A wide strip along the top, so the video and subtitles stay visible while timing them. */
@Composable
fun SubtitleTimingDialog(
    offsetMs: Long,
    onOffsetChange: (Long) -> Unit,
    onDismiss: () -> Unit,
    onCancel: () -> Unit
) {
    AppDialog(
        // Back cancels; only Done keeps the change.
        onDismissRequest = onCancel,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        val window = (LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect {
            window?.setDimAmount(0f)
            // No fade-in, so the box is there as soon as it is asked for.
            window?.setWindowAnimations(0)
        }
        Box(
            modifier = Modifier.fillMaxSize().padding(top = 16.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            TimingPanel(offsetMs, onOffsetChange, onDismiss, onCancel)
        }
    }
}

@Composable
private fun TimingPanel(
    offsetMs: Long,
    onOffsetChange: (Long) -> Unit,
    onDismiss: () -> Unit,
    onCancel: () -> Unit
) {
    val slider = remember { FocusRequester() }
    val jumps = remember { JUMP_STEPS_MS.map { FocusRequester() } }
    val reset = remember { FocusRequester() }
    val cancel = remember { FocusRequester() }
    val done = remember { FocusRequester() }
    // Up from the slider goes back to the jump button last used.
    var lastJump by remember { mutableIntStateOf(JUMP_STEPS_MS.size / 2 - 1) }
    // Until the slider has focus, the buttons above it can't take it and flash.
    var opened by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(60)
        slider.requestFocus()
        opened = true
    }

    // Read and written at press time, so quick presses are not lost between redraws.
    var current by remember(offsetMs) { mutableLongStateOf(offsetMs) }
    fun set(value: Long) {
        current = value.coerceIn(-SLIDER_LIMIT_MS, SLIDER_LIMIT_MS)
        onOffsetChange(current)
    }

    val colors = AppTheme.colors
    Column(
        modifier = Modifier
            // Wider than this only when a large UI or text size needs the room.
            .widthIn(min = 460.dp)
            .width(IntrinsicSize.Max)
            .clip(RoundedCornerShape(12.dp))
            .background(colors.background)
            .border(1.dp, colors.borderStrong, RoundedCornerShape(12.dp))
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            TimingText("Subtitle Timing", Color.White, 16)
            TimingText(formatOffset(offsetMs), colors.accent, 16)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            JUMP_STEPS_MS.forEachIndexed { index, step ->
                // A wider gap separates earlier from later.
                if (index == JUMP_STEPS_MS.size / 2) Spacer(Modifier.width(16.dp))
                JumpButton(
                    label = formatStep(step),
                    modifier = Modifier
                        .focusRequester(jumps[index])
                        .focusProperties {
                            canFocus = opened
                            down = slider
                            if (index == 0) left = jumps[index]
                            if (index == JUMP_STEPS_MS.lastIndex) right = jumps[index]
                        }
                        .onFocusChanged { if (it.isFocused) lastJump = index },
                    onClick = {
                        jumps[index].requestFocus()
                        set(current + step)
                    }
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SliderEnd("Earlier", "If subs are late")
            OffsetSlider(
                offsetMs = offsetMs,
                onStep = { direction -> set(current + direction * SLIDER_STEP_MS) },
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(slider)
                    .focusProperties {
                        up = jumps[lastJump]
                        down = reset
                    }
            )
            SliderEnd("Later", "If subs are early")
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            val width = Modifier.widthIn(min = 84.dp).width(IntrinsicSize.Max)
            val up: () -> Unit = { slider.requestFocus() }
            // The row ends hold still instead of jumping to another row.
            val first = width.focusProperties { left = reset }
            val last = width.focusProperties { right = done }
            DialogCloseButton(reset, { set(0L) }, first, "Reset", up, compact = true)
            DialogCloseButton(cancel, onCancel, width, "Cancel", up, compact = true)
            DialogCloseButton(done, onDismiss, last, "Done", up, compact = true)
        }
    }
}

/** What this direction does, and when to use it. */
@Composable
private fun SliderEnd(direction: String, whenToUse: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        TimingText(direction, Color.White, 12)
        TimingText(whenToUse, AppTheme.colors.textSecondary, 10)
    }
}

/** Left and right move one step; holding the key repeats it. */
@Composable
private fun OffsetSlider(offsetMs: Long, onStep: (Int) -> Unit, modifier: Modifier) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val colors = AppTheme.colors
    Canvas(
        modifier = modifier
            .height(24.dp)
            .onKeyEvent {
                val direction = when (it.key) {
                    Key.DirectionLeft -> -1
                    Key.DirectionRight -> 1
                    else -> return@onKeyEvent false
                }
                if (it.type == KeyEventType.KeyDown) onStep(direction)
                true
            }
            .focusable(interactionSource = interactionSource)
    ) {
        val radius = (if (isFocused) 10.dp else 7.dp).toPx()
        val track = 4.dp.toPx()
        val middle = size.width / 2
        val fraction = (offsetMs.toFloat() / SLIDER_LIMIT_MS).coerceIn(-1f, 1f)
        val thumb = Offset(middle + fraction * (middle - radius), center.y)
        val fill = if (isFocused) colors.accent else colors.textSecondary
        drawLine(
            colors.borderStrong,
            Offset(radius, center.y),
            Offset(size.width - radius, center.y),
            track,
            StrokeCap.Round
        )
        drawLine(fill, center, thumb, track)
        // Zero mark.
        drawLine(Color.White, Offset(middle, 4.dp.toPx()), Offset(middle, size.height - 4.dp.toPx()), 2.dp.toPx())
        drawCircle(fill, radius, thumb)
        if (isFocused) drawCircle(Color.White, radius * 0.45f, thumb)
    }
}

@Composable
private fun JumpButton(label: String, modifier: Modifier, onClick: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val colors = AppTheme.colors
    Box(
        modifier = modifier
            .widthIn(min = 60.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(if (isFocused) colors.accent else colors.borderStrong)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        TimingText(label, if (isFocused) Color.Black else Color.White, 13)
    }
}

@Composable
private fun TimingText(text: String, color: Color, size: Int) {
    Text(
        text = text,
        color = color,
        fontSize = size.sp,
        fontFamily = AppTheme.fontFamily,
        fontWeight = FontWeight.SemiBold
    )
}

private fun formatOffset(offsetMs: Long): String {
    val seconds = String.format(Locale.US, "%.2f", offsetMs / 1000f)
    return if (offsetMs > 0) "+${seconds}s" else "${seconds}s"
}

private fun formatStep(stepMs: Long): String {
    val seconds = (stepMs / 1000f).toString().removeSuffix(".0")
    return if (stepMs > 0) "+${seconds}s" else "${seconds}s"
}
