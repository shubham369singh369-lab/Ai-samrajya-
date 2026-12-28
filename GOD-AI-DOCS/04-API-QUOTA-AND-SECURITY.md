# GOD AI — API Quota, Errors and Security

## HTTP 429
HTTP 429 means Gemini rejected a request because a rate or usage limit was reached. It does not automatically mean the app code is broken or the API key is invalid.

Check usage and model limits at https://aistudio.google.com/rate-limit . The exact limit may involve requests per minute, tokens per minute, daily requests, model availability or project billing.

## Quota-friendly use
- Use General Chat for short questions.
- Use Agent Team or Swarm only for complex tasks.
- Do not repeatedly tap Send while a request is running.
- Do not automatically retry HTTP 429; wait for quota reset or review limits.
- Retry transient server errors such as 503 only a small number of times.
- Keep prompts and outputs focused.

## Key handling
Never paste the API key into chat, screenshots, issues or source code. The app uses Android Keystore AES-GCM for local encrypted storage. A client-side key is not impossible to extract. A production design should use an authenticated backend proxy with quotas, rate limits and abuse monitoring. Rotate any exposed key.

## Privacy
Prompts are processed by Google's Gemini service under the applicable account terms and settings. Do not describe the current app as offline-only or private-only.