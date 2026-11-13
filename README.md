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

## Swagger UI

```
http://localhost:8095/swagger-ui.html
```

## Configuration

| Variable | Description | Dev default |
|----------|-------------|-------------|
| `DATABASE_URL` | JDBC URL | `jdbc:postgresql://localhost:5432/medichannel_db` |
| `DATABASE_USERNAME` | DB user | `postgres` |
| `DATABASE_PASSWORD` | DB password | `1` |
| `CORS_ALLOWED_ORIGINS` | Comma-separated origins | `http://localhost:3000` |
| `SERVER_PORT` | HTTP port | `8095` |
| `SPRING_PROFILES_ACTIVE` | Profile | `dev` |
