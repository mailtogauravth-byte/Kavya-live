# Kavya Live — AI Bridge foundation

## What this milestone adds
- A provider model for OpenAI, Anthropic Claude, Google Gemini, and user-configured OpenAI-compatible endpoints (including hosted Llama services).
- HTTPS-only request routing for each provider's documented API shape.
- API-key encryption at rest with Android Keystore AES-GCM.
- A shared conversation-turn format so the app can route a conversation to a selected model.

## User-controlled access
The user supplies each provider's own API key and chooses which service to call. Kavya must never ask for account passwords, scrape private app sessions, or bypass provider restrictions. API usage may incur charges under the user's provider account. The app must clearly show which provider receives each message and obtain consent before sending conversation history.

## Provider notes
- OpenAI: official Chat Completions API endpoint.
- Claude: official Anthropic Messages API endpoint.
- Gemini: official Gemini generateContent endpoint.
- Llama: connect through an explicitly configured OpenAI-compatible HTTPS host.
- Meta AI / Meta AI app: no generic public personal-assistant API is assumed. Direct access is not implemented; only an official API or an authorized Meta integration can be added if one is available to the user.

## Memory and privacy
The bridge engine in this milestone does not upload a shared memory automatically. A later memory layer should store user-approved notes locally, let the user inspect/edit/delete them, and attach only the selected context to a provider request. Never silently forward all chat history to every connected provider.

## Current scope and next implementation steps
This is the transport/security foundation, not a finished chat interface. The next step is wiring provider setup, model selection, explicit send-to-provider controls, response rendering, and local conversation memory into the Compose UI, then adding tests and verifying a debug APK build.
