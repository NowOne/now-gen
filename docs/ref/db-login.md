---
type: Reference
title: login 저장 구조
description: 인증 도메인의 테이블과 JPA 엔티티 필드 매핑.
tags:
  - identity
  - persistence
---

# login 저장 구조

[색인](index.md) · [시작](../guide/README.md) · atlas.py가 생성함

`!`는 nullable=false, `#`는 @Id, 괄호는 명시한 길이다. 상속 필드는 직접 선언 뒤에 표시한다. 실제 제약과 정밀도는 원본과 DB에서 대조한다.

## now_login_alk

- [now-login-persistence-jpa-entity-schema/LoginAlkEntity](../../components/identity/persistence-jpa/entity-schema/src/main/java/com/nowone/login/persistence/jpa/entity/LoginAlkEntity.java) · 스키마 미지정 · #oid!:String(50) comp_oid!:String(50) alk_type!:String(20) alk_site!:String(20) alk_id!:String(250) user_oid!:String(50) user_id:String(50) alk_note:String(250) first_str:String(250) second_str:String(250) third_str:String(250) fourth_str:String(250) fifth_str:String(250) custom_info:String(2000) item_status:String(20) delete_user:String(50) delete_time:Long insert_user:String(50) insert_time:Long update_user:String(50) update_time:Long
  - 상속 [AbstractEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEntity.java) → [AbstractEditEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEditEntity.java)
  - `UniqueConstraint name = "uk_now_login_alk_type_site_id", columnNames = {"alk_type", "alk_site", "alk_id"}`
- [now-login-persistence-jpa-entity/LoginAlkEntity](../../components/identity/persistence-jpa/entity/src/main/java/com/nowone/login/persistence/jpa/entity/LoginAlkEntity.java) · 스키마 미지정 · #oid!:String(50) comp_oid!:String(50) alk_type!:String(20) alk_site!:String(20) alk_id!:String(250) user_oid!:String(50) user_id:String(50) alk_note:String(250) first_str:String(250) second_str:String(250) third_str:String(250) fourth_str:String(250) fifth_str:String(250) custom_info:String(2000) item_status:String(20) delete_user:String(50) delete_time:Long insert_user:String(50) insert_time:Long update_user:String(50) update_time:Long
  - 상속 [AbstractEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEntity.java) → [AbstractEditEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEditEntity.java)
  - `UniqueConstraint name = "uk_now_login_alk_type_site_id", columnNames = {"alk_type", "alk_site", "alk_id"}`

## now_login_config

- [now-login-persistence-jpa-entity-schema/LoginConfigEntity](../../components/identity/persistence-jpa/entity-schema/src/main/java/com/nowone/login/persistence/jpa/entity/LoginConfigEntity.java) · 스키마 public_schema · #oid!:String(50) config_id!:String(50) config_group!:String(50) config_title!:String(250) config_value!:String(4000) item_status:String(20) delete_user:String(50) delete_time:Long insert_user:String(50) insert_time:Long update_user:String(50) update_time:Long
  - 상속 [AbstractEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEntity.java) → [AbstractEditEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEditEntity.java)
- [now-login-persistence-jpa-entity/LoginConfigEntity](../../components/identity/persistence-jpa/entity/src/main/java/com/nowone/login/persistence/jpa/entity/LoginConfigEntity.java) · 스키마 미지정 · #oid!:String(50) config_id!:String(50) config_group!:String(50) config_title!:String(250) config_value!:String(4000) item_status:String(20) delete_user:String(50) delete_time:Long insert_user:String(50) insert_time:Long update_user:String(50) update_time:Long
  - 상속 [AbstractEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEntity.java) → [AbstractEditEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEditEntity.java)

## now_login_history

- [now-login-persistence-jpa-entity-schema/LoginHistoryEntity](../../components/identity/persistence-jpa/entity-schema/src/main/java/com/nowone/login/persistence/jpa/entity/LoginHistoryEntity.java) · 스키마 public_schema · #oid!:String(50) comp_oid!:String(50) user_oid:String(50) user_id!:String(100) user_name:String(250) client_oid:String(50) client_id:String(250) login_ip!:String(50) session_id:String(250) success_yn:String(1) user_type!:String(50) auth_type!:String(50) message:String(2000) first_str:String(250) second_str:String(250) custom_info:String(2000) item_status:String(20) delete_user:String(50) delete_time:Long insert_user:String(50) insert_time:Long update_user:String(50) update_time:Long
  - 상속 [AbstractEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEntity.java) → [AbstractEditEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEditEntity.java)
- [now-login-persistence-jpa-entity/LoginHistoryEntity](../../components/identity/persistence-jpa/entity/src/main/java/com/nowone/login/persistence/jpa/entity/LoginHistoryEntity.java) · 스키마 미지정 · #oid!:String(50) comp_oid!:String(50) user_oid:String(50) user_id!:String(100) user_name:String(250) client_oid:String(50) client_id:String(250) login_ip!:String(50) session_id:String(250) success_yn:String(1) user_type!:String(50) auth_type!:String(50) message:String(2000) first_str:String(250) second_str:String(250) custom_info:String(2000) item_status:String(20) delete_user:String(50) delete_time:Long insert_user:String(50) insert_time:Long update_user:String(50) update_time:Long
  - 상속 [AbstractEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEntity.java) → [AbstractEditEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEditEntity.java)

## now_login_in_user

- [now-login-persistence-jpa-entity-schema/LoginInUserEntity](../../components/identity/persistence-jpa/entity-schema/src/main/java/com/nowone/login/persistence/jpa/entity/LoginInUserEntity.java) · 스키마 public_schema · #oid!:String(50) comp_oid!:String(50) user_oid!:String(50) client_oid!:String(50) login_ip:String(60) auth_method:String(20) login_device:String(20) once_id:String(100) session_id:String(100) device_id:String(100) bws_enc_value:String(250) login_param:String(1000) expired_yn:String(1) expired_time:Long expired_cause:String(250) start_time:Long next_age:Integer next_expired_time:Long max_expired_time:Long last_conn_time:Long first_str:String(250) second_str:String(250) third_str:String(250) fourth_str:String(250) fifth_str:String(250) custom_info:String(2000) item_status:String(20) delete_user:String(50) delete_time:Long insert_user:String(50) insert_time:Long update_user:String(50) update_time:Long
  - 상속 [AbstractEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEntity.java) → [AbstractEditEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEditEntity.java)
- [now-login-persistence-jpa-entity/LoginInUserEntity](../../components/identity/persistence-jpa/entity/src/main/java/com/nowone/login/persistence/jpa/entity/LoginInUserEntity.java) · 스키마 미지정 · #oid!:String(50) comp_oid!:String(50) user_oid!:String(50) client_oid!:String(50) login_ip:String(60) auth_method:String(20) login_device:String(20) once_id:String(100) session_id:String(100) device_id:String(100) bws_enc_value:String(250) login_param:String(1000) expired_yn:String(1) expired_time:Long expired_cause:String(250) start_time:Long next_age:Integer next_expired_time:Long max_expired_time:Long last_conn_time:Long first_str:String(250) second_str:String(250) third_str:String(250) fourth_str:String(250) fifth_str:String(250) custom_info:String(2000) item_status:String(20) delete_user:String(50) delete_time:Long insert_user:String(50) insert_time:Long update_user:String(50) update_time:Long
  - 상속 [AbstractEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEntity.java) → [AbstractEditEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEditEntity.java)

## now_login_user_info

- [now-login-persistence-jpa-entity-schema/LoginUserInfoEntity](../../components/identity/persistence-jpa/entity-schema/src/main/java/com/nowone/login/persistence/jpa/entity/LoginUserInfoEntity.java) · 스키마 public_schema · #oid!:String(50) comp_oid!:String(50) user_id!:String(50) pass_word!:String(250) password_salt:String(100) login_status!:String(20) login_enc_value:String(250) two_factor_yn!:String(1) locked_yn!:String(1) hr_access_yn:String(1) hr_linked_yn:String(1) locked_time:Long pass_fail_count:Integer pass_fail_time:Long pass_changed_time:Long last_login_time:Long pre_login_time:Long logged_count:Integer login_start_time:Long login_end_time:Long item_status:String(20) delete_user:String(50) delete_time:Long insert_user:String(50) insert_time:Long update_user:String(50) update_time:Long
  - 상속 [AbstractEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEntity.java) → [AbstractEditEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEditEntity.java)
  - `UniqueConstraint name = "uk_login_user_user_id", columnNames = "user_id"`
- [now-login-persistence-jpa-entity/LoginUserInfoEntity](../../components/identity/persistence-jpa/entity/src/main/java/com/nowone/login/persistence/jpa/entity/LoginUserInfoEntity.java) · 스키마 미지정 · #oid!:String(50) comp_oid!:String(50) user_id!:String(50) pass_word!:String(250) password_salt:String(100) login_status!:String(20) login_enc_value:String(250) two_factor_yn!:String(1) locked_yn!:String(1) hr_access_yn:String(1) hr_linked_yn:String(1) locked_time:Long pass_fail_count:Integer pass_fail_time:Long pass_changed_time:Long last_login_time:Long pre_login_time:Long logged_count:Integer login_start_time:Long login_end_time:Long item_status:String(20) delete_user:String(50) delete_time:Long insert_user:String(50) insert_time:Long update_user:String(50) update_time:Long
  - 상속 [AbstractEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEntity.java) → [AbstractEditEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEditEntity.java)
  - `UniqueConstraint name = "uk_login_user_user_id", columnNames = "user_id"`
