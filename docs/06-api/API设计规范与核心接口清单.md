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
