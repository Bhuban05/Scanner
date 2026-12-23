# Backend architecture and SOLID principles

## Folder structure

```
com.example.Scanner
├── ScannerApplication.java
├── algorithm/                  the 5 algorithms: plain Java, no Spring or database code
│   ├── graph/                  NetworkGraph (adjacency list), Edge
│   ├── bfs/                    BFSNetworkTraversal, BFSResult
│   ├── dfs/                    DFSNetworkTraversal (+ connected components), DFSResult
│   ├── heap/                   MaxHeap, VulnerabilityPriorityQueue, PriorityItem, HeapStep
│   ├── risk/                   RiskScoringService, RiskScoringConfig, RiskInput, ExposureRule
│   └── similarity/             TextPreprocessor, TfidfVectorizer, CosineSimilarityService, FindingSimilarityService
├── config/                     Spring wiring only, one concern per class
│   ├── SecurityConfig          URL rules and filter order
│   ├── PasswordConfig          BCrypt encoder + login AuthenticationManager
│   ├── CorsConfig              allowed browser origins
│   ├── JwtKeyConfig            loads RSA keys, builds RS256 encoder/decoder
│   ├── SchedulingConfig
│   └── properties/             typed settings: JwtProperties, CorsProperties, RateLimitProperties
├── controller/                 HTTP only: validate input, call a service, return a DTO
│   ├── AuthController          /api/auth/**
│   ├── UserController          /api/users/me (own account)
│   ├── AdminUserController     /api/users, /api/users/{id} (ADMIN)
│   ├── DashboardController     /api/dashboard/**
│   └── HealthController
├── dto/{auth,user,dashboard}/  request/response records, no logic
├── entity/                     JPA entities
│   └── enums/                  Role, Severity, ScanStatus, AuditAction, ...
├── exception/                  ApiException + NotFound/Conflict/BadRequest/Unauthorized, GlobalExceptionHandler
├── mapper/                     entity → DTO conversion (UserMapper, FindingMapper)
├── repository/                 Spring Data JPA interfaces
├── security/
│   ├── UserPrincipal, AppUserDetailsService, ClientIp
│   ├── jwt/                    AccessTokenIssuer, AccessTokenVerifier, RsaJwtTokenService, JwtAuthenticationFilter
│   ├── ratelimit/              RateLimiter, FixedWindowRateLimiter, AuthRateLimitFilter
│   └── handler/                ErrorResponseWriter, RestAuthenticationEntryPoint, RestAccessDeniedHandler
├── service/                    interfaces (what the app can do)
│   └── impl/                   implementations (how it does it)
└── validation/                 @StrongPassword + validator
```

Request flow: `Controller → Service interface → ServiceImpl → Repository → MySQL`,
with `Mapper` turning entities into DTOs on the way out.

## Where each principle is applied

### S: Single Responsibility
Each class has one reason to change.
- `SecurityConfig` holds URL rules only. Passwords, CORS and JWT keys each have their own config class.
- DTOs contain no mapping code. `UserMapper` and `FindingMapper` do the conversion.
- The old `UserService` did both self-service and admin work. It is now split into
  `UserService` (own profile and password) and `UserAdminService` (managing other accounts),
  each with its own controller.
- The password rule is defined once in `@StrongPassword`; before, the regex was copied into two DTOs.
- All JSON error output from security code goes through `ErrorResponseWriter`.

### O: Open/Closed
New behaviour is added by adding classes, not by editing existing ones.
- New error types extend `ApiException`. `GlobalExceptionHandler` already handles the base type, so it never changes.
- `RateLimiter` is an interface. A Redis-backed limiter could be added as a new class with no change to `AuthRateLimitFilter`.
- Scanners and algorithms in later phases follow the same pattern, for example a `ScannerEngine` interface with Nmap and ZAP implementations.

### L: Liskov Substitution
Any implementation can replace its interface without breaking callers.
- `RsaJwtTokenService` replaced the earlier HS256 version behind the same `AccessTokenIssuer`/`AccessTokenVerifier`
  contracts; `AuthServiceImpl` and `JwtAuthenticationFilter` did not change.
- Every `ApiException` subclass behaves the same way for the handler: a status code and a message.

### I: Interface Segregation
Clients depend only on the methods they use.
- Token handling is split into `AccessTokenIssuer` (used only by `AuthServiceImpl`) and
  `AccessTokenVerifier` (used only by `JwtAuthenticationFilter`), so the filter cannot issue tokens.
- `UserService` and `UserAdminService` are separate, so the self-service controller cannot call admin operations.

### D: Dependency Inversion
High-level code depends on abstractions; Spring injects the implementations through constructors.
- Controllers depend on service interfaces (`AuthService`), never on `*Impl` classes.
- `AuthServiceImpl` depends on `AccessTokenIssuer`, `RefreshTokenService` and `AuditService`, all interfaces.
- Filters receive their dependencies (`AccessTokenVerifier`, `RateLimiter`) through the constructor,
  which is also why they can be unit-tested without starting Spring.

## The five algorithms

The `algorithm/` classes take plain inputs and return plain results. Services in `service/impl`
load real data from MySQL, run them, and return DTOs; `AlgorithmConfig` registers them as beans.

| # | Algorithm | Class | Input (real data) | Time | Space | Endpoint |
|---|---|---|---|---|---|---|
| 1 | BFS | `BFSNetworkTraversal` | scan assets (nodes) + `asset_links` (edges) | O(V+E) | O(V) | `GET /api/algorithms/scans/{id}/bfs?start=` |
| 2 | DFS | `DFSNetworkTraversal` | same graph; also connected components | O(V+E) | O(V+E) | `GET /api/algorithms/scans/{id}/dfs?start=` |
| 3 | Max Heap | `MaxHeap`, `VulnerabilityPriorityQueue` | open findings' risk scores | build O(n), extract O(log n) | O(n) | `GET /api/algorithms/scans/{id}/priority` |
| 4 | Weighted risk | `RiskScoringService` | severity, CVSS, confidence, exposure, asset importance | O(1) per finding | O(1) | `GET` (preview) / `POST` (save) `/api/algorithms/scans/{id}/risk` |
| 5 | TF-IDF + cosine | `FindingSimilarityService` | finding titles + descriptions | O(T + n²k) | O(T + pairs) | `GET /api/algorithms/findings/similarity?scanId=&threshold=` |

Rules that keep results honest:
- **Graph edges** come only from `asset_links`: `DISCOVERED` (scanner evidence) or `MODELLED` (entered by an analyst
  via `POST /api/topology/scans/{id}/links`). Connections are never inferred.
- **Risk inputs** (0-100): severity CRITICAL 100 / HIGH 80 / MEDIUM 50 / LOW 20 / INFO 0; CVSS × 10;
  confidence CONFIRMED 100 / HIGH 80 / MEDIUM 60 / LOW 30; exposure public IP 100 / private 60 / loopback 20;
  asset importance as set on the asset. A missing input is **not guessed**: its weight is shared among the
  available factors, and the result says so. Weights are in `application.properties` (`app.risk.weights.*`)
  and must add up to 1.0.
- **CVSS ≠ risk score.** The scanner's CVSS stays in `cvss_score`; calculated values go to `*_input`,
  `risk_score` and `risk_category`.
- **Similarity never deletes.** Pairs are suggestions; analysts record `CONFIRMED_DUPLICATE` / `NOT_DUPLICATE`
  in `similarity_reviews` via `PUT /api/algorithms/findings/similarity/review`. Duplicate groups are the
  connected components (DFS) of the similarity graph.

## Tests

| Test | Type | Checks |
|---|---|---|
| `BFSNetworkTraversalTest`, `DFSNetworkTraversalTest` | unit | visit order, levels, tree edges, components, 50,000-node chain |
| `MaxHeapTest`, `VulnerabilityPriorityQueueTest` | unit | textbook BUILD-MAX-HEAP result, insert/extract/update, tie-breaking, 2,000 random values |
| `RiskScoringServiceTest`, `ExposureRuleTest` | unit | hand-calculated scores, missing-CVSS redistribution, category boundaries |
| `SimilarityAlgorithmsTest` | unit | tokenising, hand-calculated IDF and cosine (spec example = 0.5429) |
| `AlgorithmControllerIntegrationTest` | integration | all algorithm endpoints on a seeded scan |
| `RsaJwtTokenServiceTest` | unit | RS256 signing, rejects tampered tokens, wrong key, wrong issuer, mismatched key pair |
| `FixedWindowRateLimiterTest` | unit | limit per window, separate windows per client (fake clock) |
| `StrongPasswordValidatorTest` | unit | password rule |
| `AuthControllerIntegrationTest` | integration | register/login/refresh/logout, token reuse, roles, disabled accounts |
| `DashboardServiceIntegrationTest` | integration | dashboard figures from seeded data |
| `ScannerApplicationTests` | smoke | application context starts |

Run with `./mvnw test`. The tests use an in-memory H2 database, not MySQL.
