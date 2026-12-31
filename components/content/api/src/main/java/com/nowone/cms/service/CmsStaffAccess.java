package com.nowone.cms.service;

import java.util.List;

/** 관리자 설정과 직원 요청에서 공통으로 사용하는 사내 게시판 판정이다. */
public interface CmsStaffAccess {

    record Department(String oid, String name) {}

    record Rights(boolean read, boolean write, boolean comment) {}

    enum Item {
        POST,
        COMMENT,
        REPLY
    }

    /** 게시판 설정 권한을 확인한 호출자에게 현재 회사의 활성 부서만 제공한다. */
    List<Department> departments();

    /** 저장 직전 지정한 부서가 현재 회사의 활성 부서인지 확인한다. */
    boolean isDepartment(String deptOid);

    /** 현재 로그인한 직원의 읽기, 글쓰기, 댓글 및 답글 권한을 새로 확인한다. */
    Rights rights(String boardOid);

    /** 신규 항목 등록 권한을 검사하고 서버에서 작성자로 기록할 로그인 직원 OID를 반환한다. */
    String requireCreate(String boardOid, Item item);

    /** 수정·삭제 시 저장된 항목의 작성자와 현재 직원이 같고 작성 권한이 유지되는지 확인한다. */
    String requireOwner(String boardOid, Item item, String storedAuthorOid);
}
