package com.rootlocalghost.tacet.core.shizuku

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import dagger.hilt.android.qualifiers.ApplicationContext
import com.rootlocalghost.tacet.core.shizuku.model.InstalledPackageRaw
import com.rootlocalghost.tacet.core.shizuku.model.PackageActionType
import com.rootlocalghost.tacet.core.shizuku.model.PackageOperationResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ShizukuExecutor @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val shizukuManager: ShizukuManager,
) {
    companion object {
        private val PACKAGE_NAME_REGEX = Regex("^[a-zA-Z0-9_]+(\\.[a-zA-Z0-9_]+)+$")
        private const val USER_ZERO = "0"
    }

    internal fun isValidPackageName(packageName: String): Boolean =
        packageName.length in 3..256 && PACKAGE_NAME_REGEX.matches(packageName)

    suspend fun loadInstalledPackages(): List<InstalledPackageRaw> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val allFlag = PackageManager.MATCH_UNINSTALLED_PACKAGES or
            PackageManager.MATCH_DISABLED_COMPONENTS

        val packageInfos: List<PackageInfo> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getInstalledPackages(PackageManager.PackageInfoFlags.of(allFlag.toLong()))
        } else {
            @Suppress("DEPRECATION")
            pm.getInstalledPackages(allFlag)
        }

        // Cross-check currently installed packages for user 0 when privileged backend is active
        val activeUser0Packages = fetchActiveUser0Packages()

        packageInfos.mapNotNull { info ->
            val appInfo = info.applicationInfo ?: return@mapNotNull null
            val pkgName = info.packageName
            if (pkgName == context.packageName) return@mapNotNull null

            val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            val isUpdatedSystem = (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
            val isInstalledFlag = (appInfo.flags and ApplicationInfo.FLAG_INSTALLED) != 0
            val isInstalledUser0 = activeUser0Packages?.contains(pkgName) ?: isInstalledFlag

            val label = runCatching { appInfo.loadLabel(pm).toString() }
                .getOrDefault(pkgName)
                .ifBlank { pkgName }

            val versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                info.longVersionCode
            } else {
                @Suppress("DEPRECATION")
                info.versionCode.toLong()
            }

            InstalledPackageRaw(
                packageName = pkgName,
                appLabel = label,
                versionName = info.versionName.orEmpty().ifBlank { "—" },
                versionCode = versionCode,
                isSystemApp = isSystem,
                isUpdatedSystemApp = isUpdatedSystem,
                isEnabled = appInfo.enabled,
                isInstalledForUser0 = isInstalledUser0,
                apkPath = appInfo.sourceDir.orEmpty(),
                targetSdk = appInfo.targetSdkVersion,
                minSdk = appInfo.minSdkVersion,
                requestedPermissionsCount = 0,
            )
        }.sortedWith(compareBy<InstalledPackageRaw> { it.appLabel.lowercase() }.thenBy { it.packageName })
    }

    private suspend fun fetchActiveUser0Packages(): Set<String>? {
        if (!shizukuManager.privilegeStatus.value.isOperational) return null
        val result = shizukuManager.executePrivilegedCommand(
            listOf("pm", "list", "packages", "--user", USER_ZERO),
        )
        if (!result.isSuccess || result.stdout.isBlank()) return null
        return result.stdout
            .lineSequence()
            .mapNotNull { line -> line.removePrefix("package:").trim().takeIf { it.isNotEmpty() } }
            .toSet()
    }

    suspend fun uninstallForUser0(packageName: String): PackageOperationResult {
        if (!isValidPackageName(packageName)) {
            return PackageOperationResult.Failure(
                packageName = packageName,
                action = PackageActionType.UNINSTALL_USER_0,
                reason = "Invalid package identifier",
            )
        }
        val result = shizukuManager.executePrivilegedCommand(
            listOf("pm", "uninstall", "-k", "--user", USER_ZERO, packageName),
        )
        val combined = "${result.stdout}\n${result.stderr}".trim()
        return if (result.isSuccess || combined.contains("Success", ignoreCase = true)) {
            PackageOperationResult.Success(
                packageName = packageName,
                action = PackageActionType.UNINSTALL_USER_0,
                message = "Uninstalled for User 0",
            )
        } else {
            // Retry without -k in case package flags reject -k on certain OEM ROMs
            val retry = shizukuManager.executePrivilegedCommand(
                listOf("pm", "uninstall", "--user", USER_ZERO, packageName),
            )
            val retryOut = "${retry.stdout}\n${retry.stderr}".trim()
            if (retry.isSuccess || retryOut.contains("Success", ignoreCase = true)) {
                PackageOperationResult.Success(
                    packageName = packageName,
                    action = PackageActionType.UNINSTALL_USER_0,
                    message = "Uninstalled for User 0",
                )
            } else {
                PackageOperationResult.Failure(
                    packageName = packageName,
                    action = PackageActionType.UNINSTALL_USER_0,
                    reason = retryOut.ifBlank { combined.ifBlank { "pm uninstall failed" } },
                    exitCode = retry.exitCode,
                )
            }
        }
    }

    suspend fun reinstallForUser0(packageName: String): PackageOperationResult {
        if (!isValidPackageName(packageName)) {
            return PackageOperationResult.Failure(
                packageName = packageName,
                action = PackageActionType.REINSTALL_USER_0,
                reason = "Invalid package identifier",
            )
        }
        val result = shizukuManager.executePrivilegedCommand(
            listOf("cmd", "package", "install-existing", "--user", USER_ZERO, packageName),
        )
        val combined = "${result.stdout}\n${result.stderr}".trim()
        return if (result.isSuccess || combined.contains("installed for user", ignoreCase = true)) {
            PackageOperationResult.Success(
                packageName = packageName,
                action = PackageActionType.REINSTALL_USER_0,
                message = "Reinstalled for User 0",
            )
        } else {
            PackageOperationResult.Failure(
                packageName = packageName,
                action = PackageActionType.REINSTALL_USER_0,
                reason = combined.ifBlank { "install-existing failed" },
                exitCode = result.exitCode,
            )
        }
    }

    suspend fun disablePackage(packageName: String): PackageOperationResult {
        if (!isValidPackageName(packageName)) {
            return PackageOperationResult.Failure(
                packageName = packageName,
                action = PackageActionType.DISABLE_FREEZE,
                reason = "Invalid package identifier",
            )
        }
        val result = shizukuManager.executePrivilegedCommand(
            listOf("pm", "disable-user", "--user", USER_ZERO, packageName),
        )
        val combined = "${result.stdout}\n${result.stderr}".trim()
        return if (result.isSuccess || combined.contains("new state: disabled", ignoreCase = true)) {
            PackageOperationResult.Success(
                packageName = packageName,
                action = PackageActionType.DISABLE_FREEZE,
                message = "Disabled (frozen) for User 0",
            )
        } else {
            PackageOperationResult.Failure(
                packageName = packageName,
                action = PackageActionType.DISABLE_FREEZE,
                reason = combined.ifBlank { "pm disable-user failed" },
                exitCode = result.exitCode,
            )
        }
    }

    suspend fun enablePackage(packageName: String): PackageOperationResult {
        if (!isValidPackageName(packageName)) {
            return PackageOperationResult.Failure(
                packageName = packageName,
                action = PackageActionType.ENABLE_UNFREEZE,
                reason = "Invalid package identifier",
            )
        }
        val result = shizukuManager.executePrivilegedCommand(
            listOf("pm", "enable", packageName),
        )
        val combined = "${result.stdout}\n${result.stderr}".trim()
        return if (result.isSuccess || combined.contains("new state: enabled", ignoreCase = true)) {
            PackageOperationResult.Success(
                packageName = packageName,
                action = PackageActionType.ENABLE_UNFREEZE,
                message = "Enabled (unfrozen)",
            )
        } else {
            PackageOperationResult.Failure(
                packageName = packageName,
                action = PackageActionType.ENABLE_UNFREEZE,
                reason = combined.ifBlank { "pm enable failed" },
                exitCode = result.exitCode,
            )
        }
    }

    suspend fun dumpPackageRaw(packageName: String): String {
        if (!isValidPackageName(packageName)) return ""
        val result = shizukuManager.executePrivilegedCommand(
            listOf("dumpsys", "package", packageName),
        )
        return if (result.isSuccess) result.stdout else result.stderr
    }

    suspend fun getRequestedPermissionsCount(packageName: String): Int = withContext(Dispatchers.IO) {
        if (!isValidPackageName(packageName)) return@withContext 0
        runCatching {
            val pm = context.packageManager
            val flags = PackageManager.MATCH_UNINSTALLED_PACKAGES or PackageManager.GET_PERMISSIONS
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(flags.toLong()))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(packageName, flags)
            }
            info.requestedPermissions?.size ?: 0
        }.getOrDefault(0)
    }
}
