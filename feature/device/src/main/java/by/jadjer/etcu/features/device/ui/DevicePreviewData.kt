package by.jadjer.etcu.features.device.ui

import by.jadjer.etcu.domain.model.control.ControlData
import by.jadjer.etcu.domain.model.control.Cruise
import by.jadjer.etcu.domain.model.control.PID
import by.jadjer.etcu.domain.model.system.SystemInfo
import by.jadjer.etcu.domain.model.system.SystemState
import by.jadjer.etcu.domain.model.telemetry.AcceleratorTelemetry
import by.jadjer.etcu.domain.model.telemetry.CruiseTelemetry
import by.jadjer.etcu.domain.model.telemetry.ECUTelemetry
import by.jadjer.etcu.domain.model.telemetry.ServoTelemetry
import by.jadjer.etcu.domain.model.telemetry.SystemStatusTelemetry

/**
 * Образцы данных для превью.
 *
 * Один набор на все превью фичи: раньше каждый `@Preview` собирал свою телеметрию,
 * и значения расходились между экранами (у одного RPM 2500, у другого 3000), из-за чего
 * превью нельзя было сравнивать между собой.
 */
internal object DevicePreviewData {

    val ECU = ECUTelemetry(
        isConnected = true,
        isStarted = true,
        isNeutral = false,
        rpm = 2500,
        speed = 60,
        map = 56,
        tps = 150,
        battery = 13.0f,
        airTemp = 30,
        coolantTemp = 78,
    )

    val SERVO = ServoTelemetry(
        isConnected = true,
        isEnabled = true,
        isMoved = true,
        current = 420,
        voltage = 6.1f,
        position = 320,
        temperature = 41,
    )

    val CRUISE = CruiseTelemetry(
        isEnabled = true,
        isActivated = true,
        error = 0.42f,
        correction = 0.18f,
        targetSpeed = 80,
        currentSpeed = 78,
        basePosition = 300,
        currentPosition = 310,
    )

    val STATUS = SystemStatusTelemetry(
        isGuardActive = false,
        isBrakeEnabled = true,
        throttlePosition = 280,
        systemState = SystemState.NORMAL,
    )

    val ACCELERATOR = AcceleratorTelemetry(hallA = 500, hallB = 510, position = 300)

    val CONTROL = ControlData(
        cruise = Cruise(
            pid = PID(p = 10.0f, i = 0.5f, d = 2.0f),
            rpmMin = 2500,
            rpmMax = 7000,
            speedMin = 40,
            speedMax = 160,
            limiterUp = -250,
            limiterDown = 250,
        ),
        servoMin = 0,
        servoMax = 600,
        acceleratorMin = 150,
        acceleratorMax = 850,
    )

    val SYSTEM_INFO = SystemInfo(
        boardVersion = "v2.1",
        buildDate = "2023-08-20",
        firmwareVersion = "1.2.3",
    )
}
