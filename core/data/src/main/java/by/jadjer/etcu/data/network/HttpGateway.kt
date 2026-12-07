package by.jadjer.etcu.data.network

import by.jadjer.etcu.util.AppLogger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

/**
 * Минимальный HTTP-клиент на встроенном [HttpURLConnection].
 *
 * Заменяет OkHttp + Retrofit: приложению нужны ровно два запроса — небольшой JSON
 * и потоковая загрузка файла, — а сторонний стек тянул за собой четыре зависимости,
 * логирование тел ответов и собственную модель ошибок.
 */
class HttpGateway {

    data class Response(
        val code: Int,
        val body: String,
        val rateLimitRemaining: String?,
    )

    sealed interface Download {
        data class Completed(val contentLength: Long, val bytesRead: Long) : Download
        data class Failed(val code: Int, val errorBody: String) : Download
    }

    suspend fun get(url: String): Response = withContext(Dispatchers.IO) {
        val connection = open(url)
        try {
            val code = connection.responseCode
            val body = connection.streamFor(code)
                ?.bufferedReader()
                ?.use { it.readText() }
                .orEmpty()

            AppLogger.d(TAG) { "GET $url → $code" }
            Response(code, body, connection.getHeaderField(NetworkConstants.RATE_LIMIT_HEADER))
        } finally {
            connection.disconnect()
        }
    }

    /**
     * Скачивает файл кусками. Вызывающий код получает каждый прочитанный блок
     * и сам решает, что с ним делать (посчитать хэш, записать в память).
     */
    suspend fun download(
        url: String,
        onChunk: (buffer: ByteArray, length: Int, contentLength: Long) -> Unit,
    ): Download = withContext(Dispatchers.IO) {
        val connection = open(url)
        try {
            val code = connection.responseCode
            if (code !in (200..299)) {
                val errorBody = connection.streamFor(code)
                    ?.bufferedReader()
                    ?.use { it.readText() }
                    .orEmpty()
                return@withContext Download.Failed(code, errorBody)
            }

            val contentLength = connection.contentLengthLong
            val buffer = ByteArray(BUFFER_SIZE)
            var totalRead = 0L

            connection.inputStream.use { input ->
                while (true) {
                    val read = input.read(buffer)
                    if (read == -1) break

                    totalRead += read
                    onChunk(buffer, read, contentLength)
                }
            }

            AppLogger.d(TAG) { "GET $url → $code, $totalRead bytes" }
            Download.Completed(contentLength, totalRead)
        } finally {
            connection.disconnect()
        }
    }

    private fun open(url: String): HttpURLConnection =
        (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            // GitHub отклоняет запросы без User-Agent.
            setRequestProperty("User-Agent", NetworkConstants.USER_AGENT)
            setRequestProperty("Accept", NetworkConstants.ACCEPT)
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            instanceFollowRedirects = true
            useCaches = false
        }

    private fun HttpURLConnection.streamFor(code: Int) =
        if (code in (200..299)) inputStream else errorStream

    private companion object {
        const val TAG = "HttpGateway"
        const val BUFFER_SIZE = 16 * 1024
        const val CONNECT_TIMEOUT_MS = 20_000
        const val READ_TIMEOUT_MS = 60_000
    }
}
