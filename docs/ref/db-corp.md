---
type: Reference
title: corp 저장 구조
description: 회사 도메인의 테이블과 JPA 엔티티 필드 매핑.
tags:
  - company
  - persistence
---

# corp 저장 구조

[색인](index.md) · [시작](../guide/README.md) · atlas.py가 생성함

`!`는 nullable=false, `#`는 @Id, 괄호는 명시한 길이다. 상속 필드는 직접 선언 뒤에 표시한다. 실제 제약과 정밀도는 원본과 DB에서 대조한다.

## now_corp_company

- [now-corp-persistence-jpa-entity-schema/CorpCompanyEntity](../../components/company/persistence-jpa/entity-schema/src/main/java/com/nowone/corp/persistence/jpa/entity/CorpCompanyEntity.java) · 스키마 public_schema · #oid!:String(50) comp_name!:String(100) comp_id!:String(50) group_oid!:String(50) user_count:Long comp_note:String(250) subscribe_time:Long unsubscribe_time:Long subscribe_yn:String(1) first_str:String(250) second_str:String(250) third_str:String(250) item_status:String(20) delete_user:String(50) delete_time:Long insert_user:String(50) insert_time:Long update_user:String(50) update_time:Long
  - 상속 [AbstractEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEntity.java) → [AbstractEditEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEditEntity.java)
- [now-corp-persistence-jpa-entity/CorpCompanyEntity](../../components/company/persistence-jpa/entity/src/main/java/com/nowone/corp/persistence/jpa/entity/CorpCompanyEntity.java) · 스키마 미지정 · #oid!:String(50) comp_name!:String(100) comp_id!:String(50) group_oid!:String(50) user_count:Long comp_note:String(250) subscribe_time:Long unsubscribe_time:Long subscribe_yn:String(1) first_str:String(250) second_str:String(250) third_str:String(250) item_status:String(20) delete_user:String(50) delete_time:Long insert_user:String(50) insert_time:Long update_user:String(50) update_time:Long
  - 상속 [AbstractEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEntity.java) → [AbstractEditEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEditEntity.java)

## now_corp_group

- [now-corp-persistence-jpa-entity-schema/CorpGroupEntity](../../components/company/persistence-jpa/entity-schema/src/main/java/com/nowone/corp/persistence/jpa/entity/CorpGroupEntity.java) · 스키마 미지정 · group_type!:String(50) group_id:String(50) group_name!:String(100) group_note:String(250) sort_order:Long first_str:String(250) second_str:String(250) third_str:String(250) #oid!:String(50) parent_oid:String(50) full_path:String(500) sort_order:Long node_depth:Integer item_status:String(20) delete_user:String(50) delete_time:Long insert_user:String(50) insert_time:Long update_user:String(50) update_time:Long
  - 상속 [AbstractTreeEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractTreeEntity.java) → [AbstractEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEntity.java) → [AbstractEditEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEditEntity.java)
  - `Index name = "idx_now_corp_group_parent_oid", columnList = "parent_oid"`
- [now-corp-persistence-jpa-entity/CorpGroupEntity](../../components/company/persistence-jpa/entity/src/main/java/com/nowone/corp/persistence/jpa/entity/CorpGroupEntity.java) · 스키마 미지정 · group_type!:String(50) group_id:String(50) group_name!:String(100) group_note:String(250) sort_order:Long first_str:String(250) second_str:String(250) third_str:String(250) #oid!:String(50) parent_oid:String(50) full_path:String(500) sort_order:Long node_depth:Integer item_status:String(20) delete_user:String(50) delete_time:Long insert_user:String(50) insert_time:Long update_user:String(50) update_time:Long
  - 상속 [AbstractTreeEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractTreeEntity.java) → [AbstractEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEntity.java) → [AbstractEditEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEditEntity.java)
  - `Index name = "idx_now_corp_group_parent_oid", columnList = "parent_oid"`

## now_corp_schema

- [now-corp-persistence-jpa-entity-schema/CorpSchemaEntity](../../components/company/persistence-jpa/entity-schema/src/main/java/com/nowone/corp/persistence/jpa/entity/CorpSchemaEntity.java) · 스키마 public_schema · #oid!:String(50) comp_oid!:String(50) schema_id:String(200) schema_title!:String(200) sort_order:Long item_status:String(20) delete_user:String(50) delete_time:Long insert_user:String(50) insert_time:Long update_user:String(50) update_time:Long
  - 상속 [AbstractEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEntity.java) → [AbstractEditEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEditEntity.java)
- [now-corp-persistence-jpa-entity/CorpSchemaEntity](../../components/company/persistence-jpa/entity/src/main/java/com/nowone/corp/persistence/jpa/entity/CorpSchemaEntity.java) · 스키마 미지정 · #oid!:String(50) comp_oid!:String(50) schema_id:String(200) schema_title!:String(200) sort_order:Long item_status:String(20) delete_user:String(50) delete_time:Long insert_user:String(50) insert_time:Long update_user:String(50) update_time:Long
  - 상속 [AbstractEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEntity.java) → [AbstractEditEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEditEntity.java)
