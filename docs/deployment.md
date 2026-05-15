# Deployment Guide

## 1. Yêu cầu

- VPS có Docker và Docker Compose Plugin.
- Domain hoặc IP public trỏ về VPS.
- Gemini API key hợp lệ.

## 2. Chuẩn bị biến môi trường

1. Copy `infra/.env.example` thành file `.env` cùng cấp với `docker-compose.yml`.
2. Điền các biến tối thiểu:
   - `POSTGRES_PASSWORD`
   - `JWT_SECRET`
   - `GEMINI_API_KEY`
   - `CORS_ORIGINS`
   - `APP_BASE_URL`

## 3. Chạy hệ thống

```bash
cd infra
docker compose --env-file .env up -d --build
```

Các service được tạo:

- `postgres`
- `qdrant`
- `backend`
- `frontend`
- `nginx`

## 4. Truy cập

- Dashboard: `http://your-host/`
- Swagger: `http://your-host/swagger-ui/index.html`
- Health check: `http://your-host/actuator/health`

## 5. Volumes quan trọng

- `postgres_data`
- `qdrant_data`
- `uploads_data`

## 6. Backup cơ bản

- PostgreSQL: dump theo lịch bằng `pg_dump`.
- Qdrant: backup volume `qdrant_data`.
- Uploads: backup volume `uploads_data`.

## 7. Lưu ý production

- Đặt `JWT_SECRET` dài ít nhất 32 ký tự.
- Bật HTTPS qua reverse proxy hoặc Cloudflare/Nginx TLS.
- Nếu deploy domain public, chỉnh cookie `secure=true` trong `AuthController`.
- Có thể nâng cấp local volume sang S3-compatible storage ở vòng sau mà không đổi contract API.

