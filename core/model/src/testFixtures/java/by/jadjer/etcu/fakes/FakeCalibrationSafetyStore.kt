package by.jadjer.etcu.fakes

import by.jadjer.etcu.domain.model.calibration.CalibrationRange
import by.jadjer.etcu.domain.repository.CalibrationSafetyStore

/** Хранилище «страховки» лимитов в памяти — без мок-библиотек. */
class FakeCalibrationSafetyStore : CalibrationSafetyStore {

    override var isCalibrationSessionActive: Boolean = false

    var savedRange: CalibrationRange? = null
    var unlockCalls = 0
    var lockCalls = 0

    override fun unlockServo(previous: CalibrationRange) {
        unlockCalls++
        savedRange = previous
    }

    override fun lockServo() {
        lockCalls++
        savedRange = null
    }

    override fun consumeUnlockState(): CalibrationRange? =
        savedRange.also { savedRange = null }
}
