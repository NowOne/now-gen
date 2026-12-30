-- 독립 H2 검사에만 DBML의 업무 유일 키를 설치한다.
ALTER TABLE now_hr_group ADD CONSTRAINT uk_hr_group_position UNIQUE (parent_oid, sort_order);
ALTER TABLE now_hr_group ADD CONSTRAINT uk_hr_group_id UNIQUE (group_type, group_id);
ALTER TABLE now_hr_user ADD CONSTRAINT uk_hr_user_id UNIQUE (user_id);
ALTER TABLE now_hr_user ADD CONSTRAINT uk_hr_user_email UNIQUE (user_email_hash);
