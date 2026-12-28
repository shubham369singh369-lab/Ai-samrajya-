# GOD AI — Project Overview

Android-first Hindi, Hinglish and English AI workspace powered by Gemini API and Google Search grounding where supported.

## Features
- Native Android Kotlin chat UI.
- Gemini API key encrypted locally with Android Keystore AES-GCM.
- General Chat, Agent Team, 2000-Agent Swarm and Code Review.
- Hindi, Hinglish, English and mixed-language support.
- Grounded search source extraction when metadata is returned.
- 2,000 logical specialist profiles across 20 departments.

## Agent reality
These are role profiles and routing metadata, not 2,000 independent models or simultaneous workers. One Swarm task uses one coordinator, up to three selected specialists and one reviewer: up to five sequential Gemini calls.

## Limits
Gemini quotas apply; multi-stage modes use more quota. Chat history is in-memory only. Code Review does not execute code. The app cannot run autonomously while closed. Prompts go to Google's Gemini service; this is not offline-only. Client-side key encryption cannot make an API key impossible to extract from a modified app.

## Build
GitHub Actions builds a debug APK after a push to main. Download the artifact from a successful Actions run, extract it on Android and install the APK.

## Safety
Be honest about uncertainty, never claim actions not performed, and require approval for irreversible changes or self-updates. High-stakes health, legal, financial and security topics need professional judgment.