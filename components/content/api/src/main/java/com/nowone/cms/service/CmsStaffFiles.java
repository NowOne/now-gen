package com.nowone.cms.service;

/** 직원 글의 현재 리비전과 사내 전용 첨부를 연결한다. */
public interface CmsStaffFiles {
    record Info(String oid, String name) {}

    /** 글 저장 트랜잭션에서만 새 리비전에 첨부 한 건을 확정한다. 생략하면 이전 첨부를 이어받지 않는다. */
    void bind(String board, String oid, String revision, String fileOid);

    /** 현재 직원에게 허용된 글에서 첨부 정보를 읽는다. 연결이나 파일이 없으면 null이다. */
    Info info(String board, String oid, String revision);

    /** 파일 기능 설치 시 제공하는 사내 전용 저장 계약이다. */
    interface Storage {
        /** 지정 게시판에 올린 본인 파일만 현재 글에 확정한다. 다른 글에는 재사용할 수 없다. */
        void confirm(String board, String oid, String fileOid, String author);

        /** 게시판·글과 확정된 단일 원본의 연결 및 검사 상태를 대조한다. */
        Info info(String board, String oid, String fileOid);
    }
}
