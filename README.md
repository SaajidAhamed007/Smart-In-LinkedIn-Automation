# SmartIn — AI LinkedIn Post Generator (Backend)

Spring Boot backend that helps users **generate LinkedIn posts with AI**, manage drafts, and **publish to LinkedIn asynchronously** via Kafka.

This repository is the API layer. A separate frontend (React/Vite) consumes these endpoints.

---

## What this project does

1. Authenticate users with **LinkedIn OAuth 2.0**
2. Issue a **JWT** for subsequent API calls
3. Generate or refine post copy with **Google Gemini**
4. Save drafts in **MySQL**
5. Queue publish jobs on **Kafka**
6. Publish to LinkedIn through the **UGC Posts API**

---

## Architecture overview

```text
Frontend (React)
      │  REST + JWT
      ▼
┌──────────────────────────────────────────┐
│              Spring Boot API             │
│  controller → service → repository       │
│         │              │                 │
│         ▼              ▼                 │
│   GeminiClient      MySQL (JPA)          │
│         │                                │
│         ▼                                │
│  Kafka producer ──► Kafka topic          │
│         │                                │
│         ▼                                │
│  Kafka consumer → LinkedInShareService   │
└──────────────────────────────────────────┘
                     │
                     ▼
              LinkedIn UGC API
```

### Publish flow (async)

1. `POST /api/posts/publish-now` saves the post as `QUEUED`
2. `KafkaPostProducer` emits a `PostPublishEvent`
3. `KafkaPostConsumer` picks it up
4. `PostService.processPostPublishing()` calls LinkedIn
5. Status becomes `PUBLISHED` or `FAILED`

This keeps the HTTP request fast and isolates LinkedIn latency/failures from the API response path.

---

## Package modularization (how to explain each layer)

Base package: `com.hasa.linkedIn.Post.Generator`

| Package | Responsibility | Interview talking point |
|---|---|---|
| `controller` | HTTP entry points, request validation, auth context | Thin layer — no business logic |
| `service` | Business rules: drafts, ownership checks, publish orchestration | Domain logic lives here |
| `repository` | Spring Data JPA data access | Persistence abstraction over MySQL |
| `model` | JPA entities + enums (`User`, `Post`, `PostStatus`) | Database schema mapped to objects |
| `dto` | Request/response contracts for the API | Keeps entities internal; validates input |
| `config` | Security, JWT filter, CORS, shared beans | Cross-cutting infrastructure |
| `integration` | External AI client (`GeminiClient`) | Third-party API isolation |
| `kafka` | Producer + consumer for publish events | Async decoupling |
| `event` | Kafka payload records (`PostPublishEvent`) | Clear event contract |

### Key classes

- **`AuthController`** — LinkedIn OAuth login/callback + current user (`/auth/me`)
- **`PostController`** — CRUD, AI generate, publish-now endpoints
- **`PostService`** — draft/publish lifecycle and ownership enforcement
- **`LinkedInShareService`** — LinkedIn UGC publish call
- **`GeminiClient`** — prompt → structured title/content/hashtags
- **`JwtAuthenticationFilter` / `JwtUtil`** — Bearer JWT validation and issuance
- **`SecurityConfig`** — public vs authenticated routes

---

## Tech stack

| Layer | Technology |
|---|---|
| Runtime | Java 21, Spring Boot 3.3 |
| Security | Spring Security, JWT (jjwt), LinkedIn OAuth 2.0 |
| Persistence | Spring Data JPA, MySQL |
| Messaging | Apache Kafka in KRaft mode (Docker Compose, no ZooKeeper) |
| AI | Google Gemini API |
| Build | Maven (+ Maven Wrapper) |

---

## Project structure

```text
src/main/java/com/hasa/linkedIn/Post/Generator/
├── LinkedInPostGeneratorApplication.java
├── config/          # Security, JWT, CORS, AppConfig
├── controller/      # AuthController, PostController
├── dto/             # PostRequest, PostResponse, GeneratePostRequest
├── event/           # PostPublishEvent
├── integration/     # GeminiClient
├── kafka/           # KafkaPostProducer, KafkaPostConsumer
├── model/           # User, Post, PostStatus
├── repository/      # UserRepository, PostRepository
└── service/         # PostService, LinkedInShareService
```

See [ARCHITECTURE.md](ARCHITECTURE.md) for a deeper walkthrough of request paths and post statuses.

---

## API summary

### Auth

| Method | Path | Auth | Purpose |
|---|---|---|---|
| `GET` | `/auth/linkedin/login` | Public | Redirect to LinkedIn consent |
| `POST` | `/auth/linkedin` | Public | Exchange OAuth `code` → JWT |
| `GET` | `/login/oauth2/code/linkedin` | Public | Browser redirect callback → frontend |
| `GET` | `/auth/me` | Bearer JWT | Current user profile |

### Posts

| Method | Path | Auth | Purpose |
|---|---|---|---|
| `POST` | `/api/posts` | JWT | Create draft |
| `POST` | `/api/posts/generate` | JWT | AI generate / refine |
| `POST` | `/api/posts/publish-now` | JWT | Queue LinkedIn publish |
| `GET` | `/api/posts` | JWT | List my posts |
| `GET` | `/api/posts/{id}` | JWT | Get one post (owner only) |
| `PUT` | `/api/posts/{id}` | JWT | Update draft |
| `DELETE` | `/api/posts/{id}` | JWT | Delete non-published post |

---

## Post status lifecycle

```text
DRAFT → QUEUED → PUBLISHING → PUBLISHED
                     ↘ FAILED
DRAFT → SCHEDULED   (prepared for future scheduler support)
```

---

## Prerequisites

- Java 21+
- Maven 3.9+ (or use `./mvnw`)
- MySQL running locally
- Docker (for Kafka via Compose)
- LinkedIn Developer App credentials
- Gemini API key

---

## Setup

### 1. Start Kafka

```bash
docker compose up -d
```

### 2. Configure the app

Copy the example env file and fill in real values:

```bash
cp .env.example .env
```

Also create `src/main/resources/application.properties` (gitignored) using:

```bash
cp src/main/resources/application.properties.example \
   src/main/resources/application.properties
```

### 3. Run the backend

```bash
./mvnw spring-boot:run
```

API base: `http://localhost:8080`

---

## Engineering concepts demonstrated

- Layered (controller / service / repository) architecture
- OAuth 2.0 + JWT dual-token pattern (LinkedIn token stored for publish; JWT used by API)
- Async processing with Kafka
- External API integration (Gemini + LinkedIn)
- Input validation with Bean Validation
- Ownership checks before update/delete
- Dockerized local infrastructure

---

## Author

**Saajid Ahamed**  
GitHub: https://github.com/SaajidAhamed007
