package com.example.notely.domain

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * The stored form of a note's extra style fields. Every field is optional and every field has a
 * fallback, so a note can be saved with none of them and a style still draws.
 */
@Serializable
data class StyleMetaFields(
    val author: String? = null,
    val rating: Int = 0,
    val page: String? = null,
    val percent: Int? = null,
    val sleep: Int? = null,
    val days: List<String> = emptyList(),
    val period: String? = null,
    val fromCode: String? = null,
    val fromCity: String? = null,
    val toCode: String? = null,
    val toCity: String? = null,
    val gate: String? = null,
    val date: String? = null,
    val time: String? = null
) {
    val isEmpty: Boolean
        get() = author == null && rating == 0 && page == null && percent == null && sleep == null &&
            days.isEmpty() && period == null && fromCode == null && fromCity == null &&
            toCode == null && toCity == null && gate == null && date == null && time == null
}

/**
 * Reads and writes the style fields. A malformed value never throws and never blocks a save: it
 * reads back as no fields at all, which every style already knows how to draw.
 */
object StyleMetaJson {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = false
    }

    fun decode(raw: String?): StyleMetaFields {
        if (raw.isNullOrBlank()) return StyleMetaFields()
        return runCatching { json.decodeFromString(StyleMetaFields.serializer(), raw) }
            .getOrElse { StyleMetaFields() }
    }

    fun encode(fields: StyleMetaFields): String? =
        if (fields.isEmpty) null else json.encodeToString(StyleMetaFields.serializer(), fields)

    /** Merges one changed field into what is already stored, leaving the rest alone. */
    fun with(raw: String?, change: (StyleMetaFields) -> StyleMetaFields): String? =
        encode(change(decode(raw)))
}
