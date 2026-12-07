package by.jadjer.etcu.features.device.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import by.jadjer.etcu.core.resources.R
import by.jadjer.etcu.domain.model.telemetry.ECUTelemetry
import by.jadjer.etcu.domain.model.telemetry.TelemetryConstants
import by.jadjer.etcu.ui.theme.ETCUTheme
import by.jadjer.etcu.ui.theme.LightDarkPreview

/**
 * Главный показатель экрана: крупное значение, единица и выразительная шкала.
 *
 * Шкала анимируется пружиной, поэтому стрелка «догоняет» реальные значения плавно,
 * а не скачет на каждом пакете телеметрии. Карточка намеренно на `primaryContainer`:
 * это единственный цветовой акцент на экране, и он же — главный показатель страницы.
 */
@Composable
fun <T> MetricHero(
    metric: Metric<T>,
    data: T,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val value = metric.value(data)
    val range = metric.range

    val fraction = if ((range == null) || (range.endInclusive == range.start)) {
        0f
    } else {
        ((value - range.start) / (range.endInclusive - range.start)).coerceIn(0f, 1f)
    }

    val animatedFraction by animateFloatAsState(
        targetValue = fraction,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessLow,
        ),
        label = "heroFraction",
    )

    val contentColor = MaterialTheme.colorScheme.onPrimaryContainer

    MetricHeroCard(modifier = modifier, onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = metric.icon,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = contentColor,
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = stringResource(metric.labelRes),
                style = MaterialTheme.typography.titleMedium,
                color = contentColor,
            )
        }

        Spacer(Modifier.height(6.dp))

        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = metric.format(value),
                style = MaterialTheme.typography.displaySmall,
                color = contentColor,
            )

            metric.unitRes?.let { unitRes ->
                Text(
                    text = stringResource(unitRes),
                    style = MaterialTheme.typography.labelLarge,
                    color = contentColor.copy(alpha = 0.7f),
                    modifier = Modifier.padding(start = 6.dp, bottom = 6.dp),
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        // Дорожка и заполнение — две округлые полосы: заполнение растёт по анимации.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(CircleShape)
                .background(contentColor.copy(alpha = 0.18f)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedFraction)
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(contentColor),
            )
        }
    }
}

/**
 * Контейнер главной карточки: его же использует скелетон загрузки ([MetricHeroPlaceholder]).
 *
 * Карточка отличается от строк списка (акцентный фон, крупные скругления), поэтому
 * это отдельный контейнер, а не [by.jadjer.etcu.ui.component.TelemetryRowCard] —
 * но у готового состояния и у заглушки он один, чтобы «прыжка» макета не было.
 */
@Composable
internal fun MetricHeroCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
        ),
    ) {
        Column(modifier = Modifier.padding(20.dp), content = content)
    }
}

@LightDarkPreview
@Composable
private fun MetricHeroPreview() {
    ETCUTheme {
        Column {
            MetricHero(
                metric = Metric<ECUTelemetry>(
                    labelRes = R.string.ecu_rpm,
                    icon = Icons.Default.Timer,
                    value = { it.rpm.toFloat() },
                    unitRes = R.string.unit_rpm,
                    range = TelemetryConstants.RPM_RANGE,
                ),
                data = DevicePreviewData.ECU,
            )
            MetricHeroPlaceholder()
        }
    }
}
