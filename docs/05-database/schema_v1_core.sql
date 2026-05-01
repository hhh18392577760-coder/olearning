-- 企业培训系统 V1.0 核心 DDL 摘要
CREATE TABLE sys_dept (id BIGINT PRIMARY KEY, parent_id BIGINT DEFAULT 0, dept_name VARCHAR(100), dept_code VARCHAR(64), status VARCHAR(32), created_at DATETIME, UNIQUE KEY uk_dept_code(dept_code));
CREATE TABLE sys_user (id BIGINT PRIMARY KEY, dept_id BIGINT, username VARCHAR(64), password_hash VARCHAR(255), real_name VARCHAR(64), employee_no VARCHAR(64), face_photo_file_id BIGINT, user_type VARCHAR(32), status VARCHAR(32), created_at DATETIME, UNIQUE KEY uk_username(username), UNIQUE KEY uk_employee_no(employee_no), KEY idx_dept(dept_id));
CREATE TABLE sys_role (id BIGINT PRIMARY KEY, role_name VARCHAR(100), role_code VARCHAR(64), data_scope VARCHAR(32), include_children TINYINT DEFAULT 1, status VARCHAR(32), UNIQUE KEY uk_role_code(role_code));
CREATE TABLE sys_menu (id BIGINT PRIMARY KEY, parent_id BIGINT, menu_name VARCHAR(100), menu_type VARCHAR(32), route_path VARCHAR(255), permission_code VARCHAR(128), sort_no INT, status VARCHAR(32));
CREATE TABLE sys_user_role (user_id BIGINT, role_id BIGINT, PRIMARY KEY(user_id, role_id));
CREATE TABLE sys_role_menu (role_id BIGINT, menu_id BIGINT, PRIMARY KEY(role_id, menu_id));
CREATE TABLE sys_role_dept_scope (role_id BIGINT, dept_id BIGINT, include_children TINYINT, PRIMARY KEY(role_id, dept_id));

CREATE TABLE wf_definition (id BIGINT PRIMARY KEY, process_key VARCHAR(100), process_name VARCHAR(100), version_no INT, biz_type VARCHAR(64), bpmn_xml LONGTEXT, status VARCHAR(32), UNIQUE KEY uk_proc_ver(process_key, version_no));
CREATE TABLE wf_instance (id BIGINT PRIMARY KEY, definition_id BIGINT, biz_type VARCHAR(64), biz_id BIGINT, title VARCHAR(255), applicant_id BIGINT, status VARCHAR(32), started_at DATETIME, finished_at DATETIME, result VARCHAR(32), KEY idx_biz(biz_type,biz_id));
CREATE TABLE wf_task (id BIGINT PRIMARY KEY, instance_id BIGINT, node_key VARCHAR(100), assignee_id BIGINT, candidate_role VARCHAR(64), task_type VARCHAR(32), status VARCHAR(32), created_at DATETIME, finished_at DATETIME, KEY idx_assignee(assignee_id,status));
CREATE TABLE wf_task_action (id BIGINT PRIMARY KEY, task_id BIGINT, instance_id BIGINT, operator_id BIGINT, action VARCHAR(32), comment VARCHAR(1000), operated_at DATETIME);

CREATE TABLE file_object (id BIGINT PRIMARY KEY, bucket_name VARCHAR(100), object_key VARCHAR(512), original_name VARCHAR(255), mime_type VARCHAR(128), file_size BIGINT, sha256 VARCHAR(128), status VARCHAR(32), created_by BIGINT, created_at DATETIME);
CREATE TABLE resource_material (id BIGINT PRIMARY KEY, dept_id BIGINT, file_id BIGINT, resource_type VARCHAR(32), title VARCHAR(200), duration_seconds INT, external_url VARCHAR(1000), download_allowed TINYINT, watermark_enabled TINYINT, status VARCHAR(32), created_by BIGINT, created_at DATETIME, KEY idx_dept_type(dept_id,resource_type));
CREATE TABLE scorm_package (id BIGINT PRIMARY KEY, resource_id BIGINT, package_name VARCHAR(255), scorm_version VARCHAR(32), manifest_path VARCHAR(512), entry_point VARCHAR(512), parse_status VARCHAR(32), UNIQUE KEY uk_resource(resource_id));
CREATE TABLE scorm_sco (id BIGINT PRIMARY KEY, package_id BIGINT, sco_identifier VARCHAR(255), title VARCHAR(255), launch_url VARCHAR(512), sort_no INT, UNIQUE KEY uk_sco(package_id,sco_identifier));
CREATE TABLE scorm_registration (id BIGINT PRIMARY KEY, package_id BIGINT, sco_id BIGINT, user_id BIGINT, course_id BIGINT, resource_id BIGINT, lesson_status VARCHAR(32), score_raw DECIMAL(8,2), total_time_seconds INT, lesson_location VARCHAR(255), updated_at DATETIME);
CREATE TABLE scorm_runtime_data (id BIGINT PRIMARY KEY, registration_id BIGINT, sco_id BIGINT, data_key VARCHAR(255), data_value LONGTEXT, updated_at DATETIME, UNIQUE KEY uk_runtime(registration_id,sco_id,data_key));

CREATE TABLE course (id BIGINT PRIMARY KEY, dept_id BIGINT, category_id BIGINT, title VARCHAR(200), complete_rule JSON, workflow_instance_id BIGINT, status VARCHAR(32), published_at DATETIME, created_by BIGINT, created_at DATETIME, KEY idx_dept_status(dept_id,status));
CREATE TABLE course_chapter (id BIGINT PRIMARY KEY, course_id BIGINT, parent_id BIGINT, chapter_title VARCHAR(200), sort_no INT, required TINYINT, complete_rule JSON);
CREATE TABLE course_resource (id BIGINT PRIMARY KEY, course_id BIGINT, chapter_id BIGINT, resource_id BIGINT, sort_no INT, required TINYINT, complete_rule JSON);
CREATE TABLE learning_progress (id BIGINT PRIMARY KEY, user_id BIGINT, course_id BIGINT, chapter_id BIGINT, resource_id BIGINT, progress_percent DECIMAL(5,2), learned_seconds INT, last_position INT, complete_status VARCHAR(32), completed_at DATETIME, UNIQUE KEY uk_user_resource(user_id,course_id,chapter_id,resource_id));

CREATE TABLE training_plan (id BIGINT PRIMARY KEY, dept_id BIGINT, plan_name VARCHAR(200), plan_type VARCHAR(32), start_at DATETIME, end_at DATETIME, complete_rule JSON, status VARCHAR(32), created_by BIGINT, created_at DATETIME);
CREATE TABLE training_plan_target (id BIGINT PRIMARY KEY, plan_id BIGINT, target_type VARCHAR(32), target_id BIGINT, include_children TINYINT, UNIQUE KEY uk_target(plan_id,target_type,target_id));
CREATE TABLE training_plan_content (id BIGINT PRIMARY KEY, plan_id BIGINT, content_type VARCHAR(32), content_id BIGINT, required TINYINT, sort_no INT);
CREATE TABLE training_task (id BIGINT PRIMARY KEY, plan_id BIGINT, user_id BIGINT, dept_id BIGINT, status VARCHAR(32), progress_percent DECIMAL(5,2), due_at DATETIME, UNIQUE KEY uk_plan_user(plan_id,user_id));

CREATE TABLE question (id BIGINT PRIMARY KEY, dept_id BIGINT, category_id BIGINT, question_type VARCHAR(32), difficulty VARCHAR(32), stem TEXT, analysis TEXT, answer_text TEXT, score_default DECIMAL(8,2), status VARCHAR(32), created_by BIGINT, created_at DATETIME);
CREATE TABLE question_option (id BIGINT PRIMARY KEY, question_id BIGINT, option_key VARCHAR(16), option_content TEXT, is_correct TINYINT, sort_no INT);
CREATE TABLE exam_paper (id BIGINT PRIMARY KEY, dept_id BIGINT, paper_name VARCHAR(200), paper_type VARCHAR(32), total_score DECIMAL(8,2), pass_score DECIMAL(8,2), random_rule JSON, status VARCHAR(32), created_by BIGINT);
CREATE TABLE exam_arrangement (id BIGINT PRIMARY KEY, dept_id BIGINT, paper_id BIGINT, exam_name VARCHAR(200), start_at DATETIME, end_at DATETIME, duration_minutes INT, max_attempts INT, proctoring_enabled TINYINT, face_verify_enabled TINYINT, camera_required TINYINT, screen_capture_required TINYINT, workflow_instance_id BIGINT, status VARCHAR(32), created_by BIGINT);
CREATE TABLE exam_candidate (id BIGINT PRIMARY KEY, exam_id BIGINT, user_id BIGINT, dept_id BIGINT, status VARCHAR(32), best_score DECIMAL(8,2), attempt_count INT, UNIQUE KEY uk_exam_user(exam_id,user_id));
CREATE TABLE exam_attempt (id BIGINT PRIMARY KEY, exam_id BIGINT, paper_id BIGINT, user_id BIGINT, dept_id BIGINT, attempt_no INT, paper_snapshot JSON, started_at DATETIME, submitted_at DATETIME, total_score DECIMAL(8,2), passed TINYINT, switch_count INT, forced_submitted TINYINT, risk_level VARCHAR(32), status VARCHAR(32), UNIQUE KEY uk_attempt(exam_id,user_id,attempt_no));
CREATE TABLE exam_answer (id BIGINT PRIMARY KEY, attempt_id BIGINT, question_id BIGINT, answer_content JSON, score DECIMAL(8,2), correct TINYINT, marked_by BIGINT, marked_at DATETIME, updated_at DATETIME, UNIQUE KEY uk_answer(attempt_id,question_id));

CREATE TABLE proctor_session (id BIGINT PRIMARY KEY, exam_id BIGINT, attempt_id BIGINT, user_id BIGINT, status VARCHAR(32), face_verify_status VARCHAR(32), camera_status VARCHAR(32), risk_level VARCHAR(32), started_at DATETIME, ended_at DATETIME, UNIQUE KEY uk_attempt(attempt_id));
CREATE TABLE proctor_event (id BIGINT PRIMARY KEY, session_id BIGINT, attempt_id BIGINT, user_id BIGINT, event_type VARCHAR(64), event_level VARCHAR(32), event_value JSON, client_time DATETIME, created_at DATETIME, KEY idx_attempt_time(attempt_id,created_at));
CREATE TABLE proctor_capture (id BIGINT PRIMARY KEY, session_id BIGINT, attempt_id BIGINT, user_id BIGINT, capture_type VARCHAR(32), file_id BIGINT, similarity_score DECIMAL(6,4), risk_flag TINYINT, captured_at DATETIME);

CREATE TABLE cert_template (id BIGINT PRIMARY KEY, dept_id BIGINT, template_name VARCHAR(200), background_file_id BIGINT, template_config JSON, status VARCHAR(32), created_by BIGINT);
CREATE TABLE cert_issue (id BIGINT PRIMARY KEY, dept_id BIGINT, cert_no VARCHAR(100), user_id BIGINT, template_id BIGINT, source_type VARCHAR(32), source_id BIGINT, workflow_instance_id BIGINT, cert_file_id BIGINT, verify_code VARCHAR(100), issued_at DATETIME, expired_at DATETIME, status VARCHAR(32), UNIQUE KEY uk_cert_no(cert_no));
CREATE TABLE credit_record (id BIGINT PRIMARY KEY, user_id BIGINT, source_type VARCHAR(32), source_id BIGINT, credit_value DECIMAL(8,2), earned_at DATETIME);
CREATE TABLE message_template (id BIGINT PRIMARY KEY, template_code VARCHAR(100), channel VARCHAR(32), title_template VARCHAR(255), content_template TEXT, status VARCHAR(32));
CREATE TABLE message_inbox (id BIGINT PRIMARY KEY, user_id BIGINT, title VARCHAR(255), content TEXT, read_status VARCHAR(32), biz_type VARCHAR(64), biz_id BIGINT, created_at DATETIME);
CREATE TABLE report_export_task (id BIGINT PRIMARY KEY, report_type VARCHAR(64), query_params JSON, file_id BIGINT, task_status VARCHAR(32), created_by BIGINT, created_at DATETIME);
