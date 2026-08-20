package dev.vaggos.cmflangcompat.notification

import androidx.room.withTransaction
import dev.vaggos.cmflangcompat.data.AppDatabase
import dev.vaggos.cmflangcompat.data.NotificationCloneCounter
import dev.vaggos.cmflangcompat.data.NotificationCloneMapping

data class CloneIdentity(val id: Int, val tag: String)

class CloneIdentityRepository(private val database: AppDatabase) {
    private val dao = database.notificationCloneDao()

    suspend fun getOrAllocate(sourcePackage: String, sourceKey: String): CloneIdentity = database.withTransaction {
        dao.find(sourcePackage, sourceKey)?.identity() ?: run {
            dao.initializeCounter(NotificationCloneCounter())
            var candidate = dao.counter().nextId.coerceAtLeast(1)
            while (dao.findByCloneId(candidate) != null) candidate = if (candidate == Int.MAX_VALUE) 1 else candidate + 1
            val mapping = NotificationCloneMapping(
                sourcePackage,
                sourceKey,
                candidate,
                "cmf-lang-compat-clone-$candidate",
                System.currentTimeMillis(),
            )
            dao.insert(mapping)
            dao.updateCounter(NotificationCloneCounter(nextId = if (candidate == Int.MAX_VALUE) 1 else candidate + 1))
            mapping.identity()
        }
    }

    suspend fun find(sourcePackage: String, sourceKey: String): CloneIdentity? =
        dao.find(sourcePackage, sourceKey)?.identity()

    suspend fun remove(sourcePackage: String, sourceKey: String): CloneIdentity? = database.withTransaction {
        dao.find(sourcePackage, sourceKey)?.also { dao.delete(sourcePackage, sourceKey) }?.identity()
    }

    private fun NotificationCloneMapping.identity() = CloneIdentity(cloneId, cloneTag)
}
