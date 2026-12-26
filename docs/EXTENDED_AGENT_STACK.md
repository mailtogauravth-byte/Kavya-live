# Kavya Live — Extended agent, reasoning, animation and voice stack

Research date: 2026-12-27. This is an implementation plan based on upstream repositories inspected on this date. It does not mean the libraries have been vendored or the agents have run.

## Additional upstream projects reviewed

| Role | Upstream repository | License checked | How Kavya should use it | Important limits |
|---|---|---|---|---|
| Coding-agent runtime | https://github.com/OpenHands/software-agent-sdk | MIT | Run scoped coding tasks against an isolated checkout: Android implementation, backend, avatar integration, tests and review. Use separate workspaces and require diff review before merge. | Requires a real agent model/provider and a machine or Agent Server to execute. This ChatGPT session does not expose an OpenHands runtime, so it cannot be truthfully described as running here. |
| Agent graph / supervisor | https://github.com/langchain-ai/langgraph | MIT | Backend orchestration for planner -> specialist workers -> critic/QA -> approval. Persist state, stream progress, pause for user approval and resume after failures. | Python/server-side orchestration; not a library to embed in the Android APK. Provider calls require authorized credentials. |
| Symbolic mathematics | https://github.com/sympy/sympy | BSD-3-Clause | Deterministic calculator tool for algebra, simplification, equations, calculus and unit-safe computations. Use as a tool invoked by a reasoning agent, not as an LLM or autonomous agent. | Best hosted in the backend initially; a full Python/SymPy runtime is not a sensible dependency to bundle into the Android app. |
| Android voice stack | https://github.com/k2-fsa/sherpa-onnx | Apache-2.0 | Evaluate Android/Kotlin ASR, TTS, VAD and speaker features. Test Hindi and English models independently on Pixel 8a. | Library is not a voice by itself: compatible model files, model licenses, size, latency, quality and device thermal use must be checked. |
| 3D face / animation | https://github.com/met4citizen/TalkingHead | MIT | WebView-based 3D avatar renderer with real-time lip-sync and expression controls. | Requires a compatible GLB avatar with rig and ARKit/Oculus viseme blend shapes. A portrait photo is not a rigged avatar. Built-in language support is limited; custom viseme mapping or timestamped audio may be needed for Hindi/Hinglish. |

Previously reviewed components remain relevant:
- https://github.com/interviewflowai/talking-avatar — lighter browser avatar experiment, MIT.
- https://github.com/lipku/LiveTalking — high-realism server pipeline, Apache-2.0, but GPU/model infrastructure makes it a later optional route.
- https://github.com/roiguri/jarvis — Android/backend separation and streaming reference.
- https://github.com/Sobrio25/Cortex — multi-provider and delegation reference; review before borrowing code.

## Proposed specialist team

These are explicit roles for an OpenHands or equivalent runner. They are not people or agents already running in this ChatGPT session.

1. **Lead architect / integrator** — owns interfaces, task graph, acceptance criteria and merge decisions.
2. **Android engineer** — Kotlin/Compose, WebView boundary, Pixel 8a lifecycle, permissions, local encrypted storage and UI.
3. **Avatar / animation engineer** — TalkingHead WebView, rig validation, blend-shape mapping, blinking, gaze, expressions, audio-to-viseme timing and frame-rate tests.
4. **Voice engineer** — sherpa-onnx model evaluation, VAD, streaming turn detection, Hindi/English TTS and interruption handling.
5. **AI brain / provider engineer** — provider-neutral request contract, OpenAI/Anthropic/Gemini adapters, streaming, rate limits and transparent provider selection.
6. **Math / tools engineer** — SymPy tool service with strict input schema, execution timeouts, numeric verification and source/step explanations.
7. **Memory / privacy engineer** — local-first memory vault, consent scopes, encryption, per-provider context filtering, audit and deletion.
8. **QA / red-team engineer** — tests, dependency/license review, API key scanning, threat model, latency/thermal measurements and clean APK install.

## Agent task graph

```text
Issue / product requirement
          |
     Lead planner
          |
   +------+------+------------------+
   |             |                  |
 Android       Avatar             AI/Voice
   |             |                  |
   +-------------+------------------+
                 |
        Security + Memory review
                 |
         Math/tool validation
                 |
          QA / build agent
                 |
       Human approval + merge
```

Each specialist must return: files inspected, exact proposed diff, tests run, test output, risks and unresolved questions. No agent can merge its own work or access production secrets. Parallel tasks must work in separate branches/worktrees; integration happens only after review.

## Runtime architecture

- Android app remains Kotlin/Compose.
- A small backend exposes authenticated conversation streaming and an allowlisted tool interface.
- LangGraph or a simpler explicit state machine supervises specialists; do not over-engineer the first release.
- OpenHands SDK is for the *development team* that writes/tests the app, not for the end-user companion's runtime brain.
- Provider adapters are separate from the conversation UI. Never embed provider master keys in the APK.
- SymPy runs as a deterministic calculation tool, never as an unquestioned source of truth for arbitrary code.
- sherpa-onnx is the first voice candidate for local ASR/TTS, subject to Hindi model evaluation.
- TalkingHead is the first full 3D lip-sync candidate, subject to a valid rigged avatar asset and WebView benchmark.

## Safe integration order

1. Create a clean Android app shell with a welcome screen, no forced provider key entry at launch, and a clear local/demo state.
2. Add a typed conversation interface and streaming UI. Until a backend is deployed and authorized, show a clear “AI connection not configured” state rather than a fake connected state.
3. Build a backend prototype and test with mock responses first; then connect one explicitly authorized provider.
4. Add a deterministic math tool service and unit tests.
5. Add sherpa-onnx only after selecting and licensing tested Hindi + English model packs.
6. Prototype TalkingHead with a sample licensed avatar. Test WebView GPU use, audio synchronization, orientation and lifecycle on Pixel 8a.
7. Replace sample avatar only when the user-supplied reference photo is available in the active development workspace and a properly rigged model has been created/approved.
8. Add further providers, MCP tools and long-term memory only after consent, permissions and audit controls are in place.

## Acceptance tests

- Fresh install opens to Kavya's welcome experience, not an API-key gate.
- App never claims live AI is connected unless a real backend/provider health check succeeds.
- No secrets are present in APK resources, Git history or logs.
- Streaming responses survive rotation/reconnect and show provider status.
- Math tests cover exact arithmetic, equation solving, units, malformed input, timeout and untrusted expressions.
- Voice tests cover Hindi, English, noisy-room VAD, interruption, no-network mode, and device battery/thermal use.
- Avatar tests verify rig/blend-shape compatibility, lip-sync timing, blink/expression triggers, audio focus and WebView cleanup.
- Memory tests verify per-provider sharing consent, export, deletion and no silent transfer.
- CI runs Gradle tests and assembles a debug APK from the exact reviewed commit.

## Execution truth

The GitHub connector can inspect and modify repository files, but it is not a general-purpose shell/Android build machine. The current tool environment does not expose an OpenHands, LangGraph, Ruflo or external coding-agent execution server. Therefore this work records a concrete multi-agent plan and upstream choices; it does not claim those autonomous agents were installed, launched or completed code changes. A successful CI run or a real agent execution log is required before claiming otherwise.
