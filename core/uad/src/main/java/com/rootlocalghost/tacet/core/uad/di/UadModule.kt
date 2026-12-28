package com.rootlocalghost.tacet.core.uad.di

import android.content.Context
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import com.rootlocalghost.tacet.core.uad.db.DefinitionSourceDao
import com.rootlocalghost.tacet.core.uad.db.PresetDao
import com.rootlocalghost.tacet.core.uad.db.SnapshotDao
import com.rootlocalghost.tacet.core.uad.db.UadDatabase
import com.rootlocalghost.tacet.core.uad.db.UadRuleDao
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object UadModule {

    private val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `definition_sources` (
                    `id` TEXT NOT NULL,
                    `name` TEXT NOT NULL,
                    `description` TEXT NOT NULL,
                    `isBuiltIn` INTEGER NOT NULL,
                    `isEnabled` INTEGER NOT NULL,
                    `priority` INTEGER NOT NULL,
                    `remoteUrl` TEXT,
                    `bundledAssetName` TEXT,
                    `lastUpdatedEpochMs` INTEGER NOT NULL,
                    `ruleCount` INTEGER NOT NULL,
                    `lastSyncError` TEXT,
                    PRIMARY KEY(`id`)
                )
                """.trimIndent(),
            )
            db.execSQL("DROP TABLE IF EXISTS `uad_rules`")
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `uad_rules` (
                    `sourceId` TEXT NOT NULL,
                    `packageName` TEXT NOT NULL,
                    `listCategory` TEXT NOT NULL,
                    `description` TEXT NOT NULL,
                    `removalTier` TEXT NOT NULL,
                    `dependenciesJson` TEXT NOT NULL,
                    `neededByJson` TEXT NOT NULL,
                    `labelsJson` TEXT NOT NULL,
                    `updatedAtEpochMs` INTEGER NOT NULL,
                    PRIMARY KEY(`sourceId`, `packageName`)
                )
                """.trimIndent(),
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_uad_rules_packageName` ON `uad_rules` (`packageName`)",
            )
        }
    }

    @Provides
    @Singleton
    fun provideJson(): Json = Json {
        ignoreUnknownKeys = true
        prettyPrint = false
        isLenient = true
        coerceInputValues = true
        explicitNulls = false
        encodeDefaults = true
    }

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    @Provides
    @Singleton
    fun provideUadDatabase(@ApplicationContext context: Context): UadDatabase =
        Room.databaseBuilder(
            context,
            UadDatabase::class.java,
            "tacet_uad_database.db",
        )
            .addMigrations(MIGRATION_1_2)
            .build()

    @Provides
    fun provideDefinitionSourceDao(db: UadDatabase): DefinitionSourceDao = db.definitionSourceDao()

    @Provides
    fun provideUadRuleDao(db: UadDatabase): UadRuleDao = db.uadRuleDao()

    @Provides
    fun provideSnapshotDao(db: UadDatabase): SnapshotDao = db.snapshotDao()

    @Provides
    fun providePresetDao(db: UadDatabase): PresetDao = db.presetDao()
}
