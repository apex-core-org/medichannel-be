# MediChannel API

Spring Boot REST API for MediChannel.

## Requirements

- Java 21+
- Maven Wrapper (`mvnw`)
- PostgreSQL database `medichannel_db`

## Run (dev)

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
```

Default port: `8095`

## Health

```
GET http://localhost:8095/api/health
```

## Auth (quick)

```
POST /api/auth/register   # customer self-register
POST /api/auth/login      # JWT in body + Set-Cookie access_token
GET  /api/auth/me         # Bearer or cookie
POST /api/admin/users     # ADMIN only (USER_CREATE_STAFF)
```

API docs: [`../docs/api.md`](../docs/api.md)  
Postman: import [`../docs/postman/MediChannel-API.postman_collection.json`](../docs/postman/MediChannel-API.postman_collection.json)

## Swagger UI

```
http://localhost:8095/swagger-ui.html
```

## Configuration

See [`.env.example`](.env.example) for the full list. Common variables:

| Variable | Description | Dev default |
|----------|-------------|-------------|
| `DATABASE_URL` | JDBC URL | `jdbc:postgresql://localhost:5432/medichannel_db` |
| `DATABASE_USERNAME` | DB user | `postgres` |
| `DATABASE_PASSWORD` | DB password | `1` |
| `CORS_ALLOWED_ORIGINS` | Comma-separated origins | `http://localhost:3000` |
| `SERVER_PORT` | HTTP port | `8095` |
| `SPRING_PROFILES_ACTIVE` | Profile | `dev` |
| `JWT_SECRET` | Base64 HS256 secret | set in `application-dev.yml` |
| `ENCRYPTION_KEY` | Base64 32-byte AES key | set in `application-dev.yml` |
| `HMAC_KEY` | HMAC key for email/NIC hashes | set in `application-dev.yml` |
| `ADMIN_EMAIL` / `ADMIN_PASSWORD` | Bootstrap first ADMIN | `admin@medichannel.local` / `Admin@12345` |
