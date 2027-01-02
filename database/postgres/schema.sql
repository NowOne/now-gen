-- PostgreSQL 17 로컬 배포용 초기 스키마.
-- 원본: database/dbml/{am,cms,corp,ct,flm,hr,login,share,sync}.dbml.
-- 빈 대상 스키마에서 psql -X -v ON_ERROR_STOP=1 --single-transaction -f schema.sql로 적용한다.
-- share의 논리 참조는 외래 키로 강제하지 않는다.
-- now_share_history는 기본키·유일 제약을 유지하기 위해 로컬 배포에서 파티션을 사용하지 않는다.

CREATE TABLE "now_am_role" (
  "oid" VARCHAR(50) PRIMARY KEY,
  "group_oid" VARCHAR(50),
  "role_id" VARCHAR(50) NOT NULL,
  "role_name" VARCHAR(100) NOT NULL,
  "role_cate" VARCHAR(20) NOT NULL,
  "delegate_yn" VARCHAR(1),
  "role_note" VARCHAR(250),
  "security_level" INTEGER,
  "item_status" VARCHAR(20) NOT NULL DEFAULT 'ENABLED',
  "insert_user" VARCHAR(50),
  "update_user" VARCHAR(50),
  "delete_user" VARCHAR(50),
  "insert_time" BIGINT DEFAULT 0,
  "update_time" BIGINT DEFAULT 0,
  "delete_time" BIGINT DEFAULT 0
);

CREATE TABLE "now_am_role_subject" (
  "oid" VARCHAR(50) PRIMARY KEY,
  "role_oid" VARCHAR(50) NOT NULL,
  "subject_type" VARCHAR(20) NOT NULL,
  "subject_oid" VARCHAR(50) NOT NULL,
  "subject_name" VARCHAR(50) NOT NULL,
  "start_time" BIGINT,
  "end_time" BIGINT,
  "insert_user" VARCHAR(50),
  "update_user" VARCHAR(50),
  "insert_time" BIGINT DEFAULT 0,
  "update_time" BIGINT DEFAULT 0
);

CREATE TABLE "now_am_role_perm" (
  "oid" VARCHAR(50) PRIMARY KEY,
  "role_oid" VARCHAR(50) NOT NULL,
  "perm_oid" VARCHAR(50) NOT NULL,
  "insert_user" VARCHAR(50),
  "update_user" VARCHAR(50),
  "insert_time" BIGINT DEFAULT 0,
  "update_time" BIGINT DEFAULT 0
);

CREATE TABLE "now_am_perm" (
  "oid" VARCHAR(50) PRIMARY KEY,
  "group_oid" VARCHAR(50),
  "client_oid" VARCHAR(50) NOT NULL,
  "res_type" VARCHAR(20) NOT NULL,
  "perm_action" VARCHAR(20) NOT NULL,
  "perm_scope" VARCHAR(20) NOT NULL,
  "perm_name" VARCHAR(100) NOT NULL,
  "perm_code" VARCHAR(100) NOT NULL,
  "perm_note" VARCHAR(250),
  "ext_id" VARCHAR(50),
  "first_str" VARCHAR(250),
  "second_str" VARCHAR(250),
  "third_str" VARCHAR(250),
  "item_status" VARCHAR(20) NOT NULL DEFAULT 'ENABLED',
  "insert_user" VARCHAR(50),
  "update_user" VARCHAR(50),
  "delete_user" VARCHAR(50),
  "insert_time" BIGINT DEFAULT 0,
  "update_time" BIGINT DEFAULT 0,
  "delete_time" BIGINT DEFAULT 0
);

CREATE TABLE "now_am_perm_subject" (
  "oid" VARCHAR(50) PRIMARY KEY,
  "perm_oid" VARCHAR(50) NOT NULL,
  "subject_type" VARCHAR(20) NOT NULL,
  "effect_type" VARCHAR(10) NOT NULL DEFAULT 'ALLOW',
  "subject_oid" VARCHAR(50) NOT NULL,
  "subject_name" VARCHAR(100) NOT NULL,
  "start_time" BIGINT,
  "end_time" BIGINT,
  "cascade_yn" VARCHAR(1),
  "cond_count" INTEGER DEFAULT 0,
  "insert_user" VARCHAR(50),
  "update_user" VARCHAR(50),
  "insert_time" BIGINT DEFAULT 0,
  "update_time" BIGINT DEFAULT 0
);

CREATE TABLE "now_am_perm_subject_cond" (
  "oid" VARCHAR(50) PRIMARY KEY,
  "perm_subject_oid" VARCHAR(50) NOT NULL,
  "cond_type" VARCHAR(20) NOT NULL,
  "cond_oid" VARCHAR(50) NOT NULL,
  "cond_name" VARCHAR(100) NOT NULL,
  "insert_user" VARCHAR(50),
  "insert_time" BIGINT DEFAULT 0
);

CREATE TABLE "now_am_resource" (
  "oid" VARCHAR(50) PRIMARY KEY,
  "parent_oid" VARCHAR(50),
  "full_path" VARCHAR(500),
  "sort_order" BIGINT,
  "node_depth" INTEGER,
  "client_oid" VARCHAR(50) NOT NULL,
  "res_type" VARCHAR(20) NOT NULL,
  "res_id" VARCHAR(50) NOT NULL,
  "owner_user_oid" VARCHAR(50),
  "owner_group_oid" VARCHAR(50),
  "perm_hash_oid" VARCHAR(50),
  "res_name" VARCHAR(100),
  "res_url" VARCHAR(250),
  "res_icon" VARCHAR(50),
  "res_i18n" VARCHAR(50),
  "item_status" VARCHAR(20) NOT NULL DEFAULT 'ENABLED',
  "insert_user" VARCHAR(50),
  "update_user" VARCHAR(50),
  "delete_user" VARCHAR(50),
  "insert_time" BIGINT DEFAULT 0,
  "update_time" BIGINT DEFAULT 0,
  "delete_time" BIGINT DEFAULT 0
);

CREATE TABLE "now_am_perm_hash" (
  "oid" VARCHAR(50) PRIMARY KEY,
  "hash_code" VARCHAR(50) NOT NULL,
  "hash_name" VARCHAR(100) NOT NULL,
  "insert_user" VARCHAR(50),
  "update_user" VARCHAR(50),
  "insert_time" BIGINT DEFAULT 0,
  "update_time" BIGINT DEFAULT 0
);

CREATE TABLE "now_am_perm_hash_list" (
  "oid" VARCHAR(50) PRIMARY KEY,
  "hash_oid" VARCHAR(50) NOT NULL,
  "perm_oid" VARCHAR(50) NOT NULL,
  "insert_user" VARCHAR(50),
  "insert_time" BIGINT DEFAULT 0
);

CREATE TABLE "now_am_entity_hash" (
  "oid" VARCHAR(50) PRIMARY KEY,
  "entity_type" VARCHAR(30) NOT NULL,
  "entity_title" VARCHAR(250) NOT NULL,
  "perm_hash_oid" VARCHAR(50),
  "insert_user" VARCHAR(50),
  "update_user" VARCHAR(50),
  "insert_time" BIGINT DEFAULT 0,
  "update_time" BIGINT DEFAULT 0
);

CREATE TABLE "now_cms_cnt" (
  "oid" VARCHAR(50) PRIMARY KEY,
  "draft_rev_oid" VARCHAR(50),
  "live_rev_oid" VARCHAR(50),
  "cnt_type" VARCHAR(30) NOT NULL,
  "cnt_status" VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
  "cnt_title" VARCHAR(250) NOT NULL,
  "cnt_summary" VARCHAR(1000),
  "owner_user_oid" VARCHAR(50) NOT NULL,
  "item_status" VARCHAR(20) NOT NULL DEFAULT 'ENABLED',
  "delete_user" VARCHAR(50),
  "delete_time" BIGINT,
  "insert_user" VARCHAR(50),
  "update_user" VARCHAR(50),
  "insert_time" BIGINT DEFAULT 0,
  "update_time" BIGINT DEFAULT 0
);

CREATE TABLE "now_cms_cnt_rev" (
  "oid" VARCHAR(50) PRIMARY KEY,
  "cnt_oid" VARCHAR(50) NOT NULL,
  "version_no" INT NOT NULL,
  "cnt_title" VARCHAR(250) NOT NULL,
  "cnt_summary" VARCHAR(1000),
  "body_format" VARCHAR(20) NOT NULL DEFAULT 'HTML',
  "cnt_body" TEXT NOT NULL,
  "meta_json" TEXT,
  "seo_title" VARCHAR(250),
  "seo_description" VARCHAR(500),
  "canonical_url" VARCHAR(1000),
  "robots" VARCHAR(120),
  "og_image_media_oid" VARCHAR(50),
  "change_note" VARCHAR(500),
  "item_status" VARCHAR(20) NOT NULL DEFAULT 'ENABLED',
  "delete_user" VARCHAR(50),
  "delete_time" BIGINT,
  "insert_user" VARCHAR(50),
  "update_user" VARCHAR(50),
  "insert_time" BIGINT DEFAULT 0,
  "update_time" BIGINT DEFAULT 0
);

CREATE TABLE "now_cms_cnt_pub_evt" (
  "oid" VARCHAR(50) PRIMARY KEY,
  "cnt_oid" VARCHAR(50) NOT NULL,
  "rev_oid" VARCHAR(50) NOT NULL,
  "pub_status" VARCHAR(20) NOT NULL DEFAULT 'SCHEDULED',
  "scheduled_time" BIGINT,
  "published_time" BIGINT,
  "published_user" VARCHAR(50),
  "error_code" VARCHAR(100),
  "error_message" VARCHAR(500),
  "failed_time" BIGINT,
  "retry_count" INT DEFAULT 0,
  "sched_key" VARCHAR(100) NOT NULL,
  "item_status" VARCHAR(20) NOT NULL DEFAULT 'ENABLED',
  "delete_user" VARCHAR(50),
  "delete_time" BIGINT,
  "insert_user" VARCHAR(50),
  "update_user" VARCHAR(50),
  "insert_time" BIGINT DEFAULT 0,
  "update_time" BIGINT DEFAULT 0
);

CREATE TABLE "now_cms_route" (
  "oid" VARCHAR(50) PRIMARY KEY,
  "cnt_locale" VARCHAR(10) NOT NULL DEFAULT 'ko',
  "cnt_path" VARCHAR(300) NOT NULL,
  "cnt_oid" VARCHAR(50) NOT NULL,
  "primary_yn" VARCHAR(1) NOT NULL DEFAULT 'Y',
  "item_status" VARCHAR(20) NOT NULL DEFAULT 'ENABLED',
  "delete_user" VARCHAR(50),
  "delete_time" BIGINT,
  "insert_user" VARCHAR(50),
  "update_user" VARCHAR(50),
  "insert_time" BIGINT DEFAULT 0,
  "update_time" BIGINT DEFAULT 0
);

CREATE TABLE "now_cms_preview_token" (
  "oid" VARCHAR(50) PRIMARY KEY,
  "cnt_oid" VARCHAR(50) NOT NULL,
  "cnt_locale" VARCHAR(10) NOT NULL,
  "cnt_path" VARCHAR(300) NOT NULL,
  "token_hash" VARCHAR(128) NOT NULL,
  "expire_time" BIGINT NOT NULL,
  "item_status" VARCHAR(20) NOT NULL DEFAULT 'ENABLED',
  "delete_user" VARCHAR(50),
  "delete_time" BIGINT,
  "insert_user" VARCHAR(50),
  "update_user" VARCHAR(50),
  "insert_time" BIGINT DEFAULT 0,
  "update_time" BIGINT DEFAULT 0
);

CREATE TABLE "now_cms_cnt_media_ref" (
  "oid" VARCHAR(50) PRIMARY KEY,
  "cnt_oid" VARCHAR(50) NOT NULL,
  "rev_oid" VARCHAR(50) NOT NULL,
  "field_key" VARCHAR(100) NOT NULL,
  "media_oid" VARCHAR(50) NOT NULL,
  "sort_order" BIGINT DEFAULT 0,
  "item_status" VARCHAR(20) NOT NULL DEFAULT 'ENABLED',
  "delete_user" VARCHAR(50),
  "delete_time" BIGINT,
  "insert_user" VARCHAR(50),
  "update_user" VARCHAR(50),
  "insert_time" BIGINT DEFAULT 0,
  "update_time" BIGINT DEFAULT 0
);

CREATE TABLE "now_cms_taxon" (
  "oid" VARCHAR(50) PRIMARY KEY,
  "taxon_type" VARCHAR(30),
  "taxon_code" VARCHAR(60),
  "taxon_name" VARCHAR(250),
  "taxon_slug" VARCHAR(250),
  "parent_oid" VARCHAR(50),
  "sort_order" BIGINT DEFAULT 0,
  "node_depth" INT DEFAULT 0,
  "full_path" VARCHAR(500),
  "item_status" VARCHAR(20) NOT NULL DEFAULT 'ENABLED',
  "delete_user" VARCHAR(50),
  "delete_time" BIGINT,
  "insert_user" VARCHAR(50),
  "update_user" VARCHAR(50),
  "insert_time" BIGINT DEFAULT 0,
  "update_time" BIGINT DEFAULT 0
);

CREATE TABLE "now_cms_cnt_taxon" (
  "oid" VARCHAR(50) PRIMARY KEY,
  "cnt_oid" VARCHAR(50) NOT NULL,
  "rev_oid" VARCHAR(50) NOT NULL,
  "taxon_oid" VARCHAR(50) NOT NULL,
  "sort_order" BIGINT DEFAULT 0,
  "item_status" VARCHAR(20) NOT NULL DEFAULT 'ENABLED',
  "delete_user" VARCHAR(50),
  "delete_time" BIGINT,
  "insert_user" VARCHAR(50),
  "update_user" VARCHAR(50),
  "insert_time" BIGINT DEFAULT 0,
  "update_time" BIGINT DEFAULT 0
);

CREATE TABLE "now_cms_webhook" (
  "oid" VARCHAR(50) PRIMARY KEY,
  "webhook_name" VARCHAR(100) NOT NULL,
  "webhook_url" VARCHAR(500) NOT NULL,
  "webhook_secret" VARCHAR(256),
  "event_types" VARCHAR(500),
  "item_status" VARCHAR(20) NOT NULL DEFAULT 'ENABLED',
  "delete_user" VARCHAR(50),
  "delete_time" BIGINT,
  "insert_user" VARCHAR(50),
  "update_user" VARCHAR(50),
  "insert_time" BIGINT DEFAULT 0,
  "update_time" BIGINT DEFAULT 0,
  "retry_count" INT DEFAULT 3,
  "timeout_ms" INT DEFAULT 30000
);

CREATE TABLE "now_cms_webhook_event" (
  "oid" VARCHAR(50) PRIMARY KEY,
  "webhook_oid" VARCHAR(50) NOT NULL,
  "event_type" VARCHAR(50) NOT NULL,
  "payload" TEXT,
  "status" VARCHAR(20) NOT NULL DEFAULT 'PENDING',
  "retry_count" INT DEFAULT 0,
  "response_status_code" INT,
  "response_body" TEXT,
  "error_message" VARCHAR(1000),
  "scheduled_time" BIGINT,
  "delivered_time" BIGINT,
  "item_status" VARCHAR(20) NOT NULL DEFAULT 'ENABLED',
  "delete_user" VARCHAR(50),
  "delete_time" BIGINT,
  "insert_user" VARCHAR(50),
  "update_user" VARCHAR(50),
  "insert_time" BIGINT DEFAULT 0,
  "update_time" BIGINT DEFAULT 0
);

CREATE TABLE "now_cms_comment" (
  "oid" VARCHAR(50) PRIMARY KEY,
  "cnt_oid" VARCHAR(50) NOT NULL,
  "parent_oid" VARCHAR(50),
  "body" VARCHAR(2000) NOT NULL,
  "item_status" VARCHAR(20) NOT NULL DEFAULT 'ENABLED',
  "delete_user" VARCHAR(50),
  "delete_time" BIGINT,
  "insert_user" VARCHAR(50) NOT NULL,
  "update_user" VARCHAR(50),
  "insert_time" BIGINT NOT NULL,
  "update_time" BIGINT,
  CONSTRAINT "uq_now_cms_comment_cnt_oid" UNIQUE ("cnt_oid", "oid")
);

CREATE TABLE "now_cms_content_review" (
  "oid" VARCHAR(50) PRIMARY KEY,
  "cnt_oid" VARCHAR(50) NOT NULL,
  "review_type" VARCHAR(20) NOT NULL,
  "reviewer_oid" VARCHAR(50),
  "feedback" VARCHAR(2000),
  "from_status" VARCHAR(20),
  "to_status" VARCHAR(20),
  "item_status" VARCHAR(20) NOT NULL DEFAULT 'ENABLED',
  "delete_user" VARCHAR(50),
  "delete_time" BIGINT,
  "insert_user" VARCHAR(50),
  "update_user" VARCHAR(50),
  "insert_time" BIGINT DEFAULT 0,
  "update_time" BIGINT DEFAULT 0
);

CREATE TABLE "now_cms_board" (
  "oid" VARCHAR(50) PRIMARY KEY,
  "board_type" VARCHAR(30),
  "dept_oid" VARCHAR(50),
  "write_yn" VARCHAR(1),
  "comment_yn" VARCHAR(1),
  "board_code" VARCHAR(60),
  "board_name" VARCHAR(250) NOT NULL,
  "board_slug" VARCHAR(250),
  "board_desc" VARCHAR(1000),
  "parent_oid" VARCHAR(50),
  "sort_order" BIGINT DEFAULT 0,
  "node_depth" INT DEFAULT 0,
  "full_path" VARCHAR(500),
  "owner_user_oid" VARCHAR(50),
  "default_yn" VARCHAR(1) DEFAULT 'N',
  "item_status" VARCHAR(20) NOT NULL DEFAULT 'ENABLED',
  "delete_user" VARCHAR(50),
  "delete_time" BIGINT,
  "insert_user" VARCHAR(50),
  "update_user" VARCHAR(50),
  "insert_time" BIGINT DEFAULT 0,
  "update_time" BIGINT DEFAULT 0
);

CREATE TABLE "now_cms_cnt_board" (
  "oid" VARCHAR(50) PRIMARY KEY,
  "cnt_oid" VARCHAR(50) NOT NULL,
  "board_oid" VARCHAR(50) NOT NULL,
  "sort_order" BIGINT DEFAULT 0,
  "primary_yn" VARCHAR(1) NOT NULL DEFAULT 'N',
  "item_status" VARCHAR(20) NOT NULL DEFAULT 'ENABLED',
  "delete_user" VARCHAR(50),
  "delete_time" BIGINT,
  "insert_user" VARCHAR(50),
  "update_user" VARCHAR(50),
  "insert_time" BIGINT DEFAULT 0,
  "update_time" BIGINT DEFAULT 0
);

CREATE TABLE "now_corp_company" (
  "oid" VARCHAR(50) PRIMARY KEY,
  "comp_name" VARCHAR(100) NOT NULL,
  "comp_id" VARCHAR(50) NOT NULL,
  "group_oid" VARCHAR(50) NOT NULL,
  "user_count" BIGINT DEFAULT 0,
  "comp_note" VARCHAR(250),
  "subscribe_time" BIGINT DEFAULT 0,
  "unsubscribe_time" BIGINT DEFAULT 0,
  "subscribe_yn" VARCHAR(1) DEFAULT 'Y',
  "first_str" VARCHAR(250),
  "second_str" VARCHAR(250),
  "third_str" VARCHAR(250),
  "item_status" VARCHAR(20) NOT NULL DEFAULT 'ENABLED',
  "insert_user" VARCHAR(50),
  "update_user" VARCHAR(50),
  "delete_user" VARCHAR(50),
  "insert_time" BIGINT DEFAULT 0,
  "update_time" BIGINT DEFAULT 0,
  "delete_time" BIGINT DEFAULT 0
);

CREATE TABLE "now_corp_group" (
  "oid" VARCHAR(50) PRIMARY KEY,
  "parent_oid" VARCHAR(50),
  "full_path" VARCHAR(500),
  "sort_order" BIGINT DEFAULT 0,
  "node_depth" INTEGER DEFAULT 0,
  "group_type" VARCHAR(50) NOT NULL,
  "group_id" VARCHAR(50),
  "group_name" VARCHAR(100) NOT NULL,
  "group_note" VARCHAR(250),
  "first_str" VARCHAR(250),
  "second_str" VARCHAR(250),
  "third_str" VARCHAR(250),
  "item_status" VARCHAR(20) NOT NULL DEFAULT 'ENABLED',
  "insert_user" VARCHAR(50),
  "update_user" VARCHAR(50),
  "delete_user" VARCHAR(50),
  "insert_time" BIGINT DEFAULT 0,
  "update_time" BIGINT DEFAULT 0,
  "delete_time" BIGINT DEFAULT 0
);

CREATE TABLE "now_corp_schema" (
  "oid" VARCHAR(50) PRIMARY KEY,
  "comp_oid" VARCHAR(50) NOT NULL,
  "schema_id" VARCHAR(200),
  "schema_title" VARCHAR(200) NOT NULL,
  "sort_order" BIGINT DEFAULT 0,
  "item_status" VARCHAR(20) NOT NULL DEFAULT 'ENABLED',
  "insert_user" VARCHAR(50),
  "update_user" VARCHAR(50),
  "delete_user" VARCHAR(50),
  "insert_time" BIGINT DEFAULT 0,
  "update_time" BIGINT DEFAULT 0,
  "delete_time" BIGINT DEFAULT 0
);

CREATE TABLE "now_ct_client" (
  "oid" VARCHAR(50) PRIMARY KEY,
  "comp_oid" VARCHAR(50) NOT NULL,
  "group_oid" VARCHAR(50) NOT NULL,
  "client_id" VARCHAR(250) NOT NULL,
  "client_secret" VARCHAR(250) NOT NULL,
  "client_name" VARCHAR(250) NOT NULL,
  "client_app" VARCHAR(250),
  "client_type" VARCHAR(250),
  "grant_types" VARCHAR(250),
  "check_uri_yn" VARCHAR(1) NOT NULL DEFAULT 'Y',
  "check_ip_yn" VARCHAR(1) NOT NULL DEFAULT 'Y',
  "check_user_yn" VARCHAR(1) NOT NULL DEFAULT 'Y',
  "two_factor_yn" VARCHAR(1) NOT NULL DEFAULT 'Y',
  "client_valid_time" BIGINT DEFAULT 0,
  "max_login_count" INT DEFAULT 0,
  "next_age" INT DEFAULT 0,
  "max_age" INT DEFAULT 0,
  "start_time" BIGINT DEFAULT 0,
  "end_time" BIGINT DEFAULT 0,
  "sort_order" BIGINT DEFAULT 0,
  "eam_yn" VARCHAR(1) DEFAULT 'Y',
  "http_link" VARCHAR(250),
  "custom_type" VARCHAR(100),
  "first_str" VARCHAR(250),
  "second_str" VARCHAR(250),
  "third_str" VARCHAR(100),
  "fourth_str" VARCHAR(100),
  "fifth_str" VARCHAR(50),
  "sixth_str" VARCHAR(50),
  "item_status" VARCHAR(20) NOT NULL DEFAULT 'ENABLED',
  "insert_user" VARCHAR(50),
  "update_user" VARCHAR(50),
  "delete_user" VARCHAR(50),
  "insert_time" BIGINT DEFAULT 0,
  "update_time" BIGINT DEFAULT 0,
  "delete_time" BIGINT DEFAULT 0
);

CREATE TABLE "now_ct_client_uri" (
  "oid" VARCHAR(50) PRIMARY KEY,
  "comp_oid" VARCHAR(50) NOT NULL,
  "client_oid" VARCHAR(50) NOT NULL,
  "uri_type" VARCHAR(50) NOT NULL,
  "client_uri" VARCHAR(4000) NOT NULL,
  "item_status" VARCHAR(20) NOT NULL DEFAULT 'ENABLED',
  "insert_user" VARCHAR(50),
  "update_user" VARCHAR(50),
  "delete_user" VARCHAR(50),
  "insert_time" BIGINT DEFAULT 0,
  "update_time" BIGINT DEFAULT 0,
  "delete_time" BIGINT DEFAULT 0
);

CREATE TABLE "now_ct_client_user" (
  "oid" VARCHAR(50) PRIMARY KEY,
  "comp_oid" VARCHAR(50) NOT NULL,
  "client_oid" VARCHAR(50) NOT NULL,
  "user_oid" VARCHAR(50) NOT NULL,
  "item_status" VARCHAR(20) NOT NULL DEFAULT 'ENABLED',
  "insert_user" VARCHAR(50),
  "update_user" VARCHAR(50),
  "delete_user" VARCHAR(50),
  "insert_time" BIGINT DEFAULT 0,
  "update_time" BIGINT DEFAULT 0,
  "delete_time" BIGINT DEFAULT 0
);

CREATE TABLE "now_flm_file_folder" (
  "oid" VARCHAR(50) PRIMARY KEY,
  "parent_oid" VARCHAR(50),
  "full_path" VARCHAR(500),
  "sort_order" BIGINT DEFAULT 0,
  "node_depth" INTEGER DEFAULT 0,
  "folder_name" VARCHAR(250) NOT NULL,
  "folder_type" VARCHAR(50) NOT NULL DEFAULT 'NORMAL',
  "owner_oid" VARCHAR(20) NOT NULL,
  "folder_note" VARCHAR(500),
  "item_status" VARCHAR(20) NOT NULL DEFAULT 'ENABLED',
  "insert_user" VARCHAR(50),
  "update_user" VARCHAR(50),
  "delete_user" VARCHAR(50),
  "insert_time" BIGINT DEFAULT 0,
  "update_time" BIGINT DEFAULT 0,
  "delete_time" BIGINT DEFAULT 0
);

CREATE TABLE "now_flm_file" (
  "oid" VARCHAR(50) PRIMARY KEY,
  "folder_oid" VARCHAR(50) NOT NULL,
  "file_name" VARCHAR(250) NOT NULL,
  "file_ext" VARCHAR(10),
  "file_type" VARCHAR(20) NOT NULL DEFAULT 'FILE',
  "content_type" VARCHAR(250),
  "current_item_oid" VARCHAR(50) NOT NULL,
  "current_version_no" INTEGER DEFAULT 1,
  "file_size" BIGINT DEFAULT 0,
  "thumbnail_path" VARCHAR(1000),
  "file_status" VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
  "lock_yn" VARCHAR(1) NOT NULL DEFAULT 'N',
  "lock_user_oid" VARCHAR(50),
  "lock_time" BIGINT DEFAULT 0,
  "file_desc" VARCHAR(2000),
  "tag_text" VARCHAR(2000),
  "down_count" BIGINT DEFAULT 0,
  "item_status" VARCHAR(20) NOT NULL DEFAULT 'ENABLED',
  "insert_user" VARCHAR(50),
  "update_user" VARCHAR(50),
  "delete_user" VARCHAR(50),
  "insert_time" BIGINT DEFAULT 0,
  "update_time" BIGINT DEFAULT 0,
  "delete_time" BIGINT DEFAULT 0
);

CREATE TABLE "now_flm_file_item" (
  "oid" VARCHAR(50) PRIMARY KEY,
  "file_oid" VARCHAR(50) NOT NULL,
  "version_no" INTEGER NOT NULL DEFAULT 1,
  "source_type" VARCHAR(20) NOT NULL DEFAULT 'UPLOAD',
  "source_id" VARCHAR(500),
  "source_version" VARCHAR(500),
  "source_uri" VARCHAR(1000),
  "source_modified_time" BIGINT DEFAULT 0,
  "item_name" VARCHAR(500) NOT NULL,
  "item_ext" VARCHAR(50),
  "content_type" VARCHAR(255),
  "thumbnail_path" VARCHAR(1000),
  "file_size" BIGINT DEFAULT 0,
  "file_hash" VARCHAR(64),
  "storage_type" VARCHAR(20) NOT NULL DEFAULT 'LOCAL',
  "storage_bucket" VARCHAR(255),
  "storage_key" VARCHAR(1000) NOT NULL,
  "text_content" TEXT,
  "upload_status" VARCHAR(20) NOT NULL DEFAULT 'PENDING',
  "scan_status" VARCHAR(20) NOT NULL DEFAULT 'NONE',
  "parse_status" VARCHAR(20) NOT NULL DEFAULT 'READY',
  "image_width" INTEGER,
  "image_height" INTEGER,
  "video_duration" BIGINT DEFAULT 0,
  "page_count" INTEGER DEFAULT 0,
  "item_status" VARCHAR(20) NOT NULL DEFAULT 'ENABLED',
  "insert_user" VARCHAR(50),
  "update_user" VARCHAR(50),
  "delete_user" VARCHAR(50),
  "insert_time" BIGINT DEFAULT 0,
  "update_time" BIGINT DEFAULT 0,
  "delete_time" BIGINT DEFAULT 0
);

CREATE TABLE "now_flm_file_asset" (
  "oid" VARCHAR(50) PRIMARY KEY,
  "file_oid" VARCHAR(50) NOT NULL,
  "file_item_oid" VARCHAR(50) NOT NULL,
  "asset_type" VARCHAR(30) NOT NULL,
  "asset_option" VARCHAR(255) NOT NULL DEFAULT 'DEFAULT',
  "asset_status" VARCHAR(20) NOT NULL DEFAULT 'PENDING',
  "page_no" INTEGER DEFAULT 0,
  "storage_type" VARCHAR(20) NOT NULL DEFAULT 'LOCAL',
  "storage_bucket" VARCHAR(255),
  "storage_key" VARCHAR(1000),
  "content_type" VARCHAR(255),
  "content_size" BIGINT DEFAULT 0,
  "content_text" TEXT,
  "image_width" INTEGER,
  "image_height" INTEGER,
  "lang_code" VARCHAR(20),
  "error_msg" VARCHAR(2000),
  "item_status" VARCHAR(20) NOT NULL DEFAULT 'ENABLED',
  "insert_user" VARCHAR(50),
  "update_user" VARCHAR(50),
  "delete_user" VARCHAR(50),
  "insert_time" BIGINT DEFAULT 0,
  "update_time" BIGINT DEFAULT 0,
  "delete_time" BIGINT DEFAULT 0
);

CREATE TABLE "now_flm_attach" (
  "oid" VARCHAR(50) PRIMARY KEY,
  "biz_type" VARCHAR(20) NOT NULL,
  "biz_oid" VARCHAR(50) NOT NULL,
  "biz_title" VARCHAR(250) NOT NULL,
  "file_count" INT DEFAULT 0,
  "file_size" BIGINT DEFAULT 0,
  "item_status" VARCHAR(20) NOT NULL DEFAULT 'ENABLED',
  "insert_user" VARCHAR(50),
  "update_user" VARCHAR(50),
  "delete_user" VARCHAR(50),
  "insert_time" BIGINT DEFAULT 0,
  "update_time" BIGINT DEFAULT 0,
  "delete_time" BIGINT DEFAULT 0
);

CREATE TABLE "now_hr_group" (
  "oid" VARCHAR(50) PRIMARY KEY,
  "parent_oid" VARCHAR(50),
  "full_path" VARCHAR(500),
  "sort_order" BIGINT,
  "node_depth" INTEGER,
  "group_type" VARCHAR(20) NOT NULL,
  "group_id" VARCHAR(50) NOT NULL,
  "group_name" VARCHAR(100) NOT NULL,
  "owner_oid" VARCHAR(50),
  "group_note" VARCHAR(250),
  "sync_yn" VARCHAR(1),
  "sync_source" VARCHAR(20),
  "first_str" VARCHAR(250),
  "second_str" VARCHAR(250),
  "third_str" VARCHAR(250),
  "item_status" VARCHAR(20) NOT NULL DEFAULT 'ENABLED',
  "insert_user" VARCHAR(50),
  "update_user" VARCHAR(50),
  "delete_user" VARCHAR(50),
  "insert_time" BIGINT,
  "update_time" BIGINT,
  "delete_time" BIGINT
);

CREATE TABLE "now_hr_group_meta" (
  "oid" VARCHAR(50) PRIMARY KEY,
  "group_oid" VARCHAR(50) NOT NULL,
  "meta_type" VARCHAR(20) NOT NULL,
  "meta_value" VARCHAR(4000) NOT NULL,
  "type_oid" VARCHAR(50),
  "meta_name" VARCHAR(250) NOT NULL,
  "item_status" VARCHAR(20) NOT NULL DEFAULT 'ENABLED',
  "insert_user" VARCHAR(50),
  "update_user" VARCHAR(50),
  "delete_user" VARCHAR(50),
  "insert_time" BIGINT,
  "update_time" BIGINT,
  "delete_time" BIGINT
);

CREATE TABLE "now_hr_group_user" (
  "oid" VARCHAR(50) PRIMARY KEY,
  "group_oid" VARCHAR(50) NOT NULL,
  "user_oid" VARCHAR(50) NOT NULL,
  "job_oid" VARCHAR(50),
  "org_yn" VARCHAR(1),
  "sort_order" BIGINT,
  "other_note" VARCHAR(250),
  "join_time" BIGINT,
  "start_time" BIGINT,
  "end_time" BIGINT,
  "sync_yn" VARCHAR(1),
  "sync_source" VARCHAR(20),
  "first_str" VARCHAR(250),
  "second_str" VARCHAR(250),
  "third_str" VARCHAR(250),
  "item_status" VARCHAR(20) NOT NULL DEFAULT 'ENABLED',
  "insert_user" VARCHAR(50),
  "update_user" VARCHAR(50),
  "delete_user" VARCHAR(50),
  "insert_time" BIGINT,
  "update_time" BIGINT,
  "delete_time" BIGINT
);

CREATE TABLE "now_hr_user" (
  "oid" VARCHAR(50) PRIMARY KEY,
  "user_id" VARCHAR(50) NOT NULL,
  "user_status" VARCHAR(20) NOT NULL,
  "user_division" VARCHAR(20) NOT NULL,
  "dept_oid" VARCHAR(50),
  "user_name" VARCHAR(200) NOT NULL,
  "family_name" VARCHAR(30),
  "given_name" VARCHAR(30),
  "middle_name" VARCHAR(30),
  "user_alias" VARCHAR(200),
  "user_email" VARCHAR(200),
  "user_email_enc" VARCHAR(500),
  "user_email_hash" VARCHAR(65),
  "email_vf_yn" VARCHAR(1) NOT NULL,
  "hand_phone" VARCHAR(20),
  "hand_phone_enc" VARCHAR(100),
  "hand_phone_hash" VARCHAR(65),
  "phone_vf_yn" VARCHAR(1) NOT NULL,
  "user_gender" VARCHAR(1),
  "birth_day" VARCHAR(30),
  "personal_email" VARCHAR(200),
  "personal_email_enc" VARCHAR(500),
  "personal_email_hash" VARCHAR(65),
  "home_phone" VARCHAR(20),
  "home_phone_enc" VARCHAR(100),
  "home_phone_hash" VARCHAR(65),
  "position_oid" VARCHAR(50),
  "grade_oid" VARCHAR(50),
  "duty_oid" VARCHAR(50),
  "user_picture" VARCHAR(250),
  "user_locale" VARCHAR(10),
  "user_note" VARCHAR(250),
  "sync_yn" VARCHAR(1),
  "sync_source" VARCHAR(20),
  "del_user_id" VARCHAR(50),
  "first_str" VARCHAR(250),
  "second_str" VARCHAR(250),
  "third_str" VARCHAR(250),
  "item_status" VARCHAR(20) NOT NULL DEFAULT 'ENABLED',
  "insert_user" VARCHAR(50),
  "update_user" VARCHAR(50),
  "delete_user" VARCHAR(50),
  "insert_time" BIGINT,
  "update_time" BIGINT,
  "delete_time" BIGINT
);

CREATE TABLE "now_hr_user_meta" (
  "oid" VARCHAR(50) PRIMARY KEY,
  "user_oid" VARCHAR(50) NOT NULL,
  "meta_type" VARCHAR(50) NOT NULL,
  "meta_value" VARCHAR(4000) NOT NULL,
  "meta_name" VARCHAR(250) NOT NULL,
  "item_status" VARCHAR(20) NOT NULL DEFAULT 'ENABLED',
  "insert_user" VARCHAR(50),
  "update_user" VARCHAR(50),
  "delete_user" VARCHAR(50),
  "insert_time" BIGINT,
  "update_time" BIGINT,
  "delete_time" BIGINT
);

CREATE TABLE "now_login_alk" (
  "oid" VARCHAR(50) PRIMARY KEY,
  "comp_oid" VARCHAR(50) NOT NULL,
  "alk_type" VARCHAR(20) NOT NULL,
  "alk_site" VARCHAR(20) NOT NULL,
  "alk_id" VARCHAR(250) NOT NULL,
  "user_oid" VARCHAR(50) NOT NULL,
  "user_id" VARCHAR(50),
  "alk_note" VARCHAR(250),
  "first_str" VARCHAR(250),
  "second_str" VARCHAR(250),
  "third_str" VARCHAR(250),
  "fourth_str" VARCHAR(250),
  "fifth_str" VARCHAR(250),
  "custom_info" VARCHAR(2000),
  "item_status" VARCHAR(20) NOT NULL DEFAULT 'ENABLED',
  "insert_user" VARCHAR(50),
  "update_user" VARCHAR(50),
  "delete_user" VARCHAR(50),
  "insert_time" BIGINT DEFAULT 0,
  "update_time" BIGINT DEFAULT 0,
  "delete_time" BIGINT DEFAULT 0
);

CREATE TABLE "now_login_config" (
  "oid" VARCHAR(50) PRIMARY KEY,
  "config_id" VARCHAR(50) NOT NULL,
  "config_group" VARCHAR(50) NOT NULL,
  "config_title" VARCHAR(250) NOT NULL,
  "config_value" VARCHAR(4000) NOT NULL,
  "item_status" VARCHAR(20) NOT NULL DEFAULT 'ENABLED',
  "insert_user" VARCHAR(50),
  "update_user" VARCHAR(50),
  "delete_user" VARCHAR(50),
  "insert_time" BIGINT DEFAULT 0,
  "update_time" BIGINT DEFAULT 0,
  "delete_time" BIGINT DEFAULT 0
);

CREATE TABLE "now_login_history" (
  "oid" VARCHAR(50) PRIMARY KEY,
  "comp_oid" VARCHAR(50) NOT NULL,
  "user_oid" VARCHAR(50),
  "user_id" VARCHAR(100) NOT NULL,
  "user_name" VARCHAR(250),
  "client_oid" VARCHAR(50),
  "client_id" VARCHAR(250),
  "login_ip" VARCHAR(50) NOT NULL,
  "session_id" VARCHAR(250),
  "success_yn" VARCHAR(1) DEFAULT 'Y',
  "user_type" VARCHAR(50) NOT NULL,
  "auth_type" VARCHAR(50) NOT NULL,
  "message" VARCHAR(2000),
  "first_str" VARCHAR(250),
  "second_str" VARCHAR(250),
  "custom_info" VARCHAR(2000),
  "item_status" VARCHAR(20) NOT NULL DEFAULT 'ENABLED',
  "insert_user" VARCHAR(50),
  "update_user" VARCHAR(50),
  "delete_user" VARCHAR(50),
  "insert_time" BIGINT DEFAULT 0,
  "update_time" BIGINT DEFAULT 0,
  "delete_time" BIGINT DEFAULT 0
);

CREATE TABLE "now_login_in_user" (
  "oid" VARCHAR(50) PRIMARY KEY,
  "comp_oid" VARCHAR(50) NOT NULL,
  "user_oid" VARCHAR(50) NOT NULL,
  "client_oid" VARCHAR(50) NOT NULL,
  "login_ip" VARCHAR(60),
  "auth_method" VARCHAR(20),
  "login_device" VARCHAR(20),
  "once_id" VARCHAR(100),
  "session_id" VARCHAR(100),
  "device_id" VARCHAR(100),
  "bws_enc_value" VARCHAR(250),
  "login_param" VARCHAR(1000),
  "expired_yn" VARCHAR(1) DEFAULT 'Y',
  "expired_time" BIGINT DEFAULT 0,
  "expired_cause" VARCHAR(250),
  "start_time" BIGINT DEFAULT 0,
  "next_age" INT DEFAULT 0,
  "next_expired_time" BIGINT DEFAULT 0,
  "max_expired_time" BIGINT DEFAULT 0,
  "last_conn_time" BIGINT DEFAULT 0,
  "first_str" VARCHAR(250),
  "second_str" VARCHAR(250),
  "third_str" VARCHAR(250),
  "fourth_str" VARCHAR(250),
  "fifth_str" VARCHAR(250),
  "custom_info" VARCHAR(2000),
  "item_status" VARCHAR(20) NOT NULL DEFAULT 'ENABLED',
  "insert_user" VARCHAR(50),
  "update_user" VARCHAR(50),
  "delete_user" VARCHAR(50),
  "insert_time" BIGINT DEFAULT 0,
  "update_time" BIGINT DEFAULT 0,
  "delete_time" BIGINT DEFAULT 0
);

CREATE TABLE "now_login_user_info" (
  "oid" VARCHAR(50) PRIMARY KEY,
  "comp_oid" VARCHAR(50) NOT NULL,
  "user_id" VARCHAR(50) NOT NULL,
  "pass_word" VARCHAR(250) NOT NULL,
  "password_salt" VARCHAR(100),
  "login_status" VARCHAR(20) NOT NULL,
  "login_enc_value" VARCHAR(250),
  "two_factor_yn" VARCHAR(1) NOT NULL DEFAULT 'Y',
  "locked_yn" VARCHAR(1) NOT NULL DEFAULT 'Y',
  "locked_time" BIGINT DEFAULT 0,
  "hr_access_yn" VARCHAR(1),
  "hr_linked_yn" VARCHAR(1),
  "pass_fail_count" INT DEFAULT 0,
  "pass_fail_time" BIGINT DEFAULT 0,
  "pass_changed_time" BIGINT DEFAULT 0,
  "last_login_time" BIGINT DEFAULT 0,
  "pre_login_time" BIGINT DEFAULT 0,
  "logged_count" INT DEFAULT 0,
  "login_start_time" BIGINT DEFAULT 0,
  "login_end_time" BIGINT DEFAULT 0,
  "item_status" VARCHAR(20) NOT NULL DEFAULT 'ENABLED',
  "insert_user" VARCHAR(50),
  "update_user" VARCHAR(50),
  "delete_user" VARCHAR(50),
  "insert_time" BIGINT DEFAULT 0,
  "update_time" BIGINT DEFAULT 0,
  "delete_time" BIGINT DEFAULT 0
);

CREATE TABLE "now_share_config" (
  "oid" VARCHAR(50) PRIMARY KEY,
  "config_id" VARCHAR(50) NOT NULL,
  "group_oid" VARCHAR(50) NOT NULL,
  "config_title" VARCHAR(250) NOT NULL,
  "config_value" VARCHAR(4000) NOT NULL,
  "config_info" VARCHAR(1000),
  "update_user" VARCHAR(50),
  "insert_user" VARCHAR(50),
  "insert_time" BIGINT DEFAULT 0,
  "update_time" BIGINT DEFAULT 0,
  "delete_user" VARCHAR(50),
  "delete_time" BIGINT DEFAULT 0,
  "item_status" VARCHAR(20) NOT NULL DEFAULT 'ENABLED'
);

CREATE TABLE "now_share_code" (
  "oid" VARCHAR(50) PRIMARY KEY,
  "code_type" VARCHAR(20) NOT NULL,
  "code" VARCHAR(200) NOT NULL,
  "code_name" VARCHAR(200) NOT NULL,
  "code_note" VARCHAR(2000),
  "sort_order" BIGINT DEFAULT 0,
  "update_user" VARCHAR(50),
  "insert_user" VARCHAR(50),
  "insert_time" BIGINT DEFAULT 0,
  "update_time" BIGINT DEFAULT 0,
  "delete_user" VARCHAR(50),
  "delete_time" BIGINT DEFAULT 0,
  "item_status" VARCHAR(20) NOT NULL DEFAULT 'ENABLED'
);

CREATE TABLE "now_share_group" (
  "deletion_id" VARCHAR(36),
  "prior_status" VARCHAR(20),
  "oid" VARCHAR(50) PRIMARY KEY,
  "parent_oid" VARCHAR(50),
  "full_path" VARCHAR(500),
  "sort_order" BIGINT DEFAULT 0,
  "node_depth" INTEGER DEFAULT 0,
  "group_type" VARCHAR(50) NOT NULL,
  "group_id" VARCHAR(50),
  "group_name" VARCHAR(100) NOT NULL,
  "group_note" VARCHAR(250),
  "first_str" VARCHAR(250),
  "second_str" VARCHAR(250),
  "third_str" VARCHAR(250),
  "update_user" VARCHAR(50),
  "insert_user" VARCHAR(50),
  "insert_time" BIGINT DEFAULT 0,
  "update_time" BIGINT DEFAULT 0,
  "delete_user" VARCHAR(50),
  "delete_time" BIGINT DEFAULT 0,
  "item_status" VARCHAR(20) NOT NULL DEFAULT 'ENABLED'
);

CREATE TABLE "now_share_server_key" (
  "oid" VARCHAR(50) PRIMARY KEY,
  "key_type" VARCHAR(20) NOT NULL,
  "public_key" VARCHAR(2000) NOT NULL,
  "private_key" VARCHAR(4000) NOT NULL,
  "key_version" INT DEFAULT 0,
  "expired" VARCHAR(1),
  "expired_time" BIGINT DEFAULT 0,
  "update_user" VARCHAR(50),
  "insert_user" VARCHAR(50),
  "insert_time" BIGINT DEFAULT 0,
  "update_time" BIGINT DEFAULT 0,
  "delete_user" VARCHAR(50),
  "delete_time" BIGINT DEFAULT 0,
  "item_status" VARCHAR(20) NOT NULL DEFAULT 'ENABLED'
);

CREATE TABLE "now_share_auth_code" (
  "oid" VARCHAR(50) PRIMARY KEY,
  "user_oid" VARCHAR(50),
  "user_id" VARCHAR(100) NOT NULL,
  "client_oid" VARCHAR(50),
  "client_id" VARCHAR(250),
  "sid" VARCHAR(100),
  "query_string" VARCHAR(2000),
  "custom_info" VARCHAR(4000),
  "expired" VARCHAR(1),
  "max_expired_time" BIGINT DEFAULT 0,
  "expired_time" BIGINT DEFAULT 0,
  "insert_user" VARCHAR(50),
  "insert_time" BIGINT DEFAULT 0,
  "update_user" VARCHAR(50),
  "update_time" BIGINT DEFAULT 0,
  "delete_user" VARCHAR(50),
  "delete_time" BIGINT DEFAULT 0,
  "item_status" VARCHAR(20) NOT NULL DEFAULT 'ENABLED'
);

CREATE TABLE "now_share_ip_filter" (
  "oid" VARCHAR(50) PRIMARY KEY,
  "entity_oid" VARCHAR(50),
  "entity_type" VARCHAR(20) NOT NULL,
  "ip_title" VARCHAR(250) NOT NULL,
  "ip_value" VARCHAR(100) NOT NULL,
  "ip_type" VARCHAR(20) NOT NULL,
  "access_type" VARCHAR(20) NOT NULL,
  "update_user" VARCHAR(50),
  "insert_user" VARCHAR(50),
  "insert_time" BIGINT DEFAULT 0,
  "update_time" BIGINT DEFAULT 0,
  "delete_user" VARCHAR(50),
  "delete_time" BIGINT DEFAULT 0,
  "item_status" VARCHAR(20) NOT NULL DEFAULT 'ENABLED'
);

CREATE TABLE "now_share_history" (
  "oid" VARCHAR(50) PRIMARY KEY,
  "session_id" VARCHAR(100) NOT NULL,
  "request_id" VARCHAR(100) NOT NULL,
  "request_seq" INT DEFAULT 0,
  "client_oid" VARCHAR(50),
  "event_time" BIGINT DEFAULT 0,
  "actor_user_oid" VARCHAR(50),
  "actor_client_ip" VARCHAR(50),
  "actor_user_agent" VARCHAR(250),
  "action_type" VARCHAR(50) NOT NULL,
  "target_type" VARCHAR(50) NOT NULL,
  "target_oid" VARCHAR(50),
  "target_key1" VARCHAR(250),
  "target_key2" VARCHAR(250),
  "target_version" INT DEFAULT 0,
  "hist_summary" VARCHAR(500),
  "hist_reason" VARCHAR(500),
  "hist_before" TEXT,
  "hist_after" TEXT,
  "hist_system" VARCHAR(20),
  "hist_checksum" VARCHAR(100) NOT NULL,
  "rollback_oid" VARCHAR(50),
  "first_str" VARCHAR(250),
  "second_str" VARCHAR(250),
  "third_str" VARCHAR(250),
  "insert_user" VARCHAR(100),
  "insert_time" BIGINT DEFAULT 0
);

CREATE TABLE "now_share_db_cache" (
  "cache_id" BYTEA PRIMARY KEY CHECK (octet_length("cache_id") = 16),
  "key_hash" BIGINT NOT NULL DEFAULT 0,
  "cache_key" BYTEA NOT NULL CHECK (octet_length("cache_key") <= 512),
  "cache_group" VARCHAR(50) NOT NULL,
  "cache_value" BYTEA NOT NULL,
  "byte_size" BIGINT NOT NULL DEFAULT 0,
  "insert_time" BIGINT NOT NULL DEFAULT 0,
  "expires_at" BIGINT
);

CREATE TABLE "now_share_solid_cache" (
  "cache_id" BYTEA PRIMARY KEY CHECK (octet_length("cache_id") = 16),
  "key_hash" BIGINT NOT NULL DEFAULT 0,
  "cache_key" BYTEA NOT NULL CHECK (octet_length("cache_key") <= 512),
  "cache_group" VARCHAR(50) NOT NULL,
  "cache_value" BYTEA NOT NULL,
  "byte_size" BIGINT NOT NULL DEFAULT 0,
  "insert_time" BIGINT NOT NULL DEFAULT 0,
  "expires_at" BIGINT
);

CREATE TABLE "now_share_message" (
  "comp_oid" VARCHAR(50) NOT NULL,
  "language_code" VARCHAR(8) NOT NULL,
  "message_key" VARCHAR(100) NOT NULL,
  "message_text" VARCHAR(500) NOT NULL,
  "version_no" BIGINT NOT NULL,
  PRIMARY KEY ("comp_oid", "language_code", "message_key")
);

CREATE TABLE "now_sync_connector" (
  "oid" VARCHAR(50) PRIMARY KEY,
  "connector_name" VARCHAR(100) NOT NULL,
  "connector_type" VARCHAR(30) NOT NULL,
  "source_root" VARCHAR(1000),
  "config_json" TEXT,
  "last_sync_time" BIGINT DEFAULT 0,
  "last_success_time" BIGINT DEFAULT 0,
  "last_cursor" VARCHAR(2000),
  "item_status" VARCHAR(20) NOT NULL DEFAULT 'ENABLED',
  "insert_user" VARCHAR(50),
  "update_user" VARCHAR(50),
  "delete_user" VARCHAR(50),
  "insert_time" BIGINT DEFAULT 0,
  "update_time" BIGINT DEFAULT 0,
  "delete_time" BIGINT DEFAULT 0
);

CREATE TABLE "now_sync_run" (
  "oid" VARCHAR(50) PRIMARY KEY,
  "connector_oid" VARCHAR(50) NOT NULL,
  "run_type" VARCHAR(20) NOT NULL,
  "run_status" VARCHAR(20) NOT NULL DEFAULT 'READY',
  "external_run_id" VARCHAR(100),
  "start_time" BIGINT DEFAULT 0,
  "end_time" BIGINT DEFAULT 0,
  "scaned_count" BIGINT DEFAULT 0,
  "created_count" BIGINT DEFAULT 0,
  "updated_count" BIGINT DEFAULT 0,
  "deleted_count" BIGINT DEFAULT 0,
  "moved_count" BIGINT DEFAULT 0,
  "skipped_count" BIGINT DEFAULT 0,
  "error_count" BIGINT DEFAULT 0,
  "start_cursor" VARCHAR(2000),
  "end_cursor" VARCHAR(2000),
  "error_code" VARCHAR(100),
  "error_msg" VARCHAR(2000),
  "insert_user" VARCHAR(50),
  "update_user" VARCHAR(50),
  "insert_time" BIGINT DEFAULT 0,
  "update_time" BIGINT DEFAULT 0
);

CREATE TABLE "now_sync_source_mapping" (
  "oid" VARCHAR(50) PRIMARY KEY,
  "connector_oid" VARCHAR(50) NOT NULL,
  "source_id" VARCHAR(1000) NOT NULL,
  "source_parent_id" VARCHAR(1000),
  "source_type" VARCHAR(20) NOT NULL,
  "source_name" VARCHAR(500),
  "source_path" VARCHAR(2000),
  "source_uri" VARCHAR(2000),
  "source_version" VARCHAR(500),
  "source_etag" VARCHAR(500),
  "source_size" BIGINT DEFAULT 0,
  "source_modified_time" BIGINT DEFAULT 0,
  "folder_oid" VARCHAR(50),
  "file_oid" VARCHAR(50),
  "file_item_oid" VARCHAR(50),
  "last_seen_run_oid" VARCHAR(50),
  "last_sync_run_oid" VARCHAR(50),
  "last_seen_time" BIGINT DEFAULT 0,
  "last_sync_time" BIGINT DEFAULT 0,
  "sync_status" VARCHAR(20) NOT NULL DEFAULT 'PENDING',
  "last_error_code" VARCHAR(100),
  "last_error_msg" VARCHAR(2000),
  "last_error_time" BIGINT DEFAULT 0,
  "item_status" VARCHAR(20) NOT NULL DEFAULT 'NORMAL',
  "insert_user" VARCHAR(50),
  "update_user" VARCHAR(50),
  "delete_user" VARCHAR(50),
  "insert_time" BIGINT DEFAULT 0,
  "update_time" BIGINT DEFAULT 0,
  "delete_time" BIGINT DEFAULT 0
);

CREATE UNIQUE INDEX "uk_now_am_role_comp_role_id" ON "now_am_role" ("role_id");

CREATE INDEX "idx_now_am_role_comp_group" ON "now_am_role" ("group_oid");

CREATE INDEX "idx_now_am_role_comp_use" ON "now_am_role" ("item_status");

CREATE UNIQUE INDEX "uk_now_am_role_subject" ON "now_am_role_subject" ("role_oid", "subject_type", "subject_oid");

CREATE INDEX "idx_now_am_role_subject_lookup_time" ON "now_am_role_subject" ("subject_type", "subject_oid", "end_time", "start_time", "role_oid");

CREATE INDEX "idx_now_am_role_subject_role_time" ON "now_am_role_subject" ("role_oid", "end_time", "start_time");

CREATE UNIQUE INDEX "uk_now_am_role_perm" ON "now_am_role_perm" ("role_oid", "perm_oid");

CREATE INDEX "idx_now_am_role_perm_perm_oid" ON "now_am_role_perm" ("perm_oid");

CREATE UNIQUE INDEX "uk_now_am_perm_code" ON "now_am_perm" ("client_oid", "perm_code");

CREATE INDEX "idx_now_am_perm_policy_lookup" ON "now_am_perm" ("client_oid", "item_status", "res_type", "perm_action", "perm_scope");

CREATE INDEX "idx_now_am_perm_group" ON "now_am_perm" ("group_oid");

CREATE UNIQUE INDEX "uk_now_am_perm_subject" ON "now_am_perm_subject" ("perm_oid", "subject_type", "subject_oid", "effect_type");

CREATE INDEX "idx_now_am_perm_subject_lookup_time" ON "now_am_perm_subject" ("subject_type", "subject_oid", "effect_type", "end_time", "start_time", "perm_oid");

CREATE INDEX "idx_now_am_perm_subject_perm_time" ON "now_am_perm_subject" ("perm_oid", "effect_type", "end_time", "start_time");

CREATE UNIQUE INDEX "uk_now_am_perm_subject_cond" ON "now_am_perm_subject_cond" ("perm_subject_oid", "cond_type", "cond_oid");

CREATE INDEX "idx_now_am_perm_subject_cond_parent" ON "now_am_perm_subject_cond" ("perm_subject_oid");

CREATE UNIQUE INDEX "uk_now_am_resource_sort_order" ON "now_am_resource" ("parent_oid", "sort_order");

CREATE UNIQUE INDEX "uk_now_am_resource_res" ON "now_am_resource" ("client_oid", "res_type", "res_id");

CREATE INDEX "idx_now_am_resource_parent_list" ON "now_am_resource" ("parent_oid", "item_status", "sort_order");

CREATE INDEX "idx_now_am_resource_perm_hash" ON "now_am_resource" ("perm_hash_oid");

CREATE INDEX "idx_now_am_resource_list" ON "now_am_resource" ("client_oid", "res_type", "item_status", "sort_order");

CREATE INDEX "idx_now_am_resource_full_path" ON "now_am_resource" ("full_path");

CREATE UNIQUE INDEX "uk_now_am_perm_hash_code" ON "now_am_perm_hash" ("hash_code");

CREATE UNIQUE INDEX "uk_now_am_perm_hash_list" ON "now_am_perm_hash_list" ("hash_oid", "perm_oid");

CREATE INDEX "idx_now_am_perm_hash_list_perm_oid" ON "now_am_perm_hash_list" ("perm_oid");

CREATE INDEX "idx_now_cms_cnt_type_status_update_time" ON "now_cms_cnt" ("cnt_type", "cnt_status", "update_time");

CREATE INDEX "idx_now_cms_cnt_status_update_time" ON "now_cms_cnt" ("cnt_status", "update_time");

CREATE INDEX "idx_now_cms_cnt_owner_update_time" ON "now_cms_cnt" ("owner_user_oid", "update_time");

CREATE INDEX "idx_now_cms_cnt_title" ON "now_cms_cnt" ("cnt_title");

CREATE UNIQUE INDEX "uq_now_cms_cnt_rev_cnt_oid_version_no" ON "now_cms_cnt_rev" ("cnt_oid", "version_no");

CREATE INDEX "idx_now_cms_cnt_rev_cnt_insert_time" ON "now_cms_cnt_rev" ("cnt_oid", "insert_time");

CREATE INDEX "idx_now_cms_cnt_pub_evt_status_scheduled_time" ON "now_cms_cnt_pub_evt" ("pub_status", "scheduled_time");

CREATE UNIQUE INDEX "uq_now_cms_cnt_pub_evt_cnt_oid_sched_key" ON "now_cms_cnt_pub_evt" ("cnt_oid", "sched_key");

CREATE INDEX "idx_now_cms_cnt_pub_evt_cnt_status_scheduled_time" ON "now_cms_cnt_pub_evt" ("cnt_oid", "pub_status", "scheduled_time");

CREATE UNIQUE INDEX "uq_now_cms_route_locale_path" ON "now_cms_route" ("cnt_locale", "cnt_path");

CREATE INDEX "idx_now_cms_route_cnt_locale_primary" ON "now_cms_route" ("cnt_oid", "cnt_locale", "primary_yn");

CREATE UNIQUE INDEX "uq_now_cms_preview_token_hash" ON "now_cms_preview_token" ("token_hash");

CREATE INDEX "idx_now_cms_preview_token_scope_active" ON "now_cms_preview_token" ("cnt_oid", "cnt_locale", "cnt_path", "item_status");

CREATE INDEX "idx_now_cms_preview_token_expire_time" ON "now_cms_preview_token" ("expire_time");

CREATE INDEX "idx_now_cms_preview_token_status_update_time" ON "now_cms_preview_token" ("item_status", "update_time");

CREATE INDEX "idx_now_cms_cnt_media_ref_rev_sort" ON "now_cms_cnt_media_ref" ("cnt_oid", "rev_oid", "sort_order");

CREATE INDEX "idx_now_cms_cnt_media_ref_media" ON "now_cms_cnt_media_ref" ("media_oid");

CREATE INDEX "idx_now_cms_cnt_media_ref_field" ON "now_cms_cnt_media_ref" ("field_key");

CREATE INDEX "idx_now_cms_taxon_type_slug" ON "now_cms_taxon" ("taxon_type", "taxon_slug");

CREATE INDEX "idx_now_cms_taxon_parent" ON "now_cms_taxon" ("parent_oid");

CREATE INDEX "idx_now_cms_taxon_parent_sort" ON "now_cms_taxon" ("parent_oid", "sort_order");

CREATE INDEX "idx_now_cms_taxon_status" ON "now_cms_taxon" ("item_status");

CREATE INDEX "idx_now_cms_cnt_taxon_rev_sort" ON "now_cms_cnt_taxon" ("cnt_oid", "rev_oid", "sort_order");

CREATE INDEX "idx_now_cms_cnt_taxon_taxon_sort" ON "now_cms_cnt_taxon" ("taxon_oid", "sort_order");

CREATE INDEX "idx_now_cms_cnt_taxon_status" ON "now_cms_cnt_taxon" ("item_status");

CREATE INDEX "idx_now_cms_webhook_status" ON "now_cms_webhook" ("item_status");

CREATE INDEX "idx_now_cms_webhook_event_delivery" ON "now_cms_webhook_event" ("webhook_oid", "status", "scheduled_time");

CREATE INDEX "idx_now_cms_webhook_event_pending" ON "now_cms_webhook_event" ("status", "scheduled_time");

CREATE INDEX "idx_now_cms_comment_cnt_time" ON "now_cms_comment" ("cnt_oid", "insert_time", "oid");

CREATE INDEX "idx_now_cms_content_review_comp_cnt_time" ON "now_cms_content_review" ("cnt_oid", "insert_time");

CREATE UNIQUE INDEX "uq_now_cms_board_type_slug" ON "now_cms_board" ("board_type", "board_slug");

CREATE INDEX "idx_now_cms_board_parent" ON "now_cms_board" ("parent_oid");

CREATE INDEX "idx_now_cms_board_status" ON "now_cms_board" ("item_status");

CREATE INDEX "idx_now_cms_board_default" ON "now_cms_board" ("default_yn");

CREATE INDEX "idx_now_cms_board_owner" ON "now_cms_board" ("owner_user_oid");

CREATE UNIQUE INDEX "uq_now_cms_cnt_board_cnt_board" ON "now_cms_cnt_board" ("cnt_oid", "board_oid");

CREATE INDEX "idx_now_cms_cnt_board_board_sort" ON "now_cms_cnt_board" ("board_oid", "sort_order");

CREATE INDEX "idx_now_cms_cnt_board_cnt_primary" ON "now_cms_cnt_board" ("cnt_oid", "primary_yn");

CREATE UNIQUE INDEX "uk_now_corp_group_sort_order" ON "now_corp_group" ("parent_oid", "sort_order");

CREATE INDEX "idx_now_corp_group_parent_oid" ON "now_corp_group" ("parent_oid");

CREATE UNIQUE INDEX "uk_now_ct_client_client_id" ON "now_ct_client" ("client_id");

CREATE UNIQUE INDEX "uk_flm_folder_parent_name" ON "now_flm_file_folder" ("parent_oid", "folder_name");

CREATE INDEX "idx_flm_folder_parent_sort" ON "now_flm_file_folder" ("parent_oid", "sort_order");

CREATE INDEX "idx_flm_folder_full_path" ON "now_flm_file_folder" ("full_path");

CREATE INDEX "idx_flm_folder_owner" ON "now_flm_file_folder" ("owner_oid");

CREATE INDEX "idx_flm_folder_status" ON "now_flm_file_folder" ("item_status");

CREATE INDEX "idx_flm_file_folder_name" ON "now_flm_file" ("folder_oid", "file_name");

CREATE INDEX "idx_flm_file_current_item" ON "now_flm_file" ("current_item_oid");

CREATE INDEX "idx_flm_file_status" ON "now_flm_file" ("item_status");

CREATE UNIQUE INDEX "uk_flm_file_item_version" ON "now_flm_file_item" ("file_oid", "version_no");

CREATE INDEX "idx_flm_file_item_source" ON "now_flm_file_item" ("source_type", "source_id");

CREATE INDEX "idx_flm_file_item_file" ON "now_flm_file_item" ("file_oid", "insert_time");

CREATE INDEX "idx_flm_file_item_upload_status" ON "now_flm_file_item" ("upload_status", "insert_time");

CREATE INDEX "idx_flm_file_item_scan_status" ON "now_flm_file_item" ("scan_status", "insert_time");

CREATE INDEX "idx_flm_file_item_hash" ON "now_flm_file_item" ("file_hash");

CREATE INDEX "idx_flm_asset_item" ON "now_flm_file_asset" ("file_item_oid");

CREATE INDEX "idx_flm_asset_file" ON "now_flm_file_asset" ("file_oid");

CREATE UNIQUE INDEX "uk_now_flm_attach" ON "now_flm_attach" ("biz_type", "biz_oid");

CREATE UNIQUE INDEX "uk_now_hr_group_sort_order" ON "now_hr_group" ("parent_oid", "sort_order");

CREATE INDEX "idx_now_hr_group_comp_parent_use_sort" ON "now_hr_group" ("parent_oid", "item_status", "sort_order");

CREATE UNIQUE INDEX "uk_now_hr_group_comp_type_id" ON "now_hr_group" ("group_type", "group_id");

CREATE INDEX "idx_now_hr_group_comp_type_use_sort" ON "now_hr_group" ("group_type", "item_status", "sort_order");

CREATE INDEX "idx_now_hr_group_comp_full_path" ON "now_hr_group" ("full_path");

CREATE INDEX "idx_now_hr_group_comp_owner" ON "now_hr_group" ("owner_oid");

CREATE INDEX "idx_now_hr_group_parent_oid" ON "now_hr_group" ("parent_oid");

CREATE INDEX "idx_now_hr_group_meta_group_oid" ON "now_hr_group_meta" ("group_oid");

CREATE INDEX "idx_now_hr_group_meta_group_type_use" ON "now_hr_group_meta" ("group_oid", "meta_type", "item_status");

CREATE INDEX "idx_now_hr_group_meta_type_oid_use" ON "now_hr_group_meta" ("meta_type", "type_oid", "item_status");

CREATE INDEX "idx_now_hr_group_user_period" ON "now_hr_group_user" ("user_oid", "group_oid", "org_yn", "item_status", "start_time", "end_time");

CREATE INDEX "idx_now_hr_group_user_comp_group_user" ON "now_hr_group_user" ("group_oid", "user_oid");

CREATE INDEX "idx_now_hr_group_user_comp_group_use_sort" ON "now_hr_group_user" ("group_oid", "item_status", "sort_order");

CREATE INDEX "idx_now_hr_group_user_comp_user_use" ON "now_hr_group_user" ("user_oid", "item_status");

CREATE INDEX "idx_now_hr_group_user_comp_job_use" ON "now_hr_group_user" ("job_oid", "item_status");

CREATE INDEX "idx_now_hr_group_user_comp_use_time" ON "now_hr_group_user" ("item_status", "start_time", "end_time");

CREATE UNIQUE INDEX "uk_now_hr_user_comp_user_id" ON "now_hr_user" ("user_id");

CREATE UNIQUE INDEX "uk_now_hr_user_comp_email_hash" ON "now_hr_user" ("user_email_hash");

CREATE INDEX "idx_now_hr_user_comp_hand_phone_hash" ON "now_hr_user" ("hand_phone_hash");

CREATE INDEX "idx_now_hr_user_comp_dept_use_name" ON "now_hr_user" ("dept_oid", "item_status", "user_name");

CREATE INDEX "idx_now_hr_user_comp_status_use" ON "now_hr_user" ("user_status", "item_status");

CREATE INDEX "idx_now_hr_user_comp_use_name" ON "now_hr_user" ("item_status", "user_name");

CREATE INDEX "idx_now_hr_user_meta_user_oid" ON "now_hr_user_meta" ("user_oid");

CREATE INDEX "idx_now_hr_user_meta_user_type_use" ON "now_hr_user_meta" ("user_oid", "meta_type", "item_status");

CREATE INDEX "idx_now_hr_user_meta_type_value_use" ON "now_hr_user_meta" ("meta_type", "meta_value", "item_status");

CREATE UNIQUE INDEX "uk_login_alk_comp_type_site_id" ON "now_login_alk" ("alk_type", "alk_site", "alk_id");

CREATE INDEX "idx_login_alk_comp_user_use" ON "now_login_alk" ("user_oid", "item_status");

CREATE UNIQUE INDEX "uk_login_config_group_id" ON "now_login_config" ("config_group", "config_id");

CREATE INDEX "idx_login_config_group" ON "now_login_config" ("config_group", "item_status");

CREATE INDEX "ix_login_hist_comp_time" ON "now_login_history" ("comp_oid", "insert_time");

CREATE INDEX "ix_login_hist_comp_user_time" ON "now_login_history" ("comp_oid", "user_oid", "insert_time");

CREATE UNIQUE INDEX "uk_login_in_comp_session" ON "now_login_in_user" ("comp_oid", "session_id");

CREATE INDEX "ix_login_in_comp_user_exp" ON "now_login_in_user" ("comp_oid", "user_oid", "expired_yn");

CREATE INDEX "ix_login_in_comp_exp_time" ON "now_login_in_user" ("comp_oid", "expired_yn", "expired_time");

CREATE INDEX "ix_login_in_comp_next_exp_time" ON "now_login_in_user" ("comp_oid", "next_expired_time");

CREATE INDEX "ix_login_in_once" ON "now_login_in_user" ("once_id");

CREATE UNIQUE INDEX "uk_login_user_user_id" ON "now_login_user_info" ("user_id");

CREATE INDEX "ix_login_user_comp_lock_time" ON "now_login_user_info" ("comp_oid", "locked_yn", "locked_time");

CREATE INDEX "ix_login_user_comp_use_status" ON "now_login_user_info" ("comp_oid", "item_status", "login_status");

CREATE UNIQUE INDEX "uk_share_config_group_oid_id" ON "now_share_config" ("group_oid", "config_id");

CREATE INDEX "idx_share_config_group_oid" ON "now_share_config" ("group_oid", "item_status");

CREATE UNIQUE INDEX "uk_share_code_type_code" ON "now_share_code" ("code_type", "code");

CREATE INDEX "idx_share_code_type_sort" ON "now_share_code" ("code_type", "item_status", "sort_order");

CREATE INDEX "idx_share_code_use_type" ON "now_share_code" ("item_status", "code_type");

CREATE UNIQUE INDEX "uk_share_group_sort_order" ON "now_share_group" ("parent_oid", "sort_order");

CREATE UNIQUE INDEX "uk_share_group_type_id" ON "now_share_group" ("group_type", "group_id");

CREATE INDEX "idx_share_group_parent" ON "now_share_group" ("parent_oid", "item_status", "sort_order");

CREATE INDEX "idx_share_group_type" ON "now_share_group" ("group_type", "item_status", "sort_order");

CREATE INDEX "idx_share_group_full_path" ON "now_share_group" ("group_type", "full_path");

CREATE UNIQUE INDEX "uk_share_server_key_version" ON "now_share_server_key" ("key_type", "key_version");

CREATE INDEX "idx_share_server_key_active" ON "now_share_server_key" ("key_type", "item_status", "expired", "expired_time");

CREATE INDEX "idx_share_auth_code_user" ON "now_share_auth_code" ("user_oid", "item_status");

CREATE INDEX "idx_share_auth_code_user_id" ON "now_share_auth_code" ("user_id", "item_status");

CREATE INDEX "idx_share_auth_code_client" ON "now_share_auth_code" ("client_oid", "item_status");

CREATE INDEX "idx_share_auth_code_sid" ON "now_share_auth_code" ("sid");

CREATE INDEX "idx_share_auth_code_expired" ON "now_share_auth_code" ("expired", "expired_time");

CREATE INDEX "idx_share_auth_code_insert_time" ON "now_share_auth_code" ("insert_time");

CREATE INDEX "idx_share_ip_filter_entity" ON "now_share_ip_filter" ("entity_type", "entity_oid", "item_status");

CREATE UNIQUE INDEX "uk_share_ip_filter_rule" ON "now_share_ip_filter" ("entity_type", "entity_oid", "ip_value", "access_type");

CREATE UNIQUE INDEX "uk_share_history_request_seq" ON "now_share_history" ("request_id", "request_seq");

CREATE INDEX "idx_share_history_event_time" ON "now_share_history" ("event_time");

CREATE INDEX "idx_share_history_target" ON "now_share_history" ("target_type", "target_oid", "event_time");

CREATE INDEX "idx_share_history_actor" ON "now_share_history" ("actor_user_oid", "event_time");

CREATE UNIQUE INDEX "uk_share_history_target_version" ON "now_share_history" ("target_type", "target_oid", "target_version");

CREATE INDEX "idx_share_history_rollback_oid" ON "now_share_history" ("rollback_oid");

CREATE INDEX "idx_share_history_target_time" ON "now_share_history" ("target_type", "target_oid", "event_time");

CREATE INDEX "idx_share_history_actor_time" ON "now_share_history" ("actor_user_oid", "event_time");

CREATE INDEX "idx_share_history_event_time_only" ON "now_share_history" ("event_time");

CREATE INDEX "idx_share_history_comp_insert_time" ON "now_share_history" ("insert_time");

CREATE UNIQUE INDEX "uk_share_db_cache_key" ON "now_share_db_cache" ("cache_key");

CREATE INDEX "idx_share_db_cache_key_hash" ON "now_share_db_cache" ("key_hash");

CREATE INDEX "idx_share_db_cache_expires" ON "now_share_db_cache" ("expires_at");

CREATE UNIQUE INDEX "uk_share_solid_cache_key" ON "now_share_solid_cache" ("cache_key");

CREATE INDEX "idx_share_solid_cache_key_hash" ON "now_share_solid_cache" ("key_hash");

CREATE INDEX "idx_share_solid_cache_expires" ON "now_share_solid_cache" ("expires_at");

CREATE INDEX "idx_now_sync_connector_comp_type" ON "now_sync_connector" ("connector_type");

CREATE INDEX "idx_now_sync_connector_comp_status" ON "now_sync_connector" ("item_status");

CREATE INDEX "idx_now_sync_run_comp_conn_time" ON "now_sync_run" ("connector_oid", "start_time");

CREATE INDEX "idx_now_sync_run_comp_status" ON "now_sync_run" ("run_status");

CREATE INDEX "idx_now_sync_run_comp_type" ON "now_sync_run" ("run_type");

CREATE INDEX "idx_now_sync_run_comp_external" ON "now_sync_run" ("external_run_id");

CREATE UNIQUE INDEX "uk_now_sync_source_mapping_unique" ON "now_sync_source_mapping" ("connector_oid", "source_id");

CREATE INDEX "idx_now_sync_source_mapping_status" ON "now_sync_source_mapping" ("connector_oid", "sync_status");

CREATE INDEX "idx_now_sync_source_mapping_seen_run" ON "now_sync_source_mapping" ("connector_oid", "last_seen_run_oid");

CREATE INDEX "idx_now_sync_source_mapping_file" ON "now_sync_source_mapping" ("file_oid");

CREATE INDEX "idx_now_sync_source_mapping_folder" ON "now_sync_source_mapping" ("folder_oid");

COMMENT ON TABLE "now_am_role" IS '역할 마스터 테이블';

COMMENT ON COLUMN "now_am_role"."oid" IS '고유 식별자 (PK)';

COMMENT ON COLUMN "now_am_role"."group_oid" IS '역할 그룹 OID (cross-domain: now-share ShareGroup, Ref 미생성)';

COMMENT ON COLUMN "now_am_role"."role_id" IS '역할 비즈니스 식별자';

COMMENT ON COLUMN "now_am_role"."role_name" IS '역할 표시 명';

COMMENT ON COLUMN "now_am_role"."role_cate" IS '역할 카테고리';

COMMENT ON COLUMN "now_am_role"."delegate_yn" IS '위임 가능 여부 (Y/N)';

COMMENT ON COLUMN "now_am_role"."role_note" IS '설명';

COMMENT ON COLUMN "now_am_role"."security_level" IS '보안 등급';

COMMENT ON COLUMN "now_am_role"."item_status" IS '폴더 상태: ENABLED, DISABLED, TRASHED, DELETED';

COMMENT ON COLUMN "now_am_role"."insert_user" IS '입력자';

COMMENT ON COLUMN "now_am_role"."update_user" IS '수정자';

COMMENT ON COLUMN "now_am_role"."delete_user" IS '삭제자';

COMMENT ON COLUMN "now_am_role"."insert_time" IS '입력시간';

COMMENT ON COLUMN "now_am_role"."update_time" IS '수정시간';

COMMENT ON COLUMN "now_am_role"."delete_time" IS '삭제시간';

COMMENT ON TABLE "now_am_role_subject" IS '역할별 매핑 대상 주체 테이블 (단일 테이블 상속 구조)';

COMMENT ON COLUMN "now_am_role_subject"."oid" IS '고유 식별자 (PK)';

COMMENT ON COLUMN "now_am_role_subject"."role_oid" IS '역할 OID (now_am_role 참조)';

COMMENT ON COLUMN "now_am_role_subject"."subject_type" IS '주체 타입 (상속 구분자: GROUP, USER 등)';

COMMENT ON COLUMN "now_am_role_subject"."subject_oid" IS '주체 식별자 (HrGroup OID 등, cross-domain)';

COMMENT ON COLUMN "now_am_role_subject"."subject_name" IS '주체 이름 (스냅샷)';

COMMENT ON COLUMN "now_am_role_subject"."start_time" IS '적용 시작 일시 (Epoch Milliseconds, entity nullable)';

COMMENT ON COLUMN "now_am_role_subject"."end_time" IS '적용 종료 일시 (Epoch Milliseconds, entity nullable, null이면 무기한)';

COMMENT ON COLUMN "now_am_role_subject"."insert_user" IS '입력자';

COMMENT ON COLUMN "now_am_role_subject"."update_user" IS '수정자';

COMMENT ON COLUMN "now_am_role_subject"."insert_time" IS '입력시간';

COMMENT ON COLUMN "now_am_role_subject"."update_time" IS '수정시간';

COMMENT ON TABLE "now_am_role_perm" IS '역할별 보유 권한 매핑 테이블';

COMMENT ON COLUMN "now_am_role_perm"."oid" IS '고유 식별자 (PK)';

COMMENT ON COLUMN "now_am_role_perm"."role_oid" IS '역할 OID (now_am_role 참조)';

COMMENT ON COLUMN "now_am_role_perm"."perm_oid" IS '권한 OID (now_am_perm 참조)';

COMMENT ON COLUMN "now_am_role_perm"."insert_user" IS '입력자';

COMMENT ON COLUMN "now_am_role_perm"."update_user" IS '수정자';

COMMENT ON COLUMN "now_am_role_perm"."insert_time" IS '입력시간';

COMMENT ON COLUMN "now_am_role_perm"."update_time" IS '수정시간';

COMMENT ON TABLE "now_am_perm" IS '상세 권한 정책 마스터 테이블';

COMMENT ON COLUMN "now_am_perm"."oid" IS '고유 식별자 (PK)';

COMMENT ON COLUMN "now_am_perm"."group_oid" IS '그룹 OID (cross-domain: now-share ShareGroup, Ref 미생성)';

COMMENT ON COLUMN "now_am_perm"."client_oid" IS '클라이언트 OID (cross-domain: now-ct, Ref 미생성)';

COMMENT ON COLUMN "now_am_perm"."res_type" IS '자원 타입';

COMMENT ON COLUMN "now_am_perm"."perm_action" IS '권한 액션 (READ, WRITE 등)';

COMMENT ON COLUMN "now_am_perm"."perm_scope" IS '권한 범위';

COMMENT ON COLUMN "now_am_perm"."perm_name" IS '권한 표시 명';

COMMENT ON COLUMN "now_am_perm"."perm_code" IS '권한 코드';

COMMENT ON COLUMN "now_am_perm"."perm_note" IS '권한 설명';

COMMENT ON COLUMN "now_am_perm"."ext_id" IS '외부 연동 ID';

COMMENT ON COLUMN "now_am_perm"."first_str" IS '확장 문자열 1';

COMMENT ON COLUMN "now_am_perm"."second_str" IS '확장 문자열 2';

COMMENT ON COLUMN "now_am_perm"."third_str" IS '확장 문자열 3';

COMMENT ON COLUMN "now_am_perm"."item_status" IS '폴더 상태: ENABLED, DISABLED, TRASHED, DELETED';

COMMENT ON COLUMN "now_am_perm"."insert_user" IS '입력자';

COMMENT ON COLUMN "now_am_perm"."update_user" IS '수정자';

COMMENT ON COLUMN "now_am_perm"."delete_user" IS '삭제자';

COMMENT ON COLUMN "now_am_perm"."insert_time" IS '입력시간';

COMMENT ON COLUMN "now_am_perm"."update_time" IS '수정시간';

COMMENT ON COLUMN "now_am_perm"."delete_time" IS '삭제시간';

COMMENT ON TABLE "now_am_perm_subject" IS '권한별 다이렉트 매핑 주체 정보 테이블';

COMMENT ON COLUMN "now_am_perm_subject"."oid" IS '고유 식별자 (PK)';

COMMENT ON COLUMN "now_am_perm_subject"."perm_oid" IS '권한 OID (now_am_perm 참조)';

COMMENT ON COLUMN "now_am_perm_subject"."subject_type" IS '주체 타입 (GROUP, USER, ATTR 등)';

COMMENT ON COLUMN "now_am_perm_subject"."effect_type" IS '정책 효과 (ALLOW / DENY)';

COMMENT ON COLUMN "now_am_perm_subject"."subject_oid" IS '주체 식별자';

COMMENT ON COLUMN "now_am_perm_subject"."subject_name" IS '주체 이름 (스냅샷)';

COMMENT ON COLUMN "now_am_perm_subject"."start_time" IS '적용 시작 일시 (Epoch Milliseconds, entity nullable)';

COMMENT ON COLUMN "now_am_perm_subject"."end_time" IS '적용 종료 일시 (Epoch Milliseconds, entity nullable, null이면 무기한)';

COMMENT ON COLUMN "now_am_perm_subject"."cascade_yn" IS '종속 전파 여부 (Y/N)';

COMMENT ON COLUMN "now_am_perm_subject"."cond_count" IS '연관 조건 수 (AmPermSubjectCond 집계)';

COMMENT ON COLUMN "now_am_perm_subject"."insert_user" IS '입력자';

COMMENT ON COLUMN "now_am_perm_subject"."update_user" IS '수정자';

COMMENT ON COLUMN "now_am_perm_subject"."insert_time" IS '입력시간';

COMMENT ON COLUMN "now_am_perm_subject"."update_time" IS '수정시간';

COMMENT ON TABLE "now_am_perm_subject_cond" IS '권한 주체별 세부 허용 조건 (ABAC 컨텍스트용)';

COMMENT ON COLUMN "now_am_perm_subject_cond"."oid" IS '고유 식별자 (PK)';

COMMENT ON COLUMN "now_am_perm_subject_cond"."perm_subject_oid" IS '권한 주체 OID (now_am_perm_subject 참조)';

COMMENT ON COLUMN "now_am_perm_subject_cond"."cond_type" IS '조건 타입 (ABAC 속성: POSITION, GRADE, JOB 등)';

COMMENT ON COLUMN "now_am_perm_subject_cond"."cond_oid" IS '조건 식별자 (HrUser.positionOid 등, cross-domain)';

COMMENT ON COLUMN "now_am_perm_subject_cond"."cond_name" IS '조건 표시 명 (entity 정합, 현행화 시 추가)';

COMMENT ON COLUMN "now_am_perm_subject_cond"."insert_user" IS '입력자';

COMMENT ON COLUMN "now_am_perm_subject_cond"."insert_time" IS '입력시간';

COMMENT ON TABLE "now_am_resource" IS '보호 대상 자원(Resource) 마스터 테이블';

COMMENT ON COLUMN "now_am_resource"."oid" IS '고유 식별자 (PK)';

COMMENT ON COLUMN "now_am_resource"."parent_oid" IS '상위 자원 OID (self-ref, now_am_resource 참조)';

COMMENT ON COLUMN "now_am_resource"."full_path" IS '전체 계층 경로 (AbstractTreeEntity length=500)';

COMMENT ON COLUMN "now_am_resource"."sort_order" IS '정렬 순서 (AbstractTreeEntity)';

COMMENT ON COLUMN "now_am_resource"."node_depth" IS '깊이 (AbstractTreeEntity Integer, 0이면 root)';

COMMENT ON COLUMN "now_am_resource"."client_oid" IS '클라이언트 OID (cross-domain: now-ct, Ref 미생성)';

COMMENT ON COLUMN "now_am_resource"."res_type" IS '자원 유형 (MENU, API 등)';

COMMENT ON COLUMN "now_am_resource"."res_id" IS '자원 식별용 ID';

COMMENT ON COLUMN "now_am_resource"."owner_user_oid" IS '소유 사용자 OID (cross-domain: now-hr, Ref 미생성)';

COMMENT ON COLUMN "now_am_resource"."owner_group_oid" IS '소유 그룹 OID (cross-domain: now-hr, Ref 미생성)';

COMMENT ON COLUMN "now_am_resource"."perm_hash_oid" IS '매핑된 권한 해시 OID (now_am_perm_hash 참조)';

COMMENT ON COLUMN "now_am_resource"."res_name" IS '자원 명';

COMMENT ON COLUMN "now_am_resource"."res_url" IS '자원 주소/경로';

COMMENT ON COLUMN "now_am_resource"."res_icon" IS '아이콘';

COMMENT ON COLUMN "now_am_resource"."res_i18n" IS '다국어 키';

COMMENT ON COLUMN "now_am_resource"."item_status" IS '폴더 상태: ENABLED, DISABLED, TRASHED, DELETED';

COMMENT ON COLUMN "now_am_resource"."insert_user" IS '입력자';

COMMENT ON COLUMN "now_am_resource"."update_user" IS '수정자';

COMMENT ON COLUMN "now_am_resource"."delete_user" IS '삭제자';

COMMENT ON COLUMN "now_am_resource"."insert_time" IS '입력시간';

COMMENT ON COLUMN "now_am_resource"."update_time" IS '수정시간';

COMMENT ON COLUMN "now_am_resource"."delete_time" IS '삭제시간';

COMMENT ON TABLE "now_am_perm_hash" IS '자원에 복합 권한을 효율적으로 매핑하기 위한 권한 해시 마스터';

COMMENT ON COLUMN "now_am_perm_hash"."oid" IS '고유 식별자 (PK)';

COMMENT ON COLUMN "now_am_perm_hash"."hash_code" IS '권한 묶음 해시 코드';

COMMENT ON COLUMN "now_am_perm_hash"."hash_name" IS '권한 묶음 명칭';

COMMENT ON COLUMN "now_am_perm_hash"."insert_user" IS '입력자';

COMMENT ON COLUMN "now_am_perm_hash"."update_user" IS '수정자';

COMMENT ON COLUMN "now_am_perm_hash"."insert_time" IS '입력시간';

COMMENT ON COLUMN "now_am_perm_hash"."update_time" IS '수정시간';

COMMENT ON TABLE "now_am_perm_hash_list" IS '해시 그룹과 상세 권한 간의 다대다(N:M) 맵핑 테이블';

COMMENT ON COLUMN "now_am_perm_hash_list"."oid" IS '고유 식별자 (PK)';

COMMENT ON COLUMN "now_am_perm_hash_list"."hash_oid" IS '해시 OID (now_am_perm_hash 참조)';

COMMENT ON COLUMN "now_am_perm_hash_list"."perm_oid" IS '권한 OID (now_am_perm 참조)';

COMMENT ON COLUMN "now_am_perm_hash_list"."insert_user" IS '입력자';

COMMENT ON COLUMN "now_am_perm_hash_list"."insert_time" IS '입력시간';

COMMENT ON TABLE "now_am_entity_hash" IS 'Entity와 perm_hash 연결 테이블';

COMMENT ON COLUMN "now_am_entity_hash"."oid" IS '고유 식별자 (PK)';

COMMENT ON COLUMN "now_am_entity_hash"."entity_type" IS '엔티티 유형 (RESOURCE, FOLDER 등)';

COMMENT ON COLUMN "now_am_entity_hash"."entity_title" IS '엔티티 이름';

COMMENT ON COLUMN "now_am_entity_hash"."perm_hash_oid" IS '매핑된 권한 해시 OID (now_am_perm_hash 참조)';

COMMENT ON COLUMN "now_am_entity_hash"."insert_user" IS '입력자';

COMMENT ON COLUMN "now_am_entity_hash"."update_user" IS '수정자';

COMMENT ON COLUMN "now_am_entity_hash"."insert_time" IS '입력시간';

COMMENT ON COLUMN "now_am_entity_hash"."update_time" IS '수정시간';

COMMENT ON TABLE "now_cms_cnt" IS 'CMS 콘텐츠 메인 테이블. cnt_status 는 워크플로우 상태, item_status 는 행 lifecycle. draft_rev_oid / live_rev_oid 로 작업중/서비스중 리비전 추적.';

COMMENT ON COLUMN "now_cms_cnt"."oid" IS '콘텐츠 OID (PK). 본 테이블이 lifecycle anchor + tenant anchor 의 이중 책임.';

COMMENT ON COLUMN "now_cms_cnt"."draft_rev_oid" IS '최신 작업 중인 리비전 OID (now_cms_cnt_rev 참조)';

COMMENT ON COLUMN "now_cms_cnt"."live_rev_oid" IS '현재 실제 서비스 중인 리비전 OID (now_cms_cnt_rev 참조)';

COMMENT ON COLUMN "now_cms_cnt"."cnt_type" IS '콘텐츠 타입: PAGE / POST / DOC / ...';

COMMENT ON COLUMN "now_cms_cnt"."cnt_status" IS '콘텐츠 워크플로우 상태: DRAFT / REVIEW / PUBLISHED / ARCHIVED';

COMMENT ON COLUMN "now_cms_cnt"."cnt_title" IS '콘텐츠 제목';

COMMENT ON COLUMN "now_cms_cnt"."cnt_summary" IS '콘텐츠 요약';

COMMENT ON COLUMN "now_cms_cnt"."owner_user_oid" IS '작성자(Author) user OID';

COMMENT ON COLUMN "now_cms_cnt"."item_status" IS '행 상태: ENABLED / DISABLED / TRASHED / DELETED';

COMMENT ON COLUMN "now_cms_cnt"."delete_user" IS '삭제자';

COMMENT ON COLUMN "now_cms_cnt"."delete_time" IS '삭제시간';

COMMENT ON COLUMN "now_cms_cnt"."insert_user" IS '입력자';

COMMENT ON COLUMN "now_cms_cnt"."update_user" IS '수정자';

COMMENT ON COLUMN "now_cms_cnt"."insert_time" IS '입력시간 (epoch millis)';

COMMENT ON COLUMN "now_cms_cnt"."update_time" IS '수정시간 (epoch millis)';

COMMENT ON TABLE "now_cms_cnt_rev" IS 'CMS 콘텐츠 본문 리비전(이력) 테이블. cnt_oid → now_cms_cnt.oid 로 FK 정규화. (cnt_oid, version_no) UNIQUE.';

COMMENT ON COLUMN "now_cms_cnt_rev"."oid" IS '리비전 OID (PK)';

COMMENT ON COLUMN "now_cms_cnt_rev"."cnt_oid" IS '콘텐츠 OID (now_cms_cnt.oid 참조)';

COMMENT ON COLUMN "now_cms_cnt_rev"."version_no" IS '리비전 번호 (1, 2, 3, ...)';

COMMENT ON COLUMN "now_cms_cnt_rev"."cnt_title" IS '리비전 시점 제목 (스냅샷)';

COMMENT ON COLUMN "now_cms_cnt_rev"."cnt_summary" IS '리비전 시점 요약 (스냅샷)';

COMMENT ON COLUMN "now_cms_cnt_rev"."body_format" IS '본문 포맷: HTML / MARKDOWN / JSON';

COMMENT ON COLUMN "now_cms_cnt_rev"."cnt_body" IS '콘텐츠 본문';

COMMENT ON COLUMN "now_cms_cnt_rev"."meta_json" IS '메타데이터 JSON (SEO, Custom Fields)';

COMMENT ON COLUMN "now_cms_cnt_rev"."seo_title" IS 'SEO 제목';

COMMENT ON COLUMN "now_cms_cnt_rev"."seo_description" IS 'SEO 설명';

COMMENT ON COLUMN "now_cms_cnt_rev"."canonical_url" IS 'Canonical URL';

COMMENT ON COLUMN "now_cms_cnt_rev"."robots" IS 'robots 메타 (index,follow / noindex,...)';

COMMENT ON COLUMN "now_cms_cnt_rev"."og_image_media_oid" IS 'OG 이미지 미디어 OID (cross-domain: now-flm)';

COMMENT ON COLUMN "now_cms_cnt_rev"."change_note" IS '리비전 변경 메모';

COMMENT ON COLUMN "now_cms_cnt_rev"."item_status" IS '상태: ENABLED / DISABLED / TRASHED / DELETED';

COMMENT ON COLUMN "now_cms_cnt_rev"."delete_user" IS '삭제자';

COMMENT ON COLUMN "now_cms_cnt_rev"."delete_time" IS '삭제시간';

COMMENT ON COLUMN "now_cms_cnt_rev"."insert_user" IS '입력자';

COMMENT ON COLUMN "now_cms_cnt_rev"."update_user" IS '수정자';

COMMENT ON COLUMN "now_cms_cnt_rev"."insert_time" IS '입력시간';

COMMENT ON COLUMN "now_cms_cnt_rev"."update_time" IS '수정시간';

COMMENT ON TABLE "now_cms_cnt_pub_evt" IS '예약과 즉시 발행 이력. 공식 문서는 승인된 버전만 예약 시각 이후 발행한다.';

COMMENT ON COLUMN "now_cms_cnt_pub_evt"."oid" IS '발행 이벤트 OID (PK)';

COMMENT ON COLUMN "now_cms_cnt_pub_evt"."cnt_oid" IS '콘텐츠 OID (now_cms_cnt.oid 참조)';

COMMENT ON COLUMN "now_cms_cnt_pub_evt"."rev_oid" IS '발행 대상 리비전 OID (now_cms_cnt_rev.oid 참조)';

COMMENT ON COLUMN "now_cms_cnt_pub_evt"."pub_status" IS '발행 상태(단일 축): WAITING / APPROVED / APPROVED_RUNNING / APPROVED_FAILED / SCHEDULED / RUNNING / PUBLISHED / UNPUBLISHED / CANCELED / FAILED';

COMMENT ON COLUMN "now_cms_cnt_pub_evt"."scheduled_time" IS '예약 시간 (epoch millis). null 이면 즉시 발행.';

COMMENT ON COLUMN "now_cms_cnt_pub_evt"."published_time" IS '실제 발행 완료 시간 (epoch millis)';

COMMENT ON COLUMN "now_cms_cnt_pub_evt"."published_user" IS '발행 처리자';

COMMENT ON COLUMN "now_cms_cnt_pub_evt"."error_code" IS '실패 원인 코드 (FAILED 또는 APPROVED_FAILED)';

COMMENT ON COLUMN "now_cms_cnt_pub_evt"."error_message" IS '실패 원인 메시지 (FAILED 또는 APPROVED_FAILED)';

COMMENT ON COLUMN "now_cms_cnt_pub_evt"."failed_time" IS '마지막 실패 시각 (FAILED 또는 APPROVED_FAILED, epoch millis)';

COMMENT ON COLUMN "now_cms_cnt_pub_evt"."retry_count" IS '수동 재큐잉 누적 횟수';

COMMENT ON COLUMN "now_cms_cnt_pub_evt"."sched_key" IS '스케줄 키. 기본 형식: cntOid:scheduledTime. (cnt_oid, sched_key) UNIQUE 로 cross-tenant 충돌 방지.';

COMMENT ON COLUMN "now_cms_cnt_pub_evt"."item_status" IS '상태: ENABLED / DISABLED / TRASHED / DELETED';

COMMENT ON COLUMN "now_cms_cnt_pub_evt"."delete_user" IS '삭제자';

COMMENT ON COLUMN "now_cms_cnt_pub_evt"."delete_time" IS '삭제시간';

COMMENT ON COLUMN "now_cms_cnt_pub_evt"."insert_user" IS '입력자';

COMMENT ON COLUMN "now_cms_cnt_pub_evt"."update_user" IS '수정자';

COMMENT ON COLUMN "now_cms_cnt_pub_evt"."insert_time" IS '입력시간';

COMMENT ON COLUMN "now_cms_cnt_pub_evt"."update_time" IS '수정시간';

COMMENT ON TABLE "now_cms_route" IS 'URL 라우팅 및 다국어 매핑. (cnt_locale, cnt_path) UNIQUE 로 동일 테넌트 내 경로 충돌 방지.';

COMMENT ON COLUMN "now_cms_route"."oid" IS '라우트 OID (PK)';

COMMENT ON COLUMN "now_cms_route"."cnt_locale" IS '콘텐츠 로케일: ko / en / ja / ...';

COMMENT ON COLUMN "now_cms_route"."cnt_path" IS 'URL 경로 (예: /about, /blog/hello)';

COMMENT ON COLUMN "now_cms_route"."cnt_oid" IS '콘텐츠 OID (now_cms_cnt.oid 참조)';

COMMENT ON COLUMN "now_cms_route"."primary_yn" IS '기본 라우트 여부 (Y/N). cnt_oid 별 다국어/경로 다중 매핑 시 1건만 Y 권장.';

COMMENT ON COLUMN "now_cms_route"."item_status" IS '상태: ENABLED / DISABLED / TRASHED / DELETED';

COMMENT ON COLUMN "now_cms_route"."delete_user" IS '삭제자';

COMMENT ON COLUMN "now_cms_route"."delete_time" IS '삭제시간';

COMMENT ON COLUMN "now_cms_route"."insert_user" IS '입력자';

COMMENT ON COLUMN "now_cms_route"."update_user" IS '수정자';

COMMENT ON COLUMN "now_cms_route"."insert_time" IS '입력시간';

COMMENT ON COLUMN "now_cms_route"."update_time" IS '수정시간';

COMMENT ON TABLE "now_cms_preview_token" IS 'DB-backed path-scoped preview token. use_yn → item_status 표준화.';

COMMENT ON COLUMN "now_cms_preview_token"."oid" IS '토큰 OID (PK)';

COMMENT ON COLUMN "now_cms_preview_token"."cnt_oid" IS '콘텐츠 OID (now_cms_cnt.oid 참조)';

COMMENT ON COLUMN "now_cms_preview_token"."cnt_locale" IS '미리보기 로케일';

COMMENT ON COLUMN "now_cms_preview_token"."cnt_path" IS '미리보기 경로 범위';

COMMENT ON COLUMN "now_cms_preview_token"."token_hash" IS 'OPAQUE 미리보기 토큰의 SHA-256 해시 (원본 토큰은 클라이언트만 보관)';

COMMENT ON COLUMN "now_cms_preview_token"."expire_time" IS '토큰 만료 시각 (epoch millis)';

COMMENT ON COLUMN "now_cms_preview_token"."item_status" IS '상태: ENABLED / DISABLED / TRASHED / DELETED. revoke 시 DISABLED 로 전환.';

COMMENT ON COLUMN "now_cms_preview_token"."delete_user" IS '삭제자 (revoke 처리자)';

COMMENT ON COLUMN "now_cms_preview_token"."delete_time" IS '삭제/만료 시각';

COMMENT ON COLUMN "now_cms_preview_token"."insert_user" IS '입력자';

COMMENT ON COLUMN "now_cms_preview_token"."update_user" IS '수정자';

COMMENT ON COLUMN "now_cms_preview_token"."insert_time" IS '입력시간';

COMMENT ON COLUMN "now_cms_preview_token"."update_time" IS '수정시간';

COMMENT ON TABLE "now_cms_cnt_media_ref" IS '콘텐츠 리비전에 귀속된 외부 미디어(now-flm) 참조. 표준 컬럼(item_status/delete_*)은 적용. UNIQUE 제약 없음 — 중복은 서비스 사전 검사로만 막는다. 참조는 물리 삭제 없이 item_status=DISABLED 로 비활성화한다.';

COMMENT ON COLUMN "now_cms_cnt_media_ref"."oid" IS '콘텐츠-미디어 참조 OID (PK)';

COMMENT ON COLUMN "now_cms_cnt_media_ref"."cnt_oid" IS '콘텐츠 OID (now_cms_cnt.oid 참조)';

COMMENT ON COLUMN "now_cms_cnt_media_ref"."rev_oid" IS '리비전 OID (now_cms_cnt_rev.oid 참조)';

COMMENT ON COLUMN "now_cms_cnt_media_ref"."field_key" IS '필드 키 (본문 내 미디어 참조 위치)';

COMMENT ON COLUMN "now_cms_cnt_media_ref"."media_oid" IS '미디어 OID (cross-domain: now-flm)';

COMMENT ON COLUMN "now_cms_cnt_media_ref"."sort_order" IS '필드 내 정렬 순서';

COMMENT ON COLUMN "now_cms_cnt_media_ref"."item_status" IS '상태: ENABLED / DISABLED / TRASHED / DELETED';

COMMENT ON COLUMN "now_cms_cnt_media_ref"."delete_user" IS '삭제자';

COMMENT ON COLUMN "now_cms_cnt_media_ref"."delete_time" IS '삭제시간';

COMMENT ON COLUMN "now_cms_cnt_media_ref"."insert_user" IS '입력자';

COMMENT ON COLUMN "now_cms_cnt_media_ref"."update_user" IS '수정자';

COMMENT ON COLUMN "now_cms_cnt_media_ref"."insert_time" IS '입력시간';

COMMENT ON COLUMN "now_cms_cnt_media_ref"."update_time" IS '수정시간';

COMMENT ON TABLE "now_cms_taxon" IS '분류 체계(Taxonomy) 자기참조 트리. use_yn → item_status 표준화. parent_oid → now_cms_taxon.oid self-ref.';

COMMENT ON COLUMN "now_cms_taxon"."oid" IS '분류 OID (PK)';

COMMENT ON COLUMN "now_cms_taxon"."taxon_type" IS '분류 타입 (CATEGORY / TAG / ...)';

COMMENT ON COLUMN "now_cms_taxon"."taxon_code" IS '분류 비즈니스 코드';

COMMENT ON COLUMN "now_cms_taxon"."taxon_name" IS '분류 표시명';

COMMENT ON COLUMN "now_cms_taxon"."taxon_slug" IS '분류 슬러그 (URL 식별자)';

COMMENT ON COLUMN "now_cms_taxon"."parent_oid" IS '부모 분류 OID (self-ref, now_cms_taxon.oid 참조)';

COMMENT ON COLUMN "now_cms_taxon"."sort_order" IS '회사·부모 범위 형제 분류 정렬 순서';

COMMENT ON COLUMN "now_cms_taxon"."node_depth" IS '분류 트리 깊이 (root=0, 최대 16)';

COMMENT ON COLUMN "now_cms_taxon"."full_path" IS 'OID 구조 경로 (/ 구분 루트→자신), 슬러그 조회 path와 구분';

COMMENT ON COLUMN "now_cms_taxon"."item_status" IS '상태: ENABLED / DISABLED / TRASHED / DELETED';

COMMENT ON COLUMN "now_cms_taxon"."delete_user" IS '삭제자';

COMMENT ON COLUMN "now_cms_taxon"."delete_time" IS '삭제시간';

COMMENT ON COLUMN "now_cms_taxon"."insert_user" IS '입력자';

COMMENT ON COLUMN "now_cms_taxon"."update_user" IS '수정자';

COMMENT ON COLUMN "now_cms_taxon"."insert_time" IS '입력시간';

COMMENT ON COLUMN "now_cms_taxon"."update_time" IS '수정시간';

COMMENT ON TABLE "now_cms_cnt_taxon" IS '콘텐츠-분류 매핑. use_yn → item_status 표준화.';

COMMENT ON COLUMN "now_cms_cnt_taxon"."oid" IS '콘텐츠-분류 매핑 OID (PK)';

COMMENT ON COLUMN "now_cms_cnt_taxon"."cnt_oid" IS '콘텐츠 OID (now_cms_cnt.oid 참조)';

COMMENT ON COLUMN "now_cms_cnt_taxon"."rev_oid" IS '리비전 OID (now_cms_cnt_rev.oid 참조)';

COMMENT ON COLUMN "now_cms_cnt_taxon"."taxon_oid" IS '분류 OID (now_cms_taxon.oid 참조)';

COMMENT ON COLUMN "now_cms_cnt_taxon"."sort_order" IS '콘텐츠 내 분류 정렬 순서';

COMMENT ON COLUMN "now_cms_cnt_taxon"."item_status" IS '상태: ENABLED / DISABLED / TRASHED / DELETED';

COMMENT ON COLUMN "now_cms_cnt_taxon"."delete_user" IS '삭제자';

COMMENT ON COLUMN "now_cms_cnt_taxon"."delete_time" IS '삭제시간';

COMMENT ON COLUMN "now_cms_cnt_taxon"."insert_user" IS '입력자';

COMMENT ON COLUMN "now_cms_cnt_taxon"."update_user" IS '수정자';

COMMENT ON COLUMN "now_cms_cnt_taxon"."insert_time" IS '입력시간';

COMMENT ON COLUMN "now_cms_cnt_taxon"."update_time" IS '수정시간';

COMMENT ON TABLE "now_cms_webhook" IS '웹훅 endpoint 관리. use_yn → item_status 표준화.';

COMMENT ON COLUMN "now_cms_webhook"."oid" IS '웹훅 OID (PK)';

COMMENT ON COLUMN "now_cms_webhook"."webhook_name" IS '웹훅 표시명';

COMMENT ON COLUMN "now_cms_webhook"."webhook_url" IS '웹훅 endpoint URL (https only)';

COMMENT ON COLUMN "now_cms_webhook"."webhook_secret" IS 'HMAC 서명용 secret';

COMMENT ON COLUMN "now_cms_webhook"."event_types" IS '전달 대상 이벤트 타입 (comma-separated: CONTENT_PUBLISHED,CONTENT_UNPUBLISHED,...)';

COMMENT ON COLUMN "now_cms_webhook"."item_status" IS '상태: ENABLED / DISABLED / TRASHED / DELETED';

COMMENT ON COLUMN "now_cms_webhook"."delete_user" IS '삭제자';

COMMENT ON COLUMN "now_cms_webhook"."delete_time" IS '삭제시간';

COMMENT ON COLUMN "now_cms_webhook"."insert_user" IS '입력자';

COMMENT ON COLUMN "now_cms_webhook"."update_user" IS '수정자';

COMMENT ON COLUMN "now_cms_webhook"."insert_time" IS '입력시간';

COMMENT ON COLUMN "now_cms_webhook"."update_time" IS '수정시간';

COMMENT ON COLUMN "now_cms_webhook"."retry_count" IS '최대 재시도 횟수';

COMMENT ON COLUMN "now_cms_webhook"."timeout_ms" IS '요청 타임아웃 (millis)';

COMMENT ON TABLE "now_cms_webhook_event" IS '웹훅 전달 이벤트 및 이력. use_yn → item_status 표준화. status 는 외부 시스템 합의 영향으로 단일 컬럼 유지.';

COMMENT ON COLUMN "now_cms_webhook_event"."oid" IS '웹훅 이벤트 OID (PK)';

COMMENT ON COLUMN "now_cms_webhook_event"."webhook_oid" IS '웹훅 OID (now_cms_webhook.oid 참조)';

COMMENT ON COLUMN "now_cms_webhook_event"."event_type" IS '이벤트 타입: CONTENT_PUBLISHED / CONTENT_UNPUBLISHED / TAXON_CREATED / ...';

COMMENT ON COLUMN "now_cms_webhook_event"."payload" IS '전달 payload JSON';

COMMENT ON COLUMN "now_cms_webhook_event"."status" IS '전달 상태(단일 축): PENDING / DELIVERING / SUCCESS / FAILED';

COMMENT ON COLUMN "now_cms_webhook_event"."retry_count" IS '현재 재시도 횟수';

COMMENT ON COLUMN "now_cms_webhook_event"."response_status_code" IS 'HTTP 응답 코드';

COMMENT ON COLUMN "now_cms_webhook_event"."response_body" IS 'HTTP 응답 본문';

COMMENT ON COLUMN "now_cms_webhook_event"."error_message" IS '오류 메시지';

COMMENT ON COLUMN "now_cms_webhook_event"."scheduled_time" IS '예약 전달 시간 (epoch millis)';

COMMENT ON COLUMN "now_cms_webhook_event"."delivered_time" IS '실제 전달 완료 시간 (epoch millis)';

COMMENT ON COLUMN "now_cms_webhook_event"."item_status" IS '상태: ENABLED / DISABLED / TRASHED / DELETED';

COMMENT ON COLUMN "now_cms_webhook_event"."delete_user" IS '삭제자';

COMMENT ON COLUMN "now_cms_webhook_event"."delete_time" IS '삭제시간';

COMMENT ON COLUMN "now_cms_webhook_event"."insert_user" IS '입력자';

COMMENT ON COLUMN "now_cms_webhook_event"."update_user" IS '수정자';

COMMENT ON COLUMN "now_cms_webhook_event"."insert_time" IS '입력시간';

COMMENT ON COLUMN "now_cms_webhook_event"."update_time" IS '수정시간';

COMMENT ON TABLE "now_cms_comment" IS '직원 게시글의 댓글과 한 단계 답글';

COMMENT ON COLUMN "now_cms_comment"."cnt_oid" IS '게시본 변경과 무관한 글 OID';

COMMENT ON COLUMN "now_cms_comment"."parent_oid" IS '같은 글에 속한 원댓글 OID';

COMMENT ON COLUMN "now_cms_comment"."insert_user" IS '로그인 작성자 OID';

COMMENT ON TABLE "now_cms_content_review" IS '콘텐츠 리뷰 이력 (submit/approve/reject). insert 만 하고 update 하지 않음. content_oid → cnt_oid 명명 통일.';

COMMENT ON COLUMN "now_cms_content_review"."oid" IS '리뷰 OID (PK)';

COMMENT ON COLUMN "now_cms_content_review"."cnt_oid" IS '콘텐츠 OID (now_cms_cnt.oid 참조). 기존 content_oid 컬럼에서 cnt_oid 로 명명 통일.';

COMMENT ON COLUMN "now_cms_content_review"."review_type" IS '리뷰 액션 타입: SUBMIT / APPROVE / REJECT';

COMMENT ON COLUMN "now_cms_content_review"."reviewer_oid" IS '리뷰 처리자 user OID';

COMMENT ON COLUMN "now_cms_content_review"."feedback" IS '리뷰 피드백 메시지';

COMMENT ON COLUMN "now_cms_content_review"."from_status" IS '이전 cnt_status';

COMMENT ON COLUMN "now_cms_content_review"."to_status" IS '변경된 cnt_status';

COMMENT ON COLUMN "now_cms_content_review"."item_status" IS '상태: ENABLED / DISABLED / TRASHED / DELETED';

COMMENT ON COLUMN "now_cms_content_review"."delete_user" IS '삭제자';

COMMENT ON COLUMN "now_cms_content_review"."delete_time" IS '삭제시간';

COMMENT ON COLUMN "now_cms_content_review"."insert_user" IS '입력자 (= reviewer_oid 와 동일 가능)';

COMMENT ON COLUMN "now_cms_content_review"."update_user" IS '수정자 (리뷰 이력은 불변이므로 갱신하지 않는다)';

COMMENT ON COLUMN "now_cms_content_review"."insert_time" IS '입력시간';

COMMENT ON COLUMN "now_cms_content_review"."update_time" IS '수정시간 (리뷰 이력은 불변이므로 갱신하지 않는다)';

COMMENT ON TABLE "now_cms_board" IS '게시판 (Board) 트리. now_cms_taxon(분류/태그) 와 분리된 개념 — 권한/관리자 책임이 명확. parent_oid 자기참조 트리.';

COMMENT ON COLUMN "now_cms_board"."oid" IS '게시판 OID (PK)';

COMMENT ON COLUMN "now_cms_board"."dept_oid" IS '부서 게시판의 열람 부서';

COMMENT ON COLUMN "now_cms_board"."write_yn" IS '직원 글쓰기 허용 여부';

COMMENT ON COLUMN "now_cms_board"."comment_yn" IS '직원 댓글과 답글 허용 여부';

COMMENT ON COLUMN "now_cms_board"."board_type" IS '게시판 타입: STAFF / STAFF_DEPT / DEPT / NOTICE / GENERAL / FAQ / GALLERY / ...';

COMMENT ON COLUMN "now_cms_board"."board_code" IS '게시판 비즈니스 코드 (예: DEPT_HR_NOTICE)';

COMMENT ON COLUMN "now_cms_board"."board_name" IS '게시판 표시명';

COMMENT ON COLUMN "now_cms_board"."board_slug" IS '게시판 슬러그 (URL 식별자)';

COMMENT ON COLUMN "now_cms_board"."board_desc" IS '게시판 설명';

COMMENT ON COLUMN "now_cms_board"."parent_oid" IS '부모 게시판 OID (self-ref, now_cms_board.oid 참조). null 이면 루트 게시판.';

COMMENT ON COLUMN "now_cms_board"."sort_order" IS '형제 게시판 간 정렬 순서';

COMMENT ON COLUMN "now_cms_board"."node_depth" IS '트리 깊이 (root=0)';

COMMENT ON COLUMN "now_cms_board"."full_path" IS '트리 경로 (/ 구분 루트→자신)';

COMMENT ON COLUMN "now_cms_board"."owner_user_oid" IS '게시판 관리자(운영자) user OID. 권한 정책은 후속 트리거(now-am 연동).';

COMMENT ON COLUMN "now_cms_board"."default_yn" IS '신규 콘텐츠 작성 시 자동 연결되는 기본 게시판 여부 (Y/N).';

COMMENT ON COLUMN "now_cms_board"."item_status" IS '상태: ENABLED / DISABLED / TRASHED / DELETED';

COMMENT ON COLUMN "now_cms_board"."delete_user" IS '삭제자';

COMMENT ON COLUMN "now_cms_board"."delete_time" IS '삭제시간';

COMMENT ON COLUMN "now_cms_board"."insert_user" IS '입력자';

COMMENT ON COLUMN "now_cms_board"."update_user" IS '수정자';

COMMENT ON COLUMN "now_cms_board"."insert_time" IS '입력시간';

COMMENT ON COLUMN "now_cms_board"."update_time" IS '수정시간';

COMMENT ON TABLE "now_cms_cnt_board" IS '콘텐츠-게시판 N:M 매핑. (cnt_oid, board_oid) UNIQUE 로 동일 매핑 중복 방지. primary_yn 으로 대표 게시판 표시.';

COMMENT ON COLUMN "now_cms_cnt_board"."oid" IS '콘텐츠-게시판 매핑 OID (PK)';

COMMENT ON COLUMN "now_cms_cnt_board"."cnt_oid" IS '콘텐츠 OID (now_cms_cnt.oid 참조)';

COMMENT ON COLUMN "now_cms_cnt_board"."board_oid" IS '게시판 OID (now_cms_board.oid 참조)';

COMMENT ON COLUMN "now_cms_cnt_board"."sort_order" IS '게시판 내 콘텐츠 정렬 순서';

COMMENT ON COLUMN "now_cms_cnt_board"."primary_yn" IS '대표 게시판 여부 (Y/N). 동일 cnt_oid 에서 primary=Y 1건 권장. 다중 게시 가능하지만 default 표시용.';

COMMENT ON COLUMN "now_cms_cnt_board"."item_status" IS '상태: ENABLED / DISABLED / TRASHED / DELETED. 매핑 제거 시 DISABLED.';

COMMENT ON COLUMN "now_cms_cnt_board"."delete_user" IS '삭제자';

COMMENT ON COLUMN "now_cms_cnt_board"."delete_time" IS '삭제시간';

COMMENT ON COLUMN "now_cms_cnt_board"."insert_user" IS '입력자';

COMMENT ON COLUMN "now_cms_cnt_board"."update_user" IS '수정자';

COMMENT ON COLUMN "now_cms_cnt_board"."insert_time" IS '입력시간';

COMMENT ON COLUMN "now_cms_cnt_board"."update_time" IS '수정시간';

COMMENT ON TABLE "now_corp_company" IS '고객사/회사 기본 정보';

COMMENT ON COLUMN "now_corp_company"."oid" IS '고유 식별자 (PK)';

COMMENT ON COLUMN "now_corp_company"."comp_name" IS '회사 명';

COMMENT ON COLUMN "now_corp_company"."comp_id" IS '회사 비즈니스 식별자';

COMMENT ON COLUMN "now_corp_company"."group_oid" IS '소속 그룹 OID (now_corp_group 참조)';

COMMENT ON COLUMN "now_corp_company"."user_count" IS '소속 사용자 수 (캐시)';

COMMENT ON COLUMN "now_corp_company"."comp_note" IS '회사 설명';

COMMENT ON COLUMN "now_corp_company"."subscribe_time" IS '구독 시작 일시 (Epoch Milliseconds)';

COMMENT ON COLUMN "now_corp_company"."unsubscribe_time" IS '구독 종료 일시 (Epoch Milliseconds)';

COMMENT ON COLUMN "now_corp_company"."subscribe_yn" IS '구독 여부 (Y/N)';

COMMENT ON COLUMN "now_corp_company"."first_str" IS '확장 문자열 1';

COMMENT ON COLUMN "now_corp_company"."second_str" IS '확장 문자열 2';

COMMENT ON COLUMN "now_corp_company"."third_str" IS '확장 문자열 3';

COMMENT ON COLUMN "now_corp_company"."item_status" IS '폴더 상태: ENABLED, DISABLED, TRASHED, DELETED';

COMMENT ON COLUMN "now_corp_company"."insert_user" IS '입력자';

COMMENT ON COLUMN "now_corp_company"."update_user" IS '수정자';

COMMENT ON COLUMN "now_corp_company"."delete_user" IS '삭제자';

COMMENT ON COLUMN "now_corp_company"."insert_time" IS '입력시간';

COMMENT ON COLUMN "now_corp_company"."update_time" IS '수정시간';

COMMENT ON COLUMN "now_corp_company"."delete_time" IS '삭제시간';

COMMENT ON TABLE "now_corp_group" IS '회사 그룹/마스터 그룹 정보 (트리 구조)';

COMMENT ON COLUMN "now_corp_group"."oid" IS '고유 식별자 (PK)';

COMMENT ON COLUMN "now_corp_group"."parent_oid" IS '부모 그룹 OID (self-ref, now_corp_group 참조)';

COMMENT ON COLUMN "now_corp_group"."full_path" IS '전체 계층 경로';

COMMENT ON COLUMN "now_corp_group"."sort_order" IS '정렬 순서';

COMMENT ON COLUMN "now_corp_group"."node_depth" IS '깊이 (0이면 root)';

COMMENT ON COLUMN "now_corp_group"."group_type" IS '그룹 타입';

COMMENT ON COLUMN "now_corp_group"."group_id" IS '그룹 비즈니스 식별자';

COMMENT ON COLUMN "now_corp_group"."group_name" IS '그룹 명';

COMMENT ON COLUMN "now_corp_group"."group_note" IS '그룹 설명';

COMMENT ON COLUMN "now_corp_group"."first_str" IS '확장 문자열 1';

COMMENT ON COLUMN "now_corp_group"."second_str" IS '확장 문자열 2';

COMMENT ON COLUMN "now_corp_group"."third_str" IS '확장 문자열 3';

COMMENT ON COLUMN "now_corp_group"."item_status" IS '폴더 상태: ENABLED, DISABLED, TRASHED, DELETED';

COMMENT ON COLUMN "now_corp_group"."insert_user" IS '입력자';

COMMENT ON COLUMN "now_corp_group"."update_user" IS '수정자';

COMMENT ON COLUMN "now_corp_group"."delete_user" IS '삭제자';

COMMENT ON COLUMN "now_corp_group"."insert_time" IS '입력시간';

COMMENT ON COLUMN "now_corp_group"."update_time" IS '수정시간';

COMMENT ON COLUMN "now_corp_group"."delete_time" IS '삭제시간';

COMMENT ON TABLE "now_corp_schema" IS '회사별 멀티테넌트 스키마/테넌트 확장 설정 정보';

COMMENT ON COLUMN "now_corp_schema"."oid" IS '고유 식별자 (PK)';

COMMENT ON COLUMN "now_corp_schema"."comp_oid" IS '회사 OID (now_corp_company 참조)';

COMMENT ON COLUMN "now_corp_schema"."schema_id" IS '스키마 비즈니스 식별자';

COMMENT ON COLUMN "now_corp_schema"."schema_title" IS '스키마 표시 명';

COMMENT ON COLUMN "now_corp_schema"."sort_order" IS '정렬 순서';

COMMENT ON COLUMN "now_corp_schema"."item_status" IS '폴더 상태: ENABLED, DISABLED, TRASHED, DELETED';

COMMENT ON COLUMN "now_corp_schema"."insert_user" IS '입력자';

COMMENT ON COLUMN "now_corp_schema"."update_user" IS '수정자';

COMMENT ON COLUMN "now_corp_schema"."delete_user" IS '삭제자';

COMMENT ON COLUMN "now_corp_schema"."insert_time" IS '입력시간';

COMMENT ON COLUMN "now_corp_schema"."update_time" IS '수정시간';

COMMENT ON COLUMN "now_corp_schema"."delete_time" IS '삭제시간';

COMMENT ON TABLE "now_ct_client" IS 'Service Provider 클라이언트 마스터 정보';

COMMENT ON COLUMN "now_ct_client"."oid" IS '고유 식별자 (PK)';

COMMENT ON COLUMN "now_ct_client"."comp_oid" IS '회사 OID (cross-domain: now-corp)';

COMMENT ON COLUMN "now_ct_client"."group_oid" IS '그룹 OID (cross-domain: now-hr)';

COMMENT ON COLUMN "now_ct_client"."client_id" IS 'OAuth2 client_id';

COMMENT ON COLUMN "now_ct_client"."client_secret" IS 'OAuth2 client_secret';

COMMENT ON COLUMN "now_ct_client"."client_name" IS '클라이언트 표시 명';

COMMENT ON COLUMN "now_ct_client"."client_app" IS '연동 앱 식별자';

COMMENT ON COLUMN "now_ct_client"."client_type" IS '클라이언트 유형 (WEB/MOBILE/...)';

COMMENT ON COLUMN "now_ct_client"."grant_types" IS 'OAuth2 grant_types (공백 구분)';

COMMENT ON COLUMN "now_ct_client"."check_uri_yn" IS 'URI 화이트리스트 검증 여부 (Y/N)';

COMMENT ON COLUMN "now_ct_client"."check_ip_yn" IS 'IP 검증 여부 (Y/N)';

COMMENT ON COLUMN "now_ct_client"."check_user_yn" IS '사용자 매핑 검증 여부 (Y/N)';

COMMENT ON COLUMN "now_ct_client"."two_factor_yn" IS '2차 인증 강제 여부 (Y/N)';

COMMENT ON COLUMN "now_ct_client"."client_valid_time" IS 'access token 유효시간 (초)';

COMMENT ON COLUMN "now_ct_client"."max_login_count" IS '최대 동시 로그인 수';

COMMENT ON COLUMN "now_ct_client"."next_age" IS '토큰 갱신 주기(초)';

COMMENT ON COLUMN "now_ct_client"."max_age" IS '세션 최대 유지 시간(초)';

COMMENT ON COLUMN "now_ct_client"."start_time" IS '사용 시작 일시 (Epoch Milliseconds)';

COMMENT ON COLUMN "now_ct_client"."end_time" IS '사용 종료 일시 (Epoch Milliseconds)';

COMMENT ON COLUMN "now_ct_client"."sort_order" IS '정렬 순서';

COMMENT ON COLUMN "now_ct_client"."eam_yn" IS 'EAM 연동 여부 (Y/N)';

COMMENT ON COLUMN "now_ct_client"."http_link" IS '클라이언트 홈페이지 URL';

COMMENT ON COLUMN "now_ct_client"."custom_type" IS '커스텀 분류';

COMMENT ON COLUMN "now_ct_client"."first_str" IS '확장 문자열 1';

COMMENT ON COLUMN "now_ct_client"."second_str" IS '확장 문자열 2';

COMMENT ON COLUMN "now_ct_client"."third_str" IS '확장 문자열 3';

COMMENT ON COLUMN "now_ct_client"."fourth_str" IS '확장 문자열 4';

COMMENT ON COLUMN "now_ct_client"."fifth_str" IS '확장 문자열 5';

COMMENT ON COLUMN "now_ct_client"."sixth_str" IS '확장 문자열 6';

COMMENT ON COLUMN "now_ct_client"."item_status" IS '폴더 상태: ENABLED, DISABLED, TRASHED, DELETED';

COMMENT ON COLUMN "now_ct_client"."insert_user" IS '입력자';

COMMENT ON COLUMN "now_ct_client"."update_user" IS '수정자';

COMMENT ON COLUMN "now_ct_client"."delete_user" IS '삭제자';

COMMENT ON COLUMN "now_ct_client"."insert_time" IS '입력시간';

COMMENT ON COLUMN "now_ct_client"."update_time" IS '수정시간';

COMMENT ON COLUMN "now_ct_client"."delete_time" IS '삭제시간';

COMMENT ON TABLE "now_ct_client_uri" IS '클라이언트 허용/화이트리스트 URI 설정 정보';

COMMENT ON COLUMN "now_ct_client_uri"."oid" IS '고유 식별자 (PK)';

COMMENT ON COLUMN "now_ct_client_uri"."comp_oid" IS '회사 OID (cross-domain: now-corp)';

COMMENT ON COLUMN "now_ct_client_uri"."client_oid" IS '클라이언트 OID (now_ct_client 참조)';

COMMENT ON COLUMN "now_ct_client_uri"."uri_type" IS 'URI 유형 (REDIRECT, LOGOUT, WEBHOOK 등)';

COMMENT ON COLUMN "now_ct_client_uri"."client_uri" IS '허용 URI (정확 일치)';

COMMENT ON COLUMN "now_ct_client_uri"."item_status" IS '폴더 상태: ENABLED, DISABLED, TRASHED, DELETED';

COMMENT ON COLUMN "now_ct_client_uri"."insert_user" IS '입력자';

COMMENT ON COLUMN "now_ct_client_uri"."update_user" IS '수정자';

COMMENT ON COLUMN "now_ct_client_uri"."delete_user" IS '삭제자';

COMMENT ON COLUMN "now_ct_client_uri"."insert_time" IS '입력시간';

COMMENT ON COLUMN "now_ct_client_uri"."update_time" IS '수정시간';

COMMENT ON COLUMN "now_ct_client_uri"."delete_time" IS '삭제시간';

COMMENT ON TABLE "now_ct_client_user" IS '클라이언트별 접근 허용 사용자 매핑 (다대다 해소 테이블)';

COMMENT ON COLUMN "now_ct_client_user"."oid" IS '고유 식별자 (PK)';

COMMENT ON COLUMN "now_ct_client_user"."comp_oid" IS '회사 OID (cross-domain: now-corp)';

COMMENT ON COLUMN "now_ct_client_user"."client_oid" IS '클라이언트 OID (now_ct_client 참조)';

COMMENT ON COLUMN "now_ct_client_user"."user_oid" IS '사용자 OID (cross-domain: now-hr)';

COMMENT ON COLUMN "now_ct_client_user"."item_status" IS '폴더 상태: ENABLED, DISABLED, TRASHED, DELETED';

COMMENT ON COLUMN "now_ct_client_user"."insert_user" IS '입력자';

COMMENT ON COLUMN "now_ct_client_user"."update_user" IS '수정자';

COMMENT ON COLUMN "now_ct_client_user"."delete_user" IS '삭제자';

COMMENT ON COLUMN "now_ct_client_user"."insert_time" IS '입력시간';

COMMENT ON COLUMN "now_ct_client_user"."update_time" IS '수정시간';

COMMENT ON COLUMN "now_ct_client_user"."delete_time" IS '삭제시간';

COMMENT ON TABLE "now_flm_file_folder" IS '파일 폴더/디렉터리 트리 구조';

COMMENT ON COLUMN "now_flm_file_folder"."oid" IS '고유 식별자 (PK)';

COMMENT ON COLUMN "now_flm_file_folder"."parent_oid" IS '상위 폴더 OID (self-ref, now_flm_file_folder 참조, 최상위는 NULL)';

COMMENT ON COLUMN "now_flm_file_folder"."full_path" IS 'OID 기반 전체 경로 (예: /ROOT_OID/CHILD_OID)';

COMMENT ON COLUMN "now_flm_file_folder"."sort_order" IS '동일 부모 내 정렬 순서';

COMMENT ON COLUMN "now_flm_file_folder"."node_depth" IS '폴더 깊이 (0이면 root)';

COMMENT ON COLUMN "now_flm_file_folder"."folder_name" IS '폴더 이름';

COMMENT ON COLUMN "now_flm_file_folder"."folder_type" IS '폴더 타입 (NORMAL, SHARED, SYSTEM, PERSONAL, ATTACHMENT)';

COMMENT ON COLUMN "now_flm_file_folder"."owner_oid" IS '개인 폴더 소유 사용자 OID (cross-domain: now-hr, Ref 미생성)';

COMMENT ON COLUMN "now_flm_file_folder"."folder_note" IS '폴더 설명';

COMMENT ON COLUMN "now_flm_file_folder"."item_status" IS '폴더 상태: ENABLED, DISABLED, TRASHED, DELETED';

COMMENT ON COLUMN "now_flm_file_folder"."insert_user" IS '입력자';

COMMENT ON COLUMN "now_flm_file_folder"."update_user" IS '수정자';

COMMENT ON COLUMN "now_flm_file_folder"."delete_user" IS '삭제자';

COMMENT ON COLUMN "now_flm_file_folder"."insert_time" IS '입력시간';

COMMENT ON COLUMN "now_flm_file_folder"."update_time" IS '수정시간';

COMMENT ON COLUMN "now_flm_file_folder"."delete_time" IS '삭제시간';

COMMENT ON TABLE "now_flm_file" IS '논리 파일 마스터 (버전/대표 파일 참조)';

COMMENT ON COLUMN "now_flm_file"."oid" IS '고유 식별자 (PK, 논리 파일 OID)';

COMMENT ON COLUMN "now_flm_file"."folder_oid" IS '소속 폴더 OID (now_flm_file_folder 참조, 업무 첨부 전용이면 oid 필요)';

COMMENT ON COLUMN "now_flm_file"."file_name" IS '사용자 표시 논리 파일명';

COMMENT ON COLUMN "now_flm_file"."file_ext" IS '현재 대표 버전 확장자';

COMMENT ON COLUMN "now_flm_file"."file_type" IS '파일 유형 (FILE, VIRTUAL, LINK, SHORTCUT)';

COMMENT ON COLUMN "now_flm_file"."content_type" IS '현재 대표 버전 MIME 타입';

COMMENT ON COLUMN "now_flm_file"."current_item_oid" IS '현재 사용 중인 실제 파일 버전 OID (now_flm_file_item 참조, one-to-one)';

COMMENT ON COLUMN "now_flm_file"."current_version_no" IS '현재 버전 번호';

COMMENT ON COLUMN "now_flm_file"."file_size" IS '현재 대표 파일 크기 (Byte)';

COMMENT ON COLUMN "now_flm_file"."thumbnail_path" IS '현재 대표 썸네일 참조 경로';

COMMENT ON COLUMN "now_flm_file"."file_status" IS '파일 상태 (UPLOADING, ACTIVE, PROCESSING, ERROR, BLOCKED)';

COMMENT ON COLUMN "now_flm_file"."lock_yn" IS '파일 잠금 여부 (Y/N)';

COMMENT ON COLUMN "now_flm_file"."lock_user_oid" IS '잠금 설정자 OID';

COMMENT ON COLUMN "now_flm_file"."lock_time" IS '잠금 시각 (Epoch Milliseconds)';

COMMENT ON COLUMN "now_flm_file"."file_desc" IS '파일 설명';

COMMENT ON COLUMN "now_flm_file"."tag_text" IS '간단한 검색용 태그 (복잡하면 별도 태그 테이블 사용)';

COMMENT ON COLUMN "now_flm_file"."down_count" IS '다운로드 횟수';

COMMENT ON COLUMN "now_flm_file"."item_status" IS '상태: ENABLED, DISABLED, TRASHED, DELETED';

COMMENT ON COLUMN "now_flm_file"."insert_user" IS '입력자';

COMMENT ON COLUMN "now_flm_file"."update_user" IS '수정자';

COMMENT ON COLUMN "now_flm_file"."delete_user" IS '삭제자';

COMMENT ON COLUMN "now_flm_file"."insert_time" IS '입력시간';

COMMENT ON COLUMN "now_flm_file"."update_time" IS '수정시간';

COMMENT ON COLUMN "now_flm_file"."delete_time" IS '삭제시간';

COMMENT ON TABLE "now_flm_file_item" IS '논리 파일의 실제 버전/저장본';

COMMENT ON COLUMN "now_flm_file_item"."oid" IS '고유 식별자 (PK, 파일 버전 OID)';

COMMENT ON COLUMN "now_flm_file_item"."file_oid" IS '논리 파일 OID (now_flm_file 참조)';

COMMENT ON COLUMN "now_flm_file_item"."version_no" IS '파일 버전 번호';

COMMENT ON COLUMN "now_flm_file_item"."source_type" IS '원본 타입 (UPLOAD, STORAGE, EMAIL, SLACK, GOOGLE_DRIVE, WIKI 등)';

COMMENT ON COLUMN "now_flm_file_item"."source_id" IS '원본 시스템 객체 ID';

COMMENT ON COLUMN "now_flm_file_item"."source_version" IS '원본 시스템 Revision/ETag/historyId 등';

COMMENT ON COLUMN "now_flm_file_item"."source_uri" IS '해당 Snapshot의 원본 URI';

COMMENT ON COLUMN "now_flm_file_item"."source_modified_time" IS '외부 원본 객체의 최종 수정 시간 (Epoch Milliseconds)';

COMMENT ON COLUMN "now_flm_file_item"."item_name" IS '원본 파일명';

COMMENT ON COLUMN "now_flm_file_item"."item_ext" IS '확장자';

COMMENT ON COLUMN "now_flm_file_item"."content_type" IS 'MIME Type';

COMMENT ON COLUMN "now_flm_file_item"."thumbnail_path" IS '썸네일 위치';

COMMENT ON COLUMN "now_flm_file_item"."file_size" IS '파일 크기 (Byte)';

COMMENT ON COLUMN "now_flm_file_item"."file_hash" IS 'SHA-256 해시';

COMMENT ON COLUMN "now_flm_file_item"."storage_type" IS '저장소 타입 (DB, LOCAL, S3, AZURE, GCS)';

COMMENT ON COLUMN "now_flm_file_item"."storage_bucket" IS '버킷/컨테이너';

COMMENT ON COLUMN "now_flm_file_item"."storage_key" IS '저장소 객체 Key';

COMMENT ON COLUMN "now_flm_file_item"."text_content" IS 'DB에 직접 저장되는 원본 문자열 콘텐츠 (파싱/변환 결과 미저장)';

COMMENT ON COLUMN "now_flm_file_item"."upload_status" IS '업로드 상태 (PENDING/UPLOADING/COMPLETED/PARTIAL/FAILED)';

COMMENT ON COLUMN "now_flm_file_item"."scan_status" IS '스캔 상태 (NONE/PENDING/CLEAN/INFECTED/FAILED/SKIPPED)';

COMMENT ON COLUMN "now_flm_file_item"."parse_status" IS '파싱 상태 (READY/PROCESSING/COMPLETED/FAILED/SKIPPED)';

COMMENT ON COLUMN "now_flm_file_item"."image_width" IS '이미지 가로';

COMMENT ON COLUMN "now_flm_file_item"."image_height" IS '이미지 세로';

COMMENT ON COLUMN "now_flm_file_item"."video_duration" IS '영상 길이 밀리초';

COMMENT ON COLUMN "now_flm_file_item"."page_count" IS 'PDF/문서 페이지 수';

COMMENT ON COLUMN "now_flm_file_item"."item_status" IS '폴더 상태: ENABLED, DISABLED, TRASHED, DELETED';

COMMENT ON COLUMN "now_flm_file_item"."insert_user" IS '입력자';

COMMENT ON COLUMN "now_flm_file_item"."update_user" IS '수정자';

COMMENT ON COLUMN "now_flm_file_item"."delete_user" IS '삭제자';

COMMENT ON COLUMN "now_flm_file_item"."insert_time" IS '입력시간';

COMMENT ON COLUMN "now_flm_file_item"."update_time" IS '수정시간';

COMMENT ON COLUMN "now_flm_file_item"."delete_time" IS '삭제시간';

COMMENT ON TABLE "now_flm_file_asset" IS 'HTML/마크다운 변환, OCR, AI 요약 등 파생 자산';

COMMENT ON COLUMN "now_flm_file_asset"."oid" IS '고유 식별자 (PK, 파생 파일 OID)';

COMMENT ON COLUMN "now_flm_file_asset"."file_oid" IS '논리 파일 OID (now_flm_file 참조)';

COMMENT ON COLUMN "now_flm_file_asset"."file_item_oid" IS '파일 버전 OID (now_flm_file_item 참조)';

COMMENT ON COLUMN "now_flm_file_asset"."asset_type" IS '자산 타입 (HTML, MARKDOWN, PDF, TEXT, OCR_TEXT, THUMBNAIL, AI_SUMMARY 등)';

COMMENT ON COLUMN "now_flm_file_asset"."asset_option" IS '규격/옵션 (예: 200x200, 1080p, 128k, w600)';

COMMENT ON COLUMN "now_flm_file_asset"."asset_status" IS '자산 상태 (PENDING, PROCESSING, COMPLETE, ERROR)';

COMMENT ON COLUMN "now_flm_file_asset"."page_no" IS '페이지별 미리보기인 경우 페이지 번호';

COMMENT ON COLUMN "now_flm_file_asset"."storage_type" IS '저장소 타입 (DB/LOCAL/S3/AZURE/GCS)';

COMMENT ON COLUMN "now_flm_file_asset"."storage_bucket" IS '버킷/컨테이너';

COMMENT ON COLUMN "now_flm_file_asset"."storage_key" IS '저장소 객체 Key (텍스트 추출인 경우 NULL 가능)';

COMMENT ON COLUMN "now_flm_file_asset"."content_type" IS 'MIME Type';

COMMENT ON COLUMN "now_flm_file_asset"."content_size" IS '콘텐츠 크기 (Byte)';

COMMENT ON COLUMN "now_flm_file_asset"."content_text" IS '추출 텍스트 또는 AI 처리 결과';

COMMENT ON COLUMN "now_flm_file_asset"."image_width" IS '파생 이미지/썸네일 가로';

COMMENT ON COLUMN "now_flm_file_asset"."image_height" IS '파생 이미지/썸네일 세로';

COMMENT ON COLUMN "now_flm_file_asset"."lang_code" IS '언어 코드';

COMMENT ON COLUMN "now_flm_file_asset"."error_msg" IS '파이프라인 모듈 에러 로그';

COMMENT ON COLUMN "now_flm_file_asset"."item_status" IS '폴더 상태: ENABLED, DISABLED, TRASHED, DELETED';

COMMENT ON COLUMN "now_flm_file_asset"."insert_user" IS '입력자';

COMMENT ON COLUMN "now_flm_file_asset"."update_user" IS '수정자';

COMMENT ON COLUMN "now_flm_file_asset"."delete_user" IS '삭제자';

COMMENT ON COLUMN "now_flm_file_asset"."insert_time" IS '입력시간';

COMMENT ON COLUMN "now_flm_file_asset"."update_time" IS '수정시간';

COMMENT ON COLUMN "now_flm_file_asset"."delete_time" IS '삭제시간';

COMMENT ON TABLE "now_flm_attach" IS '게시판 등 업무에 사용되는 첨부 파일 매핑';

COMMENT ON COLUMN "now_flm_attach"."oid" IS '고유 식별자 (PK)';

COMMENT ON COLUMN "now_flm_attach"."biz_type" IS '업무 객체 타입 (USER.ATTACH, USER.PICTURE, BOARD.ATTACH, APPROVAL, NOTICE, QNA, PROFILE 등)';

COMMENT ON COLUMN "now_flm_attach"."biz_oid" IS '게시글·결재문서 등 업무 객체 OID';

COMMENT ON COLUMN "now_flm_attach"."biz_title" IS 'biz_oid 제목';

COMMENT ON COLUMN "now_flm_attach"."file_count" IS '파일 개수';

COMMENT ON COLUMN "now_flm_attach"."file_size" IS '총 파일 크기 (Byte)';

COMMENT ON COLUMN "now_flm_attach"."item_status" IS '폴더 상태: ENABLED, DISABLED, TRASHED, DELETED';

COMMENT ON COLUMN "now_flm_attach"."insert_user" IS '입력자';

COMMENT ON COLUMN "now_flm_attach"."update_user" IS '수정자';

COMMENT ON COLUMN "now_flm_attach"."delete_user" IS '삭제자';

COMMENT ON COLUMN "now_flm_attach"."insert_time" IS '입력시간';

COMMENT ON COLUMN "now_flm_attach"."update_time" IS '수정시간';

COMMENT ON COLUMN "now_flm_attach"."delete_time" IS '삭제시간';

COMMENT ON TABLE "now_hr_group" IS 'HR 그룹/조직 정보 (트리 구조)';

COMMENT ON COLUMN "now_hr_group"."oid" IS '고유 식별자 (PK)';

COMMENT ON COLUMN "now_hr_group"."parent_oid" IS '부모 그룹 OID (self-ref, now_hr_group 참조)';

COMMENT ON COLUMN "now_hr_group"."full_path" IS '전체 계층 경로';

COMMENT ON COLUMN "now_hr_group"."sort_order" IS '정렬 순서';

COMMENT ON COLUMN "now_hr_group"."node_depth" IS '깊이 (0이면 root)';

COMMENT ON COLUMN "now_hr_group"."group_type" IS '그룹 타입';

COMMENT ON COLUMN "now_hr_group"."group_id" IS '그룹 비즈니스 식별자';

COMMENT ON COLUMN "now_hr_group"."group_name" IS '그룹 명';

COMMENT ON COLUMN "now_hr_group"."owner_oid" IS '소유자/책임자 OID (HrUser 참조 가능, Ref 미생성)';

COMMENT ON COLUMN "now_hr_group"."group_note" IS '그룹 설명';

COMMENT ON COLUMN "now_hr_group"."sync_yn" IS '동기화 여부/직접입력 (Y/N)';

COMMENT ON COLUMN "now_hr_group"."sync_source" IS '동기화 원본 (LDAP, GOOGLE, MANUAL 등)';

COMMENT ON COLUMN "now_hr_group"."first_str" IS '확장 문자열 1';

COMMENT ON COLUMN "now_hr_group"."second_str" IS '확장 문자열 2';

COMMENT ON COLUMN "now_hr_group"."third_str" IS '확장 문자열 3';

COMMENT ON COLUMN "now_hr_group"."item_status" IS '폴더 상태: ENABLED, DISABLED, TRASHED, DELETED';

COMMENT ON COLUMN "now_hr_group"."insert_user" IS '입력자';

COMMENT ON COLUMN "now_hr_group"."update_user" IS '수정자';

COMMENT ON COLUMN "now_hr_group"."delete_user" IS '삭제자';

COMMENT ON COLUMN "now_hr_group"."insert_time" IS '입력시간';

COMMENT ON COLUMN "now_hr_group"."update_time" IS '수정시간';

COMMENT ON COLUMN "now_hr_group"."delete_time" IS '삭제시간';

COMMENT ON TABLE "now_hr_group_meta" IS '그룹 확장 메타 정보 (키-값)';

COMMENT ON COLUMN "now_hr_group_meta"."oid" IS '고유 식별자 (PK)';

COMMENT ON COLUMN "now_hr_group_meta"."group_oid" IS '그룹 OID (now_hr_group 참조)';

COMMENT ON COLUMN "now_hr_group_meta"."meta_type" IS '메타 타입';

COMMENT ON COLUMN "now_hr_group_meta"."meta_value" IS '메타 값';

COMMENT ON COLUMN "now_hr_group_meta"."type_oid" IS '타입 참조 OID (선택적)';

COMMENT ON COLUMN "now_hr_group_meta"."meta_name" IS '메타 표시 명';

COMMENT ON COLUMN "now_hr_group_meta"."item_status" IS '폴더 상태: ENABLED, DISABLED, TRASHED, DELETED';

COMMENT ON COLUMN "now_hr_group_meta"."insert_user" IS '입력자';

COMMENT ON COLUMN "now_hr_group_meta"."update_user" IS '수정자';

COMMENT ON COLUMN "now_hr_group_meta"."delete_user" IS '삭제자';

COMMENT ON COLUMN "now_hr_group_meta"."insert_time" IS '입력시간';

COMMENT ON COLUMN "now_hr_group_meta"."update_time" IS '수정시간';

COMMENT ON COLUMN "now_hr_group_meta"."delete_time" IS '삭제시간';

COMMENT ON TABLE "now_hr_group_user" IS '그룹/조직별 사용자 매핑 (다대다 관계 해소 테이블)';

COMMENT ON COLUMN "now_hr_group_user"."oid" IS '고유 식별자 (PK)';

COMMENT ON COLUMN "now_hr_group_user"."group_oid" IS '그룹 OID (now_hr_group 참조)';

COMMENT ON COLUMN "now_hr_group_user"."user_oid" IS '사용자 OID (now_hr_user 참조)';

COMMENT ON COLUMN "now_hr_group_user"."job_oid" IS '직무 OID (cross-domain, Ref 미생성)';

COMMENT ON COLUMN "now_hr_group_user"."org_yn" IS '대표 부서 여부 (orgYn=Y 이 대표 부서)';

COMMENT ON COLUMN "now_hr_group_user"."sort_order" IS '정렬 순서';

COMMENT ON COLUMN "now_hr_group_user"."other_note" IS '설명';

COMMENT ON COLUMN "now_hr_group_user"."join_time" IS '그룹 가입 일시 (Epoch Milliseconds)';

COMMENT ON COLUMN "now_hr_group_user"."start_time" IS '적용 시작 일시 (Epoch Milliseconds)';

COMMENT ON COLUMN "now_hr_group_user"."end_time" IS '적용 종료 일시 (Epoch Milliseconds, null/4102441199000 이면 무기한)';

COMMENT ON COLUMN "now_hr_group_user"."sync_yn" IS '동기화 여부/직접입력 (Y/N)';

COMMENT ON COLUMN "now_hr_group_user"."sync_source" IS '동기화 원본';

COMMENT ON COLUMN "now_hr_group_user"."first_str" IS '확장 문자열 1';

COMMENT ON COLUMN "now_hr_group_user"."second_str" IS '확장 문자열 2';

COMMENT ON COLUMN "now_hr_group_user"."third_str" IS '확장 문자열 3';

COMMENT ON COLUMN "now_hr_group_user"."item_status" IS '폴더 상태: ENABLED, DISABLED, TRASHED, DELETED';

COMMENT ON COLUMN "now_hr_group_user"."insert_user" IS '입력자';

COMMENT ON COLUMN "now_hr_group_user"."update_user" IS '수정자';

COMMENT ON COLUMN "now_hr_group_user"."delete_user" IS '삭제자';

COMMENT ON COLUMN "now_hr_group_user"."insert_time" IS '입력시간';

COMMENT ON COLUMN "now_hr_group_user"."update_time" IS '수정시간';

COMMENT ON COLUMN "now_hr_group_user"."delete_time" IS '삭제시간';

COMMENT ON TABLE "now_hr_user" IS 'HR 사용자 기본 정보';

COMMENT ON COLUMN "now_hr_user"."oid" IS '고유 식별자 (PK)';

COMMENT ON COLUMN "now_hr_user"."user_id" IS '사용자 비즈니스 식별자';

COMMENT ON COLUMN "now_hr_user"."user_status" IS '사용자 상태 (ACTIVE, INACTIVE, LOCKED 등)';

COMMENT ON COLUMN "now_hr_user"."user_division" IS '사용자 구분 (EMPLOYEE, EXTERNAL, SYSTEM 등)';

COMMENT ON COLUMN "now_hr_user"."dept_oid" IS '대표 부서 OID (cross-domain, Ref 미생성)';

COMMENT ON COLUMN "now_hr_user"."user_name" IS '사용자 표시 명';

COMMENT ON COLUMN "now_hr_user"."family_name" IS '성 (family name)';

COMMENT ON COLUMN "now_hr_user"."given_name" IS '이름 (given name)';

COMMENT ON COLUMN "now_hr_user"."middle_name" IS '미들네임';

COMMENT ON COLUMN "now_hr_user"."user_alias" IS '별칭';

COMMENT ON COLUMN "now_hr_user"."user_email" IS '이메일 (평문)';

COMMENT ON COLUMN "now_hr_user"."user_email_enc" IS '이메일 (암호화)';

COMMENT ON COLUMN "now_hr_user"."user_email_hash" IS '이메일 해시 (검색용)';

COMMENT ON COLUMN "now_hr_user"."email_vf_yn" IS '이메일 검증 여부 (Y/N)';

COMMENT ON COLUMN "now_hr_user"."hand_phone" IS '휴대폰 (평문)';

COMMENT ON COLUMN "now_hr_user"."hand_phone_enc" IS '휴대폰 (암호화)';

COMMENT ON COLUMN "now_hr_user"."hand_phone_hash" IS '휴대폰 해시 (검색용)';

COMMENT ON COLUMN "now_hr_user"."phone_vf_yn" IS '휴대폰 검증 여부 (Y/N)';

COMMENT ON COLUMN "now_hr_user"."user_gender" IS '성별 (M/F/...)';

COMMENT ON COLUMN "now_hr_user"."birth_day" IS '생년월일';

COMMENT ON COLUMN "now_hr_user"."personal_email" IS '개인 이메일 (평문)';

COMMENT ON COLUMN "now_hr_user"."personal_email_enc" IS '개인 이메일 (암호화)';

COMMENT ON COLUMN "now_hr_user"."personal_email_hash" IS '개인 이메일 해시';

COMMENT ON COLUMN "now_hr_user"."home_phone" IS '자택 전화 (평문)';

COMMENT ON COLUMN "now_hr_user"."home_phone_enc" IS '자택 전화 (암호화)';

COMMENT ON COLUMN "now_hr_user"."home_phone_hash" IS '자택 전화 해시';

COMMENT ON COLUMN "now_hr_user"."position_oid" IS '직급 OID (cross-domain, Ref 미생성)';

COMMENT ON COLUMN "now_hr_user"."grade_oid" IS '직렬/등급 OID (cross-domain, Ref 미생성)';

COMMENT ON COLUMN "now_hr_user"."duty_oid" IS '직무 OID (cross-domain, Ref 미생성)';

COMMENT ON COLUMN "now_hr_user"."user_picture" IS '프로필 사진 URL';

COMMENT ON COLUMN "now_hr_user"."user_locale" IS '사용자 로케일 (ko_KR, en_US 등)';

COMMENT ON COLUMN "now_hr_user"."user_note" IS '설명';

COMMENT ON COLUMN "now_hr_user"."sync_yn" IS '동기화 여부/직접입력 (Y/N)';

COMMENT ON COLUMN "now_hr_user"."sync_source" IS '동기화 원본';

COMMENT ON COLUMN "now_hr_user"."del_user_id" IS '삭제 처리한 user_id (감사 추적)';

COMMENT ON COLUMN "now_hr_user"."first_str" IS '확장 문자열 1';

COMMENT ON COLUMN "now_hr_user"."second_str" IS '확장 문자열 2';

COMMENT ON COLUMN "now_hr_user"."third_str" IS '확장 문자열 3';

COMMENT ON COLUMN "now_hr_user"."item_status" IS '폴더 상태: ENABLED, DISABLED, TRASHED, DELETED';

COMMENT ON COLUMN "now_hr_user"."insert_user" IS '입력자';

COMMENT ON COLUMN "now_hr_user"."update_user" IS '수정자';

COMMENT ON COLUMN "now_hr_user"."delete_user" IS '삭제자';

COMMENT ON COLUMN "now_hr_user"."insert_time" IS '입력시간';

COMMENT ON COLUMN "now_hr_user"."update_time" IS '수정시간';

COMMENT ON COLUMN "now_hr_user"."delete_time" IS '삭제시간';

COMMENT ON TABLE "now_hr_user_meta" IS '사용자 확장 메타 정보 (키-값)';

COMMENT ON COLUMN "now_hr_user_meta"."oid" IS '고유 식별자 (PK)';

COMMENT ON COLUMN "now_hr_user_meta"."user_oid" IS '사용자 OID (now_hr_user 참조)';

COMMENT ON COLUMN "now_hr_user_meta"."meta_type" IS '메타 타입';

COMMENT ON COLUMN "now_hr_user_meta"."meta_value" IS '메타 값';

COMMENT ON COLUMN "now_hr_user_meta"."meta_name" IS '메타 표시 명';

COMMENT ON COLUMN "now_hr_user_meta"."item_status" IS '폴더 상태: ENABLED, DISABLED, TRASHED, DELETED';

COMMENT ON COLUMN "now_hr_user_meta"."insert_user" IS '입력자';

COMMENT ON COLUMN "now_hr_user_meta"."update_user" IS '수정자';

COMMENT ON COLUMN "now_hr_user_meta"."delete_user" IS '삭제자';

COMMENT ON COLUMN "now_hr_user_meta"."insert_time" IS '입력시간';

COMMENT ON COLUMN "now_hr_user_meta"."update_time" IS '수정시간';

COMMENT ON COLUMN "now_hr_user_meta"."delete_time" IS '삭제시간';

COMMENT ON TABLE "now_login_alk" IS '연동 로그인 및 소셜 계정 매핑 정보 (ALK)';

COMMENT ON COLUMN "now_login_alk"."oid" IS '고유 식별자 (PK)';

COMMENT ON COLUMN "now_login_alk"."comp_oid" IS '회사 OID (cross-domain: now-corp)';

COMMENT ON COLUMN "now_login_alk"."alk_type" IS '연동 타입 (SOCIAL, LDAP, SAML, OAUTH 등)';

COMMENT ON COLUMN "now_login_alk"."alk_site" IS '연동 사이트 (KAKAO, NAVER, GOOGLE, ... )';

COMMENT ON COLUMN "now_login_alk"."alk_id" IS '외부 시스템의 사용자 ID';

COMMENT ON COLUMN "now_login_alk"."user_oid" IS '내부 사용자 OID (now_login_user_info 참조)';

COMMENT ON COLUMN "now_login_alk"."user_id" IS '내부 사용자 비즈니스 ID (조회 보조)';

COMMENT ON COLUMN "now_login_alk"."alk_note" IS '연동 계정 설명';

COMMENT ON COLUMN "now_login_alk"."first_str" IS '확장 문자열 1';

COMMENT ON COLUMN "now_login_alk"."second_str" IS '확장 문자열 2';

COMMENT ON COLUMN "now_login_alk"."third_str" IS '확장 문자열 3';

COMMENT ON COLUMN "now_login_alk"."fourth_str" IS '확장 문자열 4';

COMMENT ON COLUMN "now_login_alk"."fifth_str" IS '확장 문자열 5';

COMMENT ON COLUMN "now_login_alk"."custom_info" IS '연동 계정 커스텀 정보 (JSON)';

COMMENT ON COLUMN "now_login_alk"."item_status" IS '폴더 상태: ENABLED, DISABLED, TRASHED, DELETED';

COMMENT ON COLUMN "now_login_alk"."insert_user" IS '입력자';

COMMENT ON COLUMN "now_login_alk"."update_user" IS '수정자';

COMMENT ON COLUMN "now_login_alk"."delete_user" IS '삭제자';

COMMENT ON COLUMN "now_login_alk"."insert_time" IS '입력시간';

COMMENT ON COLUMN "now_login_alk"."update_time" IS '수정시간';

COMMENT ON COLUMN "now_login_alk"."delete_time" IS '삭제시간';

COMMENT ON TABLE "now_login_config" IS '회사별 로그인 정책/설정 정보';

COMMENT ON COLUMN "now_login_config"."oid" IS '고유 식별자 (PK)';

COMMENT ON COLUMN "now_login_config"."config_id" IS '설정 비즈니스 식별자';

COMMENT ON COLUMN "now_login_config"."config_group" IS '설정 그룹';

COMMENT ON COLUMN "now_login_config"."config_title" IS '설정 표시 명';

COMMENT ON COLUMN "now_login_config"."config_value" IS '설정 값 (JSON 등)';

COMMENT ON COLUMN "now_login_config"."item_status" IS '폴더 상태: ENABLED, DISABLED, TRASHED, DELETED';

COMMENT ON COLUMN "now_login_config"."insert_user" IS '입력자';

COMMENT ON COLUMN "now_login_config"."update_user" IS '수정자';

COMMENT ON COLUMN "now_login_config"."delete_user" IS '삭제자';

COMMENT ON COLUMN "now_login_config"."insert_time" IS '입력시간';

COMMENT ON COLUMN "now_login_config"."update_time" IS '수정시간';

COMMENT ON COLUMN "now_login_config"."delete_time" IS '삭제시간';

COMMENT ON TABLE "now_login_history" IS '로그인 인증 이력 레코드 (감사 추적)';

COMMENT ON COLUMN "now_login_history"."oid" IS '고유 식별자 (PK)';

COMMENT ON COLUMN "now_login_history"."comp_oid" IS '회사 OID (cross-domain: now-corp)';

COMMENT ON COLUMN "now_login_history"."user_oid" IS '사용자 OID (now_login_user_info 참조)';

COMMENT ON COLUMN "now_login_history"."user_id" IS '사용자 비즈니스 ID (조회 보조)';

COMMENT ON COLUMN "now_login_history"."user_name" IS '사용자 표시 명';

COMMENT ON COLUMN "now_login_history"."client_oid" IS '클라이언트 OID (cross-domain: now-ct, Ref 미생성)';

COMMENT ON COLUMN "now_login_history"."client_id" IS '클라이언트 비즈니스 ID (조회 보조)';

COMMENT ON COLUMN "now_login_history"."login_ip" IS '로그인 IP';

COMMENT ON COLUMN "now_login_history"."session_id" IS '세션 ID';

COMMENT ON COLUMN "now_login_history"."success_yn" IS '성공 여부 (Y/N)';

COMMENT ON COLUMN "now_login_history"."user_type" IS '사용자 타입 (EMPLOYEE, EXTERNAL, SYSTEM 등)';

COMMENT ON COLUMN "now_login_history"."auth_type" IS '인증 타입 (PASSWORD, OAUTH, 2FA, FIDO 등)';

COMMENT ON COLUMN "now_login_history"."message" IS '인증 결과 메시지';

COMMENT ON COLUMN "now_login_history"."first_str" IS '확장 문자열 1';

COMMENT ON COLUMN "now_login_history"."second_str" IS '확장 문자열 2';

COMMENT ON COLUMN "now_login_history"."custom_info" IS '커스텀 정보 (JSON)';

COMMENT ON COLUMN "now_login_history"."item_status" IS '폴더 상태: ENABLED, DISABLED, TRASHED, DELETED';

COMMENT ON COLUMN "now_login_history"."insert_user" IS '입력자';

COMMENT ON COLUMN "now_login_history"."update_user" IS '수정자';

COMMENT ON COLUMN "now_login_history"."delete_user" IS '삭제자';

COMMENT ON COLUMN "now_login_history"."insert_time" IS '입력시간';

COMMENT ON COLUMN "now_login_history"."update_time" IS '수정시간';

COMMENT ON COLUMN "now_login_history"."delete_time" IS '삭제시간';

COMMENT ON TABLE "now_login_in_user" IS '현재 로그인 중인 사용자 세션/디바이스 정보';

COMMENT ON COLUMN "now_login_in_user"."oid" IS '고유 식별자 (PK)';

COMMENT ON COLUMN "now_login_in_user"."comp_oid" IS '회사 OID (cross-domain: now-corp)';

COMMENT ON COLUMN "now_login_in_user"."user_oid" IS '사용자 OID (now_login_user_info 참조)';

COMMENT ON COLUMN "now_login_in_user"."client_oid" IS '클라이언트 OID (cross-domain: now-ct, Ref 미생성)';

COMMENT ON COLUMN "now_login_in_user"."login_ip" IS '로그인 IP';

COMMENT ON COLUMN "now_login_in_user"."auth_method" IS '인증 방법 (PASSWORD, OAUTH, 2FA 등)';

COMMENT ON COLUMN "now_login_in_user"."login_device" IS '로그인 디바이스 (WEB, MOBILE, ... )';

COMMENT ON COLUMN "now_login_in_user"."once_id" IS '1회용 ID (검증용)';

COMMENT ON COLUMN "now_login_in_user"."session_id" IS '세션 ID';

COMMENT ON COLUMN "now_login_in_user"."device_id" IS '디바이스 ID';

COMMENT ON COLUMN "now_login_in_user"."bws_enc_value" IS 'BWS 암호화 값';

COMMENT ON COLUMN "now_login_in_user"."login_param" IS '로그인 파라미터 (JSON)';

COMMENT ON COLUMN "now_login_in_user"."expired_yn" IS '만료 여부 (Y/N)';

COMMENT ON COLUMN "now_login_in_user"."expired_time" IS '만료 일시 (Epoch Milliseconds)';

COMMENT ON COLUMN "now_login_in_user"."expired_cause" IS '만료 사유';

COMMENT ON COLUMN "now_login_in_user"."start_time" IS '세션 시작 일시 (Epoch Milliseconds)';

COMMENT ON COLUMN "now_login_in_user"."next_age" IS '다음 갱신 주기(초)';

COMMENT ON COLUMN "now_login_in_user"."next_expired_time" IS '다음 만료 일시';

COMMENT ON COLUMN "now_login_in_user"."max_expired_time" IS '최대 만료 일시';

COMMENT ON COLUMN "now_login_in_user"."last_conn_time" IS '마지막 연결 시각';

COMMENT ON COLUMN "now_login_in_user"."first_str" IS '확장 문자열 1';

COMMENT ON COLUMN "now_login_in_user"."second_str" IS '확장 문자열 2';

COMMENT ON COLUMN "now_login_in_user"."third_str" IS '확장 문자열 3';

COMMENT ON COLUMN "now_login_in_user"."fourth_str" IS '확장 문자열 4';

COMMENT ON COLUMN "now_login_in_user"."fifth_str" IS '확장 문자열 5';

COMMENT ON COLUMN "now_login_in_user"."custom_info" IS '커스텀 정보 (JSON)';

COMMENT ON COLUMN "now_login_in_user"."item_status" IS '폴더 상태: ENABLED, DISABLED, TRASHED, DELETED';

COMMENT ON COLUMN "now_login_in_user"."insert_user" IS '입력자';

COMMENT ON COLUMN "now_login_in_user"."update_user" IS '수정자';

COMMENT ON COLUMN "now_login_in_user"."delete_user" IS '삭제자';

COMMENT ON COLUMN "now_login_in_user"."insert_time" IS '입력시간';

COMMENT ON COLUMN "now_login_in_user"."update_time" IS '수정시간';

COMMENT ON COLUMN "now_login_in_user"."delete_time" IS '삭제시간';

COMMENT ON TABLE "now_login_user_info" IS '로그인 사용자 보안 및 마스터 정보';

COMMENT ON COLUMN "now_login_user_info"."oid" IS '고유 식별자 (PK)';

COMMENT ON COLUMN "now_login_user_info"."comp_oid" IS '회사 OID (cross-domain: now-corp)';

COMMENT ON COLUMN "now_login_user_info"."user_id" IS '사용자 비즈니스 ID (entity length=50, 운영 정책상 시스템 유일)';

COMMENT ON COLUMN "now_login_user_info"."pass_word" IS '비밀번호 해시';

COMMENT ON COLUMN "now_login_user_info"."password_salt" IS '비밀번호 salt';

COMMENT ON COLUMN "now_login_user_info"."login_status" IS '로그인 상태 (ACTIVE, LOCKED, DISABLED 등)';

COMMENT ON COLUMN "now_login_user_info"."login_enc_value" IS '로그인 암호화 값';

COMMENT ON COLUMN "now_login_user_info"."two_factor_yn" IS '2차 인증 사용 여부 (Y/N)';

COMMENT ON COLUMN "now_login_user_info"."locked_yn" IS '계정 잠금 여부 (Y/N)';

COMMENT ON COLUMN "now_login_user_info"."locked_time" IS '잠금 시작 일시 (Epoch Milliseconds)';

COMMENT ON COLUMN "now_login_user_info"."hr_access_yn" IS '동기화된 HR 로그인 가능 여부. 미확인 시 NULL이며 인증은 HR 상태 원본 확인';

COMMENT ON COLUMN "now_login_user_info"."hr_linked_yn" IS '명시적으로 N인 독립 시스템 계정만 HR 조회 생략. Y 또는 NULL이면 HR 연결 확인';

COMMENT ON COLUMN "now_login_user_info"."pass_fail_count" IS '비밀번호 실패 횟수';

COMMENT ON COLUMN "now_login_user_info"."pass_fail_time" IS '비밀번호 마지막 실패 시각';

COMMENT ON COLUMN "now_login_user_info"."pass_changed_time" IS '비밀번호 최종 변경 시각';

COMMENT ON COLUMN "now_login_user_info"."last_login_time" IS '마지막 로그인 시각';

COMMENT ON COLUMN "now_login_user_info"."pre_login_time" IS '직전 로그인 시각';

COMMENT ON COLUMN "now_login_user_info"."logged_count" IS '누적 로그인 횟수';

COMMENT ON COLUMN "now_login_user_info"."login_start_time" IS '현재 세션 시작 시각';

COMMENT ON COLUMN "now_login_user_info"."login_end_time" IS '현재 세션 종료 시각';

COMMENT ON COLUMN "now_login_user_info"."item_status" IS '폴더 상태: ENABLED, DISABLED, TRASHED, DELETED';

COMMENT ON COLUMN "now_login_user_info"."insert_user" IS '입력자';

COMMENT ON COLUMN "now_login_user_info"."update_user" IS '수정자';

COMMENT ON COLUMN "now_login_user_info"."delete_user" IS '삭제자';

COMMENT ON COLUMN "now_login_user_info"."insert_time" IS '입력시간';

COMMENT ON COLUMN "now_login_user_info"."update_time" IS '수정시간';

COMMENT ON COLUMN "now_login_user_info"."delete_time" IS '삭제시간';

COMMENT ON TABLE "now_share_config" IS '회사/전사 공통 설정 (현재 복원 미지원).

- 키: (group_oid, config_id)
- group_oid: 설정이 속한 그룹 트리 노드의 now_share_group.oid (group_type=''CONFIG'' 노드)
- 다른 도메인은 ShareModelInterService.getConfig(compOid)로 회사별 Map 조회.
- 변경 시 ShareHistory(actionType=ADD/EDIT, targetType=''ShareConfig'') 기록.
- SHARE_CONFIG_MAP:{compOid} 캐시 키를 evict해야 다른 도메인의 캐시도 무효화됨.

[마이그레이션 1.3 / 2026-11-26] config_group → group_oid 컬럼명 변경.
  - 데이터 변환 불필요 (저장 값은 이미 ShareGroup 의 OID).
  - 운영 DDL (아래 SQL 은 **문서 전용**이며 에이전트가 실행하지 않는다):
      ALTER TABLE now_share_config RENAME COLUMN config_group TO group_oid;
      ALTER TABLE now_share_config RENAME INDEX uk_share_config_group_id TO uk_share_config_group_oid_id;
      ALTER TABLE now_share_config RENAME INDEX idx_share_config_group TO idx_share_config_group_oid;
  - 배포 순서: 구버전 코드가 config_group 을 참조하므로 **코드 동시 배포 후 DDL 적용** 권장.
  - 롤백 DDL: ALTER TABLE now_share_config RENAME COLUMN group_oid TO config_group; (인덱스 이름 원복 병행)
';

COMMENT ON COLUMN "now_share_config"."oid" IS '고유 식별자 (AbstractEditEntity/AbstractTreeEntity 미상속, 직접 매핑)';

COMMENT ON COLUMN "now_share_config"."config_id" IS '설정 키 (도메인에서 lookup 시 사용하는 논리적 식별자)';

COMMENT ON COLUMN "now_share_config"."group_oid" IS '설정 그룹 OID (now_share_group.oid 참조. 설정이 속한 그룹 트리 노드)';

COMMENT ON COLUMN "now_share_config"."config_title" IS '관리 화면에 표시되는 제목';

COMMENT ON COLUMN "now_share_config"."config_value" IS '설정 값 (문자열로 직렬화. JSON/문자열 모두 허용)';

COMMENT ON COLUMN "now_share_config"."config_info" IS '설정 정보 (UI정보를 json 형식으로 저장)';

COMMENT ON COLUMN "now_share_config"."update_user" IS '수정자(oid)';

COMMENT ON COLUMN "now_share_config"."insert_user" IS '입력자(oid)';

COMMENT ON COLUMN "now_share_config"."insert_time" IS '입력시간 (epoch millis)';

COMMENT ON COLUMN "now_share_config"."update_time" IS '수정시간 (epoch millis)';

COMMENT ON COLUMN "now_share_config"."delete_user" IS '삭제자(oid). 일반적으로 soft delete 처리.';

COMMENT ON COLUMN "now_share_config"."delete_time" IS '삭제시간 (epoch millis)';

COMMENT ON COLUMN "now_share_config"."item_status" IS '상태. ENABLED | DISABLED | TRASHED | DELETED';

COMMENT ON TABLE "now_share_code" IS '공통 코드 (현재 복원 미지원).

- 키: (code_type, code)
- 다른 도메인은 ShareModelInterService.getCodeMap(compOid, codeType)로 Map<code, codeName> 조회.
- 변경 시 ShareHistory(actionType=ADD/EDIT, targetType=''ShareCode'') 기록.
- SHARE_CODE:{compOid}:{codeType} 캐시 키를 evict.
- 컴보박스/라디오 등의 옵션 소스.
';

COMMENT ON COLUMN "now_share_code"."oid" IS '고유 식별자';

COMMENT ON COLUMN "now_share_code"."code_type" IS '코드 그룹 (예: USER_STATUS, ROLE_TYPE, MENU_TYPE ...)';

COMMENT ON COLUMN "now_share_code"."code" IS '코드 값 (논리적 식별자, 코드 그룹 내 유니크)';

COMMENT ON COLUMN "now_share_code"."code_name" IS '코드 표시명 (UI/리포트용)';

COMMENT ON COLUMN "now_share_code"."code_note" IS '설명';

COMMENT ON COLUMN "now_share_code"."sort_order" IS '정렬 순서 (UI 콤보박스 정렬에 사용)';

COMMENT ON COLUMN "now_share_code"."update_user" IS '수정자(oid)';

COMMENT ON COLUMN "now_share_code"."insert_user" IS '입력자(oid)';

COMMENT ON COLUMN "now_share_code"."insert_time" IS '입력시간 (epoch millis)';

COMMENT ON COLUMN "now_share_code"."update_time" IS '수정시간 (epoch millis)';

COMMENT ON COLUMN "now_share_code"."delete_user" IS '삭제자(oid)';

COMMENT ON COLUMN "now_share_code"."delete_time" IS '삭제시간 (epoch millis)';

COMMENT ON COLUMN "now_share_code"."item_status" IS '상태. ENABLED | DISABLED | TRASHED | DELETED';

COMMENT ON TABLE "now_share_group" IS '그룹 트리 (not rollbackable).

- 책임: AbstractTreeEntity 상속. parent_oid 셀프참조.
- 변경 이벤트: ADD, EDIT, REMOVE, PATH_CHANGE, USE_YN_CHANGE.
- 트리 변경은 서비스 트랜잭션에서 처리하고, 커밋 후 ShareGroupEventListener가 별도 트랜잭션에서 비동기로 이력을 기록한다.
- 트리 구조의 부분 롤백은 후속 변경을 건너뛰므로 위험 → 롤백 정책에서 제외.
';

COMMENT ON COLUMN "now_share_group"."oid" IS '고유 식별자';

COMMENT ON COLUMN "now_share_group"."parent_oid" IS '부모 그룹 OID (최상위는 NULL). 트리 셀프참조.';

COMMENT ON COLUMN "now_share_group"."full_path" IS 'OID 기반 전체 경로. 예: /ROOT_OID/PARENT_OID/THIS_OID (AbstractTreeEntity length=500)';

COMMENT ON COLUMN "now_share_group"."sort_order" IS '동일 부모 내 정렬 순서 (AbstractTreeEntity)';

COMMENT ON COLUMN "now_share_group"."node_depth" IS '깊이. 0이면 root (AbstractTreeEntity Integer)';

COMMENT ON COLUMN "now_share_group"."group_type" IS '그룹 타입 (예: ROLE_GROUP, PERMISSION_GROUP, MENU_GROUP ...)';

COMMENT ON COLUMN "now_share_group"."group_id" IS '그룹의 논리 식별자 (트리 노드 내 유니크)';

COMMENT ON COLUMN "now_share_group"."group_name" IS '그룹 표시명';

COMMENT ON COLUMN "now_share_group"."group_note" IS '설명';

COMMENT ON COLUMN "now_share_group"."first_str" IS '커스텀 스트링 1';

COMMENT ON COLUMN "now_share_group"."second_str" IS '커스텀 스트링 2';

COMMENT ON COLUMN "now_share_group"."third_str" IS '커스텀 스트링 3';

COMMENT ON COLUMN "now_share_group"."update_user" IS '수정자(oid)';

COMMENT ON COLUMN "now_share_group"."insert_user" IS '입력자(oid)';

COMMENT ON COLUMN "now_share_group"."insert_time" IS '입력시간 (epoch millis)';

COMMENT ON COLUMN "now_share_group"."update_time" IS '수정시간 (epoch millis)';

COMMENT ON COLUMN "now_share_group"."delete_user" IS '삭제자(oid)';

COMMENT ON COLUMN "now_share_group"."delete_time" IS '삭제시간 (epoch millis)';

COMMENT ON COLUMN "now_share_group"."item_status" IS '상태. ENABLED | DISABLED | TRASHED | DELETED';

COMMENT ON TABLE "now_share_server_key" IS '비대칭 서버 키 (not rollbackable).

- 책임: 외부 시스템과 통신 시 사용할 서명/암호화 키.
- 키 회전: 신규 row 추가(keyVersion 증가) + 기존 row expired 처리.
- ShareServerKeyInterService.getSign()/getEncrypt()로 조회, toKeyPair(dto)로 KeyPair 변환.
- 활성 키가 없으면 운영 알림 (PRD NFR-020).
- privateKey 마스킹/권한 게이트 적용 (PRD §8.4 NFR-010, AQ-003).
';

COMMENT ON COLUMN "now_share_server_key"."oid" IS '고유 식별자';

COMMENT ON COLUMN "now_share_server_key"."key_type" IS '키 타입. SIGN(서명) | ENCRYPT(암호화). keyType별 활성 키 1개 이상 보장.';

COMMENT ON COLUMN "now_share_server_key"."public_key" IS '공개키 (PEM 또는 Base64). 외부 시스템과 공유 가능.';

COMMENT ON COLUMN "now_share_server_key"."private_key" IS '개인키. 응답 시 마스킹 권장. 암호화 저장 권장 (AQ-003).';

COMMENT ON COLUMN "now_share_server_key"."key_version" IS '키 버전. 회전 시 증가. (key_type, key_version) 유니크.';

COMMENT ON COLUMN "now_share_server_key"."expired" IS '만료 플래그. Y/N. expired_time 이전이라도 expired=Y면 활성 키에서 제외.';

COMMENT ON COLUMN "now_share_server_key"."expired_time" IS '만료 시각 (epoch millis). expired_time <= now 면 비활성.';

COMMENT ON COLUMN "now_share_server_key"."update_user" IS '수정자(oid)';

COMMENT ON COLUMN "now_share_server_key"."insert_user" IS '입력자(oid)';

COMMENT ON COLUMN "now_share_server_key"."insert_time" IS '입력시간 (epoch millis)';

COMMENT ON COLUMN "now_share_server_key"."update_time" IS '수정시간 (epoch millis)';

COMMENT ON COLUMN "now_share_server_key"."delete_user" IS '삭제자(oid)';

COMMENT ON COLUMN "now_share_server_key"."delete_time" IS '삭제시간 (epoch millis)';

COMMENT ON COLUMN "now_share_server_key"."item_status" IS '상태. ENABLED | DISABLED | TRASHED | DELETED';

COMMENT ON TABLE "now_share_auth_code" IS '인증 후속처리 코드 (not rollbackable).

- 책임: now-login 인증 성공 후 외부 시스템이 사용할 코드 저장.
- 만료 정책: expired_time 초과 시 조회 결과에서 즉시 제외.
- 보안: queryString/customInfo는 민감정보. 암호화 저장 권장.
- ShareAuthCodeInterService.get/add/edit 인터페이스로 다른 도메인이 사용.
';

COMMENT ON COLUMN "now_share_auth_code"."oid" IS '고유 식별자';

COMMENT ON COLUMN "now_share_auth_code"."user_oid" IS '사용자 OID (now-hr 연관)';

COMMENT ON COLUMN "now_share_auth_code"."user_id" IS '사용자 ID (로그인 ID)';

COMMENT ON COLUMN "now_share_auth_code"."client_oid" IS '클라이언트 OID (now-ct 연관)';

COMMENT ON COLUMN "now_share_auth_code"."client_id" IS '클라이언트 ID';

COMMENT ON COLUMN "now_share_auth_code"."sid" IS '세션 ID (인증 후속처리에 사용)';

COMMENT ON COLUMN "now_share_auth_code"."query_string" IS '콜백 URL의 queryString (민감정보). 암호화 저장 권장.';

COMMENT ON COLUMN "now_share_auth_code"."custom_info" IS '추가 커스텀 정보 (민감정보). 암호화 저장 권장.';

COMMENT ON COLUMN "now_share_auth_code"."expired" IS '만료 플래그. Y/N. 명시적 만료.';

COMMENT ON COLUMN "now_share_auth_code"."max_expired_time" IS '최대 만료 가능 시각 (epoch millis). 발급 시점 + 정책 시간.';

COMMENT ON COLUMN "now_share_auth_code"."expired_time" IS '실제 만료 시각 (epoch millis). 초과 시 조회 결과에서 제외.';

COMMENT ON COLUMN "now_share_auth_code"."insert_user" IS '발급자(oid)';

COMMENT ON COLUMN "now_share_auth_code"."insert_time" IS '발급시간 (epoch millis)';

COMMENT ON COLUMN "now_share_auth_code"."delete_user" IS '삭제자(oid)';

COMMENT ON COLUMN "now_share_auth_code"."delete_time" IS '삭제시간 (epoch millis)';

COMMENT ON COLUMN "now_share_auth_code"."item_status" IS '상태. ENABLED | DISABLED | TRASHED | DELETED';

COMMENT ON TABLE "now_share_ip_filter" IS 'IP 접근 제어 (not rollbackable).

- 책임: API Gateway/서비스 진입점에서 IP 화이트리스트/블랙리스트.
- 두 종류: entityType=''COMMON'' (전사 공통) + (entityType, entity_oid) 특정 엔티티별.
- 캐시 정책: 변경/삭제 시 COMMON_IP:{compOid} 캐시 키 evict.
- deny-by-default 정책 적용 가능 (PRD §10.4, AQ-004).
';

COMMENT ON COLUMN "now_share_ip_filter"."oid" IS '고유 식별자';

COMMENT ON COLUMN "now_share_ip_filter"."entity_oid" IS '엔티티 OID (특정 엔티티에만 적용 시). entityType=COMMON이면 NULL.';

COMMENT ON COLUMN "now_share_ip_filter"."entity_type" IS '엔티티 타입. COMMON(전사 공통) 또는 특정 도메인 타입.';

COMMENT ON COLUMN "now_share_ip_filter"."ip_title" IS 'IP 정책 제목 (관리자 식별용)';

COMMENT ON COLUMN "now_share_ip_filter"."ip_value" IS 'IP/CIDR 값. 예: 192.168.1.0/24 또는 10.0.0.1';

COMMENT ON COLUMN "now_share_ip_filter"."ip_type" IS 'IP 종류. SINGLE/CIDR/RANGE 등.';

COMMENT ON COLUMN "now_share_ip_filter"."access_type" IS '접근 제어. ALLOW(허용) | DENY(차단). deny-by-default 정책 검토(AQ-004).';

COMMENT ON COLUMN "now_share_ip_filter"."update_user" IS '수정자(oid)';

COMMENT ON COLUMN "now_share_ip_filter"."insert_user" IS '입력자(oid)';

COMMENT ON COLUMN "now_share_ip_filter"."insert_time" IS '입력시간 (epoch millis)';

COMMENT ON COLUMN "now_share_ip_filter"."update_time" IS '수정시간 (epoch millis)';

COMMENT ON COLUMN "now_share_ip_filter"."delete_user" IS '삭제자(oid)';

COMMENT ON COLUMN "now_share_ip_filter"."delete_time" IS '삭제시간 (epoch millis)';

COMMENT ON COLUMN "now_share_ip_filter"."item_status" IS '상태. ENABLED | DISABLED | TRASHED | DELETED';

COMMENT ON TABLE "now_share_history" IS '변경 이력/감사 추적 (not rollbackable).

- 책임: 모든 도메인 변경의 감사 추적 + "최신 이력 롤백" 정책의 원본.
- 키: (target_type, target_oid, target_version).
- histBefore/histAfter는 정규화 JSON (같은 의미는 같은 문자열).
- 롤백 시 원본 체크섬과 대상별 최신 버전을 확인한다. 현재 업무 데이터 대조는 호출자 책임이다.
- ShareEventHistoryInterService.addEvent(dto)로 발행.
- 롤백 기록과 후속 처리는 구분한다.
- errorMap 응답 시 histBefore/histAfter payload는 노출하지 않는 것이 설계 목표다.

- 로컬 배포에서는 기본키와 유일 제약을 유지하기 위해 파티션을 사용하지 않는다.';

COMMENT ON COLUMN "now_share_history"."oid" IS '고유 식별자';

COMMENT ON COLUMN "now_share_history"."session_id" IS '발급자 세션 ID (감사 추적)';

COMMENT ON COLUMN "now_share_history"."request_id" IS '발급자 요청 ID (감사 추적)';

COMMENT ON COLUMN "now_share_history"."request_seq" IS '요청 내 시퀀스. 동일 request_id 내 순서.';

COMMENT ON COLUMN "now_share_history"."client_oid" IS '클라이언트 OID (now-ct 연관)';

COMMENT ON COLUMN "now_share_history"."event_time" IS '이벤트 발생 시간 (epoch millis)';

COMMENT ON COLUMN "now_share_history"."actor_user_oid" IS '발급자(사용자) OID (감사 추적, NFR-013)';

COMMENT ON COLUMN "now_share_history"."actor_client_ip" IS '발급자 IP (감사 추적, NFR-013)';

COMMENT ON COLUMN "now_share_history"."actor_user_agent" IS '발급자 User-Agent (감사 추적, NFR-013)';

COMMENT ON COLUMN "now_share_history"."action_type" IS '액션 타입. ADD | EDIT | REMOVE | ROLLBACK | PATH_CHANGE | USE_YN_CHANGE';

COMMENT ON COLUMN "now_share_history"."target_type" IS '대상 타입. 예: ShareConfig, ShareCode, ShareGroup, ...';

COMMENT ON COLUMN "now_share_history"."target_oid" IS '대상 row의 OID. (targetType, targetOid, targetVersion) 유니크.';

COMMENT ON COLUMN "now_share_history"."target_key1" IS '대상 보조 키 1 (예: configId). 검색 보조용.';

COMMENT ON COLUMN "now_share_history"."target_key2" IS '대상 보조 키 2 (예: codeType). 검색 보조용.';

COMMENT ON COLUMN "now_share_history"."target_version" IS '대상 버전. 대상 유형과 OID별로 증가. 롤백 시에도 새 버전 할당.';

COMMENT ON COLUMN "now_share_history"."hist_summary" IS '변경 요약 (관리자 조회용)';

COMMENT ON COLUMN "now_share_history"."hist_reason" IS '변경 사유 (관리자 GraphQL에서는 선택 입력)';

COMMENT ON COLUMN "now_share_history"."hist_before" IS '변경 전 상태 정규화 JSON. 같은 의미는 같은 문자열.';

COMMENT ON COLUMN "now_share_history"."hist_after" IS '변경 후 상태 정규화 JSON. 같은 의미는 같은 문자열.';

COMMENT ON COLUMN "now_share_history"."hist_system" IS '시스템 코드 (어느 도메인/모듈에서 발생했는지 식별)';

COMMENT ON COLUMN "now_share_history"."hist_checksum" IS '액션, 대상 유형·OID, 변경 전후 값, 발생 시각의 SHA-256. 롤백 전 대조한다.';

COMMENT ON COLUMN "now_share_history"."rollback_oid" IS '롤백 시 원본 이력의 OID. ROLLBACK 액션에서만 사용.';

COMMENT ON COLUMN "now_share_history"."first_str" IS '커스텀 스트링 1';

COMMENT ON COLUMN "now_share_history"."second_str" IS '커스텀 스트링 2';

COMMENT ON COLUMN "now_share_history"."third_str" IS '커스텀 스트링 3';

COMMENT ON COLUMN "now_share_history"."insert_user" IS '입력자(oid). AbstractEditEntity 대신 직접 매핑.';

COMMENT ON COLUMN "now_share_history"."insert_time" IS '입력시간 (epoch millis)';

COMMENT ON TABLE "now_share_db_cache" IS '영속 캐시 (DB 저장, not rollbackable).

- 책임: DB에 저장되는 캐시. SharePersistCacheInterService 경유.
- 키: cache_key 전역 유일. key_hash는 비유일 조회 보조. upsert.
- cache_group: 마지막 기록자의 무효화 태그.
- TTL: 현재 시각이 expires_at과 같으면 단건 조회에서 제외하고, 지난 뒤 일괄 정리한다.
- 그룹 단위 evict: remove(groupId).
- removeByGroup(group)은 현재 해당 그룹 태그가 붙은 행만 삭제하므로 그룹 간 공유 키의 evict는
  근사적이며, 캐시 레벨 miss만 만들고 원본에는 영향을 주지 않는다.
';

COMMENT ON COLUMN "now_share_db_cache"."cache_id" IS 'UUIDv7 bytes(16). AbstractSolidCacheEntity.';

COMMENT ON COLUMN "now_share_db_cache"."key_hash" IS 'cacheKey의 xx3 64-bit 파생 해시. 단독 유일성 없음. 조회 보조 비유일 인덱스.';

COMMENT ON COLUMN "now_share_db_cache"."cache_key" IS '캐시 키 (바이트). 논리 키이며 전역 유일. 직렬화된 키. AbstractSolidCacheEntity.';

COMMENT ON COLUMN "now_share_db_cache"."cache_group" IS '마지막 기록자의 무효화 태그. 키 유일성 축이 아님.';

COMMENT ON COLUMN "now_share_db_cache"."cache_value" IS '캐시 값 (바이트). 직렬화된 객체. AbstractSolidCacheEntity.';

COMMENT ON COLUMN "now_share_db_cache"."byte_size" IS 'cache_value 바이트 크기. AbstractSolidCacheEntity.';

COMMENT ON COLUMN "now_share_db_cache"."insert_time" IS '저장 시간 (epoch millis). AbstractSolidCacheEntity.';

COMMENT ON COLUMN "now_share_db_cache"."expires_at" IS '만료 시각 (epoch millis). NULL이면 영구. 만료 시각부터 단건 조회 불가.';

COMMENT ON TABLE "now_share_solid_cache" IS 'L1/L2/DB 하이브리드 캐시 원본 (not rollbackable).

- 책임: L1(Caffeine) → L2(Solid Cache) → DB(this) 순서 조회 패턴의 원본.
- 키: cache_key 전역 유일. key_hash는 비유일 조회 보조. upsert.
- cache_group: 마지막 기록자의 무효화 태그.
- TTL: 현재 시각이 expires_at과 같으면 단건 조회에서 제외하고, 지난 뒤 일괄 정리한다.
- ShareSolidCacheInterService.get/put/removeByGroup/evict 인터페이스 경유.
- removeByGroup(group)은 현재 해당 그룹 태그가 붙은 행만 삭제하므로 그룹 간 공유 키의 evict는
  근사적이며, 캐시 레벨 miss만 만들고 원본에는 영향을 주지 않는다.
';

COMMENT ON COLUMN "now_share_solid_cache"."cache_id" IS 'UUIDv7 bytes(16). AbstractSolidCacheEntity.';

COMMENT ON COLUMN "now_share_solid_cache"."key_hash" IS 'cacheKey의 xx3 64-bit 파생 해시. 단독 유일성 없음. 조회 보조 비유일 인덱스.';

COMMENT ON COLUMN "now_share_solid_cache"."cache_key" IS '캐시 키 (바이트). 논리 키이며 전역 유일. 직렬화된 키. AbstractSolidCacheEntity.';

COMMENT ON COLUMN "now_share_solid_cache"."cache_group" IS '마지막 기록자의 무효화 태그. 키 유일성 축이 아님.';

COMMENT ON COLUMN "now_share_solid_cache"."cache_value" IS '캐시 값 (바이트). 직렬화된 객체. AbstractSolidCacheEntity.';

COMMENT ON COLUMN "now_share_solid_cache"."byte_size" IS 'cache_value 바이트 크기. AbstractSolidCacheEntity.';

COMMENT ON COLUMN "now_share_solid_cache"."insert_time" IS '저장 시간 (epoch millis). AbstractSolidCacheEntity.';

COMMENT ON COLUMN "now_share_solid_cache"."expires_at" IS '만료 시각 (epoch millis). NULL이면 영구. 만료 시각부터 단건 조회 불가.';

COMMENT ON TABLE "now_sync_connector" IS 'Connector Master.

Connector가 무엇을 어디에서 어떻게 동기화할 것인지에 대한
설정과 마지막 성공 checkpoint를 관리한다.

실행 상태와 실행 이력은 now_sync_run에서 관리한다.

last_cursor는 성공한 실행의 cursor만 반영한다.
';

COMMENT ON COLUMN "now_sync_connector"."oid" IS '고유 식별자 (PK)';

COMMENT ON COLUMN "now_sync_connector"."connector_name" IS 'Connector 표시 이름';

COMMENT ON COLUMN "now_sync_connector"."connector_type" IS 'Connector 유형 (S3, GOOGLE_DRIVE, FILE_SYSTEM, REST 등)';

COMMENT ON COLUMN "now_sync_connector"."source_root" IS '외부 Source의 동기화 시작 위치';

COMMENT ON COLUMN "now_sync_connector"."config_json" IS 'Connector별 설정 JSON (Credential 자체 저장 비권장)';

COMMENT ON COLUMN "now_sync_connector"."last_sync_time" IS '마지막 동기화 시도 시간 (Epoch Milliseconds)';

COMMENT ON COLUMN "now_sync_connector"."last_success_time" IS '마지막 성공 시간 (Epoch Milliseconds)';

COMMENT ON COLUMN "now_sync_connector"."last_cursor" IS '마지막 성공 Sync의 checkpoint/cursor';

COMMENT ON COLUMN "now_sync_connector"."item_status" IS '폴더 상태: ENABLED, DISABLED, DELETED';

COMMENT ON COLUMN "now_sync_connector"."insert_user" IS '입력자';

COMMENT ON COLUMN "now_sync_connector"."update_user" IS '수정자';

COMMENT ON COLUMN "now_sync_connector"."delete_user" IS '삭제자';

COMMENT ON COLUMN "now_sync_connector"."insert_time" IS '입력시간';

COMMENT ON COLUMN "now_sync_connector"."update_time" IS '수정시간';

COMMENT ON COLUMN "now_sync_connector"."delete_time" IS '삭제시간';

COMMENT ON TABLE "now_sync_run" IS 'Connector 하나에 대한 한 번의 동기화 실행.

MANUAL, BATCH, SCHEDULE, API 등 실행 방법과 관계없이
Connector별로 하나의 Run을 생성한다.

Batch에서 여러 Connector를 실행하는 경우에도
Connector마다 각각 별도의 Run을 생성한다.

external_run_id를 사용하면 동일 Batch/Scheduler 실행에서
생성된 여러 Run을 논리적으로 묶어 조회할 수 있다.

PARTIAL은 일부 Source Item은 성공하고
일부 Source Item은 실패한 경우를 의미한다.
';

COMMENT ON COLUMN "now_sync_run"."oid" IS '고유 식별자 (PK, 한 번의 동기화 실행 OID)';

COMMENT ON COLUMN "now_sync_run"."connector_oid" IS '실행 대상 Connector OID (now_sync_connector 참조)';

COMMENT ON COLUMN "now_sync_run"."run_type" IS '실행 유형 (MANUAL, BATCH, SCHEDULE, API, REALTIME)';

COMMENT ON COLUMN "now_sync_run"."run_status" IS '실행 상태 (READY, RUNNING, SUCCESS, PARTIAL, FAILED, CANCELLED)';

COMMENT ON COLUMN "now_sync_run"."external_run_id" IS 'Spring Batch JobExecution ID 등 외부 실행 ID (논리적 묶음용)';

COMMENT ON COLUMN "now_sync_run"."start_time" IS 'Sync 시작 시간 (Epoch Milliseconds)';

COMMENT ON COLUMN "now_sync_run"."end_time" IS 'Sync 종료 시간 (Epoch Milliseconds)';

COMMENT ON COLUMN "now_sync_run"."scaned_count" IS '외부에서 발견한 전체 Item 수';

COMMENT ON COLUMN "now_sync_run"."created_count" IS '신규 생성에 성공한 Item 수';

COMMENT ON COLUMN "now_sync_run"."updated_count" IS '변경 동기화에 성공한 Item 수';

COMMENT ON COLUMN "now_sync_run"."deleted_count" IS '삭제 처리에 성공한 Item 수';

COMMENT ON COLUMN "now_sync_run"."moved_count" IS 'folder가 변경된 경우 Item 수';

COMMENT ON COLUMN "now_sync_run"."skipped_count" IS '변경 없음 또는 정책에 의해 Skip한 Item 수';

COMMENT ON COLUMN "now_sync_run"."error_count" IS '처리 실패 Item 수';

COMMENT ON COLUMN "now_sync_run"."start_cursor" IS '실행 시작 시 사용한 checkpoint/cursor';

COMMENT ON COLUMN "now_sync_run"."end_cursor" IS '실행에서 획득한 다음 checkpoint/cursor';

COMMENT ON COLUMN "now_sync_run"."error_code" IS 'Run 자체 오류 코드';

COMMENT ON COLUMN "now_sync_run"."error_msg" IS 'Run 자체 오류 메시지';

COMMENT ON COLUMN "now_sync_run"."insert_user" IS '수동 실행 시 사용자 OID 등';

COMMENT ON COLUMN "now_sync_run"."update_user" IS '수정자 (현재 미사용)';

COMMENT ON COLUMN "now_sync_run"."insert_time" IS '입력시간';

COMMENT ON COLUMN "now_sync_run"."update_time" IS '수정시간';

COMMENT ON TABLE "now_sync_source_mapping" IS '외부 Connector Item과 내부 File/Folder 사이의 영속 Mapping.

하나의 Connector에서 동일 source_id는 하나의 Mapping만 유지한다.

Sync Run에 직접 소속되지 않고 여러 Run에 걸쳐 동일 Mapping을 유지한다.

source_version, source_etag, source_size, source_modified_time은
마지막 성공 Sync 시점의 외부 Source 상태를 저장한다.

last_seen_run_oid:
  마지막으로 외부 Source 존재를 확인한 Run.

last_sync_run_oid:
  마지막으로 실제 동기화에 성공한 Run.

동기화 실패 시 마지막 성공 Source 상태는 변경하지 않고
sync_status와 last_error_* 정보를 갱신한다.

SourceMappingStore의 영속 저장소 역할을 한다.
';

COMMENT ON COLUMN "now_sync_source_mapping"."oid" IS '고유 식별자 (PK)';

COMMENT ON COLUMN "now_sync_source_mapping"."connector_oid" IS 'Source를 소유하는 Connector OID (now_sync_connector 참조)';

COMMENT ON COLUMN "now_sync_source_mapping"."source_id" IS '외부 시스템의 고유 Item ID';

COMMENT ON COLUMN "now_sync_source_mapping"."source_parent_id" IS '외부 Parent Item ID';

COMMENT ON COLUMN "now_sync_source_mapping"."source_type" IS '외부 Item 유형 (FILE, FOLDER)';

COMMENT ON COLUMN "now_sync_source_mapping"."source_name" IS '외부 Item 이름';

COMMENT ON COLUMN "now_sync_source_mapping"."source_path" IS '외부 시스템 기준 논리 경로';

COMMENT ON COLUMN "now_sync_source_mapping"."source_uri" IS '외부 Source URI';

COMMENT ON COLUMN "now_sync_source_mapping"."source_version" IS '마지막 성공 Sync의 외부 Version/Revision ID';

COMMENT ON COLUMN "now_sync_source_mapping"."source_etag" IS '마지막 성공 Sync의 외부 ETag';

COMMENT ON COLUMN "now_sync_source_mapping"."source_size" IS '마지막 성공 Sync의 외부 Source 크기';

COMMENT ON COLUMN "now_sync_source_mapping"."source_modified_time" IS '마지막 성공 Sync의 외부 Source 최종 수정 시간';

COMMENT ON COLUMN "now_sync_source_mapping"."folder_oid" IS '내부 Folder OID (cross-domain: now-flm)';

COMMENT ON COLUMN "now_sync_source_mapping"."file_oid" IS '내부 논리 File OID (cross-domain: now-flm)';

COMMENT ON COLUMN "now_sync_source_mapping"."file_item_oid" IS '마지막 성공 Sync의 File Item OID (cross-domain: now-flm)';

COMMENT ON COLUMN "now_sync_source_mapping"."last_seen_run_oid" IS '마지막으로 Source 존재를 확인한 Run OID (now_sync_run 참조)';

COMMENT ON COLUMN "now_sync_source_mapping"."last_sync_run_oid" IS '마지막으로 성공적으로 동기화한 Run OID (now_sync_run 참조)';

COMMENT ON COLUMN "now_sync_source_mapping"."last_seen_time" IS '마지막으로 외부 Source 존재를 확인한 시간';

COMMENT ON COLUMN "now_sync_source_mapping"."last_sync_time" IS '마지막 성공 동기화 시간';

COMMENT ON COLUMN "now_sync_source_mapping"."sync_status" IS '동기화 상태 (PENDING, SYNCED, FAILED, DELETED)';

COMMENT ON COLUMN "now_sync_source_mapping"."last_error_code" IS '마지막 동기화 오류 코드';

COMMENT ON COLUMN "now_sync_source_mapping"."last_error_msg" IS '마지막 동기화 오류 메시지';

COMMENT ON COLUMN "now_sync_source_mapping"."last_error_time" IS '마지막 동기화 오류 발생 시간';

COMMENT ON COLUMN "now_sync_source_mapping"."item_status" IS '폴더 상태: NORMAL, DELETED';

COMMENT ON COLUMN "now_sync_source_mapping"."insert_user" IS '입력자 (현재 미사용)';

COMMENT ON COLUMN "now_sync_source_mapping"."update_user" IS '수정자 (현재 미사용)';

COMMENT ON COLUMN "now_sync_source_mapping"."delete_user" IS '삭제자 (현재 미사용)';

COMMENT ON COLUMN "now_sync_source_mapping"."insert_time" IS '입력시간';

COMMENT ON COLUMN "now_sync_source_mapping"."update_time" IS '수정시간';

COMMENT ON COLUMN "now_sync_source_mapping"."delete_time" IS '삭제시간';

ALTER TABLE "now_am_role_subject" ADD FOREIGN KEY ("role_oid") REFERENCES "now_am_role" ("oid") ON DELETE CASCADE ON UPDATE NO ACTION DEFERRABLE INITIALLY IMMEDIATE;

ALTER TABLE "now_am_role_perm" ADD FOREIGN KEY ("role_oid") REFERENCES "now_am_role" ("oid") ON DELETE CASCADE ON UPDATE NO ACTION DEFERRABLE INITIALLY IMMEDIATE;

ALTER TABLE "now_am_role_perm" ADD FOREIGN KEY ("perm_oid") REFERENCES "now_am_perm" ("oid") ON DELETE CASCADE ON UPDATE NO ACTION DEFERRABLE INITIALLY IMMEDIATE;

ALTER TABLE "now_am_perm_subject" ADD FOREIGN KEY ("perm_oid") REFERENCES "now_am_perm" ("oid") ON DELETE CASCADE ON UPDATE NO ACTION DEFERRABLE INITIALLY IMMEDIATE;

ALTER TABLE "now_am_perm_subject_cond" ADD FOREIGN KEY ("perm_subject_oid") REFERENCES "now_am_perm_subject" ("oid") ON DELETE CASCADE ON UPDATE NO ACTION DEFERRABLE INITIALLY IMMEDIATE;

ALTER TABLE "now_am_perm_hash_list" ADD FOREIGN KEY ("hash_oid") REFERENCES "now_am_perm_hash" ("oid") ON DELETE CASCADE ON UPDATE NO ACTION DEFERRABLE INITIALLY IMMEDIATE;

ALTER TABLE "now_am_perm_hash_list" ADD FOREIGN KEY ("perm_oid") REFERENCES "now_am_perm" ("oid") ON DELETE CASCADE ON UPDATE NO ACTION DEFERRABLE INITIALLY IMMEDIATE;

ALTER TABLE "now_am_resource" ADD FOREIGN KEY ("perm_hash_oid") REFERENCES "now_am_perm_hash" ("oid") ON DELETE SET NULL ON UPDATE NO ACTION DEFERRABLE INITIALLY IMMEDIATE;

ALTER TABLE "now_am_resource" ADD FOREIGN KEY ("parent_oid") REFERENCES "now_am_resource" ("oid") ON DELETE CASCADE ON UPDATE NO ACTION DEFERRABLE INITIALLY IMMEDIATE;

ALTER TABLE "now_am_entity_hash" ADD FOREIGN KEY ("perm_hash_oid") REFERENCES "now_am_perm_hash" ("oid") ON DELETE SET NULL ON UPDATE NO ACTION DEFERRABLE INITIALLY IMMEDIATE;

ALTER TABLE "now_cms_cnt_rev" ADD FOREIGN KEY ("cnt_oid") REFERENCES "now_cms_cnt" ("oid") ON DELETE NO ACTION ON UPDATE NO ACTION DEFERRABLE INITIALLY IMMEDIATE;

ALTER TABLE "now_cms_cnt_pub_evt" ADD FOREIGN KEY ("cnt_oid") REFERENCES "now_cms_cnt" ("oid") ON DELETE NO ACTION ON UPDATE NO ACTION DEFERRABLE INITIALLY IMMEDIATE;

ALTER TABLE "now_cms_cnt_pub_evt" ADD FOREIGN KEY ("rev_oid") REFERENCES "now_cms_cnt_rev" ("oid") ON DELETE NO ACTION ON UPDATE NO ACTION DEFERRABLE INITIALLY IMMEDIATE;

ALTER TABLE "now_cms_route" ADD FOREIGN KEY ("cnt_oid") REFERENCES "now_cms_cnt" ("oid") ON DELETE NO ACTION ON UPDATE NO ACTION DEFERRABLE INITIALLY IMMEDIATE;

ALTER TABLE "now_cms_preview_token" ADD FOREIGN KEY ("cnt_oid") REFERENCES "now_cms_cnt" ("oid") ON DELETE NO ACTION ON UPDATE NO ACTION DEFERRABLE INITIALLY IMMEDIATE;

ALTER TABLE "now_cms_cnt_media_ref" ADD FOREIGN KEY ("cnt_oid") REFERENCES "now_cms_cnt" ("oid") ON DELETE NO ACTION ON UPDATE NO ACTION DEFERRABLE INITIALLY IMMEDIATE;

ALTER TABLE "now_cms_cnt_media_ref" ADD FOREIGN KEY ("rev_oid") REFERENCES "now_cms_cnt_rev" ("oid") ON DELETE NO ACTION ON UPDATE NO ACTION DEFERRABLE INITIALLY IMMEDIATE;

ALTER TABLE "now_cms_taxon" ADD FOREIGN KEY ("parent_oid") REFERENCES "now_cms_taxon" ("oid") ON DELETE NO ACTION ON UPDATE NO ACTION DEFERRABLE INITIALLY IMMEDIATE;

ALTER TABLE "now_cms_cnt_taxon" ADD FOREIGN KEY ("cnt_oid") REFERENCES "now_cms_cnt" ("oid") ON DELETE NO ACTION ON UPDATE NO ACTION DEFERRABLE INITIALLY IMMEDIATE;

ALTER TABLE "now_cms_cnt_taxon" ADD FOREIGN KEY ("rev_oid") REFERENCES "now_cms_cnt_rev" ("oid") ON DELETE NO ACTION ON UPDATE NO ACTION DEFERRABLE INITIALLY IMMEDIATE;

ALTER TABLE "now_cms_cnt_taxon" ADD FOREIGN KEY ("taxon_oid") REFERENCES "now_cms_taxon" ("oid") ON DELETE NO ACTION ON UPDATE NO ACTION DEFERRABLE INITIALLY IMMEDIATE;

ALTER TABLE "now_cms_webhook_event" ADD FOREIGN KEY ("webhook_oid") REFERENCES "now_cms_webhook" ("oid") ON DELETE NO ACTION ON UPDATE NO ACTION DEFERRABLE INITIALLY IMMEDIATE;

ALTER TABLE "now_cms_comment" ADD FOREIGN KEY ("cnt_oid") REFERENCES "now_cms_cnt" ("oid") ON DELETE NO ACTION ON UPDATE NO ACTION DEFERRABLE INITIALLY IMMEDIATE;

ALTER TABLE "now_cms_comment" ADD FOREIGN KEY ("cnt_oid", "parent_oid") REFERENCES "now_cms_comment" ("cnt_oid", "oid") ON DELETE NO ACTION ON UPDATE NO ACTION DEFERRABLE INITIALLY IMMEDIATE;

ALTER TABLE "now_cms_content_review" ADD FOREIGN KEY ("cnt_oid") REFERENCES "now_cms_cnt" ("oid") ON DELETE NO ACTION ON UPDATE NO ACTION DEFERRABLE INITIALLY IMMEDIATE;

ALTER TABLE "now_cms_board" ADD FOREIGN KEY ("parent_oid") REFERENCES "now_cms_board" ("oid") ON DELETE NO ACTION ON UPDATE NO ACTION DEFERRABLE INITIALLY IMMEDIATE;

ALTER TABLE "now_cms_cnt_board" ADD FOREIGN KEY ("cnt_oid") REFERENCES "now_cms_cnt" ("oid") ON DELETE NO ACTION ON UPDATE NO ACTION DEFERRABLE INITIALLY IMMEDIATE;

ALTER TABLE "now_cms_cnt_board" ADD FOREIGN KEY ("board_oid") REFERENCES "now_cms_board" ("oid") ON DELETE NO ACTION ON UPDATE NO ACTION DEFERRABLE INITIALLY IMMEDIATE;

ALTER TABLE "now_corp_group" ADD FOREIGN KEY ("parent_oid") REFERENCES "now_corp_group" ("oid") ON DELETE NO ACTION ON UPDATE NO ACTION DEFERRABLE INITIALLY IMMEDIATE;

ALTER TABLE "now_corp_company" ADD FOREIGN KEY ("group_oid") REFERENCES "now_corp_group" ("oid") ON DELETE NO ACTION ON UPDATE NO ACTION DEFERRABLE INITIALLY IMMEDIATE;

ALTER TABLE "now_corp_schema" ADD FOREIGN KEY ("comp_oid") REFERENCES "now_corp_company" ("oid") ON DELETE NO ACTION ON UPDATE NO ACTION DEFERRABLE INITIALLY IMMEDIATE;

ALTER TABLE "now_ct_client_uri" ADD FOREIGN KEY ("client_oid") REFERENCES "now_ct_client" ("oid") ON DELETE NO ACTION ON UPDATE NO ACTION DEFERRABLE INITIALLY IMMEDIATE;

ALTER TABLE "now_ct_client_user" ADD FOREIGN KEY ("client_oid") REFERENCES "now_ct_client" ("oid") ON DELETE NO ACTION ON UPDATE NO ACTION DEFERRABLE INITIALLY IMMEDIATE;

ALTER TABLE "now_flm_file_folder" ADD FOREIGN KEY ("parent_oid") REFERENCES "now_flm_file_folder" ("oid") ON DELETE NO ACTION ON UPDATE NO ACTION DEFERRABLE INITIALLY IMMEDIATE;

ALTER TABLE "now_flm_file" ADD FOREIGN KEY ("folder_oid") REFERENCES "now_flm_file_folder" ("oid") ON DELETE NO ACTION ON UPDATE NO ACTION DEFERRABLE INITIALLY IMMEDIATE;

ALTER TABLE "now_flm_file_item" ADD FOREIGN KEY ("file_oid") REFERENCES "now_flm_file" ("oid") ON DELETE NO ACTION ON UPDATE NO ACTION DEFERRABLE INITIALLY IMMEDIATE;

ALTER TABLE "now_flm_file" ADD FOREIGN KEY ("current_item_oid") REFERENCES "now_flm_file_item" ("oid") ON DELETE NO ACTION ON UPDATE NO ACTION DEFERRABLE INITIALLY IMMEDIATE;

ALTER TABLE "now_flm_file_asset" ADD FOREIGN KEY ("file_oid") REFERENCES "now_flm_file" ("oid") ON DELETE NO ACTION ON UPDATE NO ACTION DEFERRABLE INITIALLY IMMEDIATE;

ALTER TABLE "now_flm_file_asset" ADD FOREIGN KEY ("file_item_oid") REFERENCES "now_flm_file_item" ("oid") ON DELETE NO ACTION ON UPDATE NO ACTION DEFERRABLE INITIALLY IMMEDIATE;

ALTER TABLE "now_hr_group" ADD FOREIGN KEY ("parent_oid") REFERENCES "now_hr_group" ("oid") ON DELETE NO ACTION ON UPDATE NO ACTION DEFERRABLE INITIALLY IMMEDIATE;

ALTER TABLE "now_hr_group_meta" ADD FOREIGN KEY ("group_oid") REFERENCES "now_hr_group" ("oid") ON DELETE NO ACTION ON UPDATE NO ACTION DEFERRABLE INITIALLY IMMEDIATE;

ALTER TABLE "now_hr_group_user" ADD FOREIGN KEY ("group_oid") REFERENCES "now_hr_group" ("oid") ON DELETE NO ACTION ON UPDATE NO ACTION DEFERRABLE INITIALLY IMMEDIATE;

ALTER TABLE "now_hr_group_user" ADD FOREIGN KEY ("user_oid") REFERENCES "now_hr_user" ("oid") ON DELETE NO ACTION ON UPDATE NO ACTION DEFERRABLE INITIALLY IMMEDIATE;

ALTER TABLE "now_hr_user_meta" ADD FOREIGN KEY ("user_oid") REFERENCES "now_hr_user" ("oid") ON DELETE NO ACTION ON UPDATE NO ACTION DEFERRABLE INITIALLY IMMEDIATE;

ALTER TABLE "now_login_alk" ADD FOREIGN KEY ("user_oid") REFERENCES "now_login_user_info" ("oid") ON DELETE NO ACTION ON UPDATE NO ACTION DEFERRABLE INITIALLY IMMEDIATE;

ALTER TABLE "now_login_in_user" ADD FOREIGN KEY ("user_oid") REFERENCES "now_login_user_info" ("oid") ON DELETE NO ACTION ON UPDATE NO ACTION DEFERRABLE INITIALLY IMMEDIATE;

ALTER TABLE "now_login_history" ADD FOREIGN KEY ("user_oid") REFERENCES "now_login_user_info" ("oid") ON DELETE NO ACTION ON UPDATE NO ACTION DEFERRABLE INITIALLY IMMEDIATE;

ALTER TABLE "now_sync_run" ADD FOREIGN KEY ("connector_oid") REFERENCES "now_sync_connector" ("oid") ON DELETE CASCADE DEFERRABLE INITIALLY IMMEDIATE;

ALTER TABLE "now_sync_source_mapping" ADD FOREIGN KEY ("connector_oid") REFERENCES "now_sync_connector" ("oid") ON DELETE CASCADE DEFERRABLE INITIALLY IMMEDIATE;

ALTER TABLE "now_sync_source_mapping" ADD FOREIGN KEY ("last_seen_run_oid") REFERENCES "now_sync_run" ("oid") ON DELETE SET NULL DEFERRABLE INITIALLY IMMEDIATE;

ALTER TABLE "now_sync_source_mapping" ADD FOREIGN KEY ("last_sync_run_oid") REFERENCES "now_sync_run" ("oid") ON DELETE SET NULL DEFERRABLE INITIALLY IMMEDIATE;
