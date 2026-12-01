package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface ZendexDao {
  @Query("SELECT * FROM cached_articles ORDER BY publishedAt DESC")
  fun observeCachedArticles(): Flow<List<CachedArticleEntity>>

  @Query("SELECT MAX(cachedAt) FROM cached_articles")
  fun observeLastCachedAt(): Flow<Long?>

  @Query("DELETE FROM cached_articles")
  suspend fun clearCachedArticles()

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertCachedArticles(articles: List<CachedArticleEntity>)

  @Transaction
  suspend fun replaceCachedArticles(articles: List<CachedArticleEntity>) {
    clearCachedArticles()
    insertCachedArticles(articles)
  }

  @Query("SELECT * FROM saved_articles ORDER BY savedAt DESC")
  fun observeSavedArticles(): Flow<List<SavedArticleEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertSavedArticle(article: SavedArticleEntity)

  @Query("DELETE FROM saved_articles WHERE id = :id")
  suspend fun deleteSavedArticle(id: String)

  @Query("SELECT id FROM read_articles")
  fun observeReadIds(): Flow<List<String>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun markRead(entity: ReadArticleEntity)

  @Query(
    "DELETE FROM read_articles WHERE id NOT IN (SELECT id FROM read_articles ORDER BY readAt DESC LIMIT 800)"
  )
  suspend fun pruneReadArticles()

  @Query("SELECT * FROM custom_feeds ORDER BY createdAt ASC")
  fun observeCustomFeeds(): Flow<List<CustomFeedEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertCustomFeed(feed: CustomFeedEntity)

  @Query("UPDATE custom_feeds SET name = :name WHERE id = :id")
  suspend fun renameCustomFeed(id: String, name: String)

  @Query("DELETE FROM custom_feeds WHERE id = :id")
  suspend fun deleteCustomFeed(id: String)

  @Query("DELETE FROM cached_articles WHERE sourceId = :sourceId")
  suspend fun deleteCachedBySource(sourceId: String)
}
