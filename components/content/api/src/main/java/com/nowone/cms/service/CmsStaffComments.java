package com.nowone.cms.service;

import java.util.List;

/** 현재 사내 게시글에 속하는 댓글과 한 단계 답글을 관리한다. */
public interface CmsStaffComments {
    record Comment(String id, String parentId, String author, Long time, String body, boolean mine, boolean deleted) {}

    /** 현재 열람 가능한 글의 대화를 시간순으로 조회한다. 삭제된 원댓글은 답글이 있을 때 자리만 반환한다. */
    List<Comment> list(String board, String oid);

    /** 새 답글에만 parentId를 받고 수정은 본인 항목의 내용만 바꾼다. 저장한 항목 식별자를 반환한다. */
    String save(String board, String oid, String id, String parentId, String body);

    /** 현재 댓글 쓰기가 허용된 경우에만 본인의 항목을 삭제한다. */
    void remove(String board, String oid, String id);
}
