package by.jadjer.etcu.features.ota.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import by.jadjer.etcu.core.resources.R
import by.jadjer.etcu.ui.component.SectionHeader
import java.util.regex.Pattern

/**
 * Описание релиза из GitHub: заголовок секции и прокручиваемая карточка.
 *
 * Changelog состоит в основном из ссылок, поэтому они кликабельны — иначе
 * пользователю пришлось бы переписывать адрес вручную.
 */
@Composable
internal fun OtaReleaseNotesSection(description: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth()) {
        SectionHeader(text = stringResource(R.string.ota_release_notes))

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp)
                .heightIn(max = 200.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            ),
            border = CardDefaults.outlinedCardBorder(),
        ) {
            Column(
                modifier = Modifier
                    .padding(12.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                OtaReleaseNotes(description = description)
            }
        }
    }
}

@Composable
private fun OtaReleaseNotes(description: String) {
    val linkColor = MaterialTheme.colorScheme.primary
    // Разбор регуляркой — на каждый рекомпозицию прогресса он не нужен.
    val notes = remember(description, linkColor) { description.withLinks(linkColor) }

    Text(
        text = notes,
        style = MaterialTheme.typography.bodyMedium,
    )
}

private fun String.withLinks(linkColor: Color): AnnotatedString = buildAnnotatedString {
    val matcher = LINK_PATTERN.matcher(this@withLinks)
    var lastIndex = 0

    while (matcher.find()) {
        append(this@withLinks.substring(lastIndex, matcher.start()))

        val url = matcher.group().orEmpty()
        pushLink(LinkAnnotation.Url(url))
        withStyle(
            SpanStyle(color = linkColor, textDecoration = TextDecoration.Underline),
        ) {
            append(url)
        }
        pop()

        lastIndex = matcher.end()
    }

    append(this@withLinks.substring(lastIndex))
}

private val LINK_PATTERN = Pattern.compile("(https?://[\\w:#@%/;$()~_?+\\-=.&]*)")
