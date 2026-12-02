package com.racerush.app.data.local.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/** Base de datos local (SQLite mediante Room). */
@Database(
    entities = [
        UserEntity::class,
        RaceResultEntity::class,
        ChampionshipEntity::class,
        ChampionshipRoundEntity::class,
        NotificationEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class RaceRushDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun raceResultDao(): RaceResultDao
    abstract fun championshipDao(): ChampionshipDao
    abstract fun notificationDao(): NotificationDao

    companion object {
        fun create(context: Context): RaceRushDatabase =
            Room.databaseBuilder(context.applicationContext, RaceRushDatabase::class.java, "racerush.db")
                .fallbackToDestructiveMigration()
                .build()
    }
}
