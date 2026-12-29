"""Offline five-agent discussion engine for GOD AI.

This is a deterministic, rule-based council (not an LLM). It needs no API,
network, or external packages. Call run_forever(stop_event, on_message=...)
from an app worker/thread and set stop_event to stop it.
"""
from __future__ import annotations

from dataclasses import asdict, dataclass
from datetime import datetime, timezone
import json
from pathlib import Path
import threading
import time
from typing import Callable, Optional


@dataclass(frozen=True)
class Agent:
    agent_id: str
    name: str
    role: str
    instruction: str


AGENTS = (
    Agent("A1", "Commander AI", "Coordinator",
          "Keep the discussion focused; summarize the current goal and assign the next angle."),
    Agent("A2", "Research AI", "Research",
          "Identify what is known, what is uncertain, and what should be verified."),
    Agent("A3", "Coder AI", "Engineering",
          "Suggest a small, practical implementation step and explain its dependencies."),
    Agent("A4", "Analyst AI", "Quality & Safety",
          "Challenge assumptions; identify failure cases, privacy risks, and test criteria."),
    Agent("A5", "Creative AI", "Ideas",
          "Offer a useful alternative or improvement, without repeating earlier points."),
)


@dataclass
class ChatMessage:
    sequence: int
    timestamp: str
    agent_id: str
    agent_name: str
    role: str
    text: str


class OfflineAgentCouncil:
    """Five rule-based agents that respond to the preceding chat context."""

    def __init__(self, topic: str = "Improve GOD AI safely",
                 history_path: Optional[str] = "data/offline_council.json",
                 interval_seconds: float = 2.0) -> None:
        if not topic.strip():
            raise ValueError("topic cannot be empty")
        if interval_seconds < 0.5:
            raise ValueError("interval_seconds must be at least 0.5")
        self.topic = topic.strip()
        self.history_path = Path(history_path) if history_path else None
        self.interval_seconds = interval_seconds
        self._messages: list[ChatMessage] = []
        self._lock = threading.Lock()

    @property
    def messages(self) -> list[ChatMessage]:
        with self._lock:
            return list(self._messages)

    def _respond(self, agent: Agent, previous: Optional[ChatMessage],
                 round_number: int) -> str:
        previous_text = previous.text if previous else "No earlier messages."
        if agent.agent_id == "A1":
            return (f"Topic: {self.topic}. Round {round_number}: let's keep one shared "
                    "goal, hear each specialist, and finish with a practical next step.")
        if agent.agent_id == "A2":
            return (f"Research view: the current discussion is about '{self.topic}'. "
                    "We should separate verified facts from assumptions and list any "
                    f"missing evidence. Previous point: {previous_text[:220]}")
        if agent.agent_id == "A3":
            return (f"Engineering view: build this in small modules, keep the interface "
                    "separate from the discussion engine, and add tests before wiring "
                    f"it into Android. Previous point: {previous_text[:220]}")
        if agent.agent_id == "A4":
            return (f"Review: test invalid input, app restart, storage failure, and Stop "
                    "behavior. Do not claim this rule-based engine is a full language "
                    f"model. Previous point: {previous_text[:220]}")
        return (f"Improvement idea: show each agent with a distinct name, timestamp, "
                "and role; let the user pause or stop the stream and review saved "
                f"messages. Previous point: {previous_text[:220]}")

    def _save(self) -> None:
        if not self.history_path:
            return
        self.history_path.parent.mkdir(parents=True, exist_ok=True)
        payload = [asdict(item) for item in self._messages[-500:]]
        temp_path = self.history_path.with_suffix(self.history_path.suffix + ".tmp")
        temp_path.write_text(json.dumps(payload, ensure_ascii=False, indent=2),
                             encoding="utf-8")
        temp_path.replace(self.history_path)

    def run_forever(self, stop_event: threading.Event,
                    on_message: Optional[Callable[[ChatMessage], None]] = None,
                    max_messages: Optional[int] = None) -> None:
        """Emit messages until stop_event is set; max_messages is useful in tests."""
        if max_messages is not None and max_messages < 1:
            raise ValueError("max_messages must be positive")
        sequence = 0
        round_number = 1
        previous: Optional[ChatMessage] = None
        while not stop_event.is_set():
            for agent in AGENTS:
                if stop_event.is_set():
                    break
                sequence += 1
                message = ChatMessage(
                    sequence=sequence,
                    timestamp=datetime.now(timezone.utc).isoformat(),
                    agent_id=agent.agent_id,
                    agent_name=agent.name,
                    role=agent.role,
                    text=self._respond(agent, previous, round_number),
                )
                with self._lock:
                    self._messages.append(message)
                    self._save()
                if on_message:
                    on_message(message)
                previous = message
                if max_messages is not None and sequence >= max_messages:
                    return
                if stop_event.wait(self.interval_seconds):
                    return
            round_number += 1


def main() -> None:
    council = OfflineAgentCouncil()
    stop_event = threading.Event()
    print("GOD AI Offline Council — press Ctrl+C to stop")
    try:
        council.run_forever(stop_event, on_message=lambda item: print(
            f"\n[{item.agent_id}] {item.agent_name} ({item.role})\n{item.text}"
        ))
    except KeyboardInterrupt:
        stop_event.set()
        print("\nCouncil stopped.")


if __name__ == "__main__":
    main()
