# Kavya Live — Ruflo project instructions

Use Ruflo as the development orchestration layer when working in this repository.

## Mission
Build and verify Kavya Live, an Android-first companion for Pixel 8a. Keep the Android app Kotlin/Jetpack Compose. Prioritize a working, testable APK over scaffolding or claims.

## Agent workflow
- Start with a Ruflo swarm for repository review and task planning.
- Assign separate agents to Android architecture, voice/LLM integration, privacy/security, and build/test verification where useful.
- Have agents inspect the existing implementation before changing files.
- Require a review of the combined diff and a real Gradle build before declaring completion.
- Report exact files changed, commands run, test/build outcomes, and remaining blockers.

## Safety and engineering constraints
- Do not commit API keys, tokens, private photos, user data, or model weights.
- Do not add paid services or cloud fallbacks without explicit approval.
- Keep speech processing on-device by default; clearly disclose any network transmission.
- Request explicit approval before destructive actions, publishing releases, changing account permissions, or enabling external data sharing.
- Do not claim a feature works unless it has been built and tested.
- Do not add unrelated dependencies. Check Android minSdk, ABI, memory, thermal and battery constraints before selecting native inference libraries.

## Definition of done
A feature is done only when its implementation is present, the Android build passes, relevant tests pass, and the README accurately describes its status.
