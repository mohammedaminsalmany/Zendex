package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.FeedSource
import com.example.data.remote.RssParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `app name matches Zendex`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Zendex", appName)
  }

  @Test
  fun `rss parser extracts standard item and topic tags`() {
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

    assertEquals(1, parsed.items.size)
    val article = parsed.items.first()
    assertEquals("OpenAI launches new coding agent for developers", article.title)
    assertEquals("https://example.com/openai-agent", article.link)
    assertTrue(article.tags.contains("AI"))
    assertEquals(1, article.paragraphs.size)
  }
}
