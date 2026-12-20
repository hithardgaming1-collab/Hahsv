package com.example.nova

import android.content.Context

/**
 * Glue between Router and the model. Loads assets/nova_brain.bin once (about 3 MB, only when first needed)
 * and offers [rescue], which Router calls only after every skill has said "not mine".
 * If the file is missing or damaged, rescue simply returns null and Nova behaves exactly as before.
 */
object Brain {
    private val lock = Any()

    @Volatile
    private var model: BrainModel? = null

    @Volatile
    private var tried = false

    private fun model(context: Context): BrainModel? {
        model?.let { return it }
        synchronized(lock) {
            if (!tried) {
                tried = true
                model = try {
                    context.applicationContext.assets.open("nova_brain.bin").use { BrainModel.load(it.readBytes()) }
                } catch (e: Exception) {
                    null
                }
            }
        }
        return model
    }

    /** Lets go of the memory (a few MB); the model is read again the next time it is needed. */
    fun release() {
        synchronized(lock) {
            model = null
            tried = false
        }
    }

    /**
     * @param q   the cleaned sentence
     * @param run runs a command text through the skills
     */
    fun rescue(a: AssistantContext, q: String, run: (String) -> Reply?): Reply? {
        val m = model(a.app) ?: return null
        val u = m.understand(q) ?: return null
        return BrainPolicy.decide(u, q, m.low, m.high, run) { text ->
            Replies.offerSearch(a, text, "Okay, sorry about that.")
        }
    }
}
