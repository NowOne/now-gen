package com.nowone.cms.persistence;

import java.time.Instant;
import java.util.List;

/** 게시본이 바뀌어도 글 식별자로 연결되는 직원 댓글과 한 단계 답글을 저장한다. */
public interface CmsCommentRepository {

    record Row(String id, String oid, String parentId, String owner, String body, Instant time, boolean deleted) {}

    /** 삭제된 원댓글의 대화 위치를 포함해 해당 글의 댓글과 답글을 작성 시각 순으로 반환한다. */
    List<Row> list(String oid);

    /** 해당 글에 속한 항목만 조회하며, 존재하지 않으면 null을 반환한다. */
    Row find(String oid, String id);

    /** 원글을 잠그고 권한과 답글 대상을 확인한 뒤 호출한다. 원댓글은 parentId가 null이다. */
    String create(String oid, String parentId, String owner, String body);

    /** 원글 잠금과 작성자 확인 후 해당 글에 속하는 활성 항목의 본문만 수정한다. */
    void edit(String oid, String id, String body);

    /** 원글 잠금과 작성자 확인 후 지정한 항목만 논리 삭제하고 답글을 보존한다. */
    void remove(String oid, String id);
}
