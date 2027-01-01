package com.rootlocalghost.tacet.core.uad

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import com.rootlocalghost.tacet.core.shizuku.DependencyGuardrailInspector
import com.rootlocalghost.tacet.core.shizuku.ShizukuExecutor
import com.rootlocalghost.tacet.core.shizuku.model.DependencyGuardrailReport
import com.rootlocalghost.tacet.core.shizuku.model.InstalledPackageRaw
import com.rootlocalghost.tacet.core.shizuku.model.PackageActionType
import com.rootlocalghost.tacet.core.shizuku.model.PackageOperationResult
import com.rootlocalghost.tacet.core.uad.db.DebloatPresetEntity
import com.rootlocalghost.tacet.core.uad.db.DefinitionSourceDao
import com.rootlocalghost.tacet.core.uad.db.DefinitionSourceEntity
import com.rootlocalghost.tacet.core.uad.db.PresetDao
import com.rootlocalghost.tacet.core.uad.db.RollbackSnapshotEntity
import com.rootlocalghost.tacet.core.uad.db.SnapshotDao
import com.rootlocalghost.tacet.core.uad.db.UadRuleDao
import com.rootlocalghost.tacet.core.uad.db.UadRuleEntity
import com.rootlocalghost.tacet.core.uad.model.DebloatPackageItem
import com.rootlocalghost.tacet.core.uad.model.DebloatPresetProfile
import com.rootlocalghost.tacet.core.uad.model.DefinitionSource
import com.rootlocalghost.tacet.core.uad.model.PackageRule
import com.rootlocalghost.tacet.core.uad.model.PresetPackageEntry
import com.rootlocalghost.tacet.core.uad.model.RemovalTier
import com.rootlocalghost.tacet.core.uad.model.RollbackSnapshotItem
import com.rootlocalghost.tacet.core.uad.model.RuleConflictPolicy
import com.rootlocalghost.tacet.core.uad.model.SnapshotExportBundle
import com.rootlocalghost.tacet.core.uad.model.SnapshotExportEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.io.File
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PackageRepository @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val shizukuExecutor: ShizukuExecutor,
    private val guardrailInspector: DependencyGuardrailInspector,
    private val definitionSourceDao: DefinitionSourceDao,
    private val uadRuleDao: UadRuleDao,
    private val snapshotDao: SnapshotDao,
    private val presetDao: PresetDao,
    private val uadJsonParser: UadJsonParser,
    private val remoteSyncClient: UadRemoteSyncClient,
    private val preferencesRepository: UserPreferencesRepository,
    private val json: Json,
) {
    private val installedRawFlow = MutableStateFlow<List<InstalledPackageRaw>>(emptyList())
    private val presetEntriesSerializer = ListSerializer(PresetPackageEntry.serializer())

    val definitionSourcesFlow: Flow<List<DefinitionSource>> =
        definitionSourceDao.observeAll().map { entities ->
            entities.map { entity ->
                DefinitionSource(
                    id = entity.id,
                    name = entity.name,
                    description = entity.description,
                    isBuiltIn = entity.isBuiltIn,
                    isEnabled = entity.isEnabled,
                    priority = entity.priority,
                    remoteUrl = entity.remoteUrl,
                    bundledAssetName = entity.bundledAssetName,
                    lastUpdatedEpochMs = entity.lastUpdatedEpochMs,
                    ruleCount = entity.ruleCount,
                    lastSyncError = entity.lastSyncError,
                )
            }
        }

    val packagesFlow: Flow<List<DebloatPackageItem>> = combine(
        installedRawFlow,
        uadRuleDao.observeAll(),
        definitionSourceDao.observeAll(),
        preferencesRepository.ruleConflictPolicy,
    ) { installed, allRules, sources, conflictPolicy ->
        val enabledSourcesById = sources
            .filter { it.isEnabled }
            .associateBy { it.id }

        val activeRules = allRules
            .asSequence()
            .filter { it.sourceId in enabledSourcesById }
            .map { entity ->
                val src = enabledSourcesById.getValue(entity.sourceId)
                PackageRule(
                    id = entity.packageName,
                    listCategory = entity.listCategory,
                    description = entity.description,
                    removalTier = RemovalTier.fromRaw(entity.removalTier),
                    dependencies = uadJsonParser.decodeStringList(entity.dependenciesJson),
                    neededBy = uadJsonParser.decodeStringList(entity.neededByJson),
                    labels = uadJsonParser.decodeStringList(entity.labelsJson),
                    sourceId = src.id,
                    sourceName = src.name,
                ) to src.priority
            }
            .toList()

        val rulesByPackage: Map<String, List<Pair<PackageRule, Int>>> =
            activeRules.groupBy { it.first.id }

        // Build bidirectional reverse lookup: if rule A declares dependency on B, B is neededBy A.
        val inferredNeededBy: Map<String, Set<String>> = buildMap<String, MutableSet<String>> {
            for ((rule, _) in activeRules) {
                for (dep in rule.dependencies) {
                    getOrPut(dep) { linkedSetOf() }.add(rule.id)
                }
            }
        }

        installed.map { raw ->
            val candidates = rulesByPackage[raw.packageName].orEmpty()
            val winner: PackageRule? = resolveWinningRule(candidates, conflictPolicy)

            val mergedDependencies = candidates
                .flatMap { it.first.dependencies }
                .distinct()

            val mergedNeededBy = (
                candidates.flatMap { it.first.neededBy } +
                    inferredNeededBy[raw.packageName].orEmpty()
                ).distinct()

            val mergedLabels = candidates
                .flatMap { it.first.labels }
                .distinct()

            DebloatPackageItem(
                packageName = raw.packageName,
                appLabel = raw.appLabel,
                versionName = raw.versionName,
                versionCode = raw.versionCode,
                isSystemApp = raw.isSystemApp,
                isUpdatedSystemApp = raw.isUpdatedSystemApp,
                isEnabled = raw.isEnabled,
                isInstalledForUser0 = raw.isInstalledForUser0,
                apkPath = raw.apkPath,
                targetSdk = raw.targetSdk,
                minSdk = raw.minSdk,
                requestedPermissionsCount = raw.requestedPermissionsCount,
                removalTier = winner?.removalTier ?: RemovalTier.UNKNOWN,
                listCategory = winner?.listCategory ?: if (raw.isSystemApp) "System" else "User",
                description = winner?.description.orEmpty(),
                dependencies = mergedDependencies,
                neededBy = mergedNeededBy,
                labels = mergedLabels,
                classifiedBySourceId = winner?.sourceId,
                classifiedBySourceName = winner?.sourceName ?: "Unclassified",
                matchingSources = candidates
                    .sortedBy { it.second }
                    .map { it.first.sourceName }
                    .distinct(),
            )
        }
    }.flowOn(Dispatchers.Default)

    private fun resolveWinningRule(
        candidates: List<Pair<PackageRule, Int>>,
        policy: RuleConflictPolicy,
    ): PackageRule? {
        if (candidates.isEmpty()) return null
        return when (policy) {
            RuleConflictPolicy.STRICTEST_TIER -> {
                candidates.minWithOrNull(
                    compareByDescending<Pair<PackageRule, Int>> { it.first.removalTier.riskSeverity }
                        .thenBy { it.second }
                        .thenBy { it.first.sourceName },
                )?.first
            }

            RuleConflictPolicy.SOURCE_PRIORITY -> {
                candidates.minWithOrNull(
                    compareBy<Pair<PackageRule, Int>> { it.second }
                        .thenByDescending { it.first.removalTier.riskSeverity }
                        .thenBy { it.first.sourceName },
                )?.first
            }
        }
    }

    val snapshotsFlow: Flow<List<RollbackSnapshotItem>> = snapshotDao.observeAll().map { entities ->
        entities.map { entity ->
            RollbackSnapshotItem(
                id = entity.id,
                packageName = entity.packageName,
                appLabel = entity.appLabel,
                actionTaken = runCatching { PackageActionType.valueOf(entity.actionTaken) }
                    .getOrDefault(PackageActionType.UNINSTALL_USER_0),
                previousState = entity.previousState,
                timestampEpochMs = entity.timestampEpochMs,
                note = entity.note,
            )
        }
    }

    val presetsFlow: Flow<List<DebloatPresetProfile>> = presetDao.observeAll().map { entities ->
        entities.map { entity ->
            val pkgs = runCatching {
                json.decodeFromString(presetEntriesSerializer, entity.packagesJson)
            }.getOrDefault(emptyList())
            DebloatPresetProfile(
                id = entity.id,
                name = entity.name,
                oemTag = entity.oemTag,
                description = entity.description,
                createdAtEpochMs = entity.createdAtEpochMs,
                packages = pkgs,
            )
        }
    }

    suspend fun initializeOfflineRulesAndPackages() = withContext(Dispatchers.IO) {
        ensureBuiltInSourcesSeeded()
        refreshInstalledPackages()
    }

    private suspend fun ensureBuiltInSourcesSeeded() {
        val now = System.currentTimeMillis()
        val builtInSources = listOf(
            DefinitionSourceEntity(
                id = UadJsonParser.DEFAULT_UAD_SOURCE_ID,
                name = "Universal Android Debloat Next (UAD-ng)",
                description = "Primary curated rootless debloat database covering AOSP, Google, Carrier, and OEM packages.",
                isBuiltIn = true,
                isEnabled = true,
                priority = 0,
                remoteUrl = UadRemoteSyncClient.UAD_NG_RAW_URL,
                bundledAssetName = "uad_lists.json",
                lastUpdatedEpochMs = 0L,
                ruleCount = 0,
                lastSyncError = null,
            ),
            DefinitionSourceEntity(
                id = "community_samsung",
                name = "Samsung One UI Community",
                description = "Curated One UI bloat, Bixby, AR, Game Optimizing, and Knox community rules.",
                isBuiltIn = true,
                isEnabled = true,
                priority = 1,
                remoteUrl = null,
                bundledAssetName = "lists/samsung_community.json",
                lastUpdatedEpochMs = 0L,
                ruleCount = 0,
                lastSyncError = null,
            ),
            DefinitionSourceEntity(
                id = "community_xiaomi",
                name = "Xiaomi / HyperOS Community",
                description = "Curated MIUI & HyperOS telemetry, MSA ad service, and launcher safety rules.",
                isBuiltIn = true,
                isEnabled = true,
                priority = 2,
                remoteUrl = null,
                bundledAssetName = "lists/xiaomi_hyperos_community.json",
                lastUpdatedEpochMs = 0L,
                ruleCount = 0,
                lastSyncError = null,
            ),
            DefinitionSourceEntity(
                id = "community_pixel",
                name = "Google Pixel Community",
                description = "Curated Pixel feature apps, Private Compute, and launcher safety rules.",
                isBuiltIn = true,
                isEnabled = true,
                priority = 3,
                remoteUrl = null,
                bundledAssetName = "lists/pixel_community.json",
                lastUpdatedEpochMs = 0L,
                ruleCount = 0,
                lastSyncError = null,
            ),
            DefinitionSourceEntity(
                id = "community_transsion",
                name = "Infinix / Tecno / itel (Transsion) Community",
                description = "Curated XOS, HiOS, and itel OS bloatware (Phoenix, Palm Store, Carlcare, telemetry) & launcher guardrails.",
                isBuiltIn = true,
                isEnabled = true,
                priority = 4,
                remoteUrl = null,
                bundledAssetName = "lists/transsion_infinix_tecno_community.json",
                lastUpdatedEpochMs = 0L,
                ruleCount = 0,
                lastSyncError = null,
            ),
            DefinitionSourceEntity(
                id = "community_bbk",
                name = "OPPO / Realme / OnePlus / Vivo Community",
                description = "Curated ColorOS, Realme UI, OxygenOS, and FuntouchOS bloatware & launcher safety rules.",
                isBuiltIn = true,
                isEnabled = true,
                priority = 5,
                remoteUrl = null,
                bundledAssetName = "lists/bbk_coloros_oneplus_vivo_community.json",
                lastUpdatedEpochMs = 0L,
                ruleCount = 0,
                lastSyncError = null,
            ),
            DefinitionSourceEntity(
                id = "community_motorola_huawei",
                name = "Motorola / Lenovo / Huawei / Honor Community",
                description = "Curated Moto, Lenovo, AppGallery, and EMUI/MagicOS bloatware & launcher safety rules.",
                isBuiltIn = true,
                isEnabled = true,
                priority = 6,
                remoteUrl = null,
                bundledAssetName = "lists/motorola_huawei_community.json",
                lastUpdatedEpochMs = 0L,
                ruleCount = 0,
                lastSyncError = null,
            ),
            DefinitionSourceEntity(
                id = "community_rootlocalghost",
                name = "rootLocalGhost Apps",
                description = "Other open-source Android apps by rootLocalGhost (Arca, Speech, Papers, FinFlow, MetaShred, Rook), tagged separately as Developer.",
                isBuiltIn = true,
                isEnabled = true,
                priority = 7,
                remoteUrl = null,
                bundledAssetName = "lists/rootlocalghost_apps.json",
                lastUpdatedEpochMs = 0L,
                ruleCount = 0,
                lastSyncError = null,
            ),
        )

        definitionSourceDao.insertIfAbsent(builtInSources)

        for (src in definitionSourceDao.getAll()) {
            val assetName = src.bundledAssetName ?: continue
            if (uadRuleDao.countForSource(src.id) == 0) {
                runCatching {
                    val rawJson = context.assets.open(assetName).bufferedReader().use { it.readText() }
                    val entities = uadJsonParser.parseToEntities(rawJson, sourceId = src.id, timestampMs = now)
                    uadRuleDao.replaceForSource(src.id, entities)
                    definitionSourceDao.updateSyncMetadata(
                        id = src.id,
                        ruleCount = entities.size,
                        // Remote-backed sources keep 0L until their first remote sync completes
                        updatedAtMs = if (src.remoteUrl != null) 0L else now,
                        error = null,
                    )
                }
            }
        }
    }

    suspend fun setSourceEnabled(sourceId: String, enabled: Boolean) {
        definitionSourceDao.setEnabled(sourceId, enabled)
    }

    suspend fun syncStaleRemoteSources(maxAgeMs: Long = 24L * 60 * 60 * 1000L): Result<Int> =
        withContext(Dispatchers.IO) {
            ensureBuiltInSourcesSeeded()
            val now = System.currentTimeMillis()
            val staleSources = definitionSourceDao.getAll().filter { src ->
                src.isEnabled && !src.remoteUrl.isNullOrBlank() && (
                    src.lastUpdatedEpochMs == 0L ||
                        (now - src.lastUpdatedEpochMs) > maxAgeMs ||
                        (src.id == UadJsonParser.DEFAULT_UAD_SOURCE_ID && src.ruleCount < 150)
                    )
            }
            if (staleSources.isEmpty()) {
                return@withContext Result.success(0)
            }

            var syncedRules = 0
            var successes = 0
            var lastError: Throwable? = null
            for (source in staleSources) {
                syncSource(source.id)
                    .onSuccess { count ->
                        syncedRules += count
                        successes++
                    }
                    .onFailure { err ->
                        lastError = err
                    }
            }

            if (successes == 0) {
                Result.failure(lastError ?: IllegalStateException("Remote sync unavailable"))
            } else {
                Result.success(syncedRules)
            }
        }

    suspend fun syncSource(sourceId: String): Result<Int> = withContext(Dispatchers.IO) {
        val source = definitionSourceDao.getById(sourceId)
            ?: return@withContext Result.failure(IllegalArgumentException("Source not found"))

        val remoteUrl = source.remoteUrl
        if (remoteUrl.isNullOrBlank()) {
            val assetName = source.bundledAssetName
                ?: return@withContext Result.failure(IllegalStateException("Local source has no remote URL"))
            return@withContext runCatching {
                val now = System.currentTimeMillis()
                val rawJson = context.assets.open(assetName).bufferedReader().use { it.readText() }
                val entities = uadJsonParser.parseToEntities(rawJson, sourceId = source.id, timestampMs = now)
                uadRuleDao.replaceForSource(source.id, entities)
                definitionSourceDao.updateSyncMetadata(source.id, entities.size, now, null)
                entities.size
            }
        }

        remoteSyncClient.fetchLatestUadJson(remoteUrl).mapCatching { rawJson ->
            val now = System.currentTimeMillis()
            val entities = uadJsonParser.parseToEntities(rawJson, sourceId = source.id, timestampMs = now)
            require(entities.isNotEmpty()) { "Downloaded JSON for ${source.name} contained 0 valid rules" }
            uadRuleDao.replaceForSource(source.id, entities)
            definitionSourceDao.updateSyncMetadata(source.id, entities.size, now, null)
            preferencesRepository.setLastUadSyncEpochMs(now)
            entities.size
        }.onFailure { err ->
            definitionSourceDao.updateSyncError(source.id, err.message ?: "Sync failed")
        }
    }

    suspend fun syncAllEnabledSources(): Result<Int> = withContext(Dispatchers.IO) {
        ensureBuiltInSourcesSeeded()
        val enabledSources = definitionSourceDao.getAll().filter { it.isEnabled }
        if (enabledSources.isEmpty()) {
            return@withContext Result.failure(IllegalStateException("No definition sources enabled"))
        }

        var syncedRules = 0
        var remoteAttempts = 0
        var remoteSuccesses = 0
        var lastError: Throwable? = null

        for (source in enabledSources) {
            if (!source.remoteUrl.isNullOrBlank()) {
                remoteAttempts++
                syncSource(source.id)
                    .onSuccess { count ->
                        syncedRules += count
                        remoteSuccesses++
                    }
                    .onFailure { err -> lastError = err }
            } else if (!source.bundledAssetName.isNullOrBlank()) {
                syncSource(source.id).onSuccess { count -> syncedRules += count }
            }
        }

        if (remoteAttempts > 0 && remoteSuccesses == 0) {
            Result.failure(lastError ?: IllegalStateException("All remote syncs failed; offline cache preserved"))
        } else {
            Result.success(syncedRules)
        }
    }

    suspend fun addCustomRemoteSource(
        name: String,
        remoteUrl: String,
        description: String = "",
    ): Result<DefinitionSource> = withContext(Dispatchers.IO) {
        val trimmedUrl = remoteUrl.trim()
        if (!trimmedUrl.startsWith("https://", ignoreCase = true)) {
            return@withContext Result.failure(IllegalArgumentException("Only HTTPS URLs are permitted"))
        }

        val sourceId = "custom_url_${UUID.randomUUID()}"
        val now = System.currentTimeMillis()
        val nextPriority = (definitionSourceDao.getAll().maxOfOrNull { it.priority } ?: 10) + 1
        val cleanName = name.trim().ifBlank { "Custom Remote List" }

        remoteSyncClient.fetchLatestUadJson(trimmedUrl).mapCatching { rawJson ->
            val entities = uadJsonParser.parseToEntities(rawJson, sourceId = sourceId, timestampMs = now)
            require(entities.isNotEmpty()) { "JSON contained 0 valid package rules" }
            val entity = DefinitionSourceEntity(
                id = sourceId,
                name = cleanName,
                description = description.trim().ifBlank { trimmedUrl },
                isBuiltIn = false,
                isEnabled = true,
                priority = nextPriority,
                remoteUrl = trimmedUrl,
                bundledAssetName = null,
                lastUpdatedEpochMs = now,
                ruleCount = entities.size,
                lastSyncError = null,
            )
            definitionSourceDao.upsert(entity)
            uadRuleDao.replaceForSource(sourceId, entities)
            DefinitionSource(
                id = entity.id,
                name = entity.name,
                description = entity.description,
                isBuiltIn = entity.isBuiltIn,
                isEnabled = entity.isEnabled,
                priority = entity.priority,
                remoteUrl = entity.remoteUrl,
                bundledAssetName = entity.bundledAssetName,
                lastUpdatedEpochMs = entity.lastUpdatedEpochMs,
                ruleCount = entity.ruleCount,
                lastSyncError = entity.lastSyncError,
            )
        }
    }

    suspend fun importCustomJsonSource(
        name: String,
        rawJson: String,
        description: String = "Imported local JSON list",
    ): Result<DefinitionSource> = withContext(Dispatchers.IO) {
        runCatching {
            val sourceId = "custom_file_${UUID.randomUUID()}"
            val now = System.currentTimeMillis()
            val entities = uadJsonParser.parseToEntities(rawJson, sourceId = sourceId, timestampMs = now)
            require(entities.isNotEmpty()) { "JSON contained 0 valid package rules" }
            val nextPriority = (definitionSourceDao.getAll().maxOfOrNull { it.priority } ?: 10) + 1
            val entity = DefinitionSourceEntity(
                id = sourceId,
                name = name.trim().ifBlank { "Imported Custom List" },
                description = description.trim(),
                isBuiltIn = false,
                isEnabled = true,
                priority = nextPriority,
                remoteUrl = null,
                bundledAssetName = null,
                lastUpdatedEpochMs = now,
                ruleCount = entities.size,
                lastSyncError = null,
            )
            definitionSourceDao.upsert(entity)
            uadRuleDao.replaceForSource(sourceId, entities)
            DefinitionSource(
                id = entity.id,
                name = entity.name,
                description = entity.description,
                isBuiltIn = entity.isBuiltIn,
                isEnabled = entity.isEnabled,
                priority = entity.priority,
                remoteUrl = entity.remoteUrl,
                bundledAssetName = entity.bundledAssetName,
                lastUpdatedEpochMs = entity.lastUpdatedEpochMs,
                ruleCount = entity.ruleCount,
                lastSyncError = entity.lastSyncError,
            )
        }
    }

    suspend fun deleteCustomSource(sourceId: String) = withContext(Dispatchers.IO) {
        val existing = definitionSourceDao.getById(sourceId) ?: return@withContext
        if (existing.isBuiltIn) return@withContext
        uadRuleDao.deleteForSource(sourceId)
        definitionSourceDao.deleteById(sourceId)
    }

    suspend fun syncUadFromGitHub(): Result<Int> = syncSource(UadJsonParser.DEFAULT_UAD_SOURCE_ID)

    suspend fun refreshInstalledPackages() {
        installedRawFlow.value = shizukuExecutor.loadInstalledPackages()
    }

    suspend fun inspectDependencies(item: DebloatPackageItem): DependencyGuardrailReport {
        val installedNames = installedRawFlow.value
            .asSequence()
            .filter { it.isInstalledForUser0 }
            .map { it.packageName }
            .toSet()
        return guardrailInspector.inspect(
            packageName = item.packageName,
            uadDependencies = item.dependencies,
            uadNeededBy = item.neededBy,
            installedPackageNames = installedNames,
        )
    }

    suspend fun getRequestedPermissionsCount(packageName: String): Int =
        shizukuExecutor.getRequestedPermissionsCount(packageName)

    suspend fun executePackageAction(
        item: DebloatPackageItem,
        action: PackageActionType,
        note: String = "",
    ): PackageOperationResult {
        val previousState = when {
            !item.isInstalledForUser0 -> "UNINSTALLED"
            !item.isEnabled -> "DISABLED"
            else -> "ENABLED"
        }

        val result = when (action) {
            PackageActionType.UNINSTALL_USER_0 -> shizukuExecutor.uninstallForUser0(item.packageName)
            PackageActionType.REINSTALL_USER_0 -> shizukuExecutor.reinstallForUser0(item.packageName)
            PackageActionType.DISABLE_FREEZE -> shizukuExecutor.disablePackage(item.packageName)
            PackageActionType.ENABLE_UNFREEZE -> shizukuExecutor.enablePackage(item.packageName)
        }

        if (result is PackageOperationResult.Success) {
            recordSnapshot(
                packageName = item.packageName,
                appLabel = item.appLabel,
                actionTaken = action,
                previousState = previousState,
                note = note.ifBlank { "${item.removalTier.label} (${item.listCategory} • ${item.classifiedBySourceName})" },
            )
            refreshInstalledPackages()
        }

        return result
    }

    suspend fun executeBatchAction(
        items: List<DebloatPackageItem>,
        action: PackageActionType,
    ): List<PackageOperationResult> {
        val results = mutableListOf<PackageOperationResult>()
        for (item in items) {
            val previousState = when {
                !item.isInstalledForUser0 -> "UNINSTALLED"
                !item.isEnabled -> "DISABLED"
                else -> "ENABLED"
            }
            val res = when (action) {
                PackageActionType.UNINSTALL_USER_0 -> shizukuExecutor.uninstallForUser0(item.packageName)
                PackageActionType.REINSTALL_USER_0 -> shizukuExecutor.reinstallForUser0(item.packageName)
                PackageActionType.DISABLE_FREEZE -> shizukuExecutor.disablePackage(item.packageName)
                PackageActionType.ENABLE_UNFREEZE -> shizukuExecutor.enablePackage(item.packageName)
            }
            if (res is PackageOperationResult.Success) {
                recordSnapshot(
                    packageName = item.packageName,
                    appLabel = item.appLabel,
                    actionTaken = action,
                    previousState = previousState,
                    note = "Batch ${action.name}",
                )
            }
            results += res
        }
        refreshInstalledPackages()
        return results
    }

    suspend fun rollbackSnapshot(snapshot: RollbackSnapshotItem): PackageOperationResult {
        val inverseAction = when (snapshot.actionTaken) {
            PackageActionType.UNINSTALL_USER_0 -> PackageActionType.REINSTALL_USER_0
            PackageActionType.DISABLE_FREEZE -> PackageActionType.ENABLE_UNFREEZE
            PackageActionType.REINSTALL_USER_0 -> PackageActionType.UNINSTALL_USER_0
            PackageActionType.ENABLE_UNFREEZE -> PackageActionType.DISABLE_FREEZE
        }

        val result = when (inverseAction) {
            PackageActionType.REINSTALL_USER_0 -> shizukuExecutor.reinstallForUser0(snapshot.packageName)
            PackageActionType.ENABLE_UNFREEZE -> shizukuExecutor.enablePackage(snapshot.packageName)
            PackageActionType.UNINSTALL_USER_0 -> shizukuExecutor.uninstallForUser0(snapshot.packageName)
            PackageActionType.DISABLE_FREEZE -> shizukuExecutor.disablePackage(snapshot.packageName)
        }

        if (result is PackageOperationResult.Success) {
            recordSnapshot(
                packageName = snapshot.packageName,
                appLabel = snapshot.appLabel,
                actionTaken = inverseAction,
                previousState = snapshot.actionTaken.name,
                note = "Rollback of snapshot #${snapshot.id}",
            )
            refreshInstalledPackages()
        }

        return result
    }

    private suspend fun recordSnapshot(
        packageName: String,
        appLabel: String,
        actionTaken: PackageActionType,
        previousState: String,
        note: String,
    ) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        snapshotDao.insert(
            RollbackSnapshotEntity(
                packageName = packageName,
                appLabel = appLabel,
                actionTaken = actionTaken.name,
                previousState = previousState,
                timestampEpochMs = now,
                note = note,
            ),
        )
        persistRollingJsonSnapshotFile()
    }

    private suspend fun persistRollingJsonSnapshotFile() {
        runCatching {
            val all = snapshotDao.getAll()
            val bundle = SnapshotExportBundle(
                exportedAtEpochMs = System.currentTimeMillis(),
                snapshots = all.map {
                    SnapshotExportEntry(
                        packageName = it.packageName,
                        appLabel = it.appLabel,
                        actionTaken = it.actionTaken,
                        previousState = it.previousState,
                        timestampEpochMs = it.timestampEpochMs,
                        note = it.note,
                    )
                },
            )
            val dir = File(context.filesDir, "snapshots").apply { mkdirs() }
            File(dir, "tacet_latest_snapshot.json").writeText(
                json.encodeToString(SnapshotExportBundle.serializer(), bundle),
            )
        }
    }

    suspend fun exportSnapshotsJson(): String = withContext(Dispatchers.IO) {
        val all = snapshotDao.getAll()
        val bundle = SnapshotExportBundle(
            exportedAtEpochMs = System.currentTimeMillis(),
            snapshots = all.map {
                SnapshotExportEntry(
                    packageName = it.packageName,
                    appLabel = it.appLabel,
                    actionTaken = it.actionTaken,
                    previousState = it.previousState,
                    timestampEpochMs = it.timestampEpochMs,
                    note = it.note,
                )
            },
        )
        json.encodeToString(SnapshotExportBundle.serializer(), bundle)
    }

    suspend fun savePresetFromSelection(
        name: String,
        oemTag: String,
        description: String,
        selectedItems: List<DebloatPackageItem>,
        action: PackageActionType = PackageActionType.UNINSTALL_USER_0,
    ): DebloatPresetProfile = withContext(Dispatchers.IO) {
        val entries = selectedItems.map {
            PresetPackageEntry(
                packageName = it.packageName,
                action = action.name,
                removalTier = it.removalTier.label,
            )
        }
        val profile = DebloatPresetProfile(
            id = UUID.randomUUID().toString(),
            name = name.trim().ifBlank { "Custom Preset" },
            oemTag = oemTag.trim().ifBlank { android.os.Build.MANUFACTURER.replaceFirstChar { it.uppercase() } },
            description = description.trim(),
            createdAtEpochMs = System.currentTimeMillis(),
            packages = entries,
        )
        presetDao.upsert(
            DebloatPresetEntity(
                id = profile.id,
                name = profile.name,
                oemTag = profile.oemTag,
                description = profile.description,
                packagesJson = json.encodeToString(presetEntriesSerializer, entries),
                createdAtEpochMs = profile.createdAtEpochMs,
            ),
        )
        profile
    }

    suspend fun exportPresetJson(profile: DebloatPresetProfile): String {
        return json.encodeToString(DebloatPresetProfile.serializer(), profile)
    }

    suspend fun importPresetJson(rawJson: String): Result<DebloatPresetProfile> =
        withContext(Dispatchers.IO) {
            runCatching {
                val parsed = json.decodeFromString(DebloatPresetProfile.serializer(), rawJson)
                val normalized = parsed.copy(
                    id = parsed.id.ifBlank { UUID.randomUUID().toString() },
                    createdAtEpochMs = if (parsed.createdAtEpochMs > 0L) parsed.createdAtEpochMs else System.currentTimeMillis(),
                )
                presetDao.upsert(
                    DebloatPresetEntity(
                        id = normalized.id,
                        name = normalized.name,
                        oemTag = normalized.oemTag,
                        description = normalized.description,
                        packagesJson = json.encodeToString(presetEntriesSerializer, normalized.packages),
                        createdAtEpochMs = normalized.createdAtEpochMs,
                    ),
                )
                normalized
            }
        }

    suspend fun deletePreset(id: String) {
        presetDao.deleteById(id)
    }
}
