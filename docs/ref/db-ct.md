---
type: Reference
title: ct 저장 구조
description: 클라이언트 도메인의 테이블과 JPA 엔티티 필드 매핑.
tags:
  - client
  - persistence
---

# ct 저장 구조

[색인](index.md) · [시작](../guide/README.md) · atlas.py가 생성함

`!`는 nullable=false, `#`는 @Id, 괄호는 명시한 길이다. 상속 필드는 직접 선언 뒤에 표시한다. 실제 제약과 정밀도는 원본과 DB에서 대조한다.

## now_ct_client

- [now-ct-persistence-jpa-entity-schema/CtClientEntity](../../components/client/persistence-jpa/entity-schema/src/main/java/com/nowone/ct/persistence/jpa/entity/CtClientEntity.java) · 스키마 public_schema · #oid!:String(50) comp_oid!:String(50) group_oid!:String(50) client_id!:String(250) client_secret!:String(250) client_name!:String(250) client_app:String(250) client_type:String(250) grant_types:String(250) check_uri_yn!:String(1) check_ip_yn!:String(1) check_user_yn!:String(1) two_factor_yn!:String(1) client_valid_time:Long max_login_count:Integer next_age:Integer max_age:Integer start_time:Long end_time:Long sort_order:Long eam_yn:String(1) http_link:String(250) custom_type:String(100) first_str:String(250) second_str:String(250) third_str:String(100) fourth_str:String(100) fifth_str:String(50) sixth_str:String(50) item_status:String(20) delete_user:String(50) delete_time:Long insert_user:String(50) insert_time:Long update_user:String(50) update_time:Long
  - 상속 [AbstractEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEntity.java) → [AbstractEditEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEditEntity.java)
- [now-ct-persistence-jpa-entity/CtClientEntity](../../components/client/persistence-jpa/entity/src/main/java/com/nowone/ct/persistence/jpa/entity/CtClientEntity.java) · 스키마 미지정 · #oid!:String(50) comp_oid!:String(50) group_oid!:String(50) client_id!:String(250) client_secret!:String(250) client_name!:String(250) client_app:String(250) client_type:String(250) grant_types:String(250) check_uri_yn!:String(1) check_ip_yn!:String(1) check_user_yn!:String(1) two_factor_yn!:String(1) client_valid_time:Long max_login_count:Integer next_age:Integer max_age:Integer start_time:Long end_time:Long sort_order:Long eam_yn:String(1) http_link:String(250) custom_type:String(100) first_str:String(250) second_str:String(250) third_str:String(100) fourth_str:String(100) fifth_str:String(50) sixth_str:String(50) item_status:String(20) delete_user:String(50) delete_time:Long insert_user:String(50) insert_time:Long update_user:String(50) update_time:Long
  - 상속 [AbstractEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEntity.java) → [AbstractEditEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEditEntity.java)

## now_ct_client_uri

- [now-ct-persistence-jpa-entity-schema/CtClientUriEntity](../../components/client/persistence-jpa/entity-schema/src/main/java/com/nowone/ct/persistence/jpa/entity/CtClientUriEntity.java) · 스키마 public_schema · #oid!:String(50) comp_oid!:String(50) client_oid!:String(50) uri_type!:String(50) client_uri!:String(4000) item_status:String(20) delete_user:String(50) delete_time:Long insert_user:String(50) insert_time:Long update_user:String(50) update_time:Long
  - 상속 [AbstractEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEntity.java) → [AbstractEditEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEditEntity.java)
- [now-ct-persistence-jpa-entity/CtClientUriEntity](../../components/client/persistence-jpa/entity/src/main/java/com/nowone/ct/persistence/jpa/entity/CtClientUriEntity.java) · 스키마 미지정 · #oid!:String(50) comp_oid!:String(50) client_oid!:String(50) uri_type!:String(50) client_uri!:String(4000) item_status:String(20) delete_user:String(50) delete_time:Long insert_user:String(50) insert_time:Long update_user:String(50) update_time:Long
  - 상속 [AbstractEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEntity.java) → [AbstractEditEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEditEntity.java)

## now_ct_client_user

- [now-ct-persistence-jpa-entity-schema/CtClientUserEntity](../../components/client/persistence-jpa/entity-schema/src/main/java/com/nowone/ct/persistence/jpa/entity/CtClientUserEntity.java) · 스키마 public_schema · #oid!:String(50) comp_oid!:String(50) client_oid!:String(50) user_oid!:String(50) item_status:String(20) delete_user:String(50) delete_time:Long insert_user:String(50) insert_time:Long update_user:String(50) update_time:Long
  - 상속 [AbstractEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEntity.java) → [AbstractEditEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEditEntity.java)
- [now-ct-persistence-jpa-entity/CtClientUserEntity](../../components/client/persistence-jpa/entity/src/main/java/com/nowone/ct/persistence/jpa/entity/CtClientUserEntity.java) · 스키마 미지정 · #oid!:String(50) comp_oid!:String(50) client_oid!:String(50) user_oid!:String(50) item_status:String(20) delete_user:String(50) delete_time:Long insert_user:String(50) insert_time:Long update_user:String(50) update_time:Long
  - 상속 [AbstractEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEntity.java) → [AbstractEditEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEditEntity.java)
