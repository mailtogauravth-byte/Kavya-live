# Kavya Live

An Android-first, on-device AI companion prototype for Google Pixel 8a.

## Goals
- Free/open-source components; no paid avatar API or required cloud account.
- On-device-first conversation, with optional internet connectivity.
- Voice input/output and an expressive, lip-synced avatar.
- Hindi, English and Hinglish support where compatible local models are available.

## Current status
The app now includes a native voice-foundation screen: microphone permission handling, Android on-device speech recognition (when the device reports it is available), and text-to-speech restricted to an installed offline voice matching the device language. It is still not a finished AI companion: no LLM is connected yet, and no 3D avatar is bundled.

## Build
Open in Android Studio, install Android SDK 35, sync Gradle and run the app on an ARM64 Android device.

## Planned integrations
- [llama.kt](https://github.com/tensai-app/llama.kt): local GGUF inference on Android.
- [TalkingHead](https://github.com/met4citizen/TalkingHead): browser-based 3D avatar, expressions and lip-sync; requires a compatible rigged 3D model.
- [sherpa-onnx](https://github.com/k2-fsa/sherpa-onnx): candidate for a portable offline speech engine; not yet vendored or linked.

## Device constraints
Start with a small quantized GGUF model and measure memory, heat, battery and tokens/second on Pixel 8a. Model files are not committed here. Android's built-in voice recognizer and TTS require installed offline language/voice packs; the app deliberately does not fall back to a cloud recognizer.

## Privacy
Keep the reference photograph local to the device unless the owner explicitly chooses otherwise. Never upload private photos or model files to a public repository.
