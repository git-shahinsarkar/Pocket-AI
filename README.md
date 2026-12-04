# Pocket AI (Android)

Save anything from any app, let AI organize it, chat with your saved knowledge, plan your day, and run sourced research — with free, subscription or API-key AI.

## Build

**GitHub (no setup):** push this folder to a GitHub repo. The `Build APK` workflow runs automatically; download the APK from the run's *Artifacts*.

**Android Studio:** open the folder, let Gradle sync, press Run. Requires JDK 17, Android SDK 35.

## What works in this build (v0.1)

| Area | Status |
|---|---|
| Save from any app via Share (links, text, images, video, PDF, Office files, multiple files) | Done |
| Instant save, background AI processing with real status (Reading → Organizing → Ready / Limited / Failed) | Done |
| Link reading (Open Graph + article text), PDF / DOCX / PPTX / XLSX / TXT text extraction | Done |
| AI title, summary, key points, tags, folder — Automatic / Hybrid / Manual + your own rules | Done |
| Vault: filters, AI collections, search, item detail, edit title/tags/folder/note, favorite, delete, share, open original | Done |
| Chat assistant grounded on your Vault with numbered sources; voice input; chat history | Done |
| Natural-language tasks ("remind me Friday at 10 to…" in English or Bangla) | Done |
| Schedule: day timeline + month calendar, task editor, categories, priority, reminders (survive reboot), recurring | Done |
| Research: plan → per-question research → Markdown report, live web search with Claude, Vault as evidence, cancel | Done |
| AI tiers: **Free** (OpenRouter sign-in, Gemini free key), **Subscription** (slots ready, need provider approval), **API key** (Claude, OpenAI, xAI, OpenRouter, custom) | Done |
| Per-role routing (Chat / Organize / Research) with automatic choice | Done |
| Google Drive backup & restore | Next build |
| Image text reading (OCR), video transcripts | Later build |

## Architecture

```
ui/            Compose screens (Home, Chat, Vault, Item, Schedule, Research, Connections, Backup)
capture/       Share receiver, link + file text extraction, AI organizer, background worker
assistant/     Chat service (Vault-grounded), research worker
ai/            Provider catalog (3 tiers), settings + routing, one client for OpenAI-compatible + Anthropic APIs, OpenRouter PKCE
data/          Room database (stable UUIDs, versions, checksums — ready for incremental backup), repositories, Keystore-encrypted secrets
tasks/         Task repository, natural-language parser, reminders
```

Security: API keys are encrypted with an Android Keystore AES-GCM key and never logged or backed up. Web pages and files are passed to AI as untrusted data with explicit instructions to ignore commands inside them.

## Notes

- **OpenRouter sign-in** uses the callback `pocketai://oauth/openrouter`. If OpenRouter rejects custom app callbacks for your account, paste a key from openrouter.ai/keys instead — free models still work.
- **ChatGPT / SuperGrok sign-in** are shown as "Soon": they require registering the app with OpenAI / xAI first.
- Default model names can be changed per provider in Connections.
