package com.example.myapplication.model

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [FurnitureEntity::class, RoomEntity::class],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun furnitureDao(): FurnitureDao
    abstract fun roomDao(): RoomDao

    suspend fun ensureDefaultRoom(defaultName: String = "내 원룸"): RoomEntity {
        val existing = roomDao().getAllRoomsOnce()
        if (existing.isNotEmpty()) return existing.first()
        val defaultRoom = RoomEntity(
            name = defaultName,
            widthCm = 350f,
            depthCm = 350f,
            doorWall = WallSide.BOTTOM.key,
            doorOffsetRatio = 0.2f,
            windowWall = WallSide.TOP.key,
            windowOffsetRatio = 0.5f
        )
        val insertedId = roomDao().insertRoom(defaultRoom).toInt()
        return defaultRoom.copy(id = insertedId)
    }

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS room_table (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        widthCm REAL NOT NULL,
                        depthCm REAL NOT NULL,
                        doorWall TEXT NOT NULL,
                        doorOffsetRatio REAL NOT NULL,
                        windowWall TEXT NOT NULL,
                        windowOffsetRatio REAL NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "INSERT INTO room_table (id, name, widthCm, depthCm, doorWall, doorOffsetRatio, windowWall, windowOffsetRatio, createdAt) " +
                        "VALUES (1, '내 원룸', 350.0, 350.0, 'BOTTOM', 0.2, 'TOP', 0.5, ${System.currentTimeMillis()})"
                )
                db.execSQL("ALTER TABLE furniture_table ADD COLUMN roomId INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE furniture_table ADD COLUMN rotationDeg INTEGER NOT NULL DEFAULT 0")
            }
        }

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "roomfit_database"
                )
                    .addMigrations(MIGRATION_1_2)
                    .fallbackToDestructiveMigration()
                    .fallbackToDestructiveMigrationOnDowngrade()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
