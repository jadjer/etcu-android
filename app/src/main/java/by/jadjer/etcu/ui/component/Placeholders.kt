package by.jadjer.etcu.ui.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import by.jadjer.etcu.ui.util.shimmer

/** Скелетон строки показателя: та же карточка и те же габариты, что у готовой строки. */
@Composable
fun StatusRowPlaceholder() {
    TelemetryRowPlaceholder(labelWidth = 120.dp, valueWidth = 60.dp)
}

/** Скелетон строки-флага. Отличается только шириной «плашек». */
@Composable
fun StatusIndicatorPlaceholder() {
    TelemetryRowPlaceholder(labelWidth = 140.dp, valueWidth = 80.dp)
}

@Composable
private fun TelemetryRowPlaceholder(labelWidth: Dp, valueWidth: Dp) {
    TelemetryRowCard {
        Box(
            modifier = Modifier
                .width(labelWidth)
                .height(20.dp)
                .clip(MaterialTheme.shapes.small)
                .shimmer(),
        )
        Box(
            modifier = Modifier
                .width(valueWidth)
                .height(20.dp)
                .clip(MaterialTheme.shapes.small)
                .shimmer(),
        )
    }
}
