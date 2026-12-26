# Kavya Live

Kavya Live is an Android-first AI companion prototype targeting the Google Pixel 8a.

## Current implementation

- Native Jetpack Compose Android app.
- Multi-provider HTTPS bridge for OpenAI, Anthropic Claude, Gemini and OpenAI-compatible endpoints.
- Provider credentials encrypted with Android Keystore AES-GCM.
- On-device conversation archive using SQLite. Recent turns are restored after app restarts and can be cleared from the app.
- Recent local conversation context is sent to whichever provider the user selects, so switching providers can retain continuity.
- Supertonic 3 neural TTS through sherpa-onnx is integrated as an offline voice candidate, with Android system TTS fallback.
- User-selected portrait stays in the device's photo provider; the app stores its URI, not a copy of the image.

## Important limitations — not yet complete

- A selected photograph is currently displayed as a static image. It is not yet a photorealistically animated face.
- The placeholder illustrated face has basic blink/listening/speaking states; this is not facial animation or phoneme-accurate lip-sync.
- Neural voice model download, voice identity, Hindi/Hinglish quality, latency, thermals and battery use still require testing on a physical Pixel 8a.
- Speech recognition uses Android SpeechRecognizer. On-device recognition is selected when Android reports it is available; otherwise Android may use its configured recognition service.
- Persistent local history is conversation continuity, not an automatically curated long-term personal memory profile.
- Meta AI/Muse is not included because there is no supported public consumer API contract in this app. Only documented, authorized provider APIs are supported.

## Portrait animation research

The official [LivePortrait](https://github.com/KlingAIResearch/LivePortrait) project animates source portraits, but its official implementation is a Python/PyTorch pipeline with pretrained model weights and is not a ready-to-run native Android library. It needs a separate device/GPU feasibility and licensing evaluation before integration.

[MediaPipe Face Landmarker](https://github.com/google-ai-edge/mediapipe-samples/tree/main/examples/face_landmarker/android) has an Android sample that detects facial landmarks and expression blendshapes. Detection alone does not deform or animate a still photograph. A real photo-driven avatar needs a compatible facial animation/warping model or a rigged 3D avatar, plus audio-to-mouth timing.

## Build

Open the project in Android Studio with JDK 17 and Android SDK 36, sync Gradle, and run the app configuration on an ARM64 Android device.

GitHub Actions builds a debug APK on pushes and pull requests to the feature branch.

## Privacy and cost

- The portrait URI and SQLite conversation database remain in app-private/device storage.
- Recent conversation turns are sent to the selected AI provider when a message is submitted. The provider may retain/process them under its own terms.
- Provider API usage may cost money. The Android app and its open-source dependencies may be free, but hosted AI inference is not necessarily free.
- Do not commit API keys, private photos or model weights to this repository.
