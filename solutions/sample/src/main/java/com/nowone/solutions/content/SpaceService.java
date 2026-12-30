package com.nowone.solutions.content;

import com.nowone.cm.exception.CmException;
import java.util.Optional;

/** 자료실의 게시판과 폴더를 하나의 업무로 다루는 계약이다. */
public interface SpaceService {
    record Space(String oid, String name, String folderOid) {}

    final class SpaceConflict extends RuntimeException {
        SpaceConflict() {}

        SpaceConflict(CmException cause) {
            super(cause);
        }
    }

    Space create(String name, String owner);

    Optional<Space> find(String oid);
}
