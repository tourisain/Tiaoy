package com.tourisain.tiaoy.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.tourisain.tiaoy.R

val LimeWhite = Color(0xFFF3F2EB)
val LimeLight = Color(0xFFFAF9F4)
val LimeDeep = Color(0xFFE7E5DA)
val Paper = Color(0xFFF7F6F0)
val Ink = Color(0xFF0F0F0D)
val Secondary = Color(0xFF6E6A60)
val Tertiary = Color(0xFFA39E92)
val Hairline = Color(0x140F0F0D)
val HairlineStrong = Color(0x260F0F0D)

val BrandFont = FontFamily(
    Font(R.font.bodoni_regular, FontWeight.Normal),
    Font(R.font.bodoni_medium, FontWeight.Medium)
)

val NumberFont = FontFamily(
    Font(R.font.cormorant_light, FontWeight.Light),
    Font(R.font.cormorant_regular, FontWeight.Normal),
    Font(R.font.cormorant_medium, FontWeight.Medium),
    Font(R.font.cormorant_italic, FontWeight.Normal, FontStyle.Italic)
)

val SansFont = FontFamily(
    Font(R.font.inter_light, FontWeight.Light),
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium)
)

object T {
    val brand = TextStyle(
        fontFamily = BrandFont,
        fontWeight = FontWeight.Medium,
        fontSize = 27.sp,
        letterSpacing = 0.2.sp,
        color = Ink
    )
    val overline = TextStyle(
        fontFamily = SansFont,
        fontWeight = FontWeight.Medium,
        fontSize = 9.5.sp,
        letterSpacing = 2.1.sp,
        color = Secondary
    )
    val overlineInk = overline.copy(color = Ink)
    val micro = TextStyle(
        fontFamily = SansFont,
        fontWeight = FontWeight.Normal,
        fontSize = 8.5.sp,
        letterSpacing = 0.9.sp,
        color = Tertiary
    )
    val body = TextStyle(
        fontFamily = SansFont,
        fontWeight = FontWeight.Normal,
        fontSize = 12.5.sp,
        lineHeight = 19.sp,
        color = Secondary
    )
    val note = TextStyle(
        fontFamily = NumberFont,
        fontWeight = FontWeight.Light,
        fontSize = 146.sp,
        lineHeight = 142.sp,
        letterSpacing = (-3).sp,
        color = Ink
    )
    val noteIdle = note.copy(color = Tertiary.copy(alpha = 0.62f))
    val octave = TextStyle(
        fontFamily = SansFont,
        fontWeight = FontWeight.Light,
        fontSize = 22.sp,
        letterSpacing = 0.5.sp,
        color = Secondary
    )
    val cents = TextStyle(
        fontFamily = SansFont,
        fontWeight = FontWeight.Medium,
        fontSize = 10.sp,
        letterSpacing = 1.7.sp,
        color = Secondary
    )
    val centsTuned = cents.copy(color = Ink)
    val bpm = TextStyle(
        fontFamily = NumberFont,
        fontWeight = FontWeight.Light,
        fontSize = 126.sp,
        lineHeight = 124.sp,
        letterSpacing = (-4).sp,
        color = Ink
    )
    val unit = TextStyle(
        fontFamily = SansFont,
        fontWeight = FontWeight.Light,
        fontSize = 12.sp,
        letterSpacing = 0.3.sp,
        color = Secondary
    )
    val button = TextStyle(
        fontFamily = SansFont,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        letterSpacing = 1.6.sp,
        color = Ink
    )
    val tab = TextStyle(
        fontFamily = SansFont,
        fontWeight = FontWeight.Medium,
        fontSize = 10.5.sp,
        letterSpacing = 1.5.sp,
        color = Secondary
    )
    val sheetTitle = TextStyle(
        fontFamily = BrandFont,
        fontWeight = FontWeight.Normal,
        fontSize = 27.sp,
        letterSpacing = 0.2.sp,
        color = Ink
    )
    val tuning = TextStyle(
        fontFamily = NumberFont,
        fontWeight = FontWeight.Normal,
        fontSize = 19.sp,
        letterSpacing = 0.1.sp,
        color = Ink
    )
    val tuningIdle = tuning.copy(color = Secondary)
    val instrument = TextStyle(
        fontFamily = SansFont,
        fontWeight = FontWeight.Medium,
        fontSize = 10.sp,
        letterSpacing = 1.5.sp,
        color = Tertiary
    )
    val instrumentActive = instrument.copy(color = Ink)
    val value = TextStyle(
        fontFamily = NumberFont,
        fontWeight = FontWeight.Light,
        fontSize = 54.sp,
        lineHeight = 58.sp,
        letterSpacing = (-1).sp,
        color = Ink
    )
}