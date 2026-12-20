package com.example.notely.ui.cards

import com.example.notely.domain.CardStyleId
import com.example.notely.domain.CardStyleMode

/**
 * Turns a note into a style. Pure logic with no Compose and no Android in it, so it can be tested
 * as ordinary code: the same note always resolves to the same style.
 */
object CardStyleResolver {

    /** Words that name a category, in the order the spec lists them. */
    private val keywords: List<Pair<CardStyleId, List<String>>> = listOf(
        CardStyleId.DARK_LUXE to listOf("private", "personal", "secret", "vault", "locked"),
        CardStyleId.BOLD_PASTEL to listOf("idea", "ideas", "brainstorm", "concept", "inspiration"),
        CardStyleId.NEO_BRUTALIST to listOf("work", "task", "tasks", "todo", "to do", "job", "office"),
        CardStyleId.PAPER_NOTE to listOf("quick", "list", "lists", "shopping", "groceries", "note"),
        CardStyleId.TICKET to listOf("reminder", "reminders", "event", "events", "birthday", "appointment"),
        CardStyleId.TERMINAL to listOf("code", "snippet", "snippets", "dev", "script", "config"),
        CardStyleId.FROSTED_GLASS to listOf("travel", "trip", "flight", "holiday", "packing"),
        CardStyleId.EDITORIAL to listOf("writing", "journal", "essay", "diary", "draft", "story"),
        CardStyleId.AURORA_DARK to listOf("focus", "project", "projects", "plan", "roadmap", "goal"),
        CardStyleId.SWISS_MINIMAL to listOf("deadline", "due", "urgent", "priority"),
        CardStyleId.COVER_CARD to listOf("collection", "collections", "folder", "folders", "album", "book")
    )

    /** Which style a label asks for, or null when the label says nothing about style. */
    fun forLabel(label: String?): CardStyleId? {
        val text = label?.trim()?.lowercase() ?: return null
        if (text.isEmpty()) return null
        keywords.forEach { (style, words) ->
            if (words.any { text == it || text.contains(it) }) return style
        }
        return null
    }

    /** The style used when nothing else decides, fixed per note id so a note never changes look. */
    fun fallbackFor(id: String): CardStyleId = pick(CardStyleId.entries, seedOf(id))

    /**
     * @param labels the note's labels, first one read as its category
     * @param locked the note's locked flag; nothing sets it today
     * @param hasColour whether the note carries a palette colour, which makes it a colour label
     */
    fun resolve(
        id: String,
        labels: List<String>,
        locked: Boolean,
        hasColour: Boolean,
        manual: CardStyleId?,
        mode: CardStyleMode,
        single: CardStyleId
    ): CardStyleId {
        if (mode == CardStyleMode.SINGLE) return single
        if (mode == CardStyleMode.MANUAL && manual != null) return manual
        return automatic(id = id, labels = labels, locked = locked, hasColour = hasColour, manual = manual)
    }

    /** Automatic mode, but a style he picked by hand for this note always wins. */
    fun automatic(
        id: String,
        labels: List<String>,
        locked: Boolean,
        hasColour: Boolean,
        manual: CardStyleId? = null
    ): CardStyleId {
        if (manual != null) return manual
        if (locked) return CardStyleId.DARK_LUXE
        labels.forEach { label ->
            forLabel(label)?.let { return it }
        }
        if (hasColour) return CardStyleId.JEWEL_TONE
        return fallbackFor(id)
    }
}
