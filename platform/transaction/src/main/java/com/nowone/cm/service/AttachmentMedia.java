package com.nowone.cm.service;

import java.nio.file.Path;
import java.util.List;

/** 파일 설치 시에만 제공한다. 공개 조회 전에 호출자가 공개 경로와 리비전 연결을 검사한다. */
public interface AttachmentMedia {
    record File(String id, String name, long size, String type, Path original, Path thumbnail, boolean temporary) {
        public boolean image() {
            return type != null
                    && List.of("image/png", "image/jpeg", "image/webp", "image/gif")
                            .contains(type);
        }
    }

    File editor(String id, String user);

    File published(String id);

    void verifyPublication(String id, String author);

    void hold(String id, String user, String client);
}
