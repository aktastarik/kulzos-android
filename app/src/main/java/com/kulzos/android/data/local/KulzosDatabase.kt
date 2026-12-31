package com.kulzos.android.data.local

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase

@Entity(tableName = "feed_cache")
data class FeedCacheEntity(
    @PrimaryKey val key: String,
    val json: String,
    val savedAt: Long,
)

@Entity(tableName = "topic_cache")
data class TopicCacheEntity(
    @PrimaryKey val key: String,
    val json: String,
    val savedAt: Long,
)

@Entity(tableName = "author_cache")
data class AuthorCacheEntity(
    @PrimaryKey val slug: String,
    val json: String,
    val savedAt: Long,
)

@Entity(tableName = "home_cache")
data class HomeCacheEntity(
    @PrimaryKey val id: Int = 1,
    val json: String,
    val savedAt: Long,
)

@Dao
interface CacheDao {
    @Query("SELECT * FROM feed_cache WHERE `key` = :key LIMIT 1")
    suspend fun feed(key: String): FeedCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putFeed(entity: FeedCacheEntity)

    @Query("SELECT * FROM topic_cache WHERE `key` = :key LIMIT 1")
    suspend fun topic(key: String): TopicCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putTopic(entity: TopicCacheEntity)

    @Query("SELECT * FROM author_cache WHERE slug = :slug LIMIT 1")
    suspend fun author(slug: String): AuthorCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putAuthor(entity: AuthorCacheEntity)

    @Query("SELECT * FROM home_cache WHERE id = 1 LIMIT 1")
    suspend fun home(): HomeCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putHome(entity: HomeCacheEntity)
}

@Database(
    entities = [
        FeedCacheEntity::class,
        TopicCacheEntity::class,
        AuthorCacheEntity::class,
        HomeCacheEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class KulzosDatabase : RoomDatabase() {
    abstract fun cacheDao(): CacheDao
}
