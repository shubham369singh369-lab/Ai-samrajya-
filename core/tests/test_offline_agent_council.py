import threading
import unittest

from core.offline_agent_council import AGENTS, OfflineAgentCouncil


class OfflineAgentCouncilTests(unittest.TestCase):
    def test_has_five_agents(self):
        self.assertEqual(len(AGENTS), 5)
        self.assertEqual(len({agent.agent_id for agent in AGENTS}), 5)

    def test_emits_messages_and_stops_at_limit(self):
        council = OfflineAgentCouncil(history_path=None, interval_seconds=0.5)
        stop = threading.Event()
        council.run_forever(stop, max_messages=10)
        self.assertEqual(len(council.messages), 10)
        self.assertEqual(council.messages[0].agent_id, "A1")
        self.assertEqual(council.messages[4].agent_id, "A5")
        self.assertEqual(council.messages[5].agent_id, "A1")

    def test_rejects_empty_topic(self):
        with self.assertRaises(ValueError):
            OfflineAgentCouncil(topic="  ", history_path=None)


if __name__ == "__main__":
    unittest.main()
