package by.jadjer.etcu.data.network

object NetworkConstants {
    const val GITHUB_OWNER = "jadjer"
    const val GITHUB_REPO = "etcu"

    const val API_BASE = "https://api.github.com/"
    const val USER_AGENT = "ETCU-Android-App"
    const val ACCEPT = "application/vnd.github+json"
    const val RATE_LIMIT_HEADER = "X-RateLimit-Remaining"

    fun latestReleaseUrl(): String = "${API_BASE}repos/$GITHUB_OWNER/$GITHUB_REPO/releases/latest"
}
