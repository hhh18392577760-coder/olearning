-- 企业培训系统 V1.0 系统组织权限初始化脚本
-- 对应任务：M1-ORG-005
-- 适用范围：MySQL 8.x
-- 执行口径：
-- 1. 本脚本为组织用户与权限基础结构脚本，后续业务表脚本继续分拆。
-- 2. sys_user 保留 Roncoo 当前代码依赖的旧字段，同时补充企业培训目标字段。
-- 3. 若在已有 Roncoo 库上执行，请先备份，再按实际已存在字段拆分为 ALTER 脚本。

CREATE TABLE IF NOT EXISTS sys_dept (
  id BIGINT NOT NULL COMMENT '主键',
  parent_id BIGINT NOT NULL DEFAULT 0 COMMENT '父部门ID，根部门为0',
  ancestors VARCHAR(512) NOT NULL DEFAULT '0' COMMENT '祖先链，例如0,100,200',
  dept_code VARCHAR(64) NOT NULL COMMENT '部门编码',
  dept_name VARCHAR(100) NOT NULL COMMENT '部门名称',
  dept_full_name VARCHAR(255) DEFAULT NULL COMMENT '部门全路径名称',
  leader_user_id BIGINT DEFAULT NULL COMMENT '部门负责人用户ID',
  sort_no INT NOT NULL DEFAULT 0 COMMENT '排序号',
  status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE' COMMENT '状态：ACTIVE、DISABLED',
  remark VARCHAR(500) DEFAULT NULL COMMENT '备注',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  created_by BIGINT DEFAULT NULL COMMENT '创建人',
  updated_by BIGINT DEFAULT NULL COMMENT '更新人',
  deleted TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0否，1是',
  PRIMARY KEY (id),
  UNIQUE KEY uk_sys_dept_code (dept_code),
  KEY idx_sys_dept_parent_sort (parent_id, sort_no),
  KEY idx_sys_dept_status (status),
  KEY idx_sys_dept_leader (leader_user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='部门表';

CREATE TABLE IF NOT EXISTS sys_post (
  id BIGINT NOT NULL COMMENT '主键',
  post_code VARCHAR(64) NOT NULL COMMENT '岗位编码',
  post_name VARCHAR(100) NOT NULL COMMENT '岗位名称',
  post_category VARCHAR(64) DEFAULT NULL COMMENT '岗位类别',
  sort_no INT NOT NULL DEFAULT 0 COMMENT '排序号',
  status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE' COMMENT '状态：ACTIVE、DISABLED',
  remark VARCHAR(500) DEFAULT NULL COMMENT '备注',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  created_by BIGINT DEFAULT NULL COMMENT '创建人',
  updated_by BIGINT DEFAULT NULL COMMENT '更新人',
  deleted TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0否，1是',
  PRIMARY KEY (id),
  UNIQUE KEY uk_sys_post_code (post_code),
  KEY idx_sys_post_status_sort (status, sort_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='岗位表';

CREATE TABLE IF NOT EXISTS sys_grade (
  id BIGINT NOT NULL COMMENT '主键',
  grade_code VARCHAR(64) NOT NULL COMMENT '职级编码',
  grade_name VARCHAR(100) NOT NULL COMMENT '职级名称',
  grade_level INT NOT NULL DEFAULT 0 COMMENT '职级数值，用于排序和范围比较',
  sort_no INT NOT NULL DEFAULT 0 COMMENT '排序号',
  status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE' COMMENT '状态：ACTIVE、DISABLED',
  remark VARCHAR(500) DEFAULT NULL COMMENT '备注',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  created_by BIGINT DEFAULT NULL COMMENT '创建人',
  updated_by BIGINT DEFAULT NULL COMMENT '更新人',
  deleted TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0否，1是',
  PRIMARY KEY (id),
  UNIQUE KEY uk_sys_grade_code (grade_code),
  KEY idx_sys_grade_level (grade_level),
  KEY idx_sys_grade_status_sort (status, sort_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='职级表';

CREATE TABLE IF NOT EXISTS sys_user (
  id BIGINT NOT NULL COMMENT '主键',
  gmt_create DATETIME DEFAULT NULL COMMENT 'Roncoo旧字段：创建时间',
  gmt_modified DATETIME DEFAULT NULL COMMENT 'Roncoo旧字段：更新时间',
  status_id TINYINT DEFAULT NULL COMMENT 'Roncoo旧字段：1正常，2禁用',
  sort INT DEFAULT NULL COMMENT 'Roncoo旧字段：排序',
  mobile VARCHAR(32) DEFAULT NULL COMMENT '手机号',
  mobile_salt VARCHAR(128) DEFAULT NULL COMMENT 'Roncoo旧字段：密码盐',
  mobile_psw VARCHAR(255) DEFAULT NULL COMMENT 'Roncoo旧字段：手机号密码',
  real_name VARCHAR(64) NOT NULL COMMENT '真实姓名',
  remark VARCHAR(500) DEFAULT NULL COMMENT '备注',
  username VARCHAR(64) DEFAULT NULL COMMENT '统一登录用户名',
  employee_no VARCHAR(64) DEFAULT NULL COMMENT '员工号',
  password_hash VARCHAR(255) DEFAULT NULL COMMENT '统一密码哈希',
  email VARCHAR(128) DEFAULT NULL COMMENT '企业邮箱',
  dept_id BIGINT DEFAULT NULL COMMENT '主部门ID',
  post_id BIGINT DEFAULT NULL COMMENT '岗位ID',
  grade_id BIGINT DEFAULT NULL COMMENT '职级ID',
  avatar_file_id BIGINT DEFAULT NULL COMMENT '头像文件ID',
  user_type VARCHAR(32) NOT NULL DEFAULT 'EMPLOYEE' COMMENT '用户类型：EMPLOYEE、EXTERNAL_LECTURER等',
  status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE' COMMENT '状态：ACTIVE、DISABLED、LOCKED、RESIGNED、PENDING',
  first_login TINYINT NOT NULL DEFAULT 1 COMMENT '是否首次登录：0否，1是',
  password_updated_at DATETIME DEFAULT NULL COMMENT '密码更新时间',
  locked_until DATETIME DEFAULT NULL COMMENT '锁定截止时间',
  last_login_at DATETIME DEFAULT NULL COMMENT '最近登录时间',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  created_by BIGINT DEFAULT NULL COMMENT '创建人',
  updated_by BIGINT DEFAULT NULL COMMENT '更新人',
  deleted TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0否，1是',
  PRIMARY KEY (id),
  UNIQUE KEY uk_sys_user_username (username),
  UNIQUE KEY uk_sys_user_employee_no (employee_no),
  UNIQUE KEY uk_sys_user_mobile (mobile),
  UNIQUE KEY uk_sys_user_email (email),
  KEY idx_sys_user_dept_status (dept_id, status),
  KEY idx_sys_user_post (post_id),
  KEY idx_sys_user_grade (grade_id),
  KEY idx_sys_user_real_name (real_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='统一企业用户表';

CREATE TABLE IF NOT EXISTS sys_role (
  id BIGINT NOT NULL COMMENT '主键',
  gmt_create DATETIME DEFAULT NULL COMMENT 'Roncoo旧字段：创建时间',
  gmt_modified DATETIME DEFAULT NULL COMMENT 'Roncoo旧字段：更新时间',
  status_id TINYINT DEFAULT NULL COMMENT 'Roncoo旧字段：1正常，2禁用',
  sort INT DEFAULT NULL COMMENT 'Roncoo旧字段：排序',
  role_name VARCHAR(100) NOT NULL COMMENT '角色名称',
  remark VARCHAR(500) DEFAULT NULL COMMENT '备注',
  role_code VARCHAR(64) DEFAULT NULL COMMENT '角色编码',
  role_type VARCHAR(32) NOT NULL DEFAULT 'BUSINESS' COMMENT '角色类型',
  data_scope VARCHAR(32) NOT NULL DEFAULT 'SELF_DEPT' COMMENT '数据范围',
  include_children TINYINT NOT NULL DEFAULT 1 COMMENT '是否包含下级部门',
  status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE' COMMENT '状态：ACTIVE、DISABLED',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  created_by BIGINT DEFAULT NULL COMMENT '创建人',
  updated_by BIGINT DEFAULT NULL COMMENT '更新人',
  deleted TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0否，1是',
  PRIMARY KEY (id),
  UNIQUE KEY uk_sys_role_code (role_code),
  KEY idx_sys_role_status_sort (status, sort)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色表';

CREATE TABLE IF NOT EXISTS sys_role_user (
  id BIGINT NOT NULL COMMENT '主键',
  gmt_create DATETIME DEFAULT NULL COMMENT 'Roncoo旧字段：创建时间',
  gmt_modified DATETIME DEFAULT NULL COMMENT 'Roncoo旧字段：更新时间',
  status_id TINYINT DEFAULT NULL COMMENT 'Roncoo旧字段：1正常，2禁用',
  sort INT DEFAULT NULL COMMENT 'Roncoo旧字段：排序',
  role_id BIGINT NOT NULL COMMENT '角色ID',
  user_id BIGINT NOT NULL COMMENT '用户ID',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '授权时间',
  created_by BIGINT DEFAULT NULL COMMENT '授权人',
  PRIMARY KEY (id),
  UNIQUE KEY uk_sys_role_user (role_id, user_id),
  KEY idx_sys_role_user_user (user_id),
  KEY idx_sys_role_user_role (role_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Roncoo兼容用户角色关联表';

CREATE TABLE IF NOT EXISTS sys_user_role (
  user_id BIGINT NOT NULL COMMENT '用户ID',
  role_id BIGINT NOT NULL COMMENT '角色ID',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '授权时间',
  created_by BIGINT DEFAULT NULL COMMENT '授权人',
  PRIMARY KEY (user_id, role_id),
  KEY idx_sys_user_role_role (role_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='目标用户角色关联表';

CREATE TABLE IF NOT EXISTS sys_role_dept_scope (
  role_id BIGINT NOT NULL COMMENT '角色ID',
  dept_id BIGINT NOT NULL COMMENT '部门ID',
  include_children TINYINT NOT NULL DEFAULT 1 COMMENT '是否包含下级部门',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  created_by BIGINT DEFAULT NULL COMMENT '创建人',
  PRIMARY KEY (role_id, dept_id),
  KEY idx_sys_role_dept_scope_dept (dept_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色自定义部门数据范围表';

CREATE TABLE IF NOT EXISTS lecturer_profile (
  user_id BIGINT NOT NULL COMMENT '用户ID',
  display_name VARCHAR(100) DEFAULT NULL COMMENT '讲师展示名',
  title VARCHAR(100) DEFAULT NULL COMMENT '讲师头衔',
  avatar_file_id BIGINT DEFAULT NULL COMMENT '头像文件ID',
  introduction TEXT COMMENT '讲师简介',
  expertise_tags JSON COMMENT '擅长标签',
  status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE' COMMENT '状态：ACTIVE、DISABLED',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='讲师资料扩展表';

INSERT INTO sys_dept (
  id, parent_id, ancestors, dept_code, dept_name, dept_full_name, sort_no, status, created_at, updated_at, deleted
) VALUES (
  1, 0, '0', 'ROOT', '根部门', '根部门', 0, 'ACTIVE', NOW(), NOW(), 0
) ON DUPLICATE KEY UPDATE
  dept_name = VALUES(dept_name),
  dept_full_name = VALUES(dept_full_name),
  status = VALUES(status),
  updated_at = NOW();

INSERT INTO sys_post (
  id, post_code, post_name, post_category, sort_no, status, created_at, updated_at, deleted
) VALUES (
  1, 'DEFAULT', '默认岗位', 'DEFAULT', 0, 'ACTIVE', NOW(), NOW(), 0
) ON DUPLICATE KEY UPDATE
  post_name = VALUES(post_name),
  status = VALUES(status),
  updated_at = NOW();

INSERT INTO sys_grade (
  id, grade_code, grade_name, grade_level, sort_no, status, created_at, updated_at, deleted
) VALUES (
  1, 'DEFAULT', '默认职级', 0, 0, 'ACTIVE', NOW(), NOW(), 0
) ON DUPLICATE KEY UPDATE
  grade_name = VALUES(grade_name),
  status = VALUES(status),
  updated_at = NOW();

-- 旧 sys_role_user 到目标 sys_user_role 的一次性同步。
-- 如后续代码仍使用 sys_role_user，可保留双表过渡；统一完成后再收敛到 sys_user_role。
INSERT IGNORE INTO sys_user_role (user_id, role_id, created_at, created_by)
SELECT user_id, role_id, COALESCE(gmt_create, NOW()), NULL
FROM sys_role_user
WHERE user_id IS NOT NULL AND role_id IS NOT NULL;
