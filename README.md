# 企业培训系统真实需求、设计与原型交付包

本交付包是可直接进入开发前评审的完整内容，不是空模板。已根据你确认的信息重新生成：10w+ 员工、1w+ 同时在线学习、5000+ 同时在线考试、SCORM 第一版支持、workflow 审批、考试监考、部门级数据权限、外部通知通道逻辑预留。

## 快速入口

- 原型入口：`docs/prototype/index.html`
- PRD：`docs/01-requirements/PRD.md`
- 功能地图：`docs/01-requirements/功能地图.md`
- 信息架构：`docs/02-product-design/信息架构与菜单结构.md`
- 业务流程：`docs/02-product-design/核心业务流程设计.md`
- 架构设计：`docs/04-architecture/SpringCloud微服务架构设计.md`
- 数据库设计：`docs/05-database/数据库概念模型与核心表设计.md`
- OpenAPI：`docs/06-api/openapi.yaml`
- 测试计划：`docs/08-test/测试计划.md`
- 上线清单：`docs/09-ops/上线检查清单.md`

## 仍需确认

1. 第一版上线时间、试点范围、验收负责人。
2. 培训管理员“本部门”是否包含下级部门。文档默认支持配置。
3. 过程截屏是否要求桌面级屏幕共享。浏览器无法无感截取完整桌面。
4. 工作流引擎最终选型。本文档按 BPMN workflow-service 抽象设计。
