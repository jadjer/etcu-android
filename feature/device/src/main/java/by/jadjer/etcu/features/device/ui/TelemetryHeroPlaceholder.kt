package by.jadjer.etcu.features.device.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import by.jadjer.etcu.ui.theme.ETCUTheme
import by.jadjer.etcu.ui.theme.LightDarkPreview
import by.jadjer.etcu.ui.util.shimmer

/**
 * Скелетон главной карточки на время первого пакета телеметрии.
 *
 * Повторяет габариты [MetricHero] через тот же контейнер ([MetricHeroCard]): экран
 * не перестраивается, когда реальные значения подменяют заглушку, и не мигает нулями.
 */
@Composable
internal fun MetricHeroPlaceholder() {
    MetricHeroCard {
        Box(
            modifier = Modifier
                .width(120.dp)
                .height(16.dp)
                .clip(MaterialTheme.shapes.small)
                .shimmer(),
        )
        Spacer(Modifier.height(12.dp))
        Box(
            modifier = Modifier
                .width(160.dp)
                .height(36.dp)
                .clip(MaterialTheme.shapes.small)
                .shimmer(),
        )
        Spacer(Modifier.height(14.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(CircleShape)
                .shimmer(),
        )
    }
}

@LightDarkPreview
@Composable
private fun MetricHeroPlaceholderPreview() {
    ETCUTheme {
        MetricHeroPlaceholder()
    }
}
