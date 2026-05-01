# API 路径策略决策建议

更新时间：2026-04-26

关联任务：`M0-DEC-001`

## 1. 背景

目标 API 规范已经定义：

| 类型 | 目标路径 |
| --- | --- |
| 认证 | `/api/auth/**` |
| 管理端 | `/api/admin/**` |
| 学员端 | `/api/learner/**` |
| 内部服务 | `/internal/**` |

当前 Roncoo 开源项目主要使用：

| 当前前缀 | 当前含义 |
| --- | --- |
| `/system/admin/**` | 管理端系统、登录、菜单、角色、配置、上传 |
| `/system/api/**` | 公开系统配置、验证码、门户配置 |
| `/system/auth/**` | 登录后上传 |
| `/user/admin/**` | 管理端学员、讲师、订单、消息 |
| `/user/api/**` | 公开学员登录、注册、讲师、支付回调 |
| `/user/auth/**` | 学员登录后订单、消息、用户资料 |
| `/course/admin/**` | 管理端课程、章节、资源、专区、学习记录 |
| `/course/api/**` | 公开课程、分类、专区、学习进度 |
| `/course/auth/**` | 学员登录后课程、收藏、评论、播放鉴权 |

## 2. 可选方案

| 方案 | 做法 | 优点 | 风险 |
| --- | --- | --- | --- |
| A. 直接全量改成目标路径 | 立即把后端 Controller 和前端 API 全部改成 `/api/auth`、`/api/admin`、`/api/learner` | 契约干净，一次到位 | 改动面大，容易破坏当前可构建基线；旧业务隐藏前还会产生大量无效迁移 |
| B. 保留旧路径，仅网关映射 | 后端保持 `/system`、`/user`、`/course`，通过网关或前端适配映射 | 改动小，短期风险低 | 目标 API 规范长期落不了地，新旧语义混杂 |
| C. 双轨过渡 | 新接口和对外契约使用目标路径；未改造旧模块暂保留旧路径；通过网关/适配层分阶段收敛 | 兼顾交付稳定和目标规范 | 需要明确迁移规则，避免长期双轨 |

推荐选择：**C. 双轨过渡**。

## 3. 推荐决策

第一版采用“外部目标路径 + 内部兼容旧路径”的双轨策略。

规则：

1. 新增 P0 模块必须直接使用目标路径，不再新增 `/system`、`/user`、`/course` 风格接口。
2. 已改造完成的旧模块，对前端暴露目标路径。
3. 未改造完成的旧模块，保留旧路径，但不得进入新的 OpenAPI 主契约。
4. 隐藏/下线接口不迁移到目标路径。
5. 内部 Feign 或服务间调用统一收敛为 `/internal/**`，不对前端暴露。
6. 前端 API 文件按目标业务域重组，避免继续按 Roncoo 原模块划分。

## 4. 目标路径规范

### 4.1 顶层前缀

| 前缀 | 使用方 | 说明 |
| --- | --- | --- |
| `/api/auth/**` | 管理端、学员端 | 登录、退出、刷新 Token、当前用户、验证码 |
| `/api/admin/**` | 管理端 | 后台业务和系统管理 |
| `/api/learner/**` | 学员端 | 员工学习、考试、证书、消息 |
| `/internal/**` | 服务间调用 | Feign、异步回调内部查询 |
| `/callbacks/**` | 第三方回调 | 视频转码、后续外部通道回调，需签名校验 |

### 4.2 命名规则

| 规则 | 示例 |
| --- | --- |
| 使用复数资源名 | `/api/admin/system/users` |
| 子资源表达归属关系 | `/api/admin/courses/{courseId}/chapters` |
| 动作用短横线动词 | `/api/admin/courses/{courseId}/submit-approval` |
| 学员侧使用 learner 前缀 | `/api/learner/learning/progress/heartbeat` |
| 管理端文件统一 resources/files | `/api/admin/resources/files/upload-tasks` |
| 内部调用不复用前端路径 | `/internal/users/{userId}` |

## 5. 迁移分阶段

| 阶段 | 目标 | 处理范围 | 验收 |
| --- | --- | --- | --- |
| M0 | 明确策略和冻结范围 | 输出本建议；隐藏接口不进入目标契约 | 文档确认 |
| M1 | 认证和权限先收敛 | 登录、当前用户、菜单、角色、用户 | 管理端和学员端登录走 `/api/auth/**` |
| M1/M2 | 系统管理和资源收敛 | 用户组织、角色菜单、文件、资源 | 管理端核心菜单走 `/api/admin/**` |
| M3 | 课程学习收敛 | 课程、章节、学习进度、收藏、评价 | 学员端课程中心走 `/api/learner/**` |
| M4-M7 | 新增模块直接目标路径 | 工作流、培训计划、考试、监考、证书、报表 | 不出现旧路径 |
| M8 | 清理旧路径 | 删除或隔离隐藏接口和旧兼容接口 | OpenAPI 与代码一致 |

## 6. 旧路径到目标路径映射

### 6.1 认证

| 当前路径 | 目标路径 | 处理 |
| --- | --- | --- |
| `/system/admin/login/password` | `/api/auth/login` | 管理端登录改造后统一 |
| `/user/api/users/login` | `/api/auth/login` | 学员端登录改造后统一，通过 `clientType` 区分 |
| `/system/admin/sys/user/current` | `/api/auth/current-user` | 当前用户统一 |
| `/system/api/common/code` | `/api/auth/captcha` | 验证码统一 |
| `/user/api/users/register` | 无 | 第一版隐藏，不迁移 |
| `/user/api/users/wx/*` | 无 | 第一版隐藏，不迁移 |

### 6.2 管理端系统

| 当前路径 | 目标路径 | 处理 |
| --- | --- | --- |
| `/system/admin/sys/user` | `/api/admin/system/users` | 改造为企业用户 |
| `/system/admin/sys/role` | `/api/admin/system/roles` | 保留能力并补数据权限 |
| `/system/admin/sys/menu` | `/api/admin/system/menus` | 重建菜单树 |
| `/system/admin/sys/menu/role` | `/api/admin/system/roles/{roleId}/menus` | 改造 |
| `/system/admin/sys/role/user` | `/api/admin/system/users/{userId}/roles` | 改造 |
| `/system/admin/sys/config` | `/api/admin/system/configs` | 改造 |
| `/system/admin/sys/log` | `/api/admin/audit/operation-logs` | 改造成审计 |

### 6.3 用户与消息

| 当前路径 | 目标路径 | 处理 |
| --- | --- | --- |
| `/user/admin/users` | `/api/admin/system/users` | 与系统用户合并 |
| `/user/admin/lecturer` | `/api/admin/course/lecturers` | 讲师资料或员工扩展 |
| `/user/admin/msg` | `/api/admin/messages` | 改造为站内信管理 |
| `/user/auth/msg/user` | `/api/learner/messages` | 学员消息 |
| `/user/admin/order/*` | 无 | 第一版隐藏，不迁移 |
| `/user/auth/order/*` | 无 | 第一版隐藏，不迁移 |
| `/user/admin/users/account*` | 无 | 第一版隐藏，不迁移 |

### 6.4 课程、资源、学习

| 当前路径 | 目标路径 | 处理 |
| --- | --- | --- |
| `/course/admin/category` | `/api/admin/courses/categories` | 保留并补权限 |
| `/course/admin/course` | `/api/admin/courses` | 改造 |
| `/course/admin/course/chapter` | `/api/admin/courses/{courseId}/chapters` | 改造 |
| `/course/admin/course/chapter/period` | `/api/admin/courses/{courseId}/resources` | 改造为资源绑定 |
| `/course/admin/resource` | `/api/admin/resources` | 改造为资源中心 |
| `/course/admin/user/study` | `/api/admin/learning/records` | 改造 |
| `/course/api/course/search` | `/api/learner/courses` | 改为员工可见课程 |
| `/course/api/course/view` | `/api/learner/courses/{courseId}` | 改造 |
| `/course/auth/course/sign` | `/api/learner/resources/{resourceId}/play-url` | 改造播放鉴权 |
| `/course/api/user/study/progress` | `/api/learner/learning/progress/heartbeat` | 改造学习心跳 |
| `/course/auth/user/course/collect` | `/api/learner/favorites` | 保留 |
| `/course/admin/zone*`、`/course/api/zone/list` | 无 | 第一版隐藏，不迁移 |
| `/course/admin/live` | 无或 P1 路径 | 第一版隐藏 |

### 6.5 新增模块

| 模块 | 目标路径 |
| --- | --- |
| 工作流 | `/api/admin/workflow/**` |
| 培训计划 | `/api/admin/training/**`、`/api/learner/tasks/**` |
| 考试 | `/api/admin/exam/**`、`/api/learner/exams/**` |
| 监考 | `/api/admin/proctoring/**`、`/api/learner/exam-attempts/**/proctor-events` |
| 证书学分 | `/api/admin/cert/**`、`/api/learner/certificates/**` |
| 报表 | `/api/admin/reports/**` |

## 7. 前端改造规则

管理端：

- 新 API 文件按目标域拆分，例如 `src/api/auth.js`、`src/api/systemUser.js`、`src/api/course.js`、`src/api/resources.js`。
- 不再新增指向 `/system/admin`、`/user/admin`、`/course/admin` 的调用。
- 旧页面未改造前可以保留旧 API 调用，但不得进入新菜单。

学员端：

- 新 API 文件按 `auth`、`learnerCourse`、`learning`、`tasks`、`exams`、`certificates` 拆分。
- 不再新增 `/user/api`、`/user/auth`、`/course/api`、`/course/auth` 调用。
- 注册、微信、订单、支付相关调用冻结。

## 8. 网关与后端实现规则

推荐实现顺序：

1. 网关先放行并鉴权 `/api/auth/**`、`/api/admin/**`、`/api/learner/**`。
2. 后端可先新增目标路径 Controller，内部复用已有 service/biz。
3. 对已经完成改造的旧接口，在前端切换后标记为 deprecated。
4. 对隐藏接口，不做目标路径 Controller。
5. 服务间 Feign 调用逐步从业务前端路径迁移到 `/internal/**`。

不建议在网关用大量 rewrite 长期把 `/api/**` 转到旧路径。rewrite 只能作为短期兼容手段，最终仍要落到清晰的 Controller 契约。

## 9. OpenAPI 规则

`docs/06-api/openapi.yaml` 只记录目标路径：

- 已确认要做的 P0 接口。
- 已完成或即将实现的接口。
- 不记录支付、订单、公开注册、微信登录等隐藏接口。
- 不记录旧兼容路径，旧路径另行在迁移清单中维护。

## 10. 决策待确认项

建议确认以下结论后，将 `M0-DEC-001` 状态改为“已完成”：

1. 是否接受“双轨过渡”为第一版 API 路径策略。
2. 是否确认新增模块只允许使用 `/api/auth`、`/api/admin`、`/api/learner`、`/internal`、`/callbacks`。
3. 是否确认隐藏/下线接口不迁移到目标路径。
4. 是否确认旧路径只作为兼容存在，后续 M8 清理。
