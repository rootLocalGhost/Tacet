package dev.tacet.debloater.core.shizuku

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.view.inputmethod.InputMethodManager
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.tacet.debloater.core.shizuku.model.CriticalSystemCategory
import dev.tacet.debloater.core.shizuku.model.DependencyGuardrailReport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DependencyGuardrailInspector @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val shizukuExecutor: ShizukuExecutor,
) {
    companion object {
        private val KNOWN_WEBVIEW_PACKAGES = setOf(
            "com.google.android.webview",
            "com.android.webview",
            "com.huawei.webview",
            "com.sec.android.app.webview",
        )

        private val KNOWN_TRICHROME_PACKAGES = setOf(
            "com.google.android.trichromelibrary",
            "com.android.trichromelibrary",
        )

        private val KNOWN_SYSTEM_UI_PACKAGES = setOf(
            "com.android.systemui",
        )

        private val KNOWN_INSTALLER_PACKAGES = setOf(
            "com.android.packageinstaller",
            "com.google.android.packageinstaller",
            "com.miui.packageinstaller",
            "com.samsung.android.packageinstaller",
        )

        private val KNOWN_CORE_PACKAGES = setOf(
            "android",
            "com.android.settings",
            "com.android.providers.settings",
            "com.android.shell",
            "com.android.phone",
            "com.android.providers.telephony",
        )
    }

    suspend fun inspect(
        packageName: String,
        uadDependencies: List<String> = emptyList(),
        uadNeededBy: List<String> = emptyList(),
        installedPackageNames: Set<String> = emptySet(),
    ): DependencyGuardrailReport = withContext(Dispatchers.IO) {
        val categories = detectCriticalCategories(packageName).toMutableSet()
        val rawDump = shizukuExecutor.dumpPackageRaw(packageName)

        var sharedUserId: String? = null
        val usesLibraries = mutableListOf<String>()
        val dependents = linkedSetOf<String>()

        if (rawDump.isNotBlank()) {
            val lines = rawDump.lineSequence().toList()
            var inDependenciesBlock = false

            for (rawLine in lines) {
                val trimmed = rawLine.trim()
                when {
                    trimmed.startsWith("sharedUser=") -> {
                        val parsedSharedUserId = trimmed.removePrefix("sharedUser=").trim()
                        sharedUserId = parsedSharedUserId
                        if (parsedSharedUserId.contains("android.uid.system")) {
                            categories += CriticalSystemCategory.CORE_FRAMEWORK
                        }
                    }

                    trimmed.startsWith("usesLibraries:") ||
                        trimmed.startsWith("usesOptionalLibraries:") ||
                        trimmed.startsWith("usesStaticLibraries:") -> {
                        val value = trimmed.substringAfter(":").trim()
                        if (value.isNotEmpty() && value != "null") {
                            usesLibraries += value
                        }
                    }

                    trimmed.startsWith("staticSharedLibName=") ||
                        trimmed.contains("trichrome", ignoreCase = true) -> {
                        if (trimmed.contains("trichrome", ignoreCase = true)) {
                            categories += CriticalSystemCategory.TRICHROME
                        }
                    }

                    trimmed.startsWith("packagesDependingOn") ||
                        trimmed.startsWith("reverseDependencies") ||
                        trimmed.startsWith("Known dependent packages") -> {
                        inDependenciesBlock = true
                    }

                    inDependenciesBlock -> {
                        if (trimmed.isEmpty() || trimmed.endsWith(":") && !trimmed.contains(".")) {
                            inDependenciesBlock = false
                        } else {
                            Regex("""([a-zA-Z0-9_]+(?:\.[a-zA-Z0-9_]+)+)""")
                                .find(trimmed)
                                ?.groupValues
                                ?.getOrNull(1)
                                ?.takeIf { it != packageName }
                                ?.let { dependents += it }
                        }
                    }
                }
            }
        }

        // Cross-check active system apps depending on static/shared libraries (e.g., Trichrome / WebView)
        if (packageName.contains("trichromelibrary", ignoreCase = true)) {
            dependents += findChromeOrWebViewDependents()
        }

        val normalizedNeededBy = uadNeededBy
            .map { it.trim() }
            .filter { it.isNotBlank() && it != packageName }
            .distinct()

        val installedNeededBy = normalizedNeededBy.filter { neededPkg ->
            if (installedPackageNames.isNotEmpty()) {
                neededPkg in installedPackageNames
            } else {
                isPackageInstalled(neededPkg)
            }
        }

        dependents += installedNeededBy

        val excerpt = rawDump
            .lineSequence()
            .filter { line ->
                val t = line.trim()
                t.startsWith("pkg=") ||
                    t.startsWith("versionCode=") ||
                    t.startsWith("sharedUser=") ||
                    t.startsWith("flags=") ||
                    t.startsWith("privateFlags=") ||
                    t.startsWith("usesLibraries:") ||
                    t.startsWith("usesStaticLibraries:")
            }
            .take(12)
            .joinToString("\n")

        DependencyGuardrailReport(
            packageName = packageName,
            isSystemCriticalProvider = categories.isNotEmpty(),
            criticalCategories = categories.toList(),
            dependentPackages = dependents.toList(),
            uadDependencies = uadDependencies.map { it.trim() }.filter { it.isNotBlank() }.distinct(),
            uadNeededBy = normalizedNeededBy,
            installedNeededBy = installedNeededBy,
            sharedUserId = sharedUserId,
            usesLibraries = usesLibraries.distinct(),
            rawExcerpt = excerpt,
        )
    }

    private fun detectCriticalCategories(packageName: String): Set<CriticalSystemCategory> {
        val result = linkedSetOf<CriticalSystemCategory>()

        if (packageName in KNOWN_WEBVIEW_PACKAGES || packageName.endsWith(".webview")) {
            result += CriticalSystemCategory.WEBVIEW
        }
        if (packageName in KNOWN_TRICHROME_PACKAGES || packageName.contains("trichromelibrary", ignoreCase = true)) {
            result += CriticalSystemCategory.TRICHROME
        }
        if (packageName in KNOWN_SYSTEM_UI_PACKAGES) {
            result += CriticalSystemCategory.SYSTEM_UI
        }
        if (packageName in KNOWN_INSTALLER_PACKAGES) {
            result += CriticalSystemCategory.PACKAGE_INSTALLER
        }
        if (packageName in KNOWN_CORE_PACKAGES) {
            result += CriticalSystemCategory.CORE_FRAMEWORK
        }

        // Check active Home Launchers
        val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val homeResolves = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.queryIntentActivities(
                homeIntent,
                PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong()),
            )
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.queryIntentActivities(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
        }
        if (homeResolves.any { it.activityInfo?.packageName == packageName }) {
            result += CriticalSystemCategory.LAUNCHER
        }

        // Check enabled Input Methods (keyboards)
        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        if (imm?.enabledInputMethodList?.any { it.packageName == packageName } == true) {
            result += CriticalSystemCategory.INPUT_METHOD
        }

        return result
    }

    private fun findChromeOrWebViewDependents(): List<String> {
        val candidates = listOf(
            "com.android.chrome",
            "com.google.android.webview",
            "com.android.webview",
        )
        return candidates.filter { isPackageInstalled(it) }
    }

    private fun isPackageInstalled(packageName: String): Boolean {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(packageName, 0)
            }
            true
        }.getOrDefault(false)
    }
}
