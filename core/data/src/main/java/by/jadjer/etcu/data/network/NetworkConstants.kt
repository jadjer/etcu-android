package by.jadjer.etcu.data.network

object NetworkConstants {
    const val GITHUB_OWNER = "jadjer"
    const val GITHUB_REPO = "etcu"

    const val API_BASE = "https://api.github.com/"
    const val USER_AGENT = "ETCU-Android-App"
    const val ACCEPT = "application/vnd.github+json"
    const val RATE_LIMIT_HEADER = "X-RateLimit-Remaining"

    /** Сколько релизов запрашивать за один раз: одна страница покрывает всю историю прошивок. */
    const val RELEASES_PER_PAGE = 30

    fun latestReleaseUrl(): String = "${API_BASE}repos/$GITHUB_OWNER/$GITHUB_REPO/releases/latest"

    /** Список релизов GitHub, новые сверху — как отдаёт сам API. */
    fun releasesUrl(perPage: Int = RELEASES_PER_PAGE): String =
        "${API_BASE}repos/$GITHUB_OWNER/$GITHUB_REPO/releases?per_page=$perPage"
}
