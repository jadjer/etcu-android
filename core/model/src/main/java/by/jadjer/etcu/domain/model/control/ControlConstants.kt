package by.jadjer.etcu.domain.model.control

object ControlConstants {
    const val MIN_VALUE = 0f
    const val MAX_VALUE = 1000f

    /** Пауза перед записью настроек в устройство: не спамим GATT при перетаскивании. */
    const val UPDATE_DELAY_MS = 250L
}
