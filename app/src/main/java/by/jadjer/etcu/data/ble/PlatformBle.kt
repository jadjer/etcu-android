package by.jadjer.etcu.data.ble

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothGattService
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.BluetoothStatusCodes
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanFilter
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.os.Handler
import android.os.HandlerThread
import android.os.ParcelUuid
import by.jadjer.etcu.util.AppLogger
import java.util.UUID

/**
 * Транспорт BLE на встроенных API платформы (`BluetoothLeScanner` + `BluetoothGatt`).
 *
 * Android разрешает только одну одновременную GATT-операцию, поэтому все чтения,
 * записи и подписки проходят через очередь [Operation]. Если колбэк не пришёл,
 * операция снимается по таймауту — иначе очередь встала бы навсегда.
 */
@SuppressLint("MissingPermission")
class PlatformBle(
    context: Context,
    private val _listener: Listener,
) : GattRouter.Transport {

    interface Listener {
        fun onDeviceFound(address: String, name: String?, rssi: Int, isBonded: Boolean)
        fun onConnected()
        fun onDisconnected(status: Int)
        fun onServicesDiscovered(status: Int)
        fun onMtuChanged(mtu: Int, status: Int)
        fun onDescriptorWrite(characteristic: UUID, status: Int)
        fun onNotification(characteristic: UUID, status: Int, value: ByteArray)
        fun onRead(characteristic: UUID, status: Int, value: ByteArray)
        fun onWrite(characteristic: UUID, status: Int, value: ByteArray)
    }

    private val _manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
    private val _adapter = _manager.adapter
    private val _handler = Handler(HandlerThread("PlatformBle").apply { start() }.looper)
    private val _queueLock = Any()

    private var _gatt: BluetoothGatt? = null
    private var _inFlight: Operation? = null
    private val _queue = ArrayDeque<Operation>()

    /** Подписки текущего соединения: защита от повторной подписки на ту же характеристику. */
    private val _subscribed = mutableSetOf<UUID>()

    val isBluetoothEnabled: Boolean
        get() = _adapter?.isEnabled == true

    // ---------------------------------------------------------------- сканирование

    private val _scanCallback = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            val device = result.device ?: return
            _listener.onDeviceFound(
                address = device.address,
                name = result.scanRecord?.deviceName ?: device.name,
                rssi = result.rssi,
                isBonded = device.bondState == BluetoothDevice.BOND_BONDED,
            )
        }

        override fun onScanFailed(errorCode: Int) {
            AppLogger.e(TAG, message = { "Scan failed: $errorCode" })
        }
    }

    fun startScan() {
        val scanner = _adapter?.bluetoothLeScanner ?: return

        val filter = ScanFilter.Builder()
            .setServiceUuid(ParcelUuid(BLEConstants.SERVICE_UUID))
            .build()
        val settings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            .build()

        try {
            scanner.startScan(listOf(filter), settings, _scanCallback)
        } catch (e: Exception) {
            AppLogger.e(TAG, message = { "Unable to start scan" }, throwable = e)
        }
    }

    fun stopScan() {
        try {
            _adapter?.bluetoothLeScanner?.stopScan(_scanCallback)
        } catch (e: Exception) {
            AppLogger.e(TAG, message = { "Unable to stop scan" }, throwable = e)
        }
    }

    // ---------------------------------------------------------------- соединение

    fun connect(address: String): Boolean {
        val adapter = _adapter ?: return false

        val device = try {
            adapter.getRemoteDevice(address)
        } catch (e: IllegalArgumentException) {
            AppLogger.e(TAG, message = { "Invalid MAC: $address" }, throwable = e)
            return false
        }

        stopScan()
        closeGatt()

        _gatt = GattConnector.connect(device, _handler, _gattCallback)

        return _gatt != null
    }

    fun disconnect() {
        try {
            _gatt?.disconnect()
        } catch (e: Exception) {
            AppLogger.e(TAG, message = { "Disconnect failed" }, throwable = e)
        }
    }

    fun discoverServices(): Boolean = _gatt?.discoverServices() ?: false

    fun connectedEtcuDevices(): List<BluetoothDevice> = try {
        _manager.getConnectedDevices(BluetoothProfile.GATT)
    } catch (e: SecurityException) {
        AppLogger.w(TAG, message = { "Connected devices are not accessible" }, throwable = e)
        emptyList()
    }

    fun bondedEtcuDevices(): List<BluetoothDevice> = try {
        _adapter?.bondedDevices?.filter { isEtcu(it) }.orEmpty()
    } catch (e: SecurityException) {
        AppLogger.w(TAG, message = { "Bonded devices are not accessible" }, throwable = e)
        emptyList()
    }

    /** `removeBond()` спрятан в платформе, поэтому вызывается отражением. */
    fun removeBond(address: String): Boolean = try {
        val device = _adapter?.getRemoteDevice(address)
        (device?.javaClass?.getMethod("removeBond")?.invoke(device) as? Boolean) ?: false
    } catch (e: Exception) {
        AppLogger.e(TAG, message = { "Unable to remove bond for $address" }, throwable = e)
        false
    }

    fun isEtcu(device: BluetoothDevice): Boolean =
        device.name?.contains(ETCU_NAME, ignoreCase = true) == true

    private fun closeGatt() {
        try {
            _gatt?.close()
        } catch (e: Exception) {
            AppLogger.d(TAG) { "close() failed: ${e.message}" }
        }

        _gatt = null
        synchronized(_queueLock) {
            _queue.clear()
            _inFlight = null
            _subscribed.clear()
        }
    }

    // ---------------------------------------------------------------- очередь GATT

    override fun requestMtu(mtu: Int) = enqueue(Operation.RequestMtu(mtu))

    override fun enableNotifications(characteristic: UUID) {
        val alreadySubscribed = synchronized(_queueLock) { !_subscribed.add(characteristic) }
        if (alreadySubscribed) {
            AppLogger.d(TAG) { "Already subscribed to $characteristic" }
            return
        }

        enqueue(Operation.EnableNotifications(characteristic))
    }

    override fun read(characteristic: UUID) = enqueue(Operation.Read(characteristic))

    fun write(characteristic: UUID, value: ByteArray) =
        enqueue(Operation.Write(characteristic, value))

    private fun enqueue(operation: Operation) {
        synchronized(_queueLock) {
            _queue.addLast(operation)
            runNextLocked()
        }
    }

    private fun runNextLocked() {
        if (_inFlight != null) return

        val next = _queue.removeFirstOrNull() ?: return
        _inFlight = next
        _handler.post { execute(next) }
    }

    private fun execute(operation: Operation) {
        val gatt = _gatt
        val service: BluetoothGattService? = gatt?.getService(BLEConstants.SERVICE_UUID)

        if ((gatt == null) || (service == null)) {
            failIfStillInFlight(operation)
            return
        }

        val started = when (operation) {
            is Operation.RequestMtu -> gatt.requestMtu(operation.mtu)

            is Operation.Read -> service.getCharacteristic(operation.characteristic)
                ?.let { gatt.readCharacteristic(it) } ?: false

            is Operation.Write -> service.getCharacteristic(operation.characteristic)
                ?.let {
                    gatt.writeCharacteristic(
                        it,
                        operation.value,
                        BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT,
                    ) == BluetoothStatusCodes.SUCCESS
                } ?: false

            is Operation.EnableNotifications -> service.getCharacteristic(operation.characteristic)
                ?.let { enableNotifications(gatt, it) } ?: false
        }

        if (!started) {
            failIfStillInFlight(operation)
            return
        }

        // Страховка: если колбэк так и не придёт, очередь едет дальше,
        // но вызывающий код обязан узнать, что операция не удалась.
        _handler.postDelayed({ failIfStillInFlight(operation) }, OPERATION_TIMEOUT_MS)
    }

    /**
     * Снимает операцию с очереди и сообщает наверх, что она не выполнена.
     *
     * Без этого отчёта цепочка рукопожатия в [GattRouter] просто зависла бы:
     * следующая подписка ставится из колбэка предыдущей, а колбэка не будет.
     */
    private fun failIfStillInFlight(operation: Operation) {
        val stillInFlight = synchronized(_queueLock) { _inFlight === operation }
        if (!stillInFlight) return

        AppLogger.w(TAG, message = { "Operation failed to start or timed out: $operation" })
        complete(operation)

        when (operation) {
            is Operation.RequestMtu ->
                _listener.onMtuChanged(mtu = 0, status = BluetoothGatt.GATT_FAILURE)

            is Operation.EnableNotifications ->
                _listener.onDescriptorWrite(operation.characteristic, BluetoothGatt.GATT_FAILURE)

            is Operation.Read ->
                _listener.onRead(operation.characteristic, BluetoothGatt.GATT_FAILURE, ByteArray(0))

            is Operation.Write ->
                _listener.onWrite(operation.characteristic, BluetoothGatt.GATT_FAILURE, operation.value)
        }
    }

    private fun enableNotifications(
        gatt: BluetoothGatt,
        characteristic: BluetoothGattCharacteristic,
    ): Boolean {
        if (!gatt.setCharacteristicNotification(characteristic, true)) return false

        val descriptor = characteristic.getDescriptor(CLIENT_CONFIG_UUID) ?: return false

        return gatt.writeDescriptor(
            descriptor,
            BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE,
        ) == BluetoothStatusCodes.SUCCESS
    }

    /** Снимает операцию из очереди, если она всё ещё текущая. */
    private fun complete(operation: Operation) = completeMatching { it === operation }

    private fun completeMatching(predicate: (Operation) -> Boolean) {
        synchronized(_queueLock) {
            val current = _inFlight ?: return
            if (!predicate(current)) return

            _inFlight = null
            runNextLocked()
        }
    }

    private fun writeValueOf(characteristic: UUID): ByteArray = synchronized(_queueLock) {
        (_inFlight as? Operation.Write)?.takeIf { it.characteristic == characteristic }?.value
            ?: ByteArray(0)
    }

    // ---------------------------------------------------------------- коллбэки GATT

    /**
     * Все коллбэки проходят через [isCurrent]: после переподключения закрытый клиент
     * ещё может прислать данные, и без этой проверки телеметрия пришла бы дважды.
     */
    private fun isCurrent(gatt: BluetoothGatt): Boolean = gatt === _gatt

    private val _gattCallback = object : BluetoothGattCallback() {

        override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
            when (newState) {
                BluetoothProfile.STATE_CONNECTED -> {
                    if (!isCurrent(gatt)) {
                        closeQuietly(gatt)
                        return
                    }

                    _listener.onConnected()
                }

                BluetoothProfile.STATE_DISCONNECTED -> {
                    // Прощальное событие прошлого соединения не должно рвать текущее.
                    if (!isCurrent(gatt)) return

                    closeGatt()
                    _listener.onDisconnected(status)
                }
            }
        }

        override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
            if (!isCurrent(gatt)) return
            _listener.onServicesDiscovered(status)
        }

        override fun onMtuChanged(gatt: BluetoothGatt, mtu: Int, status: Int) {
            if (!isCurrent(gatt)) return

            completeMatching { it is Operation.RequestMtu }
            _listener.onMtuChanged(mtu, status)
        }

        override fun onDescriptorWrite(
            gatt: BluetoothGatt,
            descriptor: BluetoothGattDescriptor,
            status: Int
        ) {
            if (!isCurrent(gatt)) return

            completeMatching {
                (it is Operation.EnableNotifications) &&
                    (it.characteristic == descriptor.characteristic.uuid)
            }
            _listener.onDescriptorWrite(descriptor.characteristic.uuid, status)
        }

        override fun onCharacteristicRead(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            value: ByteArray,
            status: Int
        ) {
            if (!isCurrent(gatt)) return

            completeMatching {
                (it is Operation.Read) && (it.characteristic == characteristic.uuid)
            }
            _listener.onRead(characteristic.uuid, status, value)
        }

        override fun onCharacteristicWrite(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            status: Int
        ) {
            if (!isCurrent(gatt)) return

            val value = writeValueOf(characteristic.uuid)
            completeMatching {
                (it is Operation.Write) && (it.characteristic == characteristic.uuid)
            }
            _listener.onWrite(characteristic.uuid, status, value)
        }

        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            value: ByteArray
        ) {
            if (!isCurrent(gatt)) return

            // Уведомления не занимают очередь — это не операция, а поток данных.
            _listener.onNotification(characteristic.uuid, BluetoothStatusCodes.SUCCESS, value)
        }
    }

    private fun closeQuietly(gatt: BluetoothGatt) {
        try {
            gatt.close()
        } catch (e: Exception) {
            AppLogger.d(TAG) { "close() failed: ${e.message}" }
        }
    }

    private sealed interface Operation {
        data class RequestMtu(val mtu: Int) : Operation
        data class EnableNotifications(val characteristic: UUID) : Operation
        data class Read(val characteristic: UUID) : Operation
        class Write(val characteristic: UUID, val value: ByteArray) : Operation
    }

    private companion object {
        const val TAG = "PlatformBle"
        const val ETCU_NAME = "ETCU"
        const val OPERATION_TIMEOUT_MS = 5_000L
        val CLIENT_CONFIG_UUID: UUID = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")
    }
}
