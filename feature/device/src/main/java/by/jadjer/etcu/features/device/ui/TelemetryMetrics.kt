package by.jadjer.etcu.features.device.ui

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.vector.ImageVector
import by.jadjer.etcu.core.resources.R

/** Формат по умолчанию: целое число. */
val INTEGER_FORMAT: (Float) -> String = { it.toInt().toString() }

/** Один знак после запятой (напряжение, ток). */
val DECIMAL_FORMAT: (Float) -> String = { "%.1f".format(it) }

/** Два знака после запятой (ошибка и коррекция круиз-контроля). */
val DECIMAL2_FORMAT: (Float) -> String = { "%.2f".format(it) }

/**
 * Описание одного показателя: всё, что нужно и для строки на экране, и для графика истории.
 *
 * Показатель описывается данными, а не кодом отрисовки: экраны подсистем перечисляют
 * `Metric`, а строка, крупная карточка и диалог истории строятся из одного описания.
 * Поэтому единица измерения и диапазон шкалы не могут разойтись между ними.
 */
@Immutable
data class Metric<T>(
    @StringRes val labelRes: Int,
    val icon: ImageVector,
    val value: (T) -> Float,
    @StringRes val unitRes: Int? = null,
    val range: ClosedFloatingPointRange<Float>? = null,
    val format: (Float) -> String = INTEGER_FORMAT,
)

/** Показатель-флаг: рисуется карточкой статуса. */
@Immutable
data class FlagMetric<T>(
    @StringRes val labelRes: Int,
    val value: (T) -> Boolean,
    @StringRes val activeTextRes: Int = R.string.common_active,
    @StringRes val inactiveTextRes: Int = R.string.common_inactive,
    val icon: ImageVector? = null,
)
