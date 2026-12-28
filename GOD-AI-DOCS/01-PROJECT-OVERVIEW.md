# GOD AI — Project Overview

## Purpose
GOD AI is an Android-first Hindi, Hinglish and English AI workspace powered by Google Gemini API and Google Search grounding where supported.

## Current features
- Native Android Kotlin chat UI.
- Gemini API key encrypted locally with Android Keystore AES-GCM.
- General Chat, Agent Team, 2000-Agent Swarm and Code Review modes.
- Hindi, Hinglish, English and mixed-language understanding.
- Grounded web search request and source extraction when metadata is returned.
- 2,000 logical specialist profiles across 20 departments.

## Honest agent description
The 2,000 entries are role profiles and routing metadata, not 2,000 separate models or simultaneous workers. A Swarm request currently uses one coordinator, up to three selected specialist roles and one reviewer: up to five sequential Gemini API calls.

## Current limitations
- Gemini quotas and rate limits apply; multi-stage modes use more quota.
- Chat history is currently in memory and may not survive app restart.
- Code Review does not execute or compile supplied code.
- The app cannot continue autonomously while closed.
- Prompts are sent to Google's Gemini service; this is not an offline-only model.
- Client-side key encryption protects data at rest but cannot make a key impossible to extract from a modified app.

## Build
GitHub Actions creates a debug APK after a push to main. Download the artifact from the successful Actions run, extract the ZIP on Android and install the APK.

## Safety
Be transparent about uncertainty, never claim actions not performed, and require approval for irreversible changes or self-updates. Health, legal, financial and security information requires appropriate professional judgment.