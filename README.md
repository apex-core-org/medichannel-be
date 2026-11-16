# ⚙️ MediChannel API

Spring Boot REST API for MediChannel.

> 📘 Full project guide (stack, demo users, architecture): **[../README.md](../README.md)**  
> 📄 Endpoint reference: **[../docs/api.md](../docs/api.md)**  
> 📮 Postman: **[../docs/postman/MediChannel-API.postman_collection.json](../docs/postman/MediChannel-API.postman_collection.json)**

---

## 📋 Requirements

- ☕ Java 21+
- 📦 Maven Wrapper (`mvnw`)
- 🐘 PostgreSQL database `medichannel_db`

---

## 🚀 Run (dev)

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
```

Default port: **8095**

| Link | URL |
|------|-----|
| ❤️ Health | http://localhost:8095/api/health |
| 📘 Swagger | http://localhost:8095/swagger-ui.html |

---

## 🔐 Auth (quick)

```text
POST /api/auth/register   # customer self-register
POST /api/auth/login      # JWT in body + Set-Cookie access_token
GET  /api/auth/me         # Bearer or cookie
POST /api/admin/users     # DOCTOR | MANAGER | ADMIN (USER_CREATE_STAFF)
```

---

## 👥 Demo logins (`SEED_ENABLED=true`)

Password for all demo roles: **`Password1`**

| Role | Email |
|------|--------|
| 🧑 Patient | `patient@medichannel.local` |
| 🩺 Doctor | `doctor@medichannel.local` |
| 📋 Manager | `manager@medichannel.local` |
| 🛠️ Admin | `demo.admin@medichannel.local` |

Bootstrap admin: `admin@medichannel.local` / `Admin@12345`

---

## ⚙️ Configuration

See [`.env.example`](.env.example). Dev profile supplies local JWT/crypto defaults.
