# Kavya Live

An Android-first, on-device AI companion prototype for Google Pixel 8a.

## Goals
- Free/open-source components; no paid avatar API or required cloud account.
- On-device-first conversation, with optional internet connectivity.
- Voice input/output and an expressive, lip-synced avatar.
- Hindi, English and Hinglish support where compatible local models are available.

## Current status
This is a starter scaffold, not a finished AI companion or installable APK. First milestone: a launchable Android shell. Local model inference, Hindi ASR/TTS and the 3D avatar are subsequent integration milestones.

## Build
Open in Android Studio, install Android SDK 35, sync Gradle and run the app on an ARM64 Android device.

## Planned integrations
- [llama.kt](https://github.com/tensai-app/llama.kt): local GGUF inference on Android.
- [TalkingHead](https://github.com/met4citizen/TalkingHead): browser-based 3D avatar, expressions and lip-sync; requires a compatible rigged 3D model.
- [sherpa-onnx](https://github.com/k2-fsa/sherpa-onnx): offline speech recognition and synthesis; Hindi model/voice compatibility must be validated.

## Device constraints
Start with a small quantized GGUF model and measure memory, heat, battery and tokens/second on Pixel 8a. Model files are not committed here.

## Privacy
Keep the reference photograph local to the device unless the owner explicitly chooses otherwise. Never upload private photos or model files to a public repository.
