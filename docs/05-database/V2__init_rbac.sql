-- 企业培训系统 RBAC 菜单权限初始化脚本
-- 对应任务：M1-RBAC-006
-- 说明：
-- 1. 本脚本面向已有 Roncoo 库的渐进升级，尽量保留旧字段和旧表。
-- 2. 对生产已有库执行前，建议 DBA 先在备份库验证，再按实际 MySQL 版本拆分执行。
-- 3. 当前代码仍使用 sys_menu_role/sys_role_user，目标脚本同时补 sys_role_menu/sys_user_role 过渡表。

DELIMITER $$

DROP PROCEDURE IF EXISTS add_column_if_missing $$
CREATE PROCEDURE add_column_if_missing(
  IN p_table_name VARCHAR(128),
  IN p_column_name VARCHAR(128),
  IN p_column_definition VARCHAR(1000)
)
BEGIN
  IF NOT EXISTS (
    SELECT 1
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = p_table_name
      AND COLUMN_NAME = p_column_name
  ) THEN
    SET @sql = CONCAT('ALTER TABLE ', p_table_name, ' ADD COLUMN ', p_column_definition);
    PREPARE stmt FROM @sql;
    EXECUTE stmt;
    DEALLOCATE PREPARE stmt;
  END IF;
END $$

DROP PROCEDURE IF EXISTS add_index_if_missing $$
CREATE PROCEDURE add_index_if_missing(
  IN p_table_name VARCHAR(128),
  IN p_index_name VARCHAR(128),
  IN p_index_definition VARCHAR(1000)
)
BEGIN
  IF NOT EXISTS (
    SELECT 1
    FROM information_schema.STATISTICS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = p_table_name
      AND INDEX_NAME = p_index_name
  ) THEN
    SET @sql = CONCAT('ALTER TABLE ', p_table_name, ' ADD ', p_index_definition);
    PREPARE stmt FROM @sql;
    EXECUTE stmt;
    DEALLOCATE PREPARE stmt;
  END IF;
END $$

DELIMITER ;

-- 1. 角色表企业字段
CALL add_column_if_missing('sys_role', 'role_code', 'role_code VARCHAR(64) DEFAULT NULL COMMENT ''角色编码''');
CALL add_column_if_missing('sys_role', 'role_type', 'role_type VARCHAR(32) DEFAULT NULL COMMENT ''角色类型''');
CALL add_column_if_missing('sys_role', 'data_scope', 'data_scope VARCHAR(32) NOT NULL DEFAULT ''ALL'' COMMENT ''数据范围：ALL/DEPT/DEPT_AND_CHILD/SELF/CUSTOM''');
CALL add_column_if_missing('sys_role', 'include_children', 'include_children TINYINT NOT NULL DEFAULT 1 COMMENT ''是否包含下级部门''');
CALL add_column_if_missing('sys_role', 'is_system', 'is_system TINYINT NOT NULL DEFAULT 0 COMMENT ''是否系统内置角色''');
CALL add_column_if_missing('sys_role', 'status', 'status VARCHAR(32) NOT NULL DEFAULT ''ACTIVE'' COMMENT ''统一状态''');
CALL add_column_if_missing('sys_role', 'created_at', 'created_at DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT ''创建时间''');
CALL add_column_if_missing('sys_role', 'updated_at', 'updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT ''更新时间''');
CALL add_column_if_missing('sys_role', 'created_by', 'created_by BIGINT DEFAULT NULL COMMENT ''创建人''');
CALL add_column_if_missing('sys_role', 'updated_by', 'updated_by BIGINT DEFAULT NULL COMMENT ''更新人''');
CALL add_index_if_missing('sys_role', 'uk_sys_role_code', 'UNIQUE KEY uk_sys_role_code (role_code)');
CALL add_index_if_missing('sys_role', 'idx_sys_role_type_status', 'KEY idx_sys_role_type_status (role_type, status)');

-- 2. 菜单表企业字段
CALL add_column_if_missing('sys_menu', 'menu_code', 'menu_code VARCHAR(128) DEFAULT NULL COMMENT ''菜单编码''');
CALL add_column_if_missing('sys_menu', 'client_type', 'client_type VARCHAR(32) NOT NULL DEFAULT ''ADMIN'' COMMENT ''客户端类型：ADMIN/LEARNER''');
CALL add_column_if_missing('sys_menu', 'route_name', 'route_name VARCHAR(128) DEFAULT NULL COMMENT ''前端路由名''');
CALL add_column_if_missing('sys_menu', 'status', 'status VARCHAR(32) NOT NULL DEFAULT ''ACTIVE'' COMMENT ''统一状态''');
CALL add_column_if_missing('sys_menu', 'created_at', 'created_at DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT ''创建时间''');
CALL add_column_if_missing('sys_menu', 'updated_at', 'updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT ''更新时间''');
CALL add_column_if_missing('sys_menu', 'created_by', 'created_by BIGINT DEFAULT NULL COMMENT ''创建人''');
CALL add_column_if_missing('sys_menu', 'updated_by', 'updated_by BIGINT DEFAULT NULL COMMENT ''更新人''');
CALL add_index_if_missing('sys_menu', 'uk_sys_menu_code', 'UNIQUE KEY uk_sys_menu_code (menu_code)');
CALL add_index_if_missing('sys_menu', 'idx_sys_menu_parent_sort', 'KEY idx_sys_menu_parent_sort (parent_id, sort)');
CALL add_index_if_missing('sys_menu', 'idx_sys_menu_client_status', 'KEY idx_sys_menu_client_status (client_type, status)');

-- 3. 目标角色菜单关联表，保留 sys_menu_role 兼容旧代码
CREATE TABLE IF NOT EXISTS sys_role_menu (
  role_id BIGINT NOT NULL COMMENT '角色ID',
  menu_id BIGINT NOT NULL COMMENT '菜单ID',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '授权时间',
  created_by BIGINT DEFAULT NULL COMMENT '授权人',
  PRIMARY KEY (role_id, menu_id),
  KEY idx_sys_role_menu_menu (menu_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='目标角色菜单关联表';

-- 4. 结构化接口权限表
CREATE TABLE IF NOT EXISTS sys_api_permission (
  id BIGINT NOT NULL COMMENT '主键',
  api_code VARCHAR(128) NOT NULL COMMENT '接口编码',
  api_name VARCHAR(100) NOT NULL COMMENT '接口名称',
  client_type VARCHAR(32) NOT NULL COMMENT '客户端类型：ADMIN/LEARNER/PUBLIC/INTERNAL',
  module_code VARCHAR(64) NOT NULL COMMENT '模块编码',
  permission_code VARCHAR(128) DEFAULT NULL COMMENT '关联权限码',
  menu_code VARCHAR(128) DEFAULT NULL COMMENT '关联菜单编码',
  http_method VARCHAR(16) NOT NULL DEFAULT 'ANY' COMMENT 'HTTP方法',
  path_pattern VARCHAR(255) NOT NULL COMMENT '当前路径模式',
  target_path VARCHAR(255) DEFAULT NULL COMMENT '目标路径',
  auth_required TINYINT NOT NULL DEFAULT 1 COMMENT '是否需要登录',
  public_access TINYINT NOT NULL DEFAULT 0 COMMENT '是否公开访问',
  status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE' COMMENT '状态',
  remark VARCHAR(500) DEFAULT NULL COMMENT '说明',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_sys_api_permission_code (api_code),
  KEY idx_sys_api_permission_client_status (client_type, status),
  KEY idx_sys_api_permission_perm (permission_code),
  KEY idx_sys_api_permission_path (path_pattern, http_method)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='结构化接口权限表';

-- 5. 角色初始化
INSERT INTO sys_role (
  id, gmt_create, gmt_modified, status_id, sort, role_name, remark,
  role_code, role_type, data_scope, include_children, is_system, status, created_at, updated_at
) VALUES
  (1001, NOW(), NOW(), 1, 1, '系统管理员', '系统内置：拥有全部管理权限', 'SYSTEM_ADMIN', 'SYSTEM_ADMIN', 'ALL', 1, 1, 'ACTIVE', NOW(), NOW()),
  (1002, NOW(), NOW(), 1, 2, '培训管理员', '企业培训业务管理员', 'TRAINING_ADMIN', 'TRAINING_ADMIN', 'DEPT_AND_CHILD', 1, 1, 'ACTIVE', NOW(), NOW()),
  (1003, NOW(), NOW(), 1, 3, '讲师', '内部讲师角色', 'LECTURER', 'LECTURER', 'SELF', 0, 1, 'ACTIVE', NOW(), NOW()),
  (1004, NOW(), NOW(), 1, 4, '学员', '企业员工学习角色', 'LEARNER', 'LEARNER', 'SELF', 0, 1, 'ACTIVE', NOW(), NOW()),
  (1005, NOW(), NOW(), 1, 5, '审计员', '审计和只读查看角色', 'AUDITOR', 'AUDITOR', 'ALL', 1, 1, 'ACTIVE', NOW(), NOW()),
  (1006, NOW(), NOW(), 1, 6, '监考员', '考试监考角色', 'PROCTOR', 'PROCTOR', 'DEPT_AND_CHILD', 1, 1, 'ACTIVE', NOW(), NOW())
ON DUPLICATE KEY UPDATE
  role_name = VALUES(role_name),
  role_type = VALUES(role_type),
  data_scope = VALUES(data_scope),
  include_children = VALUES(include_children),
  is_system = VALUES(is_system),
  status = VALUES(status),
  status_id = VALUES(status_id),
  gmt_modified = NOW(),
  updated_at = NOW();

-- 6. 第一版启用的管理端菜单
INSERT INTO sys_menu (
  id, gmt_create, gmt_modified, status_id, sort, parent_id, is_show, menu_type,
  menu_name, menu_icon, path, component, apis, permission, remark,
  menu_code, client_type, route_name, status, created_at, updated_at
) VALUES
  (2000, NOW(), NOW(), 1, 10, 0, 1, 1, '工作台', 'House', NULL, NULL, NULL, NULL, '企业培训工作台', 'admin.dashboard', 'ADMIN', 'AdminDashboard', 'ACTIVE', NOW(), NOW()),
  (2001, NOW(), NOW(), 1, 11, 2000, 1, 2, '运营概览', 'DataLine', '/dashboard', '/dashboard/index.vue', '/system/admin/sys/user/current', 'dashboard:overview:list', NULL, 'admin.dashboard.overview', 'ADMIN', 'AdminDashboardOverview', 'ACTIVE', NOW(), NOW()),
  (2100, NOW(), NOW(), 1, 20, 0, 1, 1, '课程中心', 'Reading', NULL, NULL, NULL, NULL, NULL, 'admin.course', 'ADMIN', 'AdminCourse', 'ACTIVE', NOW(), NOW()),
  (2101, NOW(), NOW(), 1, 21, 2100, 1, 2, '课程分类', NULL, '/course/category', '/course/category/index.vue', '/course/admin/category/list,/course/admin/category/save,/course/admin/category/edit,/course/admin/category/delete,/course/admin/category/sort', 'course:category:list', NULL, 'admin.course.category', 'ADMIN', 'AdminCourseCategory', 'ACTIVE', NOW(), NOW()),
  (2102, NOW(), NOW(), 1, 22, 2100, 1, 2, '课程管理', NULL, '/course/list', '/course/list/index.vue', '/course/admin/course/page,/course/admin/course/save,/course/admin/course/edit,/course/admin/course/delete,/course/admin/course/status', 'course:item:list', NULL, 'admin.course.list', 'ADMIN', 'AdminCourseList', 'ACTIVE', NOW(), NOW()),
  (2103, NOW(), NOW(), 1, 23, 2100, 1, 2, '章节资源', NULL, '/course/chapter', '/course/chapter/index.vue', '/course/admin/chapter/list,/course/admin/chapter/save,/course/admin/chapter/edit,/course/admin/chapter/delete', 'course:chapter:list', NULL, 'admin.course.chapter', 'ADMIN', 'AdminCourseChapter', 'ACTIVE', NOW(), NOW()),
  (2104, NOW(), NOW(), 1, 24, 2100, 1, 2, '学习记录', NULL, '/course/record', '/course/record/index.vue', '/course/admin/user/course/page,/course/admin/user/study/page', 'course:record:list', NULL, 'admin.course.record', 'ADMIN', 'AdminCourseRecord', 'ACTIVE', NOW(), NOW()),
  (2200, NOW(), NOW(), 1, 30, 0, 1, 1, '资源中心', 'FolderOpened', NULL, NULL, NULL, NULL, NULL, 'admin.resource', 'ADMIN', 'AdminResource', 'ACTIVE', NOW(), NOW()),
  (2201, NOW(), NOW(), 1, 31, 2200, 1, 2, '素材库', NULL, '/course/resource', '/course/resource/index.vue', '/course/admin/resource/page,/course/admin/resource/save,/course/admin/resource/edit,/course/admin/resource/delete', 'resource:library:list', NULL, 'admin.resource.library', 'ADMIN', 'AdminResourceLibrary', 'ACTIVE', NOW(), NOW()),
  (2300, NOW(), NOW(), 1, 40, 0, 1, 1, '系统管理', 'Setting', NULL, NULL, NULL, NULL, NULL, 'admin.system', 'ADMIN', 'AdminSystem', 'ACTIVE', NOW(), NOW()),
  (2301, NOW(), NOW(), 1, 41, 2300, 1, 2, '用户管理', NULL, '/system/user', '/system/user/index.vue', '/system/admin/sys/user/page,/system/admin/sys/user/view,/system/admin/sys/user/save,/system/admin/sys/user/edit,/system/admin/sys/user/status,/system/admin/sys/user/delete,/system/admin/sys/user/password,/system/admin/sys/user/import/template,/system/admin/sys/user/import,/system/admin/sys/user/export,/system/admin/sys/role/user/list,/system/admin/sys/role/user/save', 'sys:user:list', NULL, 'admin.system.user', 'ADMIN', 'AdminSystemUser', 'ACTIVE', NOW(), NOW()),
  (2302, NOW(), NOW(), 1, 42, 2300, 1, 2, '部门管理', NULL, '/system/dept', '/system/dept/index.vue', '/system/admin/sys/dept/tree,/system/admin/sys/dept/view,/system/admin/sys/dept/save,/system/admin/sys/dept/edit,/system/admin/sys/dept/status,/system/admin/sys/dept/sort', 'sys:dept:list', NULL, 'admin.system.dept', 'ADMIN', 'AdminSystemDept', 'ACTIVE', NOW(), NOW()),
  (2303, NOW(), NOW(), 1, 43, 2300, 1, 2, '角色管理', NULL, '/system/role', '/system/role/index.vue', '/system/admin/sys/role/page,/system/admin/sys/role/view,/system/admin/sys/role/save,/system/admin/sys/role/edit,/system/admin/sys/role/delete,/system/admin/sys/role/sort,/system/admin/sys/menu/role/list,/system/admin/sys/menu/role/save', 'sys:role:list', NULL, 'admin.system.role', 'ADMIN', 'AdminSystemRole', 'ACTIVE', NOW(), NOW()),
  (2304, NOW(), NOW(), 1, 44, 2300, 1, 2, '菜单管理', NULL, '/system/menu', '/system/menu/index.vue', '/system/admin/sys/menu/list,/system/admin/sys/menu/view,/system/admin/sys/menu/save,/system/admin/sys/menu/edit,/system/admin/sys/menu/delete,/system/admin/sys/menu/sort', 'sys:menu:list', NULL, 'admin.system.menu', 'ADMIN', 'AdminSystemMenu', 'ACTIVE', NOW(), NOW()),
  (2305, NOW(), NOW(), 1, 45, 2300, 1, 2, '参数配置', NULL, '/system/config', '/system/config/index.vue', '/system/admin/sys/config/list,/system/admin/sys/config/edit', 'sys:config:list', NULL, 'admin.system.config', 'ADMIN', 'AdminSystemConfig', 'ACTIVE', NOW(), NOW()),
  (2400, NOW(), NOW(), 1, 50, 0, 1, 1, '运维审计', 'DocumentChecked', NULL, NULL, NULL, NULL, NULL, 'admin.audit', 'ADMIN', 'AdminAudit', 'ACTIVE', NOW(), NOW()),
  (2401, NOW(), NOW(), 1, 51, 2400, 1, 2, '登录日志', NULL, '/users/log', '/users/log/index.vue', '/user/admin/users/log/page', 'audit:login:list', NULL, 'admin.audit.login', 'ADMIN', 'AdminAuditLogin', 'ACTIVE', NOW(), NOW()),
  (2402, NOW(), NOW(), 1, 52, 2400, 1, 2, '操作日志', NULL, '/system/log', '/system/log/index.vue', '/system/admin/sys/log/page', 'audit:operation:list', NULL, 'admin.audit.operation', 'ADMIN', 'AdminAuditOperation', 'ACTIVE', NOW(), NOW())
ON DUPLICATE KEY UPDATE
  menu_name = VALUES(menu_name),
  parent_id = VALUES(parent_id),
  is_show = VALUES(is_show),
  menu_type = VALUES(menu_type),
  path = VALUES(path),
  component = VALUES(component),
  apis = VALUES(apis),
  permission = VALUES(permission),
  client_type = VALUES(client_type),
  route_name = VALUES(route_name),
  status = VALUES(status),
  status_id = VALUES(status_id),
  sort = VALUES(sort),
  gmt_modified = NOW(),
  updated_at = NOW();

-- 7. 第一版系统按钮权限，挂载在对应页面下
INSERT INTO sys_menu (
  id, gmt_create, gmt_modified, status_id, sort, parent_id, is_show, menu_type,
  menu_name, menu_icon, path, component, apis, permission, remark,
  menu_code, client_type, route_name, status, created_at, updated_at
) VALUES
  (3001, NOW(), NOW(), 1, 1, 2301, 0, 3, '用户新增', NULL, NULL, NULL, '/system/admin/sys/user/save', 'sys:user:save', NULL, 'admin.system.user.save', 'ADMIN', NULL, 'ACTIVE', NOW(), NOW()),
  (3002, NOW(), NOW(), 1, 2, 2301, 0, 3, '用户编辑', NULL, NULL, NULL, '/system/admin/sys/user/edit', 'sys:user:edit', NULL, 'admin.system.user.edit', 'ADMIN', NULL, 'ACTIVE', NOW(), NOW()),
  (3003, NOW(), NOW(), 1, 3, 2301, 0, 3, '用户启停', NULL, NULL, NULL, '/system/admin/sys/user/status', 'sys:user:status', NULL, 'admin.system.user.status', 'ADMIN', NULL, 'ACTIVE', NOW(), NOW()),
  (3004, NOW(), NOW(), 1, 4, 2301, 0, 3, '用户删除', NULL, NULL, NULL, '/system/admin/sys/user/delete', 'sys:user:delete', NULL, 'admin.system.user.delete', 'ADMIN', NULL, 'ACTIVE', NOW(), NOW()),
  (3005, NOW(), NOW(), 1, 5, 2301, 0, 3, '重置密码', NULL, NULL, NULL, '/system/admin/sys/user/password', 'sys:user:resetPassword', NULL, 'admin.system.user.resetPassword', 'ADMIN', NULL, 'ACTIVE', NOW(), NOW()),
  (3006, NOW(), NOW(), 1, 6, 2301, 0, 3, '导入模板', NULL, NULL, NULL, '/system/admin/sys/user/import/template', 'sys:user:importTemplate', NULL, 'admin.system.user.importTemplate', 'ADMIN', NULL, 'ACTIVE', NOW(), NOW()),
  (3007, NOW(), NOW(), 1, 7, 2301, 0, 3, '用户导入', NULL, NULL, NULL, '/system/admin/sys/user/import', 'sys:user:import', NULL, 'admin.system.user.import', 'ADMIN', NULL, 'ACTIVE', NOW(), NOW()),
  (3008, NOW(), NOW(), 1, 8, 2301, 0, 3, '用户导出', NULL, NULL, NULL, '/system/admin/sys/user/export', 'sys:user:export', NULL, 'admin.system.user.export', 'ADMIN', NULL, 'ACTIVE', NOW(), NOW()),
  (3009, NOW(), NOW(), 1, 9, 2301, 0, 3, '用户授权', NULL, NULL, NULL, '/system/admin/sys/role/user/list,/system/admin/sys/role/user/save', 'sys:user:role:grant', NULL, 'admin.system.user.roleGrant', 'ADMIN', NULL, 'ACTIVE', NOW(), NOW()),
  (3021, NOW(), NOW(), 1, 1, 2302, 0, 3, '部门新增', NULL, NULL, NULL, '/system/admin/sys/dept/save', 'sys:dept:save', NULL, 'admin.system.dept.save', 'ADMIN', NULL, 'ACTIVE', NOW(), NOW()),
  (3022, NOW(), NOW(), 1, 2, 2302, 0, 3, '部门编辑', NULL, NULL, NULL, '/system/admin/sys/dept/edit', 'sys:dept:edit', NULL, 'admin.system.dept.edit', 'ADMIN', NULL, 'ACTIVE', NOW(), NOW()),
  (3023, NOW(), NOW(), 1, 3, 2302, 0, 3, '部门启停', NULL, NULL, NULL, '/system/admin/sys/dept/status', 'sys:dept:status', NULL, 'admin.system.dept.status', 'ADMIN', NULL, 'ACTIVE', NOW(), NOW()),
  (3024, NOW(), NOW(), 1, 4, 2302, 0, 3, '部门排序', NULL, NULL, NULL, '/system/admin/sys/dept/sort', 'sys:dept:sort', NULL, 'admin.system.dept.sort', 'ADMIN', NULL, 'ACTIVE', NOW(), NOW()),
  (3041, NOW(), NOW(), 1, 1, 2303, 0, 3, '角色新增', NULL, NULL, NULL, '/system/admin/sys/role/save', 'sys:role:save', NULL, 'admin.system.role.save', 'ADMIN', NULL, 'ACTIVE', NOW(), NOW()),
  (3042, NOW(), NOW(), 1, 2, 2303, 0, 3, '角色编辑', NULL, NULL, NULL, '/system/admin/sys/role/edit', 'sys:role:edit', NULL, 'admin.system.role.edit', 'ADMIN', NULL, 'ACTIVE', NOW(), NOW()),
  (3043, NOW(), NOW(), 1, 3, 2303, 0, 3, '角色删除', NULL, NULL, NULL, '/system/admin/sys/role/delete', 'sys:role:delete', NULL, 'admin.system.role.delete', 'ADMIN', NULL, 'ACTIVE', NOW(), NOW()),
  (3044, NOW(), NOW(), 1, 4, 2303, 0, 3, '角色菜单授权', NULL, NULL, NULL, '/system/admin/sys/menu/role/list,/system/admin/sys/menu/role/save', 'sys:role:menu:grant', NULL, 'admin.system.role.menuGrant', 'ADMIN', NULL, 'ACTIVE', NOW(), NOW()),
  (3045, NOW(), NOW(), 1, 5, 2303, 0, 3, '角色启停', NULL, NULL, NULL, '/system/admin/sys/role/status', 'sys:role:status', NULL, 'admin.system.role.status', 'ADMIN', NULL, 'ACTIVE', NOW(), NOW()),
  (3061, NOW(), NOW(), 1, 1, 2304, 0, 3, '菜单新增', NULL, NULL, NULL, '/system/admin/sys/menu/save', 'sys:menu:save', NULL, 'admin.system.menu.save', 'ADMIN', NULL, 'ACTIVE', NOW(), NOW()),
  (3062, NOW(), NOW(), 1, 2, 2304, 0, 3, '菜单编辑', NULL, NULL, NULL, '/system/admin/sys/menu/edit', 'sys:menu:edit', NULL, 'admin.system.menu.edit', 'ADMIN', NULL, 'ACTIVE', NOW(), NOW()),
  (3063, NOW(), NOW(), 1, 3, 2304, 0, 3, '菜单删除', NULL, NULL, NULL, '/system/admin/sys/menu/delete', 'sys:menu:delete', NULL, 'admin.system.menu.delete', 'ADMIN', NULL, 'ACTIVE', NOW(), NOW()),
  (3064, NOW(), NOW(), 1, 4, 2304, 0, 3, '菜单排序', NULL, NULL, NULL, '/system/admin/sys/menu/sort', 'sys:menu:sort', NULL, 'admin.system.menu.sort', 'ADMIN', NULL, 'ACTIVE', NOW(), NOW()),
  (3065, NOW(), NOW(), 1, 5, 2304, 0, 3, '菜单启停', NULL, NULL, NULL, '/system/admin/sys/menu/edit', 'sys:menu:status', NULL, 'admin.system.menu.status', 'ADMIN', NULL, 'ACTIVE', NOW(), NOW())
ON DUPLICATE KEY UPDATE
  menu_name = VALUES(menu_name),
  parent_id = VALUES(parent_id),
  apis = VALUES(apis),
  permission = VALUES(permission),
  client_type = VALUES(client_type),
  status = VALUES(status),
  status_id = VALUES(status_id),
  sort = VALUES(sort),
  gmt_modified = NOW(),
  updated_at = NOW();

-- 8. 学员端目标菜单数据，暂不驱动当前 Nuxt 前端
INSERT INTO sys_menu (
  id, gmt_create, gmt_modified, status_id, sort, parent_id, is_show, menu_type,
  menu_name, menu_icon, path, component, apis, permission, remark,
  menu_code, client_type, route_name, status, created_at, updated_at
) VALUES
  (4001, NOW(), NOW(), 1, 1, 0, 1, 2, '学习首页', NULL, '/', NULL, NULL, NULL, '学员端学习首页', 'learner.home', 'LEARNER', 'LearnerHome', 'ACTIVE', NOW(), NOW()),
  (4002, NOW(), NOW(), 1, 2, 0, 1, 2, '课程中心', NULL, '/course/list', NULL, NULL, NULL, '学员端课程中心', 'learner.course', 'LEARNER', 'LearnerCourse', 'ACTIVE', NOW(), NOW()),
  (4003, NOW(), NOW(), 1, 3, 0, 1, 2, '我的任务', NULL, '/account/tasks', NULL, NULL, NULL, '学员端我的任务', 'learner.task', 'LEARNER', 'LearnerTask', 'DISABLED', NOW(), NOW()),
  (4004, NOW(), NOW(), 1, 4, 0, 1, 2, '考试中心', NULL, '/account/exams', NULL, NULL, NULL, '学员端考试中心', 'learner.exam', 'LEARNER', 'LearnerExam', 'DISABLED', NOW(), NOW()),
  (4005, NOW(), NOW(), 1, 5, 0, 1, 2, '证书学分', NULL, '/account/certificates', NULL, NULL, NULL, '学员端证书学分', 'learner.cert', 'LEARNER', 'LearnerCert', 'DISABLED', NOW(), NOW()),
  (4006, NOW(), NOW(), 1, 6, 0, 1, 2, '学习档案', NULL, '/account/archive', NULL, NULL, NULL, '学员端学习档案', 'learner.archive', 'LEARNER', 'LearnerArchive', 'DISABLED', NOW(), NOW()),
  (4007, NOW(), NOW(), 1, 7, 0, 1, 2, '消息中心', NULL, '/account/messages', NULL, NULL, NULL, '学员端消息中心', 'learner.message', 'LEARNER', 'LearnerMessage', 'DISABLED', NOW(), NOW()),
  (4008, NOW(), NOW(), 1, 8, 0, 1, 2, '个人中心', NULL, '/account/user', NULL, NULL, NULL, '学员端个人中心', 'learner.account', 'LEARNER', 'LearnerAccount', 'ACTIVE', NOW(), NOW())
ON DUPLICATE KEY UPDATE
  menu_name = VALUES(menu_name),
  path = VALUES(path),
  client_type = VALUES(client_type),
  route_name = VALUES(route_name),
  status = VALUES(status),
  sort = VALUES(sort),
  updated_at = NOW();

-- 9. 系统管理员默认授权第一版启用管理端菜单和按钮
INSERT IGNORE INTO sys_menu_role (id, gmt_create, gmt_modified, status_id, sort, menu_id, role_id)
SELECT 900000 + m.id, NOW(), NOW(), 1, m.sort, m.id, 1001
FROM sys_menu m
WHERE m.client_type = 'ADMIN'
  AND m.status = 'ACTIVE';

INSERT IGNORE INTO sys_role_menu (role_id, menu_id, created_at)
SELECT 1001, m.id, NOW()
FROM sys_menu m
WHERE m.client_type = 'ADMIN'
  AND m.status = 'ACTIVE';

-- 10. 结构化接口权限初始化
INSERT INTO sys_api_permission (
  id, api_code, api_name, client_type, module_code, permission_code, menu_code,
  http_method, path_pattern, target_path, auth_required, public_access, status, remark
) VALUES
  (500001, 'sys.user.page', '用户分页', 'ADMIN', 'sys', 'sys:user:list', 'admin.system.user', 'POST', '/system/admin/sys/user/page', '/api/admin/system/users', 1, 0, 'ACTIVE', NULL),
  (500002, 'sys.user.view', '用户详情', 'ADMIN', 'sys', 'sys:user:view', 'admin.system.user', 'POST', '/system/admin/sys/user/view', '/api/admin/system/users/{userId}', 1, 0, 'ACTIVE', NULL),
  (500003, 'sys.user.save', '新增用户', 'ADMIN', 'sys', 'sys:user:save', 'admin.system.user', 'POST', '/system/admin/sys/user/save', '/api/admin/system/users', 1, 0, 'ACTIVE', NULL),
  (500004, 'sys.user.edit', '编辑用户', 'ADMIN', 'sys', 'sys:user:edit', 'admin.system.user', 'PUT', '/system/admin/sys/user/edit', '/api/admin/system/users/{userId}', 1, 0, 'ACTIVE', NULL),
  (500005, 'sys.user.status', '用户启停', 'ADMIN', 'sys', 'sys:user:status', 'admin.system.user', 'PUT', '/system/admin/sys/user/status', '/api/admin/system/users/{userId}/status', 1, 0, 'ACTIVE', NULL),
  (500006, 'sys.user.import', '用户导入', 'ADMIN', 'sys', 'sys:user:import', 'admin.system.user', 'POST', '/system/admin/sys/user/import', '/api/admin/system/users/import', 1, 0, 'ACTIVE', NULL),
  (500007, 'sys.user.export', '用户导出', 'ADMIN', 'sys', 'sys:user:export', 'admin.system.user', 'POST', '/system/admin/sys/user/export', '/api/admin/system/users/export', 1, 0, 'ACTIVE', NULL),
  (500021, 'sys.dept.tree', '部门树', 'ADMIN', 'sys', 'sys:dept:list', 'admin.system.dept', 'GET', '/system/admin/sys/dept/tree', '/api/admin/system/departments/tree', 1, 0, 'ACTIVE', NULL),
  (500022, 'sys.dept.save', '新增部门', 'ADMIN', 'sys', 'sys:dept:save', 'admin.system.dept', 'POST', '/system/admin/sys/dept/save', '/api/admin/system/departments', 1, 0, 'ACTIVE', NULL),
  (500023, 'sys.dept.edit', '编辑部门', 'ADMIN', 'sys', 'sys:dept:edit', 'admin.system.dept', 'PUT', '/system/admin/sys/dept/edit', '/api/admin/system/departments/{deptId}', 1, 0, 'ACTIVE', NULL),
  (500041, 'sys.role.page', '角色分页', 'ADMIN', 'sys', 'sys:role:list', 'admin.system.role', 'POST', '/system/admin/sys/role/page', '/api/admin/system/roles', 1, 0, 'ACTIVE', NULL),
  (500042, 'sys.role.save', '新增角色', 'ADMIN', 'sys', 'sys:role:save', 'admin.system.role', 'POST', '/system/admin/sys/role/save', '/api/admin/system/roles', 1, 0, 'ACTIVE', NULL),
  (500043, 'sys.role.edit', '编辑角色', 'ADMIN', 'sys', 'sys:role:edit', 'admin.system.role', 'PUT', '/system/admin/sys/role/edit', '/api/admin/system/roles/{roleId}', 1, 0, 'ACTIVE', NULL),
  (500044, 'sys.role.menu.save', '角色菜单授权', 'ADMIN', 'sys', 'sys:role:menu:grant', 'admin.system.role', 'POST', '/system/admin/sys/menu/role/save', '/api/admin/system/roles/{roleId}/menus', 1, 0, 'ACTIVE', NULL),
  (500061, 'sys.menu.list', '菜单列表', 'ADMIN', 'sys', 'sys:menu:list', 'admin.system.menu', 'POST', '/system/admin/sys/menu/list', '/api/admin/system/menus', 1, 0, 'ACTIVE', NULL),
  (500062, 'sys.menu.save', '新增菜单', 'ADMIN', 'sys', 'sys:menu:save', 'admin.system.menu', 'POST', '/system/admin/sys/menu/save', '/api/admin/system/menus', 1, 0, 'ACTIVE', NULL),
  (500063, 'sys.menu.edit', '编辑菜单', 'ADMIN', 'sys', 'sys:menu:edit', 'admin.system.menu', 'PUT', '/system/admin/sys/menu/edit', '/api/admin/system/menus/{menuId}', 1, 0, 'ACTIVE', NULL),
  (500101, 'learner.course.search', '学员课程列表', 'LEARNER', 'course', NULL, 'learner.course', 'POST', '/course/api/course/search', '/api/learner/courses', 0, 1, 'ACTIVE', '公开基础课程列表，后续需按员工可见范围过滤'),
  (500102, 'learner.current', '当前学员', 'LEARNER', 'user', NULL, 'learner.account', 'GET', '/user/auth/users/view', '/api/learner/me', 1, 0, 'ACTIVE', '仅返回本人信息'),
  (500103, 'learner.myCourse', '我的课程', 'LEARNER', 'course', NULL, 'learner.account.course', 'POST', '/course/auth/user/course/page', '/api/learner/my-courses', 1, 0, 'ACTIVE', '仅返回本人课程')
ON DUPLICATE KEY UPDATE
  api_name = VALUES(api_name),
  client_type = VALUES(client_type),
  module_code = VALUES(module_code),
  permission_code = VALUES(permission_code),
  menu_code = VALUES(menu_code),
  http_method = VALUES(http_method),
  path_pattern = VALUES(path_pattern),
  target_path = VALUES(target_path),
  auth_required = VALUES(auth_required),
  public_access = VALUES(public_access),
  status = VALUES(status),
  remark = VALUES(remark),
  updated_at = NOW();

DROP PROCEDURE IF EXISTS add_index_if_missing;
DROP PROCEDURE IF EXISTS add_column_if_missing;
