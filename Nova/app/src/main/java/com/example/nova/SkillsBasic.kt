package com.example.nova

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random

object ControlSkill : Skill {
    private val dismiss = Regex(
        "^(?:stop|cancel|nevermind|never mind|nothing|forget it|exit|quit|dismiss|thats all|thats it|thanks nova|ok thanks|okay thanks)$"
    )

    override fun handle(q: String, a: AssistantContext): Reply? = when {
        dismiss.matches(q) -> Reply("Okay.")
        q.has("stop listening", "go to sleep", "turn off wake word", "disable wake word", "stop wake word") -> {
            a.prefs.wakeEnabled = false
            Reply("Okay, I've stopped listening for the wake phrase. Open the Nova app to turn it back on.")
        }
        q.has("repeat that", "say that again", "what did you say", "come again") ->
            Reply(a.lastReply.ifBlank { "I haven't said anything yet." })
        q.has("delete all my data", "forget everything", "erase my data", "wipe my data") ->
            Reply("This deletes your notes, lists and reminders. Are you sure?") { ans ->
                if (isYes(ans)) {
                    a.lists.clearAll()
                    a.reminders.clear()
                    Reply("Done. Everything is deleted.")
                } else {
                    Reply("Okay, I kept everything.")
                }
            }
        else -> null
    }
}

object TimeSkill : Skill {
    private val timeRe = Regex(
        "(?:what(?:s| is) the time|what time is it|current time|tell me the time|time now|whats the time now)"
    )
    private val dateRe = Regex(
        "(?:what(?:s| is) the date|what(?:s| is) todays date|todays date|what day is it|what day is today|which day is it|whats today|current date|what date is it)"
    )

    override fun handle(q: String, a: AssistantContext): Reply? {
        val now = Date()
        return when {
            timeRe.containsMatchIn(q) ->
                Reply("It's " + SimpleDateFormat("h:mm a", Locale.getDefault()).format(now) + ".")
            dateRe.containsMatchIn(q) ->
                Reply("Today is " + SimpleDateFormat("EEEE, d MMMM yyyy", Locale.getDefault()).format(now) + ".")
            q.has("what year is it", "which year is it") ->
                Reply("It's " + SimpleDateFormat("yyyy", Locale.getDefault()).format(now) + ".")
            else -> null
        }
    }
}

object CalcSkill : Skill {
    private val pctRe = Regex("""(\d+(?:\.\d+)?) percent of (\d+(?:\.\d+)?)""")
    private val sqrtRe = Regex("""square root of (\d+(?:\.\d+)?)""")
    private val exprRe = Regex("""\d+(?:\.\d+)?(?:\s*[-+*/^]\s*\d+(?:\.\d+)?)+""")

    override fun handle(q: String, a: AssistantContext): Reply? {
        pctRe.find(q)?.let {
            val r = it.groupValues[1].toDouble() * it.groupValues[2].toDouble() / 100.0
            return Reply("${it.groupValues[1]} percent of ${it.groupValues[2]} is ${Fmt.num(r)}.")
        }
        sqrtRe.find(q)?.let {
            return Reply("The square root of ${it.groupValues[1]} is ${Fmt.num(Math.sqrt(it.groupValues[1].toDouble()))}.")
        }
        val hasOperator = q.has("plus", "minus", "times", "multiplied", "divided", "over", "power", "into") ||
            Regex("""\d\s*[+*/^]\s*\d""").containsMatchIn(q)
        if (!hasOperator) return null

        val e = " $q "
            .replace(" multiplied by ", " * ").replace(" times ", " * ").replace(" into ", " * ")
            .replace(" divided by ", " / ").replace(" over ", " / ")
            .replace(" plus ", " + ").replace(" minus ", " - ")
            .replace(" to the power of ", " ^ ").replace(" power ", " ^ ")
        val m = exprRe.find(e) ?: return null
        val result = try {
            Expr(m.value.replace(" ", "")).parse()
        } catch (ex: Exception) {
            return null
        }
        if (result.isNaN() || result.isInfinite()) return Reply("I can't calculate that.")
        return Reply("The answer is ${Fmt.num(result)}.")
    }

    /** Tiny recursive-descent calculator: + - * / ^ with the usual precedence. */
    private class Expr(private val s: String) {
        private var i = 0

        fun parse(): Double = expr()

        private fun peek(): Char = if (i < s.length) s[i] else '\u0000'

        private fun expr(): Double {
            var v = term()
            while (true) {
                val c = peek()
                if (c == '+') { i++; v += term() }
                else if (c == '-') { i++; v -= term() }
                else break
            }
            return v
        }

        private fun term(): Double {
            var v = power()
            while (true) {
                val c = peek()
                if (c == '*') { i++; v *= power() }
                else if (c == '/') { i++; v /= power() }
                else break
            }
            return v
        }

        private fun power(): Double {
            val base = number()
            return if (peek() == '^') { i++; Math.pow(base, power()) } else base
        }

        private fun number(): Double {
            val start = i
            while (i < s.length && (s[i].isDigit() || s[i] == '.')) i++
            return s.substring(start, i).toDouble()
        }
    }
}

object UnitSkill : Skill {
    private class U(val kind: String, val factor: Double)

    private val units: Map<String, U> = mapOf(
        // length (metres)
        "meter" to U("len", 1.0), "metre" to U("len", 1.0),
        "kilometer" to U("len", 1000.0), "kilometre" to U("len", 1000.0), "km" to U("len", 1000.0),
        "centimeter" to U("len", 0.01), "centimetre" to U("len", 0.01), "cm" to U("len", 0.01),
        "millimeter" to U("len", 0.001), "millimetre" to U("len", 0.001), "mm" to U("len", 0.001),
        "mile" to U("len", 1609.344), "yard" to U("len", 0.9144),
        "foot" to U("len", 0.3048), "feet" to U("len", 0.3048), "ft" to U("len", 0.3048),
        "inch" to U("len", 0.0254),
        // mass (kilograms)
        "kilogram" to U("mass", 1.0), "kilo" to U("mass", 1.0), "kg" to U("mass", 1.0),
        "gram" to U("mass", 0.001), "gm" to U("mass", 0.001),
        "pound" to U("mass", 0.45359237), "lb" to U("mass", 0.45359237),
        "ounce" to U("mass", 0.028349523), "oz" to U("mass", 0.028349523),
        // volume (litres)
        "liter" to U("vol", 1.0), "litre" to U("vol", 1.0),
        "milliliter" to U("vol", 0.001), "millilitre" to U("vol", 0.001), "ml" to U("vol", 0.001),
        "gallon" to U("vol", 3.785411784), "cup" to U("vol", 0.2365882365),
        // temperature (special-cased)
        "celsius" to U("temp", 1.0), "centigrade" to U("temp", 1.0),
        "fahrenheit" to U("temp", 1.0), "kelvin" to U("temp", 1.0)
    )

    private val toRe = Regex("""(\d+(?:\.\d+)?)\s*(?:degrees? )?([a-z]+)\s+(?:to|in|into)\s+(?:degrees? )?([a-z]+)""")
    private val howManyRe = Regex("""how many ([a-z]+) (?:are |is )?(?:in |there in )?(\d+(?:\.\d+)?)\s*([a-z]+)""")

    private fun key(u: String): String? =
        listOf(u, u.removeSuffix("s"), u.removeSuffix("es")).firstOrNull { units.containsKey(it) }

    override fun handle(q: String, a: AssistantContext): Reply? {
        val m1 = toRe.find(q)
        val m2 = howManyRe.find(q)
        val parsed: Triple<Double, String, String> = when {
            m2 != null -> Triple(m2.groupValues[2].toDouble(), m2.groupValues[3], m2.groupValues[1])
            m1 != null && q.has("convert", "how much", "what is", "whats") ->
                Triple(m1.groupValues[1].toDouble(), m1.groupValues[2], m1.groupValues[3])
            else -> return null
        }
        val (value, fromRaw, toRaw) = parsed
        val fk = key(fromRaw) ?: return null
        val tk = key(toRaw) ?: return null
        val f = units.getValue(fk)
        val t = units.getValue(tk)
        if (f.kind != t.kind) return Reply("I can't convert $fromRaw to $toRaw.")

        val out = if (f.kind == "temp") {
            val c = when (fk) {
                "fahrenheit" -> (value - 32) * 5 / 9
                "kelvin" -> value - 273.15
                else -> value
            }
            when (tk) {
                "fahrenheit" -> c * 9 / 5 + 32
                "kelvin" -> c + 273.15
                else -> c
            }
        } else {
            value * f.factor / t.factor
        }
        return Reply("${Fmt.num(value)} $fromRaw is ${Fmt.num(out)} $toRaw.")
    }
}

object SmallTalkSkill : Skill {
    private val jokes = listOf(
        "Why don't programmers like nature? It has too many bugs.",
        "I told my phone I needed space. Now it won't stop showing me storage warnings.",
        "Why did the smartphone go to therapy? It had too many unresolved notifications.",
        "I'd tell you a UDP joke, but you might not get it.",
        "Why was the computer cold? It left its Windows open.",
        "What do you call a sleeping bull? A bulldozer.",
        "Why did the scarecrow win an award? He was outstanding in his field.",
        "I asked the charger how it was doing. It said it was fully drained of energy.",
        "Why can't a bicycle stand on its own? It's two tired.",
        "What's a computer's favourite snack? Microchips."
    )
    private val facts = listOf(
        "Honey never spoils. Archaeologists have eaten honey from ancient Egyptian tombs.",
        "A day on Venus is longer than a year on Venus.",
        "Octopuses have three hearts and blue blood.",
        "The Eiffel Tower grows about fifteen centimetres taller in summer because metal expands in heat.",
        "Bananas are berries, but strawberries are not.",
        "India has more than one hundred thousand post offices, the largest postal network in the world.",
        "The shortest war in history lasted about thirty eight minutes."
    )
    private val greetRe = Regex("^(?:hello|hi|hey|namaste|hello there|hi there|hey there|yo)$")
    private val randomRe = Regex("""(?:random number|pick a number|number) between (\d+) and (\d+)""")

    override fun handle(q: String, a: AssistantContext): Reply? {
        randomRe.find(q)?.let {
            val lo = minOf(it.groupValues[1].toInt(), it.groupValues[2].toInt())
            val hi = maxOf(it.groupValues[1].toInt(), it.groupValues[2].toInt())
            return Reply("How about ${Random.nextInt(lo, hi + 1)}.")
        }
        return when {
            greetRe.matches(q) -> Reply("Hello! How can I help?")
            q.has("good morning") -> Reply("Good morning! Hope you have a great day.")
            q.has("good afternoon") -> Reply("Good afternoon!")
            q.has("good evening") -> Reply("Good evening!")
            q.has("good night") -> Reply("Good night. Sleep well!")
            q.has("how are you", "how are you doing") -> Reply("I'm doing great, thanks for asking. What can I do for you?")
            q.has("thank you", "thanks", "thank you nova") -> Reply("You're welcome!")
            q.has("who are you", "what is your name", "whats your name", "who made you") ->
                Reply("I'm Nova, your private assistant. I listen and think right here on your phone.")
            q.has("are you listening", "can you hear me") -> Reply("Yes, I can hear you.")
            q.has("i love you") -> Reply("That's kind of you. I'm just software, but I'm glad to help.")
            q.has("joke") -> Reply(jokes.random())
            q.has("fun fact", "random fact", "tell me a fact", "interesting fact") -> Reply(facts.random())
            q.has("flip a coin", "toss a coin", "heads or tails") ->
                Reply(if (Random.nextBoolean()) "Heads." else "Tails.")
            q.has("roll a dice", "roll a die", "roll the dice", "throw a dice") ->
                Reply("You rolled a ${Random.nextInt(1, 7)}.")
            else -> null
        }
    }
}

object UtilitySkill : Skill {
    private val spellRe = Regex("^spell (?:the word )?([a-z]+)$")
    private val sayRe = Regex("^(?:say|repeat after me|speak) (.+)$")

    override fun handle(q: String, a: AssistantContext): Reply? {
        spellRe.find(q)?.let {
            val w = it.groupValues[1]
            return Reply("$w is spelled ${w.toCharArray().joinToString(", ") { c -> c.uppercase() }}.")
        }
        sayRe.find(q)?.let { return Reply(it.groupValues[1]) }
        return null
    }
}

object HelpSkill : Skill {
    override fun handle(q: String, a: AssistantContext): Reply? {
        if (!q.has("what can you do", "help", "help me", "what are your features", "what can i say", "your abilities")) return null
        return Reply(
            "I can set alarms, timers and reminders, call people, send texts and WhatsApp messages, " +
                "open apps, change volume and brightness, turn the flashlight on and off, keep notes and lists, " +
                "do maths and unit conversions, control music, read your notifications, scroll and tap on the screen, " +
                "open Dragon Shield to scan a download for viruses before you install it, " +
                "and tell you the weather if you allow online lookups. Everything is processed on your phone."
        )
    }
}
