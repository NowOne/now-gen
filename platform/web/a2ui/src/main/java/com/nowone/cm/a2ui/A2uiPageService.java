package com.nowone.cm.a2ui;

import java.io.IOException;
import java.util.List;
import java.util.function.Predicate;
import tools.jackson.databind.JsonNode;

/** 회사별 게시 페이지의 버전과 원본을 관리한다. */
public interface A2uiPageService {
    enum Status {
        PUBLISHED,
        DRAFT,
        UNPUBLISHED
    }

    /** 이전 형식은 이미 게시된 페이지다. 임시 저장은 직전 게시본을 같은 파일에 보존한다. */
    record Page(
            String slug, String source, long revision, JsonNode spec, Status status, JsonNode live, Long liveRevision) {
        public Page {
            if (status == null) status = Status.PUBLISHED;
            if (live != null && live.isNull()) live = null;
        }

        /** 편집본과 보존된 게시본 모두에 권한이 있어야 관리할 수 있다. */
        public boolean canManage(Predicate<JsonNode> permitted) {
            return permitted.test(spec) && (live == null || permitted.test(live));
        }

        /** 편집기에 전달할 때는 공개용 사본을 제외한다. */
        public Page forEditor() {
            return new Page(slug, source, revision, spec, status, null, null);
        }

        /** 일반 조회용 결과에서 초안을 완전히 제외한다. */
        public Page published() {
            if (status == Status.PUBLISHED) return this;
            if (live == null || status != Status.DRAFT) return null;
            // 이력이 없는 구형 파일에서만 기존 편집 버전을 유지한다.
            return new Page(
                    slug, source, liveRevision == null ? revision : liveRevision, live, Status.PUBLISHED, null, null);
        }
    }

    /** 게시된 주소가 있으면 유지하며 현재 버전에 초안을 추가한다. */
    Page draft(A2uiPageCommand command) throws IOException;

    /** 버전을 확인한 후 일반 목록과 직접 접근을 중지한다. */
    Page unpublish(String company, String slug, long current) throws IOException;

    /** 같은 회사의 새 주소로 관리용 초안을 복제한다. 기존 대상은 덮어쓰지 않는다. */
    Page copy(String company, String slug, String target, long current) throws IOException;

    /** 미게시 초안을 포함해 지정한 회사의 최신 관리 버전을 읽는다. */
    Page read(String company, String slug) throws IOException;

    /** 회사에 속한 모든 최신 관리 버전을 반환한다. 노출 전에 권한과 게시 상태를 확인한다. */
    List<Page> list(String company) throws IOException;

    /** 최초 등록은 버전 0, 수정은 현재 버전과 동일 원본을 요구한다. 성공하면 즉시 게시한다. */
    Page save(A2uiPageCommand command) throws IOException;

    /** 현재 버전과 보관된 버전 번호를 내림차순으로 반환한다. */
    List<Long> history(String company, String slug) throws IOException;

    /** 회사의 지정한 주소에서 보관된 버전의 원본을 읽는다. */
    Page version(String company, String slug, long revision) throws IOException;

    /** 과거 버전을 재검증하고 현재 버전이 일치하는 경우 새로운 버전으로 게시한다. */
    Page restore(String company, String slug, long revision, long current) throws IOException;
}
