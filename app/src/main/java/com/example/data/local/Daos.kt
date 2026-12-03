package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface GameDao {
    @Query("SELECT * FROM games ORDER BY isFavorite DESC, lastPlayedAt DESC, id ASC")
    fun observeAllGames(): Flow<List<GameEntity>>

    @Query("SELECT * FROM games WHERE id = :id")
    suspend fun getGameById(id: Long): GameEntity?

    @Query("SELECT * FROM games WHERE fileUri = :uri LIMIT 1")
    suspend fun getGameByFileUri(uri: String): GameEntity?

    @Query("SELECT * FROM games")
    suspend fun getAllGamesSnapshot(): List<GameEntity>

    @Query("SELECT COUNT(*) FROM games")
    suspend fun countGames(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGame(game: GameEntity): Long

    @Update
    suspend fun updateGame(game: GameEntity)

    @Query("DELETE FROM games WHERE id = :id")
    suspend fun deleteGameById(id: Long)

    @Query("DELETE FROM games WHERE isBuiltInHomebrew = 1")
    suspend fun deleteBuiltInGames()
}

@Dao
interface GpuDriverDao {
    @Query("SELECT * FROM gpu_drivers ORDER BY isActive DESC, isBuiltIn DESC, installedAt DESC")
    fun observeAllDrivers(): Flow<List<GpuDriverEntity>>

    @Query("SELECT * FROM gpu_drivers WHERE isActive = 1 LIMIT 1")
    fun observeActiveDriver(): Flow<GpuDriverEntity?>

    @Query("SELECT COUNT(*) FROM gpu_drivers")
    suspend fun countDrivers(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDriver(driver: GpuDriverEntity): Long

    @Query("UPDATE gpu_drivers SET isActive = 0")
    suspend fun clearAllActive()

    @Query("UPDATE gpu_drivers SET isActive = 1 WHERE id = :driverId")
    suspend fun markActive(driverId: Long)

    @Transaction
    suspend fun setActiveDriver(driverId: Long) {
        clearAllActive()
        markActive(driverId)
    }

    @Query("DELETE FROM gpu_drivers WHERE id = :id AND isBuiltIn = 0")
    suspend fun deleteCustomDriver(id: Long)
}

@Dao
interface TouchLayoutDao {
    @Query("SELECT * FROM touch_layouts ORDER BY isActive DESC, id ASC")
    fun observeAllLayouts(): Flow<List<TouchLayoutEntity>>

    @Query("SELECT * FROM touch_layouts WHERE isActive = 1 LIMIT 1")
    fun observeActiveLayout(): Flow<TouchLayoutEntity?>

    @Query("SELECT COUNT(*) FROM touch_layouts")
    suspend fun countLayouts(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLayout(layout: TouchLayoutEntity): Long

    @Update
    suspend fun updateLayout(layout: TouchLayoutEntity)

    @Query("UPDATE touch_layouts SET isActive = 0")
    suspend fun clearAllActive()

    @Query("UPDATE touch_layouts SET isActive = 1 WHERE id = :layoutId")
    suspend fun markActive(layoutId: Long)

    @Transaction
    suspend fun setActiveLayout(layoutId: Long) {
        clearAllActive()
        markActive(layoutId)
    }

    @Query("DELETE FROM touch_layouts WHERE id = :id")
    suspend fun deleteLayout(id: Long)
}
