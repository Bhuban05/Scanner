# Algorithm-Based Network and Vulnerability Scanner

BCA 6th semester project. The app discovers network assets with Nmap, finds web vulnerabilities with
OWASP ZAP, matches service versions against NIST NVD, then analyses the results with five classical
algorithms: BFS, DFS, Max Heap, Weighted Risk Scoring, and TF-IDF with Cosine Similarity.
It uses no AI or ML, and no Dijkstra.

> Only scan systems you own or are explicitly authorised to test.

## Architecture

```
React (Vite, Tailwind, Recharts)  ──/api (Vite proxy)──►  Spring Boot 3.5 / Java 21
                                                          ├─ security   JWT access token + rotating refresh token, BCrypt, RBAC, rate limit, audit log
                                                          ├─ controller / service / repository (Spring Data JPA)
                                                          ├─ scanner/{nmap,zap}, integration/nvd       (Phases 3–5)
                                                          ├─ normalizer → Finding                      (Phase 5)
                                                          └─ algorithm/{bfs,dfs,heap,risk,similarity}  (Phases 6–8)
                                                                      │
                                                               PostgreSQL 16 (Flyway migrations)
```

Each algorithm lives in its own Java class with unit tests. The frontend only displays what
the backend computes.

## Running locally

Requirements: Java 21, Node 20+, Docker.

```bash
docker compose up -d                 # PostgreSQL on 127.0.0.1:5433
cd backend && ./mvnw spring-boot:run # API on http://localhost:8090 (Flyway migrates on start)
cd frontend && npm install && npm run dev   # UI on http://localhost:5173
```

The first account you register becomes **ADMIN**. Every later account is an **ANALYST**, and an
admin can change roles under Settings.

Backend configuration is read from environment variables, with defaults in `application.yml`:
`DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET` (Base64, at least 256 bits; **change it outside local dev**),
`SERVER_PORT` (default 8090, because 8080 is often used by proxy tools), `CORS_ORIGINS`.

Tests: `cd backend && ./mvnw test`. They use H2 in PostgreSQL mode.

## API (Phase 1)

| Method | Path | Access |
|---|---|---|
| POST | /api/auth/register, /login, /refresh, /logout | public (rate limited) |
| GET/PUT | /api/users/me | authenticated |
| POST | /api/users/me/password | authenticated |
| GET | /api/users · PATCH /api/users/{id} | ADMIN |
| GET | /api/dashboard/overview, /severity, /risk-distribution, /scan-activity?days=, /top-assets, /recent-findings, /highest-risk | authenticated |

Errors are JSON: `{timestamp, status, error, message, path, fieldErrors?}`.

## Development phases

| # | Phase | Status |
|---|---|---|
| 1 | Project setup, database, authentication, dashboard | **Done** |
| 2 | Target management, scope and authorisation validation (IP/CIDR/domain, SSRF and DNS-rebinding checks) | Next |
| 3 | Nmap integration (ProcessBuilder, validated args, secure XML parsing), scan lifecycle | |
| 4 | OWASP ZAP integration (spider, passive scan; active scan only with explicit confirmation) | |
| 5 | NVD/CVE integration and finding normalisation | |
| 6 | BFS and DFS over the network graph, topology page | |
| 7 | Weighted Risk Scoring (configurable weights) and custom Max Heap priority queue | |
| 8 | TF-IDF and Cosine Similarity for duplicate findings | |
| 9 | Algorithm Analysis dashboard | |
| 10 | PDF reports, test hardening, documentation | |

## Database (current migrations)

- `V1` users, refresh_tokens (stored as SHA-256 hashes only), audit_logs
- `V2` targets, target_scopes, scans, scan_events, assets, ports, findings. In `findings`, the
  scanner-evidence columns are kept separate from the calculated risk columns.
- `V3` drops the audit-log foreign key so audit entries outlive users and failed actions are still recorded
