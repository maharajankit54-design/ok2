package com.vedicpanchang.core.designsystem

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val NotoSansDevanagariFamily = FontFamily(
    Font(R.font.noto_sans_devanagari_regular, FontWeight.Normal),
    Font(R.font.noto_sans_devanagari_regular, FontWeight.Medium),
    Font(R.font.noto_sans_devanagari_semibold, FontWeight.SemiBold),
    Font(R.font.noto_sans_devanagari_semibold, FontWeight.Bold),
)

val RoyalDevanagariHeadingFamily = FontFamily(
    Font(R.font.tiro_devanagari_hindi_regular, FontWeight.Normal),
    Font(R.font.tiro_devanagari_hindi_regular, FontWeight.SemiBold),
    Font(R.font.tiro_devanagari_hindi_regular, FontWeight.Bold),
)

/**
 * Devanagari-first typography with BOTH text size and lineHeight strictly in `sp`
 * so matras never clip even at 200% Android system font scaling on 360dp screens.
 */
fun buildVedicTypography(scale: Float = 1.0f): Typography {
    fun s(v: Float) = (v * scale).sp
    return Typography(
        displaySmall = TextStyle(
            fontFamily = NotoSansDevanagariFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = s(28f),
            lineHeight = s(36f),
            fontFeatureSettings = "tnum"
        ),
        headlineSmall = TextStyle(
            fontFamily = RoyalDevanagariHeadingFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = s(20f),
            lineHeight = s(28f)
        ),
        titleMedium = TextStyle(
            fontFamily = NotoSansDevanagariFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = s(17f),
            lineHeight = s(25f)
        ),
        bodyLarge = TextStyle(
            fontFamily = NotoSansDevanagariFamily,
            fontWeight = FontWeight.Normal,
            fontSize = s(16f),
            lineHeight = s(25f)
        ),
        bodyMedium = TextStyle(
            fontFamily = NotoSansDevanagariFamily,
            fontWeight = FontWeight.Normal,
            fontSize = s(15f),
            lineHeight = s(23f)
        ),
        labelLarge = TextStyle(
            fontFamily = NotoSansDevanagariFamily,
            fontWeight = FontWeight.Medium,
            fontSize = s(14f),
            lineHeight = s(21f),
            fontFeatureSettings = "tnum"
        ),
        labelMedium = TextStyle(
            fontFamily = NotoSansDevanagariFamily,
            fontWeight = FontWeight.Medium,
            fontSize = s(12f),
            lineHeight = s(16f)
        )
    )
}
