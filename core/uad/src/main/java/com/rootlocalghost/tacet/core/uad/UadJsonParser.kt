package com.rootlocalghost.tacet.core.uad

import com.rootlocalghost.tacet.core.uad.db.UadRuleEntity
import com.rootlocalghost.tacet.core.uad.model.RemovalTier
import com.rootlocalghost.tacet.core.uad.model.UadRawEntry
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UadJsonParser @Inject constructor(
    private val json: Json,
) {
    private val stringListSerializer = ListSerializer(String.serializer())
    private val mapSerializer = MapSerializer(String.serializer(), UadRawEntry.serializer())
    private val listSerializer = ListSerializer(UadRawEntry.serializer())

    fun parseToEntities(
        rawJson: String,
        sourceId: String = DEFAULT_UAD_SOURCE_ID,
        timestampMs: Long = System.currentTimeMillis(),
    ): List<UadRuleEntity> {
        val element = json.parseToJsonElement(rawJson)

        val entries: List<Pair<String, UadRawEntry>> = when (element) {
            is JsonObject -> {
                // Support wrapped objects like {"rules": [...]} or {"packages": {...}} in addition to UAD-ng map
                val wrappedRules = element["rules"]
                val wrappedPackages = element["packages"]
                when {
                    wrappedRules is JsonArray -> decodeArrayEntries(wrappedRules)
                    wrappedPackages is JsonObject -> decodeMapEntries(wrappedPackages)
                    else -> decodeMapEntries(element)
                }
            }

            is JsonArray -> decodeArrayEntries(element)
            else -> emptyList()
        }

        // Deduplicate by packageName within the same source (last wins if duplicates exist in raw file)
        return entries
            .associateBy { it.first.trim() }
            .filterKeys { it.isNotBlank() }
            .map { (pkg, pair) ->
                val entry = pair.second
                val rawCategory = entry.listCategory.ifBlank { entry.list }
                val normalizedCategory = normalizeCategory(rawCategory)
                val rawRemoval = entry.removalTier.ifBlank { entry.removal }
                val normalizedTier = RemovalTier.fromRaw(rawRemoval).let { tier ->
                    if (tier == RemovalTier.UNKNOWN) "Unknown" else tier.label
                }

                UadRuleEntity(
                    sourceId = sourceId,
                    packageName = pkg,
                    listCategory = normalizedCategory,
                    description = entry.description.trim(),
                    removalTier = normalizedTier,
                    dependenciesJson = json.encodeToString(
                        stringListSerializer,
                        entry.dependencies.map { it.trim() }.filter { it.isNotBlank() }.distinct(),
                    ),
                    neededByJson = json.encodeToString(
                        stringListSerializer,
                        entry.neededBy.map { it.trim() }.filter { it.isNotBlank() }.distinct(),
                    ),
                    labelsJson = json.encodeToString(
                        stringListSerializer,
                        entry.labels.map { it.trim() }.filter { it.isNotBlank() }.distinct(),
                    ),
                    updatedAtEpochMs = timestampMs,
                )
            }
    }

    private fun decodeMapEntries(obj: JsonObject): List<Pair<String, UadRawEntry>> {
        return json.decodeFromJsonElement(mapSerializer, obj)
            .entries
            .map { (pkg, entry) -> pkg to entry }
    }

    private fun decodeArrayEntries(arr: JsonArray): List<Pair<String, UadRawEntry>> {
        return json.decodeFromJsonElement(listSerializer, arr)
            .mapNotNull { entry ->
                val pkg = entry.id?.trim()?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                pkg to entry
            }
    }

    private fun normalizeCategory(raw: String): String {
        val cleaned = raw.trim()
        if (cleaned.isBlank()) return "Misc"
        return when (cleaned.lowercase()) {
            "aosp" -> "Aosp"
            "oem" -> "Oem"
            "carrier" -> "Carrier"
            "google" -> "Google"
            "misc" -> "Misc"
            else -> cleaned
        }
    }

    fun decodeStringList(encoded: String): List<String> {
        if (encoded.isBlank()) return emptyList()
        return runCatching { json.decodeFromString(stringListSerializer, encoded) }
            .getOrDefault(emptyList())
    }

    companion object {
        const val DEFAULT_UAD_SOURCE_ID = "uad_ng"
    }
}
