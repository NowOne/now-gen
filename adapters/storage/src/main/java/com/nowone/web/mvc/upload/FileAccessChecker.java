package com.nowone.web.mvc.upload;

import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** 파일 전송 전에 요청 대상에 대한 접근 권한을 확인한다. */
@FunctionalInterface
public interface FileAccessChecker {
    String uploadType = "uploadfile";
    String removeType = "removefile";
    String downloadType = "download";
    String attachType = "attachfile";
    String attachDownType = "attachdownfile";

    /** 목록 권한을 구현하지 않은 솔루션에서는 아무 항목도 노출하지 않는다. */
    default List<String> readableAttachmentIds(String groupOid) {
        throw new ResponseStatusException(HttpStatus.FORBIDDEN);
    }

    /**
     * 작업과 대상 식별자로 접근 가능 여부를 판단한다. 거부 시 false를 반환하거나 예외를 던진다.
     * 일반 업로드는 folderOid와 fileOid, 파일 조회는 fileId, 첨부 등록은 fileOid를 사용한다.
     * 첨부 조회는 fileId, 삭제는 itemOid와 함께 선택값 fileOid를 받는다. 누락된 선택값은 생략한다.
     */
    boolean check(String name, Map<String, Object> params);
}
