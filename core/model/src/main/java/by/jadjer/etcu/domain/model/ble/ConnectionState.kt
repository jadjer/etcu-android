package by.jadjer.etcu.domain.model.ble

import by.jadjer.etcu.domain.util.UiMessage

/**
 * Состояние связи с контроллером.
 *
 * Раньше это был enum из 23 значений с тремя вычисляемыми флагами и 17-ветвевым `when`
 * для текста: часть значений никто никогда не выставлял, а «ошибка с кодом» требовала
 * отдельного поля `connectionDetail`. Sealed-иерархия делает такие состояния
 * непредставимыми, а текст ошибки несёт с собой.
 */
sealed class ConnectionState {

    /** Поиск устройства: скан или ожидание переподключения. */
    data object Initializing : ConnectionState()

    /** Устанавливается GATT-соединение. */
    data object Connecting : ConnectionState()

    /** Соединение есть, идёт рукопожатие. */
    data class Handshake(val step: Step) : ConnectionState() {

        enum class Step {
            DiscoveringServices,
            ServicesDiscovered,
            OtaSetup,
            ReadingInfo,
            ReadingSettings
        }
    }

    /** Всё прочитано, устройство готово к работе. */
    data object Ready : ConnectionState()

    /** Устройство не подключено. */
    data object Disconnected : ConnectionState()

    /** Bluetooth выключен на телефоне. */
    data object BluetoothOff : ConnectionState()

    /** Ошибка с готовым к показу сообщением. */
    data class Failed(val message: UiMessage) : ConnectionState()

    val isReady: Boolean
        get() = this is Ready

    val isBusy: Boolean
        get() = (this is Initializing) || (this is Connecting) || (this is Handshake)

    val isFailed: Boolean
        get() = this is Failed
}
