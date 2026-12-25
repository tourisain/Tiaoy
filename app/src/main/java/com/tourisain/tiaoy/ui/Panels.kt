package com.tourisain.tiaoy.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.tourisain.tiaoy.model.Instrument
import com.tourisain.tiaoy.model.Music
import com.tourisain.tiaoy.model.Tuning
import java.util.Locale

@Composable
fun InstrumentPicker(
    backdrop: LayerBackdrop,
    instrument: Instrument,
    tuning: Tuning,
    onInstrument: (String) -> Unit,
    onTuning: (Int) -> Unit,
    onClose: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    GlassPanel(
        backdrop = backdrop,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(interactionSource = interaction, indication = null) {}
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 26.dp, vertical = 24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BasicText(
                    text = "Instrument",
                    modifier = Modifier.weight(1f),
                    style = T.sheetTitle
                )
                GlassCircle(
                    backdrop = backdrop,
                    onClick = onClose,
                    size = 38.dp,
                    contentDescription = "Close"
                ) {
                    CloseGlyph()
                }
            }

            Spacer(Modifier.height(18.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(23.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Music.instruments.forEach { item ->
                    val selected = item.id == instrument.id
                    Pressable(
                        onClick = { onInstrument(item.id) },
                        shape = CircleShape
                    ) {
                        BasicText(
                            text = item.name.uppercase(Locale.US),
                            modifier = Modifier.padding(vertical = 7.dp),
                            style = if (selected) T.instrumentActive else T.instrument
                        )
                    }
                }
            }

            Spacer(Modifier.height(18.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                instrument.tunings.forEachIndexed { index, item ->
                    val selected = item == tuning || item.name == tuning.name
                    Pressable(
                        onClick = { onTuning(index) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        BasicText(
                            text = item.name,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 13.dp),
                            style = if (selected) T.tuning else T.tuningIdle
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsPanel(
    backdrop: LayerBackdrop,
    a4: Int,
    instrumentName: String,
    tuningName: String,
    versionName: String,
    onInstrumentClick: () -> Unit,
    onA4Change: (Int) -> Unit,
    onClose: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    GlassPanel(
        backdrop = backdrop,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(interactionSource = interaction, indication = null) {}
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 26.dp, vertical = 24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BasicText(
                    text = "Settings",
                    modifier = Modifier.weight(1f),
                    style = T.sheetTitle
                )
                GlassCircle(
                    backdrop = backdrop,
                    onClick = onClose,
                    size = 38.dp,
                    contentDescription = "Close"
                ) {
                    CloseGlyph()
                }
            }

            Spacer(Modifier.height(22.dp))

            Pressable(
                onClick = onInstrumentClick,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Overline("INSTRUMENT")
                    BasicText(
                        text = "$instrumentName · $tuningName",
                        style = T.tuning.copy(
                            fontSize = 16.sp,
                            color = Secondary
                        )
                    )
                }
            }

            Spacer(Modifier.height(18.dp))
            Overline("A4")
            Spacer(Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                GlassCircle(
                    backdrop = backdrop,
                    onClick = { onA4Change(a4 - 1) },
                    size = 42.dp,
                    contentDescription = "Lower concert pitch"
                ) {
                    BasicText(
                        text = "−",
                        style = T.unit.copy(
                            fontSize = 22.sp,
                            color = Ink,
                            fontWeight = androidx.compose.ui.text.font.FontWeight.Light
                        )
                    )
                }
                Spacer(Modifier.width(18.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    BasicText(text = a4.toString(), style = T.value)
                    BasicText(
                        text = "Hz",
                        modifier = Modifier.padding(start = 5.dp, bottom = 11.dp),
                        style = T.micro.copy(color = Secondary, letterSpacing = 1.2.sp)
                    )
                }
                Spacer(Modifier.width(18.dp))
                GlassCircle(
                    backdrop = backdrop,
                    onClick = { onA4Change(a4 + 1) },
                    size = 42.dp,
                    contentDescription = "Raise concert pitch"
                ) {
                    BasicText(
                        text = "+",
                        style = T.unit.copy(
                            fontSize = 21.sp,
                            color = Ink,
                            fontWeight = androidx.compose.ui.text.font.FontWeight.Light
                        )
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
            Overline("ABOUT")
            Spacer(Modifier.height(8.dp))

            BasicText(
                text = "Tiaoy",
                style = T.brand.copy(fontSize = 18.sp)
            )
            Spacer(Modifier.height(3.dp))
            BasicText(
                text = "Version $versionName",
                style = T.micro.copy(color = Secondary, letterSpacing = 0.8.sp)
            )
            Spacer(Modifier.height(9.dp))
            BasicText(
                text = "Developer",
                style = T.micro.copy(color = Tertiary, letterSpacing = 1.1.sp)
            )
            Spacer(Modifier.height(3.dp))
            BasicText(
                text = "tourisain@163.com",
                style = T.body.copy(color = Secondary, fontSize = 12.sp)
            )
        }
    }
}
