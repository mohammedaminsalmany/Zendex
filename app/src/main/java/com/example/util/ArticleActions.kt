package com.example.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.data.model.NewsArticle

object ArticleActions {
  fun openSource(context: Context, url: String) {
    if (url.isBlank()) return
    runCatching {
      val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
      context.startActivity(intent)
    }
  }

  fun shareArticle(context: Context, article: NewsArticle) {
    val shareText =
      buildString {
        append(article.title)
        if (article.link.isNotBlank()) {
          append('\n')
          append(article.link)
        } else if (article.excerpt.isNotBlank()) {
          append("\n\n")
          append(article.excerpt)
        }
      }
    val sendIntent =
      Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, article.title)
        putExtra(Intent.EXTRA_TEXT, shareText)
      }
    runCatching {
      context.startActivity(Intent.createChooser(sendIntent, "Share story"))
    }
  }

  fun copyStoryToClipboard(context: Context, article: NewsArticle) {
    val body =
      if (article.paragraphs.isNotEmpty()) article.paragraphs.joinToString("\n\n") else article.excerpt
    val fullText =
      listOfNotNull(
        article.title,
        "${article.source} · ${TimeFormatters.absoluteDate(article.publishedAt)}",
        body.takeIf { it.isNotBlank() },
        article.link.takeIf { it.isNotBlank() },
        article.tags.takeIf { it.isNotEmpty() }?.let { "Tags: ${it.joinToString(", ")}" },
      ).joinToString("\n\n")

    runCatching {
      val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
      clipboard?.setPrimaryClip(ClipData.newPlainText(article.title, fullText))
    }
  }
}
