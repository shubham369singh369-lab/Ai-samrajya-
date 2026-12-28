# GOD AI Offline Mobile Control — Phase 1

## Included
- A local command router in `OfflineCommandEngine.kt`; it runs before API-key lookup.
- A dedicated **Phone Control** mode in the Android app.
- Launch supported installed apps: YouTube, WhatsApp, Chrome, Maps, Camera, Calculator, Settings, Phone and Messages (availability depends on the device).
- Open Android Wi-Fi, Bluetooth, Internet, Display and Sound settings pages.
- Adjust media volume up/down and mute using Android AudioManager.
- Help/unknown commands in Phone Control mode stay offline and do not call Gemini.

## Try
- `open YouTube`
- `WhatsApp kholo`
- `Wi-Fi settings`
- `Bluetooth settings`
- `brightness settings`
- `volume up`
- `मदद`

## Important Android boundaries
This is not unrestricted device control. Android intentionally restricts silent changes to protected settings, lock-screen access, private app data, calls/messages, screen capture and cross-app UI automation. GOD AI does not bypass these protections. Settings pages are opened for the user to confirm changes. No hidden monitoring or remote control is included.

## Next safe development phase
1. Add a user-visible Accessibility Service with clear disclosure and an explicit Android settings opt-in, for user-directed UI automation only.
2. Add Android SpeechRecognizer with offline recognition only when the device has an offline language pack; otherwise show that speech may need network.
3. Add on-device small language model support after device RAM/storage and model licence are checked. The deterministic command router remains the fallback.
4. Add tests and device-level validation across Android versions.

## Gemini-like expectation
A Gemini-like conversational experience requires a capable model. Offline commands can be deterministic and private, but they do not equal a frontier cloud model. A small local model can improve offline conversation if the phone has enough RAM/storage; API-free does not mean unlimited or equal model quality.
