package com.example.nova

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Checks the Kotlin runtime against tools/brain/brain_ref.py (the python reference): brain_golden.tsv holds what
 * the reference answers for ~1800 sentences. Also tests the policy (what Nova does with a guess) and TimeTidy.
 * Gradle runs unit tests inside the app/ folder, so the paths below are relative to it.
 */
class BrainTest {
    private val model: BrainModel by lazy {
        val m = BrainModel.load(File("src/main/assets/nova_brain.bin").readBytes())
        assertNotNull("nova_brain.bin must load", m)
        m!!
    }

    private fun intent(name: String, risk: String, cmd: String, need: List<String> = emptyList(), slots: List<String> = need) =
        BrainIntent(name, risk, cmd, need, slots)

    private fun u(i: BrainIntent, p: Float, vararg slots: Pair<String, String>) = Understanding(i, p, slots.toMap())

    private val search: (String) -> Reply = { Reply("SEARCH:$it") }

    // ---------------------------------------------------------------- parity with the python reference
    @Test
    fun agrees_with_python_reference() {
        val lines = File("src/test/resources/brain_golden.tsv").readLines().filter { it.isNotBlank() }
        assertTrue(lines.size > 1000)
        var checked = 0
        for (ln in lines) {
            val f = ln.split('\t')
            val text = f[0]
            val wantIntent = f[1]
            val wantProb = f[2].toFloat()
            val gap = f[3].toFloat()
            val wantSlots = f[4].split(';').filter { it.isNotEmpty() }.associate { kv -> kv.substringBefore('=') to kv.substringAfter('=') }
            val got = model.understand(text)!!
            assertEquals("probability for \"$text\"", wantProb, got.prob, 2e-3f)
            if (gap > 2e-3f) {
                assertEquals("intent for \"$text\"", wantIntent, got.intent.name)
                if (got.intent.slots.isNotEmpty()) assertEquals("slots for \"$text\"", wantSlots, got.slots)
                checked++
            }
        }
        assertTrue("most sentences must be clear-cut enough to compare", checked > lines.size * 9 / 10)
    }

    @Test
    fun understands_some_everyday_wordings() {
        fun top(t: String) = model.understand(Cleaner.clean(t))!!
        assertEquals("call", top("give mom a ring").intent.name)
        assertEquals("mom", top("give mom a ring").slots["name"])
        assertEquals("torch_on", top("it is too dark in here").intent.name)
        assertEquals("bri_down", top("the screen is too bright").intent.name)
        assertEquals("alarm", top("wake me up at 6 am").intent.name)
        assertEquals("none", top("what is the capital of france").intent.name)
    }

    @Test
    fun broken_files_are_ignored() {
        assertNull(BrainModel.load(ByteArray(0)))
        assertNull(BrainModel.load(ByteArray(100) { 7 }))
        val real = File("src/main/assets/nova_brain.bin").readBytes()
        assertNull(BrainModel.load(real.copyOf(real.size - 5)))
        assertNull(BrainModel.load(real.copyOf(real.size + 5)))
    }

    @Test
    fun empty_sentence_is_nothing() {
        assertNull(model.understand(""))
        assertNull(model.understand("   "))
    }

    @Test
    fun file_is_small_enough() {
        val size = File("src/main/assets/nova_brain.bin").length()
        assertTrue("model is $size bytes", size in 2_000_000..4_000_000)
    }

    // ---------------------------------------------------------------- policy
    private val torch = intent("torch_on", "safe", "turn on the flashlight")
    private val call = intent("call", "ask", "call {name}", listOf("name"))
    private val alarm = intent("alarm", "ask", "set an alarm for {time}", emptyList(), listOf("time"))
    private val weather = intent("weather", "safe", "what is the weather[ in {city}]", emptyList(), listOf("city"))
    private val none = intent("none", "none", "")

    @Test
    fun safe_and_sure_runs_by_itself() {
        var ran: String? = null
        val r = BrainPolicy.decide(u(torch, 0.95f), "its dark here", 0.5f, 0.9f, { ran = it; Reply("ok") }, search)
        assertEquals("turn on the flashlight", ran)
        assertEquals("ok", r!!.text)
    }

    @Test
    fun safe_but_unsure_asks_first() {
        var ran: String? = null
        val r = BrainPolicy.decide(u(torch, 0.7f), "its dark here", 0.5f, 0.9f, { ran = it; Reply("ok") }, search)!!
        assertNull(ran)
        assertEquals("Did you mean turn on the flashlight?", r.text)
        assertEquals("ok", r.followUp!!("yes").text)
        assertEquals("turn on the flashlight", ran)
    }

    @Test
    fun saying_no_goes_back_to_the_search_offer() {
        val r = BrainPolicy.decide(u(torch, 0.7f), "its dark here", 0.5f, 0.9f, { Reply("ok") }, search)!!
        assertEquals("SEARCH:its dark here", r.followUp!!("no").text)
        assertEquals("SEARCH:its dark here", r.followUp!!("something else").text)
    }

    @Test
    fun risky_commands_always_ask_even_when_sure() {
        var ran = false
        val r = BrainPolicy.decide(u(call, 0.99f, "name" to "mom"), "give mom a ring", 0.5f, 0.9f, { ran = true; Reply("calling") }, search)!!
        assertEquals("Did you mean call mom?", r.text)
        assertTrue(!ran)
        val r2 = BrainPolicy.decide(u(alarm, 0.99f, "time" to "half past 6"), "wake me at half past 6", 0.5f, 0.9f, { Reply("set") }, search)!!
        assertEquals("Did you mean set an alarm for 6:30?", r2.text)
    }

    @Test
    fun not_a_command_or_not_sure_enough_does_nothing() {
        assertNull(BrainPolicy.decide(u(none, 0.99f), "what is the capital of france", 0.5f, 0.9f, { Reply("x") }, search))
        assertNull(BrainPolicy.decide(u(torch, 0.4f), "hmm", 0.5f, 0.9f, { Reply("x") }, search))
    }

    @Test
    fun missing_name_is_asked_for_when_sure_and_then_runs() {
        var ran: String? = null
        val r = BrainPolicy.decide(u(call, 0.97f), "give someone a ring", 0.5f, 0.9f, { ran = it; Reply("calling") }, search)!!
        assertEquals("Who should I call?", r.text)
        assertNull(ran)
        assertEquals("calling", r.followUp!!("raju").text)
        assertEquals("call raju", ran)
        assertEquals("Okay.", r.followUp!!("never mind").text)
    }

    @Test
    fun missing_name_with_a_shaky_guess_is_left_alone() {
        assertNull(BrainPolicy.decide(u(call, 0.7f), "ring ring", 0.5f, 0.9f, { Reply("x") }, search))
    }

    @Test
    fun one_word_never_runs_by_itself() {
        val r = BrainPolicy.decide(u(torch, 0.99f), "dark", 0.5f, 0.9f, { Reply("ok") }, search)!!
        assertEquals("Did you mean turn on the flashlight?", r.text)
    }

    @Test
    fun optional_parts_of_a_command() {
        assertEquals("what is the weather", BrainPolicy.build("what is the weather[ in {city}]", emptyMap()))
        assertEquals("what is the weather in pune", BrainPolicy.build("what is the weather[ in {city}]", mapOf("city" to "pune")))
        assertNull(BrainPolicy.build("call {name}", emptyMap()))
        assertEquals("text mom saying i am late", BrainPolicy.build("text {name} saying {msg}", mapOf("name" to "mom", "msg" to "i am late")))
        assertEquals("remind me to call mom at 6 pm", BrainPolicy.build("remind me to {task}[ {time}]", mapOf("task" to "call mom", "time" to "at 6 pm")))
        assertEquals("remind me to call mom", BrainPolicy.build("remind me to {task}[ {time}]", mapOf("task" to "call mom")))
    }

    @Test
    fun weather_without_a_city_runs() {
        var ran: String? = null
        BrainPolicy.decide(u(weather, 0.95f), "will it rain today", 0.5f, 0.9f, { ran = it; Reply("ok") }, search)
        assertEquals("what is the weather", ran)
    }

    @Test
    fun clock_phrases_become_clock_times() {
        assertEquals("at 6:30", TimeTidy.tidy("at half past 6"))
        assertEquals("6:15 pm", TimeTidy.tidy("quarter past 6 pm"))
        assertEquals("6:45", TimeTidy.tidy("quarter to 7"))
        assertEquals("12:45 am", TimeTidy.tidy("quarter to 1 am"))
        assertEquals("5:10", TimeTidy.tidy("10 past 5"))
        assertEquals("5:50", TimeTidy.tidy("10 to 6"))
        assertEquals("tomorrow at 9", TimeTidy.tidy("tomorrow at 9"))
        assertEquals("in 20 minutes", TimeTidy.tidy("in 20 minutes"))
        assertEquals("6:30 am", TimeTidy.tidy("6:30 am"))
    }
}
