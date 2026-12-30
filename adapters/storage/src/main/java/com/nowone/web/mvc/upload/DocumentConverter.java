package com.nowone.web.mvc.upload;

import java.io.IOException;
import java.io.InputStream;

/** 접근과 검사 상태를 확인한 원본 스트림을 지정한 문서 형식으로만 변환한다. */
public interface DocumentConverter {
    record Result(String fileName, String mediaType, byte[] content) {}

    Result convert(String name, InputStream source) throws IOException;
}
