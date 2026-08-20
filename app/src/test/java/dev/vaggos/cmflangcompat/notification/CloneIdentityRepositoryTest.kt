package dev.vaggos.cmflangcompat.notification

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import dev.vaggos.cmflangcompat.data.AppDatabase
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CloneIdentityRepositoryTest {
    private lateinit var database: AppDatabase
    private lateinit var repository: CloneIdentityRepository

    @Before fun setUp() {
        database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), AppDatabase::class.java)
            .allowMainThreadQueries().build()
        repository = CloneIdentityRepository(database)
    }

    @After fun tearDown() = database.close()

    @Test fun `reuses mappings and avoids Java hash collisions`() = runTest {
        assertEquals(repository.getOrAllocate("pkg", "key"), repository.getOrAllocate("pkg", "key"))
        assertNotEquals(repository.getOrAllocate("pkg", "Aa").id, repository.getOrAllocate("pkg", "BB").id)
    }

    @Test fun `repository recreation preserves identity and removal is precise`() = runTest {
        val first = repository.getOrAllocate("pkg", "one")
        repository.getOrAllocate("pkg", "two")
        assertEquals(first, CloneIdentityRepository(database).find("pkg", "one"))
        assertEquals(first, repository.remove("pkg", "one"))
        assertNull(repository.find("pkg", "one"))
        assertNotEquals(null, repository.find("pkg", "two"))
    }
}
