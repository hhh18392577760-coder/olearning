# 企业培训系统 Spring Cloud 微服务架构设计

## 1. 架构目标

本文档用于定义企业培训系统第一版的后端微服务边界、基础设施组件、关键链路和高并发设计策略。

第一版架构目标：

- 支持企业内网部署。
- 支持单租户企业内部使用。
- 支持 `1W+` 同时在线学习人数。
- 支持视频上传、转码、播放鉴权、动态水印。
- 支持课程、培训计划、考试、证书、审批、消息、统计等核心业务。
- 支持后续 H5、小程序、App、SSO、HR 同步、SCORM、xAPI 扩展。

## 2. 技术栈建议

| 类型 | 建议选型 | 说明 |
| --- | --- | --- |
| JDK | Java 17 | Spring Boot 3 生态默认建议 |
| 微服务框架 | Spring Boot + Spring Cloud | 后端主框架 |
| 注册与配置 | Nacos | 注册中心与配置中心 |
| 网关 | Spring Cloud Gateway | 统一入口、鉴权、限流、路由 |
| 认证授权 | Spring Security + JWT | 第一版账号密码登录 |
| 数据访问 | MyBatis-Plus | 适合企业后台 CRUD 与复杂 SQL |
| 数据库 | MySQL 8.x | 第一版主业务库 |
| 缓存 | Redis | 会话、权限、学习进度、热点数据 |
| 消息队列 | RabbitMQ 或 RocketMQ | 异步任务、削峰、通知、转码 |
| 文件存储 | MinIO | 企业内网对象存储 |
| 视频转码 | FFmpeg + 转码 Worker | 内网自建转码能力 |
| 文档预览 | LibreOffice 转 PDF / kkFileView | PDF、PPT、Word 预览 |
| 接口文档 | OpenAPI / Knife4j | 前后端协作 |
| 日志 | Logback + Loki/ELK | 日志采集与检索 |
| 监控 | Prometheus + Grafana + Actuator | 服务健康与指标 |
| 链路追踪 | Micrometer Tracing / OpenTelemetry | 后续排查复杂链路 |

## 3. 总体架构

```mermaid
flowchart TB
  U[Web 学员端 / PC 管理后台] --> N[Nginx]
  N --> G[Gateway Service]

  G --> A[Auth Service]
  G --> S[System Service]
  G --> C[Course Service]
  G --> L[Learning Service]
  G --> T[Training Service]
  G --> E[Exam Service]
  G --> R[Resource Service]
  G --> F[File Service]
  G --> AP[Approval Service]
  G --> CE[Certificate Service]
  G --> M[Message Service]
  G --> REP[Report Service]
  G --> LIVE[Live Offline Service]

  A --> DB[(MySQL)]
  S --> DB
  C --> DB
  L --> DB
  T --> DB
  E --> DB
  R --> DB
  F --> DB
  AP --> DB
  CE --> DB
  M --> DB
  REP --> DB
  LIVE --> DB

  L --> REDIS[(Redis)]
  E --> REDIS
  A --> REDIS
  G --> REDIS

  L --> MQ[(Message Queue)]
  E --> MQ
  F --> MQ
  CE --> MQ
  M --> MQ
  REP --> MQ

  F --> MINIO[(MinIO)]
  R --> MINIO
  F --> W[Transcode Worker]
  W --> MINIO

  subgraph Infra[基础设施]
    NACOS[Nacos]
    MON[Prometheus / Grafana]
    LOG[Loki / ELK]
  end

  G -.注册配置.-> NACOS
  A -.注册配置.-> NACOS
  S -.注册配置.-> NACOS
  C -.注册配置.-> NACOS
```

## 4. 服务拆分

### 4.1 `gateway-service`

职责：

- 统一入口。
- 路由转发。
- 跨域处理。
- Token 校验。
- 黑白名单。
- 限流。
- 请求日志。

关键点：

- 学习心跳、考试保存答案、视频播放鉴权接口需要单独限流策略。
- 后台管理接口和学员端接口建议分路径前缀，例如 `/admin/**`、`/learner/**`。

### 4.2 `auth-service`

职责：

- 登录。
- 退出。
- Token 签发和刷新。
- 密码校验。
- 验证码。
- 登录失败锁定。

第一版：

- 账号密码 + 验证码。
- 暂不做 SSO。

后续预留：

- LDAP / AD。
- 企业微信 / 钉钉。
- OAuth2 / OIDC。

### 4.3 `system-service`

职责：

- 用户管理。
- 部门管理。
- 岗位管理。
- 角色管理。
- 菜单权限。
- 数据字典。
- 系统参数。
- 登录日志、操作日志、审计日志。

说明：

- 第一版角色固定为学员、讲师、培训管理员、系统管理员。
- 部门主管、企业管理员不作为第一版独立角色。

### 4.4 `approval-service`

职责：

- 通用审批实例。
- 审批记录。
- 待办。
- 审批通过/驳回。

第一版审批类型：

- 课程发布审批。
- 考试发布审批。
- 证书发放审批。

边界：

- 第一版不引入复杂工作流引擎。
- 多级审批、会签、转交作为后续增强。

### 4.5 `course-service`

职责：

- 课程分类。
- 课程标签。
- 课程基础信息。
- 章节。
- 课程资源绑定。
- 课程上下架。
- 课程评价。

说明：

- 课程管理是低频管理业务。
- 高频学习进度不放在 `course-service`，拆到 `learning-service`。

### 4.6 `learning-service`

职责：

- 学员课程列表和详情查询。
- 学习进度。
- 学习记录。
- 继续学习。
- 学习笔记。
- 学习档案。
- 学习完成判定。

高并发重点：

- `1W+` 同时在线学习主要压在该服务。
- 学习心跳先写 Redis，再批量落库。
- 学习流水异步写入。
- 课程完成事件通过消息队列发送给培训计划、证书、统计模块。

### 4.7 `resource-service`

职责：

- 素材库。
- 视频资源。
- 文档资源。
- 音频资源。
- 外链资源。
- SCORM 资源预留。
- 资源引用关系。

说明：

- 资源是业务语义层，文件对象本身由 `file-service` 管理。

### 4.8 `file-service`

职责：

- 文件上传。
- 文件下载鉴权。
- 预览地址生成。
- 视频播放地址生成。
- 视频转码任务创建。
- 文件存储配置。

关键点：

- 不直接暴露源文件地址。
- 视频播放地址短时有效。
- 动态水印参数由播放鉴权接口生成。
- 上传和转码解耦，上传完成后通过 MQ 触发转码 Worker。

### 4.9 `training-service`

职责：

- 培训计划。
- 培训对象。
- 培训内容。
- 培训任务生成。
- 任务进度。
- 培训结项。

高并发重点：

- 万人级任务生成需要异步批处理。
- 避免发布计划时长事务锁表。
- 任务提醒通过消息队列交给 `message-service`。

### 4.10 `exam-service`

职责：

- 题库。
- 题目。
- 试卷。
- 随机组卷。
- 考试安排。
- 答卷。
- 答案保存。
- 自动阅卷。
- 人工阅卷。
- 成绩。
- 补考。
- 错题本。

高并发重点：

- 同时考试人数待确认。
- 答题自动保存必须幂等。
- 随机试卷需要生成个人试卷快照。
- 自动交卷需要异步任务兜底。
- 成绩计算和证书联动通过消息队列解耦。

### 4.11 `certificate-service`

职责：

- 证书模板。
- 发证规则。
- 证书发放。
- 证书审批联动。
- 学分规则。
- 学分记录。

说明：

- 监听课程完成、计划完成、考试通过事件。
- 满足规则后生成待发证记录。
- 证书需要审批时走 `approval-service`。

### 4.12 `message-service`

职责：

- 站内信。
- 消息模板。
- 发送任务。
- 发送记录。
- 失败重试。

第一版：

- 站内信为核心。
- 邮件、短信、企业微信、钉钉作为后续渠道预留。

### 4.13 `report-service`

职责：

- 学习统计。
- 课程统计。
- 培训计划统计。
- 考试统计。
- 证书学分统计。
- 报表导出任务。

设计原则：

- 页面统计读取汇总表。
- 大报表异步导出。
- 避免直接扫描学习记录、播放日志、答题记录等大表。

### 4.14 `live-offline-service`

职责：

- 直播课。
- 线下课。
- 报名。
- 签到。
- 回放记录。

落地口径：

- P0 仅保留模块骨架、枚举和接口扩展位。
- 完整直播运营、线下报名签到、回放记录进入 P1。
- 后续直播优先对接成熟第三方会议或直播能力，不自研完整直播流媒体平台。

## 5. 服务依赖关系

```mermaid
flowchart LR
  Auth --> System
  Course --> Resource
  Resource --> File
  Learning --> Course
  Learning --> Resource
  Training --> Course
  Training --> Exam
  Exam --> Approval
  Course --> Approval
  Certificate --> Approval
  Certificate --> Learning
  Certificate --> Exam
  Message --> System
  Report --> Learning
  Report --> Training
  Report --> Exam
  Report --> Certificate
```

原则：

- 管理类服务可同步查询基础数据。
- 高频行为通过事件解耦。
- 跨服务写操作优先采用事件最终一致，不做大范围分布式事务。
- 业务服务只通过接口或事件访问其他服务，不直接访问其他服务的数据表。

## 6. 核心事件设计

| 事件 | 生产服务 | 消费服务 | 用途 |
| --- | --- | --- | --- |
| `CoursePublishedEvent` | course-service | message-service、report-service | 通知和统计 |
| `CourseCompletedEvent` | learning-service | training-service、certificate-service、report-service | 更新计划、发证、统计 |
| `TrainingTaskCompletedEvent` | training-service | certificate-service、report-service | 发证和统计 |
| `ExamPublishedEvent` | exam-service | message-service | 考试通知 |
| `ExamSubmittedEvent` | exam-service | report-service | 统计 |
| `ExamScoredEvent` | exam-service | certificate-service、training-service、report-service | 证书、计划进度、统计 |
| `CertIssuedEvent` | certificate-service | message-service、report-service | 通知和统计 |
| `VideoUploadedEvent` | file-service | transcode-worker | 触发转码 |
| `VideoTranscodedEvent` | transcode-worker | resource-service、message-service | 更新资源状态 |

## 7. 高频链路设计

### 7.1 在线学习链路

```mermaid
sequenceDiagram
  participant Web as Web 学员端
  participant GW as Gateway
  participant L as Learning Service
  participant Redis as Redis
  participant MQ as Message Queue
  participant DB as MySQL

  Web->>GW: 学习心跳
  GW->>L: 转发并鉴权
  L->>Redis: 合并用户资源进度
  L-->>Web: 返回成功
  L->>MQ: 发送学习行为事件
  MQ->>DB: 批量写学习流水
  L->>DB: 定时批量刷新学习进度
```

设计要求：

- 心跳接口必须轻量。
- 心跳上报频率建议 15 到 30 秒。
- 服务端对同一用户、同一资源的进度做合并。
- 课程完成判定可以异步执行，但前端需要能及时看到最新进度。

### 7.2 视频播放链路

```mermaid
sequenceDiagram
  participant Web as Web 学员端
  participant GW as Gateway
  participant F as File Service
  participant MinIO as MinIO

  Web->>GW: 请求播放
  GW->>F: 校验 Token
  F->>F: 校验课程权限和资源权限
  F->>F: 生成动态水印参数
  F->>MinIO: 生成短时有效地址
  F-->>Web: 返回播放地址和水印配置
  Web->>MinIO: 播放视频
```

设计要求：

- 不暴露源文件永久地址。
- 播放地址短时有效。
- 水印使用姓名、工号、部门、时间。
- 播放日志异步记录。

### 7.3 考试答题链路

```mermaid
sequenceDiagram
  participant Web as Web 学员端
  participant GW as Gateway
  participant E as Exam Service
  participant Redis as Redis
  participant DB as MySQL
  participant MQ as Message Queue

  Web->>GW: 开始考试
  GW->>E: 创建答卷
  E->>DB: 生成答卷和试题快照
  E-->>Web: 返回试题
  Web->>E: 自动保存答案
  E->>Redis: 临时保存答案
  E->>DB: 幂等落库答案
  Web->>E: 提交答卷
  E->>DB: 更新答卷状态
  E->>MQ: 发送阅卷和成绩计算任务
```

设计要求：

- 每次保存答案必须幂等。
- 考试开始后题目快照不能变。
- 自动交卷必须有后台任务兜底。
- 答卷提交后不允许继续修改答案。

## 8. 数据一致性策略

| 场景 | 策略 |
| --- | --- |
| 课程发布审批通过后上架 | 本地事务更新审批和课程状态，或审批回调课程服务 |
| 培训计划生成万人任务 | 异步批量生成，任务状态可追踪 |
| 学习完成更新培训进度 | 事件最终一致 |
| 考试通过联动证书 | 事件最终一致 |
| 证书审批通过生成证书 | 本地事务 + 事件通知 |
| 消息通知 | 业务事件驱动，允许失败重试 |
| 报表统计 | 异步汇总，允许分钟级延迟 |

原则：

- 用户提交、考试交卷、证书发放等核心写操作要幂等。
- 跨服务操作尽量通过事件最终一致。
- 必要时引入业务状态机，避免状态乱跳。

## 9. 缓存设计

| 缓存内容 | Key 建议 | 过期策略 |
| --- | --- | --- |
| 登录 Token | `auth:token:{tokenId}` | 跟随 Token 过期 |
| 用户权限 | `auth:perm:{userId}` | 权限变更时清理 |
| 菜单路由 | `system:menu:{userId}` | 权限变更时清理 |
| 学习进度热数据 | `learning:progress:{userId}:{resourceId}` | 定时落库后延长或清理 |
| 视频播放签名 | `file:play:{token}` | 短时过期 |
| 考试答题临时数据 | `exam:answer:{attemptId}` | 考试结束后延迟清理 |
| 防切屏计数 | `exam:switch:{attemptId}` | 考试结束后清理 |
| 验证码 | `captcha:{uuid}` | 5 分钟 |

## 10. 限流与降级

### 10.1 网关限流

建议按接口类型配置不同限流：

- 登录接口：按 IP 和账号限流。
- 学习心跳：按用户和资源限流。
- 视频播放鉴权：按用户和资源限流。
- 考试保存答案：按答卷限流。
- 报表导出：按用户和报表类型限流。

### 10.2 降级策略

- 报表导出高峰时排队，不阻塞核心学习。
- 消息通知失败可重试，不影响主流程。
- 学习流水写入失败时保留 Redis 热数据并重试。
- 视频转码失败不影响其他课程资源。

## 11. 安全架构

### 11.1 认证授权

- JWT 作为访问令牌。
- Refresh Token 可选。
- 网关校验 Token。
- 服务内部通过用户上下文获取用户 ID、角色、数据范围。
- 所有管理端接口校验菜单或按钮权限。
- 所有学员端接口校验资源可见范围和本人数据范围。

### 11.2 数据安全

- 密码使用强哈希算法。
- 敏感字段脱敏展示。
- 文件下载必须鉴权。
- 视频播放地址短时有效。
- 关键操作记录审计日志。
- 导出任务记录导出人、导出条件、导出时间。

### 11.3 视频安全

- 防下载：签名 URL、短时过期、防盗链、不暴露源文件。
- 水印：动态用户水印。
- 防录屏：Web 无法绝对阻止，采用动态水印、审计追溯和异常行为检测。

## 12. 部署架构

```mermaid
flowchart TB
  subgraph Client[企业内网用户]
    Browser[浏览器]
  end

  subgraph DMZ[内网访问层]
    Nginx[Nginx]
    Gateway[Gateway 集群]
  end

  subgraph App[应用服务层]
    Auth[Auth Service]
    System[System Service]
    Course[Course Service]
    Learning[Learning Service]
    Exam[Exam Service]
    Other[其他业务服务]
    Worker[转码/导出 Worker]
  end

  subgraph Data[数据与中间件层]
    MySQL[(MySQL 主从或集群)]
    Redis[(Redis)]
    MQ[(Message Queue)]
    MinIO[(MinIO)]
    Nacos[(Nacos)]
  end

  Browser --> Nginx --> Gateway
  Gateway --> Auth
  Gateway --> System
  Gateway --> Course
  Gateway --> Learning
  Gateway --> Exam
  Gateway --> Other
  Worker --> MQ
  Auth --> MySQL
  Learning --> Redis
  Learning --> MySQL
  Exam --> Redis
  Exam --> MySQL
  Other --> MySQL
  Other --> MQ
  Other --> MinIO
```

部署建议：

- `gateway-service` 至少 2 个实例。
- `learning-service` 按在线学习并发水平水平扩容。
- `file-service` 和转码 Worker 分离部署。
- `exam-service` 在集中考试时单独扩容。
- MySQL、Redis、MinIO、MQ 需要企业内网高可用方案。

## 13. 可观测性

### 13.1 关键指标

- 在线用户数。
- 学习心跳 QPS。
- 学习进度落库延迟。
- 视频播放鉴权 QPS。
- 视频转码队列长度。
- 考试保存答案 QPS。
- 自动交卷任务积压数。
- 消息发送成功率。
- 报表导出耗时。
- 接口 P95 / P99 响应时间。

### 13.2 日志要求

- 网关访问日志。
- 登录日志。
- 操作日志。
- 审批日志。
- 考试行为日志。
- 视频访问日志。
- 转码任务日志。
- 异步任务日志。

## 14. 工程结构建议

后端建议目录：

```text
code/backend
  olearning-dependencies
  olearning-common
    common-core
    common-web
    common-security
    common-datasource
    common-redis
    common-mq
    common-file
  olearning-gateway
  olearning-auth
  olearning-system
  olearning-approval
  olearning-course
  olearning-learning
  olearning-resource
  olearning-file
  olearning-training
  olearning-exam
  olearning-certificate
  olearning-message
  olearning-report
  olearning-live-offline    # P1 完整能力预留，P0 可只建模块骨架
  olearning-worker
```

公共模块职责：

- `common-core`：通用模型、枚举、工具。
- `common-web`：统一响应、异常处理、分页。
- `common-security`：用户上下文、权限注解、Token 工具。
- `common-datasource`：MyBatis、审计字段、数据权限。
- `common-redis`：Redis 工具和缓存封装。
- `common-mq`：事件模型和消息封装。
- `common-file`：文件元数据、签名、存储接口。

## 15. 第一版落地顺序

建议按以下顺序实现：

1. 基础设施：Nacos、MySQL、Redis、MinIO、MQ。
2. 公共模块和网关。
3. 认证、用户组织、角色权限。
4. 文件上传、资源管理、视频转码基础能力。
5. 课程管理和课程发布审批。
6. 学习中心、学习进度、学习记录。
7. 培训计划和任务生成。
8. 题库、试卷、考试、阅卷、成绩。
9. 证书学分。
10. 消息通知。
11. 统计报表和导出。
12. 监控、日志、压测、部署脚本。

## 16. 待确认事项

- 企业员工总规模。
- 同时考试人数峰值。
- 企业内网是否已有 Nacos、Redis、MQ、MinIO 或等价基础设施。
- 数据库是否指定 MySQL。
- 直播是否已有企业标准平台。
- 是否需要等保相关安全基线。
- 第一版是否采用 Docker Compose、Kubernetes，还是传统服务器部署。
