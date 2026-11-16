# ⚙️ MediChannel API

### Clinic Channeling Backend

REST API for authentication, RBAC, encrypted patient/staff data, and clinic operations.

<p>
  <img alt="Java" src="https://img.shields.io/badge/Java-21-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white" />
  <img alt="Spring Boot" src="https://img.shields.io/badge/Spring%20Boot-4.1-6DB33F?style=for-the-badge&logo=springboot&logoColor=white" />
  <img alt="PostgreSQL" src="https://img.shields.io/badge/PostgreSQL-18-4169E1?style=for-the-badge&logo=postgresql&logoColor=white" />
  <img alt="Flyway" src="https://img.shields.io/badge/Flyway-Migrations-CC0200?style=for-the-badge&logo=flyway&logoColor=white" />
  <img alt="JWT" src="https://img.shields.io/badge/Auth-JWT%20%2B%20RBAC-000000?style=for-the-badge&logo=jsonwebtokens&logoColor=white" />
</p>

<p>
  <img alt="AES" src="https://img.shields.io/badge/Crypto-AES--GCM%20%2B%20HMAC-2C3E50?style=flat-square" />
  <img alt="OpenAPI" src="https://img.shields.io/badge/Docs-Swagger%20%2F%20OpenAPI-85EA2D?style=flat-square&logo=swagger&logoColor=black" />
  <img alt="Port" src="https://img.shields.io/badge/Port-8095-0A66C2?style=flat-square" />
</p>

| Resource | URL |
|----------|-----|
| Health | [http://localhost:8095/api/health](http://localhost:8095/api/health) |
| Swagger UI | [http://localhost:8095/swagger-ui.html](http://localhost:8095/swagger-ui.html) |
| OpenAPI JSON | [http://localhost:8095/v3/api-docs](http://localhost:8095/v3/api-docs) |
| Project README | [../README.md](../README.md) |
| API reference | [../docs/api.md](../docs/api.md) |
| Postman | [../docs/postman/MediChannel-API.postman_collection.json](../docs/postman/MediChannel-API.postman_collection.json) |

---

## Requirements

- Java 21+
- Maven Wrapper (`mvnw`)
- PostgreSQL database `medichannel_db`

## Run (dev)

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
```

## Auth (quick reference)

```text
POST /api/auth/register   # customer self-register
POST /api/auth/login      # JWT in body + Set-Cookie access_token
GET  /api/auth/me         # Bearer or cookie
POST /api/admin/users     # DOCTOR | MANAGER | ADMIN (USER_CREATE_STAFF)
```

## Demo accounts (`SEED_ENABLED=true`)

Shared password: `Password1`

| Role | Email |
|------|--------|
| CUSTOMER | `patient@medichannel.local` |
| DOCTOR | `doctor@medichannel.local` |
| MANAGER | `manager@medichannel.local` |
| ADMIN | `demo.admin@medichannel.local` |

Bootstrap admin: `admin@medichannel.local` / `Admin@12345`

## Configuration

See [.env.example](.env.example). The `dev` profile supplies local JWT/crypto defaults for development only.
