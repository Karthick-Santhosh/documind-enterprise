# DocuMind Enterprise — IAM-Aware GenAI Knowledge Assistant

> An enterprise GenAI assistant that answers employee questions **only from documents they are authorised to see** — with citations, audit trails, prompt-injection guardrails and built-in RAG evaluation.

Built by **Karthick S** ([GitHub](https://github.com/Karthick-Santhosh) · [LinkedIn](https://www.linkedin.com/in/karthick-s-b6413a227/)) — Java Full Stack / GenAI engineer. This is a personal portfolio project demonstrating production patterns from enterprise Java, IAM and LLM integration work; it contains no employer code or data.

## The real-world problem

Companies want ChatGPT-style answers over internal policies, runbooks and wikis — but a naive RAG chatbot leaks: an employee can retrieve HR, finance or executive documents they should never see, answers hallucinate without sources, and nobody can audit what was asked or why an answer was given. DocuMind solves exactly that:

- **IAM-aware retrieval** — every document carries role ACLs (`ADMIN`, `MANAGER`, `EMPLOYEE`, `VIEWER`); chunks are filtered by the caller's JWT roles **before** vector ranking, so unauthorised content never enters the LLM context.
- **Grounded, cited answers** — responses quote retrieved sources with document citations and similarity scores; if nothing authorised matches, it says so instead of inventing an answer.
- **Security guardrails** — prompt-injection detection, secret redaction at ingestion, BCrypt passwords, stateless JWT (HS256), role-protected admin endpoints.
- **Audit & evaluation** — every ingestion, deletion and query is audit-logged; a golden-question evaluation endpoint measures retrieval hit-rate to catch RAG regressions.
- **Runs anywhere, upgrades cleanly** — zero-cost local defaults (deterministic embeddings + extractive answers), optional Ollama LLM generation, Docker Compose with pgvector profile for production.

## Architecture

```mermaid
flowchart LR
    U[Employee / Manager / Admin] -->|JWT| API[Spring Boot 3 REST API]
    API --> SEC[Spring Security<br/>RBAC + JWT filter]
    API --> ING[Ingestion<br/>chunking + redaction]
    API --> RAG[RAG Query Engine]
    ING --> EMB[Embedding Service<br/>local / Ollama / Bedrock-ready]
    EMB --> VS[(Vector Store<br/>in-memory → pgvector)]
    RAG -->|ACL filter BEFORE ranking| VS
    RAG --> GEN[Answer Generator<br/>extractive / Ollama LLM]
    RAG --> AUD[(Audit Log)]
    API --> EVAL[Evaluation<br/>golden-question hit-rate]
```

## Tech stack

Java 17 · Spring Boot 3.3 · Spring Security · JWT · REST APIs · RAG (chunking, embeddings, cosine vector search) · Ollama (optional LLM) · Docker / Docker Compose · PostgreSQL + pgvector (prod profile) · JUnit 5 · GitHub Actions CI · Actuator health/metrics

## Quick start

```bash
# Option 1 — Maven
mvn spring-boot:run

# Option 2 — Docker
docker compose up --build
```

Open http://localhost:8080 — demo logins (seeded sample HR/engineering documents included):

| Role | Email | Password |
|---|---|---|
| Admin | `admin@documind.local` | `Admin@123` |
| Employee | `employee@documind.local` | `Employee@123` |

Try asking as Employee: *"What is the remote work policy?"* (cited answer) vs *"executive compensation bands"* (correctly returns nothing — admin-only document).

### Optional: local LLM generation with Ollama

```bash
ollama pull llama3.1
LLM_PROVIDER=ollama mvn spring-boot:run
```

## API examples

```bash
# Login → JWT
curl -X POST localhost:8080/api/auth/login -H 'Content-Type: application/json' \
  -d '{"email":"employee@documind.local","password":"Employee@123"}'

# Ingest a document with role ACLs
curl -X POST localhost:8080/api/documents -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' \
  -d '{"title":"Travel Policy","content":"...","department":"HR","allowedRoles":["EMPLOYEE","MANAGER","ADMIN"]}'

# Ask a question (IAM-filtered RAG + citations)
curl -X POST localhost:8080/api/chat -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' \
  -d '{"question":"How many annual leave days do I get?","topK":5}'

# Admin: audit log and RAG evaluation
curl localhost:8080/api/audit -H "Authorization: Bearer $ADMIN_TOKEN"
curl -X POST localhost:8080/api/eval/run -H "Authorization: Bearer $ADMIN_TOKEN"
```

| Endpoint | Method | Access | Purpose |
|---|---|---|---|
| `/api/auth/register` · `/api/auth/login` | POST | Public | Register / JWT login |
| `/api/documents` | POST / GET | Authenticated | Ingest / list visible documents |
| `/api/documents/{id}` | DELETE | ADMIN | Delete document + chunks |
| `/api/chat` | POST | Authenticated | IAM-aware RAG answer with citations |
| `/api/audit` | GET | ADMIN | Audit trail |
| `/api/eval/run` | POST | ADMIN | Golden-question retrieval evaluation |
| `/actuator/health` | GET | Public | Health check |

## Security & IAM design

- **Least-privilege retrieval**: ACL check happens before ranking/generation — the LLM physically cannot see unauthorised chunks (covered by a unit test).
- **Prompt-injection guardrail** blocks instruction-override attempts; **secret redaction** strips keys/passwords from ingested text.
- Stateless JWT auth, BCrypt password hashing, role-gated admin APIs, secrets via environment variables (`JWT_SECRET`).

## Tests

```bash
mvn test
```

Covers ACL-before-retrieval, cited answers, prompt-injection blocking and chunk overlap. CI runs tests on every push (GitHub Actions).

## Roadmap

- [ ] PostgreSQL + pgvector persistence, OIDC/SSO (Azure AD / Okta)
- [ ] PDF/Word/Confluence connectors, hybrid BM25 + vector search, re-ranking
- [ ] Angular frontend, streaming answers (SSE), feedback loop for evaluation
- [ ] Rate limiting, OpenTelemetry tracing, Kubernetes manifests

## License

MIT © Karthick S
