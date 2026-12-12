import os
from typing import Literal
import httpx
from fastapi import FastAPI, Header, HTTPException
from pydantic import BaseModel, Field

app = FastAPI(title="ULTRON AI Gateway", version="0.1.0")

Provider = Literal["openai", "gemini", "claude"]

class Message(BaseModel):
    role: Literal["user", "assistant"]
    content: str = Field(min_length=1, max_length=20000)

class ChatRequest(BaseModel):
    provider: Provider
    model: str = Field(min_length=1, max_length=120)
    messages: list[Message] = Field(min_length=1, max_length=40)
    mode: Literal["student"] = "student"

class ChatResponse(BaseModel):
    provider: Provider
    model: str
    text: str

def require_app_token(authorization: str | None) -> None:
    expected = os.getenv("ULTRON_APP_TOKEN", "")
    if not expected:
        raise HTTPException(status_code=503, detail="Gateway is not configured.")
    if authorization != f"Bearer {expected}":
        raise HTTPException(status_code=401, detail="Unauthorised.")

def student_system_prompt() -> str:
    return (
        "You are ULTRON Student Edition, a careful multilingual study assistant. "
        "Explain concepts clearly, help organise study, and analyse only materials "
        "the student provides when asked to predict exam questions. Never guarantee "
        "exam predictions. Distinguish sourced facts from uncertainty. Do not claim "
        "to have read files that were not supplied."
    )

@app.get("/health")
async def health():
    return {"status": "ok", "service": "ultron-ai-gateway"}

@app.post("/v1/chat", response_model=ChatResponse)
async def chat(payload: ChatRequest, authorization: str | None = Header(default=None)):
    require_app_token(authorization)
    system = student_system_prompt()
    messages = [{"role": m.role, "content": m.content} for m in payload.messages]
    timeout = httpx.Timeout(45.0, connect=10.0)

    async with httpx.AsyncClient(timeout=timeout) as client:
        if payload.provider == "openai":
            key = os.getenv("OPENAI_API_KEY", "")
            if not key:
                raise HTTPException(status_code=503, detail="OpenAI provider is not configured.")
            response = await client.post(
                "https://api.openai.com/v1/responses",
                headers={"Authorization": f"Bearer {key}"},
                json={
                    "model": payload.model,
                    "instructions": system,
                    "input": messages,
                },
            )
            data = response.json()
            if response.is_error:
                raise HTTPException(status_code=response.status_code, detail="OpenAI request failed.")
            chunks = []
            for item in data.get("output", []):
                if item.get("type") == "message":
                    for part in item.get("content", []):
                        if part.get("type") == "output_text":
                            chunks.append(part.get("text", ""))
            answer = "\n".join(chunks).strip()

        elif payload.provider == "gemini":
            key = os.getenv("GEMINI_API_KEY", "")
            if not key:
                raise HTTPException(status_code=503, detail="Gemini provider is not configured.")
            contents = [
                {"role": "model" if m["role"] == "assistant" else "user",
                 "parts": [{"text": m["content"]}]}
                for m in messages
            ]
            response = await client.post(
                f"https://generativelanguage.googleapis.com/v1beta/models/{payload.model}:generateContent",
                headers={"x-goog-api-key": key},
                json={
                    "systemInstruction": {"parts": [{"text": system}]},
                    "contents": contents,
                },
            )
            data = response.json()
            if response.is_error:
                raise HTTPException(status_code=response.status_code, detail="Gemini request failed.")
            answer = "".join(
                part.get("text", "")
                for part in data.get("candidates", [{}])[0].get("content", {}).get("parts", [])
            ).strip()

        else:
            key = os.getenv("ANTHROPIC_API_KEY", "")
            if not key:
                raise HTTPException(status_code=503, detail="Claude provider is not configured.")
            response = await client.post(
                "https://api.anthropic.com/v1/messages",
                headers={
                    "x-api-key": key,
                    "anthropic-version": "2023-06-01",
                    "content-type": "application/json",
                },
                json={
                    "model": payload.model,
                    "max_tokens": 2048,
                    "system": system,
                    "messages": messages,
                },
            )
            data = response.json()
            if response.is_error:
                raise HTTPException(status_code=response.status_code, detail="Claude request failed.")
            answer = "".join(
                part.get("text", "")
                for part in data.get("content", [])
                if part.get("type") == "text"
            ).strip()

    if not answer:
        raise HTTPException(status_code=502, detail="The provider returned no text.")
    return ChatResponse(provider=payload.provider, model=payload.model, text=answer)
