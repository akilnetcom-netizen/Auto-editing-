package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface RenderedClipDao {
    @Query("SELECT * FROM rendered_clips ORDER BY createdAtMillis DESC")
    fun observeAll(): Flow<List<RenderedClipEntity>>

    @Query("SELECT * FROM rendered_clips WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): RenderedClipEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(clip: RenderedClipEntity): Long

    @Query("UPDATE rendered_clips SET galleryUri = :galleryUri WHERE id = :id")
    suspend fun updateGalleryUri(id: Long, galleryUri: String)

    @Query("DELETE FROM rendered_clips WHERE id = :id")
    suspend fun deleteById(id: Long)
}
