package io.github.poudigne.twinstall.tracking

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/** The default release channel. Channels are recorded but not exposed yet: every app has only this one. */
const val DEFAULT_CHANNEL = "stable"

/**
 * What Twinstall installed for a package (app-tracking spec, "Tracked installs"): the channel and
 * release, and the version code Android reported right after the install. Used to decide updates
 * without parsing version strings, and only while the installed version code still matches.
 */
@Entity(tableName = "tracked_installs")
data class TrackedInstall(
    @PrimaryKey val packageName: String,
    val appId: String,
    val channel: String = DEFAULT_CHANNEL,
    val tag: String,
    val assetUrl: String,
    val sha256: String? = null,
    /** Epoch milliseconds, when the source published it. */
    val publishedAt: Long? = null,
    val versionCode: Long,
    val installedAt: Long,
)

@Dao
interface TrackedInstallDao {
    @Query("SELECT * FROM tracked_installs")
    fun observeAll(): Flow<List<TrackedInstall>>

    @Query("SELECT * FROM tracked_installs")
    suspend fun all(): List<TrackedInstall>

    @Upsert
    suspend fun upsert(install: TrackedInstall)

    @Query("DELETE FROM tracked_installs WHERE packageName = :packageName")
    suspend fun delete(packageName: String)
}

@Database(entities = [TrackedInstall::class], version = 1, exportSchema = false)
abstract class TwinstallDatabase : RoomDatabase() {
    abstract fun trackedInstalls(): TrackedInstallDao

    companion object {
        fun create(context: Context): TwinstallDatabase =
            Room.databaseBuilder(context, TwinstallDatabase::class.java, "twinstall.db").build()
    }
}
