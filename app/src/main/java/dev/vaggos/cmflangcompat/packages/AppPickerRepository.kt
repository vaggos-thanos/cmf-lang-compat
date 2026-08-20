package dev.vaggos.cmflangcompat.packages

import android.content.Intent
import android.content.pm.PackageManager

data class AppPackage(val packageName: String, val label: String)

interface AppPackageSource {
    fun launcherPackages(): List<AppPackage>
    fun observedPackages(): List<AppPackage>
}

class AppPickerRepository(private val source: AppPackageSource, private val ownPackage: String) {
    fun apps(query: String = ""): List<AppPackage> =
        (source.launcherPackages() + source.observedPackages())
            .filterNot { it.packageName == ownPackage }
            .distinctBy { it.packageName }
            .filter { query.isBlank() || it.label.contains(query, true) || it.packageName.contains(query, true) }
            .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.label })
}

class AndroidAppPackageSource(
    private val packageManager: PackageManager,
    private val observed: () -> Set<String> = { emptySet() },
) : AppPackageSource {
    override fun launcherPackages(): List<AppPackage> {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return packageManager.queryIntentActivities(intent, PackageManager.MATCH_ALL).map {
            AppPackage(it.activityInfo.packageName, it.loadLabel(packageManager).toString())
        }
    }

    override fun observedPackages(): List<AppPackage> = observed().map { packageName ->
        val label = runCatching {
            packageManager.getApplicationLabel(packageManager.getApplicationInfo(packageName, 0)).toString()
        }.getOrDefault(packageName)
        AppPackage(packageName, label)
    }
}
