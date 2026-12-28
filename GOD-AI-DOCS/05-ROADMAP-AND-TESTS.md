# GOD AI — Roadmap and Release Checklist

## Roadmap
1. Verify 2,000-profile directory and Hindi/Hinglish routing.
2. Explain HTTP 429 and do not retry it repeatedly.
3. Persist bounded chat history with clear-history action.
4. Add replace/remove API key controls.
5. Add Android text, Markdown and source-file import with size limits.
6. Add cancellable task queue and visible status.
7. Add safe patch proposals, static checks and CI; require user approval before updates.
8. Move API credentials/orchestration to a protected backend when feasible.
9. Improve accessibility, responsiveness and crash diagnostics.

## Manual tests
- First launch without key shows setup prompt.
- Save key, reopen app: key remains available.
- Send Hindi, Hinglish and English prompts.
- Switch each mode and verify label.
- Confirm Swarm describes logical profiles honestly.
- On 429, show quota guidance and do not repeat retries.
- On 503, use bounded backoff retries.
- Test offline, invalid key and empty input.
- Show source links only when grounding metadata has valid URLs.
- Install generated APK on a supported Android device.

## Release acceptance
A release is ready only after GitHub Actions succeeds and an APK artifact is available. Successful build proves compilation/package creation, not full device testing or API quota availability.