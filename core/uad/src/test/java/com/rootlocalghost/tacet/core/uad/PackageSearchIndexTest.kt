package com.rootlocalghost.tacet.core.uad

import com.rootlocalghost.tacet.core.uad.model.DebloatPackageItem
import com.rootlocalghost.tacet.core.uad.model.FilterState
import com.rootlocalghost.tacet.core.uad.model.PackageFilterTab
import com.rootlocalghost.tacet.core.uad.model.PackageSortOrder
import com.rootlocalghost.tacet.core.uad.model.RemovalTier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PackageSearchIndexTest {

    private fun sampleItem(
        packageName: String,
        appLabel: String,
        tier: RemovalTier,
        category: String = "System",
        sourceName: String = "UAD-ng",
        labels: List<String> = emptyList(),
        isSystemApp: Boolean = true,
        isEnabled: Boolean = true,
        isInstalledForUser0: Boolean = true,
    ) = DebloatPackageItem(
        packageName = packageName,
        appLabel = appLabel,
        versionName = "1.0",
        versionCode = 1L,
        isSystemApp = isSystemApp,
        isUpdatedSystemApp = false,
        isEnabled = isEnabled,
        isInstalledForUser0 = isInstalledForUser0,
        apkPath = "/system/app/$packageName/base.apk",
        targetSdk = 35,
        minSdk = 26,
        requestedPermissionsCount = 0,
        removalTier = tier,
        listCategory = category,
        description = "",
        dependencies = emptyList(),
        neededBy = emptyList(),
        labels = labels,
        classifiedBySourceId = "src",
        classifiedBySourceName = sourceName,
    )

    private val samplePackages = listOf(
        sampleItem("com.google.android.gm", "Gmail", RemovalTier.RECOMMENDED, category = "Google"),
        sampleItem("com.google.android.apps.maps", "Google Maps", RemovalTier.ADVANCED, category = "Google"),
        sampleItem("com.rootlocalghost.rook", "Rook!", RemovalTier.DEVELOPER, category = "rootLocalGhost", sourceName = "rootLocalGhost Apps", labels = listOf("Open Source", "Developer"), isSystemApp = false),
        sampleItem("com.arca.expressive", "Arca", RemovalTier.DEVELOPER, category = "rootLocalGhost", sourceName = "rootLocalGhost Apps", labels = listOf("Archive", "Developer"), isSystemApp = false),
        sampleItem("com.example.unknown", "Mystery Tool", RemovalTier.UNKNOWN, isSystemApp = true),
        sampleItem("com.vendor.frozen", "Frozen Bloat", RemovalTier.RECOMMENDED, isEnabled = false),
        sampleItem("com.vendor.removed", "Removed App", RemovalTier.RECOMMENDED, isInstalledForUser0 = false),
    )

    @Test
    fun `multi-token and prefix narrowing search matches accurately`() {
        val index = PackageSearchIndex.build(samplePackages)

        val step1 = index.query(FilterState(searchQuery = "goo"))
        assertEquals(2, step1.filtered.size)

        val step2 = index.query(FilterState(searchQuery = "google maps"))
        assertEquals(listOf("com.google.android.apps.maps"), step2.filtered.map { it.packageName })

        // Backspace / cache hit path
        val cached = index.query(FilterState(searchQuery = "goo"))
        assertEquals(2, cached.filtered.size)
    }

    @Test
    fun `developer tier is neither recommended nor unclassified`() {
        val index = PackageSearchIndex.build(samplePackages)

        val allResult = index.query(FilterState(selectedTab = PackageFilterTab.ALL))
        assertEquals(1, allResult.unclassifiedCount)
        assertEquals(1, allResult.tabCounts[PackageFilterTab.RECOMMENDED])

        val recommended = index.query(FilterState(selectedTab = PackageFilterTab.RECOMMENDED))
        assertEquals(listOf("com.google.android.gm"), recommended.filtered.map { it.packageName })

        val developerOnly = index.query(FilterState(selectedRiskFilter = RemovalTier.DEVELOPER))
        assertEquals(setOf("com.rootlocalghost.rook", "com.arca.expressive"), developerOnly.filtered.map { it.packageName }.toSet())
    }

    @Test
    fun `developer tier parses from raw JSON values`() {
        assertEquals(RemovalTier.DEVELOPER, RemovalTier.fromRaw("Developer"))
        assertEquals(RemovalTier.DEVELOPER, RemovalTier.fromRaw(" developer_app "))
        assertEquals(RemovalTier.DEVELOPER, RemovalTier.fromRaw("trusted"))
    }

    @Test
    fun `pre-sorted orders match app name and package name`() {
        val index = PackageSearchIndex.build(samplePackages)

        val byPkg = index.query(FilterState(sortOrder = PackageSortOrder.PACKAGE_NAME))
        assertEquals("com.arca.expressive", byPkg.filtered.first().packageName)

        val byLabel = index.query(FilterState(sortOrder = PackageSortOrder.APP_NAME))
        assertEquals("Arca", byLabel.filtered.first().appLabel)
        assertTrue(byLabel.filtered.size == samplePackages.size)
    }
}
