---
type: Reference
title: cms 저장 구조
description: 콘텐츠 도메인의 테이블과 JPA 엔티티 필드 매핑.
tags:
  - content
  - persistence
---

# cms 저장 구조

[색인](index.md) · [시작](../guide/README.md) · atlas.py가 생성함

`!`는 nullable=false, `#`는 @Id, 괄호는 명시한 길이다. 상속 필드는 직접 선언 뒤에 표시한다. 실제 제약과 정밀도는 원본과 DB에서 대조한다.

## now_cms_approval

- [now-cms-approval/CmsApprovalEntity](../../components/content/approval/src/main/java/com/nowone/cms/approval/CmsApprovalEntity.java) · 스키마 미지정 · #request_oid:—(50) cnt_oid!:—(50) active_cnt_oid:—(50) rev_oid!:—(50) event_oid:—(50) scheduled_time:— submit_review_oid:—(50) decision_review_oid:—(50)
  - `Index columnList = "cnt_oid"`
  - `UniqueConstraint columnNames = "active_cnt_oid"`

## now_cms_board

- [now-cms-persistence-jpa/CmsBoardEntity](../../components/content/persistence-jpa/src/main/java/com/nowone/cms/persistence/jpa/entity/CmsBoardEntity.java) · 스키마 미지정 · board_type:String(30) dept_oid:String(50) write_yn:String(1) comment_yn:String(1) board_code:String(60) board_name!:String(250) board_slug:String(250) board_desc:String(1000) owner_user_oid:String(50) default_yn:String(1) #oid!:String(50) parent_oid:String(50) full_path:String(500) sort_order:Long node_depth:Integer item_status:String(20) delete_user:String(50) delete_time:Long insert_user:String(50) insert_time:Long update_user:String(50) update_time:Long
  - 상속 [AbstractTreeEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractTreeEntity.java) → [AbstractEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEntity.java) → [AbstractEditEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEditEntity.java)
  - `UniqueConstraint name = "uq_now_cms_board_type_slug", columnNames = {"board_type", "board_slug"}`
  - `Index name = "idx_now_cms_board_parent", columnList = "parent_oid"`
  - `Index name = "idx_now_cms_board_status", columnList = "item_status"`
  - `Index name = "idx_now_cms_board_default", columnList = "default_yn"`
  - `Index name = "idx_now_cms_board_owner", columnList = "owner_user_oid"`

## now_cms_cnt

- [now-cms-persistence-jpa/CmsContentEntity](../../components/content/persistence-jpa/src/main/java/com/nowone/cms/persistence/jpa/entity/CmsContentEntity.java) · 스키마 미지정 · #oid!:String(50) draft_rev_oid:String(50) live_rev_oid:String(50) cnt_type!:String(30) cnt_status!:String(20) cnt_title!:String(250) cnt_summary:String(1000) owner_user_oid!:String(50) item_status:String(20) delete_user:String(50) delete_time:Long insert_user:String(50) insert_time:Long update_user:String(50) update_time:Long
  - 상속 [AbstractEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEntity.java) → [AbstractEditEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEditEntity.java)
  - `Index name = "idx_now_cms_cnt_type_status_update_time", columnList = "cnt_type, cnt_status, update_time"`
  - `Index name = "idx_now_cms_cnt_status_update_time", columnList = "cnt_status, update_time"`
  - `Index name = "idx_now_cms_cnt_owner_update_time", columnList = "owner_user_oid, update_time"`
  - `Index name = "idx_now_cms_cnt_title", columnList = "cnt_title"`

## now_cms_cnt_board

- [now-cms-persistence-jpa/CmsContentBoardEntity](../../components/content/persistence-jpa/src/main/java/com/nowone/cms/persistence/jpa/entity/CmsContentBoardEntity.java) · 스키마 미지정 · #oid!:String(50) cnt_oid!:String(50) board_oid!:String(50) sort_order:Long primary_yn!:String(1) item_status:String(20) delete_user:String(50) delete_time:Long insert_user:String(50) insert_time:Long update_user:String(50) update_time:Long
  - 상속 [AbstractEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEntity.java) → [AbstractEditEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEditEntity.java)
  - `UniqueConstraint name = "uq_now_cms_cnt_board_cnt_board", columnNames = {"cnt_oid", "board_oid"}`
  - `Index name = "idx_now_cms_cnt_board_board_sort", columnList = "board_oid,sort_order"`
  - `Index name = "idx_now_cms_cnt_board_cnt_primary", columnList = "cnt_oid,primary_yn"`
  - `JoinColumn name = "cnt_oid", referencedColumnName = "oid", insertable = false, updatable = false`
  - `JoinColumn name = "board_oid", referencedColumnName = "oid", insertable = false, updatable = false`

## now_cms_cnt_media_ref

- [now-cms-persistence-jpa/CmsContentMediaRefEntity](../../components/content/persistence-jpa/src/main/java/com/nowone/cms/persistence/jpa/entity/CmsContentMediaRefEntity.java) · 스키마 미지정 · #oid!:String(50) cnt_oid!:String(50) rev_oid!:String(50) field_key!:String(100) media_oid!:String(50) sort_order:Long item_status:String(20) delete_user:String(50) delete_time:Long insert_user:String(50) insert_time:Long update_user:String(50) update_time:Long
  - 상속 [AbstractEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEntity.java) → [AbstractEditEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEditEntity.java)
  - `Index name = "idx_now_cms_cnt_media_ref_rev_sort", columnList = "cnt_oid,rev_oid,sort_order"`
  - `Index name = "idx_now_cms_cnt_media_ref_media", columnList = "media_oid"`
  - `Index name = "idx_now_cms_cnt_media_ref_field", columnList = "field_key"`

## now_cms_cnt_pub_evt

- [now-cms-persistence-jpa/CmsContentPubEventEntity](../../components/content/persistence-jpa/src/main/java/com/nowone/cms/persistence/jpa/entity/CmsContentPubEventEntity.java) · 스키마 미지정 · #oid!:String(50) cnt_oid!:String(50) rev_oid!:String(50) pub_status!:String(20) scheduled_time:Long published_time:Long published_user:String(50) error_code:String(100) error_message:String(500) failed_time:Long retry_count:Integer sched_key!:String(100) item_status:String(20) delete_user:String(50) delete_time:Long insert_user:String(50) insert_time:Long update_user:String(50) update_time:Long
  - 상속 [AbstractEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEntity.java) → [AbstractEditEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEditEntity.java)
  - `UniqueConstraint name = "uq_now_cms_cnt_pub_evt_cnt_oid_sched_key", columnNames = {"cnt_oid", "sched_key"}`
  - `Index name = "idx_now_cms_cnt_pub_evt_status_scheduled_time", columnList = "pub_status,scheduled_time"`
  - `Index name = "idx_now_cms_cnt_pub_evt_cnt_status_scheduled_time", columnList = "cnt_oid,pub_status,scheduled_time"`

## now_cms_cnt_rev

- [now-cms-persistence-jpa/CmsContentRevisionEntity](../../components/content/persistence-jpa/src/main/java/com/nowone/cms/persistence/jpa/entity/CmsContentRevisionEntity.java) · 스키마 미지정 · #oid!:String(50) cnt_oid!:String(50) version_no!:Integer cnt_title!:String(250) cnt_summary:String(1000) body_format!:String(20) cnt_body!:String meta_json:String seo_title:String(250) seo_description:String(500) canonical_url:String(1000) robots:String(120) og_image_media_oid:String(50) change_note:String(500) item_status:String(20) delete_user:String(50) delete_time:Long insert_user:String(50) insert_time:Long update_user:String(50) update_time:Long
  - 상속 [AbstractEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEntity.java) → [AbstractEditEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEditEntity.java)
  - `UniqueConstraint name = "uq_now_cms_cnt_rev_cnt_oid_version_no", columnNames = {"cnt_oid", "version_no"}`
  - `Index name = "idx_now_cms_cnt_rev_cnt_insert_time", columnList = "cnt_oid, insert_time"`

## now_cms_cnt_taxon

- [now-cms-persistence-jpa/CmsContentTaxonEntity](../../components/content/persistence-jpa/src/main/java/com/nowone/cms/persistence/jpa/entity/CmsContentTaxonEntity.java) · 스키마 미지정 · #oid!:String(50) cnt_oid!:String(50) rev_oid!:String(50) taxon_oid!:String(50) sort_order:Long item_status:String(20) delete_user:String(50) delete_time:Long insert_user:String(50) insert_time:Long update_user:String(50) update_time:Long
  - 상속 [AbstractEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEntity.java) → [AbstractEditEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEditEntity.java)
  - `Index name = "idx_now_cms_cnt_taxon_rev_sort", columnList = "cnt_oid,rev_oid,sort_order"`
  - `Index name = "idx_now_cms_cnt_taxon_taxon_sort", columnList = "taxon_oid,sort_order"`
  - `Index name = "idx_now_cms_cnt_taxon_status", columnList = "item_status"`
  - `JoinColumn name = "cnt_oid", referencedColumnName = "oid", insertable = false, updatable = false`
  - `JoinColumn name = "rev_oid", referencedColumnName = "oid", insertable = false, updatable = false`
  - `JoinColumn name = "taxon_oid", referencedColumnName = "oid", insertable = false, updatable = false`

## now_cms_comment

- [now-cms-persistence-jpa/CmsCommentEntity](../../components/content/persistence-jpa/src/main/java/com/nowone/cms/persistence/jpa/entity/CmsCommentEntity.java) · 스키마 미지정 · #oid!:String(50) cnt_oid!:String(50) parent_oid:String(50) body!:String(2000) item_status:String(20) delete_user:String(50) delete_time:Long insert_user:String(50) insert_time:Long update_user:String(50) update_time:Long
  - 상속 [AbstractEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEntity.java) → [AbstractEditEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEditEntity.java)
  - `UniqueConstraint name = "uq_now_cms_comment_cnt_oid", columnNames = {"cnt_oid", "oid"}`
  - `Index name = "idx_now_cms_comment_cnt_time", columnList = "cnt_oid, insert_time, oid"`

## now_cms_content_review

- [now-cms-persistence-jpa/CmsContentReviewEntity](../../components/content/persistence-jpa/src/main/java/com/nowone/cms/persistence/jpa/entity/CmsContentReviewEntity.java) · 스키마 미지정 · #oid!:String(50) cnt_oid!:String(50) review_type!:String(20) reviewer_oid:String(50) feedback:String(2000) from_status:String(20) to_status:String(20) item_status:String(20) delete_user:String(50) delete_time:Long insert_user:String(50) insert_time:Long update_user:String(50) update_time:Long
  - 상속 [AbstractEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEntity.java) → [AbstractEditEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEditEntity.java)

## now_cms_preview_token

- [now-cms-persistence-jpa/CmsPreviewTokenEntity](../../components/content/persistence-jpa/src/main/java/com/nowone/cms/persistence/jpa/entity/CmsPreviewTokenEntity.java) · 스키마 미지정 · #oid!:String(50) cnt_oid!:String(50) cnt_locale!:String(10) cnt_path!:String(300) token_hash!:String(128) expire_time:Long item_status:String(20) delete_user:String(50) delete_time:Long insert_user:String(50) insert_time:Long update_user:String(50) update_time:Long
  - 상속 [AbstractEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEntity.java) → [AbstractEditEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEditEntity.java)
  - `Index name = "uq_now_cms_preview_token_hash", columnList = "token_hash", unique = true`
  - `Index name = "idx_now_cms_preview_token_scope_active", columnList = "cnt_oid,cnt_locale,cnt_path,item_status"`
  - `Index name = "idx_now_cms_preview_token_expire_time", columnList = "expire_time"`
  - `Index name = "idx_now_cms_preview_token_status_update_time", columnList = "item_status,update_time"`

## now_cms_route

- [now-cms-persistence-jpa/CmsRouteEntity](../../components/content/persistence-jpa/src/main/java/com/nowone/cms/persistence/jpa/entity/CmsRouteEntity.java) · 스키마 미지정 · #oid!:String(50) cnt_locale!:String(10) cnt_path!:String(300) cnt_oid!:String(50) primary_yn!:String(1) item_status:String(20) delete_user:String(50) delete_time:Long insert_user:String(50) insert_time:Long update_user:String(50) update_time:Long
  - 상속 [AbstractEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEntity.java) → [AbstractEditEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEditEntity.java)
  - `UniqueConstraint name = "uq_now_cms_route_locale_path", columnNames = {"cnt_locale", "cnt_path"}`
  - `Index name = "idx_now_cms_route_cnt_locale_primary", columnList = "cnt_oid, cnt_locale, primary_yn"`

## now_cms_taxon

- [now-cms-persistence-jpa/CmsTaxonEntity](../../components/content/persistence-jpa/src/main/java/com/nowone/cms/persistence/jpa/entity/CmsTaxonEntity.java) · 스키마 미지정 · taxon_type:String(30) taxon_code:String(60) taxon_name:String(250) taxon_slug:String(250) #oid!:String(50) parent_oid:String(50) full_path:String(500) sort_order:Long node_depth:Integer item_status:String(20) delete_user:String(50) delete_time:Long insert_user:String(50) insert_time:Long update_user:String(50) update_time:Long
  - 상속 [AbstractTreeEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractTreeEntity.java) → [AbstractEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEntity.java) → [AbstractEditEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEditEntity.java)
  - `Index name = "idx_now_cms_taxon_type_slug", columnList = "taxon_type,taxon_slug"`
  - `Index name = "idx_now_cms_taxon_parent", columnList = "parent_oid"`
  - `Index name = "idx_now_cms_taxon_parent_sort", columnList = "parent_oid,sort_order"`
  - `Index name = "idx_now_cms_taxon_status", columnList = "item_status"`

## now_cms_webhook

- [now-cms-persistence-jpa/CmsWebhookEntity](../../components/content/persistence-jpa/src/main/java/com/nowone/cms/persistence/jpa/entity/CmsWebhookEntity.java) · 스키마 미지정 · #oid!:String(50) webhook_name!:String(100) webhook_url!:String(500) webhook_secret:String(256) event_types:String(500) retry_count:Integer timeout_ms:Integer item_status:String(20) delete_user:String(50) delete_time:Long insert_user:String(50) insert_time:Long update_user:String(50) update_time:Long
  - 상속 [AbstractEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEntity.java) → [AbstractEditEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEditEntity.java)
  - `Index name = "idx_now_cms_webhook_status", columnList = "item_status"`

## now_cms_webhook_event

- [now-cms-persistence-jpa/CmsWebhookEventEntity](../../components/content/persistence-jpa/src/main/java/com/nowone/cms/persistence/jpa/entity/CmsWebhookEventEntity.java) · 스키마 미지정 · #oid!:String(50) webhook_oid!:String(50) event_type!:String(50) payload:String status!:String(20) retry_count:Integer response_status_code:Integer response_body:String error_message:String(1000) scheduled_time:Long delivered_time:Long item_status:String(20) delete_user:String(50) delete_time:Long insert_user:String(50) insert_time:Long update_user:String(50) update_time:Long
  - 상속 [AbstractEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEntity.java) → [AbstractEditEntity](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractEditEntity.java)
  - `Index name = "idx_now_cms_webhook_event_delivery", columnList = "webhook_oid,status,scheduled_time"`
  - `Index name = "idx_now_cms_webhook_event_pending", columnList = "status,scheduled_time"`
