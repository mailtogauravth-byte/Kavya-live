# Kavya Live — Open-source repository review (2026-12-27)

This is a research and integration decision record, not a claim that any upstream project has been installed or that a feature is complete.

## Existing app findings

- The current Android client is a single Kotlin/Jetpack Compose activity.
- `MainActivity.kt` calls Gemini 2.5 Flash directly from the phone and requires the user to paste a Gemini API key.
- Voice input uses Android on-device SpeechRecognizer; voice output uses Android TextToSpeech.
- The avatar is currently a gradient circle with the letter K. There is no portrait asset, rigged avatar, facial animation, or lip-sync.
- The app is version 0.3.0. Keep the Pixel 8a / ARM64 target and do not bundle secrets or private photos.

## Evaluated upstream repositories

| Repository | License (checked) | Useful capability | Decision / caveat |
|---|---|---|---|
| https://github.com/interviewflowai/talking-avatar | MIT | Browser-side 3D avatar, viseme lip-sync from any audio stream, blinking and brows; WebAudio/Three.js | Best first avatar experiment inside an Android WebView. Small runtime, but still needs a suitable avatar asset for a custom Kavya likeness. Test Android WebView/WebGL, audio routing, memory and lifecycle. |
| https://github.com/lipku/LiveTalking | Apache-2.0 | Full real-time digital-human server, WebRTC, Wav2Lip/MuseTalk, custom avatars, TTS plugins and interruption | High-realism server-side alternative. Not suitable as the first Pixel-only build: needs Python/PyTorch/CUDA, model weights and a GPU server (README recommends RTX 3060+ for Wav2Lip and RTX 3080Ti+ for MuseTalk). Cloud hosting and data transfer require explicit approval and ongoing cost. |
| https://github.com/roiguri/jarvis | MIT | Kotlin/Compose Android + FastAPI hub + LangGraph agent + SSE/long-poll + SQLite memory | Strong architecture reference for separating Android client, backend hub and agent runtime. It is self-hosted and currently Gemini-based; it does not remove the need for authorized provider credentials or hosting. |
| https://github.com/Sobrio25/Cortex | MIT | Native Android multi-agent manager, 17+ provider adapters, delegation, persistent memory, MCP and voice | Useful reference for provider abstraction and agent delegation. It is a separate, large app; do not transplant wholesale. Provider access still requires credentials/authorization. |
| https://github.com/vpraveen0501-cyber/pky-ai-assistant | Verify upstream license before reuse | Kotlin/Compose + FastAPI/LangGraph + LiveKit voice + multi-agent backend | Architecture reference only until license, maintenance, build reproducibility and dependency security are checked. |

## Recommended implementation path

1. **Keep the existing native Compose app** as the Android shell. Do not replace it with an unrelated assistant app.
2. **Avatar spike:** prototype `@interviewflowai/talking-avatar` in a local WebView page. Feed it a generated/sample audio stream first; confirm visemes and WebView lifecycle on Pixel 8a. Later load the user's supplied portrait only through an explicitly consented, properly rigged avatar asset. A photograph alone is not a rigged 3D model.
3. **Conversation transport:** introduce a backend interface and streaming client (SSE or WebSocket). Do not call provider APIs with embedded secrets from the APK.
4. **Agent/backend:** borrow the hub/agent separation from Jarvis. Use a supervisor/router with separate research, conversation, memory/privacy and QA responsibilities. Keep every tool allowlisted and auditable.
5. **Provider adapters:** add OpenAI, Anthropic and Gemini only through their documented APIs and explicit user authorization. Meta Muse remains a handoff/deep-link unless Meta provides an official supported API.
6. **Voice:** preserve on-device STT by default. Add a voice adapter boundary so TTS can later provide timestamped visemes/audio. Any cloud voice service needs separate consent and cost disclosure.
7. **Verification:** run unit tests, Gradle build, WebView avatar smoke test and Pixel 8a performance/thermal checks. Publish a new APK only from a successful CI run whose commit differs from the current 0.3.0 source.

## Agent workstreams

- Android engineer: inspect Compose/WebView integration, lifecycle, permissions and Pixel 8a performance.
- Avatar engineer: evaluate Talking Avatar first; compare LiveTalking only if a GPU backend is approved.
- AI/backend engineer: design provider-neutral streaming API and agent supervisor based on Jarvis patterns.
- Privacy/security reviewer: secrets, consent, data minimization, provider scopes, licenses and tool permissions.
- Build/QA engineer: clean Gradle build, tests, artifact provenance and APK installation smoke test.

## Agent availability note

The repository asks for Ruflo orchestration, but no Ruflo MCP/tool endpoint is exposed in the current execution environment. The Ruflo GitHub Actions setup previously failed because Ruflo reported it was already initialized. Therefore these are defined review workstreams, not a claim that autonomous Ruflo agents have run. Do not report agent sign-off until a real run and review output exist.

## Non-negotiable limits

- “No API-key screen” can be achieved only if a secure backend or supported provider sign-in supplies authorized credentials. It does not make inference free or grant access to a ChatGPT consumer subscription.
- No cloud backend, paid API, voice service, or external photo transfer should be enabled without explicit approval.
- No private photo, API key, model weights or user memory may be committed.
- A feature is complete only after code, tests, successful build and an installable artifact are verified.
