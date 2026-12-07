package by.jadjer.etcu.domain.util

import androidx.annotation.StringRes

/**
 * Указатель на строковый ресурс вместо готовой строки.
 *
 * Позволяет domain/data слоям и ViewModel'ям сообщать об ошибке, не завися от `Context`
 * и не теряя локализацию: строка резолвится на слое UI.
 */
data class UiMessage(
    @StringRes val resId: Int,
    val args: List<Any> = emptyList(),
)
