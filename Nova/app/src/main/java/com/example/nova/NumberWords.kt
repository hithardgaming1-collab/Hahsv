package com.example.nova

/**
 * Offline speech recognisers write numbers as words ("set a timer for five minutes").
 * This converts runs of number words into digits so the command skills can parse them.
 *
 *   "five minutes"          -> "5 minutes"
 *   "seven thirty"          -> "7 30"         (two separate numbers, handy for clock times)
 *   "two thousand twenty"   -> "2020"
 *   "nine eight seven six"  -> "9 8 7 6"      (digits dictated one by one stay separate)
 *   "two point five"        -> "2.5"
 */
object NumberWords {
    private val ones = listOf(
        "zero", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine", "ten",
        "eleven", "twelve", "thirteen", "fourteen", "fifteen", "sixteen", "seventeen", "eighteen", "nineteen"
    )
    private val tens = mapOf(
        "twenty" to 20, "thirty" to 30, "forty" to 40, "fourty" to 40, "fifty" to 50,
        "sixty" to 60, "seventy" to 70, "eighty" to 80, "ninety" to 90
    )
    private val scales = mapOf(
        "thousand" to 1_000L, "lakh" to 100_000L, "lakhs" to 100_000L, "lac" to 100_000L,
        "million" to 1_000_000L, "crore" to 10_000_000L, "billion" to 1_000_000_000L
    )
    // "the one", "no one" etc. should stay words
    private val keepOneAfter = setOf("the", "no", "any", "this", "that", "which", "every", "each", "another", "some")

    private const val NONE = 0
    private const val UNIT = 1
    private const val TEEN = 2
    private const val TENS = 3
    private const val HUNDRED = 4
    private const val SCALE = 5

    private fun isNumberWord(w: String) =
        ones.contains(w) || tens.containsKey(w) || w == "hundred" || scales.containsKey(w)

    fun normalize(text: String): String {
        val tokens = text.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        val out = ArrayList<String>()
        var i = 0
        while (i < tokens.size) {
            val first = tokens[i]
            if (!isNumberWord(first)) {
                out.add(first); i++; continue
            }
            // A lone "one" after words like "the" is just a word.
            val nextIsNumber = i + 1 < tokens.size && isNumberWord(tokens[i + 1])
            if (first == "one" && !nextIsNumber && i > 0 && tokens[i - 1] in keepOneAfter) {
                out.add(first); i++; continue
            }

            var total = 0L
            var cur = 0L
            var last = NONE
            var j = i
            loop@ while (j < tokens.size) {
                val w = tokens[j]
                val idx = ones.indexOf(w)
                when {
                    idx in 0..9 -> {
                        if (last == NONE || last == TENS || last == HUNDRED || last == SCALE) {
                            cur += idx; last = UNIT
                        } else break@loop
                    }
                    idx in 10..19 -> {
                        if (last == NONE || last == HUNDRED || last == SCALE) {
                            cur += idx; last = TEEN
                        } else break@loop
                    }
                    tens.containsKey(w) -> {
                        if (last == NONE || last == HUNDRED || last == SCALE) {
                            cur += tens.getValue(w); last = TENS
                        } else break@loop
                    }
                    w == "hundred" -> {
                        cur = if (cur == 0L) 100 else cur * 100
                        last = HUNDRED
                    }
                    scales.containsKey(w) -> {
                        total += (if (cur == 0L) 1 else cur) * scales.getValue(w)
                        cur = 0; last = SCALE
                    }
                    w == "and" && (last == HUNDRED || last == SCALE) &&
                        j + 1 < tokens.size && isNumberWord(tokens[j + 1]) -> { /* "one hundred and five" */ }
                    else -> break@loop
                }
                j++
            }
            var value = (total + cur).toString()
            // decimals: "two point five"
            if (j + 1 < tokens.size && tokens[j] == "point" && ones.indexOf(tokens[j + 1]) in 0..9) {
                val sb = StringBuilder("$value.")
                var k = j + 1
                while (k < tokens.size && ones.indexOf(tokens[k]) in 0..9) {
                    sb.append(ones.indexOf(tokens[k])); k++
                }
                value = sb.toString()
                j = k
            }
            out.add(value)
            i = j
        }
        return out.joinToString(" ")
    }
}
