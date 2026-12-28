# GOD AI — Roadmap and Release Checklist

## Roadmap
1. Verify 2,000-profile directory and Hindi/Hinglish routing.
2. Explain HTTP 429 clearly and do not retry it repeatedly.
3. Persist bounded chat history with a clear-history action.
4. Add replace/remove API key controls.
5. Add Android document import for text, Markdown and source files with size limits.
6. Add cancellable task queue with visible status.
7. Add safe code patch proposals, static checks and CI; require user approval before applying updates.
8. Move API credentials and orchestration to a protected backend when feasible.
9. Improve accessibility, responsiveness and crash diagnostics.

## Manual tests
- First launch without key shows setup prompt.
- Save key, close and reopen: key remains available.
- Send Hindi, Hinglish and English prompts.
- Switch each mode and verify its label.
- Confirm Swarm describes logical profiles honestly.
- On HTTP 429, show quota guidance and do not repeat retries.
- On HTTP 503, use only bounded backoff retries.
- Test offline, invalid key and empty input.
- Show source links only when grounding metadata contains valid URLs.
- Install the generated APK on a supported Android device.

## Release acceptance
A release is ready only after GitHub Actions succeeds and an APK artifact is available. A successful build proves compilation/package creation, not full device testing or API quota availability.