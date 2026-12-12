from fastapi.testclient import TestClient
from app import app

client = TestClient(app)

def test_health_is_public():
    response = client.get('/health')
    assert response.status_code == 200
    assert response.json()['status'] == 'ok'

def test_chat_rejects_missing_app_token(monkeypatch):
    monkeypatch.setenv('ULTRON_APP_TOKEN', 'a-secure-test-token-which-is-long')
    response = client.post('/v1/chat', json={
        'provider': 'openai', 'model': 'test-model',
        'messages': [{'role': 'user', 'content': 'hello'}]
    })
    assert response.status_code == 401

def test_chat_rejects_unconfigured_gateway(monkeypatch):
    monkeypatch.delenv('ULTRON_APP_TOKEN', raising=False)
    response = client.post('/v1/chat', headers={'Authorization': 'Bearer anything'}, json={
        'provider': 'openai', 'model': 'test-model',
        'messages': [{'role': 'user', 'content': 'hello'}]
    })
    assert response.status_code == 503

def test_provider_key_missing_is_reported(monkeypatch):
    monkeypatch.setenv('ULTRON_APP_TOKEN', 'a-secure-test-token-which-is-long')
    monkeypatch.delenv('OPENAI_API_KEY', raising=False)
    response = client.post('/v1/chat', headers={'Authorization': 'Bearer a-secure-test-token-which-is-long'}, json={
        'provider': 'openai', 'model': 'test-model',
        'messages': [{'role': 'user', 'content': 'hello'}]
    })
    assert response.status_code == 503
    assert 'not configured' in response.json()['detail'].lower()
