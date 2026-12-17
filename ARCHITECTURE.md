# Architecture & Modularization Guide

Use this document when explaining the repo in interviews. It maps each package to a clear responsibility and walks through the main request flows.

---

## Design principle

The backend follows a **layered architecture** with clear boundaries:

```text
HTTP  →  Controller  →  Service  →  Repository / Integration / Kafka
              │              │
              │              ├── owns business rules
              │              └── orchestrates side effects
              └── maps DTOs ↔ domain objects only
```

Rules of thumb:

- Controllers do **not** talk to LinkedIn/Gemini/Kafka directly (except Auth OAuth exchange, which is auth-specific).
- Services do **not** know about HTTP status codes.
- Repositories do **not** contain business rules.
- External APIs live under `integration` or dedicated services (`LinkedInShareService`).

---

## Package responsibilities

### `controller`

**Purpose:** Accept HTTP requests, validate payloads, resolve the authenticated user, return responses.

| Class | Role |
|---|---|
| `AuthController` | LinkedIn OAuth start/callback, JWT issuance, `/auth/me` |
| `PostController` | Post CRUD, AI generation endpoint, publish-now |

**Why separate from service?**  
Keeps transport concerns (headers, status codes, SecurityContext) out of domain logic.

---

### `service`

**Purpose:** Business logic and orchestration.

| Class | Role |
|---|---|
| `PostService` | Draft creation, ownership checks, AI parse, publish orchestration |
| `LinkedInShareService` | Builds LinkedIn UGC payload and posts it |

**Why `LinkedInShareService` is separate from `PostService`?**  
Publishing is an external side effect. Isolating it makes LinkedIn API changes, retries, or mock testing easier without touching draft/CRUD logic.

---

### `repository`

**Purpose:** Persistence via Spring Data JPA.

| Interface | Role |
|---|---|
| `UserRepository` | Lookup users by email / id |
| `PostRepository` | Query posts by user, status, schedule window |

---

### `model`

**Purpose:** JPA entities and domain enums — the shape of data in MySQL.

| Type | Role |
|---|---|
| `User` | Account + LinkedIn connection fields (access token, LinkedIn user id) |
| `Post` | Content, hashtags, status, schedule/publish timestamps, owner |
| `PostStatus` | Lifecycle states (`DRAFT`, `QUEUED`, `PUBLISHING`, `PUBLISHED`, `FAILED`, `SCHEDULED`) |

---

### `dto`

**Purpose:** API contracts. Entities are not exposed directly to clients.

| Class | Role |
|---|---|
| `PostRequest` | Create/update payload + Bean Validation |
| `PostResponse` | Safe response shape (`fromPost` mapper) |
| `GeneratePostRequest` | Prompt + optional existing content for refinement |

---

### `config`

**Purpose:** Cross-cutting infrastructure wiring.

| Class | Role |
|---|---|
| `SecurityConfig` | Public vs authenticated routes, JWT filter order |
| `JwtAuthenticationFilter` | Reads `Authorization: Bearer`, sets SecurityContext |
| `JwtUtil` | Create / parse / validate JWTs |
| `CorsConfig` | Allows local frontend origins |
| `AppConfig` | Shared beans (`RestTemplate`, `ObjectMapper`) |

---

### `integration`

**Purpose:** Outbound AI HTTP client.

| Class | Role |
|---|---|
| `GeminiClient` | Calls Gemini generateContent and returns raw text |

Keeping AI here means `PostService` only cares about “give me generated text,” not Google API URL/schema details.

---

### `kafka` + `event`

**Purpose:** Asynchronous publish pipeline.

| Class | Role |
|---|---|
| `PostPublishEvent` | Kafka message payload (`postId`) |
| `KafkaPostProducer` | Emits event after a post is queued |
| `KafkaPostConsumer` | Listens and triggers `processPostPublishing` |

**Why Kafka instead of publishing inside the HTTP request?**

- API responds quickly after queueing
- LinkedIn latency/outages do not block the user request
- Demonstrates event-driven design suitable for scale

---

## End-to-end flows

### 1. LinkedIn login → JWT

```text
Browser → GET /auth/linkedin/login
       → LinkedIn consent
       → POST /auth/linkedin { code }
       → exchange code for LinkedIn access_token
       → fetch /v2/userinfo
       → upsert User (store LinkedIn token)
       → return app JWT + user profile
```

**Interview note:** Two tokens exist on purpose.

- **LinkedIn access token** — stored on `User`, used only to publish
- **App JWT** — returned to the frontend, used on every `/api/**` call

---

### 2. AI generate post

```text
POST /api/posts/generate
  → PostController
  → PostService.generatePost()
  → GeminiClient.generatePost(prompt, existingContent?)
  → parse Title / Content / Hashtags
  → return PostResponse (not yet persisted unless client saves draft)
```

---

### 3. Publish now (async)

```text
POST /api/posts/publish-now
  → save Post as QUEUED
  → KafkaPostProducer.publish(postId)
  → return PostResponse quickly

Background:
  KafkaPostConsumer.consume(event)
  → PostService.processPostPublishing(postId)
  → status PUBLISHING
  → LinkedInShareService.publishToLinkedIn(...)
  → PUBLISHED or FAILED
```

---

## Ownership & security rules

- JWT filter extracts email into `SecurityContext`
- `PostController` loads the current `User` by email
- `PostService.getPostByIdForUser` rejects access if `post.user.id != currentUser.id`
- Published posts cannot be edited or deleted

These are good interview points for **authorization beyond authentication**.

---

## Infrastructure dependencies

| Dependency | Used for |
|---|---|
| MySQL | Users + posts persistence |
| Kafka (KRaft via Compose, no ZooKeeper) | Async publish events |
| LinkedIn Developer App | OAuth + UGC posting |
| Gemini API key | Content generation |

Local Kafka:

```bash
docker compose up -d
```

---

## How to explain this in 60 seconds

> “SmartIn is a Spring Boot backend for AI LinkedIn content. Auth uses LinkedIn OAuth and then issues a JWT. Controllers stay thin; services own business rules. Gemini is isolated in an integration client. Publishing is async: the API queues a Kafka event, a consumer calls LinkedIn, and the post status moves from QUEUED → PUBLISHING → PUBLISHED/FAILED. Packages are split by responsibility so each layer is easy to test and reason about.”
