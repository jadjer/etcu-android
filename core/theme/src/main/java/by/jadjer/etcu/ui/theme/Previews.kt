package by.jadjer.etcu.ui.theme

import androidx.compose.ui.tooling.preview.Preview

/**
 * Пара превью «светлая/тёмная тема» одним аннотированием.
 *
 * Раньше в каждом файле висели две строки `@Preview(...)`, в которых легко было
 * забыть `uiMode` и получить две одинаковые светлые картинки. Теперь набор
 * объявлен один раз.
 */
@Preview(name = "Light", showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_NO)
@Preview(name = "Dark", showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
annotation class LightDarkPreview
