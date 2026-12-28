package com.rootlocalghost.tacet.core.uad

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import com.rootlocalghost.tacet.core.uad.model.FontPreset
import com.rootlocalghost.tacet.core.uad.model.RuleConflictPolicy
import com.rootlocalghost.tacet.core.uad.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.tacetDataStore: DataStore<Preferences> by preferencesDataStore(name = "tacet_preferences")

@Singleton
class UserPreferencesRepository @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    private object Keys {
        val ROOT_FALLBACK_ENABLED = booleanPreferencesKey("root_fallback_enabled")
        val LAST_UAD_SYNC_EPOCH_MS = longPreferencesKey("last_uad_sync_epoch_ms")
        val SHOW_SYSTEM_ONLY = booleanPreferencesKey("show_system_only")
        val SHOW_UNINSTALLED_OR_DISABLED = booleanPreferencesKey("show_uninstalled_or_disabled")
        val SHOW_UNCATEGORIZED = booleanPreferencesKey("show_uncategorized")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val RISK_ACKNOWLEDGED = booleanPreferencesKey("risk_acknowledged")
        val RULE_CONFLICT_POLICY = stringPreferencesKey("rule_conflict_policy")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DYNAMIC_COLOR_ENABLED = booleanPreferencesKey("dynamic_color_enabled")
        val FONT_PRESET = stringPreferencesKey("font_preset")
    }

    val rootFallbackEnabled: Flow<Boolean> = context.tacetDataStore.data.map { prefs ->
        prefs[Keys.ROOT_FALLBACK_ENABLED] ?: false
    }

    val lastUadSyncEpochMs: Flow<Long> = context.tacetDataStore.data.map { prefs ->
        prefs[Keys.LAST_UAD_SYNC_EPOCH_MS] ?: 0L
    }

    val showSystemOnly: Flow<Boolean> = context.tacetDataStore.data.map { prefs ->
        prefs[Keys.SHOW_SYSTEM_ONLY] ?: false
    }

    val showUninstalledOrDisabled: Flow<Boolean> = context.tacetDataStore.data.map { prefs ->
        prefs[Keys.SHOW_UNINSTALLED_OR_DISABLED] ?: true
    }

    val showUncategorized: Flow<Boolean> = context.tacetDataStore.data.map { prefs ->
        prefs[Keys.SHOW_UNCATEGORIZED] ?: true
    }

    val onboardingCompleted: Flow<Boolean> = context.tacetDataStore.data.map { prefs ->
        prefs[Keys.ONBOARDING_COMPLETED] ?: false
    }

    val riskAcknowledged: Flow<Boolean> = context.tacetDataStore.data.map { prefs ->
        prefs[Keys.RISK_ACKNOWLEDGED] ?: false
    }

    val ruleConflictPolicy: Flow<RuleConflictPolicy> = context.tacetDataStore.data.map { prefs ->
        runCatching {
            prefs[Keys.RULE_CONFLICT_POLICY]?.let { RuleConflictPolicy.valueOf(it) }
        }.getOrNull() ?: RuleConflictPolicy.STRICTEST_TIER
    }

    val themeMode: Flow<ThemeMode> = context.tacetDataStore.data.map { prefs ->
        ThemeMode.fromName(prefs[Keys.THEME_MODE])
    }

    val dynamicColorEnabled: Flow<Boolean> = context.tacetDataStore.data.map { prefs ->
        prefs[Keys.DYNAMIC_COLOR_ENABLED] ?: false
    }

    val fontPreset: Flow<FontPreset> = context.tacetDataStore.data.map { prefs ->
        FontPreset.fromName(prefs[Keys.FONT_PRESET])
    }

    suspend fun setRootFallbackEnabled(enabled: Boolean) {
        context.tacetDataStore.edit { it[Keys.ROOT_FALLBACK_ENABLED] = enabled }
    }

    suspend fun setLastUadSyncEpochMs(epochMs: Long) {
        context.tacetDataStore.edit { it[Keys.LAST_UAD_SYNC_EPOCH_MS] = epochMs }
    }

    suspend fun setShowSystemOnly(show: Boolean) {
        context.tacetDataStore.edit { it[Keys.SHOW_SYSTEM_ONLY] = show }
    }

    suspend fun setShowUninstalledOrDisabled(show: Boolean) {
        context.tacetDataStore.edit { it[Keys.SHOW_UNINSTALLED_OR_DISABLED] = show }
    }

    suspend fun setShowUncategorized(show: Boolean) {
        context.tacetDataStore.edit { it[Keys.SHOW_UNCATEGORIZED] = show }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.tacetDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setRiskAcknowledged(acknowledged: Boolean) {
        context.tacetDataStore.edit { it[Keys.RISK_ACKNOWLEDGED] = acknowledged }
    }

    suspend fun setRuleConflictPolicy(policy: RuleConflictPolicy) {
        context.tacetDataStore.edit { it[Keys.RULE_CONFLICT_POLICY] = policy.name }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.tacetDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setDynamicColorEnabled(enabled: Boolean) {
        context.tacetDataStore.edit { it[Keys.DYNAMIC_COLOR_ENABLED] = enabled }
    }

    suspend fun setFontPreset(preset: FontPreset) {
        context.tacetDataStore.edit { it[Keys.FONT_PRESET] = preset.name }
    }
}
