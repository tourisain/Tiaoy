package com.tourisain.tiaoy.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.tourisain.tiaoy.audio.TunerEngine
import com.tourisain.tiaoy.model.Instrument
import com.tourisain.tiaoy.model.Music
import com.tourisain.tiaoy.model.NoteTarget
import com.tourisain.tiaoy.model.Tuning
import java.util.Locale
import kotlin.math.abs

private data class ShownNote(val name: String, val octave: Int)

@Composable
fun TunerScreen(
    backdrop: LayerBackdrop,
    instrument: Instrument,
    tuning: Tuning,
    a4: Int,
    reading: TunerEngine.Reading?,
    listening: Boolean,
    microphoneBlocked: Boolean,
    notice: String?,
    onListenClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var lockedString by remember(instrument.id, tuning.name) { mutableStateOf<Int?>(null) }

    val target: NoteTarget? = reading?.let {
        Music.targetFor(it.frequency, tuning, a4, lockedString)
    }
    val lockedTarget: NoteTarget? = remember(lockedString, tuning.name, a4) {
        lockedString?.let { index ->
            val note = tuning.strings.getOrNull(index) ?: return@let null
            val midi = Music.midiOf(note)
            NoteTarget(
                midi = midi,
                name = Music.nameOfMidi(midi),
                octave = Music.octaveOfMidi(midi),
                frequency = Music.frequencyOfMidi(midi, a4),
                cents = 0.0,
                stringIndex = index
            )
        }
    }
    val shown = target ?: lockedTarget
    val shownNote = shown?.let { ShownNote(it.name, it.octave) }
    val cents = target?.cents
    val tuned = cents != null && abs(cents) < 4.0
    val activeString = target?.stringIndex ?: lockedString

    val animatedCents by animateFloatAsState(
        targetValue = cents?.toFloat()?.coerceIn(-50f, 50f) ?: 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = 520f
        ),
        label = "centsMotion"
    )
    val tuneScale by animateFloatAsState(
        targetValue = if (tuned) 1.045f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = 520f
        ),
        label = "tuneScale"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.weight(0.42f))

        Box(
            modifier = Modifier.height(184.dp),
            contentAlignment = Alignment.Center
        ) {
            AnimatedContent(
                targetState = shownNote,
                transitionSpec = {
                    (
                        fadeIn(animationSpec = tween(220)) +
                            scaleIn(
                                initialScale = 0.92f,
                                animationSpec = tween(260)
                            )
                        ).togetherWith(
                        fadeOut(animationSpec = tween(130)) +
                            scaleOut(
                                targetScale = 1.04f,
                                animationSpec = tween(160)
                            )
                    )
                },
                contentAlignment = Alignment.Center,
                label = "noteChange"
            ) { note ->
                if (note == null) {
                    BasicText(
                        text = "—",
                        style = T.noteIdle,
                        maxLines = 1,
                        softWrap = false
                    )
                } else {
                    Row(verticalAlignment = Alignment.Bottom) {
                        BasicText(
                            text = note.name,
                            style = T.note,
                            maxLines = 1,
                            softWrap = false
                        )
                        BasicText(
                            text = note.octave.toString(),
                            modifier = Modifier.padding(start = 7.dp, bottom = 31.dp),
                            style = T.octave
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        Box(
            modifier = Modifier.height(16.dp),
            contentAlignment = Alignment.Center
        ) {
            if (target != null) {
                val centsLabel = if (tuned) {
                    "IN TUNE"
                } else {
                    String.format(Locale.US, "%+.0f¢", animatedCents)
                }
                BasicText(
                    text = centsLabel,
                    modifier = Modifier.graphicsLayer {
                        scaleX = tuneScale
                        scaleY = tuneScale
                    },
                    style = if (tuned) T.centsTuned else T.cents
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        CentsGauge(
            cents = animatedCents,
            active = target != null,
            tuned = tuned,
            modifier = Modifier.fillMaxWidth(0.92f)
        )

        Spacer(Modifier.height(24.dp))

        if (tuning.strings.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                tuning.strings.forEachIndexed { index, label ->
                    val selected = activeString == index
                    val labelColor by animateColorAsState(
                        targetValue = if (selected) Ink else Tertiary,
                        animationSpec = tween(180),
                        label = "stringColor"
                    )
                    Pressable(
                        onClick = {
                            lockedString = if (lockedString == index) null else index
                        },
                        modifier = Modifier.weight(1f),
                        shape = CircleShape
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            BasicText(
                                text = Music.stringLabel(label),
                                style = T.overline.copy(
                                    color = labelColor,
                                    letterSpacing = 0.8.sp
                                )
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.weight(1f))

        if (notice != null) {
            BasicText(
                text = notice,
                style = T.micro.copy(
                    color = Secondary,
                    fontSize = 10.sp,
                    letterSpacing = 0.9.sp
                )
            )
            Spacer(Modifier.height(10.dp))
        }

        GlassPill(
            backdrop = backdrop,
            onClick = onListenClick,
            modifier = Modifier.width(184.dp),
            height = 56.dp,
            contentDescription = if (listening) "Stop listening" else "Listen",
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 22.dp)
        ) {
            BasicText(
                text = when {
                    listening -> "Stop"
                    microphoneBlocked -> "Allow"
                    else -> "Listen"
                },
                style = T.button
            )
        }

        Spacer(Modifier.height(22.dp))
    }
}

@Composable
private fun CentsGauge(
    cents: Float,
    active: Boolean,
    tuned: Boolean,
    modifier: Modifier = Modifier
) {
    val gaugeAlpha by animateFloatAsState(
        targetValue = if (active) 1f else 0.28f,
        animationSpec = spring(stiffness = 500f),
        label = "gaugeAlpha"
    )
    val needleColor by animateColorAsState(
        targetValue = if (tuned) Ink else Ink.copy(alpha = 0.62f),
        animationSpec = tween(180),
        label = "needleColor"
    )

    Canvas(
        modifier = modifier.height(58.dp)
    ) {
        val centerX = size.width / 2f
        val baseline = size.height - 2.dp.toPx()
        val half = size.width / 2f - 6.dp.toPx()
        val tickColor = HairlineStrong

        drawLine(
            color = tickColor,
            start = Offset(0f, baseline),
            end = Offset(size.width, baseline),
            strokeWidth = 0.7.dp.toPx()
        )

        for (value in -50..50 step 5) {
            if (value % 25 != 0) {
                val x = centerX + value / 50f * half
                drawLine(
                    color = tickColor,
                    start = Offset(x, baseline - 5.dp.toPx()),
                    end = Offset(x, baseline),
                    strokeWidth = 0.65.dp.toPx()
                )
            }
        }
        for (value in intArrayOf(-50, -25, 0, 25, 50)) {
            val x = centerX + value / 50f * half
            drawLine(
                color = if (value == 0) Ink.copy(alpha = 0.55f) else tickColor,
                start = Offset(x, baseline - 10.dp.toPx()),
                end = Offset(x, baseline),
                strokeWidth = if (value == 0) 0.9.dp.toPx() else 0.7.dp.toPx()
            )
        }

        val needleX = centerX + cents / 50f * half
        val ink = needleColor.copy(alpha = needleColor.alpha * gaugeAlpha)
        drawLine(
            color = ink,
            start = Offset(needleX, 6.dp.toPx()),
            end = Offset(needleX, baseline),
            strokeWidth = 1.15.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawCircle(
            color = ink,
            radius = 2.7.dp.toPx(),
            center = Offset(needleX, 6.dp.toPx())
        )
    }
}