package com.vectogram.core.stickers

import com.vectogram.core.model.StickerItem
import com.vectogram.core.model.StickerPack
import com.vectogram.core.model.StickerPackRef
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MatrixStickerPackCodecTest {

    private fun sampleTelegramPack(): StickerPack {
        val ref1 = StickerPackRef(
            shortName = "Animals",
            title = "Cute Animals",
            source = StickerPackRef.SOURCE_TELEGRAM,
            packUrl = "https://t.me/addstickers/Animals",
            stickerId = "cat_01",
            emoji = "🐱",
        )
        val ref2 = ref1.copy(stickerId = "dog_02", emoji = "🐶")
        return StickerPack(
            shortName = "Animals",
            title = "Cute Animals",
            thumbnailUrl = "mxc://example.org/thumb_animals",
            source = StickerPackRef.SOURCE_TELEGRAM,
            packUrl = "https://t.me/addstickers/Animals",
            isSaved = true,
            stickers = listOf(
                StickerItem(
                    id = "cat_01",
                    body = "🐱",
                    emoji = "🐱",
                    mxcUrl = "mxc://example.org/cat_01",
                    remoteUrl = "https://cdn4.telesco.pe/file/cat_01.webp",
                    width = 512,
                    height = 512,
                    mimeType = "image/webp",
                    packRef = ref1,
                ),
                StickerItem(
                    id = "dog_02",
                    body = "🐶",
                    emoji = "🐶",
                    mxcUrl = "mxc://example.org/dog_02",
                    remoteUrl = "https://cdn4.telesco.pe/file/dog_02.png",
                    width = 512,
                    height = 480,
                    mimeType = "image/png",
                    packRef = ref2,
                ),
            ),
            updatedAt = 1700000000000L,
        )
    }

    @Test
    fun `com_vectogram_sticker_packs round trips packs and favorites losslessly`() {
        val pack = sampleTelegramPack()
        val favorites = listOf(pack.stickers.first())

        val encoded = MatrixStickerPackCodec.encodeVectogramPacks(listOf(pack), favorites)
        val decoded = MatrixStickerPackCodec.decodeVectogramAccountData(encoded)

        assertEquals(1, decoded.packs.size)
        assertEquals(pack, decoded.packs.first())
        assertEquals(favorites, decoded.favorites)
        assertEquals(listOf(pack), MatrixStickerPackCodec.decodeVectogramPacks(encoded))
    }

    @Test
    fun `im_ponies_user_emotes round trips multiple packs with packRef preserved`() {
        val animals = sampleTelegramPack()
        val robots = StickerPack(
            shortName = "Robots",
            title = "Friendly Bots",
            thumbnailUrl = "mxc://example.org/bot_thumb",
            source = StickerPackRef.SOURCE_MATRIX_MSC2545,
            packUrl = null,
            isSaved = true,
            stickers = listOf(
                StickerItem(
                    id = "bot_1",
                    body = "🤖",
                    emoji = "🤖",
                    mxcUrl = "mxc://example.org/bot_1",
                    width = 256,
                    height = 256,
                    mimeType = "image/png",
                    packRef = StickerPackRef(
                        shortName = "Robots",
                        title = "Friendly Bots",
                        source = StickerPackRef.SOURCE_MATRIX_MSC2545,
                        stickerId = "bot_1",
                        emoji = "🤖",
                    ),
                ),
            ),
        )

        val encoded = MatrixStickerPackCodec.encodePoniesUserEmotes(listOf(animals, robots))
        val decoded = MatrixStickerPackCodec.decodePoniesUserEmotes(encoded)

        assertEquals(2, decoded.size)
        val decodedAnimals = decoded.first { it.shortName == "Animals" }
        assertEquals("Cute Animals", decodedAnimals.title)
        assertEquals(StickerPackRef.SOURCE_TELEGRAM, decodedAnimals.source)
        assertEquals("https://t.me/addstickers/Animals", decodedAnimals.packUrl)
        assertEquals(2, decodedAnimals.stickers.size)
        assertEquals("mxc://example.org/cat_01", decodedAnimals.stickers[0].mxcUrl)
        assertEquals("https://cdn4.telesco.pe/file/cat_01.webp", decodedAnimals.stickers[0].remoteUrl)
        assertEquals("🐱", decodedAnimals.stickers[0].emoji)

        val decodedRobots = decoded.first { it.shortName == "Robots" }
        assertEquals("Friendly Bots", decodedRobots.title)
        assertEquals(1, decodedRobots.stickers.size)
        assertEquals("mxc://example.org/bot_1", decodedRobots.stickers[0].mxcUrl)
    }

    @Test
    fun `im_ponies_user_emotes decodes third-party Matrix client JSON without Vectogram extensions`() {
        val externalJson = """
            {
              "pack": {
                "display_name": "Fluffy Pack",
                "avatar_url": "mxc://matrix.org/avatar1",
                "usage": ["sticker"]
              },
              "images": {
                "happy_cat": {
                  "url": "mxc://matrix.org/happy_cat",
                  "body": "😺 happy cat",
                  "info": { "w": 512, "h": 512, "mimetype": "image/webp" }
                }
              }
            }
        """.trimIndent()

        val decoded = MatrixStickerPackCodec.decodePoniesUserEmotes(externalJson)
        assertEquals(1, decoded.size)
        val pack = decoded.first()
        assertEquals("Fluffy Pack", pack.title)
        assertEquals(StickerPackRef.SOURCE_MATRIX_MSC2545, pack.source)
        assertEquals(1, pack.stickers.size)
        assertEquals("mxc://matrix.org/happy_cat", pack.stickers[0].mxcUrl)
        assertEquals("happy_cat", pack.stickers[0].id)
    }

    @Test
    fun `MSC2545 m_room_image_pack round trips and detects Telegram attribution`() {
        val pack = sampleTelegramPack()
        val encoded = MatrixStickerPackCodec.encodeMsc2545ImagePack(pack)
        val decoded = MatrixStickerPackCodec.decodeMsc2545ImagePack(encoded, stateKey = "room_animals")

        assertNotNull(decoded)
        assertEquals("Animals", decoded!!.shortName)
        assertEquals("Cute Animals", decoded.title)
        assertEquals(StickerPackRef.SOURCE_TELEGRAM, decoded.source)
        assertEquals("https://t.me/addstickers/Animals", decoded.packUrl)
        assertEquals(2, decoded.stickers.size)
        assertEquals("mxc://example.org/dog_02", decoded.stickers[1].mxcUrl)
        assertEquals(480, decoded.stickers[1].height)

        // Also test plain MSC2545 room image pack with attribution pointing to Telegram
        val plainRoomPackJson = """
            {
              "pack": {
                "display_name": "Space Explorers",
                "attribution": "https://t.me/addstickers/SpaceExplorers",
                "usage": ["sticker"]
              },
              "images": {
                "rocket": {
                  "url": "mxc://matrix.org/rocket_sticker",
                  "body": "🚀",
                  "usage": ["sticker"],
                  "info": { "w": 512, "h": 512, "mimetype": "image/webp" }
                }
              }
            }
        """.trimIndent()

        val parsedPlain = MatrixStickerPackCodec.decodeMsc2545ImagePack(plainRoomPackJson)
        assertNotNull(parsedPlain)
        assertEquals("SpaceExplorers", parsedPlain!!.shortName)
        assertEquals(StickerPackRef.SOURCE_TELEGRAM, parsedPlain.source)
        assertTrue(parsedPlain.stickers.single().mxcUrl == "mxc://matrix.org/rocket_sticker")
    }
}
