
class Agent:
    def __init__(self, name, role):
        self.name = name
        self.role = role

    def work(self, task):
        return f"{self.name}: Task received - {task}"


class AISamrajya:
    def __init__(self):
        self.agents = {
            "CEO": Agent("CEO Agent", "Task Manager"),
            "Research": Agent("Research Agent", "Research"),
            "Coding": Agent("Coding Agent", "Programming"),
            "Memory": Agent("Memory Agent", "Knowledge"),
            "Security": Agent("Security Agent", "Safety")
        }

    def assign_task(self, agent_name, task):
        agent = self.agents.get(agent_name)

        if agent is None:
            return "Agent not found"

        return agent.work(task)


if __name__ == "__main__":
    empire = AISamrajya()

    print("AI SAMRAJYA v0.1")
    print(empire.assign_task(
        "Research",
        "Research open-source AI tools"
    ))
