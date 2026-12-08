package com.shadow.system.data

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity
data class Player(
    @PrimaryKey val id: Int = 1,
    val name: String = "Игрок",
    val level: Int = 1,
    val xp: Int = 0,
    val points: Int = 0,
    val str: Int = 5,
    val agi: Int = 5,
    val intel: Int = 5,
    val vit: Int = 5
)

@Entity
data class Quest(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val category: String,
    val target: Int,
    val unit: String,
    val xp: Int,
    val day: Long,
    val isDone: Boolean = false,
    val isMain: Boolean = false
)

@Entity
data class History(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val time: Long,
    val title: String,
    val xp: Int
)

@Dao
interface GameDao {
    @Query("SELECT * FROM Player WHERE id = 1") fun player(): Flow<Player?>
    @Query("SELECT * FROM Player WHERE id = 1") suspend fun playerNow(): Player?
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun save(p: Player)

    @Query("SELECT * FROM Quest WHERE day = :day AND isMain = 0 ORDER BY id") fun daily(day: Long): Flow<List<Quest>>
    @Query("SELECT COUNT(*) FROM Quest WHERE day = :day AND isMain = 0") suspend fun dailyCount(day: Long): Int
    @Insert suspend fun addQuests(q: List<Quest>)
    @Query("SELECT * FROM Quest WHERE id = :id") suspend fun quest(id: Long): Quest?
    @Update suspend fun update(q: Quest)

    @Insert suspend fun addHistory(h: History)
    @Query("SELECT * FROM History ORDER BY time DESC LIMIT 50") fun history(): Flow<List<History>>
}

@Database(entities = [Player::class, Quest::class, History::class], version = 1, exportSchema = false)
abstract class AppDb : RoomDatabase() {
    abstract fun dao(): GameDao

    companion object {
        @Volatile private var inst: AppDb? = null
        fun get(c: Context): AppDb = inst ?: synchronized(this) {
            inst ?: Room.databaseBuilder(c.applicationContext, AppDb::class.java, "shadow.db")
                .fallbackToDestructiveMigration()
                .build().also { inst = it }
        }
    }
}
