# 企业培训系统 API 设计规范与核心接口清单

## 1. 文档目标

本文档用于统一企业培训系统第一版 API 设计规范，并列出核心接口清单。后续 OpenAPI 文档、前端接口封装、后端 Controller、接口测试和联调计划均以本文档为基础。

第一版接口范围：

- PC 管理后台 API。
- Web 学员端 API。
- Spring Cloud 微服务 API。
- 企业内网部署。
- 单租户。
- 账号密码登录。
- `1W+` 同时在线学习人数。

第一版暂不实现：

- SSO 对接。
- 多租户 SaaS。
- 历史数据迁移。
- 移动 H5、小程序、App 专属 API。
- 完整 xAPI / LRS。

## 2. API 总体原则

- 对外 API 统一通过 `gateway-service` 暴露。
- 认证接口使用 `/api/auth/**` 前缀。
- 管理后台接口使用 `/api/admin/**` 前缀。
- 学员端接口使用 `/api/learner/**` 前缀。
- 内部服务接口使用 `/internal/**` 前缀，只允许服务间调用。
- API 返回结构必须统一。
- 分页、排序、筛选、错误码、时间格式必须统一。
- 核心写接口需要幂等设计。
- 高频接口需要限流和轻量响应。
- 文件、视频、文档访问必须通过鉴权接口获取临时访问地址。

## 3. URL 规范

### 3.1 路径命名

路径使用小写中划线，资源使用名词复数。

示例：

| 场景 | 路径 |
| --- | --- |
| 管理端课程列表 | `GET /api/admin/courses` |
| 管理端课程详情 | `GET /api/admin/courses/{courseId}` |
| 学员端课程列表 | `GET /api/learner/courses` |
| 学员端课程详情 | `GET /api/learner/courses/{courseId}` |
| 提交课程审批 | `POST /api/admin/courses/{courseId}/submit-approval` |
| 学习心跳 | `POST /api/learner/learning/progress/heartbeat` |

### 3.2 HTTP 方法

| 方法 | 用途 |
| --- | --- |
| `GET` | 查询 |
| `POST` | 创建、复杂查询、动作提交 |
| `PUT` | 全量更新 |
| `PATCH` | 局部更新或状态变更 |
| `DELETE` | 删除或逻辑删除 |

动作类接口可使用 `POST`，例如提交审批、发布、下架、交卷。

### 3.3 API 版本

第一版暂不在路径中加入版本号。若后续需要对外开放 API，可增加：

```text
/api/v1/admin/**
/api/v1/learner/**
```

内部前后端项目第一版先保持：

```text
/api/admin/**
/api/learner/**
```

## 4. 请求规范

### 4.1 Header

| Header | 必填 | 说明 |
| --- | --- | --- |
| `Authorization` | 登录后必填 | `Bearer {accessToken}` |
| `Content-Type` | 是 | 默认 `application/json` |
| `X-Request-Id` | 建议 | 请求追踪 ID |
| `X-Idempotency-Key` | 写接口按需 | 幂等键 |

### 4.2 时间格式

统一使用 ISO-8601 风格字符串：

```text
2026-04-25T10:30:00+08:00
```

数据库内部可使用 `datetime`，接口层统一转换。

### 4.3 ID 格式

后端主键建议使用 `bigint`。为避免前端 JavaScript 精度问题，接口中 ID 统一返回字符串。

示例：

```json
{
  "id": "1844674407370955161"
}
```

## 5. 响应规范

### 5.1 统一响应结构

```json
{
  "code": "0",
  "message": "success",
  "data": {},
  "requestId": "req-202604251030000001",
  "timestamp": "2026-04-25T10:30:00+08:00"
}
```

字段说明：

| 字段 | 说明 |
| --- | --- |
| `code` | 业务状态码，`0` 表示成功 |
| `message` | 提示信息 |
| `data` | 响应数据 |
| `requestId` | 请求追踪 ID |
| `timestamp` | 响应时间 |

### 5.2 分页响应

```json
{
  "code": "0",
  "message": "success",
  "data": {
    "records": [],
    "pageNo": 1,
    "pageSize": 20,
    "total": 100,
    "pages": 5
  },
  "requestId": "req-202604251030000001",
  "timestamp": "2026-04-25T10:30:00+08:00"
}
```

分页参数：

| 参数 | 默认值 | 说明 |
| --- | --- | --- |
| `pageNo` | 1 | 当前页 |
| `pageSize` | 20 | 每页数量 |

限制：

- 普通分页 `pageSize` 最大 100。
- 管理端导出大数据必须使用异步导出任务。
- 高频列表接口避免返回大字段。

## 6. 错误码规范

错误码使用字符串，按模块分段。

| 错误码 | 说明 |
| --- | --- |
| `0` | 成功 |
| `COMMON_400` | 请求参数错误 |
| `COMMON_401` | 未登录或 Token 失效 |
| `COMMON_403` | 无权限 |
| `COMMON_404` | 资源不存在 |
| `COMMON_409` | 状态冲突或重复提交 |
| `COMMON_429` | 请求过于频繁 |
| `COMMON_500` | 系统异常 |
| `AUTH_001` | 用户名或密码错误 |
| `AUTH_002` | 账号已禁用 |
| `AUTH_003` | 登录失败次数过多 |
| `COURSE_001` | 课程不存在 |
| `COURSE_002` | 课程状态不允许操作 |
| `LEARNING_001` | 无课程学习权限 |
| `EXAM_001` | 考试不存在 |
| `EXAM_002` | 不在考试时间内 |
| `EXAM_003` | 考试次数已用完 |
| `EXAM_004` | 答卷已提交 |
| `FILE_001` | 文件不存在 |
| `FILE_002` | 文件访问无权限 |
| `APPROVAL_001` | 审批单不存在 |
| `APPROVAL_002` | 审批状态不允许操作 |

## 7. 鉴权与权限规范

### 7.1 登录态

- 登录成功后返回 `accessToken`。
- 前端后续请求通过 `Authorization: Bearer {accessToken}` 携带。
- 网关负责基础 Token 校验。
- 服务内部通过用户上下文读取 `userId`、`roleCodes`、`permissionCodes`、`dataScope`。

### 7.2 权限校验

权限分为：

- 菜单权限。
- 按钮权限。
- 接口权限。
- 数据权限。

示例：

| 操作 | 权限码 |
| --- | --- |
| 课程列表 | `course:item:list` |
| 新增课程 | `course:item:create` |
| 编辑课程 | `course:item:update` |
| 提交课程审批 | `course:item:submitApproval` |
| 人工阅卷 | `exam:marking:mark` |

### 7.3 数据权限

| 角色 | 数据范围 |
| --- | --- |
| 学员 | 仅本人学习、考试、证书、消息 |
| 讲师 | 本人创建或被分配的课程、题目、阅卷任务 |
| 培训管理员 | 培训业务数据，是否按部门隔离待确认 |
| 系统管理员 | 全部系统数据 |

## 8. 幂等规范

以下接口必须具备幂等能力：

- 登录可选。
- 文件上传完成回调。
- 学习心跳。
- 答案自动保存。
- 考试交卷。
- 自动阅卷。
- 证书发放。
- 培训计划任务生成。
- 消息发送。
- 报表导出任务创建。

幂等方式：

- 客户端传 `X-Idempotency-Key`。
- 服务端基于业务唯一键约束。
- 消息消费使用事件 ID 去重。
- 状态机限制重复流转。

## 9. 高频接口规范

### 9.1 学习心跳

- 上报频率建议 15 到 30 秒。
- 接口只做轻量校验和进度合并。
- 优先写 Redis。
- 异步批量落库。
- 响应体保持最小。

### 9.2 视频播放鉴权

- 每次播放前请求鉴权接口。
- 返回短时有效播放地址。
- 返回动态水印配置。
- 不直接返回源文件永久地址。

### 9.3 考试答案保存

- 必须支持重复保存。
- 每道题答案按 `attemptId + questionId` 覆盖保存。
- 提交后禁止继续保存。
- 需要处理断线重连。

## 10. 文件上传与访问规范

### 10.1 上传流程

1. 前端请求创建上传任务。
2. 后端创建 `file_upload_task`，默认返回 MinIO 签名直传地址或分片签名地址。
3. 前端直接上传到对象存储；小文件或受限环境可退回后端中转。
4. 前端通知上传完成。
5. 后端校验上传任务、分片和文件哈希，生成 `file_object` 记录。
6. 视频文件进入转码队列。

### 10.2 文件访问

- 私有文件必须通过鉴权接口获取临时访问地址。
- 课程文档预览需要校验课程可见范围。
- 视频播放需要校验课程学习权限。
- 管理端下载需要校验资源管理权限。

## 11. 核心接口清单

以下接口包含 P0 核心接口和少量 P1 预留接口。P1 预留接口会在对应章节注明，后续可进一步拆成 OpenAPI 文件。

## 12. 认证与当前用户接口

| 方法 | 路径 | 说明 | 权限 |
| --- | --- | --- | --- |
| `POST` | `/api/auth/login` | 账号密码登录 | 公开 |
| `POST` | `/api/auth/logout` | 退出登录 | 登录 |
| `GET` | `/api/auth/captcha` | 获取验证码 | 公开 |
| `GET` | `/api/auth/current-user` | 当前用户信息 | 登录 |
| `GET` | `/api/auth/current-user/menus` | 当前用户菜单 | 登录 |
| `GET` | `/api/auth/current-user/permissions` | 当前用户权限码 | 登录 |
| `POST` | `/api/auth/password/change` | 修改密码 | 登录 |

### 12.1 登录请求示例

```json
{
  "username": "admin",
  "password": "******",
  "captchaId": "cap-001",
  "captchaCode": "a8k2"
}
```

### 12.2 登录响应示例

```json
{
  "accessToken": "jwt-token",
  "tokenType": "Bearer",
  "expiresIn": 7200,
  "user": {
    "id": "10001",
    "realName": "系统管理员",
    "roleCodes": ["system_admin"]
  }
}
```

## 13. 系统管理接口

### 13.1 用户与组织

| 方法 | 路径 | 说明 | 权限 |
| --- | --- | --- | --- |
| `GET` | `/api/admin/system/departments/tree` | 部门树 | `system:dept:list` |
| `POST` | `/api/admin/system/departments` | 新增部门 | `system:dept:create` |
| `PUT` | `/api/admin/system/departments/{deptId}` | 编辑部门 | `system:dept:update` |
| `DELETE` | `/api/admin/system/departments/{deptId}` | 删除部门 | `system:dept:delete` |
| `GET` | `/api/admin/system/users` | 用户分页 | `system:user:list` |
| `POST` | `/api/admin/system/users` | 新增用户 | `system:user:create` |
| `GET` | `/api/admin/system/users/{userId}` | 用户详情 | `system:user:view` |
| `PUT` | `/api/admin/system/users/{userId}` | 编辑用户 | `system:user:update` |
| `PATCH` | `/api/admin/system/users/{userId}/status` | 启用禁用用户 | `system:user:update` |
| `POST` | `/api/admin/system/users/import` | 批量导入用户 | `system:user:import` |
| `POST` | `/api/admin/system/users/export` | 导出用户 | `system:user:export` |

用户管理接口约束：

- 用户、部门、角色等 19 位主键在管理端接口中按字符串传输，避免前端 JavaScript 数字精度丢失。
- 用户导入第一版采用 CSV，必填表头支持 `username/账号`、`realName/姓名`、`password/密码`，可选表头支持 `deptId/部门ID`、`deptCode/部门编码`、`employeeNo/工号`、`mobile/手机号`、`email/邮箱`、`userType/用户类型`、`status/状态`。
- 新增用户按 `userType` 自动赋默认角色：`learner` 对应学员，`instructor` 对应讲师，`admin` 对应培训管理员；完整用户角色授权由后续角色权限功能承接。

### 13.2 角色权限

| 方法 | 路径 | 说明 | 权限 |
| --- | --- | --- | --- |
| `GET` | `/api/admin/system/roles` | 角色分页 | `system:role:list` |
| `POST` | `/api/admin/system/roles` | 新增角色 | `system:role:create` |
| `PUT` | `/api/admin/system/roles/{roleId}` | 编辑角色 | `system:role:update` |
| `DELETE` | `/api/admin/system/roles/{roleId}` | 删除角色 | `system:role:delete` |
| `GET` | `/api/admin/system/menus/tree` | 菜单树 | `system:menu:list` |
| `PUT` | `/api/admin/system/roles/{roleId}/menus` | 分配菜单权限 | `system:role:grant` |
| `PUT` | `/api/admin/system/users/{userId}/roles` | 分配用户角色 | `system:user:grant` |

### 13.3 字典参数

| 方法 | 路径 | 说明 | 权限 |
| --- | --- | --- | --- |
| `GET` | `/api/admin/system/dict-types` | 字典类型分页 | `system:dict:list` |
| `POST` | `/api/admin/system/dict-types` | 新增字典类型 | `system:dict:create` |
| `GET` | `/api/admin/system/dict-items` | 字典项列表 | `system:dict:list` |
| `POST` | `/api/admin/system/dict-items` | 新增字典项 | `system:dict:create` |
| `GET` | `/api/admin/system/configs` | 参数分页 | `system:config:list` |
| `PUT` | `/api/admin/system/configs/{configId}` | 修改参数 | `system:config:update` |

## 14. 审批接口

| 方法 | 路径 | 说明 | 权限 |
| --- | --- | --- | --- |
| `GET` | `/api/admin/approvals/todos` | 我的审批待办 | `approval:todo:list` |
| `GET` | `/api/admin/approvals/instances` | 审批实例分页 | `approval:instance:list` |
| `GET` | `/api/admin/approvals/instances/{instanceId}` | 审批详情 | `approval:instance:view` |
| `POST` | `/api/admin/approvals/instances/{instanceId}/approve` | 审批通过 | `approval:instance:approve` |
| `POST` | `/api/admin/approvals/instances/{instanceId}/reject` | 审批驳回 | `approval:instance:reject` |
| `POST` | `/api/admin/approvals/instances/{instanceId}/withdraw` | 撤回审批 | 登录 |

## 15. 文件与资源接口

### 15.1 文件接口

| 方法 | 路径 | 说明 | 权限 |
| --- | --- | --- | --- |
| `POST` | `/api/admin/files/upload-tasks` | 创建上传任务 | `file:upload:create` |
| `GET` | `/api/admin/files/upload-tasks/{taskId}` | 上传任务详情 | `file:upload:create` |
| `POST` | `/api/admin/files/upload-tasks/{taskId}/parts/{partNo}/sign` | 获取分片上传地址 | `file:upload:create` |
| `POST` | `/api/admin/files/upload-tasks/{taskId}/complete` | 上传完成 | `file:upload:create` |
| `GET` | `/api/admin/files/{fileId}` | 文件详情 | `file:item:view` |
| `GET` | `/api/admin/files/{fileId}/download-url` | 管理端下载地址 | `file:item:download` |
| `GET` | `/api/learner/files/{fileId}/preview-url` | 学员端预览地址 | 登录 |

### 15.2 资源接口

| 方法 | 路径 | 说明 | 权限 |
| --- | --- | --- | --- |
| `GET` | `/api/admin/resources` | 资源分页 | `resource:item:list` |
| `POST` | `/api/admin/resources` | 新增资源 | `resource:item:create` |
| `GET` | `/api/admin/resources/{resourceId}` | 资源详情 | `resource:item:view` |
| `PUT` | `/api/admin/resources/{resourceId}` | 编辑资源 | `resource:item:update` |
| `DELETE` | `/api/admin/resources/{resourceId}` | 删除资源 | `resource:item:delete` |
| `GET` | `/api/admin/resources/videos/{resourceId}/transcode-tasks` | 视频转码任务 | `resource:video:view` |
| `POST` | `/api/admin/resources/videos/{resourceId}/retry-transcode` | 重试转码 | `resource:video:transcode` |
| `GET` | `/api/learner/resources/{resourceId}/play-url` | 获取视频播放地址 | 登录 |

### 15.3 视频播放地址响应示例

```json
{
  "playUrl": "https://internal-minio/play/signature",
  "expiresIn": 600,
  "watermark": {
    "enabled": true,
    "text": "张三 10001 2026-04-25 10:30",
    "opacity": 0.18,
    "position": "random"
  }
}
```

## 16. 课程管理接口

### 16.1 管理端课程接口

| 方法 | 路径 | 说明 | 权限 |
| --- | --- | --- | --- |
| `GET` | `/api/admin/course-categories/tree` | 课程分类树 | `course:category:list` |
| `POST` | `/api/admin/course-categories` | 新增分类 | `course:category:create` |
| `PUT` | `/api/admin/course-categories/{categoryId}` | 编辑分类 | `course:category:update` |
| `GET` | `/api/admin/courses` | 课程分页 | `course:item:list` |
| `POST` | `/api/admin/courses` | 新增课程 | `course:item:create` |
| `GET` | `/api/admin/courses/{courseId}` | 课程详情 | `course:item:view` |
| `PUT` | `/api/admin/courses/{courseId}` | 编辑课程 | `course:item:update` |
| `DELETE` | `/api/admin/courses/{courseId}` | 删除课程 | `course:item:delete` |
| `POST` | `/api/admin/courses/{courseId}/submit-approval` | 提交发布审批 | `course:item:submitApproval` |
| `POST` | `/api/admin/courses/{courseId}/offline` | 下架课程 | `course:item:offline` |
| `POST` | `/api/admin/courses/{courseId}/copy` | 复制课程 | `course:item:create` |

### 16.2 章节接口

| 方法 | 路径 | 说明 | 权限 |
| --- | --- | --- | --- |
| `GET` | `/api/admin/courses/{courseId}/chapters/tree` | 章节树 | `course:chapter:list` |
| `POST` | `/api/admin/courses/{courseId}/chapters` | 新增章节 | `course:chapter:create` |
| `PUT` | `/api/admin/courses/{courseId}/chapters/{chapterId}` | 编辑章节 | `course:chapter:update` |
| `DELETE` | `/api/admin/courses/{courseId}/chapters/{chapterId}` | 删除章节 | `course:chapter:delete` |
| `PUT` | `/api/admin/courses/{courseId}/chapters/sort` | 章节排序 | `course:chapter:update` |
| `POST` | `/api/admin/courses/{courseId}/chapters/{chapterId}/resources` | 绑定资源 | `course:resource:bind` |
| `DELETE` | `/api/admin/courses/{courseId}/chapters/{chapterId}/resources/{resourceId}` | 解绑资源 | `course:resource:unbind` |

### 16.3 学员端课程接口

| 方法 | 路径 | 说明 | 权限 |
| --- | --- | --- | --- |
| `GET` | `/api/learner/courses` | 可学习课程列表 | 登录 |
| `GET` | `/api/learner/courses/{courseId}` | 学员课程详情 | 登录 |
| `GET` | `/api/learner/courses/{courseId}/chapters` | 学员课程章节 | 登录 |
| `POST` | `/api/learner/courses/{courseId}/favorite` | 收藏课程 | 登录 |
| `DELETE` | `/api/learner/courses/{courseId}/favorite` | 取消收藏 | 登录 |
| `POST` | `/api/learner/courses/{courseId}/reviews` | 课程评价 | 登录 |

## 17. 在线学习接口

| 方法 | 路径 | 说明 | 权限 |
| --- | --- | --- | --- |
| `GET` | `/api/learner/learning/home` | 学员首页 | 登录 |
| `GET` | `/api/learner/learning/recent` | 最近学习 | 登录 |
| `GET` | `/api/learner/learning/progress` | 我的学习进度 | 登录 |
| `GET` | `/api/learner/learning/courses/{courseId}/progress` | 指定课程进度 | 登录 |
| `POST` | `/api/learner/learning/progress/heartbeat` | 学习心跳 | 登录 |
| `POST` | `/api/learner/learning/resources/{resourceId}/complete` | 手动完成资源 | 登录 |
| `GET` | `/api/learner/learning/records` | 学习记录 | 登录 |
| `GET` | `/api/learner/learning/archive` | 学习档案 | 登录 |
| `GET` | `/api/learner/learning/notes` | 学习笔记列表 | 登录 |
| `POST` | `/api/learner/learning/notes` | 新增学习笔记 | 登录 |
| `PUT` | `/api/learner/learning/notes/{noteId}` | 编辑学习笔记 | 登录 |
| `DELETE` | `/api/learner/learning/notes/{noteId}` | 删除学习笔记 | 登录 |

### 17.1 学习心跳请求示例

```json
{
  "courseId": "20001",
  "chapterId": "30001",
  "resourceId": "40001",
  "eventType": "heartbeat",
  "position": 328,
  "durationSeconds": 20,
  "progressPercent": 42.5
}
```

### 17.2 学习心跳响应示例

```json
{
  "accepted": true,
  "completeStatus": "learning",
  "progressPercent": 42.5
}
```

## 18. 培训计划接口

### 18.1 管理端接口

| 方法 | 路径 | 说明 | 权限 |
| --- | --- | --- | --- |
| `GET` | `/api/admin/training/plans` | 培训计划分页 | `training:plan:list` |
| `POST` | `/api/admin/training/plans` | 新增培训计划 | `training:plan:create` |
| `GET` | `/api/admin/training/plans/{planId}` | 计划详情 | `training:plan:view` |
| `PUT` | `/api/admin/training/plans/{planId}` | 编辑计划 | `training:plan:update` |
| `POST` | `/api/admin/training/plans/{planId}/publish` | 发布计划 | `training:plan:publish` |
| `POST` | `/api/admin/training/plans/{planId}/pause` | 暂停计划 | `training:plan:pause` |
| `POST` | `/api/admin/training/plans/{planId}/close` | 计划结项 | `training:plan:close` |
| `GET` | `/api/admin/training/plans/{planId}/progress` | 计划进度 | `training:progress:view` |
| `GET` | `/api/admin/training/tasks` | 培训任务分页 | `training:task:list` |
| `POST` | `/api/admin/training/tasks/{taskId}/remind` | 提醒学员 | `training:task:remind` |

### 18.2 学员端接口

| 方法 | 路径 | 说明 | 权限 |
| --- | --- | --- | --- |
| `GET` | `/api/learner/training/tasks` | 我的培训任务 | 登录 |
| `GET` | `/api/learner/training/tasks/{taskId}` | 任务详情 | 登录 |
| `GET` | `/api/learner/training/plans/{planId}` | 培训计划详情 | 登录 |

## 19. 题库与考试接口

### 19.1 题库接口

| 方法 | 路径 | 说明 | 权限 |
| --- | --- | --- | --- |
| `GET` | `/api/admin/exam/question-categories/tree` | 题库分类树 | `exam:questionCategory:list` |
| `POST` | `/api/admin/exam/question-categories` | 新增题库分类 | `exam:questionCategory:create` |
| `GET` | `/api/admin/exam/questions` | 题目分页 | `exam:question:list` |
| `POST` | `/api/admin/exam/questions` | 新增题目 | `exam:question:create` |
| `GET` | `/api/admin/exam/questions/{questionId}` | 题目详情 | `exam:question:view` |
| `PUT` | `/api/admin/exam/questions/{questionId}` | 编辑题目 | `exam:question:update` |
| `DELETE` | `/api/admin/exam/questions/{questionId}` | 删除题目 | `exam:question:delete` |
| `POST` | `/api/admin/exam/questions/import` | 批量导入题目 | `exam:question:import` |

### 19.2 试卷接口

| 方法 | 路径 | 说明 | 权限 |
| --- | --- | --- | --- |
| `GET` | `/api/admin/exam/papers` | 试卷分页 | `exam:paper:list` |
| `POST` | `/api/admin/exam/papers` | 新增试卷 | `exam:paper:create` |
| `GET` | `/api/admin/exam/papers/{paperId}` | 试卷详情 | `exam:paper:view` |
| `PUT` | `/api/admin/exam/papers/{paperId}` | 编辑试卷 | `exam:paper:update` |
| `DELETE` | `/api/admin/exam/papers/{paperId}` | 删除试卷 | `exam:paper:delete` |
| `POST` | `/api/admin/exam/papers/{paperId}/preview` | 预览试卷 | `exam:paper:view` |

### 19.3 考试管理接口

| 方法 | 路径 | 说明 | 权限 |
| --- | --- | --- | --- |
| `GET` | `/api/admin/exam/arrangements` | 考试安排分页 | `exam:arrangement:list` |
| `POST` | `/api/admin/exam/arrangements` | 新增考试安排 | `exam:arrangement:create` |
| `GET` | `/api/admin/exam/arrangements/{examId}` | 考试安排详情 | `exam:arrangement:view` |
| `PUT` | `/api/admin/exam/arrangements/{examId}` | 编辑考试安排 | `exam:arrangement:update` |
| `POST` | `/api/admin/exam/arrangements/{examId}/submit-approval` | 提交考试审批 | `exam:arrangement:submitApproval` |
| `POST` | `/api/admin/exam/arrangements/{examId}/close` | 关闭考试 | `exam:arrangement:close` |
| `GET` | `/api/admin/exam/arrangements/{examId}/candidates` | 考试人员 | `exam:candidate:list` |
| `GET` | `/api/admin/exam/results` | 成绩分页 | `exam:result:list` |
| `POST` | `/api/admin/exam/results/export` | 导出成绩 | `exam:result:export` |

### 19.4 学员考试接口

| 方法 | 路径 | 说明 | 权限 |
| --- | --- | --- | --- |
| `GET` | `/api/learner/exams` | 我的考试列表 | 登录 |
| `GET` | `/api/learner/exams/{examId}` | 考试详情 | 登录 |
| `POST` | `/api/learner/exams/{examId}/start` | 开始考试 | 登录 |
| `GET` | `/api/learner/exam-attempts/{attemptId}` | 获取答卷 | 登录 |
| `POST` | `/api/learner/exam-attempts/{attemptId}/answers` | 保存答案 | 登录 |
| `POST` | `/api/learner/exam-attempts/{attemptId}/submit` | 提交答卷 | 登录 |
| `POST` | `/api/learner/exam-attempts/{attemptId}/switch-screen` | 记录切屏 | 登录 |
| `GET` | `/api/learner/exam-attempts/{attemptId}/result` | 考试结果 | 登录 |
| `GET` | `/api/learner/wrong-questions` | 错题本 | 登录 |

### 19.5 保存答案请求示例

```json
{
  "questionId": "90001",
  "answerContent": {
    "selectedOptions": ["A", "C"],
    "text": ""
  }
}
```

## 20. 阅卷接口

| 方法 | 路径 | 说明 | 权限 |
| --- | --- | --- | --- |
| `GET` | `/api/admin/exam/marking/tasks` | 阅卷任务分页 | `exam:marking:list` |
| `GET` | `/api/admin/exam/marking/tasks/{attemptId}` | 阅卷详情 | `exam:marking:view` |
| `POST` | `/api/admin/exam/marking/tasks/{attemptId}/answers/{answerId}/mark` | 单题评分 | `exam:marking:mark` |
| `POST` | `/api/admin/exam/marking/tasks/{attemptId}/complete` | 完成阅卷 | `exam:marking:complete` |

## 21. 证书学分接口

### 21.1 管理端接口

| 方法 | 路径 | 说明 | 权限 |
| --- | --- | --- | --- |
| `GET` | `/api/admin/cert/templates` | 证书模板分页 | `cert:template:list` |
| `POST` | `/api/admin/cert/templates` | 新增证书模板 | `cert:template:create` |
| `PUT` | `/api/admin/cert/templates/{templateId}` | 编辑证书模板 | `cert:template:update` |
| `GET` | `/api/admin/cert/rules` | 发证规则分页 | `cert:rule:list` |
| `POST` | `/api/admin/cert/rules` | 新增发证规则 | `cert:rule:create` |
| `GET` | `/api/admin/cert/issues` | 证书发放分页 | `cert:issue:list` |
| `POST` | `/api/admin/cert/issues` | 手动发证 | `cert:issue:create` |
| `POST` | `/api/admin/cert/issues/{issueId}/submit-approval` | 提交发证审批 | `cert:issue:submitApproval` |
| `GET` | `/api/admin/credits/rules` | 学分规则分页 | `credit:rule:list` |
| `POST` | `/api/admin/credits/rules` | 新增学分规则 | `credit:rule:create` |
| `GET` | `/api/admin/credits/records` | 学分记录分页 | `credit:record:list` |

### 21.2 学员端接口

| 方法 | 路径 | 说明 | 权限 |
| --- | --- | --- | --- |
| `GET` | `/api/learner/certificates` | 我的证书 | 登录 |
| `GET` | `/api/learner/certificates/{certId}` | 证书详情 | 登录 |
| `GET` | `/api/learner/certificates/{certId}/download-url` | 证书下载地址 | 登录 |
| `GET` | `/api/learner/credits` | 我的学分汇总 | 登录 |
| `GET` | `/api/learner/credits/records` | 我的学分明细 | 登录 |

## 22. 直播与线下课程接口

本节接口为 P1 完整能力预留。P0 仅要求培训计划内容类型和资源类型可扩展，不要求实现直播报名、观看记录、线下签到等闭环。

### 22.1 管理端接口

| 方法 | 路径 | 说明 | 权限 |
| --- | --- | --- | --- |
| `GET` | `/api/admin/live/courses` | 直播课程分页 | `live:course:list` |
| `POST` | `/api/admin/live/courses` | 新增直播课程 | `live:course:create` |
| `PUT` | `/api/admin/live/courses/{liveId}` | 编辑直播课程 | `live:course:update` |
| `GET` | `/api/admin/offline/sessions` | 线下场次分页 | `offline:session:list` |
| `POST` | `/api/admin/offline/sessions` | 新增线下场次 | `offline:session:create` |
| `GET` | `/api/admin/offline/checkins` | 签到记录 | `offline:checkin:list` |
| `POST` | `/api/admin/offline/checkins/manual` | 手动签到 | `offline:checkin:create` |

### 22.2 学员端接口

| 方法 | 路径 | 说明 | 权限 |
| --- | --- | --- | --- |
| `GET` | `/api/learner/live/courses` | 我的直播课程 | 登录 |
| `GET` | `/api/learner/live/courses/{liveId}` | 直播详情 | 登录 |
| `POST` | `/api/learner/live/courses/{liveId}/join` | 进入直播 | 登录 |
| `GET` | `/api/learner/offline/sessions` | 我的线下课程 | 登录 |
| `POST` | `/api/learner/offline/sessions/{sessionId}/checkin` | 线下签到 | 登录 |

## 23. 消息通知接口

### 23.1 管理端接口

| 方法 | 路径 | 说明 | 权限 |
| --- | --- | --- | --- |
| `GET` | `/api/admin/messages/templates` | 消息模板分页 | `message:template:list` |
| `POST` | `/api/admin/messages/templates` | 新增消息模板 | `message:template:create` |
| `PUT` | `/api/admin/messages/templates/{templateId}` | 编辑消息模板 | `message:template:update` |
| `GET` | `/api/admin/messages/tasks` | 发送任务分页 | `message:task:list` |
| `GET` | `/api/admin/messages/records` | 发送记录分页 | `message:record:list` |
| `POST` | `/api/admin/messages/tasks` | 手动发送消息 | `message:task:create` |

### 23.2 学员端接口

| 方法 | 路径 | 说明 | 权限 |
| --- | --- | --- | --- |
| `GET` | `/api/learner/messages` | 我的站内信 | 登录 |
| `GET` | `/api/learner/messages/unread-count` | 未读数量 | 登录 |
| `PATCH` | `/api/learner/messages/{messageId}/read` | 标记已读 | 登录 |
| `PATCH` | `/api/learner/messages/read-all` | 全部已读 | 登录 |

## 24. 统计报表接口

| 方法 | 路径 | 说明 | 权限 |
| --- | --- | --- | --- |
| `GET` | `/api/admin/reports/overview` | 学习概览 | `report:overview:view` |
| `GET` | `/api/admin/reports/courses` | 课程统计 | `report:course:view` |
| `GET` | `/api/admin/reports/training` | 培训计划统计 | `report:training:view` |
| `GET` | `/api/admin/reports/exams` | 考试统计 | `report:exam:view` |
| `GET` | `/api/admin/reports/certificates` | 证书学分统计 | `report:cert:view` |
| `GET` | `/api/admin/reports/learners` | 员工学习档案统计 | `report:learner:view` |
| `POST` | `/api/admin/reports/export-tasks` | 创建导出任务 | `report:export:create` |
| `GET` | `/api/admin/reports/export-tasks` | 导出任务分页 | `report:export:list` |
| `GET` | `/api/admin/reports/export-tasks/{taskId}/download-url` | 获取导出文件地址 | `report:export:download` |

## 25. 运维审计接口

| 方法 | 路径 | 说明 | 权限 |
| --- | --- | --- | --- |
| `GET` | `/api/admin/audit/login-logs` | 登录日志 | `audit:login:list` |
| `GET` | `/api/admin/audit/operation-logs` | 操作日志 | `audit:operation:list` |
| `GET` | `/api/admin/audit/security-logs` | 安全审计日志 | `audit:security:list` |
| `GET` | `/api/admin/ops/health` | 健康检查 | `ops:health:view` |
| `GET` | `/api/admin/ops/transcode-tasks` | 转码任务 | `ops:transcode:list` |

## 26. 内部服务接口

内部接口不直接暴露给前端。

| 方法 | 路径 | 说明 | 调用方 |
| --- | --- | --- | --- |
| `GET` | `/internal/system/users/{userId}` | 获取用户基础信息 | 各业务服务 |
| `POST` | `/internal/approval/instances` | 创建审批实例 | course、exam、certificate |
| `POST` | `/internal/messages/tasks` | 创建消息任务 | 各业务服务 |
| `POST` | `/internal/cert/rules/match` | 匹配发证规则 | learning、exam、training |
| `POST` | `/internal/reports/events` | 上报统计事件 | 各业务服务 |
| `POST` | `/internal/files/play-url` | 生成播放地址 | resource、learning |

## 27. 接口优先级

### 27.1 第一批联调接口

- 登录。
- 当前用户。
- 菜单权限。
- 用户组织。
- 角色权限。
- 文件上传。
- 资源管理。
- 课程分类。
- 课程管理。
- 课程章节。
- 课程发布审批。
- 学员课程列表。
- 学员课程详情。
- 视频播放地址。
- 学习心跳。

### 27.2 第二批联调接口

- 培训计划。
- 培训任务。
- 题库。
- 试卷。
- 考试安排。
- 学员考试。
- 答案保存。
- 交卷。
- 阅卷。
- 成绩。

### 27.3 第三批联调接口

- 证书模板。
- 发证规则。
- 证书发放审批。
- 学分。
- 消息通知。
- 统计报表。
- 导出任务。
- 日志审计。

## 28. 待细化事项

- 是否引入 OpenAPI 自动生成前端请求类型。
- 同时考试人数峰值。
- 培训管理员是否按部门做数据权限隔离。
- 文件分片大小、上传任务过期时间和失败重试次数默认值。
- 视频播放是否需要 HLS 切片。
- 文档预览采用 LibreOffice 转 PDF 还是独立预览服务。
