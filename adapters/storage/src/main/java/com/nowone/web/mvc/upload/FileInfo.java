package com.nowone.web.mvc.upload;

import java.util.Map;

/**
 * 저정된 파일을 정보를 가져온다.
 */
public record FileInfo(
        String fileOid,
        String itemOid,
        String storedFilename,
        FileUploadInfo uploadInfo,
        Map<String, Object> infoMap) {}
