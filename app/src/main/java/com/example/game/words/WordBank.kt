package com.example.game.words

import com.example.game.AppLanguage
import com.example.game.Mode
import com.example.game.GameConfigDefaults
import java.text.Normalizer

object WordBank {
    private val diacriticsRegex = Regex("[\\u0300-\\u036F]")

    fun wordsFor(language: AppLanguage): Map<Int, List<String>> = when (language) {
        AppLanguage.EN -> WORDS_EN
        AppLanguage.ES -> WORDS_ES
        AppLanguage.FR -> WORDS_FR
        AppLanguage.DE -> WORDS_DE
        AppLanguage.IT -> WORDS_IT
        AppLanguage.PT -> WORDS_PT
    }

    /**
     * Picks an unused word inside [range]; falls back to any unused 3-15 word if exhausted,
     * and finally resets if the entire dictionary was consumed.
     */
    fun pickWord(
        language: AppLanguage,
        mode: Mode,
        completed: Int,
        used: MutableSet<String>
    ): String {
        val bank = wordsFor(language)
        val range = GameConfigDefaults.lengthRange(mode, completed)
        val inRange = range.flatMap { bank[it].orEmpty() }.filter { it !in used }
        val chosen = if (inRange.isNotEmpty()) {
            inRange.random()
        } else {
            val anyUnused = (3..15).flatMap { bank[it].orEmpty() }.filter { it !in used }
            if (anyUnused.isNotEmpty()) {
                anyUnused.random()
            } else {
                used.clear()
                val fallback = range.flatMap { bank[it].orEmpty() }
                (fallback.ifEmpty { bank[3].orEmpty() }).random()
            }
        }
        used.add(chosen)
        return chosen
    }

    fun pickCustomItem(
        items: List<String>,
        used: MutableSet<String>
    ): String? {
        if (items.isEmpty()) return null
        val unused = items.filter { it !in used }
        if (unused.isEmpty()) return null
        val chosen = unused.random()
        used.add(chosen)
        return chosen
    }

    /**
     * Case-insensitive letter matching. Plain ASCII base letters match accented forms
     * after NFD decomposition + stripping combining marks U+0300..U+036F, except 'ß' requires 'ß'.
     */
    fun matchesChar(expected: Char, typed: Char): Boolean {
        val expLower = expected.lowercaseChar()
        val typLower = typed.lowercaseChar()
        if (expLower == 'ß') {
            return typLower == 'ß'
        }
        if (expLower == typLower) return true
        val normExp = stripMarks(expLower.toString())
        val normTyp = stripMarks(typLower.toString())
        return normExp == normTyp
    }

    private fun stripMarks(input: String): String {
        val decomposed = Normalizer.normalize(input, Normalizer.Form.NFD)
        return diacriticsRegex.replace(decomposed, "")
    }
}
