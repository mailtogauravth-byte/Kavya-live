# Kavya Live — Supabase backend

Project: `kavya-live`  
Project ref: `tdjhevfklnlhwbbsvjcw`  
Region: `ap-south-1` (Mumbai)  
Project URL: `https://tdjhevfklnlhwbbsvjcw.supabase.co`

Use the Supabase **publishable** key in the Android client only after wiring the official Kotlin SDK. Never put a Supabase secret/service-role key or any model-provider secret in the APK or GitHub.

## Database foundation

The following tables are deployed:

- `conversation_threads`: one row per chat thread.
- `conversation_messages`: messages linked to a thread and its owner.
- `memories`: user-owned persistent memory entries with category, source, importance and JSON metadata.

All three tables have Row Level Security enabled. Each has an authenticated-user policy scoped to `auth.uid()`. Messages additionally have a composite foreign key to ensure the thread belongs to the same owner. No anonymous/public table access is granted.

## Android integration still required

1. Add the official Supabase Kotlin SDK with pinned versions and lock/dependency verification.
2. Implement a sign-in flow and securely persist the Supabase session on device.
3. Use the publishable key from build configuration; it is not a secret.
4. Read/write chat threads, messages and memories through the authenticated client.
5. Add an Edge Function for AI provider calls only after the owner supplies/authorizes provider credentials. Provider secrets must stay in Edge Function secrets, never in Android.

## Current status

Database creation, schema migration, RLS enablement and security-check verification completed. Android auth/client integration and the AI gateway are not yet implemented.
