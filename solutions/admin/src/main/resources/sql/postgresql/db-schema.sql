-- sql/h2/db-schema.sql의 PostgreSQL 방언 변환이다.
-- 현재 DBML 스키마(database/postgres/schema.sql)와 열 구성이 달라
-- 이 파일만으로는 init-data.sql을 적재할 수 없다(원본 H2 쌍도 동일하다).

CREATE TABLE IF NOT EXISTS now_corp_company (
    oid VARCHAR(50) NOT NULL, 
    comp_id VARCHAR(50) UNIQUE NOT NULL, 
    comp_name VARCHAR(100) NOT NULL, 
    group_oid VARCHAR(50) DEFAULT 'bds', 
    user_count BIGINT DEFAULT 0, 
    comp_note VARCHAR(250), 
    subscribe_time BIGINT DEFAULT 0, 
    unsubscribe_time BIGINT DEFAULT 0, 
    subscribe_yn VARCHAR(1) DEFAULT 'Y', 
    first_str VARCHAR(250), 
    second_str VARCHAR(250), 
    third_str VARCHAR(250), 
    use_yn VARCHAR(1) DEFAULT 'Y', 
    insert_user VARCHAR(50), 
    insert_time BIGINT DEFAULT 0, 
    update_user VARCHAR(50), 
    update_time BIGINT DEFAULT 0,
    PRIMARY KEY(oid)
);

CREATE TABLE IF NOT EXISTS now_hr_user (
	oid VARCHAR(100) PRIMARY KEY,
	insert_time BIGINT DEFAULT 0,
	insert_user VARCHAR(100),
	update_time BIGINT DEFAULT 0,
	update_user VARCHAR(100),
	use_yn VARCHAR(1) DEFAULT 'Y',
	custom_info VARCHAR(2000),
	dept_oid VARCHAR(100) DEFAULT 'G000' NOT NULL,
	division VARCHAR(36) DEFAULT 'STAFF',
	email VARCHAR(200) NULL,
	gender VARCHAR(1) NULL,
	birth_day VARCHAR(30) NULL,
	fail_count INT DEFAULT 0,
	fail_time BIGINT DEFAULT 0,
	hand_phone VARCHAR(200),
	locked_yn VARCHAR(1) DEFAULT 'N',
	user_name VARCHAR(250) NOT NULL,
	password VARCHAR(250) NOT NULL,
	pass_changed_time BIGINT DEFAULT 0,
	password_salt VARCHAR(250),
	start_time BIGINT DEFAULT 0,
	end_time BIGINT DEFAULT 0,
	status VARCHAR(50) DEFAULT 'ACTIVE' NOT NULL,
	two_factor VARCHAR(1) DEFAULT 'N',
	user_id VARCHAR(100) NOT NULL,
	family_name VARCHAR(100),
	given_name VARCHAR(100),
	email_verified_yn VARCHAR(1) DEFAULT 'N',
	phone_verified_yn VARCHAR(1) DEFAULT 'N',
	picture VARCHAR(250),
	gpki_id VARCHAR(250),
	user_locale VARCHAR(50),
	sync_source VARCHAR(100) DEFAULT 'INPUT', 
	logged_count BIGINT DEFAULT 0, 
	del_user_id VARCHAR(100),
	last_login_time BIGINT DEFAULT 0,
    pre_login_time BIGINT DEFAULT 0,
	first_str VARCHAR(250),
	second_str VARCHAR(250)
);


CREATE TABLE IF NOT EXISTS now_hr_user_meta (
    user_oid VARCHAR(100) NOT NULL, 
    meta_key VARCHAR(100) NOT NULL, 
    meta_value VARCHAR(4000) NOT NULL, 
    meta_name VARCHAR(250) NOT NULL, 
    use_yn VARCHAR(1) DEFAULT 'Y', 
    insert_user VARCHAR(100), 
    insert_time BIGINT DEFAULT 0, 
    update_user VARCHAR(100), 
    update_time BIGINT DEFAULT 0,
    PRIMARY KEY(user_oid,meta_key)
);


CREATE TABLE IF NOT EXISTS now_cm_code_master (
    oid VARCHAR(100) NOT NULL, 
    comp_oid VARCHAR(100) DEFAULT 'BDS', 
    code VARCHAR(100) NOT NULL, 
    code_name VARCHAR(250) NOT NULL, 
    code_en_name VARCHAR(250) NOT NULL, 
    code_desc VARCHAR(250), 
    use_yn VARCHAR(1) DEFAULT 'Y', 
    insert_user VARCHAR(100), 
    insert_time BIGINT DEFAULT 0, 
    update_user VARCHAR(100), 
    update_time BIGINT DEFAULT 0,
    PRIMARY KEY(oid)
);

CREATE TABLE IF NOT EXISTS now_cm_code_detail (
    oid VARCHAR(100) NOT NULL, 
    master_oid VARCHAR(100) NOT NULL, 
    code VARCHAR(100) NOT NULL, 
    code_name VARCHAR(250) NOT NULL,
    code_en_name VARCHAR(250) NOT NULL,
    code_desc VARCHAR(250), 
    sort_order BIGINT DEFAULT 0, 
    use_yn VARCHAR(1) DEFAULT 'Y', 
    insert_user VARCHAR(100), 
    insert_time BIGINT DEFAULT 0, 
    update_user VARCHAR(100), 
    update_time BIGINT DEFAULT 0,
    PRIMARY KEY(oid)
);

CREATE TABLE IF NOT EXISTS now_login_user_info (
    oid VARCHAR(100) NOT NULL, 
    user_id VARCHAR(100), 
    comp_oid VARCHAR(100), 
    status VARCHAR(100), 
    password VARCHAR(500), 
    password_salt VARCHAR(100), 
    email VARCHAR(100), 
    locked_yn VARCHAR(1) DEFAULT 'Y',
    hr_access_yn VARCHAR(1),
    hr_linked_yn VARCHAR(1),
    start_time BIGINT DEFAULT 0, 
    end_time BIGINT DEFAULT 0, 
    logged_count BIGINT DEFAULT 0, 
    use_yn VARCHAR(1) DEFAULT 'Y', 
    insert_user VARCHAR(100), 
    insert_time BIGINT DEFAULT 0, 
    update_user VARCHAR(100), 
    update_time BIGINT DEFAULT 0,
     PRIMARY KEY(oid)
);

CREATE TABLE IF NOT EXISTS now_login_alk (
    oid VARCHAR(100) NOT NULL, 
    alk_type VARCHAR(100), 
    alk_site VARCHAR(100), 
    alk_id VARCHAR(100), 
    user_oid VARCHAR(100), 
    user_id VARCHAR(100), 
    expires_in VARCHAR(100), 
    first_str VARCHAR(100), 
    second_str VARCHAR(100), 
    custom_info VARCHAR(100), 
    use_yn VARCHAR(1) DEFAULT 'Y', 
    insert_user VARCHAR(100), 
    insert_time BIGINT DEFAULT 0, 
    update_user VARCHAR(100), 
    update_time BIGINT DEFAULT 0,
    PRIMARY KEY(oid)
);

CREATE TABLE IF NOT EXISTS now_logged_in_user (
    oid VARCHAR(100) NOT NULL, 
    user_oid VARCHAR(100), 
    client_oid VARCHAR(100), 
    login_ip VARCHAR(100), 
    login_type VARCHAR(100), 
    login_device VARCHAR(100), 
    once_id VARCHAR(100), 
    session_id VARCHAR(100), 
    device_id VARCHAR(100), 
    login_param VARCHAR(100), 
    first_str VARCHAR(100), 
    second_str VARCHAR(100), 
    custom_info VARCHAR(100), 
    expired VARCHAR(100), 
    expired_time BIGINT DEFAULT 0, 
    expired_cause VARCHAR(100), 
    start_time BIGINT DEFAULT 0, 
    next_expired_time BIGINT DEFAULT 0, 
    max_expired_time BIGINT DEFAULT 0, 
    last_conn_time BIGINT DEFAULT 0, 
    use_yn VARCHAR(1) DEFAULT 'Y', 
    insert_user VARCHAR(100), 
    insert_time BIGINT DEFAULT 0, 
    update_user VARCHAR(100), 
    update_time BIGINT DEFAULT 0,
     PRIMARY KEY(oid)
);


commit;
