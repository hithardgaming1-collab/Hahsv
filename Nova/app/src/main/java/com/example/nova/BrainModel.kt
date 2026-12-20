package com.example.nova

import java.nio.ByteBuffer
import java.nio.ByteOrder

/** One thing Nova understands. [cmd] is the exact wording Nova's skills already know. */
class BrainIntent(
    val name: String,
    /** "safe" may run by itself when the model is sure; "ask" always asks "Did you mean ...?" first. */
    val risk: String,
    /** Canonical command. {slot} is replaced by what was heard; [ ... {slot} ... ] is only used if every slot in it was heard. */
    val cmd: String,
    /** Slots that must be known before the command can run. */
    val need: List<String>,
    /** Slots the intent can carry. */
    val slots: List<String>
)

class Understanding(val intent: BrainIntent, val prob: Float, val slots: Map<String, String>)

/**
 * Nova's small on-device "understanding" model (about 3 MB, file assets/nova_brain.bin).
 *
 *  1. An intent classifier: the words, word pairs and letter groups of the sentence are hashed into an
 *     embedding table, averaged, passed through one small hidden layer and turned into probabilities over
 *     ~97 things Nova can do (plus "none" = not a command).
 *  2. A slot tagger: a linear model that marks which words are the name, message, time, place and so on.
 *
 * It is pure Kotlin, uses no network, stores nothing and never logs what it is given.
 * tools/brain/ (python) trains the file; brain_ref.py there is the reference this class must agree with.
 */
class BrainModel private constructor(
    private val nb: Int, private val d: Int, private val h: Int, private val c: Int, private val nbt: Int, private val s: Int,
    /** Probabilities are softmax(logits / temp); temp was fitted so that "0.9" really means about 90 %. */
    val temp: Float,
    /** Below [low] the model stays quiet; at or above [high] a "safe" intent may run without asking. */
    val low: Float,
    val high: Float,
    private val tags: List<String>,
    val intents: List<BrainIntent>,
    private val eq: ByteArray, private val es: FloatArray,
    private val w1: FloatArray, private val b1: FloatArray, private val w2: FloatArray, private val b2: FloatArray,
    private val tq: ByteArray, private val ts: FloatArray, private val tb: FloatArray
) {
    private val allowed: Array<BooleanArray> = Array(c) { k ->
        BooleanArray(s).also { a ->
            a[0] = true
            for (slot in intents[k].slots) {
                val t = tags.indexOf(slot)
                if (t >= 0) a[t] = true
            }
        }
    }

    /** Best guess for the (already cleaned) sentence, or null for an empty one. */
    fun understand(text: String): Understanding? {
        val toks = text.split(' ').filter { it.isNotEmpty() }
        if (toks.isEmpty()) return null
        val p = probs(toks)
        var k = 0
        for (i in 1 until c) if (p[i] > p[k]) k = i
        val intent = intents[k]
        val slots = if (intent.slots.isEmpty()) emptyMap() else slots(toks, k)
        return Understanding(intent, p[k], slots)
    }

    internal fun probs(toks: List<String>): FloatArray {
        val ids = intentFeats(toks)
        val acc = FloatArray(d)
        for (id in ids) {
            val sc = es[id]
            val base = id * d
            for (j in 0 until d) acc[j] += eq[base + j] * sc
        }
        val n = ids.size.toFloat()
        for (j in 0 until d) acc[j] /= n
        val z = FloatArray(h)
        for (k in 0 until h) {
            var v = b1[k]
            for (j in 0 until d) v += acc[j] * w1[j * h + k]
            z[k] = if (v > 0f) v else 0f
        }
        val logits = FloatArray(c)
        for (o in 0 until c) {
            var v = b2[o]
            for (k in 0 until h) v += z[k] * w2[k * c + o]
            logits[o] = v / temp
        }
        var mx = logits[0]
        for (o in 1 until c) if (logits[o] > mx) mx = logits[o]
        var sum = 0f
        for (o in 0 until c) {
            logits[o] = Math.exp((logits[o] - mx).toDouble()).toFloat()
            sum += logits[o]
        }
        for (o in 0 until c) logits[o] /= sum
        return logits
    }

    internal fun slots(toks: List<String>, k: Int): Map<String, String> {
        val name = intents[k].name
        val al = allowed[k]
        val tg = IntArray(toks.size)
        val acc = FloatArray(s)
        for (i in toks.indices) {
            java.util.Arrays.fill(acc, 0f)
            for (f in tagFeats(toks, i, name)) {
                val sc = ts[f]
                val base = f * s
                for (j in 0 until s) acc[j] += tq[base + j] * sc
            }
            var best = -1
            var bv = Float.NEGATIVE_INFINITY
            for (j in 0 until s) {
                if (!al[j]) continue
                val v = acc[j] + tb[j]
                if (best < 0 || v > bv) {
                    best = j
                    bv = v
                }
            }
            tg[i] = best
        }
        // a one-word gap between two words of the same slot belongs to that slot
        for (i in 1 until tg.size - 1) if (tg[i] == 0 && tg[i - 1] != 0 && tg[i - 1] == tg[i + 1]) tg[i] = tg[i - 1]
        // the longest run of each slot (the first one on a tie)
        val out = LinkedHashMap<String, String>()
        val bestLen = IntArray(s)
        var i = 0
        while (i < tg.size) {
            if (tg[i] == 0) {
                i++
                continue
            }
            var j = i
            while (j < tg.size && tg[j] == tg[i]) j++
            if (j - i > bestLen[tg[i]]) {
                bestLen[tg[i]] = j - i
                out[tags[tg[i]]] = toks.subList(i, j).joinToString(" ")
            }
            i = j
        }
        return out
    }

    // ----- hashed features: must stay identical to tools/brain/feats.py -----
    private fun intentFeats(toks: List<String>): IntArray {
        val ids = ArrayList<Int>(toks.size * 20 + 2)
        for (w in toks) {
            ids.add(hash("w:$w", nb))
            val p = "<$w>"
            for (n in 3..5) for (i in 0..(p.length - n)) ids.add(hash("c:" + p.substring(i, i + n), nb))
        }
        val n = toks.size
        for (i in -1 until n) {
            val l = if (i < 0) "^" else toks[i]
            val r = if (i + 1 >= n) "\$" else toks[i + 1]
            ids.add(hash("b:$l $r", nb))
        }
        return ids.toIntArray()
    }

    private fun tagFeats(toks: List<String>, i: Int, c: String): IntArray {
        val n = toks.size
        val w = toks[i]
        val p1 = if (i > 0) toks[i - 1] else "^"
        val p2 = if (i > 1) toks[i - 2] else "^"
        val p3 = if (i > 2) toks[i - 3] else "^"
        val n1 = if (i + 1 < n) toks[i + 1] else "\$"
        val n2 = if (i + 2 < n) toks[i + 2] else "\$"
        val pos = minOf(i, 5)
        val rpos = minOf(n - 1 - i, 5)
        val pos4 = minOf(i, 4)
        val rpos4 = minOf(n - 1 - i, 4)
        val shape = if (w.any { it in '0'..'9' }) "d" else "a"
        val fs = arrayOf(
            "b", "w:$w", "p1:$p1", "n1:$n1", "p2:$p2", "n2:$n2", "pw:$p1|$w", "wn:$w|$n1",
            "p21:$p2|$p1", "p321:$p3|$p2|$p1",
            "pre3:" + w.take(3), "suf3:" + w.takeLast(3), "suf2:" + w.takeLast(2), "sh:$shape", "pos:$pos", "rpos:$rpos",
            "ci:$c|w:$w", "ci:$c|p1:$p1", "ci:$c|n1:$n1", "ci:$c|pos:$pos4", "ci:$c|rpos:$rpos4", "ci:$c|p2:$p2", "ci:$c|n2:$n2"
        )
        return IntArray(fs.size) { hash(fs[it], nbt) }
    }

    companion object {
        /** FNV-1a (32 bit) over the UTF-8 bytes, reduced to [mod] buckets. */
        internal fun hash(s: String, mod: Int): Int {
            var h = 2166136261L
            for (b in s.toByteArray(Charsets.UTF_8)) h = ((h xor (b.toLong() and 0xFFL)) * 16777619L) and 0xFFFFFFFFL
            return (h % mod).toInt()
        }

        /** IEEE half precision (as stored in the file) to float. */
        internal fun half(bits: Int): Float {
            val sign = (bits shr 15) and 1
            val e = (bits shr 10) and 0x1F
            val f = bits and 0x3FF
            val v = when (e) {
                0 -> f / 16777216f
                31 -> if (f == 0) Float.POSITIVE_INFINITY else Float.NaN
                else -> Math.scalb(1f + f / 1024f, e - 15)
            }
            return if (sign == 1) -v else v
        }

        /** Reads the file; returns null if it is missing, damaged or from an unknown version. */
        fun load(bytes: ByteArray): BrainModel? = try {
            parse(bytes)
        } catch (e: Exception) {
            null
        }

        private fun parse(bytes: ByteArray): BrainModel? {
            if (bytes.size < 16 || bytes[0] != 'N'.code.toByte() || bytes[1] != 'B'.code.toByte() ||
                bytes[2] != 'R'.code.toByte() || bytes[3] != 'N'.code.toByte()
            ) return null
            val bb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
            val hl = bb.getInt(4)
            if (hl <= 0 || hl > 200_000 || 8 + hl > bytes.size) return null
            val lines = String(bytes, 8, hl, Charsets.UTF_8).split('\n')
            if (lines.firstOrNull() != "NBRN 1") return null
            var dims: List<Int>? = null
            var temp = 1f
            var low = 0.5f
            var high = 0.9f
            var tags: List<String> = emptyList()
            val intents = ArrayList<BrainIntent>()
            for (ln in lines) {
                val f = ln.split('\t')
                when (f[0]) {
                    "dims" -> dims = f.drop(1).map { it.toInt() }
                    "temp" -> temp = f[1].toFloat()
                    "thr" -> {
                        low = f[1].toFloat()
                        high = f[2].toFloat()
                    }
                    "tags" -> tags = f[1].split(',')
                    "intent" -> intents.add(
                        BrainIntent(
                            f[1], f[2], f[3],
                            f[4].split(',').filter { it.isNotEmpty() },
                            f[5].split(',').filter { it.isNotEmpty() }
                        )
                    )
                }
            }
            val dm = dims ?: return null
            val (nb, d, h, c, nbt, s) = dm
            if (nb !in 1..(1 shl 20) || nbt !in 1..(1 shl 20) || d !in 1..256 || h !in 1..1024 || c != intents.size || s != tags.size) return null
            bb.position(8 + hl)
            val eq = ByteArray(nb * d)
            bb.get(eq)
            val es = FloatArray(nb) { half(bb.short.toInt() and 0xFFFF) }
            val w1 = FloatArray(d * h) { bb.float }
            val b1 = FloatArray(h) { bb.float }
            val w2 = FloatArray(h * c) { bb.float }
            val b2 = FloatArray(c) { bb.float }
            val tq = ByteArray(nbt * s)
            bb.get(tq)
            val ts = FloatArray(nbt) { half(bb.short.toInt() and 0xFFFF) }
            val tb = FloatArray(s) { bb.float }
            if (bb.position() != bytes.size) return null
            return BrainModel(nb, d, h, c, nbt, s, temp, low, high, tags, intents, eq, es, w1, b1, w2, b2, tq, ts, tb)
        }

        private operator fun <T> List<T>.component6(): T = this[5]
    }
}
