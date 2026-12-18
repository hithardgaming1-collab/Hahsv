package com.example.nova

import java.util.concurrent.CopyOnWriteArrayList

enum class Phase { IDLE, WAKE, LISTENING, THINKING, SPEAKING }

data class AssistantState(
    val phase: Phase = Phase.IDLE,
    val heard: String = "",
    val reply: String = ""
)

/** Tiny in-process pub/sub so the app screen and the assistant overlay can show what is happening. */
object StateHub {
    @Volatile
    var state = AssistantState()
        private set

    private val listeners = CopyOnWriteArrayList<(AssistantState) -> Unit>()

    fun add(listener: (AssistantState) -> Unit) {
        listeners.add(listener)
        listener(state)
    }

    fun remove(listener: (AssistantState) -> Unit) {
        listeners.remove(listener)
    }

    @Synchronized
    fun update(change: (AssistantState) -> AssistantState) {
        state = change(state)
        val snapshot = state
        listeners.forEach { it(snapshot) }
    }
}
