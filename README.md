# Health Product Recommender — Semantic Caching Demo

A Spring AI + Kotlin + Redis demonstration of **semantic caching** for LLM-backed product recommendations.

Companion article: *[Semantic Caching Deep Dive — Medium series: Token Economics in LLM Applications]*

---

## What This Demonstrates

- **Semantic caching** using Redis Vector Search (VSS) — similar queries return cached responses without hitting the LLM
- **Rules-driven product matching** — LLM extracts intent, Postgres executes the filter, LLM never touches raw data
- **Coupon retrieval** — active coupons for matched products returned alongside recommendations
- **Graceful degradation** — cache failures are non-fatal, the system always returns a live response

### Request Flow

```
User Query
    ↓
Semantic Cache (Redis VSS)  ──── HIT ──→ return cached products + coupons
    ↓ MISS
Intent Extractor (LLM)      ← extracts nutritional criteria as JSON
    ↓
Rules Engine (Postgres)     ← filters products by criteria
    ↓
Coupon Lookup (Postgres)    ← fetches active coupons for matched products
    ↓
Summary Generator (LLM)     ← formats human-readable summary
    ↓
Store in Redis Cache
    ↓
Return to user
```

---

## Prerequisites

- JDK 21
- IntelliJ IDEA (2023.1+ recommended)
- Docker Desktop running
- An OpenAI API key

---

## Local Setup (IntelliJ)

### 1. Start Postgres and Redis via IntelliJ Docker plugin

1. Open the project in IntelliJ
2. In the bottom toolbar, click **Services** (or `View → Tool Windows → Services`)
3. Click the **+** button → **Docker** → **Docker Compose**
4. Point it to `docker-compose.yml` in the project root
5. Click the **Run** ▶ button next to `docker-compose.yml`
6. You should see both `healthrec-postgres` and `healthrec-redis` turn green

> **Alternative:** Right-click `docker-compose.yml` in the Project panel → `Run 'docker-compose.yml'`

Redis Stack includes RedisInsight UI at **http://localhost:8001** — useful for inspecting cached vectors.

---

### 2. Apply the schema and seed data

Once Postgres is running, use IntelliJ's built-in database tool:

1. Open **Database** panel (`View → Tool Windows → Database`)
2. Click **+** → **Data Source** → **PostgreSQL**
3. Fill in:
   - Host: `localhost`
   - Port: `5432`
   - Database: `healthdb`
   - User: `postgres`
   - Password: `postgres`
4. Click **Test Connection** → should show green ✓
5. Click **OK**
6. In the Database panel, right-click your new data source → **New** → **Query Console**
7. Open `src/main/resources/schema.sql`, copy all contents, paste into the console
8. Click **Execute** ▶ (or `Ctrl+Enter` / `Cmd+Enter`)

You should see the `products` and `coupons` tables created with 10 products and 6 coupons inserted.

---

### 3. Set environment variables in IntelliJ run configuration

1. In the top toolbar, click **Edit Configurations** (or `Run → Edit Configurations`)
2. Click **+** → **Spring Boot**
3. Set:
   - **Name:** `HealthRecommenderApplication`
   - **Main class:** `com.healthrec.HealthRecommenderApplication`
   - **JDK:** Java 21
4. Click **Modify options** → enable **Environment variables**
5. Add the following:

```
OPENAI_API_KEY=sk-...
DB_USER=postgres
DB_PASS=postgres
REDIS_URI=redis://localhost:6379
```

6. Click **OK**

---

### 4. Run the application

Click the green **Run ▶** button or press `Shift+F10`.

Application starts on **http://localhost:8080**

Watch the **Run** console — you should see:
```
Started HealthRecommenderApplication in X.XXX seconds
```

## API Endpoints

| Method | Endpoint | Description |
|---|---|---|
| GET | `/api/recommendations?query=...` | Get product recommendations |
| GET | `/api/cache/stats` | View accumulated token economics stats |
| DELETE | `/api/cache/stats` | Reset stats counters |


## Try It Out
### Check token economics stats
curl "http://localhost:8080/api/cache/stats"

### Reset stats between test runs
curl -X DELETE "http://localhost:8080/api/cache/stats"

### Cache MISS — first query
```bash
curl "http://localhost:8080/api/recommendations?query=products+with+high+fiber+and+high+nutrition"
```

Response includes `"fromCache": false`

### Cache HIT — semantically similar query
```bash
curl "http://localhost:8080/api/recommendations?query=healthy+snacks+rich+in+fibre"
```

Response includes `"fromCache": true` and `"cacheScore": 0.93`

### Different intent — new cache MISS
```bash
curl "http://localhost:8080/api/recommendations?query=high+protein+low+sugar+bars"
```

---

## Configuration

Key properties in `application.yml`:

| Property | Default | Description |
|---|---|---|
| `semantic.cache.similarity-threshold` | `0.92` | Cosine similarity threshold for a cache hit |
| `semantic.cache.ttl-hours` | `24` | Cache entry TTL in hours |
| `spring.ai.openai.embedding.options.model` | `text-embedding-3-small` | Embedding model |
| `spring.ai.openai.chat.options.model` | `gpt-4o-mini` | Chat model for intent + summary |

### Tuning the similarity threshold

| Threshold | Behaviour |
|---|---|
| `0.99` | Near exact match only — high precision, low hit rate |
| `0.92` | Recommended for nutritional domain — good balance |
| `0.85` | Broad matching — risk of returning wrong products |
| `< 0.80` | Too loose — avoid for product recommendations |

---

## Project Structure

```
src/main/kotlin/com/healthrec/
├── HealthRecommenderApplication.kt   # Entry point
├── cache/
│   └── SemanticCacheService.kt       # Redis VSS cache layer
├── config/
│   └── AppConfig.kt                  # Spring AI + Jackson config
├── controller/
│   └── RecommendationController.kt   # REST endpoint
├── model/
│   └── Models.kt                     # JPA entities + DTOs
├── repository/
│   └── Repositories.kt               # JPA repositories
└── service/
└── service/
    ├── IntentExtractorService.kt      # LLM → NutritionalIntent
    ├── ProductRulesEngine.kt          # Intent → Postgres query
    ├── RecommendationService.kt       # Orchestration
    └── TokenBudgetTracker.kt          # Token usage accumulator 

---

## Token Cost Impact

With semantic caching enabled, repeated or paraphrased queries avoid:
- The embedding generation cost (handled by Redis VSS)
- The intent extraction LLM call
- The summary generation LLM call

Only the first query in each semantic cluster incurs full token cost.

---

## Tech Stack

| Component | Technology |
|---|---|
| Framework | Spring Boot 3.3 + Spring AI 1.0 |
| Language | Kotlin 1.9 / JVM 21 |
| Vector Cache | Redis Stack (VSS) |
| Database | PostgreSQL 16 |
| Embeddings | OpenAI text-embedding-3-small |
| LLM | OpenAI gpt-4o-mini |
