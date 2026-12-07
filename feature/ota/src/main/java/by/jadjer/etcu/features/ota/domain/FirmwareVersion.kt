package by.jadjer.etcu.features.ota.domain

/**
 * Сравнение версий прошивки вида `v1.2.10`.
 *
 * Версия — это последовательность чисел, поэтому строки сравниваются по сегментам:
 * иначе `1.2.10` оказалась бы старше `1.2.9`. Префикс `v` и регистр не учитываются,
 * чтобы версии из GitHub (`v1.2.9`) и из устройства (`1.2.9`) считались одной.
 */
object FirmwareVersion {

    /** `true`, если [candidate] новее [current]. */
    fun isNewer(candidate: String, current: String): Boolean {
        val candidateParts = candidate.segments()
        val currentParts = current.segments()

        for (index in 0 until maxOf(candidateParts.size, currentParts.size)) {
            val candidatePart = candidateParts.getOrNull(index) ?: 0
            val currentPart = currentParts.getOrNull(index) ?: 0

            if (candidatePart > currentPart) return true
            if (candidatePart < currentPart) return false
        }
        return false
    }

    /** `true`, если версии совпадают: `v1.2.9` и `1.2.9` — одна версия. */
    fun isSame(first: String, second: String): Boolean = first.normalized() == second.normalized()

    /** `1.3.2-beta` → `[1, 3, 2]`: суффикс отбрасывается, но номер патча остаётся. */
    private fun String.segments(): List<Int> =
        normalized().split('.').mapNotNull { it.takeWhile(Char::isDigit).toIntOrNull() }

    private fun String.normalized(): String = trim().removePrefix("v").removePrefix("V")
}
