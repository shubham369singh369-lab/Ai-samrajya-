package com.godai

/**
 * Five local discussion personas. This is intentionally rule-based: it works
 * without a model, network, API key, or background service.
 */
object OfflineCouncilEngine {
    private val names = listOf(
        "Commander AI", "Research AI", "Builder AI", "Safety Auditor AI", "Optimizer AI"
    )
    private val roles = listOf(
        "Coordinator", "Evidence & Questions", "Engineering", "Risk & Quality", "Improvements"
    )

    fun agentCount(): Int = names.size

    fun message(index: Int, topic: String, round: Int, previous: String): String {
        require(index in names.indices) { "Unknown agent index" }
        val context = previous.take(180).ifBlank { "Discussion has just started." }
        val body = when (index) {
            0 -> "Round $round: Objective is to improve '$topic'. I will keep the team focused and ask each specialist for one concrete contribution."
            1 -> "Research view: for '$topic', separate verified facts from assumptions. Identify what evidence, inputs, and success measures are still missing. Context: $context"
            2 -> "Builder view: turn '$topic' into small modules with clear interfaces. Start with the smallest useful feature, then add tests before integration. Context: $context"
            3 -> "Safety review: check privacy, permissions, failure recovery, and unintended side effects. Any sensitive or irreversible action must require the owner's approval. Context: $context"
            else -> "Optimization idea: reduce API calls, keep offline features useful, record measurable test results, and avoid claiming capabilities that are not implemented. Context: $context"
        }
        return "${names[index]} • ${roles[index]}\n$body"
    }
}
