package com.tourisain.tiaoy.ui

import android.os.SystemClock
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.backdrops.LayerBackdrop
import kotlin.math.roundToInt

@Composable
fun MetronomeScreen(
    backdrop: LayerBackdrop,
    bpm: Int,
    beatsPerBar: Int,
    playing: Boolean,
    currentBeat: Int,
    notice: String?,
    onBpmChange: (Int) -> Unit,
    onBeatsChange: (Int) -> Unit,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val taps = remember { mutableStateListOf<Long>() }

    fun tapTempo() {
        val now = SystemClock.elapsedRealtime()
        if (taps.isNotEmpty() && now - taps.last() > 2500L) taps.clear()
        taps.add(now)
        while (taps.size > 5) taps.removeAt(0)
        if (taps.size >= 2) {
            var total = 0L
            for (i in 1 until taps.size) total += taps[i] - taps[i - 1]
            val average = total.toDouble() / (taps.size - 1)
            if (average > 0.0) {
                onBpmChange((60000.0 / average).roundToInt().coerceIn(30, 300))
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(24.dp))

        BasicText(
            text = bpm.toString(),
            style = T.bpm,
            maxLines = 1,
            softWrap = false
        )
        BasicText(
            text = "BPM",
            style = T.micro.copy(color = Secondary, letterSpacing = 2.2.sp)
        )

        Spacer(Modifier.height(28.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            for (index in 0 until beatsPerBar) {
                BeatDot(
                    active = playing && currentBeat == index,
                    downbeat = index == 0
                )
            }
        }

        Spacer(Modifier.height(30.dp))

        TempoSlider(
            value = bpm,
            onValueChange = onBpmChange,
            modifier = Modifier.fillMaxWidth(0.86f)
        )

        Spacer(Modifier.height(22.dp))

        MeterControl(
            beatsPerBar = beatsPerBar,
            onBeatsChange = onBeatsChange
        )

        Spacer(Modifier.weight(1f))

        if (notice != null) {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                BasicText(
                    text = notice,
                    style = T.micro.copy(
                        color = Secondary,
                        fontSize = 10.sp,
                        letterSpacing = 0.9.sp
                    )
                )
            }
            Spacer(Modifier.height(12.dp))
        }

        GlassPill(
            backdrop = backdrop,
            onClick = onToggle,
            modifier = Modifier.width(164.dp),
            height = 58.dp,
            contentDescription = if (playing) "Stop metronome" else "Start metronome",
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp)
        ) {
            BasicText(
                text = if (playing) "Stop" else "Start",
                style = T.button
            )
        }

        Spacer(Modifier.height(12.dp))

        Pressable(onClick = ::tapTempo, shape = CircleShape) {
            BasicText(
                text = "TAP",
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                style = T.overline.copy(color = Secondary)
            )
        }

        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun BeatDot(active: Boolean, downbeat: Boolean) {
    val scale by animateFloatAsState(
        targetValue = if (active) 1.55f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = 1000f
        ),
        label = "beatScale"
    )
    val opacity by animateFloatAsState(
        targetValue = if (active) 1f else 0.34f,
        animationSpec = spring(stiffness = 800f),
        label = "beatAlpha"
    )
    Box(
        modifier = Modifier
            .size(if (downbeat) 8.dp else 7.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .alpha(opacity)
            .background(Ink, CircleShape)
    )
}

@Composable
private fun MeterControl(
    beatsPerBar: Int,
    onBeatsChange: (Int) -> Unit
) {
    val signatures = listOf(2 to "2/4", 3 to "3/4", 4 to "4/4", 6 to "6/8")
    val index = signatures.indexOfFirst { it.first == beatsPerBar }.coerceAtLeast(0)
    val label = signatures[index].second

    Pressable(
        onClick = { onBeatsChange(signatures[(index + 1) % signatures.size].first) },
        shape = CircleShape
    ) {
        BasicText(
            text = label,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            style = T.overline.copy(color = Secondary)
        )
    }
}

@Composable
private fun TempoSlider(
    value: Int,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val min = 30f
    val max = 300f
    val currentOnValueChange by rememberUpdatedState(onValueChange)

    Box(
        modifier = modifier
            .height(44.dp)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val inset = 8.dp.toPx()
                    fun update(positionX: Float) {
                        val fraction = ((positionX - inset) / (size.width - inset * 2f))
                            .coerceIn(0f, 1f)
                        currentOnValueChange((min + fraction * (max - min)).roundToInt())
                    }
                    update(down.position.x)
                    down.consume()
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        update(change.position.x)
                        change.consume()
                    }
                }
            }
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val centerY = size.height / 2f
            val inset = 8.dp.toPx()
            val fraction = ((value - min) / (max - min)).coerceIn(0f, 1f)
            val x = inset + (size.width - inset * 2f) * fraction

            drawLine(
                color = HairlineStrong,
                start = Offset(inset, centerY),
                end = Offset(size.width - inset, centerY),
                strokeWidth = 0.8.dp.toPx()
            )
            drawLine(
                color = Ink,
                start = Offset(inset, centerY),
                end = Offset(x, centerY),
                strokeWidth = 1.dp.toPx()
            )
            drawCircle(
                color = LimeWhite,
                radius = 7.dp.toPx(),
                center = Offset(x, centerY)
            )
            drawCircle(
                color = Ink,
                radius = 4.6.dp.toPx(),
                center = Offset(x, centerY)
            )
        }
    }
}