---
type: Reference
title: am 저장 구조
description: 권한 도메인의 테이블과 JPA 엔티티 필드 매핑.
tags:
  - authorization
  - persistence
---

# am 저장 구조

[색인](index.md) · [시작](../guide/README.md) · atlas.py가 생성함

`!`는 nullable=false, `#`는 @Id, 괄호는 명시한 길이다. 상속 필드는 직접 선언 뒤에 표시한다. 실제 제약과 정밀도는 원본과 DB에서 대조한다.

## now_am_entity_hash

- [now-am-persistence-jpa/AmEntityHashEntity](../../components/authorization/persistence-jpa/src/main/java/com/nowone/am/persistence/jpa/entity/AmEntityHashEntity.java) · 스키마 미지정 · #oid!:String(50) entity_type!:String(30) entity_title!:String(250) perm_hash_oid:String(50) insert_user:String(50) insert_time:Long update_user:String(50) update_time:Long
  - 상속 [AbstractEditEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEditEntity.java)

## now_am_perm

- [now-am-persistence-jpa/AmPermEntity](../../components/authorization/persistence-jpa/src/main/java/com/nowone/am/persistence/jpa/entity/AmPermEntity.java) · 스키마 미지정 · #oid!:String(50) group_oid:String(50) client_oid!:String(50) res_type!:String(20) perm_action!:String(20) perm_scope!:String(20) perm_name!:String(100) perm_code!:String(100) perm_note:String(250) ext_id:String(50) first_str:String(250) second_str:String(250) third_str:String(250) item_status:String(20) delete_user:String(50) delete_time:Long insert_user:String(50) insert_time:Long update_user:String(50) update_time:Long
  - 상속 [AbstractEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEntity.java) → [AbstractEditEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEditEntity.java)

## now_am_perm_hash

- [now-am-persistence-jpa/AmPermHashEntity](../../components/authorization/persistence-jpa/src/main/java/com/nowone/am/persistence/jpa/entity/AmPermHashEntity.java) · 스키마 미지정 · #oid!:String(50) hash_code!:String(50) hash_name!:String(100) insert_user:String(50) insert_time:Long update_user:String(50) update_time:Long
  - 상속 [AbstractEditEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEditEntity.java)

## now_am_perm_hash_list

- [now-am-persistence-jpa/AmPermHashListEntity](../../components/authorization/persistence-jpa/src/main/java/com/nowone/am/persistence/jpa/entity/AmPermHashListEntity.java) · 스키마 미지정 · #oid!:String(50) hash_oid!:String(50) perm_oid!:String(50) insert_user:String(50) insert_time:Long
  - 상속 [AbstractInsertEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractInsertEntity.java)
  - `JoinColumn name = "perm_oid", referencedColumnName = "oid", insertable = false, updatable = false`

## now_am_perm_subject

- [now-am-persistence-jpa/AmPermSubjectEntity](../../components/authorization/persistence-jpa/src/main/java/com/nowone/am/persistence/jpa/entity/AmPermSubjectEntity.java) · 스키마 미지정 · #oid!:String(50) perm_oid!:String(50) subject_type!:String(20) effect_type!:String(10) subject_oid!:String(50) subject_name!:String(100) cascade_yn:String(1) cond_count:Integer start_time:Long end_time:Long insert_user:String(50) insert_time:Long update_user:String(50) update_time:Long
  - 상속 [AbstractEditEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEditEntity.java)

## now_am_perm_subject_cond

- [now-am-persistence-jpa/AmPermSubjectCondEntity](../../components/authorization/persistence-jpa/src/main/java/com/nowone/am/persistence/jpa/entity/AmPermSubjectCondEntity.java) · 스키마 미지정 · #oid!:String(50) perm_subject_oid!:String(50) cond_type!:String(20) cond_oid!:String(50) cond_name!:String(100) insert_user:String(50) insert_time:Long
  - 상속 [AbstractInsertEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractInsertEntity.java)

## now_am_resource

- [now-am-persistence-jpa/AmResourceEntity](../../components/authorization/persistence-jpa/src/main/java/com/nowone/am/persistence/jpa/entity/AmResourceEntity.java) · 스키마 미지정 · client_oid!:String(50) res_type!:String(20) res_id!:String(50) owner_user_oid:String(50) owner_group_oid:String(50) perm_hash_oid:String(50) res_name:String(100) res_url:String(250) res_icon:String(50) res_i18n:String(50) #oid!:String(50) parent_oid:String(50) full_path:String(500) sort_order:Long node_depth:Integer item_status:String(20) delete_user:String(50) delete_time:Long insert_user:String(50) insert_time:Long update_user:String(50) update_time:Long
  - 상속 [AbstractTreeEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractTreeEntity.java) → [AbstractEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEntity.java) → [AbstractEditEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEditEntity.java)

## now_am_role

- [now-am-persistence-jpa/AmRoleEntity](../../components/authorization/persistence-jpa/src/main/java/com/nowone/am/persistence/jpa/entity/AmRoleEntity.java) · 스키마 미지정 · #oid!:String(50) group_oid:String(50) role_id!:String(50) role_name!:String(100) role_cate!:String(20) delegate_yn:String(1) role_note:String(250) security_level:Integer item_status:String(20) delete_user:String(50) delete_time:Long insert_user:String(50) insert_time:Long update_user:String(50) update_time:Long
  - 상속 [AbstractEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEntity.java) → [AbstractEditEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEditEntity.java)

## now_am_role_perm

- [now-am-persistence-jpa/AmRolePermEntity](../../components/authorization/persistence-jpa/src/main/java/com/nowone/am/persistence/jpa/entity/AmRolePermEntity.java) · 스키마 미지정 · #oid!:String(50) role_oid!:String(50) perm_oid!:String(50) insert_user:String(50) insert_time:Long update_user:String(50) update_time:Long
  - 상속 [AbstractEditEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEditEntity.java)
  - `JoinColumn name = "role_oid", referencedColumnName = "oid", insertable = false, updatable = false`
  - `JoinColumn name = "perm_oid", referencedColumnName = "oid", insertable = false, updatable = false`

## now_am_role_subject

- [now-am-persistence-jpa/AmRoleSubjectEntity](../../components/authorization/persistence-jpa/src/main/java/com/nowone/am/persistence/jpa/entity/AmRoleSubjectEntity.java) · 스키마 미지정 · #oid!:String(50) role_oid!:String(50) subject_type!:String(20) subject_oid!:String(50) subject_name!:String(50) start_time:Long end_time:Long insert_user:String(50) insert_time:Long update_user:String(50) update_time:Long
  - 상속 [AbstractEditEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEditEntity.java)
  - `UniqueConstraint name = "uk_now_am_role_subject", columnNames = {"role_oid", "subject_type", "subject_oid"}`
  - `JoinColumn name = "role_oid", referencedColumnName = "oid", insertable = false, updatable = false`
