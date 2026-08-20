package dev.vaggos.cmflangcompat.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update

@Dao
interface NotificationCloneDao {
    @Query("SELECT * FROM notification_clone_mappings WHERE sourcePackage = :sourcePackage AND sourceKey = :sourceKey")
    suspend fun find(sourcePackage: String, sourceKey: String): NotificationCloneMapping?

    @Query("SELECT * FROM notification_clone_mappings WHERE cloneId = :cloneId")
    suspend fun findByCloneId(cloneId: Int): NotificationCloneMapping?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(mapping: NotificationCloneMapping)

    @Query("DELETE FROM notification_clone_mappings WHERE sourcePackage = :sourcePackage AND sourceKey = :sourceKey")
    suspend fun delete(sourcePackage: String, sourceKey: String): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun initializeCounter(counter: NotificationCloneCounter): Long

    @Query("SELECT * FROM notification_clone_counters WHERE id = 1")
    suspend fun counter(): NotificationCloneCounter

    @Update
    suspend fun updateCounter(counter: NotificationCloneCounter)
}
