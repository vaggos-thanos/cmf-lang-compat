package dev.vaggos.cmflangcompat.packages

import org.junit.Assert.assertEquals
import org.junit.Test

class AppPickerRepositoryTest {
    @Test fun `merges deduplicates excludes sorts and searches`() {
        val source = object : AppPackageSource {
            override fun launcherPackages() = listOf(AppPackage("z.app", "Zulu"), AppPackage("a.app", "Alpha"), AppPackage("self", "Self"))
            override fun observedPackages() = listOf(AppPackage("z.app", "Different"), AppPackage("m.app", "Mail"))
        }
        val repository = AppPickerRepository(source, "self")
        assertEquals(listOf("a.app", "m.app", "z.app"), repository.apps().map { it.packageName })
        assertEquals(listOf("m.app"), repository.apps("mai").map { it.packageName })
    }
}
