package com.example.data.remote

import com.example.data.model.FeedSource
import com.example.data.model.NewsArticle
import java.io.StringReader
import java.net.URI
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import javax.xml.parsers.DocumentBuilderFactory
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import org.jsoup.Jsoup
import org.w3c.dom.Element
import org.w3c.dom.Node
import org.xml.sax.InputSource

data class ParsedFeedResult(
  val feedTitle: String,
  val items: List<NewsArticle>,
)

object RssParser {
  private val GENERIC_TAGS =
    Regex(
      "^(news|tech|technology|uncategorized|featured|top stories|latest|general|front ?page|home|gadgets?|main|story|stories|article|blog|feed|post)$",
      RegexOption.IGNORE_CASE,
    )

  private val TOPICS: List<Pair<String, Regex>> =
    listOf(
      "AI" to
        Regex(
          "\\b(ai|a\\.i\\.|openai|chatgpt|gpt-?\\d|anthropic|claude|gemini|llms?|copilot|machine learning|chatbots?|agents?)\\b",
          RegexOption.IGNORE_CASE,
        ),
      "Apple" to
        Regex(
          "\\b(apple|iphone|ipad|macos|ios|macbook|vision pro|airpods|watchos)\\b",
          RegexOption.IGNORE_CASE,
        ),
      "Google" to
        Regex(
          "\\b(google|alphabet|android|pixel|youtube|chrome)\\b",
          RegexOption.IGNORE_CASE,
        ),
      "Microsoft" to
        Regex("\\b(microsoft|windows|xbox|azure|github)\\b", RegexOption.IGNORE_CASE),
      "Security" to
        Regex(
          "\\b(hacks?|hackers?|hacked|breach|ransomware|malware|vulnerabilit\\w*|exploit\\w*|cyber\\w*|phishing|zero-day|spyware)\\b",
          RegexOption.IGNORE_CASE,
        ),
      "Chips" to
        Regex(
          "\\b(nvidia|chips?|semiconductors?|tsmc|intel|amd|qualcomm|gpus?|arm)\\b",
          RegexOption.IGNORE_CASE,
        ),
      "Space" to
        Regex(
          "\\b(spacex|nasa|rockets?|satellites?|orbit\\w*|starship|lunar|moon|mars|blue origin)\\b",
          RegexOption.IGNORE_CASE,
        ),
      "EVs" to
        Regex(
          "\\b(evs?|electric vehicles?|tesla|rivian|lucid|byd|batter(y|ies)|charging)\\b",
          RegexOption.IGNORE_CASE,
        ),
      "Gaming" to
        Regex(
          "\\b(games?|gaming|playstation|ps5|nintendo|switch 2|steam|valve)\\b",
          RegexOption.IGNORE_CASE,
        ),
      "Funding" to
        Regex(
          "\\b(raises|raised|funding|series [a-e]|valuation|ipo|acquires|acquisition|unicorn)\\b",
          RegexOption.IGNORE_CASE,
        ),
      "Policy" to
        Regex(
          "\\b(ftc|doj|fcc|eu|lawsuit|sues|court|regulat\\w*|antitrust|congress|senate|tariffs?)\\b",
          RegexOption.IGNORE_CASE,
        ),
      "Social" to
        Regex(
          "\\b(meta|facebook|instagram|whatsapp|tiktok|threads|bluesky|reddit|twitter|x\\.com)\\b",
          RegexOption.IGNORE_CASE,
        ),
    )

  private val DATE_FORMATS =
    listOf(
      "EEE, dd MMM yyyy HH:mm:ss Z",
      "EEE, d MMM yyyy HH:mm:ss Z",
      "EEE, dd MMM yyyy HH:mm:ss zzz",
      "EEE, d MMM yyyy HH:mm:ss zzz",
      "dd MMM yyyy HH:mm:ss Z",
      "d MMM yyyy HH:mm:ss Z",
      "EEE, dd MMM yyyy HH:mm Z",
      "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
      "yyyy-MM-dd'T'HH:mm:ssXXX",
      "yyyy-MM-dd'T'HH:mm:ss.SSSZ",
      "yyyy-MM-dd'T'HH:mm:ssZ",
      "yyyy-MM-dd'T'HH:mm:ss'Z'",
      "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
      "yyyy-MM-dd'T'HH:mm:ss",
      "yyyy-MM-dd HH:mm:ss",
      "yyyy-MM-dd",
    )

  fun parse(xmlText: String, feed: FeedSource): ParsedFeedResult {
    val trimmed = xmlText.trimStart('\uFEFF', ' ', '\n', '\r', '\t')
    val head = trimmed.take(8000)
    require(Regex("<(rss|feed|rdf:RDF)[\\s>]", RegexOption.IGNORE_CASE).containsMatchIn(head)) {
      "not a feed"
    }

    val factory =
      DocumentBuilderFactory.newInstance().apply {
        isNamespaceAware = false
        isCoalescing = true
        isExpandEntityReferences = false
        runCatching { setFeature("http://xml.org/sax/features/external-general-entities", false) }
        runCatching { setFeature("http://xml.org/sax/features/external-parameter-entities", false) }
        runCatching { setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false) }
      }
    val doc =
      factory
        .newDocumentBuilder()
        .parse(InputSource(StringReader(trimmed)))

    val root = doc.documentElement ?: throw IllegalArgumentException("bad xml")
    var nodes = elementList(root.getElementsByTagName("item"))
    val isAtom = nodes.isEmpty()
    if (isAtom) {
      nodes = elementList(root.getElementsByTagName("entry"))
    }
    require(nodes.isNotEmpty()) { "empty feed" }

    val channel = elementList(root.getElementsByTagName("channel")).firstOrNull() ?: root
    val feedTitle =
      directChildren(channel)
        .firstOrNull { it.tagName.equals("title", ignoreCase = true) }
        ?.textContent
        ?.let(::cleanWhitespace)
        .orEmpty()

    val resolvedFeedName = feed.name.ifBlank { feedTitle }
    val items =
      nodes.take(30).map { node ->
        val nodeDirectChildren = directChildren(node)
        fun tagText(tag: String): String =
          (nodeDirectChildren.firstOrNull { it.tagName.equals(tag, ignoreCase = true) }
            ?: elementList(node.getElementsByTagName(tag)).firstOrNull())
            ?.textContent
            ?.trim()
            .orEmpty()

        val link =
          if (isAtom) {
            val links =
              nodeDirectChildren.filter { it.tagName.equals("link", ignoreCase = true) }
                .ifEmpty { elementList(node.getElementsByTagName("link")) }
            val alt =
              links.firstOrNull {
                (it.getAttribute("rel").ifBlank { "alternate" }) == "alternate"
              } ?: links.firstOrNull()
            alt?.getAttribute("href").orEmpty()
          } else {
            val directLink = tagText("link")
            if (directLink.isNotBlank()) {
              directLink
            } else {
              val guid = tagText("guid")
              if (guid.startsWith("http://", true) || guid.startsWith("https://", true)) guid else ""
            }
          }

        val html =
          tagText("content:encoded")
            .ifBlank { if (isAtom) tagText("content") else "" }
            .ifBlank { tagText("description") }
            .ifBlank { tagText("summary") }
        val summaryHtml = tagText("description").ifBlank { tagText("summary") }

        var imageUrl = ""
        for (media in elementList(node.getElementsByTagName("media:content"))) {
          val u = media.getAttribute("url")
          val ty = media.getAttribute("medium").ifBlank { media.getAttribute("type").ifBlank { "image" } }
          if (u.isNotBlank() && ty.contains("image", ignoreCase = true)) {
            imageUrl = u
            break
          }
        }
        if (imageUrl.isBlank()) {
          imageUrl =
            elementList(node.getElementsByTagName("media:thumbnail"))
              .firstOrNull()
              ?.getAttribute("url")
              .orEmpty()
        }
        if (imageUrl.isBlank()) {
          val enc = elementList(node.getElementsByTagName("enclosure")).firstOrNull()
          if (enc != null && enc.getAttribute("type").startsWith("image", ignoreCase = true)) {
            imageUrl = enc.getAttribute("url")
          }
        }

        val categories =
          elementList(node.getElementsByTagName("category")).map { cat ->
            cat.getAttribute("term").ifBlank { cat.textContent.orEmpty() }
          }

        var author = tagText("dc:creator")
        if (author.isBlank()) {
          val authorEl = elementList(node.getElementsByTagName("author")).firstOrNull()
          if (authorEl != null) {
            val nameEl = elementList(authorEl.getElementsByTagName("name")).firstOrNull()
            author = (nameEl?.textContent ?: authorEl.textContent).orEmpty().trim()
          }
        }

        val pubDateRaw =
          tagText("pubDate")
            .ifBlank { tagText("dc:date") }
            .ifBlank { tagText("published") }
            .ifBlank { tagText("updated") }

        normalizeEntry(
          feedId = feed.id,
          feedName = resolvedFeedName.ifBlank { extractHost(link) }.ifBlank { "Feed" },
          feedUrl = feed.url,
          rawTitle = tagText("title"),
          rawLink = link,
          rawComments = tagText("comments"),
          rawDate = parseDateMillis(pubDateRaw),
          html = html,
          summaryHtml = summaryHtml,
          rawImage = imageUrl,
          rawTags = categories,
          rawAuthor = author,
        )
      }

    return ParsedFeedResult(feedTitle = feedTitle, items = items)
  }

  private fun elementList(nodeList: org.w3c.dom.NodeList): List<Element> =
    buildList(nodeList.length) {
      for (i in 0 until nodeList.length) {
        val item = nodeList.item(i)
        if (item is Element) add(item)
      }
    }

  private fun directChildren(parent: Element): List<Element> =
    buildList {
      var child: Node? = parent.firstChild
      while (child != null) {
        if (child is Element) add(child)
        child = child.nextSibling
      }
    }

  private fun normalizeEntry(
    feedId: String,
    feedName: String,
    feedUrl: String,
    rawTitle: String,
    rawLink: String,
    rawComments: String,
    rawDate: Long,
    html: String,
    summaryHtml: String,
    rawImage: String,
    rawTags: List<String>,
    rawAuthor: String,
  ): NewsArticle {
    var title = cleanWhitespace(rawTitle)
    if (title.contains('&') || title.contains('<')) {
      title = cleanWhitespace(Jsoup.parse(title).text())
    }
    if (title.isBlank()) title = "Untitled story"

    val baseDocUrl = safeUrl(feedUrl)
    val link = resolveSafeUrl(rawLink, baseDocUrl)
    var imageUrl = resolveSafeUrl(rawImage, link.ifBlank { baseDocUrl })
    val isHackerNews =
      feedId == "hn" || html.contains("Comments URL:", ignoreCase = true)

    val paragraphs: List<String>
    val excerpt: String
    val discussionUrl: String?
    val tags: List<String>

    if (isHackerNews) {
      val combinedHtml = html.ifBlank { summaryHtml }
      val plain = cleanWhitespace(Jsoup.parse(combinedHtml).text())
      val points =
        Regex("Points:\\s*(\\d+)", RegexOption.IGNORE_CASE)
          .find(plain)
          ?.groupValues
          ?.get(1)
          ?.toIntOrNull()
      val comments =
        Regex("#\\s*Comments:\\s*(\\d+)", RegexOption.IGNORE_CASE)
          .find(plain)
          ?.groupValues
          ?.get(1)
          ?.toIntOrNull()
      val commentsLink =
        Regex("Comments URL:\\s*<a[^>]+href=['\"]([^'\"]+)['\"]", RegexOption.IGNORE_CASE)
          .find(combinedHtml)
          ?.groupValues
          ?.get(1)
          ?.replace("&amp;", "&")
          ?.let { safeUrl(it) }
          ?.takeIf { it.isNotBlank() }
          ?: safeUrl(rawComments).takeIf { it.isNotBlank() }

      val parts =
        listOfNotNull(
          points?.let { plural(it, "point", "points") },
          comments?.let { plural(it, "comment", "comments") },
        )
      excerpt = if (parts.isNotEmpty()) parts.joinToString(" · ") else "Discussion on Hacker News"
      paragraphs = emptyList()
      discussionUrl = commentsLink
      val hostTag = extractHost(link).ifBlank { "news.ycombinator.com" }
      tags = (listOf(hostTag) + topicTags(title)).distinct().take(3)
    } else {
      discussionUrl = null
      val htmlBase = link.ifBlank { baseDocUrl }
      val parsedHtml = if (html.isNotBlank()) Jsoup.parse(html, htmlBase) else null
      if (parsedHtml != null) {
        if (imageUrl.isBlank()) {
          for (img in parsedHtml.select("img[src]")) {
            val w = img.attr("width").trim()
            val h = img.attr("height").trim()
            if (w == "1" || h == "1" || w == "0" || h == "0") continue
            val candidate = resolveSafeUrl(img.absUrl("src").ifBlank { img.attr("src") }, htmlBase)
            if (candidate.isNotBlank()) {
              imageUrl = candidate
              break
            }
          }
        }
        parsedHtml.select("script, style, figcaption, iframe, noscript").remove()
        val blocks =
          parsedHtml
            .select("p, li, h2, h3, h4, blockquote")
            .filter { el ->
              el.parents().none { p ->
                p.tagName() in setOf("p", "li", "h2", "h3", "h4", "blockquote")
              }
            }
            .map { cleanWhitespace(it.text()) }
            .filter { it.isNotBlank() }
        val fallbackParas =
          if (blocks.isEmpty()) {
            parsedHtml.select("br").append(" \u2029 ")
            val bodyWithBreaks =
              parsedHtml.body().text()
                .split('\u2029')
                .map { cleanWhitespace(it) }
                .filter { it.isNotBlank() }
            if (bodyWithBreaks.isNotEmpty()) {
              bodyWithBreaks
            } else {
              val bodyText = cleanWhitespace(parsedHtml.body().text())
              if (bodyText.isNotBlank()) listOf(bodyText) else emptyList()
            }
          } else {
            blocks
          }
        paragraphs =
          fallbackParas
            .filter { p ->
              !Regex("^the post .* appeared first on", RegexOption.IGNORE_CASE).containsMatchIn(p) &&
                !Regex(
                  "^(continue reading|read more|read the full|related:?)\\b",
                  RegexOption.IGNORE_CASE,
                ).containsMatchIn(p) &&
                p.length > 1
            }
            .take(40)
      } else {
        paragraphs = emptyList()
      }

      val summaryClean =
        if (summaryHtml.isNotBlank()) {
          cleanWhitespace(Jsoup.parse(summaryHtml).text())
            .replace(Regex("the post .* appeared first on .*$", RegexOption.IGNORE_CASE), "")
            .trim()
        } else {
          ""
        }
      val baseExcerpt = if (summaryClean.length > 30) summaryClean else paragraphs.joinToString(" ")
      excerpt = truncateAtWord(baseExcerpt, 220)
      tags = buildTags(rawTags, title, excerpt)
    }

    if (imageUrl.startsWith("http://")) {
      imageUrl = "https://" + imageUrl.removePrefix("http://")
    }

    val id = djb2Hash(link.ifBlank { feedId + title })
    return NewsArticle(
      id = id,
      sourceId = feedId,
      source = feedName,
      title = title,
      excerpt = excerpt,
      paragraphs = paragraphs,
      link = link,
      publishedAt = rawDate,
      imageUrl = imageUrl,
      tags = tags,
      author = cleanWhitespace(rawAuthor).take(80),
      discussionUrl = discussionUrl,
    )
  }

  private fun topicTags(text: String): List<String> =
    TOPICS.filter { (_, regex) -> regex.containsMatchIn(text) }.map { it.first }

  private fun buildTags(rawCategories: List<String>, title: String, excerpt: String): List<String> {
    val out = mutableListOf<String>()
    val seen = mutableSetOf<String>()
    fun addTag(raw: String) {
      val cleaned = cleanWhitespace(raw)
      val key = cleaned.lowercase(Locale.ROOT)
      if (cleaned.isEmpty() || cleaned.length > 24 || GENERIC_TAGS.matches(cleaned) || !seen.add(key)) {
        return
      }
      out.add(cleaned)
    }
    rawCategories.forEach(::addTag)
    if (out.size < 2) {
      topicTags("$title $excerpt").forEach(::addTag)
    }
    return out.take(3)
  }

  fun safeUrl(raw: String?): String {
    val s = raw?.trim().orEmpty()
    if (s.isEmpty()) return ""
    val normalized =
      runCatching {
        val uri = URI(s)
        val scheme = uri.scheme?.lowercase(Locale.US)
        if ((scheme == "http" || scheme == "https") && !uri.host.isNullOrBlank()) {
          uri.toASCIIString()
        } else {
          ""
        }
      }.getOrDefault("")
    if (normalized.isNotEmpty()) return normalized
    return s.replace(" ", "%20").toHttpUrlOrNull()?.toString().orEmpty()
  }

  private fun resolveSafeUrl(raw: String?, baseUrl: String): String {
    val direct = safeUrl(raw)
    if (direct.isNotEmpty()) return direct
    val s = raw?.trim().orEmpty()
    if (s.isEmpty() || baseUrl.isBlank()) return ""
    return runCatching {
      val resolved = URI(baseUrl).resolve(s)
      safeUrl(resolved.toASCIIString())
    }.getOrDefault("")
  }

  fun extractHost(url: String): String {
    if (url.isBlank()) return ""
    return runCatching {
      URI(url).host.orEmpty().removePrefix("www.")
    }.getOrDefault("")
  }

  fun djb2Hash(input: String): String {
    var h = 5381
    for (ch in input) {
      h = ((h shl 5) + h + ch.code)
    }
    return (h.toUInt()).toString(36)
  }

  fun cleanWhitespace(text: String?): String =
    text?.replace(Regex("\\s+"), " ")?.trim().orEmpty()

  private fun truncateAtWord(text: String, maxLen: Int): String {
    val s = cleanWhitespace(text)
    if (s.length <= maxLen) return s
    val slice = s.take(maxLen)
    val lastSpace = slice.lastIndexOf(' ')
    val base = if (lastSpace > maxLen * 0.6) slice.take(lastSpace) else slice
    return base.replace(Regex("[,.;:\\-–—\\s]+$"), "") + "…"
  }

  private fun plural(n: Int, one: String, many: String): String =
    "$n ${if (n == 1) one else many}"

  private fun parseDateMillis(raw: String): Long {
    val cleaned = cleanWhitespace(raw)
    if (cleaned.isBlank()) return 0L
    // Normalize micro/nanosecond ISO fractional seconds to 3-digit millis and "UT" suffix to "UTC"
    val normalized =
      cleaned
        .replace(Regex("\\.(\\d{3})\\d+"), ".$1")
        .replace(Regex("\\s+UT$"), " UTC")
    for (pattern in DATE_FORMATS) {
      runCatching {
        val sdf =
          SimpleDateFormat(pattern, Locale.US).apply {
            isLenient = true
            timeZone = TimeZone.getTimeZone("UTC")
          }
        val parsed = sdf.parse(normalized)
        if (parsed != null) return parsed.time
      }
    }
    return 0L
  }
}
