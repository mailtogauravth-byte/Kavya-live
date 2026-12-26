# Kavya Live — realtime companion rebuild

This branch begins the rebuild of the 0.3 Gemini-key prototype into a companion-first Android shell.

## Components selected

- **3D face and audio-driven lip sync:** [InterviewFlowAI/talking-avatar](https://github.com/InterviewFlowAI/talking-avatar), MIT. The Android app hosts its browser renderer in a WebView. The library supports listening/thinking states and can attach a remote WebRTC audio stream for lip sync. Its bundled generic female model is a temporary development face, not Gaurav's approved portrait.
- **Realtime transport:** [LiveKit Android SDK](https://github.com/livekit/client-sdk-android) + [LiveKit Agents](https://github.com/livekit/agents). A trusted backend must issue short-lived room tokens and connect an authorised speech/LLM/TTS agent. Never embed a LiveKit API secret in the APK.
- **Memory:** Android Room/encrypted local storage for private conversation memory; optional Supabase sync only after the owner explicitly connects an account.
- **Provider bridge:** provider adapters must use official APIs and authorised credentials. ChatGPT consumer subscription, Google sign-in, and Meta AI consumer app sessions are not interchangeable with API access.

## Current implementation state

- [x] Feature branch created from main.
- [x] Talking Avatar web runtime added as an Android WebView asset scaffold.
- [ ] Connect WebView to the remote LiveKit audio track for real-time lip sync.
- [ ] Add a secure token/agent backend and provider adapter contract.
- [ ] Replace temporary stock 3D face with the owner's supplied portrait/rigged avatar asset. The original photo bytes are not present in this repository; do not invent or substitute the owner's likeness.
- [ ] Remove the legacy Gemini API-key form only when the authorised backend connection flow is implemented end-to-end.
- [ ] Build and test APK on Pixel 8a.

## Build note

The avatar renderer fetches the MIT library and model from jsDelivr at runtime, so the first render requires internet. For production, pin and self-host the JS bundle, model and GLB assets. The current scaffold is not yet a complete live voice agent and must not be described as one.
