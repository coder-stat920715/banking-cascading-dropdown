# ⚙️ Backend Microservices Architecture & Documentation — Banking Cascading Dropdown

> **Repository Path:** [`https://github.com/coder-stat920715/banking-cascading-dropdown/tree/master/backend`](https://github.com/coder-stat920715/banking-cascading-dropdown/tree/master/backend)

---

## 📑 Table of Contents
1. [Backend Overview](#-backend-overview)
2. [Architecture & Monitoring Screenshots](#-architecture--monitoring-screenshots)
3. [High-Level Design (HLD) & Low-Level Design (LLD) - The C4 Model](#-high-level-design-hld--low-level-design-lld---the-c4-model)
   - [Level 1: System Context Diagram (HLD)](#level-1-system-context-diagram-hld)
   - [Level 2: Container Diagram (HLD)](#level-2-container-diagram-hld)
   - [Level 3: Component Diagram (LLD)](#level-3-component-diagram-lld)
   - [Level 4: Code / Class Diagram (LLD)](#level-4-code--class-diagram-lld)
4. [Microservices Deep Dive (6 Core Parameters)](#-microservices-deep-dive-6-core-parameters)
   - [1. API Gateway Service (Spring Cloud Gateway)](#1-api-gateway-service-spring-cloud-gateway)
   - [2. Service Discovery & Config Server (Eureka / Spring Cloud Config)](#2-service-discovery--config-server-eureka--spring-cloud-config)
   - [3. Hierarchy & Reference Data Service](#3-hierarchy--reference-data-service)
   - [4. Account & Portfolio Service](#4-account--portfolio-service)
   - [5. Distributed Cache Layer (Redis Cluster)](#5-distributed-cache-layer-redis-cluster)
5. [End-to-End Backend Request Workflow & API Contracts](#-end-to-end-backend-request-workflow--api-contracts)
   - [Step-by-Step Request Processing Lifecycle](#step-by-step-request-processing-lifecycle)
   - [REST API Endpoint Specifications](#rest-api-endpoint-specifications)
6. [Java & Microservices Design Patterns](#-java--microservices-design-patterns)
7. [Directory Structure & Setup](#-directory-structure--setup)

---

## 🎯 Backend Overview

The **Backend System** is a cloud-native, distributed microservices ecosystem built with **Java 17+ and Spring Boot 3**. It serves hierarchical banking reference data (**Regions $\rightarrow$ Branches $\rightarrow$ Account Categories**) and customer account portfolios to the React.js frontend with sub-50ms latency, strict security isolation, and fault tolerance.

### Key Architectural Highlights
* **Cache-Aside Read Optimization:** High-read reference hierarchies (Regions, Branches) are served from **Redis**, eliminating repetitive database scans during cascading dropdown bursts.
* **N+1 Query Elimination:** Uses JPA `@EntityGraph` and flat DTO projections (`DropdownOptionDTO`) so database queries execute in a single indexed `SELECT` statement.
* **Fault Tolerance & Resilience:** Protected by **Resilience4j** Circuit Breakers, Rate Limiters, and Bulkheads to prevent downstream database slowdowns from cascading across services.

---

## 📸 Architecture & Monitoring Screenshots

> *Ensure your screenshot assets are placed inside `backend/images/` so GitHub renders them automatically.*

| System View | Visual Preview | Operational Significance |
| :--- | :--- | :--- |
| **1. Eureka Service Registry Dashboard** | ![Eureka Registry](./images/01-eureka-registry.png) | Displays active microservice instances (`API-GATEWAY`, `HIERARCHY-SERVICE`, `ACCOUNT-SERVICE`) with `UP` health status. |
| **2. Swagger / OpenAPI Specification** | ![Swagger UI](./images/02-swagger-endpoints.png) | Interactive REST API documentation detailing cascading endpoints, JWT security schemes, and `DropdownOptionDTO` schemas. |
| **3. Redis Cache Hit/Miss Metrics** | ![Redis Metrics](./images/03-redis-cache-metrics.png) | Actuator & Grafana metrics showing $>92\%$ cache hit ratio on `/regions` and `/branches` endpoints. |
| **4. Distributed Tracing (Zipkin / Sleuth)** | ![Distributed Trace](./images/04-distributed-tracing.png) | End-to-end latency breakdown across API Gateway $\rightarrow$ Hierarchy Service $\rightarrow$ Redis/PostgreSQL via `X-Correlation-ID`. |

---

## 🏗️ High-Level Design (HLD) & Low-Level Design (LLD) - The C4 Model

### Level 1: System Context Diagram (HLD)
*Illustrates how the Backend Microservices Platform interacts with the React Frontend, Core Banking Systems, and Identity Providers.*

```mermaid
graph TD
    Frontend[<b>React.js Frontend SPA</b><br/>Browser Client]
    Backend[<b>Banking Cascading Dropdown Backend</b><br/>Spring Boot Microservices Cluster]
    CoreBanking[<b>Core Banking System - CBS</b><br/>Mainframe / Finacle Batch & CDC]
    IDP[<b>Identity Provider - IdP</b><br/>Keycloak / Okta OAuth2]

    Frontend -->|HTTPS REST Calls + JWT| Backend
    Backend -->|Validates JWT Signatures via JWKS| IDP
    CoreBanking -->|Syncs Master Branch & Account Updates| Backend
```

### Level 2: Container Diagram (HLD)
*Zooms into the backend cluster showing individual Spring Boot services, databases, and caching infrastructure.*

```mermaid
graph TB
    Frontend[<b>React.js SPA</b>]

    subgraph Backend_Cluster [Spring Boot Microservices Infrastructure]
        Gateway[<b>API Gateway Service</b><br/>Port: 8080 | Spring Cloud Gateway]
        Discovery[<b>Service Registry</b><br/>Port: 8761 | Netflix Eureka]
        HierarchySvc[<b>Hierarchy Reference Service</b><br/>Port: 8081 | Spring Boot 3]
        AccountSvc[<b>Account Portfolio Service</b><br/>Port: 8082 | Spring Boot 3]
    end

    subgraph Data_Infrastructure [Data & Caching Layer]
        Redis[(<b>Redis Cluster</b><br/>Port: 6379 | L2 Distributed Cache)]
        HierarchyDB[(<b>PostgreSQL: Hierarchy DB</b><br/>Port: 5432 | Master Reference Tables)]
        AccountDB[(<b>PostgreSQL: Account DB</b><br/>Port: 5433 | Customer Accounts)]
    end

    Frontend -->|HTTPS| Gateway
    Gateway -->|lb://HIERARCHY-SERVICE| HierarchySvc
    Gateway -->|lb://ACCOUNT-SERVICE| AccountSvc
    Gateway -.->|Service Discovery| Discovery
    HierarchySvc -.->|Heartbeat| Discovery
    AccountSvc -.->|Heartbeat| Discovery

    HierarchySvc -->|Cache-Aside| Redis
    HierarchySvc -->|JDBC / HikariCP| HierarchyDB
    AccountSvc -->|Cache-Aside| Redis
    AccountSvc -->|JDBC / HikariCP| AccountDB
```

### Level 3: Component Diagram (LLD)
*Details the layered architecture inside `Hierarchy Reference Service` and `Account Portfolio Service`.*

```mermaid
graph LR
    Ingress[Gateway Request] --> SecurityFilter[<b>JwtAuthFilter</b><br/>Spring Security Resource Server]
    SecurityFilter --> Controller[<b>HierarchyController</b><br/>@RestController & @Validated]
    Controller --> Service[<b>HierarchyServiceImpl</b><br/>Business Logic & Orchestration]
    Service --> Resilience[<b>Resilience4j Aspect</b><br/>@CircuitBreaker & @Retry]
    Resilience --> Cache[<b>Spring Cache / RedisTemplate</b><br/>Cache-Aside Lookup]
    Cache -->|Cache Miss| Repo[<b>HierarchyRepository</b><br/>Spring Data JPA Projections]
    Repo --> DB[(PostgreSQL)]
    Service --> Mapper[<b>DropdownOptionMapper</b><br/>MapStruct Entity-to-DTO]
```

### Level 4: Code / Class Diagram (LLD)
*Illustrates JPA entities, foreign key indexes, repository projections, and standardized DTO contracts.*

```mermaid
classDiagram
    class Region {
        +Long id
        +String regionCode
        +String regionName
        +Boolean isActive
    }
    class BankBranch {
        +Long id
        +String branchCode
        +String branchName
        +String ifscSwiftCode
        +Long regionId
    }
    class AccountCategory {
        +Long id
        +String categoryCode
        +String categoryName
        +Long branchId
    }
    class CustomerAccount {
        +Long id
        +String accountNumber
        +String customerId
        +Long branchId
        +Long categoryId
        +BigDecimal balance
        +String currency
    }
    class DropdownOptionDTO {
        +String value
        +String label
        +Boolean disabled
        +Map~String, Object~ metadata
    }

    Region "1" --> "*" BankBranch : parent_region_id (Indexed)
    BankBranch "1" --> "*" AccountCategory : parent_branch_id (Indexed)
    BankBranch "1" --> "*" CustomerAccount : branch_id (Indexed)
    AccountCategory "1" --> "*" CustomerAccount : category_id (Indexed)
    Region ..> DropdownOptionDTO : projects to
    BankBranch ..> DropdownOptionDTO : projects to
    AccountCategory ..> DropdownOptionDTO : projects to
    CustomerAccount ..> DropdownOptionDTO : projects to
```

---

## ⚙️ Microservices Deep Dive (6 Core Parameters)

### 1. API Gateway Service (Spring Cloud Gateway)

| Parameter | Detailed Specification |
| :--- | :--- |
| **1. Primary Purpose & Key Responsibilities** | Acts as the single ingress edge router for all frontend requests. Handles JWT signature verification, Redis-backed token-bucket rate limiting, CORS preflight policy enforcement, request routing (`lb://`), and `X-Correlation-ID` injection. |
| **2. Measuring Success (KPIs)** | • **Routing Overhead (p99):** $< 10\text{ ms}$.<br>• **Gateway Availability:** $99.99\%$ uptime.<br>• **Unauthorized Request Rejection:** $100\%$ of tampered/expired tokens blocked at edge. |
| **3. Data Flow, Response Times & Failure Impact** | **Flow:** React HTTP Request $\rightarrow$ CORS Filter $\rightarrow$ JWT Validator $\rightarrow$ Rate Limiter $\rightarrow$ Load-Balanced Downstream Route.<br>**Response Time:** $3\text{–}8\text{ ms}$ internal processing.<br>**Failure Impact:** Critical single entry point; deployed across multiple Availability Zones behind an AWS ALB/Nginx load balancer. If a downstream service fails, Gateway returns a clean JSON fallback response. |
| **4. Technologies, Advantages & Limitations** | **Tech:** Spring Cloud Gateway (Project Reactor / Netty), Spring Security OAuth2 Resource Server, Redis RateLimiter.<br>**Advantages:** Non-blocking reactive event loop handles thousands of concurrent connections with minimal threads.<br>**Limitations:** Requires reactive (non-blocking) programming for any custom gateway filters; blocking JDBC calls are strictly prohibited here. |
| **5. Scalability & Performance Targets** | Horizontally stateless; scales automatically at $> 65\%$ CPU. Handles $10,000+\text{ RPS}$ per node using Netty event-loop workers. |
| **6. Security, Reliability & Compliance** | Enforces TLS 1.3 termination, validates `iss` and `aud` claims on JWTs, applies strict CORS origins, and blocks abusive cascading burst scripts via IP/User rate limiting ($100\text{ req/sec}$ burst capacity). |

### 2. Service Discovery & Config Server (Eureka / Spring Cloud Config)

| Parameter | Detailed Specification |
| :--- | :--- |
| **1. Primary Purpose & Key Responsibilities** | **Eureka** maintains a dynamic registry of healthy microservice instances and their network locations. **Config Server** centralizes externalized YAML properties (cache TTLs, Resilience4j thresholds, DB pool sizes) across environments. |
| **2. Measuring Success (KPIs)** | • **Instance Registration / Eviction Latency:** $< 15\text{ seconds}$.<br>• **Configuration Drift:** $0\%$ across dev/staging/prod clusters.<br>• **Registry Lookup Latency:** $< 1\text{ ms}$ (cached locally on Gateway). |
| **3. Data Flow, Response Times & Failure Impact** | **Flow:** Microservices register on startup and send heartbeats every $10\text{s}$; Gateway fetches registry delta every $15\text{s}$.<br>**Response Time:** $< 2\text{ ms}$ heartbeat acknowledgment.<br>**Failure Impact:** If Eureka goes down temporarily, API Gateway continues routing traffic seamlessly using its local cached registry (`eureka.client.fetch-registry`). |
| **4. Technologies, Advantages & Limitations** | **Tech:** Netflix Eureka Server, Spring Cloud Config, Git-backed YAML.<br>**Advantages:** Enables zero-downtime rolling deployments and dynamic autoscaling without hardcoded IP addresses.<br>**Limitations:** Eventual consistency model means a newly terminated pod may receive traffic for a few seconds until heartbeat eviction completes. |
| **5. Scalability & Performance Targets** | Deployed as a 2-node peer-aware Eureka cluster for High Availability; handles $500+$ microservice heartbeats per minute effortlessly. |
| **6. Security, Reliability & Compliance** | Secured via HTTP Basic Auth / mTLS between internal nodes; sensitive database and Redis credentials are encrypted at rest using Spring Cloud Config symmetric/asymmetric cipher keys. |

### 3. Hierarchy & Reference Data Service (`hierarchy-service`)

| Parameter | Detailed Specification |
| :--- | :--- |
| **1. Primary Purpose & Key Responsibilities** | Owns and serves the read-heavy organizational reference hierarchy: **Regions $\rightarrow$ Bank Branches $\rightarrow$ Account Categories**. Transforms normalized relational entities into lightweight `DropdownOptionDTO` payloads. |
| **2. Measuring Success (KPIs)** | • **API Latency (p95):** $< 25\text{ ms}$ (Cache Hit), $< 90\text{ ms}$ (Cache Miss).<br>• **Redis Cache Hit Ratio:** $> 92\%$.<br>• **Database CPU Utilization:** $< 30\%$ during peak banking hours. |
| **3. Data Flow, Response Times & Failure Impact** | **Flow:** Controller $\rightarrow$ `@Cacheable` Redis check $\rightarrow$ (on miss) indexed JPA query on `HierarchyDB` $\rightarrow$ MapStruct DTO mapping $\rightarrow$ populate Redis.<br>**Response Time:** $10\text{–}20\text{ ms}$ average.<br>**Failure Impact:** Protected by Resilience4j `@CircuitBreaker`; if `HierarchyDB` experiences high latency, serves stale cached data or returns a graceful degraded fallback response. |
| **4. Technologies, Advantages & Limitations** | **Tech:** Java 17, Spring Boot 3, Spring Data JPA, PostgreSQL, MapStruct, Resilience4j.<br>**Advantages:** Database-per-service isolation ensures heavy reference reads never lock transactional account tables.<br>**Limitations:** Reference updates (e.g., opening a new bank branch) require explicit Redis cache eviction (`@CacheEvict`) to prevent stale reads. |
| **5. Scalability & Performance Targets** | Stateless pods auto-scale from 2 to 10 replicas based on HTTP request latency; HikariCP connection pool tuned to 20 connections per pod with composite B-Tree indexes on `(region_id, is_active)` and `(branch_id, is_active)`. |
| **6. Security, Reliability & Compliance** | Read-only database user credentials for query endpoints; inputs validated via Jakarta Bean Validation (`@Pattern`, `@NotBlank`) to prevent SQL injection; full audit logging on admin write endpoints. |

### 4. Account & Portfolio Service (`account-service`)

| Parameter | Detailed Specification |
| :--- | :--- |
| **1. Primary Purpose & Key Responsibilities** | Serves user-specific financial accounts filtered by the selected `branchId`, `categoryId`, and authenticated `customerId` extracted from the JWT security context. Provides real-time account summary metadata for the final dropdown selection. |
| **2. Measuring Success (KPIs)** | • **API Latency (p95):** $< 60\text{ ms}$.<br>• **Authorization Accuracy:** $100\%$ strict tenant/customer data isolation.<br>• **Error Rate:** $< 0.05\%$. |
| **3. Data Flow, Response Times & Failure Impact** | **Flow:** Extracts `customerId` from `SecurityContextHolder` $\rightarrow$ queries `AccountDB` filtered by `(customerId, branchId, categoryId)` $\rightarrow$ masks account numbers $\rightarrow$ returns `DropdownOptionDTO`.<br>**Response Time:** $35\text{–}60\text{ ms}$.<br>**Failure Impact:** If `AccountDB` is unreachable, circuit breaker opens within 5 failed calls and returns HTTP `503` with `Retry-After` headers. |
| **4. Technologies, Advantages & Limitations** | **Tech:** Java 17, Spring Boot 3, Spring Security, Spring Data JPA, PostgreSQL.<br>**Advantages:** Enforces row-level customer ownership at the service layer, preventing IDOR (Insecure Direct Object Reference) vulnerabilities.<br>**Limitations:** Lower cache TTL ($30\text{–}60\text{s}$) than reference data because account statuses and balances change frequently. |
| **5. Scalability & Performance Targets** | Supports $3,000+\text{ RPS}$; database partitioned by `customer_id` hash for rapid index lookups across millions of retail/corporate accounts. |
| **6. Security, Reliability & Compliance** | **PCI-DSS & GDPR Compliant:** Masks account numbers (`XXXX-XXXX-8910`) in dropdown list endpoints; never logs PII or balances in application logs; enforces Spring Security `@PreAuthorize` checks. |

### 5. Distributed Cache Layer (Redis Cluster)

| Parameter | Detailed Specification |
| :--- | :--- |
| **1. Primary Purpose & Key Responsibilities** | Acts as the shared Level-2 (L2) in-memory cache for cascading dropdown hierarchies (`regions`, `branches:{regionId}`, `categories:{branchId}`) and API Gateway rate-limiting counters. |
| **2. Measuring Success (KPIs)** | • **Cache Lookup Latency (p99):** $< 2\text{ ms}$.<br>• **Cache Hit Ratio:** $> 90\%$ for reference hierarchy keys.<br>• **Eviction / Memory Fragmentation Ratio:** $< 1.2$. |
| **3. Data Flow, Response Times & Failure Impact** | **Flow:** Microservice checks Redis via Lettuce non-blocking client using serialized JSON keys $\rightarrow$ returns cached `List<DropdownOptionDTO>` or falls through to PostgreSQL.<br>**Response Time:** $0.8\text{–}2.0\text{ ms}$.<br>**Failure Impact:** Non-fatal; if Redis goes offline, microservices gracefully bypass cache (`CacheErrorHandler`) and query PostgreSQL directly without throwing HTTP 500 errors. |
| **4. Technologies, Advantages & Limitations** | **Tech:** Redis 7 (Master-Replica with Sentinel), Spring Data Redis, Lettuce.<br>**Advantages:** Sub-millisecond reads absorb $90\%+$ of cascading dropdown traffic spikes.<br>**Limitations:** Requires careful TTL jittering (`TTL + random(0..60s)`) to prevent cache stampedes when keys expire simultaneously. |
| **5. Scalability & Performance Targets** | Configured with `allkeys-lru` eviction policy; sustains $50,000+\text{ OPS}$ with $< 2\text{ GB}$ RAM footprint for global banking branch hierarchies. |
| **6. Security, Reliability & Compliance** | Protected via Redis ACLs, `AUTH` password enforcement, TLS encryption in transit, and private VPC subnet isolation (no public internet exposure). |

---

## 🔄 End-to-End Backend Request Workflow & API Contracts

### Step-by-Step Request Processing Lifecycle

1. **Ingress & Security Edge (`API Gateway`):**
   - React frontend sends `GET /api/v1/hierarchy/regions/IN/branches` with `Authorization: Bearer <JWT>` and `X-Correlation-ID: 9f8e7d6c`.
   - Gateway validates the JWT signature against the IdP's public JWKS keys, checks Redis rate limits, and routes the request to a healthy `HIERARCHY-SERVICE` pod via Eureka.
2. **Controller & Input Validation (`HierarchyController`):**
   - Validates path variable `regionId` (`@Pattern(regexp = "^[A-Z]{2,3}$")`).
   - Passes execution to `HierarchyService.getBranchesByRegion("IN")`.
3. **Cache-Aside Execution (`HierarchyServiceImpl` + `Redis`):**
   - Spring Cache checks Redis key `hierarchy::branches::IN`.
   - **Cache Hit:** Deserializes JSON list of `DropdownOptionDTO` and returns in $\sim 12\text{ ms}$.
   - **Cache Miss:** Executes indexed SQL query:
     ```sql
     SELECT id, branch_code, branch_name, ifsc_swift_code 
     FROM bank_branches 
     WHERE region_code = 'IN' AND is_active = true 
     ORDER BY branch_name ASC;
     ```
4. **DTO Projection & Response Serialization:**
   - MapStruct maps each `BankBranch` record into a lightweight `DropdownOptionDTO`:
     ```json
     [
       {
         "value": "BR-HYD-001",
         "label": "Hyderabad Financial District Branch (IFSC: BANK0001024)",
         "disabled": false,
         "metadata": {
           "swiftCode": "BANKINBBHYD",
           "city": "Hyderabad"
         }
       }
     ]
     ```
5. **Account Filtering (`AccountController`):**
   - On the final dropdown tier, `AccountService` extracts `customerId` from the JWT `sub` claim (ignoring any client-supplied user IDs to prevent spoofing) and returns only accounts owned by that authenticated user within the chosen branch and category.

### REST API Endpoint Specifications

| Service | Method & Endpoint | Description & Use Case | Cache TTL |
| :--- | :--- | :--- | :--- |
| **Hierarchy Service** | `GET /api/v1/hierarchy/regions` | Fetches active regions/countries for Dropdown Level 1. | `24 Hours` |
| **Hierarchy Service** | `GET /api/v1/hierarchy/regions/{regionId}/branches` | Fetches active branches within a region for Dropdown Level 2. | `6 Hours` |
| **Hierarchy Service** | `GET /api/v1/hierarchy/branches/{branchId}/categories` | Fetches supported account types (Savings, Corporate, Loan) for Level 3. | `6 Hours` |
| **Account Service** | `GET /api/v1/accounts?branchId={id}&categoryId={id}` | Fetches masked user accounts matching branch & category for Level 4. | `60 Seconds` |
| **Account Service** | `GET /api/v1/accounts/{accountId}/summary` | Fetches live balance & currency details upon final dropdown selection. | `No Cache` |
| **Admin / Sync** | `POST /api/v1/hierarchy/cache/evict` | Evicts Redis hierarchy keys when Core Banking adds/updates branches. | `N/A` |

---

## 🧩 Java & Microservices Design Patterns

### Java & Spring Boot Design Patterns
1. **DTO (Data Transfer Object) & Projection Pattern:** Decouples internal JPA database entities from external REST JSON contracts (`DropdownOptionDTO`), preventing `LazyInitializationException` and recursive JSON serialization loops.
2. **Builder & Factory Pattern:** Used in `DropdownOptionDTO.builder()` and standardized `ApiErrorResponse` construction across global `@RestControllerAdvice` exception handlers.
3. **Proxy / Aspect-Oriented Pattern (AOP):** Powers Spring's `@Cacheable`, `@Transactional(readOnly = true)`, and Resilience4j's `@CircuitBreaker` annotations cleanly outside core business logic.
4. **Template Method Pattern:** Leveraged via Spring's `JdbcTemplate` / `RestTemplate` / `RedisTemplate` abstractions for consistent resource acquisition and exception translation.

### Microservices Design Patterns
1. **API Gateway Pattern:** Single entry point handling cross-cutting concerns (JWT auth, rate limiting, CORS, routing) so individual microservices remain lean.
2. **Database-per-Service Pattern:** `HierarchyDB` and `AccountDB` are isolated schemas/instances, allowing independent scaling and preventing lock contention.
3. **Cache-Aside (Lazy Loading) Pattern:** Application code checks Redis first, queries PostgreSQL on miss, and populates Redis asynchronously with jittered TTLs.
4. **Circuit Breaker & Graceful Degradation Pattern:** Resilience4j monitors downstream DB/service health and trips open on failure thresholds, preventing thread-pool exhaustion.
5. **Service Discovery (Client-Side Load Balancing) Pattern:** Eureka + Spring Cloud LoadBalancer dynamically resolves service instances without static host configurations.
6. **Distributed Tracing (Correlation ID) Pattern:** Propagates `X-Correlation-ID` across Gateway, Hierarchy Service, Account Service, and logs for unified observability.

---

## 📁 Directory Structure & Setup

```text
backend/
├── images/                             # Architecture & Monitoring Screenshots
│   ├── 01-eureka-registry.png
│   ├── 02-swagger-endpoints.png
│   ├── 03-redis-cache-metrics.png
│   └── 04-distributed-tracing.png
├── api-gateway/                        # Spring Cloud Gateway (:8080)
├── discovery-server/                   # Netflix Eureka Registry (:8761)
├── hierarchy-service/                  # Regions, Branches & Categories (:8081)
│   └── src/main/java/com/banking/hierarchy/
│       ├── controller/HierarchyController.java
│       ├── service/HierarchyServiceImpl.java
│       ├── repository/HierarchyRepository.java
│       ├── entity/
│       └── dto/DropdownOptionDTO.java
├── account-service/                    # Customer Accounts & Summaries (:8082)
│   └── src/main/java/com/banking/account/
│       ├── controller/AccountController.java
│       ├── service/AccountServiceImpl.java
│       ├── repository/AccountRepository.java
│       └── dto/
├── docker-compose.yml                  # PostgreSQL + Redis + Zipkin local stack
└── README.md
```

### Quick Start
```bash
cd backend
# 1. Start PostgreSQL & Redis containers
docker-compose up -d

# 2. Build and run services (Discovery -> Gateway -> Hierarchy -> Account)
mvn clean install -DskipTests
```