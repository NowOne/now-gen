---
type: Reference
title: share 저장 구조
description: 공통 참조 도메인의 테이블과 JPA 엔티티 필드 매핑.
tags:
  - reference-data
  - persistence
---

# share 저장 구조

[색인](index.md) · [시작](../guide/README.md) · atlas.py가 생성함

`!`는 nullable=false, `#`는 @Id, 괄호는 명시한 길이다. 상속 필드는 직접 선언 뒤에 표시한다. 실제 제약과 정밀도는 원본과 DB에서 대조한다.

## now_share_auth_code

- [now-share-persistence-jpa/ShareAuthCodeEntity](../../components/reference/persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/entity/ShareAuthCodeEntity.java) · 스키마 미지정 · #oid!:String(50) user_oid:String(50) user_id!:String(100) client_oid:String(50) client_id:String(250) sid:String(100) query_string:String(2000) custom_info:String(4000) expired:String(1) max_expired_time:Long expired_time:Long item_status:String(20) delete_user:String(50) delete_time:Long insert_user:String(50) insert_time:Long update_user:String(50) update_time:Long
  - 상속 [AbstractEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEntity.java) → [AbstractEditEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEditEntity.java)

## now_share_code

- [now-share-persistence-jpa/ShareCodeEntity](../../components/reference/persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/entity/ShareCodeEntity.java) · 스키마 미지정 · #oid!:String(50) code_type!:String(20) code!:String(200) code_name!:String(200) code_note:String(2000) sort_order:Long item_status:String(20) delete_user:String(50) delete_time:Long insert_user:String(50) insert_time:Long update_user:String(50) update_time:Long
  - 상속 [AbstractEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEntity.java) → [AbstractEditEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEditEntity.java)

## now_share_config

- [now-share-persistence-jpa/ShareConfigEntity](../../components/reference/persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/entity/ShareConfigEntity.java) · 스키마 미지정 · #oid!:String(50) config_id!:String(50) group_oid!:String(50) config_title!:String(250) config_value!:String(4000) config_info:String(1000) item_status:String(20) delete_user:String(50) delete_time:Long insert_user:String(50) insert_time:Long update_user:String(50) update_time:Long
  - 상속 [AbstractEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEntity.java) → [AbstractEditEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEditEntity.java)

## now_share_db_cache

- [now-share-persistence-jpa/ShareDbCacheEntity](../../components/reference/persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/entity/ShareDbCacheEntity.java) · 스키마 미지정 · #cache_id!:byte[](16) key_hash!:Long cache_key!:byte[](512) cache_group!:String(50) cache_value!:byte[] byte_size!:Long insert_time!:Long expires_at:Long
  - 상속 [AbstractSolidCacheEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractSolidCacheEntity.java)
  - `Index name = "idx_share_db_cache_expires", columnList = "expires_at"`
  - `Index name = "idx_share_db_cache_key_hash", columnList = "key_hash"`
  - `UniqueConstraint name = "uk_share_db_cache_key", columnNames = {"cache_key"}`

## now_share_group

- [now-share-persistence-jpa/ShareGroupEntity](../../components/reference/persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/entity/ShareGroupEntity.java) · 스키마 미지정 · deletion_id:String(36) prior_status:String(20) group_type!:String(50) group_name!:String(100) group_id:String(50) group_note:String(250) sort_order:Long first_str:String(250) second_str:String(250) third_str:String(250) #oid!:String(50) parent_oid:String(50) full_path:String(500) sort_order:Long node_depth:Integer item_status:String(20) delete_user:String(50) delete_time:Long insert_user:String(50) insert_time:Long update_user:String(50) update_time:Long
  - 상속 [AbstractTreeEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractTreeEntity.java) → [AbstractEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEntity.java) → [AbstractEditEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEditEntity.java)
  - `Index name = "idx_now_share_group_parent_oid", columnList = "parent_oid"`

## now_share_history

- [now-share-persistence-jpa/ShareHistoryEntity](../../components/reference/persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/entity/ShareHistoryEntity.java) · 스키마 미지정 · #oid!:String(50) session_id!:String(100) request_id!:String(100) request_seq:Integer client_oid:String(50) event_time:Long actor_user_oid:String(50) actor_client_ip:String(50) actor_user_agent:String(250) action_type!:String(50) target_type!:String(50) target_oid:String(50) target_key1:String(250) target_key2:String(250) target_version:Integer hist_summary:String(500) hist_reason:String(500) hist_before:String hist_after:String hist_system:String(20) hist_checksum!:String(100) rollback_oid:String(50) first_str:String(250) second_str:String(250) third_str:String(250) insert_user:String(100) insert_time:Long

## now_share_ip_filter

- [now-share-persistence-jpa/ShareIpFilterEntity](../../components/reference/persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/entity/ShareIpFilterEntity.java) · 스키마 미지정 · #oid!:String(50) entity_oid:String(50) entity_type!:String(20) ip_title!:String(250) ip_value!:String(100) ip_type!:String(20) access_type!:String(20) item_status:String(20) delete_user:String(50) delete_time:Long insert_user:String(50) insert_time:Long update_user:String(50) update_time:Long
  - 상속 [AbstractEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEntity.java) → [AbstractEditEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEditEntity.java)

## now_share_message

- [now-share-persistence-jpa/ShareMessageEntity](../../components/reference/persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/entity/ShareMessageEntity.java) · 스키마 미지정 · #comp_oid!:String(50) #language_code!:String(8) #message_key!:String(100) message_text!:String(500) version_no!:long

## now_share_server_key

- [now-share-persistence-jpa/ShareServerKeyEntity](../../components/reference/persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/entity/ShareServerKeyEntity.java) · 스키마 미지정 · #oid!:String(50) key_type!:String(20) public_key!:String(2000) private_key!:String(4000) key_version:Integer expired:String(1) expired_time:Long item_status:String(20) delete_user:String(50) delete_time:Long insert_user:String(50) insert_time:Long update_user:String(50) update_time:Long
  - 상속 [AbstractEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEntity.java) → [AbstractEditEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEditEntity.java)

## now_share_solid_cache

- [now-share-persistence-jpa/ShareSolidCacheEntity](../../components/reference/persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/entity/ShareSolidCacheEntity.java) · 스키마 미지정 · #cache_id!:byte[](16) key_hash!:Long cache_key!:byte[](512) cache_group!:String(50) cache_value!:byte[] byte_size!:Long insert_time!:Long expires_at:Long
  - 상속 [AbstractSolidCacheEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractSolidCacheEntity.java)
  - `Index name = "idx_share_solid_cache_expires", columnList = "expires_at"`
  - `Index name = "idx_share_solid_cache_key_hash", columnList = "key_hash"`
  - `UniqueConstraint name = "uk_share_solid_cache_key", columnNames = {"cache_key"}`
