package se.nhllive.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Ice = Color(0xFF5EC8FF)
val IceDim = Color(0xFF1B3A4F)
val Night = Color(0xFF0B1220)
val NightCard = Color(0xFF141C2E)
val NightRaised = Color(0xFF1C2740)
val LiveRed = Color(0xFFFF4D4F)
val UpcomingAmber = Color(0xFFF5C542)
val FinalGray = Color(0xFF9AA8BD)
val SwedenBlue = Color(0xFF006AA7)
val SwedenYellow = Color(0xFFFECC00)
val TextPrimary = Color(0xFFF4F7FB)
val TextSecondary = Color(0xFFB7C3D4)

private val DarkColors = darkColorScheme(
    primary = Ice,
    onPrimary = Color(0xFF041018),
    secondary = UpcomingAmber,
    background = Night,
    surface = NightCard,
    surfaceVariant = NightRaised,
    onBackground = TextPrimary,
    onSurface = TextPrimary,
    onSurfaceVariant = TextSecondary,
    error = LiveRed,
)

@Composable
fun NhlLiveTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColors,
        content = content,
    )
}
