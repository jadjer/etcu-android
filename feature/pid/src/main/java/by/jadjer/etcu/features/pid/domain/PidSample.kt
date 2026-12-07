package by.jadjer.etcu.features.pid.domain

/**
 * Один замер окна телеметрии круиза.
 *
 * Скорости хранятся как `Int`, потому что такими их отдаёт контроллер, а `error` и
 * `correction` — как `Float`: именно в этих единицах считает PID-регулятор устройства,
 * и пересчёт в целые потерял бы мелкие изменения на подходах к уставке.
 */
data class PidSample(
    val timestampMs: Long,
    val targetSpeed: Int,
    val currentSpeed: Int,
    val error: Float,
    val correction: Float,
)
