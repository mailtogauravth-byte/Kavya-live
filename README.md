# Kavya Live

Android companion prototype for Google Pixel 8a.

## Current build (0.3.0)
- Native Android app with a live Gemini 2.5 Flash text conversation screen.
- Chat history is sent to Gemini using the official Google Generative Language REST endpoint.
- On-device Android speech recognition is used for microphone input where available.
- Android TextToSpeech reads assistant replies aloud.
- API key is held only in app memory for the current session and is not written to disk.
- HTTPS only; no key is embedded in source or APK.

## Connect live AI
1. Create a Gemini API key in Google AI Studio: https://aistudio.google.com/apikey
2. Open Kavya Live, paste the key in the Gemini connection panel, and tap Connect.
3. Type a message or tap Speak, then tap Send.

A Google AI Studio key is required for this direct client prototype. Free-tier availability, quotas, model access and regional eligibility are controlled by Google and can change. Do not share the key or commit it to GitHub. For production, move provider credentials to a secured backend proxy.

## Not yet complete
- The original owner-approved Kavya portrait is not present in this repository. Do not substitute another face; re-upload the exact photograph to add it.
- No rigged 3D avatar, facial-expression animation or real-time lip-sync is bundled yet.
- Gemini is the first live provider. Claude, OpenAI and other providers are not yet integrated.
- Current Android TTS is a device voice, not a premium cloned/expressive voice.

## Build
Open in Android Studio, install Android SDK 36, sync Gradle and run on an ARM64 Android device. GitHub Actions builds a debug APK on pushes to main.

## Privacy
The Gemini key is held in process memory only. Chat messages are sent to Google's Gemini API when the user sends them. Microphone recognition uses Android's on-device recognizer when available. The owner's reference photograph should remain local unless the owner explicitly chooses otherwise.
