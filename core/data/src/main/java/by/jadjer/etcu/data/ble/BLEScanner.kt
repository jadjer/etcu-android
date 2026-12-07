package by.jadjer.etcu.data.ble

import by.jadjer.etcu.domain.model.ble.DiscoveredDevice
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/**
 * Копит найденные устройства и отдаёт их списком по убыванию RSSI.
 * Запуском и остановкой сканирования управляет [BLEManager].
 */
class BLEScanner(scope: CoroutineScope) {

    private val _devices = MutableStateFlow<Map<String, DiscoveredDevice>>(emptyMap())
    val discoveredDevices: StateFlow<List<DiscoveredDevice>> = _devices
        .map { devices -> devices.values.sortedByDescending { it.rssi } }
        .stateIn(
            scope = scope,
            started = SharingStarted.Eagerly,
            initialValue = emptyList(),
        )

    private val _isScanning = MutableStateFlow(value = false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    fun onScanStarted() {
        _devices.value = emptyMap()
        _isScanning.value = true
    }

    fun onScanStopped() {
        _isScanning.value = false
    }

    fun onDiscovered(address: String, name: String?, rssi: Int, isBonded: Boolean) {
        _devices.update(address, name, rssi, isBonded)
    }

    private fun MutableStateFlow<Map<String, DiscoveredDevice>>.update(
        address: String,
        name: String?,
        rssi: Int,
        isBonded: Boolean
    ) {
        val existing = value[address]
        if ((existing != null) && (existing.rssi == rssi) && (existing.name == name.orEmpty())) return

        value += (address to DiscoveredDevice(
            name = name.orEmpty(),
            macAddress = address,
            rssi = rssi,
            isPaired = isBonded,
        ))
    }
}
