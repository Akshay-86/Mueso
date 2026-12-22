package com.akshay.musicplayer.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ListeningHistoryDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insert(entry: ListeningHistoryEntity): Long

    @Query("SELECT * FROM listening_history ORDER BY playedAtMs DESC, id DESC LIMIT :limit")
    fun observeRecent(limit: Int = 200): Flow<List<ListeningHistoryEntity>>

    @Query("SELECT * FROM listening_history ORDER BY playedAtMs DESC, id DESC LIMIT :limit")
    fun getRecent(limit: Int = 500): List<ListeningHistoryEntity>

    @Query("DELETE FROM listening_history WHERE id = :id")
    fun deleteById(id: Long): Int

    @Query("DELETE FROM listening_history WHERE playedAtMs < :cutoffMs")
    fun deleteOlderThan(cutoffMs: Long): Int

    @Query(
        "DELETE FROM listening_history WHERE id NOT IN (" +
            "SELECT id FROM listening_history ORDER BY playedAtMs DESC, id DESC LIMIT :maxRows" +
            ")"
    )
    fun trimToLimit(maxRows: Int = 1000): Int

    @Query("DELETE FROM listening_history")
    fun clearAll(): Int
}
