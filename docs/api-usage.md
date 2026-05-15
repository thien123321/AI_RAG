# API Usage

## Dashboard auth

### Register

`POST /api/auth/register`

```json
{
  "email": "owner@example.com",
  "password": "strong-password",
  "fullName": "Owner Name"
}
```

### Login

`POST /api/auth/login`

```json
{
  "email": "owner@example.com",
  "password": "strong-password"
}
```

## Create bot

`POST /api/bots`

```json
{
  "name": "Sales Assistant",
  "systemPrompt": "Bạn là bot trả lời về tài liệu bán hàng.",
  "welcomeMessage": "Xin chào, tôi sẵn sàng hỗ trợ.",
  "modelName": "gemini-1.5-flash",
  "temperature": 0.4,
  "topK": 20,
  "topP": 0.95,
  "retrievalTopK": 4
}
```

## Public chat

`POST /v1/chat`

Header:

```text
X-API-KEY: sbp_xxx_yyy
```

Body:

```json
{
  "message": "Tóm tắt chính sách đổi trả",
  "sessionId": "optional-session-id"
}
```

## Public chat stream

`POST /v1/chat/stream`

Header:

```text
X-API-KEY: sbp_xxx_yyy
```

Body giống `POST /v1/chat`, response trả theo SSE events `message`, `sources`, `done`.

