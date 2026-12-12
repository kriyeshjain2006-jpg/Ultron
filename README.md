# ULTRON — Android AI Assistant (development)

ULTRON is an Android-first personal assistant project. The current implementation is an early development build, not a complete phone-control assistant.

## Implemented in the current source
- Kotlin + Jetpack Compose Android chat interface.
- OpenAI, Gemini and Claude provider selection through a separately hosted HTTPS gateway.
- Android Keystore AES-GCM encryption for the gateway token stored on the device.
- On-demand speech recognition launched only after the user taps the microphone.
- Runtime microphone permission request.
- Android TextToSpeech for spoken assistant replies, with a visible stop-speaking control.
- Backend FastAPI routes for the three provider APIs and basic automated backend tests.
- Android unit-test and debug-APK CI workflow.

## Not yet implemented or verified
- No always-available wake phrase detector. Voice recognition is tap-to-start and uses Android's speech-recognition service.
- No persistent encrypted personal conversation-memory vault or memory-management screen.
- No Android action broker, phone automation, app integrations, or per-action confirmation flow.
- No deployed backend, production authentication/session management, rate limiting, or live provider credentials.
- No signed release APK and no physical-device verification on the Vivo V2153.
- No guarantee that every provider model identifier or account entitlement will work until live API smoke tests are run.

## Setup and security
The app needs a deployed HTTPS gateway URL and an app token. Provider API keys belong only in backend hosting secrets; never put them in the Android app or source repository. A static token embedded in a distributed APK is not a production-grade identity system and must be replaced with a proper user/device authentication flow before public release.

This repository is public. Do not commit credentials, private documents, or personal data. Review any paid API billing with a parent/guardian before enabling it.

## Current development status
CI passing means the source compiles, automated tests pass, and a debug APK can be assembled. It does not mean the app is production-ready or that its external services have been configured. See `backend/README.md` and `docs/AI_PROVIDER_CONNECTIONS.md`.
