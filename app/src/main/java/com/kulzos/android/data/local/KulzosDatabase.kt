package com.kulzos.android.data.local

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase

@Entity(tableName = "cached_documents")
data class CachedDocument(
    @PrimaryKey val key: String,
    val body: String,
    val storedAt: Long,
)

@Dao
interface CachedDocumentDao {
    @Query("SELECT * FROM cached_documents WHERE `key` = :key LIMIT 1")
    suspend fun get(key: String): CachedDocument?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(document: CachedDocument)

    @Query("DELETE FROM cached_documents WHERE storedAt < :olderThan")
    suspend fun deleteOlderThan(olderThan: Long)
}

@Database(entities = [CachedDocument::class], version = 1, exportSchema = false)
abstract class KulzosDatabase : RoomDatabase() {
    abstract fun documents(): CachedDocumentDao
}
