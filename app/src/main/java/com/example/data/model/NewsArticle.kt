package com.example.data.model

import androidx.compose.runtime.Immutable

@Immutable
data class NewsArticle(
  val id: String,
  val sourceId: String,
  val source: String,
  val title: String,
  val excerpt: String,
  val paragraphs: List<String>,
  val link: String,
  val publishedAt: Long,
  val imageUrl: String,
  val tags: List<String>,
  val author: String,
  val discussionUrl: String? = null,
)
