package by.jadjer.etcu.features.device.domain

import by.jadjer.etcu.domain.model.control.ControlConstants
import by.jadjer.etcu.domain.model.control.ControlData
import by.jadjer.etcu.fakes.FakeBLERepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalCoroutinesApi::class)
class ControlSettingsEditorTest {

    private val repository = FakeBLERepository()
    private var now = 0L

    private val debounce = ControlConstants.UPDATE_DELAY_MS.milliseconds
    private val echoGuard = ControlConstants.UPDATE_DELAY_MS * 3L

    /** Область живёт внутри теста: сбор эха стартует сразу, по завершении теста отменяется. */
    private fun TestScope.newEditor(): ControlSettingsEditor {
        val scope = CoroutineScope(
            backgroundScope.coroutineContext + UnconfinedTestDispatcher(testScheduler),
        )
        return ControlSettingsEditor(repository, scope) { now }
    }

    @Test
    fun `update applies locally and sends to device after debounce`() = runTest {
        val editor = newEditor()

        editor.update { it.copy(servoMin = 10, servoMax = 500) }

        assertEquals(10, editor.controlData.value.servoMin)
        assertTrue("до дебаунса ничего не отправляется", repository.sentControlData.isEmpty())

        advanceTimeBy(debounce + 1.milliseconds)

        assertEquals(1, repository.sentControlData.size)
        assertEquals(500, repository.sentControlData.single().servoMax)
    }

    @Test
    fun `rapid edits are debounced into a single write`() = runTest {
        val editor = newEditor()

        editor.update { it.copy(acceleratorMin = 200) }
        editor.update { it.copy(acceleratorMin = 300) }

        advanceTimeBy(debounce + 1.milliseconds)

        assertEquals(1, repository.sentControlData.size)
        assertEquals(300, repository.sentControlData.single().acceleratorMin)
    }

    @Test
    fun `device echo is ignored inside the guard window and applied after it`() = runTest {
        val editor = newEditor()

        editor.update { it.copy(servoMax = 500) }
        repository.controlData.value = ControlData(servoMax = 999)

        assertEquals("эхо не откатывает свежую правку", 500, editor.controlData.value.servoMax)

        now += echoGuard + 1
        // StateFlow не эмитит равные значения, поэтому эхо после окна — другое.
        repository.controlData.value = ControlData(servoMax = 777)

        assertEquals("после окна защиты эхо применяется", 777, editor.controlData.value.servoMax)
    }
}
