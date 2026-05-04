# DDL 脚本说明

## 文件

- `schema_v1_core.sql`：V1.0 核心 DDL 摘要。
- `V1__init_system.sql`：系统组织权限初始化脚本，覆盖 `sys_dept`、`sys_post`、`sys_grade`、兼容扩展后的 `sys_user`、角色数据范围和讲师资料扩展。
- `V2__init_rbac.sql`：角色菜单权限初始化脚本，覆盖 `sys_role` 企业字段、`sys_menu` 企业字段、`sys_role_menu`、`sys_api_permission`、第一版角色、管理端/学员端菜单、按钮权限和结构化接口权限种子数据。

## 建议拆分

```text
V1__init_system.sql
V2__init_rbac.sql
V3__init_workflow.sql
V4__init_file_resource_scorm.sql
V5__init_course_learning.sql
V6__init_training.sql
V7__init_exam_proctoring.sql
V8__init_certificate_credit.sql
V9__init_message_report_audit.sql
V10__init_seed_data.sql
```

当前已先落地 `V1__init_system.sql` 和 `V2__init_rbac.sql`，后续脚本按模块继续补齐。

## DBA 复核点

- `V1__init_system.sql` 在已有 Roncoo 库执行前，需要根据实际表结构拆分为 `ALTER TABLE` 增量脚本，避免重复建表或字段冲突。
- `V2__init_rbac.sql` 使用 `information_schema` 辅助过程补字段和索引；执行前需确认数据库用户具备 `CREATE PROCEDURE`、`ALTER TABLE`、`CREATE TABLE`、`INSERT` 权限。
- `V2__init_rbac.sql` 同时保留 Roncoo 旧 `sys_menu_role/sys_role_user` 和目标 `sys_role_menu/sys_user_role` 过渡口径；代码完全迁移前不要删除旧表。
- `sys_user` 当前保留 Roncoo 旧字段和目标字段并存，统一用户代码改造完成后再评估旧字段迁移和下线。
- `sys_role_user` 与 `sys_user_role` 当前按双表过渡处理，后续 RBAC 改造时需要确定最终唯一关联表。
- 学习流水、视频日志、监考事件分区。
- 5000+ 考试下 exam_answer upsert 性能。
- SCORM runtime_data 字段长度。
- 监考图片保留期和归档。
- 报表汇总表设计。
