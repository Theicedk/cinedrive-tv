package com.cinedrive.tv.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface MediaDao {

    @Query("SELECT * FROM media_items ORDER BY modifiedTime DESC, title ASC")
    fun observeAll(): Flow<List<MediaItemEntity>>

    @Query("SELECT * FROM media_items WHERE mediaType = 'MOVIE' ORDER BY modifiedTime DESC, title ASC")
    fun observeMovies(): Flow<List<MediaItemEntity>>

    @Query("SELECT * FROM media_items WHERE mediaType = 'MOVIE' AND is4K = 1 ORDER BY rating DESC, title ASC")
    fun observe4KMovies(): Flow<List<MediaItemEntity>>

    @Query("SELECT * FROM media_items WHERE mediaType = 'EPISODE' ORDER BY seriesTitle ASC, seasonNumber ASC, episodeNumber ASC")
    fun observeAllEpisodes(): Flow<List<MediaItemEntity>>

    @Query("SELECT * FROM media_items WHERE playbackPositionMs > 15000 AND watched = 0 ORDER BY lastWatchedAt DESC LIMIT 20")
    fun observeContinueWatching(): Flow<List<MediaItemEntity>>

    @Query("SELECT * FROM media_items WHERE driveFileId = :fileId LIMIT 1")
    fun observeById(fileId: String): Flow<MediaItemEntity?>

    @Query("SELECT * FROM media_items WHERE driveFileId = :fileId LIMIT 1")
    suspend fun getById(fileId: String): MediaItemEntity?

    @Query("SELECT * FROM media_items")
    suspend fun getAllSync(): List<MediaItemEntity>

    @Query("SELECT * FROM media_items WHERE mediaType = 'EPISODE' AND seriesTitle = :seriesTitle ORDER BY seasonNumber ASC, episodeNumber ASC")
    fun observeEpisodesForSeries(seriesTitle: String): Flow<List<MediaItemEntity>>

    @Query("SELECT * FROM media_items WHERE mediaType = 'EPISODE' AND seriesTitle = :seriesTitle ORDER BY seasonNumber ASC, episodeNumber ASC")
    suspend fun getEpisodesForSeriesSync(seriesTitle: String): List<MediaItemEntity>

    @Query("""
        SELECT * FROM media_items
        WHERE title LIKE '%' || :query || '%'
           OR seriesTitle LIKE '%' || :query || '%'
           OR fileName LIKE '%' || :query || '%'
           OR genres LIKE '%' || :query || '%'
        ORDER BY is4K DESC, rating DESC, title ASC
    """)
    fun search(query: String): Flow<List<MediaItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<MediaItemEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: MediaItemEntity)

    @Query("""
        UPDATE media_items
        SET playbackPositionMs = :positionMs,
            durationMs = CASE WHEN :durationMs > 0 THEN :durationMs ELSE durationMs END,
            watched = :watched,
            lastWatchedAt = :timestamp
        WHERE driveFileId = :fileId
    """)
    suspend fun updatePlaybackProgress(
        fileId: String,
        positionMs: Long,
        durationMs: Long,
        watched: Boolean,
        timestamp: Long = System.currentTimeMillis()
    )

    @Query("UPDATE media_items SET watched = :watched, playbackPositionMs = CASE WHEN :watched = 1 THEN 0 ELSE playbackPositionMs END WHERE driveFileId = :fileId")
    suspend fun setWatched(fileId: String, watched: Boolean)

    @Query("DELETE FROM media_items WHERE driveFileId NOT IN (:activeIds)")
    suspend fun deleteNotIn(activeIds: List<String>)

    @Query("DELETE FROM media_items")
    suspend fun clearAll()
}
