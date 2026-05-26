package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Professional Polish Theme Colors (extracted from 'The Last Orbit' specification)
val PrimaryPurple = Color(0xFFD0BCFF)       // #D0BCFF - Brilliant lavender key spotlight
val SecondarySlate = Color(0xFFCCC2DC)     // #CCC2DC - Soft muted lavender/slate secondary
val TertiaryRose = Color(0xFFEFB8C8)       // #EFB8C8 - Delicate blush accent
val DeepVioletOnPrimary = Color(0xFF381E72)// #381E72 - High contrast label color on top of primary

val StudioBackground = Color(0xFF141218)   // #141218 - Deep cinema workspace abyss
val StudioSurface = Color(0xFF1D1B20)      // #1D1B20 - Dark header and bottom tabs
val StudioCard = Color(0xFF2B2930)         // #2B2930 - Surface panels & cards
val StudioTimelineBg = Color(0xFF211F26)   // #211F26 - Secondary timeline workbench surface
val StudioBorder = Color(0xFF49454F)       // #49454F - Fine container borders / grid lines

val HighlightContainer = Color(0xFFE8DEF8) // #E8DEF8 - Contrast highlight container
val OnHighlightContainer = Color(0xFF1D192B)// #1D192B - Label for highlight container

// Cinematic Accent Colors
val SlateBlueAccent = Color(0xFF536DFE)    // Lens flare indigo-blue
val SoftGreenAccent = Color(0xFF4CAF50)    // Capture/roll tally green
val DangerRedAccent = Color(0xFFF44336)    // Studio record tally red
val CrimsonAccent = Color(0xFFD32F2F)      // Dark crimson warnings
val PlaybackGridColor = Color(0x1BFFFFFF)  // 10% translucent grid lines

// Backward-compatibility mapping aliases
val GoldPrimary = PrimaryPurple
val GoldSecondary = SecondarySlate
val GoldTertiary = TertiaryRose

val DarkGrayBackground = StudioBackground
val DarkGraySurface = StudioSurface
val DarkGrayCard = StudioCard

