package com.EcoBit.PlanetGo.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.EcoBit.PlanetGo.R

/** Paleta del sistema visual "Mi Huella Verde" (Figma · 00 Sistema visual). */
object PG {
    // Hoja (principal)
    val Leaf = Color(0xFF35C46B)
    val LeafDark = Color(0xFF23964F)
    val LeafLight = Color(0xFFE3F5E9)
    // Sol · Energía
    val Sun = Color(0xFFFFC23D)
    val SunDark = Color(0xFFDFA21D)
    val SunLight = Color(0xFFFEF3D6)
    // Agua
    val Water = Color(0xFF3DA8F5)
    val WaterDark = Color(0xFF2186D2)
    val WaterLight = Color(0xFFE0EFFB)
    // Aire
    val Air = Color(0xFF9B8AFB)
    val AirDark = Color(0xFF7B69E3)
    val AirLight = Color(0xFFEDEAFD)
    // Suelo
    val Soil = Color(0xFFC98A4B)
    val SoilDark = Color(0xFFA86D33)
    val SoilLight = Color(0xFFF4E8DB)
    // Coral · Racha
    val Coral = Color(0xFFFF7B4A)
    val CoralLight = Color(0xFFFDE8E0)

    val Background = Color(0xFFF3F8F1)
    val Card = Color.White
    val Ink = Color(0xFF173A2A)
    val InkSoft = Color(0xFF5E7268)
    val Muted = Color(0xFF9AA8A0)
    val Line = Color(0xFFE3EBE4)
    val Locked = Color(0xFFDDE5DE)
    val LockedDark = Color(0xFFC3CEC5)
    val ScannerBg = Color(0xFF163A2B)
    val Gray = Color(0xFF8C9A92)
    val GrayLight = Color(0xFFEDF1EE)
}

@Immutable
data class TopicColors(val main: Color, val dark: Color, val light: Color)

fun topicColors(topic: String): TopicColors = when (topic) {
    "energia" -> TopicColors(PG.Sun, PG.SunDark, PG.SunLight)
    "agua" -> TopicColors(PG.Water, PG.WaterDark, PG.WaterLight)
    "aire" -> TopicColors(PG.Air, PG.AirDark, PG.AirLight)
    "suelo" -> TopicColors(PG.Soil, PG.SoilDark, PG.SoilLight)
    else -> TopicColors(PG.Leaf, PG.LeafDark, PG.LeafLight)
}

/** Colores de los botes de basura (NOM / CDMX). */
fun binColors(bin: String): TopicColors = when (bin) {
    "organico" -> TopicColors(PG.Leaf, PG.LeafDark, PG.LeafLight)
    "reciclable" -> TopicColors(PG.Water, PG.WaterDark, PG.WaterLight)
    "especial" -> TopicColors(PG.Coral, Color(0xFFE0612F), PG.CoralLight)
    "donar" -> TopicColors(PG.Air, PG.AirDark, PG.AirLight)
    else -> TopicColors(PG.Gray, Color(0xFF6E7C74), PG.GrayLight)
}

/** Colores para los avatares de la familia. */
val AvatarPalette = listOf(PG.Leaf, PG.Air, PG.Water, PG.Coral, PG.Sun, PG.Soil)
fun avatarColor(index: Int): Color = AvatarPalette[((index % AvatarPalette.size) + AvatarPalette.size) % AvatarPalette.size]

val Fredoka = FontFamily(
    Font(R.font.fredoka_semibold, FontWeight.SemiBold),
    Font(R.font.fredoka_bold, FontWeight.Bold),
)
val Nunito = FontFamily(
    Font(R.font.nunito_regular, FontWeight.Normal),
    Font(R.font.nunito_semibold, FontWeight.SemiBold),
    Font(R.font.nunito_bold, FontWeight.Bold),
    Font(R.font.nunito_extrabold, FontWeight.ExtraBold),
)

object PGType {
    val Display = TextStyle(fontFamily = Fredoka, fontWeight = FontWeight.Bold, fontSize = 32.sp, lineHeight = 38.sp, color = PG.Ink)
    val Title = TextStyle(fontFamily = Fredoka, fontWeight = FontWeight.Bold, fontSize = 26.sp, lineHeight = 32.sp, color = PG.Ink)
    val Heading = TextStyle(fontFamily = Fredoka, fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 26.sp, color = PG.Ink)
    val Subheading = TextStyle(fontFamily = Fredoka, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, lineHeight = 22.sp, color = PG.Ink)
    val Body = TextStyle(fontFamily = Nunito, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp, color = PG.Ink)
    val BodyBold = TextStyle(fontFamily = Nunito, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, lineHeight = 22.sp, color = PG.Ink)
    val Caption = TextStyle(fontFamily = Nunito, fontWeight = FontWeight.Bold, fontSize = 13.sp, lineHeight = 17.sp, color = PG.InkSoft)
    val Button = TextStyle(fontFamily = Fredoka, fontWeight = FontWeight.Bold, fontSize = 17.sp, letterSpacing = 0.6.sp)
}

@Composable
fun PlanetGoTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = PG.Leaf,
            onPrimary = Color.White,
            secondary = PG.Sun,
            background = PG.Background,
            surface = Color.White,
            onSurface = PG.Ink,
            onBackground = PG.Ink,
            error = PG.Coral,
        ),
        typography = MaterialTheme.typography.copy(
            bodyLarge = PGType.Body,
            bodyMedium = PGType.Body.copy(fontSize = 14.sp),
            titleLarge = PGType.Heading,
            labelLarge = PGType.Button,
        ),
        content = content,
    )
}
