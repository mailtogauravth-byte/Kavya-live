# Kavya Live: AI Bridge and Shared Memory

## Product goal
Kavya is the user-facing assistant and coordinator for multiple independently authorized AI providers. She should present one conversation experience while keeping provider identities, sources, permissions and costs transparent.

## Important capability boundaries
- ChatGPT's private account memory and prior conversations are not automatically exposed to a third-party Android app or OpenAI API. The user must explicitly export/import or provide the memories they want in Kavya's vault.
- Claude, Gemini, Manus and other providers do not automatically share their private chat histories or memories with Kavya. Each integration requires a supported official API, OAuth flow or user-provided export.
- A provider API key does not grant access to a consumer chat account's entire history. Never scrape private web sessions, bypass access controls or request passwords.
- API usage may incur charges. A zero-subscription mode must use local models and local memory; online providers remain optional and cost-labelled.

## Architecture
1. **Local Memory Vault**: encrypted local database, user-controlled import/export, search, source attribution, timestamps, retention and delete controls.
2. **Provider Adapter Interface**: common request/response contract; adapters are opt-in and isolated. Initial planned adapters: OpenAI API, Anthropic API, Google Gemini API, and Manus only if an official supported integration is available.
3. **AI Router**: user chooses a provider or allows routing by task. Show which provider is answering and estimated/actual cost when available.
4. **Context Broker**: sends only the minimum relevant memory snippets to the selected provider, after user permission. Allow per-provider sharing toggles and per-conversation exclusions.
5. **Conversation UI**: one Kavya interface with citations/source labels and clear distinction between Kavya's local memory and provider-generated answers.

## Memory data model
Each memory item should contain: id, text, created_at, source_provider, source_conversation (optional), tags, sensitivity, user_confirmed, and sharing_policy. Do not silently infer or import sensitive details. Support review, edit, export and deletion.

## Privacy and security
- Store secrets in Android Keystore-backed encrypted storage; never commit API keys.
- Do not send the entire memory vault to a provider by default.
- Require explicit consent before importing an export or sharing memory with a provider.
- Provider-specific sharing can be disabled independently.
- Keep a local-only mode that never transmits conversation or memory data.
- Explain provider retention and data policies before enabling an integration.
- Never claim that a provider has access to another provider's private memory unless an explicit supported transfer occurred.

## Development milestones
1. Local memory schema and import/export.
2. Provider adapter interface with local model adapter first.
3. User-controlled API configuration and provider connection status.
4. OpenAI, Anthropic and Gemini adapters after official API setup and testing.
5. Manus integration only after verifying a supported public API/connector and terms.
6. Context permissions, audit log, source citations and per-provider cost display.

## Acceptance criteria
- App works without provider keys in local-only mode.
- User can inspect exactly which memories were sent to each provider.
- User can revoke provider access and delete local memories.
- No provider can read another provider's account history without an explicit supported export or integration.
