package com.nowone.web.mvc.controller;

import com.nowone.web.mvc.upload.FileDownInfo;
import com.nowone.web.mvc.upload.FileInfo;
import com.nowone.web.mvc.upload.FileUploadInfo;

/** 직원 게시판의 HTTP 파일 전송 계약. 게시 확정은 CMS 저장 계약에서 담당한다. */
public interface StaffFileTransfer {
    /** 작성 권한을 확인한 게시판에 임시 첨부를 저장한다. */
    FileInfo upload(FileUploadInfo uploadInfo, String board);

    /** 게시판과 게시글에 연결된 파일이 다운로드 가능한 경우에만 정보를 반환한다. */
    FileDownInfo file(String board, String oid, String fileOid);
}
