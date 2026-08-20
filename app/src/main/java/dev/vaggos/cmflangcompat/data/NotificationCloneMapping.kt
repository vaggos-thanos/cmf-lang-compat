package dev.vaggos.cmflangcompat.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "notification_clone_mappings",
    primaryKeys = ["sourcePackage", "sourceKey"],
    indices = [Index(value = ["cloneId"], unique = true)],
)
data class NotificationCloneMapping(
    val sourcePackage: String,
    val sourceKey: String,
    val cloneId: Int,
    val cloneTag: String,
    val updatedAt: Long,
)

@Entity(tableName = "notification_clone_counters")
data class NotificationCloneCounter(@PrimaryKey val id: Int = 1, val nextId: Int = 1)
