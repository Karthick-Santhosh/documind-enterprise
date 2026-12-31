# Architecture decisions
- **ACL before retrieval**: document role metadata filters chunks before vector ranking, so unauthorised content never enters the LLM context window. This is the core enterprise IAM/RAG control.
- **Grounded by default**: extractive answers quote retrieved sources with citations; Ollama generation is constrained to retrieved context.
- **Provider-agnostic AI**: embedding/LLM beans are interfaces in spirit - swap hashing embeddings + extractive answers for Ollama, Azure OpenAI or AWS Bedrock without touching API/security layers.
- **Audit everything**: ingestion, deletion and chat queries are audit-logged (admin-only endpoint).
- **Evaluation built in**: golden-question retrieval hit-rate endpoint guards against RAG regressions.
- Production path: PostgreSQL + pgvector, OIDC/SSO (Azure AD/Okta), Redis rate limiting, OpenTelemetry tracing, Kubernetes.
