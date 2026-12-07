package by.jadjer.etcu.features.history.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import by.jadjer.etcu.core.resources.R
import by.jadjer.etcu.domain.model.telemetry.HistoryRecord
import by.jadjer.etcu.domain.model.telemetry.SystemTelemetry
import by.jadjer.etcu.ui.theme.ETCUTheme
import kotlinx.coroutines.flow.first
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

@Composable
fun <T> StatusGraph(
    history: List<HistoryRecord<T>>,
    selector: (HistoryRecord<T>) -> Float,
    modifier: Modifier = Modifier,
    lineColor: Color = MaterialTheme.colorScheme.primary,
    selectColor: Color = MaterialTheme.colorScheme.error,
    valueRange: ClosedFloatingPointRange<Float>? = null,
    lastUpdate: Long = 0L,
) {
    if (history.size < 2) {
        EmptyGraphMessage(modifier)
        return
    }

    // Все производные величины считаются один раз на обновление истории.
    val window = remember(lastUpdate, valueRange) {
        val start = history.firstOrNull()?.timestamp ?: 0L
        val end = history.lastOrNull()?.timestamp ?: 0L
        GraphWindow(
            startTime = start,
            endTime = end,
            minValue = valueRange?.start ?: history.minOfOrNull(selector) ?: 0f,
            maxValue = valueRange?.endInclusive ?: history.maxOfOrNull(selector) ?: 1f,
        )
    }

    val scrollState = rememberScrollState()

    AutoScrollToEnd(lastUpdate, scrollState)

    val textMeasurer = rememberTextMeasurer()
    val labelStyle = MaterialTheme.typography.labelSmall.copy(
        fontSize = 8.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
    )

    val gridColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f)

    var selectedPoint by remember { mutableStateOf<Pair<Long, Float>?>(null) }
    val timeFormat = remember { SimpleDateFormat("HH:mm:ss.SSS", Locale.getDefault()) }
    val gridTimeFormat = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }

    val path = remember { Path() }

    Column(modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(20.dp), contentAlignment = Alignment.Center,
        ) {
            if (selectedPoint != null) {
                Text(
                    text = "${timeFormat.format(Date(selectedPoint!!.first))}: ${
                        "%.2f".format(
                            selectedPoint!!.second,
                        )
                    }",
                    style = MaterialTheme.typography.labelSmall,
                    color = selectColor,
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp),
        ) {
            YAxisLabels(window.minValue, window.maxValue, labelStyle)

            Spacer(Modifier.width(4.dp))

            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            ) {
                val visibleWidth = constraints.maxWidth.toFloat()
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .horizontalScroll(scrollState),
                ) {
                    Canvas(
                        modifier = Modifier
                            .width(window.widthDp)
                            .fillMaxHeight()
                            .pointerInput(lastUpdate, window.durationMs, window.startTime) {
                                val touchSlop = viewConfiguration.touchSlop

                                awaitPointerEventScope {
                                    var startX = 0f
                                    var isMoving = false

                                    while (true) {
                                        val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                                        val change = event.changes.firstOrNull()

                                        if (change != null) {
                                            when (event.type) {
                                                PointerEventType.Press -> {
                                                    startX = change.position.x
                                                    isMoving = false
                                                }

                                                PointerEventType.Move -> {
                                                    if (abs(change.position.x - startX) > touchSlop) {
                                                        isMoving = true
                                                    }
                                                }

                                                PointerEventType.Release -> {
                                                    if (!isMoving) {
                                                        val clickedTime = window.startTime +
                                                            ((change.position.x / size.width) * window.durationMs).toLong()
                                                        val closest =
                                                            history.minByOrNull { abs(it.timestamp - clickedTime) }
                                                        closest?.let {
                                                            selectedPoint = it.timestamp to selector(it)
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            },
                    ) {
                        val width = size.width
                        val height = size.height - 20.dp.toPx()

                        val viewportStart = scrollState.value.toFloat()
                        val viewportEnd = viewportStart + visibleWidth

                        drawGraphGrid(
                            window.startTime,
                            window.endTime,
                            window.durationMs,
                            width,
                            height,
                            textMeasurer,
                            labelStyle,
                            gridTimeFormat,
                            viewportStart,
                            viewportEnd,
                            gridColor,
                        )

                        path.reset()
                        drawGraphPath(
                            path,
                            history,
                            selector,
                            window.startTime,
                            window.durationMs,
                            window.minValue,
                            window.valueSpan,
                            width,
                            height,
                            lineColor,
                            viewportStart,
                            viewportEnd,
                        )

                        selectedPoint?.let { [time, value] ->
                            drawSelectionHighlight(
                                time,
                                value,
                                window.startTime,
                                window.durationMs,
                                window.minValue,
                                window.valueSpan,
                                width,
                                height,
                                selectColor,
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Производные величины графика, посчитанные один раз на обновление истории. */
private data class GraphWindow(
    val startTime: Long,
    val endTime: Long,
    val minValue: Float,
    val maxValue: Float,
) {
    val valueSpan: Float get() = if (maxValue == minValue) 1f else maxValue - minValue
    val durationMs: Long get() = endTime - startTime
    val widthDp: Dp get() = (durationMs * DP_PER_MS).dp

    private companion object {
        const val DP_PER_MS = 10f / 1000f
    }
}

@Composable
private fun EmptyGraphMessage(modifier: Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(220.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            stringResource(R.string.telemetry_graph_no_data),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun AutoScrollToEnd(lastUpdate: Long, scrollState: ScrollState) {
    var isInitial by remember { mutableStateOf(value = true) }

    LaunchedEffect(lastUpdate) {
        if (isInitial) {
            snapshotFlow { scrollState.maxValue }.first { it > 0 }
            scrollState.scrollTo(scrollState.maxValue)
            isInitial = false
        } else if (scrollState.value >= (scrollState.maxValue - 100)) {
            scrollState.animateScrollTo(scrollState.maxValue)
        }
    }
}

@Composable
private fun YAxisLabels(minVal: Float, maxVal: Float, style: TextStyle) {
    Column(
        modifier = Modifier
            .width(40.dp)
            .fillMaxHeight()
            .padding(bottom = 20.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.End,
    ) {
        Text(
            "%.1f".format(maxVal),
            style = style,
            textAlign = TextAlign.End,
        )
        Text("%.1f".format((maxVal + minVal) / 2), style = style, textAlign = TextAlign.End)
        Text("%.1f".format(minVal), style = style, textAlign = TextAlign.End)
    }
}

private fun DrawScope.drawGraphGrid(
    startTime: Long,
    endTime: Long,
    totalDurationMs: Long,
    width: Float,
    height: Float,
    textMeasurer: TextMeasurer,
    labelStyle: TextStyle,
    labelFormat: SimpleDateFormat,
    viewportStart: Float,
    viewportEnd: Float,
    gridColor: Color,
) {
    val tenSecondsMs = 10000L
    val estimatedMsPerPixel = totalDurationMs.toFloat() / width
    val minVisibleTime = startTime + (viewportStart * estimatedMsPerPixel).toLong()
    var currentGridTime =
        ((minVisibleTime / tenSecondsMs) * tenSecondsMs).coerceAtLeast(startTime + tenSecondsMs)

    while (currentGridTime < endTime) {
        val gridX =
            ((currentGridTime - startTime).toFloat() / totalDurationMs) * width

        if (gridX > viewportEnd) break
        if (gridX >= viewportStart) {
            drawLine(
                color = gridColor,
                start = Offset(gridX, 0f),
                end = Offset(gridX, height),
                strokeWidth = 1.dp.toPx(),
            )
            if ((currentGridTime % 30000L) == 0L) {
                val timeStr = labelFormat.format(Date(currentGridTime))
                val textLayoutResult = textMeasurer.measure(timeStr, labelStyle)

                drawText(
                    textLayoutResult = textLayoutResult,
                    topLeft = Offset(gridX - (textLayoutResult.size.width / 2), height + 4.dp.toPx()),
                )
            }
        }

        currentGridTime += tenSecondsMs
    }
}

private fun <T> DrawScope.drawGraphPath(
    path: Path,
    history: List<HistoryRecord<T>>,
    selector: (HistoryRecord<T>) -> Float,
    startTime: Long,
    totalDurationMs: Long,
    minVal: Float,
    valRange: Float,
    width: Float,
    height: Float,
    lineColor: Color,
    viewportStart: Float,
    viewportEnd: Float,
) {
    if (history.isEmpty()) return

    val padding = 50f
    val visibleRange = history.findVisibleIndices(
        startTime, totalDurationMs, width, viewportStart, viewportEnd, padding,
    )

    if (visibleRange.isEmpty()) return

    var firstPoint = true

    for (i in visibleRange) {
        val record = history[i]
        val x = ((record.timestamp - startTime).toFloat() / totalDurationMs) * width
        val value = selector(record)
        val y = height - (((value - minVal) / valRange) * height)
        
        if (firstPoint) {
            path.moveTo(x, y)
            firstPoint = false
        } else {
            path.lineTo(x, y)
        }
    }

    drawPath(path = path, color = lineColor, style = Stroke(width = 2.dp.toPx()))
}

private fun <T> List<HistoryRecord<T>>.findVisibleIndices(
    startTime: Long,
    totalDurationMs: Long,
    width: Float,
    viewportStart: Float,
    viewportEnd: Float,
    padding: Float,
): IntRange {
    if (isEmpty()) return IntRange.EMPTY
    
    val msPerPixel = totalDurationMs.toFloat() / width
    val minTime = startTime + ((viewportStart - padding) * msPerPixel).toLong()
    val maxTime = startTime + ((viewportEnd + padding) * msPerPixel).toLong()

    var startIndex = binarySearch { it.timestamp.compareTo(minTime) }
    if (startIndex < 0) startIndex = (-(startIndex + 1)).coerceIn(indices)
    
    var endIndex = binarySearch { it.timestamp.compareTo(maxTime) }
    if (endIndex < 0) endIndex = (-(endIndex + 1)).coerceIn(indices)
    
    return startIndex..endIndex
}

private fun DrawScope.drawSelectionHighlight(
    time: Long,
    value: Float,
    startTime: Long,
    totalDurationMs: Long,
    minVal: Float,
    valRange: Float,
    width: Float,
    height: Float,
    lineColor: Color,
) {
    val x = ((time - startTime).toFloat() / totalDurationMs) * width
    val y = height - (((value - minVal) / valRange) * height)

    drawLine(
        color = lineColor.copy(alpha = 0.4f),
        start = Offset(x, 0f),
        end = Offset(x, height),
        strokeWidth = 1.dp.toPx(),
    )

    drawCircle(color = lineColor, radius = 5.dp.toPx(), center = Offset(x, y))
}

@Preview(showBackground = true)
@Composable
private fun StatusGraphPreview() {
    val now = System.currentTimeMillis()

    ETCUTheme {
        StatusGraph(
            history = listOf(
                HistoryRecord(SystemTelemetry(), now - 5000),
                HistoryRecord(SystemTelemetry(), now - 4000),
                HistoryRecord(SystemTelemetry(), now - 3000),
                HistoryRecord(SystemTelemetry(), now - 2000),
                HistoryRecord(SystemTelemetry(), now - 1000),
                HistoryRecord(SystemTelemetry(), now),
            ),
            selector = { 10f },
            valueRange = 0f..100f,
            modifier = Modifier.padding(16.dp),
        )
    }
}
