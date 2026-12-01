package com.example.data.remote

import com.example.data.model.FeedSource
import com.example.data.model.NewsArticle
import java.io.IOException
import java.net.SocketTimeoutException
import java.nio.charset.Charset
import java.nio.charset.StandardCharsets
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

sealed interface FetchFeedResult {
  data class Success(
    val feedTitle: String,
    val articles: List<NewsArticle>,
  ) : FetchFeedResult

  data class Failure(val reason: String) : FetchFeedResult
}

class FeedFetcher {
  private val client =
    OkHttpClient.Builder()
      .connectTimeout(12, TimeUnit.SECONDS)
      .readTimeout(12, TimeUnit.SECONDS)
      .callTimeout(15, TimeUnit.SECONDS)
      .followRedirects(true)
      .followSslRedirects(true)
      .build()

  suspend fun fetchFeed(feed: FeedSource): FetchFeedResult =
    withContext(Dispatchers.IO) {
      val request =
        Request.Builder()
          .url(feed.url)
          .header("User-Agent", "Zendex/1.0 (Android; RSS Reader)")
          .header("Accept", "application/rss+xml, application/atom+xml, application/xml, text/xml;q=0.9, */*;q=0.8")
          .build()

      try {
        client.newCall(request).execute().use { response ->
          if (!response.isSuccessful) {
            return@withContext FetchFeedResult.Failure("HTTP ${response.code}")
          }
          val maxBytes = 4L * 1024L * 1024L
          val body =
            response.body?.use { responseBody ->
              val contentLen = responseBody.contentLength()
              if (contentLen > maxBytes) {
                return@withContext FetchFeedResult.Failure("feed too large")
              }
              val source = responseBody.source()
              source.request(maxBytes + 1L)
              if (source.buffer.size > maxBytes) {
                return@withContext FetchFeedResult.Failure("feed too large")
              }
              val rawBytes = source.buffer.readByteArray()
              decodeXmlBytes(rawBytes, responseBody.contentType()?.charset())
            }.orEmpty()
          if (body.isBlank()) {
            return@withContext FetchFeedResult.Failure("empty feed")
          }
          val parsed = RssParser.parse(body, feed)
          FetchFeedResult.Success(feedTitle = parsed.feedTitle, articles = parsed.items)
        }
      } catch (_: SocketTimeoutException) {
        FetchFeedResult.Failure("timed out")
      } catch (e: IllegalArgumentException) {
        FetchFeedResult.Failure(e.message ?: "not a feed")
      } catch (_: IOException) {
        FetchFeedResult.Failure("unreachable")
      } catch (_: Exception) {
        FetchFeedResult.Failure("not a feed")
      }
    }

  companion object {
    private val XML_ENCODING_REGEX =
      Regex("<\\?xml[^>]+encoding\\s*=\\s*['\"]([^'\"]+)['\"]", RegexOption.IGNORE_CASE)
    private val NON_WORD_UNICODE_REGEX = Regex("[^\\p{L}\\p{N}]+")

    fun decodeXmlBytes(bytes: ByteArray, httpCharset: Charset? = null): String {
      if (bytes.isEmpty()) return ""
      if (bytes.size >= 2) {
        when {
          bytes.size >= 3 && bytes[0] == 0xEF.toByte() && bytes[1] == 0xBB.toByte() && bytes[2] == 0xBF.toByte() ->
            return String(bytes, 3, bytes.size - 3, StandardCharsets.UTF_8)
          bytes[0] == 0xFE.toByte() && bytes[1] == 0xFF.toByte() ->
            return String(bytes, StandardCharsets.UTF_16BE)
          bytes[0] == 0xFF.toByte() && bytes[1] == 0xFE.toByte() ->
            return String(bytes, StandardCharsets.UTF_16LE)
        }
      }
      val prologSample = String(bytes, 0, minOf(bytes.size, 256), StandardCharsets.ISO_8859_1)
      val xmlEncoding = XML_ENCODING_REGEX.find(prologSample)?.groupValues?.getOrNull(1)?.trim()
      val xmlCharset =
        xmlEncoding?.let { enc ->
          runCatching { Charset.forName(enc) }.getOrNull()
        }
      val resolvedCharset = xmlCharset ?: httpCharset ?: StandardCharsets.UTF_8
      return String(bytes, resolvedCharset)
    }

    fun mergeAndSort(articles: List<NewsArticle>): List<NewsArticle> {
      val byId = LinkedHashMap<String, NewsArticle>()
      val seenTitles = HashSet<String>()
      for (article in articles) {
        val titleKey =
          article.title
            .lowercase(Locale.ROOT)
            .replace(NON_WORD_UNICODE_REGEX, "")
        if (byId.containsKey(article.id)) continue
        if (titleKey.length > 8 && !seenTitles.add(titleKey)) continue
        byId[article.id] = article
      }
      return byId.values.sortedByDescending { it.publishedAt }.take(300)
    }
  }
}
