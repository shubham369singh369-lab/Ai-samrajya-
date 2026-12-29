package com.godai

/**
 * Fifteen local discussion personas. Rule-based only; no model, network,
 * API key, or background service is required.
 */
object OfflineCouncilEngine {
    private data class Agent(val name: String, val role: String, val focus: String)

    private val agents = listOf(
        Agent("Commander AI", "Coordinator", "set the objective, assign priorities, and keep the discussion on track"),
        Agent("Research AI", "Evidence & Questions", "separate verified facts from assumptions and identify missing evidence"),
        Agent("Builder AI", "Engineering", "design small modules, interfaces, implementation steps, and tests"),
        Agent("Safety Auditor AI", "Risk & Quality", "review privacy, permissions, failure recovery, and unintended side effects"),
        Agent("Optimizer AI", "Improvements", "reduce complexity, API use, latency, and resource consumption"),
        Agent("Architect AI", "System Architecture", "define components, data flow, boundaries, and integration contracts"),
        Agent("Security AI", "Defensive Security", "identify vulnerabilities and recommend defensive controls"),
        Agent("Tester AI", "Testing & QA", "create test cases, edge cases, regression checks, and acceptance criteria"),
        Agent("Data Analyst AI", "Data & Metrics", "choose measurable indicators and analyze results without inventing data"),
        Agent("UX Designer AI", "User Experience", "make screens, wording, and user flows simple and accessible"),
        Agent("Performance AI", "Performance", "check memory, CPU, battery, startup time, and responsiveness"),
        Agent("Privacy AI", "Privacy & Storage", "minimize collected data and protect local secrets and user information"),
        Agent("Documentation AI", "Documentation", "write clear setup steps, usage notes, and change records"),
        Agent("Release Manager AI", "Build & Release", "check versioning, build reproducibility, compatibility, and release readiness"),
        Agent("Critique AI", "Independent Critic", "challenge weak assumptions and point out what still needs proof")
    )

    fun agentCount(): Int = agents.size

    fun message(index: Int, topic: String, round: Int, previous: String): String {
        require(index in agents.indices) { "Unknown agent index" }
        val agent = agents[index]
        val context = previous.take(180).ifBlank { "Discussion has just started." }
        val body = "Round $round: For '$topic', my contribution is to ${agent.focus}. " +
            "I will build on the previous contribution while keeping claims testable. " +
            "Previous context: $context"
        return "${agent.name} • ${agent.role}\n$body"
    }
}
