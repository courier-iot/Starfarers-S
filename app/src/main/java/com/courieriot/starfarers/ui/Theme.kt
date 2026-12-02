package com.courieriot.starfarers.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object Neon {
    val Bg = Color(0xFF05060F)
    val Panel = Color(0xEE0D1024)
    val Panel2 = Color(0xFF1C2147)
    val Cyan = Color(0xFF3DE0FF)
    val Magenta = Color(0xFFC77DFF)
    val Yellow = Color(0xFFFFD25A)
    val Green = Color(0xFF4DFFA6)
    val Red = Color(0xFFFF4D6D)
    val Dim = Color(0xFF7C82A8)
    val Text = Color(0xFFE6E9FF)
}

private fun TextStyle.mono() = copy(fontFamily = FontFamily.Monospace)

private val base = Typography()
private val MonoTypography = Typography(
    displayLarge = base.displayLarge.mono(),
    displayMedium = base.displayMedium.mono(),
    displaySmall = base.displaySmall.mono(),
    headlineLarge = base.headlineLarge.mono(),
    headlineMedium = base.headlineMedium.mono(),
    headlineSmall = base.headlineSmall.mono(),
    titleLarge = base.titleLarge.mono(),
    titleMedium = base.titleMedium.mono(),
    titleSmall = base.titleSmall.mono(),
    bodyLarge = base.bodyLarge.mono(),
    bodyMedium = base.bodyMedium.mono(),
    bodySmall = base.bodySmall.mono(),
    labelLarge = base.labelLarge.mono(),
    labelMedium = base.labelMedium.mono(),
    labelSmall = base.labelSmall.mono(),
)

@Composable
fun StarTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Neon.Cyan,
            onPrimary = Color.Black,
            secondary = Neon.Magenta,
            onSecondary = Color.Black,
            background = Neon.Bg,
            onBackground = Neon.Text,
            surface = Neon.Panel,
            onSurface = Neon.Text,
            surfaceVariant = Neon.Panel2,
            onSurfaceVariant = Neon.Dim,
        ),
        typography = MonoTypography,
        content = content,
    )
}

// ---------- Shared components ----------

@Composable
fun NeonButton(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Neon.Cyan,
    enabled: Boolean = true,
    sub: String? = null,
    onClick: () -> Unit,
) {
    val c = if (enabled) color else Neon.Dim
    val shape = RoundedCornerShape(6.dp)
    Column(
        modifier
            .clip(shape)
            .background(c.copy(alpha = if (enabled) 0.12f else 0.05f))
            .border(1.dp, c, shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text, color = c, fontWeight = FontWeight.Bold, fontSize = 13.sp, textAlign = TextAlign.Center)
        if (sub != null) {
            Text(sub, color = c.copy(alpha = 0.8f), fontSize = 11.sp, textAlign = TextAlign.Center)
        }
    }
}

@Composable
fun NeonBar(frac: Double, color: Color, modifier: Modifier = Modifier, height: Dp = 10.dp) {
    val f = if (frac.isNaN()) 0f else frac.toFloat().coerceIn(0f, 1f)
    Box(
        modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(3.dp))
            .background(Neon.Panel2),
    ) {
        if (f > 0f) {
            Box(Modifier.fillMaxWidth(f).fillMaxHeight().background(color))
        }
    }
}

@Composable
fun NeonPanel(
    modifier: Modifier = Modifier,
    border: Color = Neon.Panel2,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(8.dp)
    Column(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Neon.Panel)
            .border(1.dp, border, shape)
            .padding(12.dp),
        content = content,
    )
}

@Composable
fun SectionTitle(text: String, color: Color = Neon.Magenta) {
    Text(
        text,
        color = color,
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp,
        letterSpacing = 2.sp,
        modifier = Modifier.padding(top = 14.dp, bottom = 6.dp),
    )
}

@Composable
fun Dim(text: String, modifier: Modifier = Modifier) {
    Text(text, color = Neon.Dim, fontSize = 11.sp, modifier = modifier)
}
