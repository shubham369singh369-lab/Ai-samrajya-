
import os
import json
import urllib.request
import urllib.error


class HybridAI:

    def __init__(self):
        self.gemini_key = os.getenv("GEMINI_API_KEY")
        self.local_url = os.getenv(
            "LOCAL_AI_URL",
            "http://127.0.0.1:1234/v1/chat/completions"
        )

    def ask_local(self, prompt):
        data = {
            "model": "local-model",
            "messages": [
                {"role": "user", "content": prompt}
            ]
        }

        request = urllib.request.Request(
            self.local_url,
            data=json.dumps(data).encode(),
            headers={"Content-Type": "application/json"}
        )

        with urllib.request.urlopen(request, timeout=30) as response:
            result = json.loads(response.read())

        return result["choices"][0]["message"]["content"]

    def ask_cloud(self, prompt):
        if not self.gemini_key:
            raise RuntimeError("Cloud API key not configured")

        url = (
            "https://generativelanguage.googleapis.com/"
            "v1beta/models/gemini-2.5-flash:generateContent"
            "?key=" + self.gemini_key
        )

        data = {
            "contents": [{
                "parts": [{"text": prompt}]
            }]
        }

        request = urllib.request.Request(
            url,
            data=json.dumps(data).encode(),
            headers={"Content-Type": "application/json"}
        )

        with urllib.request.urlopen(request, timeout=30) as response:
            result = json.loads(response.read())

        return result["candidates"][0]["content"]["parts"][0]["text"]

    def ask(self, prompt):
        try:
            answer = self.ask_local(prompt)
            return "LOCAL AI: " + answer

        except Exception:
            try:
                answer = self.ask_cloud(prompt)
                return "CLOUD AI: " + answer

            except Exception as error:
                return (
                    "AI unavailable. Check local server "
                    "or cloud API configuration. "
                    + str(error)
                )


if __name__ == "__main__":
    ai = HybridAI()
    print(ai.ask("Introduce AI Samrajya"))
