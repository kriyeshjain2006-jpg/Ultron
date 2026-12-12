# ULTRON AI Gateway

FastAPI service for Student ULTRON. Provider credentials remain on the server.

## Endpoints
- GET /health
- POST /v1/chat

## Required server environment
- ULTRON_APP_TOKEN: long random application-to-backend bearer token
- OPENAI_API_KEY: optional until OpenAI is enabled
- GEMINI_API_KEY: optional until Gemini is enabled
- ANTHROPIC_API_KEY: optional until Claude is enabled

Do not commit real credentials. Configure them as secrets in the hosting provider.
Do not put provider API keys or ULTRON_APP_TOKEN in the Android APK.

## Run locally
Python 3.12+:
```bash
cd backend
python -m venv .venv
source .venv/bin/activate
pip install -r requirements.txt
uvicorn app:app --reload
```

The service intentionally refuses requests until ULTRON_APP_TOKEN is configured.
Provider requests are stateless; chat history is sent by the Android client and is not stored here.
