# 💻 Frontend Architecture & Documentation — Banking Cascading Dropdown UI

> **Repository Path:** [`https://github.com/coder-stat920715/banking-cascading-dropdown/tree/master/frontend`](https://github.com/coder-stat920715/banking-cascading-dropdown/tree/master/frontend)

---

## 📑 Table of Contents
1. [Frontend Overview](#-frontend-overview)
2. [UI Screenshots & Visual Walkthrough](#-ui-screenshots--visual-walkthrough)
3. [High-Level Design (HLD) & Low-Level Design (LLD) - The C4 Model](#-high-level-design-hld--low-level-design-lld---the-c4-model)
   - [Level 1: System Context Diagram (HLD)](#level-1-system-context-diagram-hld)
   - [Level 2: Container Diagram (HLD)](#level-2-container-diagram-hld)
   - [Level 3: Component Diagram (LLD)](#level-3-component-diagram-lld)
   - [Level 4: Code / Module & Hook Diagram (LLD)](#level-4-code--module--hook-diagram-lld)
4. [Frontend Modules & Downstream Microservices (6 Core Parameters)](#-frontend-modules--downstream-microservices-6-core-parameters)
   - [1. UI Presentation & Cascading Selector Module](#1-ui-presentation--cascading-selector-module)
   - [2. State Management & Client Cache Module (React Query / Redux)](#2-state-management--client-cache-module-react-query--redux)
   - [3. HTTP Client & Resilience Interceptor Module (Axios)](#3-http-client--resilience-interceptor-module-axios)
   - [4. Downstream API Gateway & Backend Microservices Integration](#4-downstream-api-gateway--backend-microservices-integration)
5. [End-to-End Frontend Workflow & Backend Mapping](#-end-to-end-frontend-workflow--backend-mapping)
   - [Step-by-Step User & State Lifecycle](#step-by-step-user--state-lifecycle)
   - [Frontend-to-Backend Endpoint Matrix](#frontend-to-backend-endpoint-matrix)
6. [Directory Structure & Setup](#-directory-structure--setup)

---

## 🎯 Frontend Overview

The **Frontend Application** is a responsive, high-performance Single Page Application (SPA) built with **React.js**. It enables banking customers and relationship managers to traverse multi-level organizational hierarchies (**Region/Country $\rightarrow$ Bank Division $\rightarrow$ Branch $\rightarrow$ Account Type $\rightarrow$ Active Accounts**) without UI freezing, stale state bugs, or redundant network calls.

### Key Architectural Highlights
* **Zero Race-Condition Guarantee:** Uses native `AbortController` signals inside custom hooks to cancel in-flight HTTP requests when a user rapidly changes a parent dropdown.
* **Stale-While-Revalidate Caching:** Caches previously fetched child dropdown options in memory so toggling back and forth between regions/branches renders instantaneously ($<5\text{ms}$).
* **Cascading State Reset:** Selecting a higher-level node automatically invalidates and resets all dependent child dropdown states and form validations.

---

## 📸 UI Screenshots & Visual Walkthrough

> *Ensure your screenshot assets are placed inside `frontend/images/` so GitHub renders them automatically.*

| View / State | Visual Preview | Architectural Behavior |
| :--- | :--- | :--- |
| **1. Initial Load State** | ![Initial Load](./images/01-initial-load.png) | Country/Region dropdown hydrates on mount (`GET /regions`); child dropdowns remain disabled until parent selection. |
| **2. Cascading Selection Active** | ![Cascading Active](./images/02-cascading-selection.png) | Selecting a Region triggers debounced Branch loading with skeleton shimmer indicators; dependent Account Type resets. |
| **3. Account Summary & Final Selection** | ![Account Details](./images/03-account-details.png) | Final dropdown selection fetches account balances and currency metadata (`GET /accounts`) and enables form submission. |
| **4. Graceful Error & Fallback State** | ![Error Fallback](./images/04-error-fallback.png) | When backend circuit breaker triggers or network drops, an inline retry banner displays without crashing the component tree. |

---

## 🏗️ High-Level Design (HLD) & Low-Level Design (LLD) - The C4 Model

### Level 1: System Context Diagram (HLD)
*Shows how the end user interacts with the React SPA and how the SPA communicates with the backend API Gateway and Identity Provider.*

```mermaid
graph TD
    User((Banking Customer /<br/>Relationship Manager))
    Frontend[<b>React.js Frontend SPA</b><br/>Browser Runtime]
    Gateway[<b>Spring Cloud API Gateway</b><br/>Backend Edge Layer]
    IdP[<b>OAuth2 / OIDC Provider</b><br/>Authentication & JWT]

    User -->|Interacts with Cascading Dropdowns| Frontend
    Frontend -->|Authenticates & Refreshes Token| IdP
    Frontend -->|REST / JSON over HTTPS + Bearer JWT| Gateway
```

### Level 2: Container Diagram (HLD)
*Illustrates the internal runtime containers within the frontend browser bundle and its immediate external network boundaries.*

```mermaid
graph TB
    subgraph Browser_Runtime [Browser Container - React SPA]
        UI[<b>UI Component Layer</b><br/>CascadingDropdown, SkeletonLoader, ErrorBoundary]
        Hooks[<b>Custom Hooks & State Layer</b><br/>useCascadingHierarchy, React Query Cache]
        ServiceLayer[<b>API Service & HTTP Client</b><br/>Axios Instance + Request/Response Interceptors]
        SessionStore[(<b>Browser Storage</b><br/>In-Memory Token / Session Storage)]
    end

    Gateway[<b>Backend API Gateway :8080</b>]

    UI -->|Dispatches Selection Events| Hooks
    Hooks -->|Reads/Writes Cached Options| Hooks
    Hooks -->|Invokes Async Fetchers + AbortSignal| ServiceLayer
    ServiceLayer -->|Reads JWT| SessionStore
    ServiceLayer -->|HTTPS / REST| Gateway
```

### Level 3: Component Diagram (LLD)
*Details the internal React component hierarchy and separation of concerns.*

```mermaid
graph TD
    App[<b>App.tsx</b><br/>Global ErrorBoundary & QueryClientProvider]
    App --> Page[<b>AccountSelectionPage.tsx</b><br/>Layout & Form Container]
    Page --> CascadeContainer[<b>CascadingDropdownContainer.tsx</b><br/>Orchestrates Parent-Child Dependencies]
    
    CascadeContainer --> CountrySelect[<b>DropdownField: Region/Country</b><br/>Level 1 Selector]
    CascadeContainer --> BranchSelect[<b>DropdownField: Bank Branch</b><br/>Level 2 Selector]
    CascadeContainer --> TypeSelect[<b>DropdownField: Account Type</b><br/>Level 3 Selector]
    CascadeContainer --> AccountSelect[<b>DropdownField: Account Number</b><br/>Level 4 Selector]
    
    AccountSelect --> SummaryCard[<b>AccountDetailsCard.tsx</b><br/>Displays Selected Account Metadata]
```

### Level 4: Code / Module & Hook Diagram (LLD)
*Maps TypeScript interfaces, custom hooks, and service modules.*

```mermaid
classDiagram
    class DropdownOption {
        +string value
        +string label
        +boolean disabled
        +Record~string, unknown~ metadata
    }
    class CascadingState {
        +string selectedRegionId
        +string selectedBranchId
        +string selectedCategoryId
        +string selectedAccountId
    }
    class useCascadingData {
        +DropdownOption[] options
        +boolean isLoading
        +Error error
        +refetch() void
    }
    class HierarchyApiService {
        +fetchRegions(signal: AbortSignal) Promise~DropdownOption[]~
        +fetchBranches(regionId: string, signal: AbortSignal) Promise~DropdownOption[]~
        +fetchCategories(branchId: string, signal: AbortSignal) Promise~DropdownOption[]~
        +fetchAccounts(branchId: string, categoryId: string, signal: AbortSignal) Promise~DropdownOption[]~
    }

    CascadingState --> useCascadingData : drives query keys
    useCascadingData --> HierarchyApiService : delegates HTTP calls
    HierarchyApiService ..> DropdownOption : returns typed array
```

---

## ⚙️ Frontend Modules & Downstream Microservices (6 Core Parameters)

### 1. UI Presentation & Cascading Selector Module (`CascadingDropdownContainer`)

| Parameter | Detailed Specification |
| :--- | :--- |
| **1. Primary Purpose & Key Responsibilities** | Renders accessible, responsive cascading select inputs. Enforces top-down selection rules, disables child dropdowns until valid parent IDs exist, renders loading skeletons during network fetches, and resets downstream selections on parent change. |
| **2. Measuring Success (KPIs)** | • **Interaction to Next Paint (INP):** $< 50\text{ ms}$ on dropdown toggle.<br>• **Zero Stale UI Rate:** $100\%$ elimination of mismatched child-parent selections.<br>• **Accessibility Score:** $\ge 98$ Lighthouse score (full keyboard navigation & ARIA labels). |
| **3. Data Flow, Response Times & Failure Impact** | **Flow:** User click $\rightarrow$ updates `CascadingState` $\rightarrow$ triggers child hook.<br>**Response Time:** $< 16\text{ ms}$ local UI render.<br>**Failure Impact:** If a child component throws a rendering error, React `ErrorBoundary` isolates the crash and displays a localized fallback UI without losing parent selections. |
| **4. Technologies, Advantages & Limitations** | **Tech:** React 18, TypeScript, Tailwind CSS / Material UI.<br>**Advantages:** Strict compile-time type safety for dropdown payloads; reusable generic `DropdownField` component.<br>**Limitations:** Very large option lists ($> 5,000$ branches) require list virtualization (`react-window`) to prevent DOM bloat. |
| **5. Scalability & Performance Targets** | Wrapped in `React.memo` and `useCallback` to prevent unnecessary re-renders of sibling dropdowns when one level updates. Supports rendering up to $1,000$ options smoothly without virtualization. |
| **6. Security, Reliability & Compliance** | React’s JSX auto-escaping neutralizes Cross-Site Scripting (XSS) from untrusted branch/account labels. Sensitive account numbers are masked (`XXXX-XXXX-1234`) in dropdown labels per PCI-DSS display standards. |

### 2. State Management & Client Cache Module (`useCascadingData` & React Query)

| Parameter | Detailed Specification |
| :--- | :--- |
| **1. Primary Purpose & Key Responsibilities** | Manages asynchronous server state, hierarchical cache keys (e.g., `['branches', regionId]`), request deduplication, debouncing, and automatic cancellation of superseded network requests via `AbortController`. |
| **2. Measuring Success (KPIs)** | • **Client Cache Hit Ratio:** $> 75\%$ during active user form navigation.<br>• **Redundant API Call Reduction:** $100\%$ deduplication of identical concurrent requests.<br>• **Race Condition Errors:** $0$ out-of-order state overwrites. |
| **3. Data Flow, Response Times & Failure Impact** | **Flow:** Parent ID changes $\rightarrow$ checks in-memory cache $\rightarrow$ returns cached data immediately or dispatches API call with `AbortSignal`.<br>**Response Time:** $< 5\text{ ms}$ on cache hit; $50\text{–}150\text{ ms}$ on cache miss.<br>**Failure Impact:** On HTTP 5xx/network timeout, executes exponential backoff retry (max 2 retries) before surfacing a structured error state to the UI. |
| **4. Technologies, Advantages & Limitations** | **Tech:** TanStack Query (React Query) / Custom React Hooks.<br>**Advantages:** Eliminates manual `useEffect` boolean flag boilerplate; automatic garbage collection of unused cache entries.<br>**Limitations:** In-memory cache clears on full browser page refresh (`F5`). |
| **5. Scalability & Performance Targets** | Configured with `staleTime: 5 * 60 * 1000` (5 minutes) for static reference data (Regions/Branches) and `staleTime: 30 * 1000` (30 seconds) for dynamic Account lists. |
| **6. Security, Reliability & Compliance** | Cache is automatically purged (`queryClient.clear()`) upon user logout or JWT expiration to prevent data leakage across shared workstations. |

### 3. HTTP Client & Resilience Interceptor Module (`HierarchyApiService` & Axios)

| Parameter | Detailed Specification |
| :--- | :--- |
| **1. Primary Purpose & Key Responsibilities** | Centralizes all outbound REST communication to the backend API Gateway. Injects `Authorization: Bearer <JWT>` and `X-Correlation-ID` headers, normalizes backend DTOs, and handles HTTP `401` token refresh flows. |
| **2. Measuring Success (KPIs)** | • **Header Injection Reliability:** $100\%$ of requests carry trace IDs.<br>• **Silent Token Refresh Success Rate:** $> 99.5\%$ without forcing user re-login.<br>• **Payload Parsing Latency:** $< 5\text{ ms}$. |
| **3. Data Flow, Response Times & Failure Impact** | **Flow:** Service method called $\rightarrow$ Request Interceptor attaches JWT & Correlation ID $\rightarrow$ Gateway $\rightarrow$ Response Interceptor unwraps data or intercepts `401`/`503`.<br>**Response Time:** Adds $< 3\text{ ms}$ client overhead.<br>**Failure Impact:** If `401 Unauthorized` occurs, queues concurrent requests while refreshing the token; if refresh fails, redirects safely to login. |
| **4. Technologies, Advantages & Limitations** | **Tech:** Axios, UUID (`X-Correlation-ID`), TypeScript Generics.<br>**Advantages:** Native support for `AbortSignal`; single place to enforce timeouts ($5,000\text{ ms}$) and global error mapping.<br>**Limitations:** Requires careful interceptor ordering to avoid infinite retry loops on `401` responses. |
| **5. Scalability & Performance Targets** | Enforces strict $5\text{s}$ request timeouts so hung backend connections never exhaust browser connection pools (max 6 concurrent HTTP/1.1 connections per domain). |
| **6. Security, Reliability & Compliance** | Enforces HTTPS-only base URLs, avoids storing JWTs in `localStorage` (uses memory/HttpOnly cookies to mitigate XSS), and strips sensitive PII from client console logs in production builds. |

### 4. Downstream Backend Microservices (Frontend Integration View)

| Parameter | Detailed Specification |
| :--- | :--- |
| **1. Primary Purpose & Key Responsibilities** | Provides the authoritative data plane consumed by the frontend: **API Gateway** (routing/auth), **Hierarchy Service** (Regions, Branches, Account Types), **Account Service** (customer accounts), and **Redis** (sub-millisecond caching). |
| **2. Measuring Success (KPIs)** | • **End-to-End API Latency (p95):** $< 120\text{ ms}$ from frontend perspective.<br>• **API Availability:** $99.95\%$ uptime.<br>• **4xx/5xx Error Rate:** $< 0.1\%$. |
| **3. Data Flow, Response Times & Failure Impact** | **Flow:** Frontend $\rightarrow$ API Gateway (:8080) $\rightarrow$ Hierarchy/Account Service (:8081/:8082) $\rightarrow$ Redis/PostgreSQL.<br>**Response Time:** $15\text{–}40\text{ ms}$ (Redis hit) / $80\text{–}150\text{ ms}$ (DB query).<br>**Failure Impact:** Backend Resilience4j circuit breakers return `503 Service Unavailable` with a `Retry-After` header, triggering the frontend's graceful degraded banner. |
| **4. Technologies, Advantages & Limitations** | **Tech:** Spring Cloud Gateway, Spring Boot 3, Redis, PostgreSQL.<br>**Advantages:** Frontend is completely decoupled from internal microservice ports via the single API Gateway entry point.<br>**Limitations:** CORS preflight (`OPTIONS`) requests can add latency if not properly cached via `Access-Control-Max-Age`. |
| **5. Scalability & Performance Targets** | Supports $2,500+$ concurrent frontend sessions generating cascading dropdown bursts without degradation. |
| **6. Security, Reliability & Compliance** | Strict CORS whitelist restricting origins to the official frontend domain; JWT scope validation ensures customers only see accounts linked to their `customerId`. |

---

## 🔄 End-to-End Frontend Workflow & Backend Mapping

### Step-by-Step User & State Lifecycle

1. **Application Bootstrap (`App.tsx`):**
   - Initializes `QueryClient` and checks authentication state.
   - `CascadingDropdownContainer` mounts with initial state: `{ regionId: null, branchId: null, categoryId: null, accountId: null }`.
2. **Initial Hydration (Level 1 - Regions):**
   - `useCascadingData('regions')` triggers automatically on mount.
   - Axios sends `GET /api/v1/hierarchy/regions` with `Authorization: Bearer <token>`.
   - Region dropdown populates; Branch, Category, and Account dropdowns remain `disabled={true}`.
3. **Parent Selection & Cascading Reset (Level 2 - Branches):**
   - User selects **Region = "IN" (India)**.
   - State handler sets `regionId = "IN"` and explicitly resets `branchId = null`, `categoryId = null`, `accountId = null`.
   - `useCascadingData(['branches', 'IN'])` enables and fires `GET /api/v1/hierarchy/regions/IN/branches`.
   - *Race Condition Protection:* If the user immediately switches to **Region = "US"**, `AbortController.abort()` cancels the `"IN"` request in flight so `"IN"` branches never overwrite `"US"` branches.
4. **Leaf Node Selection (Level 3 & 4 - Categories & Accounts):**
   - Selecting a Branch triggers `GET /api/v1/hierarchy/branches/{branchId}/categories`.
   - Selecting an Account Category triggers `GET /api/v1/accounts?branchId={branchId}&categoryId={categoryId}`.
   - Once the user picks a specific account, `AccountDetailsCard` renders full account metadata (masked IBAN/Account Number, currency, available balance).

### Frontend-to-Backend Endpoint Matrix

| UI Action / Trigger | React Module / Hook | HTTP Method & Backend Endpoint | Backend Microservice | Caching Strategy |
| :--- | :--- | :--- | :--- | :--- |
| **Initial Page Mount** | `useRegions()` | `GET /api/v1/hierarchy/regions` | Hierarchy Service | Client: `10 min` / Redis: `24 hrs` |
| **Select Region** | `useBranches(regionId)` | `GET /api/v1/hierarchy/regions/{regionId}/branches` | Hierarchy Service | Client: `5 min` / Redis: `6 hrs` |
| **Select Bank Branch** | `useCategories(branchId)` | `GET /api/v1/hierarchy/branches/{branchId}/categories` | Hierarchy Service | Client: `5 min` / Redis: `6 hrs` |
| **Select Account Type** | `useAccounts(branchId, catId)` | `GET /api/v1/accounts?branchId={id}&categoryId={id}` | Account Service | Client: `30 sec` / Redis: `1 min` |
| **Select Specific Account** | `useAccountSummary(accId)` | `GET /api/v1/accounts/{accountId}/summary` | Account Service | Client: No-cache (Real-time) |

---

## 📁 Directory Structure & Setup

```text
frontend/
├── images/                         # UI Screenshots referenced in README.md
│   ├── 01-initial-load.png
│   ├── 02-cascading-selection.png
│   ├── 03-account-details.png
│   └── 04-error-fallback.png
├── public/
├── src/
│   ├── api/
│   │   ├── axiosClient.ts          # Axios instance, JWT & Correlation-ID interceptors
│   │   └── hierarchyApi.ts         # Typed API functions with AbortSignal support
│   ├── components/
│   │   ├── CascadingDropdownContainer.tsx
│   │   ├── DropdownField.tsx       # Reusable accessible select component
│   │   └── AccountDetailsCard.tsx
│   ├── hooks/
│   │   └── useCascadingData.ts     # React Query + AbortController wrapper
│   ├── types/
│   │   └── hierarchy.types.ts      # DropdownOption & State interfaces
│   └── App.tsx
├── package.json
└── README.md
```

### Quick Start
```bash
cd frontend
npm install
npm run dev
```