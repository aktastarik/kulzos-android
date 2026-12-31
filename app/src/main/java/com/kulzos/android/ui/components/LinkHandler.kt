package com.kulzos.android.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.browser.customtabs.CustomTabsIntent
import androidx.navigation.NavController
import com.kulzos.android.data.remote.KulzosLink
import com.kulzos.android.data.remote.KulzosUrls
import com.kulzos.android.ui.navigation.AuthorRoute
import com.kulzos.android.ui.navigation.EntryRoute
import com.kulzos.android.ui.navigation.ResolveRoute
import com.kulzos.android.ui.navigation.TopicRoute

fun openKulzosLink(navController: NavController, context: Context, link: KulzosLink) {
    when (link) {
        is KulzosLink.Topic -> navController.navigate(
            TopicRoute(
                topicId = link.topicId,
                slug = link.slug,
                page = link.page ?: 1,
                path = if (link.filter.isNullOrBlank()) {
                    KulzosUrls.topic(link.topicId, link.slug, link.page ?: 1).removePrefix(KulzosUrls.BASE)
                } else {
                    "/${link.topicId}/${link.slug}/${link.filter}/"
                },
            ),
        )
        is KulzosLink.EntryLink -> navController.navigate(EntryRoute(link.entryId))
        is KulzosLink.Author -> navController.navigate(AuthorRoute(link.slug))
        is KulzosLink.Search -> navController.navigate(ResolveRoute(link.term))
        is KulzosLink.External -> openExternal(context, link.url)
        KulzosLink.Unknown -> Unit
    }
}

fun openExternal(context: Context, url: String) {
    val uri = Uri.parse(url)
    runCatching {
        CustomTabsIntent.Builder().build().launchUrl(context, uri)
    }.onFailure {
        context.startActivity(Intent(Intent.ACTION_VIEW, uri))
    }
}

fun shareText(context: Context, text: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(intent, "paylaş"))
}

fun topicShareUrl(topicId: Int, slug: String): String = KulzosUrls.topic(topicId, slug)

fun entryShareUrl(entryId: Int): String = KulzosUrls.entry(entryId)
