/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 */

package com.nowone.cms.cmm.constant;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * CMS 도메인 공통 상수.
 */
public final class CmsConst {
    /** 첨부 확정 이벤트와 Outbox의 공통 리비전 식별자 접두어. */
    public static final String ATTACHMENT_EVENT_PREFIX = "cms-attachment-";

    private CmsConst() {}

    private static boolean allows(Map<String, Set<String>> transitions, String from, String to) {
        return from != null
                && to != null
                && transitions.getOrDefault(from, Set.of()).contains(to);
    }

    private static boolean terminal(Map<String, Set<String>> transitions, String status) {
        Set<String> allowed = status == null ? null : transitions.get(status);
        return allowed != null && allowed.isEmpty();
    }

    /**
     * 콘텐츠 워크플로우 상태.
     */
    public static final class ContentStatus {
        public static final String DRAFT = "DRAFT";
        public static final String REVIEW = "REVIEW";
        public static final String PUBLISHED = "PUBLISHED";
        public static final String ARCHIVED = "ARCHIVED";

        private ContentStatus() {}

        /**
         * 허용되는 콘텐츠 상태 전이.
         *
         * <p>전이는 {@code from → to} 형태의 키로 정의한다. 여기에 없는 전이는 모두 거부한다.
         * 정의 기준은 {@code components/content/GLOSSARY.md} §5.2 콘텐츠 상태 표이다.</p>
         */
        public static final Map<String, Set<String>> ALLOWED_TRANSITIONS;

        static {
            Map<String, Set<String>> transitions = new HashMap<>();

            transitions.put(DRAFT, Set.of(REVIEW, ARCHIVED));
            transitions.put(REVIEW, Set.of(DRAFT, PUBLISHED, ARCHIVED));
            transitions.put(PUBLISHED, Set.of(DRAFT, ARCHIVED));
            transitions.put(ARCHIVED, Set.of(DRAFT));

            ALLOWED_TRANSITIONS = Collections.unmodifiableMap(transitions);
        }

        /**
         * 상태 전이가 허용되는지 판단한다.
         *
         * @param fromStatus 이전 상태
         * @param toStatus 변경할 상태
         * @return 허용 전이이면 true
         */
        public static boolean isAllowedTransition(String fromStatus, String toStatus) {
            return allows(ALLOWED_TRANSITIONS, fromStatus, toStatus);
        }

        /**
         * 알려진 상태 값인지 판단한다.
         *
         * @param status 상태 값
         * @return DRAFT/REVIEW/PUBLISHED/ARCHIVED 중 하나이면 true
         */
        public static boolean isValid(String status) {
            return status != null && ALLOWED_TRANSITIONS.containsKey(status);
        }
    }

    /**
     * 리뷰 액션 타입.
     */
    public static final class ReviewType {
        public static final String SUBMIT = "SUBMIT";
        public static final String APPROVE = "APPROVE";
        public static final String REJECT = "REJECT";

        private ReviewType() {}

        /**
         * 리뷰 액션 하나의 규칙.
         *
         * @param requiredFromStatus 이 액션이 요구하는 이전 상태
         * @param toStatus 이 액션이 만드는 결과 상태
         * @param publishLiveRevision 서비스중 리비전 포인터를 옮기는 액션인지
         */
        public record Rule(String requiredFromStatus, String toStatus, boolean publishLiveRevision) {}

        /**
         * 리뷰 액션별 규칙.
         *
         * <p>{@link ContentStatus#ALLOWED_TRANSITIONS} 와는 별개의 <strong>엄격한 맵</strong>이다. 일반
         * 전이 맵은 콘텐츠 상태가 움직일 수 있는 방향을 기술하고, 이 맵은 리뷰 행위가 요구하는 이전
         * 상태와 결과를 기술한다. 예를 들어 일반 맵의 {@code REVIEW → ARCHIVED} 전이는 리뷰 행위로는
         * 수행할 수 없다.</p>
         *
         * <p>기준은 {@code components/content/GLOSSARY.md} §5.5 Reviews 다.</p>
         */
        public static final Map<String, Rule> RULES;

        static {
            Map<String, Rule> rules = new HashMap<>();

            rules.put(SUBMIT, new Rule(ContentStatus.DRAFT, ContentStatus.REVIEW, false));
            rules.put(APPROVE, new Rule(ContentStatus.REVIEW, ContentStatus.PUBLISHED, true));
            rules.put(REJECT, new Rule(ContentStatus.REVIEW, ContentStatus.DRAFT, false));

            RULES = Collections.unmodifiableMap(rules);
        }

        /**
         * 알려진 리뷰 액션 타입인지 판단한다.
         *
         * @param reviewType 리뷰 액션 타입
         * @return SUBMIT/APPROVE/REJECT 중 하나이면 true
         */
        public static boolean isValid(String reviewType) {
            return SUBMIT.equals(reviewType) || APPROVE.equals(reviewType) || REJECT.equals(reviewType);
        }

        /**
         * 리뷰 액션의 규칙을 찾는다.
         *
         * @param reviewType 리뷰 액션 타입
         * @return 규칙. 알 수 없는 타입이면 null
         */
        public static Rule ruleOf(String reviewType) {
            if (reviewType == null) {
                return null;
            }

            return RULES.get(reviewType);
        }

        /**
         * 작성자와 다른 사람이 수행해야 하는 액션인지 판단한다.
         *
         * <p>{@code SUBMIT} 은 작성자 본인이 수행하므로 허용한다. {@code APPROVE} 와 {@code REJECT} 는
         * 작성자가 자기 콘텐츠를 처리하는 것이므로 금지한다.</p>
         *
         * @param reviewType 리뷰 액션 타입
         * @return 독립 검토가 필요한 액션이면 true
         */
        public static boolean requiresIndependentReviewer(String reviewType) {
            return APPROVE.equals(reviewType) || REJECT.equals(reviewType);
        }

        /**
         * 피드백을 필수로 요구하는 액션인지 판단한다.
         *
         * @param reviewType 리뷰 액션 타입
         * @return 피드백이 필수인 액션이면 true
         */
        public static boolean requiresFeedback(String reviewType) {
            return REJECT.equals(reviewType);
        }
    }

    /**
     * 콘텐츠 유형.
     *
     * <p>{@code cnt_type} 은 서버가 정하는 값이다. 화면에서 값을 고르지 않고 서버가 고정한다.
     * {@code POST} 는 게시판에 올리는 글(포스팅)이고, {@code SCENE} 는 UI25D 가상공간
     * 정의(Scene JSON, {@code body_format='JSON'})이다.</p>
     */
    public static final class ContentType {
        public static final String POST = "POST";

        /** UI25D Scene 콘텐츠. 리비전 본문은 Scene JSON 이다. */
        public static final String SCENE = "SCENE";

        private ContentType() {}
    }

    /**
     * 리비전 본문 포맷.
     */
    public static final class BodyFormat {
        public static final String HTML = "HTML";
        public static final String MARKDOWN = "MARKDOWN";
        public static final String JSON = "JSON";

        private BodyFormat() {}
    }

    /**
     * 발행 이벤트 상태.
     *
     * <p>발행 이벤트는 {@code pub_status} 한 컬럼으로 승인 여부와 처리 상태를 보존한다.
     * 기존의 {@code exec_status} 축은 사용하지 않는다. 허용 전이는 {@code components/content/GLOSSARY.md}
     * §5.3 발행 상태 표를 기준으로 한다.</p>
     */
    public static final class PubStatus {
        public static final String WAITING = "WAITING";
        public static final String APPROVED_RUNNING = "APPROVED_RUNNING";
        public static final String APPROVED_FAILED = "APPROVED_FAILED";
        public static final String APPROVED = "APPROVED";
        public static final String SCHEDULED = "SCHEDULED";
        public static final String RUNNING = "RUNNING";
        public static final String PUBLISHED = "PUBLISHED";
        public static final String UNPUBLISHED = "UNPUBLISHED";
        public static final String CANCELED = "CANCELED";
        public static final String FAILED = "FAILED";

        /** 승인한 공식 문서의 처리·실패를 일반 게시글과 구별해 재시도 시 승인 여부를 보존한다. */
        public static boolean running(String status) {
            return RUNNING.equals(status) || APPROVED_RUNNING.equals(status);
        }

        /** 처리 실패한 두 상태에 같은 재시도 및 취소 동작을 제공한다. */
        public static boolean failed(String status) {
            return FAILED.equals(status) || APPROVED_FAILED.equals(status);
        }

        private PubStatus() {}

        /**
         * 허용되는 발행 상태 전이.
         *
         * <p>전이는 {@code from → to} 형태의 키로 정의한다. 여기에 없는 전이는 모두 거부한다.</p>
         */
        public static final Map<String, Set<String>> ALLOWED_TRANSITIONS;

        static {
            Map<String, Set<String>> transitions = new HashMap<>();

            transitions.put(WAITING, Set.of(APPROVED, CANCELED));
            transitions.put(APPROVED, Set.of(APPROVED_RUNNING, CANCELED));
            transitions.put(APPROVED_RUNNING, Set.of(PUBLISHED, APPROVED_FAILED));
            transitions.put(APPROVED_FAILED, Set.of(APPROVED, CANCELED));
            transitions.put(SCHEDULED, Set.of(RUNNING, WAITING, CANCELED));
            transitions.put(RUNNING, Set.of(PUBLISHED, FAILED));
            transitions.put(PUBLISHED, Set.of(UNPUBLISHED));
            transitions.put(UNPUBLISHED, Set.of());
            transitions.put(CANCELED, Set.of());
            transitions.put(FAILED, Set.of(SCHEDULED, WAITING, CANCELED));

            ALLOWED_TRANSITIONS = Collections.unmodifiableMap(transitions);
        }

        /**
         * 상태 전이가 허용되는지 판단한다.
         *
         * @param fromStatus 이전 상태
         * @param toStatus 변경할 상태
         * @return 허용 전이이면 true
         */
        public static boolean isAllowedTransition(String fromStatus, String toStatus) {
            return allows(ALLOWED_TRANSITIONS, fromStatus, toStatus);
        }

        /**
         * 알려진 상태 값인지 판단한다.
         *
         * @param status 상태 값
         * @return 발행 전이표의 상태이면 true
         */
        public static boolean isValid(String status) {
            return status != null && ALLOWED_TRANSITIONS.containsKey(status);
        }

        /**
         * 최종 상태인지 판단한다.
         *
         * <p>최종 상태에서는 더 이상 다른 상태로 전이할 수 없다.</p>
         *
         * @param status 상태 값
         * @return 최종 상태이면 true
         */
        public static boolean isTerminal(String status) {
            return terminal(ALLOWED_TRANSITIONS, status);
        }
    }

    /**
     * 발행 실패 사유 코드.
     *
     * <p>{@code now_cms_cnt_pub_evt.error_code}에 기록된다. {@code error_message}에는
     * 사람이 읽을 수 있는 상세 원인을 담는다.</p>
     */
    public static final class PubEventError {
        public static final String PUBLISH_FAILED = "PUBLISH_FAILED";
        public static final String CONTENT_NOT_FOUND = "CONTENT_NOT_FOUND";
        public static final String REVISION_NOT_FOUND = "REVISION_NOT_FOUND";
        public static final String CONTENT_STATUS_INVALID = "CONTENT_STATUS_INVALID";
        public static final String DUPLICATE_SCHEDULE = "DUPLICATE_SCHEDULE";

        private PubEventError() {}
    }

    /**
     * 기본 라우트 여부.
     *
     * <p>기본 라우트는 {@code (cnt_oid, cnt_locale)} 조합당 최대 1건이다.
     * 단일성은 서비스 계층의 트랜잭션과 row lock으로 보장한다.</p>
     */
    public static final class RoutePrimary {
        public static final String Y = "Y";
        public static final String N = "N";

        private RoutePrimary() {}

        /**
         * 기본 라우트 여부 값이 유효한지 판단한다.
         *
         * @param primaryYn 기본 라우트 여부
         * @return {@code Y} 또는 {@code N}이면 true
         */
        public static boolean isValid(String primaryYn) {
            return Y.equals(primaryYn) || N.equals(primaryYn);
        }

        /**
         * 기본 라우트인지 판단한다.
         *
         * @param primaryYn 기본 라우트 여부
         * @return {@code Y}이면 true
         */
        public static boolean isPrimary(String primaryYn) {
            return Y.equals(primaryYn);
        }
    }

    /**
     * 기본 게시판 여부.
     *
     * <p>기본 게시판은 같은 회사(tenant) 전체에서 최대 1건이다.</p>
     */
    public static final class BoardDefault {
        public static final String Y = "Y";
        public static final String N = "N";

        private BoardDefault() {}

        /**
         * 기본 게시판 여부 값이 유효한지 판단한다.
         *
         * @param defaultYn 기본 게시판 여부
         * @return {@code Y} 또는 {@code N}이면 true
         */
        public static boolean isValid(String defaultYn) {
            return Y.equals(defaultYn) || N.equals(defaultYn);
        }

        /**
         * 기본 게시판인지 판단한다.
         *
         * @param defaultYn 기본 게시판 여부
         * @return {@code Y}이면 true
         */
        public static boolean isDefault(String defaultYn) {
            return Y.equals(defaultYn);
        }
    }

    /**
     * 대표 게시판 여부(콘텐츠-게시판 매핑).
     *
     * <p>대표 게시판은 같은 콘텐츠({@code cnt_oid})당 최대 1건이다.
     * DBML의 {@code idx_now_cms_cnt_board_comp_cnt_primary} 인덱스 순서와
     * "동일 cnt_oid 에서 primary=Y 1건 권장" 주석에 따른다. 콘텐츠는 여러 게시판에
     * 연결될 수 있으므로 {@code primary_yn}은 "대표 표시" 용도이다.</p>
     */
    public static final class BoardPrimary {
        public static final String Y = "Y";
        public static final String N = "N";

        private BoardPrimary() {}

        /**
         * 대표 게시판 여부 값이 유효한지 판단한다.
         *
         * @param primaryYn 대표 게시판 여부
         * @return {@code Y} 또는 {@code N}이면 true
         */
        public static boolean isValid(String primaryYn) {
            return Y.equals(primaryYn) || N.equals(primaryYn);
        }

        /**
         * 대표 게시판인지 판단한다.
         *
         * @param primaryYn 대표 게시판 여부
         * @return {@code Y}이면 true
         */
        public static boolean isPrimary(String primaryYn) {
            return Y.equals(primaryYn);
        }
    }

    /**
     * 게시판 트리 제약 상수.
     *
     * <p>게시판 트리는 {@code full_path}에 루트→자신 순서의 OID를 {@code /}로 연결해
     * 저장한다. {@code node_depth}는 경로 세그먼트 수에서 1을 뺀 값이며 루트가 0이다.
     * 경로가 {@code full_path VARCHAR(500)} 컬럼을 넘지 않도록 깊이를 제한한다.</p>
     */
    public static final class BoardTree {
        /** 최대 트리 깊이. 경로 최대 길이(8 x 51 = 408자)가 {@code VARCHAR(500)} 이내이다. */
        public static final int MAX_DEPTH = 8;

        /** DBML `full_path VARCHAR(500)`과 일치하는 최대 길이. */
        public static final int MAX_FULL_PATH_LENGTH = 500;

        /** DBML `board_name VARCHAR(250)`과 일치하는 최대 길이. */
        public static final int MAX_NAME_LENGTH = 250;

        /** DBML `board_slug VARCHAR(250)`과 일치하는 최대 길이. */
        public static final int MAX_SLUG_LENGTH = 250;

        /** DBML `board_code VARCHAR(60)`과 일치하는 최대 길이. */
        public static final int MAX_CODE_LENGTH = 60;

        /** DBML `board_type VARCHAR(30)`과 일치하는 최대 길이. */
        public static final int MAX_TYPE_LENGTH = 30;

        /** DBML `board_desc VARCHAR(1000)`과 일치하는 최대 길이. */
        public static final int MAX_DESC_LENGTH = 1000;

        /** 트리 경로 구분자. */
        public static final String PATH_SEPARATOR = "/";

        private BoardTree() {}
    }

    /**
     * 분류(Taxon) 제약 상수.
     *
     * <p>{@code now_cms_taxon} 은 게시판(§BoardTree)과 동일하게 경로·깊이·정렬 컬럼을 저장한다.
     * {@code full_path} 는 루트→자신 순서의 OID 구조 경로이고 {@code node_depth} 는 루트가 0인
     * 깊이이며 {@code sort_order} 는 형제 분류의 정렬 순서다. 경로·깊이·순서는 공통 트리
     * 서비스가 계산·갱신한다.</p>
     */
    public static final class Taxon {
        /** DBML `taxon_name VARCHAR(250)`과 일치하는 최대 길이. */
        public static final int MAX_NAME_LENGTH = 250;

        /** DBML `taxon_slug VARCHAR(250)`과 일치하는 최대 길이. */
        public static final int MAX_SLUG_LENGTH = 250;

        /** DBML `taxon_code VARCHAR(60)`과 일치하는 최대 길이. */
        public static final int MAX_CODE_LENGTH = 60;

        /** DBML `taxon_type VARCHAR(30)`과 일치하는 최대 길이. */
        public static final int MAX_TYPE_LENGTH = 30;

        /** 분류 트리 최대 깊이. 루트의 깊이는 0이다. */
        public static final int MAX_TREE_DEPTH = 16;

        /** OID 기반 저장 경로의 최대 길이. DBML `full_path VARCHAR(500)`과 일치한다. */
        public static final int MAX_FULL_PATH_LENGTH = 500;

        /** 트리 경로 구분자. */
        public static final String PATH_SEPARATOR = "/";

        private Taxon() {}
    }

    /**
     * 콘텐츠 미디어 참조(Media Reference) 제약 상수.
     *
     * <p>{@code now_cms_cnt_media_ref}는 특정 리비전의 특정 필드에 놓인 외부
     * {@code now-flm} 미디어 참조를 저장한다. {@code field_key}는 본문 내 미디어
     * 위치, {@code sort_order}는 같은 필드 안에서의 정렬 순서다.</p>
     */
    public static final class MediaRef {
        /** DBML `field_key VARCHAR(100)`과 일치하는 최대 길이. */
        public static final int MAX_FIELD_KEY_LENGTH = 100;

        /** DBML `media_oid VARCHAR(50)`과 일치하는 최대 길이. */
        public static final int MAX_MEDIA_OID_LENGTH = 50;

        /**
         * OG 이미지 필드 키.
         *
         * <p>이 키를 쓰면 참조 미디어가 리비전의 {@code og_image_media_oid}와
         * 일치해야 한다. 스냅샷 컬럼과 참조가 어긋나면 발행본의 OG 이미지와
         * 참조 목록이 달라지기 때문이다.</p>
         */
        public static final String OG_IMAGE_FIELD_KEY = "og_image";

        /** 정렬 값의 최솟값. 음수 정렬은 허용하지 않는다. */
        public static final long MIN_SORT_ORDER = 0L;

        /** 정렬 값이 주어지지 않았을 때 사용하는 기본값. DBML `sort_order` 기본값과 같다. */
        public static final long DEFAULT_SORT_ORDER = 0L;

        private MediaRef() {}
    }

    /**
     * 미리보기 토큰(Preview Token) 제약 상수.
     *
     * <p>{@code now_cms_preview_token}은 특정 콘텐츠·로케일·경로 범위에서 비공개
     * 콘텐츠를 열람하기 위한 만료형 자격 증명이다. 원문 토큰은 DB에 저장하지 않고
     * SHA-256 해시만 저장한다.</p>
     */
    public static final class PreviewToken {
        /** DBML `token_hash VARCHAR(128)`과 일치하는 최대 길이. */
        public static final int MAX_TOKEN_HASH_LENGTH = 128;

        /** 원문 토큰 최대 길이. Base64URL(32바이트)는 43자이며 여유를 두어 64자로 잡는다. */
        public static final int MAX_TOKEN_LENGTH = 64;

        /** 토큰 원문 생성에 사용하는 난수 바이트 수. 32바이트 = 256비트. */
        public static final int TOKEN_RANDOM_BYTES = 32;

        /** 기본 만료 시간. 24시간. */
        public static final long DEFAULT_TTL_MILLIS = 24L * 60L * 60L * 1000L;

        /** 최대 만료 시간. 30일. */
        public static final long MAX_TTL_MILLIS = 30L * 24L * 60L * 60L * 1000L;

        /** 토큰 형식 검사 정규식. Base64URL 문자만 허용한다. */
        public static final String TOKEN_PATTERN = "^[A-Za-z0-9_-]{16,64}$";

        /** 대상 콘텐츠 OID 최대 길이. DBML {@code cnt_oid VARCHAR(50)} 과 일치한다. */
        public static final int MAX_CNT_OID_LENGTH = 50;

        /** 미리보기 로케일 최대 길이. DBML {@code cnt_locale VARCHAR(10)} 과 일치한다. */
        public static final int MAX_CNT_LOCALE_LENGTH = 10;

        /** 미리보기 경로 최대 길이. DBML {@code cnt_path VARCHAR(300)} 과 일치한다. */
        public static final int MAX_CNT_PATH_LENGTH = 300;

        private PreviewToken() {}
    }

    /**
     * 웹훅(Webhook) 제약 상수.
     *
     * <p>{@code now_cms_webhook}는 CMS 도메인 이벤트를 외부 HTTPS endpoint로
     * 전달하는 구독 정보를 보관한다.</p>
     */
    public static final class Webhook {
        /** DBML `webhook_name VARCHAR(100)`과 일치하는 최대 길이. */
        public static final int MAX_NAME_LENGTH = 100;

        /** DBML `webhook_url VARCHAR(500)`과 일치하는 최대 길이. */
        public static final int MAX_URL_LENGTH = 500;

        /** DBML `webhook_secret VARCHAR(256)`과 일치하는 최대 길이. */
        public static final int MAX_SECRET_LENGTH = 256;

        /** DBML `event_types VARCHAR(500)`과 일치하는 최대 길이. */
        public static final int MAX_EVENT_TYPES_LENGTH = 500;

        /** DBML `retry_count INT default 3`의 기본값. 최대 재시도 횟수. */
        public static final int DEFAULT_RETRY_COUNT = 3;

        /** DBML `timeout_ms INT default 30000`의 기본값. */
        public static final int DEFAULT_TIMEOUT_MS = 30000;

        /** 최소 timeout. 1초 미만은 실용적이지 않다. */
        public static final int MIN_TIMEOUT_MS = 1000;

        /** 최대 timeout. 10분. */
        public static final int MAX_TIMEOUT_MS = 600000;

        /**
         * 허용 스킴.
         *
         * <p>평문 HTTP는 {@code webhook_secret}을 노출하므로 허용하지 않는다.</p>
         */
        public static final String SCHEME_HTTPS = "https";

        /** HMAC 서명 헤더. 값은 {@code sha256=<hex>} 형태다. */
        public static final String HEADER_SIGNATURE = "X-Cms-Signature";

        /** 서명 입력에 포함되는 타임스탬프 헤더. */
        public static final String HEADER_TIMESTAMP = "X-Cms-Timestamp";

        /** 웹훅 이벤트 식별 헤더. 외부 시스템의 중복 제거에 사용한다. */
        public static final String HEADER_EVENT_ID = "X-Cms-Event-Id";

        /** 멱등성 키 헤더. */
        public static final String HEADER_IDEMPOTENCY_KEY = "Idempotency-Key";

        /**
         * 전달 응답 본문 저장 최대 길이. 8KB.
         *
         * <p>DBML 컬럼은 {@code TEXT}지만 응답 본문 전체를 저장하면 메모리와 DB가
         * 불필요하게 커진다. 잘라서 저장한다.</p>
         */
        public static final int MAX_RESPONSE_BODY_LENGTH = 8192;

        private Webhook() {}
    }

    /**
     * 웹훅 전달 상태 {@code status}.
     *
     * <p>{@code now_cms_webhook_event.status}는 외부 시스템과의 합의 및 비동기
     * 전달 때문에 CMS 도메인 상태와 별도로 유지한다.</p>
     */
    public static final class WebhookEventStatus {
        public static final String PENDING = "PENDING";
        public static final String DELIVERING = "DELIVERING";
        public static final String SUCCESS = "SUCCESS";
        public static final String FAILED = "FAILED";

        private WebhookEventStatus() {}

        /**
         * 허용되는 전달 상태 전이.
         *
         * <p>전이는 {@code from → to} 형태의 키로 정의한다. 여기에 없는 전이는 모두
         * 거부한다.</p>
         */
        public static final Map<String, Set<String>> ALLOWED_TRANSITIONS;

        static {
            Map<String, Set<String>> transitions = new HashMap<>();

            // PENDING -> DELIVERING: 전달 시도 선점.
            transitions.put(PENDING, Set.of(DELIVERING));
            // DELIVERING -> SUCCESS/FAILED: 전달 시도 결과.
            transitions.put(DELIVERING, Set.of(SUCCESS, FAILED));
            // FAILED -> PENDING: 재시도 예약. 실패 이력을 거치지 않고 되돌아가지 않는다.
            transitions.put(FAILED, Set.of(PENDING));
            // SUCCESS: 최종 상태.
            transitions.put(SUCCESS, Set.of());

            ALLOWED_TRANSITIONS = Collections.unmodifiableMap(transitions);
        }

        /**
         * 상태 전이가 허용되는지 판단한다.
         *
         * @param fromStatus 이전 상태
         * @param toStatus 변경할 상태
         * @return 허용 전이이면 true
         */
        public static boolean isAllowedTransition(String fromStatus, String toStatus) {
            return allows(ALLOWED_TRANSITIONS, fromStatus, toStatus);
        }

        /**
         * 알려진 상태 값인지 판단한다.
         *
         * @param status 상태 값
         * @return PENDING/DELIVERING/SUCCESS/FAILED 중 하나이면 true
         */
        public static boolean isValid(String status) {
            return status != null && ALLOWED_TRANSITIONS.containsKey(status);
        }

        /**
         * 최종 상태인지 판단한다.
         *
         * @param status 상태 값
         * @return 최종 상태이면 true
         */
        public static boolean isTerminal(String status) {
            return terminal(ALLOWED_TRANSITIONS, status);
        }
    }

    /**
     * 웹훅으로 구독할 수 있는 CMS 도메인 이벤트 타입.
     *
     * <p>{@code now_cms_webhook.event_types}는 이 값들을 쉼표로 구분해 보관한다.
     * 빈 값은 전체 구독을 뜻한다.</p>
     */
    public static final class WebhookEventType {
        public static final String CONTENT_CREATED = "CONTENT_CREATED";
        public static final String CONTENT_UPDATED = "CONTENT_UPDATED";
        public static final String CONTENT_DELETED = "CONTENT_DELETED";
        public static final String CONTENT_SUBMITTED = "CONTENT_SUBMITTED";
        public static final String CONTENT_APPROVED = "CONTENT_APPROVED";
        public static final String CONTENT_REJECTED = "CONTENT_REJECTED";
        public static final String CONTENT_PUBLISHED = "CONTENT_PUBLISHED";
        public static final String CONTENT_UNPUBLISHED = "CONTENT_UNPUBLISHED";

        private WebhookEventType() {}

        /**
         * 알려진 이벤트 타입 목록.
         */
        public static final List<String> ALL = List.of(
                CONTENT_CREATED,
                CONTENT_UPDATED,
                CONTENT_DELETED,
                CONTENT_SUBMITTED,
                CONTENT_APPROVED,
                CONTENT_REJECTED,
                CONTENT_PUBLISHED,
                CONTENT_UNPUBLISHED);

        /**
         * 알려진 이벤트 타입인지 판단한다.
         *
         * @param eventType 이벤트 타입
         * @return 알려진 타입이면 true
         */
        public static boolean isValid(String eventType) {
            return eventType != null && ALL.contains(eventType);
        }
    }

    /**
     * 웹훅 재시도 정책 상수.
     */
    public static final class WebhookRetry {
        /** 첫 재시도 대기 시간. 1분. */
        public static final long BASE_DELAY_MILLIS = 60_000L;

        /** 최대 재시도 대기 시간. 1시간. */
        public static final long MAX_DELAY_MILLIS = 3_600_000L;

        /**
         * {@code DELIVERING} 상태로 남은 고아 행의 판정 임계. 10분.
         *
         * <p>워커가 {@code DELIVERING}으로 전이한 직후 프로세스가 죽으면 그 행은
         * 영원히 {@code DELIVERING}이다. 이 임계보다 오래된 행은 회수한다.</p>
         */
        public static final long STALE_THRESHOLD_MILLIS = 600_000L;

        private WebhookRetry() {}

        /**
         * n번째 재시도의 대기 시간을 계산한다.
         *
         * <p>즉시 재시도하면 실패한 endpoint를 hammering하게 되므로 지수 백오프를
         * 적용한다.</p>
         *
         * @param retryCount 재시도 횟수 (1부터 시작)
         * @return 대기 시간 (millis)
         */
        public static long delayMillis(int retryCount) {
            if (retryCount < 1) {
                return BASE_DELAY_MILLIS;
            }

            long delay = BASE_DELAY_MILLIS;

            for (int i = 1; i < retryCount; i++) {
                // 오버플로를 막기 위해 상한을 먼저 확인한다.
                if (delay >= MAX_DELAY_MILLIS / 2) {
                    return MAX_DELAY_MILLIS;
                }

                delay = delay * 2;
            }

            return Math.min(delay, MAX_DELAY_MILLIS);
        }
    }
}
