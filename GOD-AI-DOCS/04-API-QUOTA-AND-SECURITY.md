# GOD AI — API Quota, Errors and Security

## HTTP 429
HTTP 429 means Gemini rejected a request because a rate or usage limit was reached. It does not automatically mean the app code or API key is invalid.

Check usage and model limits: https://aistudio.google.com/rate-limit . Limits may involve requests per minute, tokens per minute, daily requests, model availability or billing/project configuration.

## Quota-friendly use
- Use General Chat for short questions.
- Use Agent Team or Swarm only for complex tasks.
- Do not repeatedly tap Send while a request is running.
- Do not automatically retry HTTP 429; wait for quota reset or review limits.
- Retry transient 503 errors only a small number of times.
- Keep prompts and outputs focused.

## Key security
Never paste the key into chat, screenshots, issues or source code. The app uses Android Keystore AES-GCM for local storage. A client-side key is not impossible to extract. Production should use an authenticated backend proxy with quotas and rate limits. Rotate exposed keys.

## Privacy
Prompts are processed by Google's Gemini service under the account's applicable terms and settings. The current app is not offline-only.