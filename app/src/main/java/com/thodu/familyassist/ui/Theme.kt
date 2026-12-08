package com.thodu.familyassist.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val ThoduGreen = Color(0xFF14813A)
val ThoduGreenDark = Color(0xFF0A662B)
val ThoduBlue = Color(0xFF1A77DF)
val ThoduBlueDark = Color(0xFF0D54AE)
val ThoduTeal = Color(0xFF0D8D79)
val ThoduTealDark = Color(0xFF066758)
val ThoduPurple = Color(0xFF5C4BE6)
val ThoduPurpleDark = Color(0xFF3D2DC2)
val ThoduOrange = Color(0xFFF08A0D)
val ThoduOrangeDark = Color(0xFFC76600)
val ThoduRed = Color(0xFFE32B2B)
val ThoduRedDark = Color(0xFFB00E0E)
val ThoduAmber = Color(0xFFF08A0D)
val ThoduMuted = Color(0xFF5F6368)
val ThoduCard = Color.White
val ThoduBg = Color(0xFFF1F7F4)

@Composable
fun ThoduTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = ThoduGreen,
            onPrimary = Color.White,
            secondary = ThoduBlue,
            background = ThoduBg,
            surface = Color.White,
            error = ThoduRed,
        ),
        content = content,
    )
}
