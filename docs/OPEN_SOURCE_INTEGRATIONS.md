# Open-source integrations for Kavya Live

This document records the vetted upstream projects and the intended integration boundaries.
It is not a claim that these integrations are already installed or working.

## Device target and constraints

- Android app: Kotlin + Jetpack Compose, package `com.kavya.live`.
- Target device: Pixel 8a (ARM64).
- Keep conversation history and the user's reference photo on-device by default.
- Prefer offline operation; cloud providers are optional and require the user's own credentials/consent.
- Do not commit API keys, model weights, personal photos, access tokens, or private memory.

## Candidate components

| Capability | Upstream | Intended use | Integration note |
|---|---|---|---|
| Local LLM | https://github.com/tensai-app/llama.kt | GGUF inference on Android | ARM64; upstream documents JDK 21, NDK r27+, minSdk 29, and a source/submodule build. Pin a tested commit and validate on Pixel 8a before enabling. |
| Offline voice | https://github.com/k2-fsa/sherpa-onnx | ASR, TTS, VAD | Android/Kotlin support. Select and test Hindi + English models/voices separately; library support does not guarantee a suitable Hindi voice. |
| 3D talking avatar | https://github.com/met4citizen/TalkingHead | Expressions, audio playback and lip-sync | Browser/Three.js library; host in a WebView. Requires a compatible rigged 3D avatar asset; a 2D reference photograph alone is not a rigged model. |
| Tool protocol | https://github.com/modelcontextprotocol/kotlin-sdk | MCP client/server interoperability | Use only for trusted, explicitly enabled tools; validate server identity, permissions and transport security. |
| Phone tool server reference | https://github.com/AlessandroAnnini/mcp-droid | Reference for Android-to-MCP tool exposure | Separate app design; do not copy its broad device permissions wholesale. Borrow patterns only where needed. |

## Architecture

1. Compose UI and conversation coordinator.
2. Encrypted local memory, with explicit per-item sharing controls.
3. Provider adapters: local llama.kt first; remote ChatGPT, Claude and Gemini only through their documented APIs and user-supplied credentials.
4. Offline speech pipeline through sherpa-onnx; downloadable model packs with license and language metadata.
5. TalkingHead WebView for avatar rendering, with a narrow JavaScript bridge and no unrestricted file/network access.
6. MCP tool registry with allowlisted tools, per-tool permissions, audit log, and explicit confirmation for sensitive actions.

## Important limits

- Open-source libraries can be free to use, but hosted AI APIs, data, and some model licenses/terms may impose costs or restrictions.
- Do not assume consumer ChatGPT, Claude, Gemini, or Meta AI apps expose APIs that third-party apps may freely automate.
- Meta Muse should remain a supported handoff/deep-link only unless Meta publishes an API that explicitly permits this use.
- Never send the reference photo or private memory to a provider without a clear user action.
- Check each upstream license and model/voice license before redistributing binaries or model files.

## Integration order

1. Keep the Android shell buildable and add automated CI build checks.
2. Integrate one local LLM backend behind an interface; validate memory use, speed, heat and battery on Pixel 8a.
3. Add sherpa-onnx ASR/TTS and test Hindi, English and Hinglish on-device.
4. Add the TalkingHead WebView only after a licensed rigged avatar asset is available.
5. Add provider adapters and MCP tools behind explicit user consent and a central permission screen.

## Status

Research shortlist only. No third-party library has been vendored, no model has been bundled, and no APK has been verified from these integrations yet.
