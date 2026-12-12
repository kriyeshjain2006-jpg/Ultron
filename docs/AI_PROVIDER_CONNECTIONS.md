# AI provider connection status

Student ULTRON uses a server-side gateway. The Android application must never contain OpenAI, Gemini or Anthropic provider API keys.

## Implemented in source
- FastAPI gateway endpoint: POST /v1/chat
- Provider routing for OpenAI Responses, Gemini generateContent and Anthropic Messages
- Student-mode system instruction
- Request size bounds and basic application bearer authentication
- Provider secrets read from server environment variables
- Health endpoint

## Still required before live connections work
1. Deploy the backend over HTTPS.
2. Configure ULTRON_APP_TOKEN as a hosting secret.
3. Configure the provider API keys as hosting secrets.
4. Add the backend HTTPS URL and user-authentication flow to the Android app.
5. Test each provider with real credentials and verify usage/billing controls.

A source-code integration is not a live connection until deployment and authenticated provider requests have succeeded.
