package com.nowone.web.mvc.upload;

import java.io.IOException;
import java.io.InputStream;

/** 선택 설치하는 서버 측 바이너리 검사기다. 요청이 보낸 판정값은 신뢰하지 않는다. */
@FunctionalInterface
public interface FileScanner {
    enum Result {
        CLEAN,
        INFECTED,
        UNKNOWN
    }

    /** 저장한 원본 바이트를 판정한다. 정상만 등록되며 검사 장애는 IOException으로 전달한다. */
    Result inspect(InputStream source) throws IOException;
}
