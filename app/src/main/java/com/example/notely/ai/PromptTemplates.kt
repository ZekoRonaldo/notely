package com.example.notely.ai

/**
 * Every instruction the app sends to Gemini lives here, so the wording can be edited in one
 * place without touching UI or networking code.
 */
enum class AiAction(val label: String, val shortLabel: String) {
    ENHANCE("Enhance writing", "Enhance"),
    PROOFREAD("Proofread grammar and spelling", "Proofread"),
    PROFESSIONAL("Polish to a professional tone", "Professional"),
    CASUAL("Make it casual", "Casual"),
    SHORTEN("Shorten", "Shorten"),
    EXPAND("Expand", "Expand"),
    SUMMARIZE("Summarize", "Summarize"),
    FIX_FORMATTING("Fix formatting", "Formatting"),
    TRANSLATE("Translate", "Translate"),
    CONTINUE("Continue writing", "Continue"),
    GENERATE_TITLE("Generate a title", "Title"),
    EXTRACT_ACTIONS("Extract action items as a checklist", "Action items"),
    OFFICIAL_EMAIL("Rewrite as an official email", "Official email"),
    FRIENDLY("Make it friendly", "Friendly"),
    GRAMMAR_ONLY("Fix grammar only", "Grammar"),
    WRITE("Write a note from an instruction", "Write");

    /** True for every action that works on text already in the note. Writing does not. */
    val needsNoteText: Boolean get() = this != WRITE
}

object PromptTemplates {

    /** Languages offered by the translate action. */
    val languages: List<String> = listOf(
        "Arabic", "English", "French", "German", "Spanish", "Italian", "Turkish",
        "Hindi", "Portuguese", "Russian", "Japanese", "Korean", "Chinese (Simplified)"
    )

    private const val COMMON_RULES =
        "Return only the resulting text. Do not add explanations, quotes, markdown fences or commentary. " +
            "Keep the original language unless the instruction says to translate. " +
            "Preserve line breaks and any list structure you are given."

    fun systemPrompt(action: AiAction): String = when (action) {
        AiAction.OFFICIAL_EMAIL ->
            "You write official emails. Output the email itself: a greeting, the body in short clear " +
                "sentences, and a sign-off. No subject line unless the note gives one. $COMMON_RULES"
        AiAction.WRITE ->
            "You write notes inside a notes app. Output only the note itself, in the language the " +
                "instruction is written in, with no preamble. $COMMON_RULES"
        AiAction.EXTRACT_ACTIONS ->
            "You turn notes into a plain checklist. Output one item per line, each line starting with \"- [ ] \". " +
                "Do not add a heading, explanations or anything else."
        AiAction.GENERATE_TITLE ->
            "You write short note titles. Output a single line, at most 60 characters, no quotes, no full stop."
        else -> "You are a careful writing assistant inside a notes app. $COMMON_RULES"
    }

    fun instruction(action: AiAction, language: String? = null): String = when (action) {
        AiAction.ENHANCE -> "Rewrite this note so it reads better: clearer wording, same meaning, same length or shorter."
        AiAction.PROOFREAD -> "Correct spelling, grammar and punctuation. Change nothing else."
        AiAction.PROFESSIONAL -> "Rewrite this in a clear, professional tone suitable for work."
        AiAction.CASUAL -> "Rewrite this in a relaxed, conversational tone."
        AiAction.SHORTEN -> "Shorten this as much as possible while keeping every fact."
        AiAction.EXPAND -> "Expand this with relevant detail, keeping the same voice and structure."
        AiAction.SUMMARIZE -> "Summarize this into a few sentences that keep the key points."
        AiAction.FIX_FORMATTING -> "Fix the formatting: consistent bullets, spacing and capitalisation. Do not rewrite the wording."
        AiAction.TRANSLATE -> "Translate this into ${language ?: "English"}. Translate only, do not explain."
        AiAction.CONTINUE -> "Continue writing from where this text stops, in the same voice. Output only the continuation."
        AiAction.GENERATE_TITLE -> "Write a title for this note."
        AiAction.EXTRACT_ACTIONS -> "List the action items in this note as a checklist."
        AiAction.OFFICIAL_EMAIL ->
            "Rewrite this note as an official email to the person it is for. Keep every fact and every " +
                "request. Do not invent names, dates or promises that are not in the note."
        AiAction.FRIENDLY ->
            "Rewrite this so it sounds warm and friendly, the way you would write to someone you like, " +
                "without losing any detail."
        AiAction.GRAMMAR_ONLY ->
            "Correct grammar only. Do not reword, do not change the tone, and do not touch spelling or " +
                "punctuation that is already right."
        AiAction.WRITE ->
            "Write a note from this instruction. If it is short, write a short note; if it asks for " +
                "detail, give the detail. Do not ask questions back."
    }

    /** The exact user turn sent to the model: the instruction, then the text. */
    fun userPrompt(action: AiAction, text: String, language: String? = null): String =
        instruction(action, language) + "\n\n---\n" + text
}
