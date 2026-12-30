package com.nowone.share.inter;

import com.nowone.share.cmm.dto.ShareHistory;
import java.util.List;

/**
 * 입력 수정 삭제 등의 이벤트 기록
 *
 */
public interface ShareEventHistoryInterService {

    /** 다음 버전의 예상값을 조회한다. 번호를 예약하지 않으며 JPA 저장 시 실제 버전을 확정한다. */
    Integer getNextTargetVersion(String targetType, String targetOid);

    void addEvent(ShareHistory.DTO dto);

    List<ShareHistory.DTO> listEvent(String targetType, String targetOid, String actionType);
}
