package com.nowone.cms.service.util;

import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cms.cmm.constant.CmsConst;
import com.nowone.cms.cmm.dto.CmsContent;
import com.nowone.cms.cmm.dto.CmsContentPubEvent;
import com.nowone.cms.cmm.dto.CmsContentRevision;
import com.nowone.cms.cmm.util.CmsPubEventKey;
import java.util.Objects;

/** 발행 이벤트의 순수 업무 검증. 스키마 선택이나 영속성 기술에 의존하지 않는다. */
public final class CmsPubEventGuard {
    private CmsPubEventGuard() {}

    /** 기존 형식으로 키를 생성하고 필수 값과 DB 길이를 검증한다. */
    public static String buildKey(String cntOid, Long scheduledTime) {
        String key = CmsPubEventKey.build(cntOid, scheduledTime);
        if (cntOid == null || cntOid.isBlank() || !CmsPubEventKey.isValidLength(key)) {
            throw new CmException(CmErrorCode.DATA_VALIDATE_ERROR, new String[] {"schedKey"});
        }
        return key;
    }

    /** SSOT에 없는 상태 전이를 거부한다. */
    public static void assertTransition(String from, String to) {
        if (!CmsConst.PubStatus.isAllowedTransition(from, to)) {
            throw new CmException(CmErrorCode.INVALID_STATUS, new String[] {"pubStatus"});
        }
    }

    /** 콘텐츠 존재를 확인한다. 회사는 스키마로 구분하므로 소유권 비교는 하지 않는다. */
    public static void assertContent(CmsContent.DTO content) {
        if (content == null) {
            throw error(CmsConst.PubEventError.CONTENT_NOT_FOUND);
        }
    }

    /** 이벤트와 콘텐츠의 참조 일치를 검사한다. */
    public static void assertEvent(CmsContentPubEvent.DTO event, CmsContent.DTO content) {
        if (event == null) {
            throw new CmException(CmErrorCode.DATA_NOT_FOUND);
        }
        assertContent(content);

        if (!Objects.equals(event.getCntOid(), content.getOid())) {
            throw new CmException(CmErrorCode.DATA_VALIDATE_ERROR);
        }
    }

    /** 대상 리비전의 존재와 콘텐츠 소속을 검증한다. */
    public static void assertRevision(String cntOid, CmsContentRevision.DTO revision) {
        if (revision == null) {
            throw error(CmsConst.PubEventError.REVISION_NOT_FOUND);
        }

        if (!Objects.equals(cntOid, revision.getCntOid())) {
            throw new CmException(CmErrorCode.DATA_VALIDATE_ERROR);
        }
    }

    /** 발행 업무 오류 식별자를 공통 예외에 보존한다. */
    public static CmException error(String code) {
        return CmException.builder().errorId(code).build();
    }
}
