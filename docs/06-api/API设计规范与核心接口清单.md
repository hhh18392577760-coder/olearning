# API 设计规范与核心接口清单

## 1. 总体规范

- 认证：`/api/auth/**`
- 管理端：`/api/admin/**`
- 学员端：`/api/learner/**`
- 内部服务：`/internal/**`
- ID 统一字符串。
- 写接口按需传 `X-Idempotency-Key`。
- 文件、视频、SCORM、监考图片访问必须鉴权。

## 2. 统一响应

```json
{
  "code": "0",
  "message": "success",
  "data": {},
  "requestId": "req-202604260001",
  "timestamp": "2026-04-26T10:00:00+08:00"
}
```

## 3. 核心接口

| 模块 | 方法 | 路径 | 说明 |
| --- | --- | --- | --- |
| 认证 | POST | `/api/auth/login` | 登录 |
| 当前用户 | GET | `/api/auth/current-user` | 当前用户 |
| 部门 | GET | `/api/admin/system/departments/tree` | 部门树 |
| 用户 | GET/POST | `/api/admin/system/users` | 用户分页/新增 |
| 角色 | PUT | `/api/admin/system/roles/{roleId}/dept-scope` | 分配数据范围 |
| 工作流 | POST | `/api/admin/workflow/instances` | 发起流程 |
| 工作流 | GET | `/api/admin/workflow/tasks/todo` | 我的待办 |
| 工作流 | POST | `/api/admin/workflow/tasks/{taskId}/approve` | 审批通过 |
| 工作流 | POST | `/api/admin/workflow/tasks/{taskId}/reject` | 审批驳回 |
| 文件 | POST | `/api/admin/files/upload-tasks` | 创建上传任务 |
| 资源 | GET/POST | `/api/admin/resources` | 资源列表/新增 |
| 视频 | GET | `/api/learner/resources/{resourceId}/play-url` | 播放地址 |
| SCORM | POST | `/api/admin/scorm/packages` | 上传解析 SCORM |
| SCORM | GET | `/api/admin/scorm/packages/{packageId}/scos` | SCO 列表 |
| SCORM | POST | `/api/learner/scorm/registrations` | 获取注册 |
| SCORM | GET | `/api/learner/scorm/registrations/{registrationId}/launch` | 启动 SCO |
| SCORM | POST | `/api/learner/scorm/runtime/commit` | Runtime Commit |
| 课程 | GET/POST | `/api/admin/courses` | 课程列表/新增 |
| 课程 | POST | `/api/admin/courses/{courseId}/submit-approval` | 提交课程审批 |
| 学习 | POST | `/api/learner/learning/progress/heartbeat` | 学习心跳 |
| 培训计划 | GET/POST | `/api/admin/training/plans` | 计划列表/新增 |
| 考试 | GET/POST | `/api/admin/exam/arrangements` | 考试安排 |
| 考试 | POST | `/api/learner/exams/{examId}/precheck` | 设备预检 |
| 监考 | POST | `/api/learner/exams/{examId}/face-verify` | 人脸核验 |
| 考试 | POST | `/api/learner/exams/{examId}/start` | 开始考试 |
| 答案 | POST | `/api/learner/exam-attempts/{attemptId}/answers` | 保存答案 |
| 监考 | POST | `/api/learner/exam-attempts/{attemptId}/proctor-events` | 上报事件 |
| 监考 | POST | `/api/learner/exam-attempts/{attemptId}/captures` | 上传快照 |
| 证书 | POST | `/api/admin/cert/issues/{issueId}/submit-approval` | 发证审批 |
| 报表 | POST | `/api/admin/reports/export-tasks` | 创建导出 |

## 4. 当前兼容实现接口

在 API 路径策略正式确认前，代码改造按“双轨过渡”口径推进：优先在 Roncoo 现有服务路径下落地能力，同时在本文保留目标路径。

### 4.1 部门管理

| 能力 | 当前实现 | 目标路径 | 状态 |
| --- | --- | --- | --- |
| 部门树 | `GET /system/admin/sys/dept/tree` | `GET /api/admin/system/departments/tree` | 已实现当前路径 |
| 部门详情 | `POST /system/admin/sys/dept/view` | `GET /api/admin/system/departments/{deptId}` | 已实现当前路径 |
| 新增部门 | `POST /system/admin/sys/dept/save` | `POST /api/admin/system/departments` | 已实现当前路径 |
| 编辑部门 | `PUT /system/admin/sys/dept/edit` | `PUT /api/admin/system/departments/{deptId}` | 已实现当前路径 |
| 部门启停 | `PUT /system/admin/sys/dept/status` | `PUT /api/admin/system/departments/{deptId}/status` | 已实现当前路径 |
| 部门排序 | `PUT /system/admin/sys/dept/sort` | `PUT /api/admin/system/departments/sort` | 已实现当前路径 |

### 4.2 用户管理

| 能力 | 当前实现 | 目标路径 | 状态 |
| --- | --- | --- | --- |
| 用户分页 | `POST /system/admin/sys/user/page` | `GET /api/admin/system/users` | 已扩展当前路径 |
| 新增用户 | `POST /system/admin/sys/user/save` | `POST /api/admin/system/users` | 已扩展当前路径 |
| 编辑用户 | `PUT /system/admin/sys/user/edit` | `PUT /api/admin/system/users/{userId}` | 已扩展当前路径 |
| 用户启停 | `PUT /system/admin/sys/user/status` | `PUT /api/admin/system/users/{userId}/status` | 已实现当前路径 |
| 用户导入模板 | `GET /system/admin/sys/user/import/template` | `GET /api/admin/system/users/import-template` | 已实现当前路径 |
| 用户批量导入 | `POST /system/admin/sys/user/import` | `POST /api/admin/system/users/import` | 已实现当前路径 |
| 用户导出 | `POST /system/admin/sys/user/export` | `GET /api/admin/system/users/export` | 已实现当前路径 |

当前用户分页请求兼容旧字段，并新增以下企业培训筛选字段：

| 字段 | 说明 |
| --- | --- |
| `keyword` | 模糊匹配用户名、员工号、姓名、手机号 |
| `mobile` | 手机号精确匹配 |
| `username` | 用户名精确匹配 |
| `employeeNo` | 员工号精确匹配 |
| `realName` | 姓名模糊匹配 |
| `deptId` | 部门 ID |
| `postId` | 岗位 ID |
| `gradeId` | 职级 ID |
| `status` | 统一状态：`ACTIVE`、`DISABLED`、`LOCKED`、`RESIGNED`、`PENDING` |
| `statusId` | Roncoo 旧状态：`1` 正常，`2` 禁用 |
| `roleId` | 角色 ID |

当前用户分页响应在旧字段基础上新增：

| 字段 | 说明 |
| --- | --- |
| `username` | 用户名 |
| `employeeNo` | 员工号 |
| `email` | 邮箱 |
| `deptId`、`deptName` | 部门 |
| `postId`、`postName` | 岗位 |
| `gradeId`、`gradeName` | 职级 |
| `status` | 统一状态 |
| `userType` | 用户类型 |

运行前提：当前扩展 SQL 依赖 `docs/05-database/V1__init_system.sql` 中的组织用户字段和 `sys_dept`、`sys_post`、`sys_grade` 表。

当前新增/编辑用户请求兼容旧字段，并新增：

| 字段 | 说明 |
| --- | --- |
| `username` | 用户名；新增时不传则默认使用手机号 |
| `employeeNo` | 员工号；新增时不传则默认使用手机号 |
| `email` | 邮箱，填写时唯一 |
| `deptId` | 部门 ID |
| `postId` | 岗位 ID |
| `gradeId` | 职级 ID |
| `userType` | 用户类型；不传默认 `EMPLOYEE` |
| `status` | 统一状态；新增时不传默认 `ACTIVE` |

新增/编辑校验：

- 手机号、用户名、员工号必须唯一。
- 邮箱填写时必须唯一。
- `status` 只能取 `ACTIVE`、`DISABLED`、`LOCKED`、`RESIGNED`、`PENDING`。
- 当前实现保持 Roncoo 旧 `statusId` 兼容，`ACTIVE` 映射为 `1`，其他状态映射为 `2`。

当前用户导入说明：

- 模板下载返回 `.xlsx` 文件，首行字段为：用户名、员工号、手机号、姓名、邮箱、部门ID、岗位ID、职级ID、用户类型、状态、备注、初始密码。
- 导入接口使用 `multipart/form-data`，文件字段名为 `file`。
- 必填字段：手机号、姓名；用户名和员工号为空时默认使用手机号；用户类型为空时默认 `EMPLOYEE`；状态为空时默认 `ACTIVE`；初始密码为空时默认 `Aa123456`。
- 校验规则：手机号、用户名、员工号、邮箱必须在库内和文件内唯一；状态只能取 `ACTIVE/DISABLED/LOCKED/RESIGNED/PENDING`。
- 返回 `totalCount/successCount/failCount/success/errors`；存在错误行时不入库，`errors` 返回行号、关键字段和错误原因。

当前用户导出说明：

- 导出接口请求体沿用用户分页筛选字段，导出行集与 `/system/admin/sys/user/page` 查询口径一致。
- 返回 `.xlsx` 文件，字段为：用户ID、用户名、员工号、手机号、姓名、邮箱、部门、岗位、职级、用户类型、状态、首次登录、最后登录时间、创建时间、备注。
- 导出结果不包含密码哈希、密码盐、Token、验证码、锁定凭据等敏感字段。
- 当前导出依赖已有接口权限控制和列表筛选条件，不额外扩大查询范围；部门数据权限模型将在 `M1-DATA-001` 后继续收敛。
