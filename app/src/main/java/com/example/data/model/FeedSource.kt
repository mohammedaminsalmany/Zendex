package com.example.data.model

import androidx.compose.runtime.Immutable

@Immutable
data class FeedSource(
  val id: String,
  val name: String,
  val url: String,
  val isEnabled: Boolean,
  val isCustom: Boolean = false,
)

sealed interface FeedStatus {
  data object Idle : FeedStatus

  data object Loading : FeedStatus

  data class Success(val count: Int) : FeedStatus

  data class Error(val reason: String) : FeedStatus
}

object BuiltinFeeds {
  val defaults: List<FeedSource> =
    listOf(
      FeedSource(
        id = "verge",
        name = "The Verge",
        url = "https://www.theverge.com/rss/index.xml",
        isEnabled = true,
      ),
      FeedSource(
        id = "techcrunch",
        name = "TechCrunch",
        url = "https://techcrunch.com/feed/",
        isEnabled = true,
      ),
      FeedSource(
        id = "ars",
        name = "Ars Technica",
        url = "https://feeds.arstechnica.com/arstechnica/index",
        isEnabled = true,
      ),
      FeedSource(
        id = "wired",
        name = "Wired",
        url = "https://www.wired.com/feed/rss",
        isEnabled = true,
      ),
      FeedSource(
        id = "engadget",
        name = "Engadget",
        url = "https://www.engadget.com/rss.xml",
        isEnabled = true,
      ),
      FeedSource(
        id = "hn",
        name = "Hacker News",
        url = "https://hnrss.org/frontpage?points=150",
        isEnabled = true,
      ),
      FeedSource(
        id = "mittr",
        name = "MIT Tech Review",
        url = "https://www.technologyreview.com/feed/",
        isEnabled = false,
      ),
    )
}
