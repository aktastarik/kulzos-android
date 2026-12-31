package com.kulzos.android.ui.components

import android.content.Intent
import android.net.Uri
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.ClickableText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kulzos.android.data.remote.KulzosParser
import com.kulzos.android.data.remote.KulzosUrls
import com.kulzos.android.domain.Entry
import com.kulzos.android.domain.EntrySpan
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun LoadingPane(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
    }
}

@Composable
fun ErrorPane(message: String, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(message, style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.height(12.dp))
        TextButton(onClick = onRetry) { Text("yeniden dene") }
    }
}

@Composable
fun EmptyPane(message: String, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(message, style = MaterialTheme.typography.bodyLarge)
    }
}

fun formatEntryDate(epochSec: Long): String {
    if (epochSec <= 0L) return ""
    val fmt = SimpleDateFormat("d MMMM yyyy HH:mm", Locale("tr", "TR"))
    return fmt.format(Date(epochSec * 1000L))
}

@Composable
fun EntryCard(
    entry: Entry,
    parser: KulzosParser,
    onInternalLink: (String) -> Unit,
    onAuthor: (String) -> Unit,
    onOpenEntry: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val spans = remember(entry.html) { parser.parseEntryHtml(entry.html) }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        EntryBody(
            spans = spans,
            onInternalLink = onInternalLink,
            onExternalLink = { href -> openExternal(context, href) },
        )
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = entry.author,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .clickable { onAuthor(entry.authorSlug) }
                    .padding(vertical = 8.dp, horizontal = 2.dp),
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = formatEntryDate(entry.createdAtEpochSec),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = "#${entry.id}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier
                    .clickable { onOpenEntry(entry.id) }
                    .padding(8.dp),
            )
            IconButton(onClick = {
                shareText(context, "${entry.topicTitle.orEmpty()}\n${KulzosUrls.entry(entry.id)}")
            }) {
                Icon(Icons.Outlined.Share, contentDescription = "girdiyi paylaş")
            }
        }
        if (entry.likes > 0 || entry.favorites > 0) {
            Text(
                text = buildString {
                    if (entry.likes > 0) append("${entry.likes} artı")
                    if (entry.likes > 0 && entry.favorites > 0) append(" · ")
                    if (entry.favorites > 0) append("${entry.favorites} favori")
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
            )
        }
    }
}

@Composable
fun EntryBody(
    spans: List<EntrySpan>,
    onInternalLink: (String) -> Unit,
    onExternalLink: (String) -> Unit,
) {
    val linkColor = MaterialTheme.colorScheme.primary
    val annotated = remember(spans, linkColor) {
        buildAnnotatedString {
            spans.forEachIndexed { index, span ->
                when (span) {
                    is EntrySpan.Text -> append(span.value)
                    is EntrySpan.Break -> append("\n".repeat(span.count))
                    is EntrySpan.InternalLink -> {
                        pushStringAnnotation("internal", span.href)
                        withStyle(SpanStyle(color = linkColor, textDecoration = TextDecoration.Underline)) {
                            append(span.label)
                        }
                        pop()
                    }
                    is EntrySpan.ExternalLink -> {
                        pushStringAnnotation("external", span.href)
                        withStyle(SpanStyle(color = linkColor, textDecoration = TextDecoration.Underline)) {
                            append(span.label)
                        }
                        pop()
                    }
                }
                if (index == spans.lastIndex) Unit
            }
        }
    }
    ClickableText(
        text = annotated,
        style = MaterialTheme.typography.bodyLarge.copy(
            fontSize = 17.sp,
            lineHeight = 26.sp,
            color = MaterialTheme.colorScheme.onSurface,
        ),
        onClick = { offset ->
            annotated.getStringAnnotations("internal", offset, offset).firstOrNull()?.let {
                onInternalLink(it.item)
                return@ClickableText
            }
            annotated.getStringAnnotations("external", offset, offset).firstOrNull()?.let {
                onExternalLink(it.item)
            }
        },
    )
}

fun shareText(context: android.content.Context, text: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(intent, "paylaş"))
}

fun openExternal(context: android.content.Context, href: String) {
    val url = when {
        href.startsWith("/yonlen") -> {
            val uri = Uri.parse(KulzosUrls.absolute(href))
            uri.getQueryParameter("u") ?: KulzosUrls.absolute(href)
        }
        else -> KulzosUrls.absolute(href)
    }
    try {
        CustomTabsIntent.Builder().build().launchUrl(context, Uri.parse(url))
    } catch (_: Exception) {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }
}

val ScreenPadding = PaddingValues(bottom = 12.dp)
