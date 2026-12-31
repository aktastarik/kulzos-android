package com.kulzos.android.ui.components

import androidx.compose.foundation.text.ClickableText
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import com.kulzos.android.data.remote.EntryHtmlParser
import com.kulzos.android.data.remote.KulzosLink

@Composable
fun RichEntryText(
    html: String,
    modifier: Modifier = Modifier,
    onLink: (KulzosLink) -> Unit,
) {
    val rich = remember(html) { EntryHtmlParser.parse(html) }
    val linkColor = MaterialTheme.colorScheme.primary
    val textColor = MaterialTheme.colorScheme.onSurface
    val annotated = remember(rich, linkColor, textColor) {
        buildAnnotatedString {
            withStyle(SpanStyle(color = textColor)) {
                append(rich.plain)
            }
            rich.spans.forEach { span ->
                addStyle(
                    SpanStyle(color = linkColor, textDecoration = TextDecoration.Underline),
                    span.start,
                    span.end.coerceAtMost(rich.plain.length),
                )
                addStringAnnotation("link", span.start.toString(), span.start, span.end.coerceAtMost(rich.plain.length))
            }
        }
    }
    ClickableText(
        text = annotated,
        modifier = modifier,
        style = MaterialTheme.typography.bodyLarge,
        onClick = { offset ->
            val span = rich.spans.firstOrNull { offset in it.start until it.end }
            if (span != null) onLink(span.link)
        },
    )
}
