package mx.lia.app.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

/** Base de datos local del celular (funciona sin internet). El espejo en la nube está en backend/. */
@Entity(tableName = "saved_place")
data class PlaceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String, val lat: Double, val lng: Double, val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "alert_log")
data class AlertLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val at: Long, val text: String, val kind: String, val direction: String, val distanceM: Float,
    val urgent: Boolean, val falseAlarm: Boolean = false,
)

@Entity(tableName = "assistant_message")
data class MessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val at: Long, val fromUser: Boolean, val text: String,
)

@Entity(tableName = "trusted_contact")
data class ContactEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String, val phone: String?, val pairCode: String?, val canSeeLocation: Boolean = true, val canSeeCamera: Boolean = false,
)

@Entity(tableName = "route_history")
data class RouteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val startedAt: Long, val destination: String, val distanceM: Int, val durationS: Int, val finished: Boolean,
)

@Dao
interface PlaceDao {
    @Query("SELECT * FROM saved_place ORDER BY createdAt DESC") fun all(): Flow<List<PlaceEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsert(p: PlaceEntity): Long
    @Query("DELETE FROM saved_place WHERE id = :id") suspend fun delete(id: Long)
    @Query("SELECT * FROM saved_place WHERE lower(name) = lower(:name) LIMIT 1") suspend fun byName(name: String): PlaceEntity?
}

@Dao
interface AlertLogDao {
    @Query("SELECT * FROM alert_log ORDER BY at DESC LIMIT :n") fun recent(n: Int): Flow<List<AlertLogEntity>>
    @Insert suspend fun insert(a: AlertLogEntity): Long
    @Query("UPDATE alert_log SET falseAlarm = 1 WHERE id = :id") suspend fun markFalse(id: Long)
    @Query("DELETE FROM alert_log") suspend fun clear()
}

@Dao
interface MessageDao {
    @Query("SELECT * FROM assistant_message ORDER BY at ASC LIMIT 200") fun all(): Flow<List<MessageEntity>>
    @Insert suspend fun insert(m: MessageEntity): Long
    @Query("DELETE FROM assistant_message") suspend fun clear()
}

@Dao
interface ContactDao {
    @Query("SELECT * FROM trusted_contact ORDER BY name") fun all(): Flow<List<ContactEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsert(c: ContactEntity): Long
    @Query("DELETE FROM trusted_contact WHERE id = :id") suspend fun delete(id: Long)
}

@Dao
interface RouteDao {
    @Query("SELECT * FROM route_history ORDER BY startedAt DESC LIMIT 50") fun recent(): Flow<List<RouteEntity>>
    @Insert suspend fun insert(r: RouteEntity): Long
}

@Database(
    entities = [PlaceEntity::class, AlertLogEntity::class, MessageEntity::class, ContactEntity::class, RouteEntity::class],
    version = 1, exportSchema = false,
)
abstract class LiaDatabase : RoomDatabase() {
    abstract fun places(): PlaceDao
    abstract fun alerts(): AlertLogDao
    abstract fun messages(): MessageDao
    abstract fun contacts(): ContactDao
    abstract fun routes(): RouteDao
}
