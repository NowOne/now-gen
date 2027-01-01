package com.nowone.web.mvc.controller;

import com.nowone.cm.service.AttachmentMedia;
import java.util.List;

/** 편집기에서 현재 사용자가 접근 가능한 미디어를 조회한다. */
public interface EditorMedia {
    record Info(String id, String name, long size, boolean image, boolean temporary) {}

    /** 이름으로 편집기에서 선택할 수 있는 이미지를 검색한다. */
    List<Info> images(String name);

    /** 파일의 표시 정보와 임시 저장 여부를 반환한다. */
    Info info(String id);

    /** 접근 권한을 확인하고 축소본 응답에 필요한 파일 정보를 반환한다. */
    AttachmentMedia.File thumbnail(String id);
}
