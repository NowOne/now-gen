package com.nowone.share.service;

import com.nowone.cm.service.BatchRunner;
import com.nowone.cm.service.BatchTransactions;
import com.nowone.cm.service.BatchTransactions.Outcome;
import com.nowone.cm.service.BulkWrite;
import com.nowone.share.cmm.dto.ShareCode;
import java.util.List;

/** 현재 회사의 공통 코드 일괄 처리 서버 계약이다. */
public interface ShareCodeBatch {
    /** OID 또는 유형과 코드로 식별한다. 수정에는 조회한 원본 버전이 필요하다. */
    List<BulkWrite.Result> write(List<ShareCode.DTO> rows, BulkWrite.Mode mode);

    /** 첫 실행 및 재개 시 같은 회사와 등록자 권한을 확인하는 실행 객체를 만든다. */
    BatchRunner.Run start(List<ShareCode.DTO> rows, BatchRunner runner);

    /** 등록 권한과 모든 행의 회사를 먼저 확인한 뒤 저장 없이 입력을 검사한다. */
    List<Outcome> validate(List<ShareCode.DTO> rows);

    /** 서버가 선택한 처리 단위로 등록하고 입력 순서대로 결과를 반환한다. */
    List<Outcome> add(List<ShareCode.DTO> rows, BatchTransactions<ShareCode.DTO> units);
}
