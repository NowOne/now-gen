---
type: Reference
title: flm 저장 구조
description: 파일 도메인의 테이블과 JPA 엔티티 필드 매핑.
tags:
  - file
  - persistence
---

# flm 저장 구조

[색인](index.md) · [시작](../guide/README.md) · atlas.py가 생성함

`!`는 nullable=false, `#`는 @Id, 괄호는 명시한 길이다. 상속 필드는 직접 선언 뒤에 표시한다. 실제 제약과 정밀도는 원본과 DB에서 대조한다.

## now_flm_attach

- [now-flm-persistence-jpa/FlmAttachEntity](../../components/file/persistence-jpa/src/main/java/com/nowone/flm/persistence/jpa/entity/FlmAttachEntity.java) · 스키마 미지정 · #oid!:String(50) biz_type!:String(20) biz_oid!:String(50) biz_title!:String(250) file_count:Integer file_size:Long item_status!:String(20) delete_user:String(50) delete_time:Long item_status:String(20) delete_user:String(50) delete_time:Long insert_user:String(50) insert_time:Long update_user:String(50) update_time:Long
  - 상속 [AbstractEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEntity.java) → [AbstractEditEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEditEntity.java)

## now_flm_file

- [now-flm-persistence-jpa/FlmFileEntity](../../components/file/persistence-jpa/src/main/java/com/nowone/flm/persistence/jpa/entity/FlmFileEntity.java) · 스키마 미지정 · #oid!:String(50) folder_oid!:String(50) file_name!:String(250) file_ext:String(10) file_type!:String(20) content_type:String(250) current_item_oid!:String(50) current_version_no:Integer file_size:Long thumbnail_path:String(1000) file_status!:String(20) lock_yn!:String(1) lock_user_oid:String(50) lock_time:Long file_desc:String(2000) tag_text:String(2000) down_count:Long item_status:String(20) delete_user:String(50) delete_time:Long insert_user:String(50) insert_time:Long update_user:String(50) update_time:Long
  - 상속 [AbstractEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEntity.java) → [AbstractEditEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEditEntity.java)
  - `JoinColumn name = "current_item_oid", referencedColumnName = "oid", insertable = false, updatable = false`

## now_flm_file_asset

- [now-flm-persistence-jpa/FlmFileAssetEntity](../../components/file/persistence-jpa/src/main/java/com/nowone/flm/persistence/jpa/entity/FlmFileAssetEntity.java) · 스키마 미지정 · #oid!:String(50) file_oid!:String(50) file_item_oid!:String(50) asset_type!:String(30) asset_option!:String(255) asset_status!:String(20) page_no:Integer storage_type!:String(20) storage_bucket:String(255) storage_key:String(1000) content_type:String(255) content_size:Long content_text:String image_width:Integer image_height:Integer lang_code:String(20) error_msg:String(2000) item_status:String(20) delete_user:String(50) delete_time:Long insert_user:String(50) insert_time:Long update_user:String(50) update_time:Long
  - 상속 [AbstractEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEntity.java) → [AbstractEditEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEditEntity.java)

## now_flm_file_folder

- [now-flm-persistence-jpa/FlmFileFolderEntity](../../components/file/persistence-jpa/src/main/java/com/nowone/flm/persistence/jpa/entity/FlmFileFolderEntity.java) · 스키마 미지정 · #oid!:String(50) folder_name!:String(250) folder_type!:String(50) owner_oid!:String(20) folder_note:String(500) #oid!:String(50) parent_oid:String(50) full_path:String(500) sort_order:Long node_depth:Integer item_status:String(20) delete_user:String(50) delete_time:Long insert_user:String(50) insert_time:Long update_user:String(50) update_time:Long
  - 상속 [AbstractTreeEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractTreeEntity.java) → [AbstractEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEntity.java) → [AbstractEditEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEditEntity.java)

## now_flm_file_item

- [now-flm-persistence-jpa/FlmFileItemEntity](../../components/file/persistence-jpa/src/main/java/com/nowone/flm/persistence/jpa/entity/FlmFileItemEntity.java) · 스키마 미지정 · #oid!:String(50) file_oid!:String(50) version_no!:Integer item_name!:String(500) item_ext:String(50) content_type:String(255) file_size:Long file_hash:String(64) thumbnail_path:String(1000) source_type!:String(20) source_id:String(500) source_version:String(500) source_uri:String(1000) source_modified_time:Long storage_type!:String(20) storage_bucket:String(255) storage_key!:String(1000) text_content:String upload_status!:String(20) scan_status!:String(20) parse_status!:String(20) image_width:Integer image_height:Integer video_duration:Long page_count:Integer item_status:String(20) delete_user:String(50) delete_time:Long insert_user:String(50) insert_time:Long update_user:String(50) update_time:Long
  - 상속 [AbstractEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEntity.java) → [AbstractEditEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEditEntity.java)
