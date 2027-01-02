---
type: Reference
title: hr 저장 구조
description: 조직 도메인의 테이블과 JPA 엔티티 필드 매핑.
tags:
  - organization
  - persistence
---

# hr 저장 구조

[색인](index.md) · [시작](../guide/README.md) · atlas.py가 생성함

`!`는 nullable=false, `#`는 @Id, 괄호는 명시한 길이다. 상속 필드는 직접 선언 뒤에 표시한다. 실제 제약과 정밀도는 원본과 DB에서 대조한다.

## now_hr_field_change

- [now-hr-approval/HrFieldChangeEntity](../../components/organization/approval/src/main/java/com/nowone/hr/approval/HrFieldChangeEntity.java) · 스키마 미지정 · #—:—(50) field_key!:—(30) base_version!:— base_type!:—(12) next_type!:—(12) row_count!:— applied_version:—
  - `UniqueConstraint columnNames = {"field_key", "applied_version"}`

## now_hr_group

- [now-hr-persistence-jpa/HrGroupEntity](../../components/organization/persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/entity/HrGroupEntity.java) · 스키마 미지정 · group_type!:String(20) group_id!:String(50) group_name!:String(100) owner_oid:String(50) group_note:String(250) sync_yn:String(1) sync_source:String(20) first_str:String(250) second_str:String(250) third_str:String(250) #oid!:String(50) parent_oid:String(50) full_path:String(500) sort_order:Long node_depth:Integer item_status:String(20) delete_user:String(50) delete_time:Long insert_user:String(50) insert_time:Long update_user:String(50) update_time:Long
  - 상속 [AbstractTreeEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractTreeEntity.java) → [AbstractEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEntity.java) → [AbstractEditEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEditEntity.java)
  - `Index name = "idx_now_hr_group_parent_oid", columnList = "parent_oid"`

## now_hr_group_meta

- [now-hr-persistence-jpa/HrGroupMetaEntity](../../components/organization/persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/entity/HrGroupMetaEntity.java) · 스키마 미지정 · #oid!:String(50) group_oid!:String(50) meta_type!:String(20) meta_value!:String(4000) type_oid:String(50) meta_name!:String(250) item_status:String(20) delete_user:String(50) delete_time:Long insert_user:String(50) insert_time:Long update_user:String(50) update_time:Long
  - 상속 [AbstractEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEntity.java) → [AbstractEditEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEditEntity.java)

## now_hr_group_user

- [now-hr-persistence-jpa/HrGroupUserEntity](../../components/organization/persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/entity/HrGroupUserEntity.java) · 스키마 미지정 · #oid!:String(50) group_oid!:String(50) user_oid!:String(50) job_oid:String(50) org_yn:String(1) sort_order:Long other_note:String(250) join_time:Long start_time:Long end_time:Long sync_yn:String(1) sync_source:String(20) first_str:String(250) second_str:String(250) third_str:String(250) item_status:String(20) delete_user:String(50) delete_time:Long insert_user:String(50) insert_time:Long update_user:String(50) update_time:Long
  - 상속 [AbstractEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEntity.java) → [AbstractEditEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEditEntity.java)
  - `Index name = "idx_now_hr_group_user_period", columnList = "user_oid, group_oid, org_yn, item_status, start_time, end_time"`
  - `JoinColumn name = "group_oid", referencedColumnName = "oid", insertable = false, updatable = false`
  - `JoinColumn name = "user_oid", referencedColumnName = "oid", insertable = false, updatable = false`

## now_hr_profile_change

- [now-hr-approval/HrProfileChangeEntity](../../components/organization/approval/src/main/java/com/nowone/hr/approval/HrProfileChangeEntity.java) · 스키마 미지정 · #oid!:String(50) user_oid!:String(50) user_id!:String(200) base_time!:long field_name!:String(80) applied_at:Long proposed_value!:String(200)
  - `Index columnList = "user_oid,field_name"`

## now_hr_user

- [now-hr-persistence-jpa/HrUserEntity](../../components/organization/persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/entity/HrUserEntity.java) · 스키마 미지정 · #oid!:String(50) user_id!:String(50) user_status!:String(20) user_division!:String(20) dept_oid:String(50) user_name!:String(200) family_name:String(30) given_name:String(30) middle_name:String(30) user_alias:String(200) user_email:String(200) user_email_enc:String(500) user_email_hash:String(65) email_vf_yn!:String(1) hand_phone:String(20) hand_phone_enc:String(100) hand_phone_hash:String(65) phone_vf_yn!:String(1) user_gender:String(1) birth_day:String(30) personal_email:String(200) personal_email_enc:String(500) personal_email_hash:String(65) home_phone:String(20) home_phone_enc:String(100) home_phone_hash:String(65) position_oid:String(50) grade_oid:String(50) duty_oid:String(50) user_picture:String(250) user_locale:String(10) user_note:String(250) sync_yn:String(1) sync_source:String(20) del_user_id:String(50) first_str:String(250) second_str:String(250) third_str:String(250) item_status:String(20) delete_user:String(50) delete_time:Long insert_user:String(50) insert_time:Long update_user:String(50) update_time:Long
  - 상속 [AbstractEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEntity.java) → [AbstractEditEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEditEntity.java)

## now_hr_user_meta

- [now-hr-persistence-jpa/HrUserMetaEntity](../../components/organization/persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/entity/HrUserMetaEntity.java) · 스키마 미지정 · #oid!:String(50) user_oid!:String(50) meta_type!:String(50) meta_value!:String(4000) meta_name!:String(250) item_status:String(20) delete_user:String(50) delete_time:Long insert_user:String(50) insert_time:Long update_user:String(50) update_time:Long
  - 상속 [AbstractEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEntity.java) → [AbstractEditEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEditEntity.java)
  - `JoinColumn name = "user_oid", referencedColumnName = "oid", insertable = false, updatable = false`
