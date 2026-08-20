package dev.vaggos.cmflangcompat.data

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(entities = [NotificationCloneMapping::class, NotificationCloneCounter::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun notificationCloneDao(): NotificationCloneDao
}
