# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project overview

This project is rebuilding an enterprise training system (10w+ employees, 1w+ concurrent learners, 5k+ concurrent exam-takers) by incrementally refactoring the downloaded Roncoo open-source education platform. `docs/` defines the target; `code/` contains the Roncoo baseline being refactored. See `AGENTS.md` for full collaborative rules.

## Build commands

### Backend (Java 17 / Spring Boot 3.2.4 / Spring Cloud 2023 / Nacos)

The global Maven settings mirror `central` to Aliyun, which is slow. Use an empty settings file:

```powershell
$env:JAVA_HOME = 'D:\mydata\opensource\java\jdk-17.0.18'
$env:Path = "$env:JAVA_HOME\bin;$env:Path"

# Full build (skip tests):
cd code\backend\roncoo-education
mvn -gs target\maven-empty-settings.xml -s target\maven-empty-settings.xml -DskipTests package

# Single module (repeat for other modules):
mvn -gs target\maven-empty-settings.xml -s target\maven-empty-settings.xml -DskipTests -pl roncoo-education-service\roncoo-education-service-system -am package
```

### Admin frontend (Vue 3 + Vite 6 + Element Plus)

```powershell
cd code\frontend\admin\roncoo-education-admin
npm run dev      # Vite dev server on port 9528, proxies /gateway to localhost:7700
npm run build    # production build
npm run lint     # ESLint with --fix
```

### Learner frontend (Nuxt 3 + Vue 3 + Element Plus)

```powershell
cd code\frontend\web\roncoo-education-web
npm run dev      # Nuxt dev server on port 3000, proxies /gateway to localhost:7700
npm run build    # production build (.env.production)
npm run lint     # ESLint with --fix
```

### Smoke tests (PowerShell)

```powershell
cd code\scripts
.\auth-smoke.ps1 -SkipNetwork       # syntax check only
.\basic-smoke.ps1 -SkipNetwork
.\org-user-smoke.ps1 -SkipNetwork
.\rbac-smoke.ps1 -SkipNetwork
```

## Architecture

### Backend modules (`code/backend/roncoo-education/`)

```
roncoo-education-common/           # shared base (core + service utils)
roncoo-education-feign/            # Feign interfaces (system/user/course)
roncoo-education-gateway/          # Spring Cloud Gateway (:7700)
roncoo-education-service/
  ├── roncoo-education-service-system/   # :7710 — auth, users, depts, roles, menus
  ├── roncoo-education-service-user/     # :7720 — learner users, auth
  └── roncoo-education-service-course/   # :7730 — courses, resources
```

Request flow: `Client -> Gateway (:7700) -> service-* (via Nacos discovery)`

All services register with Nacos (`127.0.0.1:8848`, namespace `dev`). Config is pulled from Nacos via `bootstrap.properties` importing `application.properties` and `${spring.application.name}.properties`.

### Key backend patterns

- **Layering**: `Controller` (param validation, login context, response wrapping) -> `Biz` (business logic) -> `DAO` (data access) -> MyBatis `Mapper` (SQL).
- **Auth flow**: Password login -> RSA decrypt -> validate captcha (Redis) -> return `accessToken` + `refreshToken` -> subsequent requests carry `Authorization: Bearer <token>`. Gateway filter (`AdminGlobalFilter`) checks Redis for interface permissions.
- **Response format**: Legacy endpoints use `code/msg/data`. Target format is `code/message/data/requestId/timestamp`. Currently in dual-track transition — see `docs/07-development/统一响应结构策略决策建议.md`.
- **API path strategy**: Legacy paths like `/system/admin/...` and `/user/api/...` are still in use. Target paths are `/api/admin/...`, `/api/learner/...`, `/api/auth/...` — see `docs/07-development/API路径策略决策建议.md`. A decision is pending (M0-DEC-001).
- **Data permissions**: `DataScopeBiz` injects department/self data filters into business queries based on current user's role scopes (`ALL`, `DEPT_SET`, `SELF`).

### Frontend patterns

- **Admin**: Single-page app. Dynamic routes are built from the current-user menu response. `v-permission` directive controls button visibility. Axios interceptor handles token refresh (before expiry) and 301 retry on refresh failure.
- **Learner**: Nuxt 3 SSR app. Login state stored in cookies, restored via current-user API on page refresh. First version hides public registration, payments, orders, and open course marketplace.

## Key constraints

- **Java 17 required** — the machine's default JDK 8 won't work; always set `JAVA_HOME`.
- **No runtime environment yet** — Roncoo original SQL dumps and Nacos config exports are missing. Services build but can't run locally without them.
- **Do not work beyond M1 scope** — M0 (baseline) is substantially done; M1 (auth, org, RBAC, data permissions) is in progress. M2+ (SCORM, video, exams) is not started.
- **The task ledger is authoritative** — `docs/07-development/重构升级任务拆解与状态台账.md` drives what to work on next. See also `docs/当前工作进度与剩余任务.md`.
- **Decision items `M0-DEC-001` and `M0-DEC-002`** (API path strategy, response structure strategy) are `待确认` — implementation choices that follow from them should not be finalized until decided.
- **Do not commit** `node_modules/`, `target/`, `dist/`, `.nuxt/`, `.output/`, or credentials.
