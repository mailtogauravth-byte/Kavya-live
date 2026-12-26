# Kavya Live

Kavya Live is an Android-first AI companion prototype targeting the Google Pixel 8a.

## Implemented in this build

- Native Jetpack Compose Android app.
- Multi-provider HTTPS bridge for OpenAI, Anthropic Claude, Gemini and OpenAI-compatible endpoints.
- Provider credentials encrypted with Android Keystore AES-GCM.
- On-device SQLite conversation archive. Recent turns are restored after app restarts and can be cleared in-app.
- Recent local conversation context is passed to the selected provider for continuity when switching providers.
- Supertonic 3 neural TTS through sherpa-onnx is integrated as an offline voice candidate, with Android system TTS fallback.
- User-selected portrait URI is persisted locally; the app does not upload the portrait to the AI provider.
- MediaPipe Tasks Vision is now included as the on-device face-tracking foundation for future facial landmark and expression-blendshape processing.
- Gemini credentials are sent in the `x-goog-api-key` request header rather than a URL query string.

## Known limitations — do not mistake these for completed features

- A selected photograph is currently displayed as a static image. Photorealistic facial animation and accurate audio-to-mouth lip-sync are NOT implemented.
- MediaPipe is a tracking/measurement component, not a still-photo animation engine. Its Gradle library is included, but the Face Landmarker model asset, camera/frame pipeline, avatar rig/warping, and speech-driven lip-sync still need implementation and device testing.
- The placeholder illustrated face has basic blink/listening/speaking states; it is not a human-realistic avatar.
- Neural voice model download, voice identity, Hindi/Hinglish quality, latency, thermals and battery use require testing on a physical Pixel 8a.
- Speech recognition uses Android SpeechRecognizer. On-device recognition is selected when Android reports it is available; otherwise Android may use its configured recognition service.
- Persistent local history is conversation continuity, not an automatically curated long-term personal memory profile.
- Meta AI/Muse is not integrated: there is no supported public consumer API contract in this app. Only documented, authorized provider APIs are supported.
- The app is not fully offline: AI replies require a provider API key and internet connection. Hosted AI usage may cost money.

## Portrait animation research

The official [LivePortrait](https://github.com/KlingAIResearch/LivePortrait) project animates source portraits, but its official implementation is a Python/PyTorch pipeline with pretrained model weights and is not a ready-to-run native Android library. It needs a separate device/GPU feasibility and licensing evaluation before integration.

[MediaPipe Face Landmarker](https://github.com/google-ai-edge/mediapipe-samples/tree/main/examples/face_landmarker/android) detects facial landmarks and expression blendshapes. Detection alone does not deform or animate a still photograph. A photo-driven avatar needs a compatible facial animation/warping model or rigged 3D avatar, plus audio-to-mouth timing. This feature cannot honestly be marked complete until that model is integrated and tested on the target phone.

## Build

Open the project in Android Studio with JDK 17 and Android SDK 36, sync Gradle, and run the app configuration on an ARM64 Android device.

GitHub Actions builds a debug APK on pushes and pull requests to the feature branch. The APK is published as a 14-day workflow artifact.

## Privacy and cost

- The portrait URI and SQLite conversation database remain in app-private/device storage.
- Recent conversation turns are sent to the selected AI provider when a message is submitted. The provider may retain/process them under its own terms.
- Provider API usage may cost money. The Android app and its open-source dependencies may be free, but hosted AI inference is not necessarily free.
- Do not commit API keys, private photos or model weights to this repository.
