package com.rootlocalghost.tacet.core.shizuku

import com.rootlocalghost.tacet.core.shizuku.model.CommandResult
import com.rootlocalghost.tacet.core.shizuku.model.CriticalSystemCategory
import com.rootlocalghost.tacet.core.shizuku.model.DependencyGuardrailReport
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PackageModelsAndGuardrailTest {

    @Test
    fun `requiresElevatedConfirmation returns true when system critical or dependents present`() {
        val safe = DependencyGuardrailReport(
            packageName = "com.facebook.katana",
            isSystemCriticalProvider = false,
            criticalCategories = emptyList(),
            dependentPackages = emptyList(),
            sharedUserId = null,
            usesLibraries = emptyList(),
            rawExcerpt = "",
        )
        assertFalse(safe.requiresElevatedConfirmation)

        val criticalCategory = safe.copy(
            criticalCategories = listOf(CriticalSystemCategory.WEBVIEW),
        )
        assertTrue(criticalCategory.requiresElevatedConfirmation)

        val withDependents = safe.copy(
            dependentPackages = listOf("com.android.chrome"),
        )
        assertTrue(withDependents.requiresElevatedConfirmation)

        val withInstalledNeededBy = safe.copy(
            uadNeededBy = listOf("com.android.settings"),
            installedNeededBy = listOf("com.android.settings"),
        )
        assertTrue(withInstalledNeededBy.requiresElevatedConfirmation)

        val systemFlagged = safe.copy(isSystemCriticalProvider = true)
        assertTrue(systemFlagged.requiresElevatedConfirmation)
    }

    @Test
    fun `CommandResult isSuccess reflects zero exit code only`() {
        assertTrue(CommandResult(0, "Success", "").isSuccess)
        assertFalse(CommandResult(1, "", "Error").isSuccess)
        assertFalse(CommandResult(-1, "", "Timeout").isSuccess)
    }

    @Test
    fun `package name validator rejects shell metacharacters and accepts valid package ids`() {
        val packageRegex = Regex("^[a-zA-Z0-9_]+(\\.[a-zA-Z0-9_]+)+$")
        fun isValid(pkg: String): Boolean = pkg.length in 3..256 && packageRegex.matches(pkg)

        assertTrue(isValid("com.android.systemui"))
        assertTrue(isValid("com.google.android.webview"))
        assertTrue(isValid("org.example.app_2"))

        assertFalse(isValid("android")) // single segment rejected by strict multi-segment pattern
        assertFalse(isValid("com.foo; rm -rf /"))
        assertFalse(isValid("com.foo && id"))
        assertFalse(isValid(""))
        assertFalse(isValid("../etc/passwd"))
    }
}
