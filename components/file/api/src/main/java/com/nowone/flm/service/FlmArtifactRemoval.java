package com.nowone.flm.service;

import com.nowone.flm.cmm.dto.FlmFileItem;

/** 논리 삭제가 커밋된 로컬 임시 파일과 썸네일만 정리한다. 실패하면 예외를 반환한다. */
@FunctionalInterface
public interface FlmArtifactRemoval {
    void deleteExpired(FlmFileItem.DTO item);
}
