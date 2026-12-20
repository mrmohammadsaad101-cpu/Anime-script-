package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey val id: String,
    val title: String,
    val sourceText: String,
    val sourceFileName: String?,
    val scenesJson: String,
    val updatedAtMillis: Long
)

@Entity(tableName = "custom_assets")
data class CustomAssetEntity(
    @PrimaryKey val key: String, // "character:<id>" or "background:<id>"
    val kind: String,
    val assetId: String,
    val displayName: String,
    val accentHex: String?,
    val filePath: String,
    val isCustomSlot: Boolean,
    val updatedAtMillis: Long,
    val blueprintJson: String? = null
)

@Dao
interface ProjectDao {
    @Query("SELECT * FROM projects ORDER BY updatedAtMillis DESC")
    fun observeAll(): Flow<List<ProjectEntity>>

    @Query("SELECT * FROM projects WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ProjectEntity?

    @Query("SELECT COUNT(*) FROM projects")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(project: ProjectEntity)

    @Query("DELETE FROM projects WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface CustomAssetDao {
    @Query("SELECT * FROM custom_assets ORDER BY updatedAtMillis ASC")
    fun observeAll(): Flow<List<CustomAssetEntity>>

    @Query("SELECT * FROM custom_assets WHERE `key` = :key LIMIT 1")
    suspend fun getByKey(key: String): CustomAssetEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(asset: CustomAssetEntity)

    @Query("DELETE FROM custom_assets WHERE `key` = :key")
    suspend fun deleteByKey(key: String)
}

@Database(
    entities = [ProjectEntity::class, CustomAssetEntity::class],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun projectDao(): ProjectDao
    abstract fun customAssetDao(): CustomAssetDao

    companion object {
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE custom_assets ADD COLUMN blueprintJson TEXT")
            }
        }

        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "animescript2d.db"
                ).addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
