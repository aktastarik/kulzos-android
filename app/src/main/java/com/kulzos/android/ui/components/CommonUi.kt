package com.kulzos.android.ui.components

import android.content.Intent
import android.net.Uri
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kulzos.android.data.remote.KulzosParser
import com.kulzos.android.data.remote.KulzosUrls
import com.kulzos.android.domain.Entry
import com.kulzos.android.domain.EntrySpan
import com.kulzos.android.ui.theme.LocalReaderTextStyle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun LoadingPane(modifier: Modifier = Modifier) {
    FeedSkeleton(modifier)
}

@Composable
fun FeedSkeleton(modifier: Modifier = Modifier, rows: Int = 8) {
    val pulse = rememberInfiniteTransition(label = "skeleton")
    val alpha by pulse.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.8f,
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Reverse),
        label = "skeleton-alpha",
    )
    Column(modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
        repeat(rows) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    Modifier
                        .fillMaxWidth(0.72f)
                        .height(18.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = alpha)),
                )
                Box(
                    Modifier
                        .fillMaxWidth(0.42f)
                        .height(12.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = alpha * 0.8f)),
                )
            }
        }
    }
}

@Composable
fun ErrorPane(message: String, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(message, style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.height(16.dp))
        Button(onClick = onRetry, modifier = Modifier.heightIn(min = 48.dp)) {
            Icon(Icons.Outlined.Refresh, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("yeniden dene")
        }
    }
}

@Composable
fun EmptyPane(message: String, modifier: Modifier = Modifier, onRetry: (() -> Unit)? = null) {
    Column(
        modifier = modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(message, style = MaterialTheme.typography.bodyLarge)
        if (onRetry != null) {
            Spacer(Modifier.height(12.dp))
            Button(onClick = onRetry, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("yenile")
            }
        }
    }
}

fun formatEntryDate(epochSec: Long): String {
    if (epochSec <= 0L) return ""
    val fmt = SimpleDateFormat("d MMMM yyyy HH:mm", Locale.forLanguageTag("tr-TR"))
    return fmt.format(Date(epochSec * 1000L))
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun EntryCard(
    entry: Entry,
    parser: KulzosParser,
    onInternalLink: (String) -> Unit,
    onAuthor: (String) -> Unit,
    onOpenEntry: (Int) -> Unit,
    modifier: Modifier = Modifier,
    onLongPress: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val spans = remember(entry.html) { parser.parseEntryHtml(entry.html) }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(MaterialTheme.colorScheme.surface)
            .then(
                if (onLongPress != null) Modifier.combinedClickable(onClick = {}, onLongClick = onLongPress)
                else Modifier,
            )
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        EntryBody(
            spans = spans,
            onInternalLink = onInternalLink,
            onExternalLink = { href -> openExternal(context, href) },
        )
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = entry.author,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clickable { onAuthor(entry.authorSlug) }
                    .padding(vertical = 12.dp, horizontal = 2.dp),
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = formatEntryDate(entry.createdAtEpochSec),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "#${entry.id}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clickable { onOpenEntry(entry.id) }
                    .padding(12.dp),
            )
            IconButton(
                onClick = {
                    shareText(context, "${entry.topicTitle.orEmpty()}\n${KulzosUrls.entry(entry.id)}")
                },
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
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
    val reader = LocalReaderTextStyle.current
    val linkColor = MaterialTheme.colorScheme.primary
    val linkStyles = TextLinkStyles(
        style = SpanStyle(color = linkColor, textDecoration = TextDecoration.Underline),
    )
    val annotated = remember(spans, linkColor) {
        buildAnnotatedString {
            spans.forEach { span ->
                when (span) {
                    is EntrySpan.Text -> append(span.value)
                    is EntrySpan.Break -> append("\n".repeat(span.count))
                    is EntrySpan.InternalLink -> withLink(
                        LinkAnnotation.Clickable("internal", linkStyles) { onInternalLink(span.href) },
                    ) { append(span.label) }
                    is EntrySpan.ExternalLink -> withLink(
                        LinkAnnotation.Clickable("external", linkStyles) { onExternalLink(span.href) },
                    ) { append(span.label) }
                }
            }
        }
    }
    Text(
        text = annotated,
        style = MaterialTheme.typography.bodyLarge.copy(
            fontFamily = reader.fontFamily,
            fontSize = reader.fontSizeSp.sp,
            lineHeight = reader.lineHeightSp.sp,
            color = MaterialTheme.colorScheme.onSurface,
        ),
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
