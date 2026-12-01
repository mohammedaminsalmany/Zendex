package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
  entities = [
    CachedArticleEntity::class,
    SavedArticleEntity::class,
    ReadArticleEntity::class,
    CustomFeedEntity::class,
  ],
  version = 1,
  exportSchema = false,
)
abstract class ZendexDatabase : RoomDatabase() {
  abstract fun zendexDao(): ZendexDao

  companion object {
    @Volatile private var instance: ZendexDatabase? = null

    fun getInstance(context: Context): ZendexDatabase =
      instance
        ?: synchronized(this) {
          instance
            ?: Room.databaseBuilder(
                context.applicationContext,
                ZendexDatabase::class.java,
                "zendex.db",
              )
              .build()
              .also { instance = it }
        }
  }
}
