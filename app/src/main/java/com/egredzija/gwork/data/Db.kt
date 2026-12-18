package com.egredzija.gwork.data

import android.content.Context
import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "calendars")
data class CalendarEntity(
    @PrimaryKey val id: String,           // racun|googleCalendarId
    val accountId: String,
    val gId: String,
    val summary: String,
    val color: Long,
    val accessRole: String,
    val primary: Boolean,
    @ColumnInfo(defaultValue = "[]") val defaultReminders: String = "[]",   // minute (popup)
)

@Entity(tableName = "events")
data class EventEntity(
    @PrimaryKey val key: String,          // racun|kalendar|eventId
    val calendarId: String,               // racun|kalendar (= CalendarEntity.id)
    val accountId: String,
    val gCalendarId: String,
    val eventId: String,
    val title: String,
    val description: String,
    val location: String,
    val startMs: Long,
    val endMs: Long,
    val allDay: Boolean,
    val status: String,
    val selfResponse: String?,            // accepted / tentative / declined / needsAction / null
    val organizerName: String,
    val organizerSelf: Boolean,
    val attendeesJson: String,
    val attachmentsJson: String,
    val meetLink: String,
    val htmlLink: String,
    val updated: String,
    val keyword: String?,                 // prva pronađena ključna riječ
    @ColumnInfo(defaultValue = "default") val reminders: String = "default", // "default" ili JSON minuta
    val colorId: String? = null,          // Googleova boja događaja (1–11)
)

@Entity(tableName = "reminders")
data class LocalReminder(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val eventKey: String,
    val triggerAt: Long,
    val label: String,
    val note: String = "",
    val files: String = "[]",             // JSON popis putanja lokalnih datoteka
)

@Entity(tableName = "keyword_hits")
data class KeywordHit(
    @PrimaryKey val eventKey: String,
    val word: String,
    val title: String,
    val startMs: Long,
    val foundAt: Long,
)

/** Novost iz sinkronizacije (novi događaj, promjena, pozivnica…) za prozor „Novosti”. */
@Entity(tableName = "news")
data class NewsItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val kind: String,
    val title: String,
    val text: String,
    val eventKey: String?,
    val at: Long,
    val seen: Boolean = false,
    /** Račun (mail) na koji se novost odnosi. */
    val account: String? = null,
)

@Dao
interface NewsDao {
    @Query("SELECT * FROM news ORDER BY at DESC, id DESC LIMIT 60")
    fun recent(): Flow<List<NewsItem>>

    @Query("SELECT COUNT(*) FROM news WHERE seen = 0")
    fun unseenCount(): Flow<Int>

    @Query("SELECT * FROM news WHERE seen = 0 AND at >= :since ORDER BY at DESC, id DESC")
    suspend fun unseenSince(since: Long): List<NewsItem>

    @Insert
    suspend fun insert(n: NewsItem)

    @Query("UPDATE news SET seen = 1 WHERE id IN (:ids)")
    suspend fun markSeen(ids: List<Long>)

    @Query("UPDATE news SET seen = 1")
    suspend fun markAllSeen()

    @Query("DELETE FROM news")
    suspend fun clear()

    @Query("DELETE FROM news WHERE id IN (:ids)")
    suspend fun deleteIds(ids: List<Long>)

    @Query("DELETE FROM news WHERE at < :before")
    suspend fun prune(before: Long)
}

@Dao
interface CalendarDao {
    @Query("SELECT * FROM calendars ORDER BY `primary` DESC, summary")
    fun all(): Flow<List<CalendarEntity>>

    @Query("SELECT * FROM calendars")
    suspend fun allNow(): List<CalendarEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(list: List<CalendarEntity>)

    @Query("DELETE FROM calendars WHERE id NOT IN (:keep)")
    suspend fun deleteOthers(keep: List<String>)

    @Query("DELETE FROM calendars WHERE accountId = :acc")
    suspend fun deleteAccount(acc: String)

    @Query("DELETE FROM calendars")
    suspend fun clear()
}

@Dao
interface EventDao {
    @Query("SELECT * FROM events WHERE status != 'cancelled' AND endMs > :from AND startMs < :to ORDER BY allDay DESC, startMs")
    fun between(from: Long, to: Long): Flow<List<EventEntity>>

    @Query("SELECT * FROM events WHERE status != 'cancelled' AND endMs > :from AND startMs < :to ORDER BY startMs")
    suspend fun search(from: Long, to: Long): List<EventEntity>

    @Query("SELECT * FROM events WHERE `key` = :key")
    fun byKey(key: String): Flow<EventEntity?>

    @Query("SELECT * FROM events WHERE `key` = :key")
    suspend fun byKeyNow(key: String): EventEntity?

    @Query("SELECT * FROM events WHERE calendarId = :cal AND endMs > :from AND startMs < :to")
    suspend fun inWindow(cal: String, from: Long, to: Long): List<EventEntity>

    @Query("SELECT * FROM events WHERE status != 'cancelled' AND startMs > :from AND startMs < :to")
    suspend fun startingBetween(from: Long, to: Long): List<EventEntity>

    @Query("DELETE FROM events WHERE `key` = :key")
    suspend fun deleteKey(key: String)

    @Query("SELECT COUNT(*) FROM events")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(list: List<EventEntity>)

    @Query("DELETE FROM events WHERE calendarId = :cal AND endMs > :from AND startMs < :to")
    suspend fun deleteWindow(cal: String, from: Long, to: Long)

    @Transaction
    suspend fun replaceWindow(cal: String, from: Long, to: Long, list: List<EventEntity>) {
        deleteWindow(cal, from, to)
        upsert(list)
    }

    @Query("DELETE FROM events WHERE calendarId NOT IN (:keep)")
    suspend fun deleteCalendarsNotIn(keep: List<String>)

    @Query("DELETE FROM events WHERE accountId = :acc")
    suspend fun deleteAccount(acc: String)

    @Query("DELETE FROM events")
    suspend fun clear()
}

@Dao
interface ReminderDao {
    @Query("SELECT * FROM reminders WHERE eventKey = :key ORDER BY triggerAt")
    fun forEvent(key: String): Flow<List<LocalReminder>>

    @Query("SELECT * FROM reminders WHERE triggerAt > :now")
    suspend fun upcoming(now: Long): List<LocalReminder>

    @Query("SELECT DISTINCT eventKey FROM reminders WHERE triggerAt > :now")
    fun activeKeys(now: Long): Flow<List<String>>

    @Query("SELECT * FROM reminders WHERE id = :id")
    suspend fun byId(id: Long): LocalReminder?

    @Insert
    suspend fun insert(r: LocalReminder): Long

    @Query("DELETE FROM reminders WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface KeywordDao {
    @Query("SELECT * FROM keyword_hits ORDER BY foundAt DESC LIMIT 30")
    fun recent(): Flow<List<KeywordHit>>

    @Query("SELECT eventKey FROM keyword_hits")
    suspend fun keys(): List<String>

    @Query("SELECT * FROM keyword_hits")
    suspend fun allNow(): List<KeywordHit>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(list: List<KeywordHit>)

    @Query("DELETE FROM keyword_hits")
    suspend fun clear()
}

/** Čuva osobne podsjetnike pri nadogradnji s 0.1.10. */
val MIGRATION_3_4 = object : androidx.room.migration.Migration(3, 4) {
    override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE calendars ADD COLUMN defaultReminders TEXT NOT NULL DEFAULT '[]'")
        db.execSQL("ALTER TABLE events ADD COLUMN reminders TEXT NOT NULL DEFAULT 'default'")
    }
}

val MIGRATION_4_5 = object : androidx.room.migration.Migration(4, 5) {
    override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS `news` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `kind` TEXT NOT NULL, `title` TEXT NOT NULL, `text` TEXT NOT NULL, `eventKey` TEXT, `at` INTEGER NOT NULL, `seen` INTEGER NOT NULL)")
    }
}

val MIGRATION_6_7 = object : androidx.room.migration.Migration(6, 7) {
    override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE news ADD COLUMN account TEXT")
    }
}

val MIGRATION_5_6 = object : androidx.room.migration.Migration(5, 6) {
    override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE events ADD COLUMN colorId TEXT")
    }
}

@Database(
    entities = [CalendarEntity::class, EventEntity::class, LocalReminder::class, KeywordHit::class, NewsItem::class],
    version = 7,
    exportSchema = false,
)
abstract class AppDb : RoomDatabase() {
    abstract fun calendars(): CalendarDao
    abstract fun events(): EventDao
    abstract fun reminders(): ReminderDao
    abstract fun keywords(): KeywordDao
    abstract fun news(): NewsDao

    companion object {
        fun create(context: Context): AppDb =
            Room.databaseBuilder(context, AppDb::class.java, "gwork.db")
                .addMigrations(MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7)
                .fallbackToDestructiveMigration()
                .build()
    }
}
