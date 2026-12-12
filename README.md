# ULTRON — Student Edition (Stage 1)

ULTRON is an Android-first assistant. The first six months focus on Student Edition; Business mode is intentionally deferred.

## Source status
- Student-focused Kotlin + Jetpack Compose Android UI.
- Voice input and text-to-speech prototypes.
- OpenAI/Gemini/Claude provider selector.
- Android HTTPS AI gateway client.
- Android Keystore encrypted storage for the app-to-gateway token.
- FastAPI gateway for OpenAI Responses, Gemini generateContent and Anthropic Messages.
- Backend tests for health, authentication and missing provider configuration.
- Existing encrypted-memory and one-time action-approval prototypes.

## Important: not yet a finished APK
The backend is not deployed, real provider credentials are not configured, and an Android build has not yet been verified. Live AI requires a deployed HTTPS backend, provider keys stored as hosting secrets, and the backend URL plus app token configured in Android Settings.

## Security
- Never commit provider API keys or app tokens.
- Provider keys belong only in backend hosting secrets.
- This repository is currently public; do not add private documents or credentials.
- Review any paid API billing with a parent/guardian before enabling it.

See `backend/README.md` and `docs/AI_PROVIDER_CONNECTIONS.md`.
