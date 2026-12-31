package com.safeguard.blocker.core

import java.util.Locale

object TextNormalizer {

    private val ARABIC_DIACRITICS = Regex("[\\u064B-\\u065F\\u0670\\u0640]")
    private val NON_WORD_CHARS = Regex("[^\\p{L}\\p{N}\\s]+")
    private val MULTI_SPACE = Regex("\\s+")

    fun normalize(input: String): String {
        if (input.isBlank()) return ""
        var text = input.lowercase(Locale.ROOT)
        text = ARABIC_DIACRITICS.replace(text, "")
        text = text
            .replace('أ', 'ا')
            .replace('إ', 'ا')
            .replace('آ', 'ا')
            .replace('ة', 'ه')
            .replace('ى', 'ي')
            .replace('ؤ', 'و')
            .replace('ئ', 'ي')
        text = NON_WORD_CHARS.replace(text, " ")
        return MULTI_SPACE.replace(text, " ").trim()
    }

    /**
     * مطابقة حدود الكلمة لتجنب الحجب الخاطئ داخل كلمات طبيعية.
     */
    fun containsBlockedKeyword(rawText: String, normalizedKeywords: Set<String>): String? {
        if (rawText.isBlank() || normalizedKeywords.isEmpty()) return null
        val normalizedText = " ${normalize(rawText)} "
        if (normalizedText.length <= 2) return null

        for (keyword in normalizedKeywords) {
            if (keyword.isBlank()) continue
            if (normalizedText.contains(" $keyword ")) {
                return keyword
            }
        }
        return null
    }
}
