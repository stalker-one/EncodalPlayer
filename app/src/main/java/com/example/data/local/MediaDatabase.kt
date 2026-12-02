package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
  entities = [MediaEntryEntity::class, PlaylistEntity::class, PlaylistMediaCrossRef::class],
  version = 1,
  exportSchema = false,
)
abstract class MediaDatabase : RoomDatabase() {
  abstract fun mediaDao(): MediaDao

  companion object {
    @Volatile private var instance: MediaDatabase? = null

    fun getInstance(context: Context): MediaDatabase {
      return instance
        ?: synchronized(this) {
          instance
            ?: Room.databaseBuilder(
                context.applicationContext,
                MediaDatabase::class.java,
                "encodal_player.db",
              )
              .build()
              .also { instance = it }
        }
    }
  }
}
