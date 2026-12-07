package com.example.wearosbridge.presentation.theme

import androidx.compose.ui.graphics.Color
import androidx.wear.compose.material.Colors

val Purple200 = Color(0xFFBB86FC)
val Purple500 = Color(0xFF6200EE)
val Purple700 = Color(0xFF3700B3)
val Teal200 = Color(0xFF03DAC5)

val DarkGray = Color(0xFF1C1C1E)
val LightGray = Color(0xFF2C2C2E)
val BlueAccent = Color(0xFF0A84FF)
val GreenSuccess = Color(0xFF30D158)
val RedError = Color(0xFFFF453A)

val WearColorPalette: Colors = Colors(
    primary = BlueAccent,
    primaryVariant = Purple700,
    secondary = Teal200,
    background = Color.Black,
    surface = DarkGray,
    onPrimary = Color.White,
    onSecondary = Color.Black,
    onBackground = Color.White,
    onSurface = Color.White,
    onError = Color.White
)
