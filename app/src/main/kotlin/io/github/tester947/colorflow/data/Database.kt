package io.github.tester947.colorflow.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "level_result")
data class LevelResult(@PrimaryKey val level: Int, val stars: Int, val bestMoves: Int)

@Entity(tableName = "daily_result")
data class DailyResult(@PrimaryKey val epochDay: Long, val stars: Int, val bestMoves: Int)

/** Settings and items. There is only ever one row. */
@Entity(tableName = "player")
data class Player(
    @PrimaryKey val id: Int = 0,
    val hints: Int = STARTING_HINTS,
    val theme: String = "CLASSIC",
    val sound: Boolean = true,
    val haptics: Boolean = true,
    val letters: Boolean = false,
    val pro: Boolean = false,
) {
    companion object {
        const val STARTING_HINTS = 3
    }
}

@Dao
abstract class GameDao {
    @Query("SELECT * FROM level_result")
    abstract fun levelResults(): Flow<List<LevelResult>>

    @Query("SELECT * FROM daily_result")
    abstract fun dailyResults(): Flow<List<DailyResult>>

    @Query("SELECT * FROM player WHERE id = 0")
    abstract fun player(): Flow<Player?>

    @Query("SELECT * FROM level_result WHERE level = :level")
    abstract suspend fun levelResult(level: Int): LevelResult?

    @Query("SELECT * FROM daily_result WHERE epochDay = :epochDay")
    abstract suspend fun dailyResult(epochDay: Long): DailyResult?

    @Query("SELECT * FROM player WHERE id = 0")
    abstract suspend fun currentPlayer(): Player?

    @Upsert
    abstract suspend fun save(result: LevelResult)

    @Upsert
    abstract suspend fun save(result: DailyResult)

    @Upsert
    abstract suspend fun save(player: Player)

    @Query("DELETE FROM level_result")
    abstract suspend fun clearLevels()

    @Query("DELETE FROM daily_result")
    abstract suspend fun clearDailies()

    /** Keeps the best stars and the fewest moves, which may come from different attempts. */
    @Transaction
    open suspend fun recordLevel(level: Int, stars: Int, moves: Int) {
        val old = levelResult(level)
        save(LevelResult(level, maxOf(stars, old?.stars ?: 0), minOf(moves, old?.bestMoves ?: moves)))
    }

    @Transaction
    open suspend fun recordDaily(epochDay: Long, stars: Int, moves: Int) {
        val old = dailyResult(epochDay)
        save(DailyResult(epochDay, maxOf(stars, old?.stars ?: 0), minOf(moves, old?.bestMoves ?: moves)))
    }

    @Transaction
    open suspend fun updatePlayer(change: (Player) -> Player) {
        save(change(currentPlayer() ?: Player()))
    }

    /** Takes a hint if there is one. */
    @Transaction
    open suspend fun spendHint(): Boolean {
        val player = currentPlayer() ?: Player()
        if (player.pro) return true
        if (player.hints <= 0) return false
        save(player.copy(hints = player.hints - 1))
        return true
    }

    @Transaction
    open suspend fun resetProgress() {
        clearLevels()
        clearDailies()
    }
}

@Database(entities = [LevelResult::class, DailyResult::class, Player::class], version = 1)
abstract class GameDatabase : RoomDatabase() {
    abstract fun dao(): GameDao

    companion object {
        fun open(context: Context): GameDatabase =
            Room.databaseBuilder(context, GameDatabase::class.java, "color-flow.db").build()
    }
}
