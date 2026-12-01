package com.alisephania.ihearyou.voice

import java.util.Locale

/**
 * The voice commands IHearYou understands: the words that trigger each one
 * and the sentence the app speaks back.
 */
enum class ColorCommand(
    private val triggerWords: Set<String>,
    val spokenReply: String
) {
    BLUE(triggerWords = setOf("blue"), spokenReply = "Here is the blue screen"),
    RED(triggerWords = setOf("red"), spokenReply = "Here is the red screen");

    companion object {
        // Anything that is not a letter separates words ("blue." -> "blue").
        private val nonLetterCharacters = Regex("[^a-z]+")

        /**
         * Finds the command in the recognizer's guesses, which arrive best guess first.
         *
         * @return the command named in the first guess that mentions exactly one colour,
         *         or null if no guess mentions a colour, or the matching guess mentions both.
         */
        fun fromHeardPhrases(heardPhrases: List<String>): ColorCommand? {
            for (phrase in heardPhrases) {
                val spokenWords = splitIntoWords(phrase)
                val mentionedCommands = entries.filter { command ->
                    spokenWords.any { word -> word in command.triggerWords }
                }

                if (mentionedCommands.size == 1) return mentionedCommands.single()
                if (mentionedCommands.size > 1) return null // "blue and red" is ambiguous
                // No colour in this guess: try the next, less likely guess.
            }
            return null
        }

        private fun splitIntoWords(phrase: String): Set<String> =
            phrase.lowercase(Locale.ROOT)
                .split(nonLetterCharacters)
                .filter { it.isNotEmpty() }
                .toSet()
    }
}