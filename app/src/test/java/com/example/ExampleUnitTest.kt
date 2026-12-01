package com.example

import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import com.example.data.model.FeedSource
import com.example.data.model.NewsArticle
import com.example.data.remote.FeedFetcher
import com.example.data.remote.RssParser
import com.example.util.TextDirectionUtils
import java.nio.charset.Charset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
  @Test
  fun rssParser_parsesRss2ItemAndTopicTags() {
    val xml =
      """
      <?xml version="1.0" encoding="UTF-8"?>
      <rss version="2.0" xmlns:content="http://purl.org/rss/1.0/modules/content/">
        <channel>
          <title>Tech Example</title>
          <item>
            <title>OpenAI launches new coding agent for developers</title>
            <link>https://example.com/openai-agent</link>
            <pubDate>Sun, 29 Nov 2026 08:00:00 GMT</pubDate>
            <description><![CDATA[<p>Developers can now automate workflows with a new agent.</p>]]></description>
          </item>
        </channel>
      </rss>
      """.trimIndent()

    val feed = FeedSource(id = "test", name = "Tech Example", url = "https://example.com/feed", isEnabled = true)
    val parsed = RssParser.parse(xml, feed)

    assertEquals("Tech Example", parsed.feedTitle)
    assertEquals(1, parsed.items.size)
    val article = parsed.items.first()
    assertEquals("OpenAI launches new coding agent for developers", article.title)
    assertEquals("https://example.com/openai-agent", article.link)
    assertTrue(article.tags.contains("AI"))
    assertEquals(1, article.paragraphs.size)
  }

  @Test
  fun rssParser_parsesAtomFeedAndAuthor() {
    val xml =
      """
      <?xml version="1.0" encoding="UTF-8"?>
      <feed xmlns="http://www.w3.org/2005/Atom">
        <title>The Verge</title>
        <entry>
          <title>Apple reveals new M-series MacBook</title>
          <link rel="alternate" type="text/html" href="https://www.theverge.com/macbook-test"/>
          <published>2026-11-29T07:30:00Z</published>
          <author><name>Nilay Patel</name></author>
          <content type="html">&lt;p&gt;Apple announced a faster laptop today.&lt;/p&gt;</content>
        </entry>
      </feed>
      """.trimIndent()

    val feed = FeedSource(id = "verge", name = "The Verge", url = "https://www.theverge.com/rss/index.xml", isEnabled = true)
    val parsed = RssParser.parse(xml, feed)

    assertEquals(1, parsed.items.size)
    val article = parsed.items.first()
    assertEquals("Nilay Patel", article.author)
    assertEquals("https://www.theverge.com/macbook-test", article.link)
    assertTrue(article.tags.contains("Apple"))
    assertTrue(article.publishedAt > 0L)
  }

  @Test
  fun rssParser_parsesHackerNewsDiscussionMetadata() {
    val xml =
      """
      <?xml version="1.0" encoding="UTF-8"?>
      <rss version="2.0">
        <channel>
          <title>Hacker News</title>
          <item>
            <title>Show HN: Fast local RSS parser</title>
            <link>https://news.ycombinator.com/item?id=123</link>
            <description><![CDATA[
              <p>Article URL: <a href="https://example.org/rss">https://example.org/rss</a></p>
              <p>Comments URL: <a href="https://news.ycombinator.com/item?id=123">https://news.ycombinator.com/item?id=123</a></p>
              <p>Points: 245</p>
              <p># Comments: 64</p>
            ]]></description>
          </item>
        </channel>
      </rss>
      """.trimIndent()

    val feed = FeedSource(id = "hn", name = "Hacker News", url = "https://hnrss.org/frontpage?points=150", isEnabled = true)
    val parsed = RssParser.parse(xml, feed)

    assertEquals(1, parsed.items.size)
    val article = parsed.items.first()
    assertEquals("245 points · 64 comments", article.excerpt)
    assertEquals("https://news.ycombinator.com/item?id=123", article.discussionUrl)
  }

  @Test
  fun rssParser_parsesMicrosecondIsoDateAndRelativeImagesSkippingPixels() {
    val xml =
      """
      <?xml version="1.0" encoding="UTF-8"?>
      <feed xmlns="http://www.w3.org/2005/Atom">
        <title>Test Atom</title>
        <entry>
          <title>Microsecond Timestamp Story</title>
          <link rel="alternate" href="https://example.org/posts/1"/>
          <published>2026-11-30T08:15:23.123456Z</published>
          <content type="html"><![CDATA[
            <img src="/pixel.gif" width="1" height="1"/>
            <img src="/images/cover.jpg" width="800" height="450"/>
            <p>Body paragraph here.</p>
          ]]></content>
        </entry>
      </feed>
      """.trimIndent()

    val feed = FeedSource(id = "atom_test", name = "Test Atom", url = "https://example.org/feed.xml", isEnabled = true)
    val parsed = RssParser.parse(xml, feed)

    assertEquals(1, parsed.items.size)
    val article = parsed.items.first()
    assertEquals("https://example.org/images/cover.jpg", article.imageUrl)
    // 2026-11-30T08:15:23.123Z == 1796026523123L
    assertEquals(1796026523123L, article.publishedAt)
  }

  @Test
  fun textDirectionUtils_handlesRtlMixedAndComplexScripts() {
    val persianMixed = "OpenAI مدل جدید هوش مصنوعی را معرفی کرد"
    assertTrue(TextDirectionUtils.isRtlText(persianMixed))
    assertTrue(TextDirectionUtils.hasComplexScript(persianMixed))
    assertEquals(TextDirection.Rtl, TextDirectionUtils.textDirectionFor(persianMixed))
    assertEquals(TextAlign.Right, TextDirectionUtils.textAlignFor(persianMixed))
    assertEquals(LayoutDirection.Rtl, TextDirectionUtils.layoutDirectionFor(true))

    val englishWithArabicWord = "New study examines the Arabic word سلام in linguistics"
    assertFalse(TextDirectionUtils.isRtlText(englishWithArabicWord))
    assertEquals(TextDirection.Ltr, TextDirectionUtils.textDirectionFor(englishWithArabicWord))
    assertEquals(TextAlign.Left, TextDirectionUtils.textAlignFor(englishWithArabicWord))

    val japanese = "新しい人工知能モデルが発表されました"
    assertFalse(TextDirectionUtils.isRtlText(japanese))
    assertTrue(TextDirectionUtils.hasComplexScript(japanese))
    assertEquals(TextDirection.Ltr, TextDirectionUtils.textDirectionFor(japanese))
    assertEquals("新", TextDirectionUtils.firstDisplaySymbol(japanese))
  }

  @Test
  fun feedFetcher_decodesXmlEncodingAndDeduplicatesMultilingualTitles() {
    val arabicXml =
      "<?xml version=\"1.0\" encoding=\"windows-1256\"?>" +
        "<rss version=\"2.0\"><channel><title>أخبار التقنية</title>" +
        "<item><title>إطلاق نموذج جديد للذكاء الاصطناعي</title>" +
        "<link>https://example.com/news/1</link>" +
        "<description>الفقرة الأولى&lt;br/&gt;الفقرة الثانية</description>" +
        "</item></channel></rss>"
    val encodedBytes = arabicXml.toByteArray(Charset.forName("windows-1256"))
    val decoded = FeedFetcher.decodeXmlBytes(encodedBytes)
    val feed = FeedSource(id = "ar", name = "", url = "https://example.com/rss", isEnabled = true)
    val parsed = RssParser.parse(decoded, feed)

    assertEquals("أخبار التقنية", parsed.feedTitle)
    assertEquals(1, parsed.items.size)
    assertEquals(2, parsed.items.first().paragraphs.size)

    val cjk1 =
      NewsArticle(
        id = "cjk1",
        sourceId = "s1",
        source = "TechJP",
        title = "新しい半導体工場が日本に完成しました",
        excerpt = "",
        paragraphs = emptyList(),
        link = "https://example.jp/1",
        publishedAt = 2000L,
        imageUrl = "",
        tags = emptyList(),
        author = "",
      )
    val cjk2 =
      cjk1.copy(
        id = "cjk2",
        sourceId = "s2",
        title = "新しい半導体工場が日本に完成しました！",
        publishedAt = 1000L,
      )
    val merged = FeedFetcher.mergeAndSort(listOf(cjk1, cjk2))
    assertEquals(1, merged.size)
  }
}
