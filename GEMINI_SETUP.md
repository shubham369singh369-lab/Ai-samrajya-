# GOD AI — Gemini-connected Android starter

This build connects the Android chat screen to Google's Gemini API.

## First run
1. Install the APK from the latest successful GitHub Actions run.
2. Create a Gemini API key in Google AI Studio: https://aistudio.google.com/app/apikey
3. Open GOD AI, tap **API Key**, paste the key locally on your phone, and tap Save.
4. Ask a question in Hindi or English.

## Important security and cost notes
- The key is encrypted at rest using Android Keystore (AES-GCM) and is not committed to this repository.
- The app sends prompts to Google's Gemini API over HTTPS. This is cloud AI, not offline AI.
- A key embedded in a mobile app is not fully protected against a determined reverse engineer. This is a prototype; a production release should use a secured backend proxy, rate limits, and API-key restrictions.
- Gemini free-tier eligibility, quotas, model availability, and pricing are controlled by Google and can change. Check Google AI Studio usage and billing before use.
- Never share your API key in chat, screenshots, or GitHub.
