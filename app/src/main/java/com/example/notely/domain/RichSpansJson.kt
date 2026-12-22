package com.example.notely.domain

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * The stored form of a note's formatting: schema version 1, the spec's short keys, nothing else.
 * Decoding never throws and never blocks a save. An unknown type, a bad range or a broken document
 * reads back as no formatting, which every style already knows how to draw as plain text.
 */
object RichSpansJson {
    const val SCHEMA_VERSION = 1

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = false
    }

    @Serializable
    private data class Root(
        val v: Int = SCHEMA_VERSION,
        val inline: List<InlineDto> = emptyList(),
        val blocks: List<BlockDto> = emptyList()
    )

    @Serializable
    private data class InlineDto(
        val s: Int,
        val e: Int,
        val t: String,
        val v: String? = null
    )

    @Serializable
    private data class BlockDto(
        val s: Int,
        val e: Int,
        val t: String,
        val lvl: Int? = null,
        val align: String? = null,
        val dir: String? = null,
        val ls: Float? = null
    )

    /** Reads stored formatting for a body of [bodyLength] characters, clamped and normalised. */
    fun decode(raw: String?, bodyLength: Int): RichText {
        if (raw.isNullOrBlank()) return RichText()
        val root = runCatching { json.decodeFromString(Root.serializer(), raw) }.getOrNull()
            ?: return RichText()
        val inline = root.inline.mapNotNull { dto ->
            val type = InlineType.fromKey(dto.t) ?: return@mapNotNull null
            InlineSpan(dto.s, dto.e, type, dto.v)
        }
        val blocks = root.blocks.mapNotNull { dto ->
            val type = BlockType.fromKey(dto.t) ?: return@mapNotNull null
            BlockSpan(dto.s, dto.e, type, dto.lvl ?: 0, dto.align, dto.dir, dto.ls)
        }
        return RichText(inline, blocks).normalised(bodyLength)
    }

    /** Writes formatting, or null when there is none, so a plain note stays a plain note. */
    fun encode(rich: RichText, bodyLength: Int): String? {
        val clean = rich.normalised(bodyLength)
        if (clean.isEmpty) return null
        val root = Root(
            inline = clean.inline.map { InlineDto(it.start, it.end, it.type.key, it.value) },
            blocks = clean.blocks.map {
                BlockDto(it.start, it.end, it.type.key, it.level.takeIf { level -> level != 0 }, it.align, it.direction, it.lineSpacing)
            }
        )
        return json.encodeToString(Root.serializer(), root)
    }
}
