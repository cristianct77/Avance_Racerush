package com.racerush.app.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(user: UserEntity): Long

    @Update
    suspend fun update(user: UserEntity)

    @Query("SELECT * FROM users WHERE email = :email LIMIT 1")
    suspend fun findByEmail(email: String): UserEntity?

    @Query("SELECT * FROM users WHERE id = :id")
    suspend fun findById(id: Long): UserEntity?

    @Query("SELECT * FROM users WHERE id = :id")
    fun observeById(id: Long): Flow<UserEntity?>
}

@Dao
interface RaceResultDao {
    @Insert
    suspend fun insert(result: RaceResultEntity): Long

    @Query("SELECT * FROM race_results WHERE userId = :userId ORDER BY timestamp DESC")
    fun observeByUser(userId: Long): Flow<List<RaceResultEntity>>

    @Query("SELECT MIN(timeMs) FROM race_results WHERE userId = :userId AND trackId = :trackId")
    suspend fun bestTime(userId: Long, trackId: Int): Long?

    @Query(
        """
        SELECT u.name AS player, r.carId AS carId, MIN(r.timeMs) AS timeMs
        FROM race_results r INNER JOIN users u ON u.id = r.userId
        WHERE r.trackId = :trackId
        GROUP BY r.userId
        ORDER BY timeMs ASC
        LIMIT :limit
        """
    )
    suspend fun topTimes(trackId: Int, limit: Int): List<LocalBestTime>
}

@Dao
interface ChampionshipDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(championship: ChampionshipEntity)

    @Query("SELECT * FROM championships WHERE userId = :userId")
    suspend fun get(userId: Long): ChampionshipEntity?

    @Query("SELECT * FROM championships WHERE userId = :userId")
    fun observe(userId: Long): Flow<ChampionshipEntity?>

    @Insert
    suspend fun insertRound(round: ChampionshipRoundEntity)

    @Query("SELECT * FROM championship_rounds WHERE userId = :userId AND season = :season ORDER BY roundIndex")
    suspend fun rounds(userId: Long, season: Int): List<ChampionshipRoundEntity>

    @Query("SELECT * FROM championship_rounds WHERE userId = :userId ORDER BY roundIndex")
    fun observeRounds(userId: Long): Flow<List<ChampionshipRoundEntity>>
}

@Dao
interface NotificationDao {
    @Insert
    suspend fun insert(notification: NotificationEntity): Long

    @Query("SELECT * FROM notifications WHERE userId = :userId ORDER BY timestamp DESC, id DESC LIMIT 100")
    fun observe(userId: Long): Flow<List<NotificationEntity>>

    @Query("SELECT COUNT(*) FROM notifications WHERE userId = :userId AND `read` = 0")
    fun observeUnread(userId: Long): Flow<Int>

    @Query("UPDATE notifications SET `read` = 1 WHERE userId = :userId")
    suspend fun markAllRead(userId: Long)

    @Query("DELETE FROM notifications WHERE userId = :userId")
    suspend fun clear(userId: Long)
}
