# DDL 脚本说明

## 文件

- `schema_v1_core.sql`：V1.0 核心 DDL 摘要。

## 建议拆分

```text
V1__init_system.sql
V2__init_workflow.sql
V3__init_file_resource_scorm.sql
V4__init_course_learning.sql
V5__init_training.sql
V6__init_exam_proctoring.sql
V7__init_certificate_credit.sql
V8__init_message_report_audit.sql
V9__init_seed_data.sql
```

## DBA 复核点

- 学习流水、视频日志、监考事件分区。
- 5000+ 考试下 exam_answer upsert 性能。
- SCORM runtime_data 字段长度。
- 监考图片保留期和归档。
- 报表汇总表设计。
