# 统一 Token 模型设计

更新时间：2026-04-26

关联任务：`M1-AUTH-004`

前置依据：

- `docs/04-architecture/安全设计.md`：JWT 访问令牌，网关校验 Token，服务内部传递 `userId`、`deptId`、`roleCodes`、`permissionCodes`、`dataScope`。
- `docs/06-api/API设计规范与核心接口清单.md`：认证接口统一归口 `/api/auth/**`，当前用户接口为 `GET /api/auth/current-user`。
- `docs/07-development/现有登录链路梳理.md`：当前管理端和学员端均使用 JWT + Redis 会话，但只有 `userId`。
- `docs/07-development/统一登录请求模型设计.md`：登录入口统一为 `POST /api/auth/login`。

## 1. 现有 Token 链路结论

当前后端实现：

| 能力 | 现状 | 位置 |
| --- | --- | --- |
| JWT 生成 | `JwtUtil.create(userId, JwtUtil.DATE)`，只写入 `userId` claim | `JwtUtil.java` |
| JWT 过期 | `JwtUtil.DATE = 30 * 24 * 3600 * 1000L`，即 30 天 | `JwtUtil.java` |
| Redis 会话 | key 为 token 原文，value 为 userId，登录时写 1 天 | `AdminLoginBiz`、`ApiUsersBiz` |
| 网关校验 | 只读请求头 `token`，检查 Redis 是否存在，再校验 JWT | `AdminGlobalFilter` |
| 网关续期 | 每次请求将 token key 续期为 40 分钟 | `Constants.SESSIONTIME` |
| 管理端权限缓存 | `admin:apis:{userId}`，登录时写 1 天，网关续期 40 分钟 | `AdminLoginBiz`、`AdminGlobalFilter` |
| 服务上下文 | 网关只透传 `userId`，服务端 `ThreadContext` 只保存 `userId` | `WebConfig`、`ThreadContext` |
| 前端存储 | 管理端 Cookie `EDU_OS_ADMIN_TOKEN`，学员端 Cookie `EDU_OS_TOKEN` | 前端 `cookie.js` |
| 请求头 | 前端发送 `token: <jwt>` | 前端 `request.js` |

主要问题：

- Token header 不符合目标 `Authorization: Bearer <token>`。
- JWT 有效期 30 天，Redis 会话首写 1 天、访问后 40 分钟，规则不统一。
- 无 `refreshToken`，无法做到 accessToken 短有效 + 平滑刷新。
- Redis key 直接使用 token 原文，不利于批量查询、踢出和审计。
- JWT 只有 `userId`，没有 `clientType`、`sessionId`、`deptId`、`roles` 等上下文。
- 服务内部只透传 `userId`，无法支撑部门数据权限、角色权限和接口权限统一判断。

## 2. 目标 Token 策略

第一版采用 `accessToken + refreshToken + Redis 会话` 三段式模型。

| 项 | 目标策略 |
| --- | --- |
| accessToken | JWT，短有效期，用于接口访问。 |
| refreshToken | 随机高强度字符串，只存 Redis 摘要，用于刷新 accessToken。 |
| 会话状态 | Redis 保存 session，支持退出、踢出、禁用账号即时失效。 |
| 请求头 | 新接口使用 `Authorization: Bearer <accessToken>`。 |
| 兼容请求头 | 过渡期兼容旧 `token` 请求头。 |
| 网关职责 | 校验 JWT、检查 Redis session、续期活跃会话、注入用户上下文。 |
| 服务职责 | 只信任网关注入的内部上下文头，不自行解析外部 Token。 |

## 3. 登录响应模型

`POST /api/auth/login` 成功后返回：

```json
{
  "accessToken": "jwt-access-token",
  "refreshToken": "opaque-refresh-token",
  "tokenType": "Bearer",
  "expiresIn": 2400,
  "refreshExpiresIn": 604800,
  "sessionId": "sess_20260426_abcdef",
  "user": {
    "userId": "10001",
    "account": "zhangsan",
    "realName": "张三",
    "deptId": "20001",
    "deptName": "培训部",
    "clientType": "ADMIN"
  },
  "roles": ["SYSTEM_ADMIN"],
  "permissions": ["system:user:list"],
  "menus": []
}
```

字段说明：

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `accessToken` | string | 是 | JWT 访问令牌。 |
| `refreshToken` | string | 是 | 刷新令牌，前端保存但不得放入普通业务请求头。 |
| `tokenType` | string | 是 | 固定 `Bearer`。 |
| `expiresIn` | number | 是 | accessToken 剩余有效秒数，建议 2400 秒。 |
| `refreshExpiresIn` | number | 是 | refreshToken 剩余有效秒数，建议 604800 秒。 |
| `sessionId` | string | 是 | 服务端会话 ID，用于审计、踢出和刷新。 |
| `user` | object | 是 | 当前用户摘要，完整结构由 `/api/auth/current-user` 补齐。 |
| `roles` | array | 是 | 角色编码。 |
| `permissions` | array | 是 | 按钮/接口权限编码。 |
| `menus` | array | 是 | 管理端返回菜单，学员端可为空或返回学员导航。 |

## 4. JWT Claim 设计

accessToken 的 JWT claim 建议保持轻量，避免把菜单和大量权限直接塞进 Token。

| Claim | 必填 | 说明 |
| --- | --- | --- |
| `iss` | 是 | 签发方，建议 `olearning-auth`。 |
| `sub` | 是 | 用户 ID，字符串。 |
| `sid` | 是 | sessionId。 |
| `typ` | 是 | 固定 `access`。 |
| `clientType` | 是 | `ADMIN` 或 `LEARNER`。 |
| `account` | 是 | 登录账号。 |
| `deptId` | 否 | 当前主部门 ID。 |
| `dataScope` | 否 | 数据范围编码，例如 `ALL`、`DEPT`、`DEPT_AND_CHILD`、`SELF`。 |
| `iat` | 是 | 签发时间。 |
| `exp` | 是 | 过期时间。 |
| `jti` | 是 | JWT 唯一 ID，用于审计和黑名单扩展。 |

不建议放入 JWT 的内容：

- 菜单树。
- 完整按钮权限列表。
- 完整接口权限列表。
- 部门树或可见部门 ID 列表。

这些内容应在 Redis session 或权限缓存中保存，并由 `/api/auth/current-user` 或网关权限校验读取。

## 5. Redis Key 设计

### 5.1 会话主记录

```text
auth:session:{sessionId}
```

建议 value：

```json
{
  "sessionId": "sess_20260426_abcdef",
  "userId": "10001",
  "account": "zhangsan",
  "clientType": "ADMIN",
  "deptId": "20001",
  "dataScope": "ALL",
  "roleCodes": ["SYSTEM_ADMIN"],
  "permissionCodes": ["system:user:list"],
  "loginIp": "10.1.1.10",
  "loginClient": "PC",
  "os": "Windows 11",
  "browser": "Chrome 124",
  "loginTime": "2026-04-26T18:40:00+08:00",
  "lastAccessTime": "2026-04-26T18:50:00+08:00",
  "status": "ACTIVE"
}
```

TTL：建议 7 天，与 refreshToken 有效期一致。每次刷新 Token 时续期。

### 5.2 accessToken 索引

```text
auth:access:{accessTokenJti}
```

value：`sessionId`

TTL：与 accessToken 有效期一致，建议 40 分钟。

用途：支持 accessToken 主动失效、黑名单扩展和网关快速定位 session。

### 5.3 refreshToken 索引

```text
auth:refresh:{refreshTokenHash}
```

value：`sessionId`

TTL：建议 7 天。

要求：Redis 中只保存 refreshToken 的 SHA-256 摘要，不保存明文。

### 5.4 用户会话集合

```text
auth:user:sessions:{clientType}:{userId}
```

value：sessionId set

TTL：建议 7 天。

用途：支持单用户多端管理、踢出全部会话、禁用账号后批量失效。

### 5.5 权限缓存

管理端接口权限从旧 `admin:apis:{userId}` 迁移到：

```text
auth:permissions:{sessionId}
```

value：

```json
{
  "roleCodes": ["SYSTEM_ADMIN"],
  "permissionCodes": ["system:user:list"],
  "apiPaths": ["/api/admin/system/users"],
  "menuVersion": 12
}
```

TTL：与 session 一致。角色、菜单或接口权限变更后，应删除相关用户 session 或刷新权限缓存。

## 6. 有效期策略

| 项 | 建议值 | 说明 |
| --- | --- | --- |
| accessToken | 40 分钟 | 对齐当前 `Constants.SESSIONTIME=40`，降低前端切换成本。 |
| refreshToken | 7 天 | 第一版内网系统可接受，后续可配置。 |
| session | 7 天 | 与 refreshToken 对齐。 |
| refreshToken 轮换 | 是 | 每次刷新返回新的 refreshToken，旧 refreshToken 立即失效。 |
| 滑动续期 | 仅 refresh 时续 session | 普通业务请求不无限延长 refreshToken。 |
| 记住登录 | 第一版不做 | 避免扩大安全面。 |

说明：当前旧实现“JWT 30 天 + Redis 1 天 + 访问续期 40 分钟”需要改为显式 `expiresIn` 返回，前端按 accessToken 剩余时间触发刷新。

## 7. 请求头与网关上下文

### 7.1 外部请求头

目标格式：

```text
Authorization: Bearer <accessToken>
```

过渡期兼容：

```text
token: <accessToken>
```

解析优先级：

1. `Authorization: Bearer <accessToken>`
2. `token: <accessToken>`

不再推荐 query 参数传 token。文件预览、视频播放如需短链，应使用专门的短时访问票据，不复用登录 Token。

### 7.2 网关注入内部头

网关校验通过后向后端服务注入：

| Header | 说明 |
| --- | --- |
| `X-User-Id` | 用户 ID。 |
| `X-Session-Id` | 会话 ID。 |
| `X-Client-Type` | `ADMIN` 或 `LEARNER`。 |
| `X-Dept-Id` | 主部门 ID。 |
| `X-Role-Codes` | 逗号分隔角色编码。 |
| `X-Permission-Codes` | 逗号分隔权限编码，必要时只传摘要并由服务查缓存。 |
| `X-Data-Scope` | 数据范围编码。 |
| `X-Request-Id` | 请求 ID。 |

过渡期可继续注入旧 `userId`，保证当前 `ThreadContext.userId()` 不立刻失效。

### 7.3 服务端上下文

`ThreadContext` 目标从单一 userId 扩展为：

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| `userId` | Long/String | 当前用户 ID。 |
| `sessionId` | String | 当前会话。 |
| `clientType` | String | 登录端类型。 |
| `deptId` | Long/String | 当前主部门。 |
| `roleCodes` | Set<String> | 角色编码。 |
| `permissionCodes` | Set<String> | 权限编码。 |
| `dataScope` | String | 数据范围。 |

## 8. 刷新 Token 接口设计

接口：

```text
POST /api/auth/refresh-token
```

请求：

```json
{
  "refreshToken": "opaque-refresh-token"
}
```

响应：

```json
{
  "accessToken": "new-jwt-access-token",
  "refreshToken": "new-opaque-refresh-token",
  "tokenType": "Bearer",
  "expiresIn": 2400,
  "refreshExpiresIn": 604800,
  "sessionId": "sess_20260426_abcdef"
}
```

处理规则：

1. 对 refreshToken 做 SHA-256 摘要，查询 `auth:refresh:{refreshTokenHash}`。
2. 找不到时返回 `COMMON_401`。
3. 找到 sessionId 后读取 `auth:session:{sessionId}`。
4. session 不存在、非 `ACTIVE`、账号已禁用时返回 `COMMON_401` 或 `COMMON_403`。
5. 删除旧 `auth:refresh:{oldHash}`。
6. 生成新的 accessToken 和 refreshToken。
7. 写入新的 `auth:access:{jti}`、`auth:refresh:{newHash}`。
8. 更新 session 的 `lastAccessTime`。

刷新 Token 的具体编码实现归入 `M1-AUTH-008`，本文只定义模型。

## 9. 退出登录与会话失效

接口：

```text
POST /api/auth/logout
```

处理规则：

1. 网关或服务从 accessToken 得到 sessionId。
2. 删除 `auth:session:{sessionId}`。
3. 删除当前 accessToken 的 `auth:access:{jti}`。
4. 删除当前 refreshToken 摘要对应的 `auth:refresh:{hash}`。
5. 从 `auth:user:sessions:{clientType}:{userId}` 移除 sessionId。
6. 前端清理 accessToken、refreshToken、用户状态和菜单状态。

退出登录的具体编码实现归入 `M1-AUTH-009`，本文只定义模型。

## 10. 当前用户接口关联

接口：

```text
GET /api/auth/current-user
```

建议返回：

```json
{
  "userId": "10001",
  "account": "zhangsan",
  "realName": "张三",
  "avatar": "",
  "deptId": "20001",
  "deptName": "培训部",
  "postName": "培训主管",
  "clientType": "ADMIN",
  "roles": ["SYSTEM_ADMIN"],
  "permissions": ["system:user:list"],
  "dataScope": "ALL",
  "menus": []
}
```

管理端登录响应可以继续返回菜单，减少首次加载次数；但页面刷新后的权威用户信息应以 `/api/auth/current-user` 为准。

## 11. 前端存储策略

管理端和学员端统一 token 存储结构：

| key | 内容 |
| --- | --- |
| `accessToken` | accessToken。 |
| `refreshToken` | refreshToken。 |
| `tokenType` | `Bearer`。 |
| `expiresAt` | accessToken 绝对过期时间。 |
| `refreshExpiresAt` | refreshToken 绝对过期时间。 |

第一版可以继续使用 Cookie，但建议：

- 管理端保留 `EDU_OS_ADMIN_TOKEN` 作为过渡 accessToken key。
- 学员端保留 `EDU_OS_TOKEN` 作为过渡 accessToken key。
- 新增 refreshToken 独立 key，不和 accessToken 混用。
- 请求拦截器优先发送 `Authorization`，过渡期可同步发送旧 `token`。
- accessToken 过期前 5 分钟尝试刷新。
- 刷新失败时清理本地状态并跳转登录页。

## 12. 与旧模型迁移关系

| 旧模型 | 新模型 | 迁移方式 |
| --- | --- | --- |
| JWT claim `userId` | JWT `sub` + `sid` + `clientType` | 首期可保留 `userId` claim 兼容旧网关。 |
| Redis key = token 原文 | `auth:access:{jti}` | 过渡期可同时写旧 token key。 |
| Redis value = userId | session JSON | 新接口读取 session，旧接口保留 userId。 |
| `admin:apis:{userId}` | `auth:permissions:{sessionId}` | 过渡期可双写。 |
| 请求头 `token` | `Authorization: Bearer` | 前端先双发或后端双读。 |
| 网关注入 `userId` | 注入 `X-User-Id` 等上下文 | 过渡期同时注入旧 `userId`。 |

## 13. 后端落地建议

建议新增或改造以下对象：

| 对象 | 说明 |
| --- | --- |
| `TokenPairResp` | 登录和刷新 Token 的响应对象。 |
| `AuthUserSummaryResp` | 登录响应中的用户摘要。 |
| `AuthSession` | Redis session 数据结构。 |
| `AuthTokenService` | 生成、校验、刷新、失效 Token。 |
| `AuthContext` | 服务内部用户上下文对象。 |
| `AuthContextHolder` | 替代或扩展当前 `ThreadContext`。 |
| `AuthGatewayFilter` | 统一解析 Bearer/token、校验 session、注入上下文。 |

首期为了降低风险，可以先在现有 `JwtUtil` 旁新增能力，不直接删除旧方法；旧登录接口稳定下线后再清理。

## 14. 本任务不包含

以下内容不在 `M1-AUTH-004` 直接完成：

- `/api/auth/refresh-token` 具体代码实现：归入 `M1-AUTH-008`。
- `/api/auth/logout` 具体代码实现：归入 `M1-AUTH-009`。
- `/api/auth/current-user` 具体代码实现：归入 `M1-AUTH-010`。
- 验证码接口重构：归入 `M1-AUTH-005`。
- 登录失败锁定：归入 `M1-AUTH-006`。
- 密码策略：归入 `M1-AUTH-007`。
- 企业用户主数据合并：归入 `M1-ORG-001` 及后续任务。

## 15. 后续落地顺序

1. 确认 `M0-DEC-001` API 路径策略和 `M0-DEC-002` 统一响应结构策略。
2. 新增 `TokenPairResp`、`AuthSession`、`AuthUserSummaryResp` 等模型。
3. 新增 `AuthTokenService`，先支持新旧 Token 双写。
4. 网关支持 `Authorization: Bearer`，并兼容旧 `token`。
5. 扩展 `ThreadContext` 或新增 `AuthContextHolder`。
6. 登录接口返回 accessToken、refreshToken、expiresIn。
7. 前端请求拦截器切换到 Bearer，并保存 refreshToken。
8. 继续推进 `M1-AUTH-005` 验证码机制改造、`M1-AUTH-008` 刷新 Token、`M1-AUTH-009` 退出登录。
