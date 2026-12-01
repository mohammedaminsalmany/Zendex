package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.model.NewsArticle
import org.json.JSONArray

@Entity(tableName = "cached_articles")
data class CachedArticleEntity(
  @PrimaryKey val id: String,
  val sourceId: String,
  val source: String,
  val title: String,
  val excerpt: String,
  val paragraphsJson: String,
  val link: String,
  val publishedAt: Long,
  val imageUrl: String,
  val tagsJson: String,
  val author: String,
  val discussionUrl: String?,
  val cachedAt: Long,
)

@Entity(tableName = "saved_articles")
data class SavedArticleEntity(
  @PrimaryKey val id: String,
  val sourceId: String,
  val source: String,
  val title: String,
  val excerpt: String,
  val paragraphsJson: String,
  val link: String,
  val publishedAt: Long,
  val imageUrl: String,
  val tagsJson: String,
  val author: String,
  val discussionUrl: String?,
  val savedAt: Long,
)

@Entity(tableName = "read_articles")
data class ReadArticleEntity(
  @PrimaryKey val id: String,
  val readAt: Long,
)

@Entity(tableName = "custom_feeds")
data class CustomFeedEntity(
  @PrimaryKey val id: String,
  val name: String,
  val url: String,
  val createdAt: Long,
)

object ArticleSerializer {
  fun encodeStringList(list: List<String>): String =
    JSONArray(list).toString()

  fun decodeStringList(json: String): List<String> {
    if (json.isBlank()) return emptyList()
    return runCatching {
      val array = JSONArray(json)
      List(array.length()) { index -> array.optString(index, "") }.filter { it.isNotEmpty() }
    }.getOrDefault(emptyList())
  }
}

fun CachedArticleEntity.toDomain(): NewsArticle =
  NewsArticle(
    id = id,
    sourceId = sourceId,
    source = source,
    title = title,
    excerpt = excerpt,
    paragraphs = ArticleSerializer.decodeStringList(paragraphsJson),
    link = link,
    publishedAt = publishedAt,
    imageUrl = imageUrl,
    tags = ArticleSerializer.decodeStringList(tagsJson),
    author = author,
    discussionUrl = discussionUrl,
  )

fun NewsArticle.toCachedEntity(cachedAt: Long): CachedArticleEntity =
  CachedArticleEntity(
    id = id,
    sourceId = sourceId,
    source = source,
    title = title,
    excerpt = excerpt,
    paragraphsJson = ArticleSerializer.encodeStringList(paragraphs.take(40)),
    link = link,
    publishedAt = publishedAt,
    imageUrl = imageUrl,
    tagsJson = ArticleSerializer.encodeStringList(tags),
    author = author,
    discussionUrl = discussionUrl,
    cachedAt = cachedAt,
  )

fun SavedArticleEntity.toDomain(): NewsArticle =
  NewsArticle(
    id = id,
    sourceId = sourceId,
    source = source,
    title = title,
    excerpt = excerpt,
    paragraphs = ArticleSerializer.decodeStringList(paragraphsJson),
    link = link,
    publishedAt = publishedAt,
    imageUrl = imageUrl,
    tags = ArticleSerializer.decodeStringList(tagsJson),
    author = author,
    discussionUrl = discussionUrl,
  )

fun NewsArticle.toSavedEntity(savedAt: Long): SavedArticleEntity =
  SavedArticleEntity(
    id = id,
    sourceId = sourceId,
    source = source,
    title = title,
    excerpt = excerpt,
    paragraphsJson = ArticleSerializer.encodeStringList(paragraphs.take(40)),
    link = link,
    publishedAt = publishedAt,
    imageUrl = imageUrl,
    tagsJson = ArticleSerializer.encodeStringList(tags),
    author = author,
    discussionUrl = discussionUrl,
    savedAt = savedAt,
  )
