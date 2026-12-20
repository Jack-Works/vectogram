package com.vectogram.core.stickers

import com.vectogram.core.model.StickerItem
import com.vectogram.core.model.StickerPack
import com.vectogram.core.model.StickerPackRef
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

@Serializable
data class VectogramStickerAccountData(
    val version: Int = 1,
    val packs: List<StickerPack> = emptyList(),
    val favorites: List<StickerItem> = emptyList(),
)

object MatrixStickerPackCodec {
    const val EVENT_TYPE_VECTOGRAM_PACKS = "com.vectogram.sticker_packs"
    const val EVENT_TYPE_PONIES_USER_EMOTES = "im.ponies.user_emotes"
    const val EVENT_TYPE_MSC2545_ROOM_IMAGE_PACK = "m.room.image_pack"

    private const val VECTOGRAM_PACK_EXT_KEY = "com.vectogram.pack"

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        explicitNulls = false
    }

    // -------------------------------------------------------------------------
    // com.vectogram.sticker_packs
    // -------------------------------------------------------------------------

    fun encodeVectogramPacks(
        packs: List<StickerPack>,
        favorites: List<StickerItem> = emptyList(),
    ): String {
        val payload = VectogramStickerAccountData(
            version = 1,
            packs = packs.map { it.copy(isSaved = true) },
            favorites = favorites,
        )
        return json.encodeToString(payload)
    }

    fun decodeVectogramAccountData(rawJson: String): VectogramStickerAccountData {
        if (rawJson.isBlank()) return VectogramStickerAccountData()
        return runCatching {
            val element = json.parseToJsonElement(rawJson)
            when (element) {
                is JsonArray -> {
                    val packs = json.decodeFromJsonElement(
                        kotlinx.serialization.builtins.ListSerializer(StickerPack.serializer()),
                        element,
                    )
                    VectogramStickerAccountData(packs = packs.map { it.copy(isSaved = true) })
                }

                is JsonObject -> {
                    val decoded = json.decodeFromJsonElement(
                        VectogramStickerAccountData.serializer(),
                        element,
                    )
                    decoded.copy(packs = decoded.packs.map { it.copy(isSaved = true) })
                }

                else -> VectogramStickerAccountData()
            }
        }.getOrDefault(VectogramStickerAccountData())
    }

    fun decodeVectogramPacks(rawJson: String): List<StickerPack> {
        return decodeVectogramAccountData(rawJson).packs
    }

    // -------------------------------------------------------------------------
    // im.ponies.user_emotes (MSC2545 user account data)
    // -------------------------------------------------------------------------

    fun encodePoniesUserEmotes(packs: List<StickerPack>): String {
        val usedKeys = linkedSetOf<String>()
        val firstPack = packs.firstOrNull()

        val root = buildJsonObject {
            put(
                "pack",
                buildJsonObject {
                    put("display_name", firstPack?.title ?: "Vectogram Stickers")
                    firstPack?.thumbnailUrl?.takeIf { it.isNotBlank() }?.let { put("avatar_url", it) }
                    firstPack?.packUrl?.takeIf { it.isNotBlank() }?.let { put("attribution", it) }
                    put(
                        "usage",
                        buildJsonArray {
                            add(JsonPrimitive("sticker"))
                            add(JsonPrimitive("emoticon"))
                        },
                    )
                },
            )
            put(
                "images",
                buildJsonObject {
                    for (pack in packs) {
                        for ((index, sticker) in pack.stickers.withIndex()) {
                            val resolvedUrl = sticker.mxcUrl?.takeIf { it.isNotBlank() }
                                ?: sticker.remoteUrl?.takeIf { it.isNotBlank() }
                                ?: continue
                            val baseKey = sanitizeKey("${pack.shortName}_${sticker.id.ifBlank { index.toString() }}")
                            val uniqueKey = makeUniqueKey(baseKey, usedKeys)
                            put(uniqueKey, buildMsc2545ImageObject(sticker, resolvedUrl, pack))
                        }
                    }
                },
            )
        }
        return json.encodeToString(JsonObject.serializer(), root)
    }

    fun decodePoniesUserEmotes(rawJson: String): List<StickerPack> {
        if (rawJson.isBlank()) return emptyList()
        val root = runCatching { json.parseToJsonElement(rawJson).jsonObject }.getOrNull()
            ?: return emptyList()
        val imagesObj = root["images"] as? JsonObject ?: return emptyList()
        if (imagesObj.isEmpty()) return emptyList()

        val packMeta = root["pack"] as? JsonObject
        val defaultTitle = packMeta?.stringOrNull("display_name")?.takeIf { it.isNotBlank() }
            ?: "User Emotes"
        val defaultAttribution = packMeta?.stringOrNull("attribution")?.takeIf { it.isNotBlank() }
        val defaultAvatar = packMeta?.stringOrNull("avatar_url")?.takeIf { it.isNotBlank() }
        val defaultUsage = packMeta?.stringList("usage").orEmpty()

        val grouped = linkedMapOf<String, MutablePackBuilder>()

        for ((key, value) in imagesObj.entries) {
            val imgObj = value as? JsonObject ?: continue
            val url = imgObj.stringOrNull("url")?.takeIf { it.isNotBlank() } ?: continue
            val imgUsage = imgObj.stringList("usage").ifEmpty { defaultUsage }
            if (imgUsage.isNotEmpty() && "sticker" !in imgUsage && "emoticon" !in imgUsage) {
                continue
            }

            val extObj = imgObj[VECTOGRAM_PACK_EXT_KEY] as? JsonObject
            val extShortName = extObj?.stringOrNull("short_name")?.takeIf { it.isNotBlank() }
            val extPackUrl = extObj?.stringOrNull("pack_url")?.takeIf { it.isNotBlank() }
            val telegramShortFromAttr = (extPackUrl ?: defaultAttribution)
                ?.let { TelegramStickerDiscoveryService.extractShortName(it) }

            val shortName = extShortName
                ?: telegramShortFromAttr
                ?: sanitizeKey(defaultTitle).ifBlank { "user_emotes" }
            val title = extObj?.stringOrNull("title")?.takeIf { it.isNotBlank() } ?: defaultTitle
            val source = extObj?.stringOrNull("source")?.takeIf { it.isNotBlank() }
                ?: if (telegramShortFromAttr != null) StickerPackRef.SOURCE_TELEGRAM else StickerPackRef.SOURCE_MATRIX_MSC2545
            val packUrl = extPackUrl
                ?: defaultAttribution
                ?: if (source == StickerPackRef.SOURCE_TELEGRAM) StickerPackRef.telegramUrl(shortName) else null
            val thumbnailUrl = extObj?.stringOrNull("thumbnail_url")?.takeIf { it.isNotBlank() }
                ?: defaultAvatar

            val builder = grouped.getOrPut(shortName) {
                MutablePackBuilder(
                    shortName = shortName,
                    title = title,
                    source = source,
                    packUrl = packUrl,
                    thumbnailUrl = thumbnailUrl,
                )
            }
            if (builder.thumbnailUrl.isNullOrBlank() && !thumbnailUrl.isNullOrBlank()) {
                builder.thumbnailUrl = thumbnailUrl
            }

            builder.stickers += parseMsc2545Sticker(
                key = key,
                imgObj = imgObj,
                url = url,
                shortName = shortName,
                title = title,
                source = source,
                packUrl = packUrl,
            )
        }

        return grouped.values
            .filter { it.stickers.isNotEmpty() }
            .map { builder ->
                StickerPack(
                    shortName = builder.shortName,
                    title = builder.title,
                    thumbnailUrl = builder.thumbnailUrl
                        ?: builder.stickers.firstOrNull()?.let { it.mxcUrl ?: it.remoteUrl },
                    source = builder.source,
                    packUrl = builder.packUrl,
                    isSaved = true,
                    stickers = builder.stickers.toList(),
                )
            }
    }

    // -------------------------------------------------------------------------
    // MSC2545 m.room.image_pack
    // -------------------------------------------------------------------------

    fun encodeMsc2545ImagePack(pack: StickerPack): String {
        val usedKeys = linkedSetOf<String>()
        val root = buildJsonObject {
            put(
                "pack",
                buildJsonObject {
                    put("display_name", pack.title)
                    pack.thumbnailUrl?.takeIf { it.isNotBlank() }?.let { put("avatar_url", it) }
                    val attribution = pack.packUrl
                        ?: if (pack.source == StickerPackRef.SOURCE_TELEGRAM) {
                            StickerPackRef.telegramUrl(pack.shortName)
                        } else {
                            null
                        }
                    attribution?.takeIf { it.isNotBlank() }?.let { put("attribution", it) }
                    put(
                        "usage",
                        buildJsonArray {
                            add(JsonPrimitive("sticker"))
                        },
                    )
                },
            )
            put(
                "images",
                buildJsonObject {
                    for ((index, sticker) in pack.stickers.withIndex()) {
                        val resolvedUrl = sticker.mxcUrl?.takeIf { it.isNotBlank() }
                            ?: sticker.remoteUrl?.takeIf { it.isNotBlank() }
                            ?: continue
                        val baseKey = sanitizeKey(sticker.id.ifBlank { "${pack.shortName}_$index" })
                        val uniqueKey = makeUniqueKey(baseKey, usedKeys)
                        put(uniqueKey, buildMsc2545ImageObject(sticker, resolvedUrl, pack))
                    }
                },
            )
        }
        return json.encodeToString(JsonObject.serializer(), root)
    }

    fun decodeMsc2545ImagePack(rawJson: String, stateKey: String = ""): StickerPack? {
        if (rawJson.isBlank()) return null
        val root = runCatching { json.parseToJsonElement(rawJson).jsonObject }.getOrNull()
            ?: return null
        val imagesObj = root["images"] as? JsonObject ?: return null
        if (imagesObj.isEmpty()) return null

        val packMeta = root["pack"] as? JsonObject
        val displayName = packMeta?.stringOrNull("display_name")?.takeIf { it.isNotBlank() }
        val attribution = packMeta?.stringOrNull("attribution")?.takeIf { it.isNotBlank() }
        val avatarUrl = packMeta?.stringOrNull("avatar_url")?.takeIf { it.isNotBlank() }
        val packUsage = packMeta?.stringList("usage").orEmpty()

        val firstExt = imagesObj.values.firstNotNullOfOrNull { (it as? JsonObject)?.get(VECTOGRAM_PACK_EXT_KEY) as? JsonObject }
        val telegramShortFromAttr = attribution?.let { TelegramStickerDiscoveryService.extractShortName(it) }
        val extShortName = firstExt?.stringOrNull("short_name")?.takeIf { it.isNotBlank() }

        val shortName = extShortName
            ?: telegramShortFromAttr
            ?: stateKey.trim().takeIf { it.isNotBlank() }
            ?: displayName?.let { sanitizeKey(it) }?.takeIf { it.isNotBlank() }
            ?: "image_pack"

        val title = displayName
            ?: firstExt?.stringOrNull("title")?.takeIf { it.isNotBlank() }
            ?: shortName

        val source = firstExt?.stringOrNull("source")?.takeIf { it.isNotBlank() }
            ?: if (telegramShortFromAttr != null) StickerPackRef.SOURCE_TELEGRAM else StickerPackRef.SOURCE_MATRIX_MSC2545

        val packUrl = firstExt?.stringOrNull("pack_url")?.takeIf { it.isNotBlank() }
            ?: attribution
            ?: if (source == StickerPackRef.SOURCE_TELEGRAM) StickerPackRef.telegramUrl(shortName) else null

        val stickers = mutableListOf<StickerItem>()
        for ((key, value) in imagesObj.entries) {
            val imgObj = value as? JsonObject ?: continue
            val url = imgObj.stringOrNull("url")?.takeIf { it.isNotBlank() } ?: continue
            val usage = imgObj.stringList("usage").ifEmpty { packUsage }
            if (usage.isNotEmpty() && "sticker" !in usage && "emoticon" !in usage) {
                continue
            }
            stickers += parseMsc2545Sticker(
                key = key,
                imgObj = imgObj,
                url = url,
                shortName = shortName,
                title = title,
                source = source,
                packUrl = packUrl,
            )
        }

        if (stickers.isEmpty()) return null

        return StickerPack(
            shortName = shortName,
            title = title,
            thumbnailUrl = avatarUrl ?: stickers.firstOrNull()?.let { it.mxcUrl ?: it.remoteUrl },
            source = source,
            packUrl = packUrl,
            isSaved = false,
            stickers = stickers,
        )
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private fun buildMsc2545ImageObject(
        sticker: StickerItem,
        resolvedUrl: String,
        pack: StickerPack,
    ): JsonObject = buildJsonObject {
        put("url", resolvedUrl)
        put("body", sticker.body.ifBlank { sticker.emoji })
        put(
            "usage",
            buildJsonArray {
                add(JsonPrimitive("sticker"))
            },
        )
        put(
            "info",
            buildJsonObject {
                put("w", sticker.width)
                put("h", sticker.height)
                put("mimetype", sticker.mimeType)
            },
        )
        put(
            VECTOGRAM_PACK_EXT_KEY,
            buildJsonObject {
                put("short_name", pack.shortName)
                put("title", pack.title)
                put("source", pack.source)
                pack.packUrl?.takeIf { it.isNotBlank() }?.let { put("pack_url", it) }
                pack.thumbnailUrl?.takeIf { it.isNotBlank() }?.let { put("thumbnail_url", it) }
                put("sticker_id", sticker.packRef.stickerId ?: sticker.id)
                put("emoji", sticker.emoji)
                sticker.remoteUrl?.takeIf { it.isNotBlank() }?.let { put("remote_url", it) }
            },
        )
    }

    private fun parseMsc2545Sticker(
        key: String,
        imgObj: JsonObject,
        url: String,
        shortName: String,
        title: String,
        source: String,
        packUrl: String?,
    ): StickerItem {
        val infoObj = imgObj["info"] as? JsonObject
        val extObj = imgObj[VECTOGRAM_PACK_EXT_KEY] as? JsonObject

        val width = infoObj?.intOrNull("w") ?: 512
        val height = infoObj?.intOrNull("h") ?: 512
        val mimeType = infoObj?.stringOrNull("mimetype")?.takeIf { it.isNotBlank() } ?: "image/webp"
        val body = imgObj.stringOrNull("body")?.takeIf { it.isNotBlank() } ?: key
        val emoji = extObj?.stringOrNull("emoji")?.takeIf { it.isNotBlank() }
            ?: extractLeadingEmoji(body)
            ?: "🙂"
        val stickerId = extObj?.stringOrNull("sticker_id")?.takeIf { it.isNotBlank() } ?: key

        val isMxc = url.startsWith("mxc://", ignoreCase = true)
        val mxcUrl = if (isMxc) url else null
        val remoteUrl = extObj?.stringOrNull("remote_url")?.takeIf { it.isNotBlank() }
            ?: if (!isMxc) url else null

        return StickerItem(
            id = stickerId,
            body = body,
            emoji = emoji,
            mxcUrl = mxcUrl,
            remoteUrl = remoteUrl,
            width = width,
            height = height,
            mimeType = mimeType,
            packRef = StickerPackRef(
                shortName = shortName,
                title = title,
                source = source,
                packUrl = packUrl,
                stickerId = stickerId,
                emoji = emoji,
            ),
        )
    }

    private fun extractLeadingEmoji(text: String): String? {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return null
        val cp = trimmed.codePointAt(0)
        return if (cp > 0x2600) trimmed.take(4).trim() else null
    }

    private fun sanitizeKey(raw: String): String {
        val cleaned = raw.trim().replace(Regex("[^A-Za-z0-9_.-]"), "_")
        return cleaned.ifBlank { "sticker" }
    }

    private fun makeUniqueKey(base: String, usedKeys: MutableSet<String>): String {
        if (usedKeys.add(base)) return base
        var suffix = 2
        while (true) {
            val candidate = "${base}_$suffix"
            if (usedKeys.add(candidate)) return candidate
            suffix++
        }
    }

    private fun JsonObject.stringOrNull(key: String): String? =
        (this[key] as? JsonPrimitive)?.contentOrNull

    private fun JsonObject.intOrNull(key: String): Int? =
        (this[key] as? JsonPrimitive)?.intOrNull

    private fun JsonObject.stringList(key: String): List<String> {
        val element: JsonElement = this[key] ?: return emptyList()
        return (element as? JsonArray)
            ?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull }
            ?: emptyList()
    }

    private class MutablePackBuilder(
        val shortName: String,
        val title: String,
        val source: String,
        val packUrl: String?,
        var thumbnailUrl: String?,
        val stickers: MutableList<StickerItem> = mutableListOf(),
    )
}
