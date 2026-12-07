package by.jadjer.etcu.data.ble

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattConnectionSettings
import android.os.Handler
import by.jadjer.etcu.util.AppLogger
import java.util.concurrent.Executor

/**
 * Создание GATT-подключения.
 *
 * С Android 17 (API 37) все перегрузки `BluetoothDevice.connectGatt(...)` устарели,
 * остался единственный путь — `connectGatt(BluetoothGattConnectionSettings, Executor, callback)`.
 * Так как `minSdk` поднят до 37, старая ветка больше не нужна.
 *
 * Автоматический обмен MTU отключён намеренно: рукопожатие запрашивает MTU само
 * (`GattRouter.onServicesDiscovered` → `requestMtu`), и вторая точка согласования
 * только запутала бы порядок операций.
 */
internal object GattConnector {

    private const val TAG = "GattConnector"

    @SuppressLint("MissingPermission")
    fun connect(
        device: BluetoothDevice,
        handler: Handler,
        callback: BluetoothGattCallback,
    ): BluetoothGatt? {
        val settings = BluetoothGattConnectionSettings.Builder()
            .setAutoConnectEnabled(false)
            .setOpportunisticEnabled(false)
            .setTransport(BluetoothDevice.TRANSPORT_LE)
            .setAutomaticMtuEnabled(false)
            .build()

        // Колбэки приходят на поток PlatformBle — тот же, на котором работает очередь GATT.
        val executor = Executor { command -> handler.post(command) }

        return try {
            device.connectGatt(settings, executor, callback)
        } catch (e: LinkageError) {
            // Метод помечен @FlaggedApi: на сборках с выключенным флагом его может не быть.
            AppLogger.e(
                TAG,
                message = { "connectGatt(settings) unavailable on this build" },
                throwable = e,
            )
            null
        }
    }
}
