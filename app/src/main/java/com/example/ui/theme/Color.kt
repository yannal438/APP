package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Brand & Editorial Academic Palette
val IndigoRoyal = Color(0xFF2640AF)
val IndigoSoft = Color(0xFFE7ECFF)
val IndigoNight = Color(0xFF8EA7FF)
val IndigoDarkContainer = Color(0xFF1D2D6E)

val CoralAmber = Color(0xFFE56A2B)
val CoralSoft = Color(0xFFFFEDE2)
val CoralNight = Color(0xFFFFA573)

val EmeraldSage = Color(0xFF168A62)
val EmeraldSoft = Color(0xFFDCF5EC)
val EmeraldNight = Color(0xFF5CE0B1)

val CreamPaper = Color(0xFFFAF8F4)
val PurePaper = Color(0xFFFFFFFF)
val WarmSand = Color(0xFFF1EDE4)
val WarmBorder = Color(0xFFE3DDD2)

val InkSlate = Color(0xFF171C2B)
val MutedSlate = Color(0xFF5D6478)

val NightBackground = Color(0xFF101420)
val NightSurface = Color(0xFF181E2E)
val NightSurfaceVariant = Color(0xFF222A3F)
val NightOutline = Color(0xFF333C56)
val CreamInk = Color(0xFFF3F1EC)
val MutedNight = Color(0xFFA7B0C7)

val AlertRed = Color(0xFFD63B3B)
val AlertRedSoft = Color(0xFFFFE7E7)

private val CustomSubjectPalette = listOf(
    Color(0xFF6B4BB8),
    Color(0xFF0077B6),
    Color(0xFFB5446E),
    Color(0xFF2D7D5F),
    Color(0xFFC2591B),
    Color(0xFF4B5EAA)
)

fun subjectAccentColor(subject: String): Color =
    when (subject.trim().lowercase()) {
        "mathématiques", "maths" -> Color(0xFF2640AF)
        "français" -> Color(0xFFE56A2B)
        "histoire-géo", "histoire", "géographie" -> Color(0xFFD08716)
        "anglais", "langues" -> Color(0xFF0E8A98)
        "sciences", "svt", "physique-chimie" -> Color(0xFF168A62)
        "espagnol", "italien", "allemand" -> Color(0xFFB5446E)
        "philosophie", "ses" -> Color(0xFF6B4BB8)
        "technologie", "informatique", "nsi" -> Color(0xFF0077B6)
        "eps", "sport" -> Color(0xFF2D7D5F)
        "musique", "arts plastiques" -> Color(0xFFC2591B)
        else -> {
            val clean = subject.trim().lowercase()
            if (clean.isEmpty()) Color(0xFF6B4BB8)
            else CustomSubjectPalette[(clean.hashCode() and 0x7fffffff) % CustomSubjectPalette.size]
        }
    }

