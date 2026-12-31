package com.nowone.cms.service;

import java.util.List;

/** 사내 게시판에서 로그인한 직원에게 허용된 글만 다룬다. */
public interface CmsStaffPosts {
    record Board(String oid, String name, String audience, boolean write, boolean comment) {}

    record Summary(String oid, String title, String author, long time) {}

    record Page(List<Summary> items, long total) {}

    record Post(
            String oid,
            String title,
            String body,
            String author,
            long time,
            boolean mine,
            String revision,
            String fileOid,
            String fileName) {}

    /** 읽을 수 있는 게시판과 현재 허용된 작업을 반환한다. */
    List<Board> boards();

    /** 제목으로 검색하고 0부터 시작하는 페이지당 15건을 반환한다. */
    Page list(String board, String q, int page);

    /** 선택한 사내 게시판에만 속한 현재 게시본을 읽는다. */
    Post get(String board, String oid);

    /** 새 글을 작성하거나 작성자 본인의 현재 게시본을 수정한다. */
    Post save(String board, String oid, String revision, String title, String body, String fileOid);

    /** 선택한 버전이 여전히 최신일 때 본인 글을 삭제한다. */
    void remove(String board, String oid, String revision);
}
