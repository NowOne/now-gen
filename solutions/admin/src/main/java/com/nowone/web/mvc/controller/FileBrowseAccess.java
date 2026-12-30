package com.nowone.web.mvc.controller;

import com.nowone.cm.dto.CmUserInfo;

/** 관리자 파일 조회 권한을 확인하고, 거부된 객체가 조회 서비스로 전달되지 않게 한다. */
public interface FileBrowseAccess {
    CmUserInfo requireFileManager();

    void requireFolder(String folderOid);

    void requireFile(String fileOid);
}
