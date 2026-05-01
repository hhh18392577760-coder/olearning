# SCORM 设计

## 1. 支持范围

第一版支持 SCORM 1.2 基础能力：ZIP 上传、manifest 解析、SCO 启动、Runtime API、学习状态/分数/时长/书签/挂起数据记录。SCORM 2004 Sequencing 进入 P1。

## 2. Runtime API

LMSInitialize、LMSFinish、LMSGetValue、LMSSetValue、LMSCommit、LMSGetLastError、LMSGetErrorString、LMSGetDiagnostic。

## 3. 数据模型

| Key | 说明 |
| --- | --- |
| cmi.core.lesson_status | not attempted、incomplete、completed、passed、failed |
| cmi.core.score.raw | 分数 |
| cmi.core.lesson_location | 书签 |
| cmi.suspend_data | 挂起数据 |
| cmi.core.session_time | 本次时长 |
| cmi.core.total_time | 累计时长 |

## 4. 启动流程

```mermaid
sequenceDiagram
  participant Web as 学员端
  participant SC as scorm-service
  participant DB as DB
  Web->>SC: 创建/获取registration
  SC->>DB: 校验课程权限
  SC-->>Web: 返回launchUrl和runtime配置
  Web->>SC: LMSInitialize
  Web->>SC: LMSCommit
  SC->>DB: 保存运行数据
```
