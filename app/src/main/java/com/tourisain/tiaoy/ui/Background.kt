package com.tourisain.tiaoy.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.tourisain.tiaoy.R

@Composable
private fun rememberGrainBrush(): ShaderBrush {
    val grain = ImageBitmap.imageResource(R.drawable.paper_grain)
    return remember(grain) {
        ShaderBrush(ImageShader(grain, TileMode.Repeated, TileMode.Repeated))
    }
}

/** Limewash white, lit from the upper left, with a quiet paper grain. */
@Composable
fun LimeBackground(
    backdrop: LayerBackdrop,
    modifier: Modifier = Modifier
) {
    val grain = rememberGrainBrush()
    Box(
        modifier = modifier
            .fillMaxSize()
            .layerBackdrop(backdrop)
    ) {
        Canvas(Modifier.fillMaxSize()) {
            drawRect(LimeWhite)
            drawRect(
                Brush.verticalGradient(
                    colors = listOf(LimeLight, LimeWhite, LimeDeep),
                    startY = 0f,
                    endY = size.height
                )
            )

            val lightCenter = Offset(size.width * 0.04f, size.height * 0.08f)
            val lightRadius = size.width * 1.12f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.82f),
                        Color.White.copy(alpha = 0.18f),
                        Color.White.copy(alpha = 0f)
                    ),
                    center = lightCenter,
                    radius = lightRadius
                ),
                radius = lightRadius,
                center = lightCenter
            )

            val shadeCenter = Offset(size.width * 0.98f, size.height * 0.66f)
            val shadeRadius = size.width * 0.82f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF8E897B).copy(alpha = 0.10f),
                        Color(0xFF8E897B).copy(alpha = 0.03f),
                        Color(0xFF8E897B).copy(alpha = 0f)
                    ),
                    center = shadeCenter,
                    radius = shadeRadius
                ),
                radius = shadeRadius,
                center = shadeCenter
            )

            drawRect(brush = grain, alpha = 0.24f)
        }

    }
}