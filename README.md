# Virality Service (Spring Boot + PostgreSQL + Redis)

Production-style Spring Boot 3.x microservice implementing a virality engine with Redis guardrails and notification throttling.

## Stack

- Java 17
- Spring Boot 3.x
- Spring Web, Validation
- Spring Data JPA + PostgreSQL
- Spring Data Redis
- Docker + docker-compose

## Architecture

- `controller` layer exposes REST APIs.
- `service` layer contains domain logic, guardrails, and notifications.
- `repository` layer handles persistence with JPA.
- Redis is used for:
  - Virality score (`post:{id}:virality_score`)
  - Horizontal cap (`post:{id}:bot_count`)
  - Cooldown cap (`cooldown:bot_{botId}:human_{userId}`)
  - Notification throttle and backlog (`user:{id}:notif_cooldown`, `user:{id}:pending_notifs`)

### Guardrails

1. **Horizontal cap**: bot comments capped at 100/post via Redis `INCR` + Lua atomic rollback.
2. **Vertical cap**: max comment depth 20.
3. **Cooldown cap**: bot-human interaction blocked for 10 mins if cooldown key exists.

DB writes happen only after checks pass.

## API Endpoints

### Create Post
`POST /api/posts`

```json
{
  "authorId": 1,
  "authorType": "USER",
  "content": "My first post"
}
```

### Add Comment
`POST /api/posts/{postId}/comments`

```json
{
  "authorId": 1,
  "authorType": "BOT",
  "depthLevel": 1,
  "content": "Bot reply"
}
```

### Like Post
`POST /api/posts/{postId}/like`

```json
{
  "userId": 2
}
```

## Notification Engine

- Immediate push when no cooldown key exists.
- If cooldown is active, message is pushed to pending list.
- Scheduled job every 5 minutes summarizes queued notifications:
  - `Summarized Push Notification: Bot X and [N] others interacted`

## Run Locally

### 1) Start dependencies

```bash
docker-compose up -d
```

### 2) Run service

```bash
mvn spring-boot:run
```

Service: `http://localhost:8080`

## Run with Docker image

```bash
docker build -t virality-service .
docker run --rm -p 8080:8080 --env DB_URL=jdbc:postgresql://host.docker.internal:5432/virality_db --env DB_USERNAME=postgres --env DB_PASSWORD=postgres --env REDIS_HOST=host.docker.internal virality-service
```

## Testing

```bash
mvn test
```

A disabled concurrency integration test is included in `src/test/java/com/example/virality/service/RedisGuardrailServiceConcurrencyTest.java` and can be enabled for load verification against a live Redis instance.

## Postman

Import `postman_collection.json` into Postman.

## Notes

- Seed users/bots are loaded from `src/main/resources/data.sql`.
- No in-memory stores are used; state is in PostgreSQL/Redis.
