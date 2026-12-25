package com.tourisain.tiaoy.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.backdrops.LayerBackdrop

@Composable
fun TopBar(
    backdrop: LayerBackdrop,
    onSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.height(44.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            BasicText(text = "Tiaoy", style = T.brand)
        }
        Spacer(Modifier.weight(1f))
        GlassCircle(
            backdrop = backdrop,
            onClick = onSettings,
            size = 44.dp,
            contentDescription = "Settings"
        ) {
            SettingsGlyph()
        }
    }
}

@Composable
fun SettingsGlyph(modifier: Modifier = Modifier) {
    Canvas(modifier.size(19.dp)) {
        val line = 1.15.dp.toPx()
        val knob = 2.25.dp.toPx()
        val ys = floatArrayOf(size.height * 0.24f, size.height * 0.5f, size.height * 0.76f)
        val knobs = floatArrayOf(size.width * 0.66f, size.width * 0.36f, size.width * 0.56f)
        for (i in ys.indices) {
            drawLine(
                color = Ink,
                start = Offset(0f, ys[i]),
                end = Offset(size.width, ys[i]),
                strokeWidth = line,
                cap = StrokeCap.Round
            )
            drawCircle(
                color = LimeWhite,
                radius = knob + 1.4.dp.toPx(),
                center = Offset(knobs[i], ys[i])
            )
            drawCircle(
                color = Ink,
                radius = knob,
                center = Offset(knobs[i], ys[i]),
                style = Stroke(width = line)
            )
        }
    }
}

@Composable
fun CloseGlyph(modifier: Modifier = Modifier, color: Color = Ink) {
    Canvas(modifier.size(12.dp)) {
        val stroke = 1.15.dp.toPx()
        drawLine(
            color = color,
            start = Offset(0f, 0f),
            end = Offset(size.width, size.height),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = color,
            start = Offset(size.width, 0f),
            end = Offset(0f, size.height),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun Overline(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Secondary
) {
    BasicText(
        text = text,
        modifier = modifier,
        style = T.overline.copy(color = color)
    )
}

@Composable
fun BottomTabs(
    backdrop: LayerBackdrop,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    GlassSurface(
        backdrop = backdrop,
        modifier = modifier
            .fillMaxWidth(0.70f)
            .height(54.dp),
        shape = RoundedCornerShape(28.dp)
    ) {
        Row(Modifier.fillMaxSize().padding(horizontal = 5.dp)) {
            TabItem("Tuner", selected == 0, Modifier.weight(1f)) { onSelect(0) }
            TabItem("Metronome", selected == 1, Modifier.weight(1f)) { onSelect(1) }
        }
    }
}

@Composable
private fun TabItem(
    label: String,
    active: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Pressable(
        onClick = onClick,
        modifier = modifier.fillMaxHeight(),
        shape = RoundedCornerShape(24.dp)
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            BasicText(
                text = label,
                style = T.tab.copy(color = if (active) Ink else Secondary)
            )
        }
    }
}