package by.jadjer.etcu.features.ota.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FirmwareVersionTest {

    @Test
    fun `segments are compared as numbers`() {
        assertTrue(FirmwareVersion.isNewer("v1.2.10", "1.2.9"))
        assertFalse(FirmwareVersion.isNewer("1.2.9", "v1.2.10"))
    }

    @Test
    fun `missing segments count as zero`() {
        assertTrue(FirmwareVersion.isNewer("1.3", "1.2.9"))
        assertTrue(FirmwareVersion.isNewer("1.2.9.1", "1.2.9"))
        assertFalse(FirmwareVersion.isNewer("1.2", "1.2.0"))
    }

    @Test
    fun `prefix v does not make a version newer`() {
        assertFalse(FirmwareVersion.isNewer("v1.2.9", "1.2.9"))
        assertTrue(FirmwareVersion.isNewer("v1.3.0", "1.2.9"))
    }

    @Test
    fun `same version ignores prefix and case`() {
        assertTrue(FirmwareVersion.isSame("v1.2.9", "1.2.9"))
        assertTrue(FirmwareVersion.isSame("V1.2.9", "1.2.9"))
        assertFalse(FirmwareVersion.isSame("1.2.9", "1.2.10"))
    }

    @Test
    fun `unknown device version is always outdated`() {
        assertTrue(FirmwareVersion.isNewer("v1.0.0", "0.0.0"))
    }

    @Test
    fun `prerelease suffix does not affect ordering`() {
        assertFalse(FirmwareVersion.isNewer("1.3.1-beta", "1.3.1"))
        assertTrue(FirmwareVersion.isNewer("1.3.2-beta", "1.3.1"))
    }
}
