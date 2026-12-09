package app.zelton.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun BrandMark(size: Dp = 40.dp) {
    val shape = RoundedCornerShape(size / 3.0f)
    Box(
        modifier = Modifier
            .size(size)
            .clip(shape)
            .background(HoneyBrush)
            .border(1.5.dp, DeepEspresso.copy(alpha = 0.35f), shape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            "Z",
            color = DeepEspresso,
            fontFamily = PressStartFamily,
            fontSize = (size.value * 0.38f).sp
        )
    }
}

@Composable
fun WidgetEggMark(fontFamily: FontFamily = SilkscreenFamily) {
    Text(
        "ZELTON",
        color = MaterialTheme.colorScheme.onBackground,
        fontFamily = fontFamily,
        fontSize = 19.sp
    )
}

@Composable
fun OfflinePill(offline: Boolean, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(if (offline) ZeltonGreen.copy(alpha = 0.16f) else HoneyYellow.copy(alpha = 0.22f))
            .border(
                1.dp,
                if (offline) ZeltonGreen.copy(alpha = 0.45f) else GoldenAmber.copy(alpha = 0.55f),
                RoundedCornerShape(50)
            )
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            if (offline) "OFFLINE" else "NEEDS NET",
            style = MaterialTheme.typography.labelSmall,
            color = if (offline) ZeltonGreen else Caramel
        )
    }
}
