# GOD AI Phase 2 — Orchestration and Safe Self-Improvement

## Delivered foundation
- Exactly 500 logical specialist profiles: 10 departments x 50 profiles.
- Keyword-based routing selects up to three relevant specialists.
- Optional model adapter executes coordinator -> specialists -> reviewer (maximum five sequential calls).
- JSON task ledger keeps the latest 200 records.
- HTTP 429/quota errors are blocked without automatic retries.
- Self-improvement is proposal-only. Patches are size-limited and restricted to approved project folders; no patch is applied or executed.

## Important boundaries
Profiles are not 500 independent AI models. Actual reasoning depends on a configured provider and its quota. This Python core is not yet wired into the Android Kotlin screen or deployed as a cloud backend. Do not put API keys in source control. For production, move provider credentials to a protected backend.

## Run tests
From the repository root with Python 3:
`python -m unittest discover -s core/tests -v`

## Next integration steps
1. Add a protected backend API and authentication.
2. Connect Android chat to the backend.
3. Add owner approval UI for patch proposals.
4. Run CI tests and Android build before distributing an APK.
