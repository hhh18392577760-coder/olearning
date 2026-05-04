# AGENTS.md

本文件是 `D:\mydata\project\Olearning` 项目的协作规则。后续 AI 助手、开发者或自动化脚本在本仓库内工作时，必须优先遵守本文档。

## 1. 项目定位

本项目目标是基于已下载的 Roncoo 开源教育项目，结合 `docs/` 中的企业培训系统需求与设计文档，逐步重构升级为企业内部培训系统。

当前项目由两部分组成：

- `docs/`：企业培训系统的需求、产品、架构、数据库、API、测试、运维、原型和开发计划文档，是后续重构升级的决策依据。
- `code/`：已下载的 Roncoo 开源项目源码，只作为升级重构的现有工程基座和可复用代码来源，不代表目标企业培训系统已经完成。

后续开发必须按照 `docs/` 下的需求文档、设计文档和开发计划，对 `code/` 中的开源项目进行改造、替换、扩展和下线无关能力。

不要把 `docs/` 中的目标架构误认为已经完成的代码，也不要把 `code/` 中开源项目的现状误认为最终需求。任何任务状态必须以实际文件、实际代码、实际命令结果为准。

## 1.1 `docs/` 与 `code/` 的关系

工作时必须保持以下判断：

- `docs/` 定义“要做什么、做到什么程度、先做什么、验收什么”。
- `code/` 提供“当前有什么源码、哪些可以复用、哪些需要改造、哪些必须下线”。
- 开发计划以 `docs/07-development/重构升级任务拆解与状态台账.md` 为主线。
- 开源项目中的在线教育、公开售课、支付订单、公开注册等能力，不自动进入第一版企业培训系统范围。
- 任何代码改造都要能追溯到需求、设计、开发计划或任务台账中的明确依据。
- 如果需求文档与开源源码冲突，先以 `docs/` 的目标需求为准，再设计兼容、迁移或重构方案。

## 2. 当前代码结构

```text
Olearning/
├── docs/
│   ├── 00-project/
│   ├── 01-requirements/
│   ├── 02-product-design/
│   ├── 03-ui/
│   ├── 04-architecture/
│   ├── 05-database/
│   ├── 06-api/
│   ├── 07-development/
│   ├── 08-test/
│   ├── 09-ops/
│   └── prototype/
└── code/
    ├── backend/
    │   └── roncoo-education/
    │       ├── roncoo-education-common/
    │       ├── roncoo-education-feign/
    │       ├── roncoo-education-gateway/
    │       └── roncoo-education-service/
    └── frontend/
        ├── admin/roncoo-education-admin/
        └── web/roncoo-education-web/
```

后端基线：

- 路径：`code/backend/roncoo-education`
- 技术：Java 17、Spring Boot、Spring Cloud、Spring Cloud Alibaba、Nacos、MyBatis、Druid
- 主要模块：`common`、`feign`、`gateway`、`service-system`、`service-user`、`service-course`

管理端基线：

- 路径：`code/frontend/admin/roncoo-education-admin`
- 技术：Vue 3、Vite 6、Element Plus、Pinia、Axios

学员端基线：

- 路径：`code/frontend/web/roncoo-education-web`
- 技术：Nuxt 3、Vue 3、Element Plus、Axios

## 3. 需求与任务依据

开发前必须优先查看以下文档：

- `docs/当前工作进度与剩余任务.md`
- `docs/07-development/重构升级任务拆解与状态台账.md`
- `docs/07-development/开源项目重构升级计划.md`
- `docs/07-development/开源项目改造映射表.md`
- `docs/07-development/第一版不做清单与开发口径.md`
- `docs/01-requirements/需求确认与范围说明.md`
- `docs/01-requirements/PRD.md`
- `docs/02-product-design/信息架构与菜单结构.md`
- `docs/06-api/API设计规范与核心接口清单.md`

任务推进原则：

1. 先核对任务台账，再选择下一个可执行任务。
2. 不要跳过依赖任务直接做后续业务模块。
3. 每完成一项任务，必须同步更新任务状态文档。
4. 设计文档完成只能标记为设计类交付，不能报告为代码已实现。
5. 如果代码、文档和实际运行结果不一致，以实际代码和可验证命令结果为准，并更新文档说明差异。

## 4. 状态记录规则

任务状态以 `docs/07-development/重构升级任务拆解与状态台账.md` 为主记录。

允许使用的状态：

- `已完成`：必须能指向具体代码、文档、命令输出、接口、页面或构建结果。
- `进行中`：已经开始但未达到验收标准，必须说明当前卡点或下一步。
- `待开始`：尚未进入实现。
- `待确认`：依赖产品、技术、部署或第三方选型确认。
- `阻塞`：当前环境或前置依赖导致无法继续，必须记录阻塞原因和解除条件。
- `废弃/不做`：明确不纳入第一版或不再执行，必须有范围依据。

禁止把“已有需求描述”当作“已完成实现”。

## 5. Git 管理规则

当前仓库已经使用 Git 管理，并推送到 GitHub：

- 当前远程：`https://github.com/hhh18392577760-coder/olearning.git`
- 当前主分支：`master`

常规提交流程：

```powershell
git status
git add .
git commit -m "type: message"
git push
```

提交要求：

- 提交前必须执行 `git status`，确认本次变更范围。
- 不要提交 `node_modules/`、`target/`、`dist/`、`.nuxt/`、`.output/` 等生成物。
- 不要把密钥、Token、密码、真实生产配置提交入库。
- 若修改 API、DDL、任务状态或运行方式，必须同步更新相关文档。
- 如果工作区存在用户或其他工具产生的无关变更，不要回滚，不要覆盖，先识别差异再处理。

当前环境中直接执行 HTTPS Git 命令可能遇到 Windows `schannel` 凭据问题。必要时可使用单次命令参数：

```powershell
git -c http.sslBackend=openssl fetch
git -c http.sslBackend=openssl push
```

## 6. 文件删除安全规则

禁止批量删除文件或目录。

不要使用：

- `del /s`
- `rd /s`
- `rmdir /s`
- `Remove-Item -Recurse`
- `rm -rg`
- `rm -rf`

需要删除文件时，只能一次删除一个明确路径的文件，例如：

```powershell
Remove-Item "D:\mydata\project\Olearning\path\to\file.txt"
```

如果需要批量删除文件，应停止操作，并让用户手动确认或手动删除。

## 7. 开发约束

后端：

- 使用 Java 17。
- 保持现有 Roncoo 多模块结构，优先在现有模块中渐进改造，避免一开始大拆大改。
- Controller 只做参数校验、登录上下文获取和响应封装，业务规则放在业务层。
- 新接口应逐步向目标 API 规范靠拢，兼容策略参考 `docs/07-development/API路径策略决策建议.md`。
- 响应结构、错误码和异常处理参考 `docs/07-development/统一响应结构策略决策建议.md`。
- 登录、Token、验证码、锁定、密码策略必须参考 `docs/07-development/` 下对应设计文档。
- 不记录明文密码、Token、考试答案、敏感个人信息到日志。

管理端：

- 使用现有 Vue 3 + Vite + Element Plus 基线。
- 菜单和页面必须参考企业培训系统信息架构，不继续强化公开售课、支付、订单等第一版不做能力。
- API 封装统一处理 Token、错误提示、登录过期和请求追踪信息。
- 按钮、菜单、路由必须考虑权限控制。

学员端：

- 使用现有 Nuxt 3 + Vue 3 基线。
- 重构方向是企业员工学习端，不是公开课程商城。
- 第一版不做公开注册、公开售课、支付、订单闭环。
- 学习、考试、证书、学分等页面必须围绕企业内部培训场景设计。

## 8. 构建与验证

后端常用路径：

```powershell
cd D:\mydata\project\Olearning\code\backend\roncoo-education
```

后端构建前确认 JDK 17。若本机默认 Maven 使用 JDK 8，需要显式设置 `JAVA_HOME` 到 JDK 17。

管理端常用路径：

```powershell
cd D:\mydata\project\Olearning\code\frontend\admin\roncoo-education-admin
npm run build
```

学员端常用路径：

```powershell
cd D:\mydata\project\Olearning\code\frontend\web\roncoo-education-web
npm run build
```

验证原则：

- 能跑构建就跑构建。
- 能做接口 smoke test 就做接口 smoke test。
- 如果环境缺 Nacos、MySQL、Redis、MinIO、MQ 等依赖，必须明确说明验证缺口。
- 不要把未验证内容说成已通过。

## 9. 文档同步规则

以下变更必须同步文档：

- 新增或修改任务状态。
- 新增或修改接口、请求字段、响应结构、错误码。
- 新增或修改数据库表、字段、索引、迁移脚本。
- 修改前端菜单、路由、页面入口。
- 修改构建、启动、部署、环境变量。
- 发现当前文档与代码不一致。

优先同步：

- `docs/07-development/重构升级任务拆解与状态台账.md`
- `docs/当前工作进度与剩余任务.md`
- 对应领域文档，例如 API、数据库、架构、测试或运维文档。

## 10. 工作方式

每次处理开发任务时，按以下顺序执行：

1. 查看当前 Git 状态。
2. 查看任务台账和当前进度文档。
3. 明确本次只处理的任务 ID 和验收标准。
4. 阅读相关代码和需求文档。
5. 做最小必要改动。
6. 执行可行的构建、测试或静态检查。
7. 更新任务状态和相关文档。
8. 再次查看 Git 状态。
9. 需要时提交并推送。

如果用户只说“继续”，默认从任务台账中选择下一个依赖最靠前、最能推动项目进入可运行闭环的任务。

## 11. 禁止事项

- 禁止批量删除文件或目录。
- 禁止擅自回滚用户已有变更。
- 禁止把设计完成说成代码完成。
- 禁止绕开 `docs/` 中的第一版范围约束做无关功能。
- 禁止无依据新增 SaaS、多租户、移动端、公开商城等范围外能力。
- 禁止为了短期通过构建而删除关键业务代码。
- 禁止提交密钥、Token、真实账号密码、生产连接串。
- 禁止在不说明验证缺口的情况下报告“全部完成”。
