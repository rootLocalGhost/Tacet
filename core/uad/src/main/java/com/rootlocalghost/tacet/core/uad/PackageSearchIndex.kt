package com.rootlocalghost.tacet.core.uad

import com.rootlocalghost.tacet.core.uad.model.DebloatPackageItem
import com.rootlocalghost.tacet.core.uad.model.FilterState
import com.rootlocalghost.tacet.core.uad.model.PackageFilterTab
import com.rootlocalghost.tacet.core.uad.model.PackageSortOrder
import com.rootlocalghost.tacet.core.uad.model.RemovalTier

/**
 * Pre-computed lowercase representation of a [DebloatPackageItem] so filtering and sorting
 * never allocate repeated lowercase strings on every keystroke.
 */
data class IndexedPackage(
    val item: DebloatPackageItem,
    val appLabelLower: String,
    val packageNameLower: String,
    val searchBlob: String,
) {
    fun matchesTokens(tokens: List<String>): Boolean {
        if (tokens.isEmpty()) return true
        for (i in tokens.indices) {
            if (!searchBlob.contains(tokens[i])) return false
        }
        return true
    }
}

data class PackageQueryResult(
    val filtered: List<DebloatPackageItem>,
    val tabCounts: Map<PackageFilterTab, Int>,
    val unclassifiedCount: Int,
)

private data class QueryCacheKey(
    val normalizedQuery: String,
    val selectedTab: PackageFilterTab,
    val selectedRiskFilter: RemovalTier?,
    val sortOrder: PackageSortOrder,
    val showSystemOnly: Boolean,
    val showUninstalledOrDisabled: Boolean,
    val showUncategorized: Boolean,
)

/**
 * In-memory pre-indexed package search engine with:
 * - Pre-lowercased app labels, package names, categories, sources, and labels.
 * - Pre-sorted index snapshots for instant ordering with zero repeated lowercase allocations.
 * - Prefix narrowing (extending a typed query scans only the previous candidate subset).
 * - Bounded LRU result cache so backspacing and tab switching return in O(1).
 */
class PackageSearchIndex(
    val entries: List<IndexedPackage>,
    private val maxCacheEntries: Int = 32,
) {
    private val byRiskOrder: List<IndexedPackage> = entries.sortedWith(
        compareBy<IndexedPackage> { it.item.removalTier.sortPriority }
            .thenBy { it.appLabelLower },
    )
    private val byAppNameOrder: List<IndexedPackage> = entries.sortedWith(
        compareBy<IndexedPackage> { it.appLabelLower }
            .thenBy { it.packageNameLower },
    )
    private val byPackageNameOrder: List<IndexedPackage> = entries.sortedBy { it.packageNameLower }

    private val queryCache = object : LinkedHashMap<QueryCacheKey, List<DebloatPackageItem>>(
        maxCacheEntries,
        0.75f,
        true,
    ) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<QueryCacheKey, List<DebloatPackageItem>>?): Boolean {
            return size > maxCacheEntries
        }
    }

    // Track last prefix candidates per non-query filter combination for incremental narrowing.
    private var lastBaseKey: QueryCacheKey? = null
    private var lastQuery: String = ""
    private var lastCandidates: List<IndexedPackage> = emptyList()

    // Cached tab counts keyed by (showSystemOnly, showUninstalledOrDisabled, showUncategorized, selectedRiskFilter).
    private data class ScopeKey(
        val showSystemOnly: Boolean,
        val showUninstalledOrDisabled: Boolean,
        val showUncategorized: Boolean,
        val selectedRiskFilter: RemovalTier?,
    )

    private val scopeStatsCache = HashMap<ScopeKey, Pair<Map<PackageFilterTab, Int>, Int>>()

    @Synchronized
    fun query(filters: FilterState): PackageQueryResult {
        val normalizedQuery = filters.searchQuery.trim().lowercase()
        val scopeKey = ScopeKey(
            showSystemOnly = filters.showSystemOnly,
            showUninstalledOrDisabled = filters.showUninstalledOrDisabled,
            showUncategorized = filters.showUncategorized,
            selectedRiskFilter = filters.selectedRiskFilter,
        )
        val (counts, unclassifiedCount) = scopeStatsCache.getOrPut(scopeKey) {
            computeScopeStats(filters)
        }

        val cacheKey = QueryCacheKey(
            normalizedQuery = normalizedQuery,
            selectedTab = filters.selectedTab,
            selectedRiskFilter = filters.selectedRiskFilter,
            sortOrder = filters.sortOrder,
            showSystemOnly = filters.showSystemOnly,
            showUninstalledOrDisabled = filters.showUninstalledOrDisabled,
            showUncategorized = filters.showUncategorized,
        )

        queryCache[cacheKey]?.let { cached ->
            return PackageQueryResult(
                filtered = cached,
                tabCounts = counts,
                unclassifiedCount = unclassifiedCount,
            )
        }

        val orderedBase = when (filters.sortOrder) {
            PackageSortOrder.RISK_TIER -> byRiskOrder
            PackageSortOrder.APP_NAME -> byAppNameOrder
            PackageSortOrder.PACKAGE_NAME -> byPackageNameOrder
        }

        val baseKeyWithoutQuery = cacheKey.copy(normalizedQuery = "")
        val sourceCandidates = if (
            normalizedQuery.isNotEmpty() &&
            lastBaseKey == baseKeyWithoutQuery &&
            lastQuery.isNotEmpty() &&
            normalizedQuery.startsWith(lastQuery)
        ) {
            lastCandidates
        } else {
            orderedBase.filter { indexed -> matchesNonQueryFilters(indexed.item, filters) }
        }

        val tokens = if (normalizedQuery.isEmpty()) {
            emptyList()
        } else {
            normalizedQuery.split(WHITESPACE_REGEX).filter { it.isNotEmpty() }
        }

        val matchedCandidates = if (tokens.isEmpty()) {
            sourceCandidates
        } else {
            sourceCandidates.filter { it.matchesTokens(tokens) }
        }

        lastBaseKey = baseKeyWithoutQuery
        lastQuery = normalizedQuery
        lastCandidates = matchedCandidates

        val items = matchedCandidates.map { it.item }
        queryCache[cacheKey] = items
        return PackageQueryResult(
            filtered = items,
            tabCounts = counts,
            unclassifiedCount = unclassifiedCount,
        )
    }

    private fun computeScopeStats(filters: FilterState): Pair<Map<PackageFilterTab, Int>, Int> {
        var allCount = 0
        var recommendedCount = 0
        var disabledCount = 0
        var uninstalledCount = 0
        var unclassifiedCount = 0

        for (i in entries.indices) {
            val item = entries[i].item
            if (filters.showSystemOnly && !item.isSystemApp) continue

            if (item.removalTier == RemovalTier.UNKNOWN) unclassifiedCount++

            val passesInstallState = filters.showUninstalledOrDisabled ||
                (item.isInstalledForUser0 && item.isEnabled)
            val passesClassification = filters.showUncategorized ||
                filters.selectedRiskFilter == RemovalTier.UNKNOWN ||
                item.removalTier != RemovalTier.UNKNOWN
            if (passesInstallState && passesClassification) {
                allCount++
            }

            if (item.removalTier == RemovalTier.RECOMMENDED && item.isInstalledForUser0 && item.isEnabled) {
                recommendedCount++
            }
            if (item.isInstalledForUser0 && !item.isEnabled) {
                disabledCount++
            }
            if (!item.isInstalledForUser0) {
                uninstalledCount++
            }
        }

        val counts = mapOf(
            PackageFilterTab.ALL to allCount,
            PackageFilterTab.RECOMMENDED to recommendedCount,
            PackageFilterTab.DISABLED to disabledCount,
            PackageFilterTab.UNINSTALLED to uninstalledCount,
        )
        return counts to unclassifiedCount
    }

    private fun matchesNonQueryFilters(item: DebloatPackageItem, filters: FilterState): Boolean {
        if (filters.showSystemOnly && !item.isSystemApp) return false
        val matchesTab = when (filters.selectedTab) {
            PackageFilterTab.ALL -> {
                val passesInstallState = filters.showUninstalledOrDisabled ||
                    (item.isInstalledForUser0 && item.isEnabled)
                val passesClassification = filters.showUncategorized ||
                    filters.selectedRiskFilter == RemovalTier.UNKNOWN ||
                    item.removalTier != RemovalTier.UNKNOWN
                passesInstallState && passesClassification
            }

            PackageFilterTab.RECOMMENDED ->
                item.removalTier == RemovalTier.RECOMMENDED && item.isInstalledForUser0 && item.isEnabled

            PackageFilterTab.DISABLED -> item.isInstalledForUser0 && !item.isEnabled

            PackageFilterTab.UNINSTALLED -> !item.isInstalledForUser0
        }
        if (!matchesTab) return false
        return filters.selectedRiskFilter == null || item.removalTier == filters.selectedRiskFilter
    }

    companion object {
        private val WHITESPACE_REGEX = Regex("\\s+")
        val EMPTY = PackageSearchIndex(emptyList())

        fun build(packages: List<DebloatPackageItem>): PackageSearchIndex {
            if (packages.isEmpty()) return EMPTY
            val indexed = packages.map { item ->
                val labelLower = item.appLabel.lowercase()
                val pkgLower = item.packageName.lowercase()
                val categoryLower = item.listCategory.lowercase()
                val sourceLower = item.classifiedBySourceName.lowercase()
                val labelsLower = if (item.labels.isEmpty()) {
                    ""
                } else {
                    item.labels.joinToString(" ") { it.lowercase() }
                }
                val tierLower = item.removalTier.label.lowercase()
                IndexedPackage(
                    item = item,
                    appLabelLower = labelLower,
                    packageNameLower = pkgLower,
                    searchBlob = "$labelLower $pkgLower $categoryLower $sourceLower $tierLower $labelsLower",
                )
            }
            return PackageSearchIndex(indexed)
        }
    }
}
