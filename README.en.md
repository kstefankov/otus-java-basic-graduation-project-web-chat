> 🇷🇺 [Читать на русском](README.md) | 🇬🇧 [Read in English](README.en.md)

# 🌐 Browser Chat Application

> A full-featured educational browser-based chat with a pure Java server, Long-Polling updates, and PostgreSQL.

## ✨ Features
- 🔐 **Authentication:** Registration and login with session tokens (30-min TTL, auto-cleanup of expired sessions)
- 💬 **Chat Types:** Global (`Broadcast`), Private (`Private` tet-a-tet), Group (`Group`)
- 🔄 **Real-time:** Long-Polling for instant message delivery without WebSockets
- 👑 **Admin Panel:** Session kick, complete user deletion
- 😀 **Client:** Dark theme, emoji panel, duplicate protection, auto-refreshing chat list (with DeepSeek assistance)
- ⚡ **Optimization:** `ConcurrentHashMap` for chat/message caching, `HikariCP` connection pooling
- 🗄 **Database:** PostgreSQL + Flyway for automatic migrations on startup

## 🛠 Technology Stack
| Component | Technologies |
|-----------|-------------|
| **Backend** | Java 17, Custom HTTP Server (`ServerSocket`), Jackson, Log4j2 |
| **Database** | PostgreSQL 12+, JDBC, HikariCP, Flyway |
| **Frontend** | HTML5, CSS3, Vanilla JS, Fetch API, Long-Polling |
| **Architecture** | DAO/Service/Processor, `Dispatcher`, Thread Pool, Session Manager |

## 📐 Project Architecture
The project is implemented **without third-party web frameworks** (Spring, Tomcat, etc.). The server independently:
1. Accepts TCP connections via `ServerSocket`
2. Parses HTTP requests in `RequestParser`
3. Routes requests through `Dispatcher` to corresponding `Processor`s
4. Maintains long-lived connections in `LongPollingQueue` for real-time emulation
5. Works with the database via JDBC and caches data in memory to reduce load

## ⚙️ Configuration
The application automatically creates configuration files on first run if they are missing.

| File | Purpose |
|------|---------|
| `./config/config.properties` | Public settings (server port, cache limits, long-poll timeouts) |
| `./secrets/secrets.properties` | Sensitive data (DB URL, PostgreSQL credentials, admin password) |

Minimal `secrets.properties` example:
```properties
db.url=jdbc:postgresql://localhost:5432/http_chat
db.username=postgres
db.password=your_db_password
chat.firstadmin.username=Admin
chat.firstadmin.password=admin
```

## 🔮 Necessary Improvements
- 🔐 **Password Security:** Migrate from plaintext password storage to cryptographic hashing (e.g., `BCrypt`).
- 👤 **Login/Display Name Separation:** Split `login` (for authentication) and `nickname` (user-facing display name).
- 🐳 **Containerization:** Prepare `Dockerfile` and `docker-compose.yml` for quick deployment of the app and PostgreSQL in an isolated environment.
- ♻️ **Soft Delete for Users:** Change account deletion logic. Instead of physical deletion, use logical deletion (e.g., `is_deleted flag` / `INACTIVE` status). Chat history and messages will be preserved; deleted users will appear as "Deleted Account" or "Inactive" in the UI.
- 🔄 **Account Management:** Add functionality to change `password`, `nickname`, and group names