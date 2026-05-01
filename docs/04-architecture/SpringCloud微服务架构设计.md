# Spring Cloud 微服务架构设计

## 1. 架构目标

支持企业内网部署、单租户、10w+ 员工、1w+ 同时在线学习、5000+ 同时考试、视频转码与播放鉴权、SCORM 1.2、workflow 审批、考试监考、部门级数据权限。

## 2. 技术栈

| 类型 | 选型 |
| --- | --- |
| JDK | Java 17 |
| 微服务 | Spring Boot + Spring Cloud |
| 注册配置 | Nacos |
| 网关 | Spring Cloud Gateway |
| 认证 | Spring Security + JWT |
| ORM | MyBatis-Plus |
| 数据库 | MySQL 8.x |
| 缓存 | Redis |
| 消息队列 | RabbitMQ/RocketMQ |
| 文件存储 | MinIO |
| 视频转码 | FFmpeg + Worker |
| 文档预览 | LibreOffice 转 PDF / kkFileView |
| 工作流 | BPMN 工作流引擎封装到 workflow-service |
| 监控 | Prometheus + Grafana + Actuator |

## 3. 总体架构

```mermaid
flowchart TB
  U[管理后台/学员端] --> N[Nginx]
  N --> G[Gateway]
  G --> A[auth-service]
  G --> S[system-service]
  G --> W[workflow-service]
  G --> C[course-service]
  G --> R[resource-service]
  G --> F[file-service]
  G --> SC[scorm-service]
  G --> L[learning-service]
  G --> T[training-service]
  G --> E[exam-service]
  G --> P[proctoring-service]
  G --> CE[certificate-service]
  G --> M[message-service]
  G --> REP[report-service]
  DB[(MySQL)]:::db
  Redis[(Redis)]:::db
  MQ[(MQ)]:::db
  MinIO[(MinIO)]:::db
  A --> DB
  S --> DB
  W --> DB
  C --> DB
  SC --> DB
  L --> Redis
  E --> Redis
  P --> Redis
  F --> MinIO
  SC --> MinIO
  P --> MinIO
  L --> MQ
  E --> MQ
  CE --> MQ
  M --> MQ
```

## 4. 服务职责

| 服务 | 职责 |
| --- | --- |
| gateway-service | 路由、鉴权、限流、跨域、日志 |
| auth-service | 登录、退出、Token、验证码、密码策略 |
| system-service | 用户、部门、角色、菜单、字典、参数、日志、数据权限 |
| workflow-service | 流程定义、实例、任务、会签、转交、加签、回调 |
| file-service | 上传、下载鉴权、预览、播放 URL、转码任务 |
| resource-service | 素材库、资源语义、视频/文档/SCORM 资源 |
| scorm-service | 包解析、SCO、Runtime API、运行数据 |
| course-service | 课程、章节、资源绑定、上下架 |
| learning-service | 学习进度、心跳、记录、档案 |
| training-service | 培训计划、任务生成、进度、结项 |
| exam-service | 题库、试卷、考试、答卷、阅卷、成绩 |
| proctoring-service | 设备检测、人脸核验、拍照、监考事件 |
| certificate-service | 证书模板、规则、发证、学分 |
| message-service | 模板、站内信、发送任务、外部通道适配 |
| report-service | 汇总统计、异步导出 |
