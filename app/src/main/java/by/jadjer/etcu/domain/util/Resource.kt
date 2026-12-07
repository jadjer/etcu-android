package by.jadjer.etcu.domain.util

sealed class Resource<out T> {
    data class Success<out T>(val data: T) : Resource<T>()
    data class Error(val message: UiMessage, val cause: Throwable? = null) : Resource<Nothing>()
}
