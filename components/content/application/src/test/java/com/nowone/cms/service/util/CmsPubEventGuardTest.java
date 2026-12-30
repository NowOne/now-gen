package com.nowone.cms.service.util;

import static org.junit.jupiter.api.Assertions.*;

import com.nowone.cm.exception.CmException;
import com.nowone.cms.cmm.constant.CmsConst;
import com.nowone.cms.cmm.dto.CmsContent;
import com.nowone.cms.cmm.dto.CmsContentPubEvent;
import com.nowone.cms.cmm.dto.CmsContentRevision;
import java.util.List;
import org.junit.jupiter.api.Test;

/** 규칙 계층이 상태 SSOT와 소유권을 독립적으로 지키는지 검증한다. */
class CmsPubEventGuardTest {
    @Test
    void 모든_상태_조합이_SSOT와_일치한다() {
        List<String> states = List.of("SCHEDULED", "RUNNING", "PUBLISHED", "UNPUBLISHED", "CANCELED", "FAILED");
        for (String from : states) {
            for (String to : states) {
                if (CmsConst.PubStatus.isAllowedTransition(from, to)) {
                    assertDoesNotThrow(() -> CmsPubEventGuard.assertTransition(from, to));
                } else {
                    assertThrows(CmException.class, () -> CmsPubEventGuard.assertTransition(from, to));
                }
            }
        }
    }

    @Test
    void 이벤트와_리비전의_콘텐츠_소속_불일치를_거부한다() {
        // 회사는 스키마로 구분하므로 소속 판정은 콘텐츠 참조 일치로만 한다.
        CmsContent.DTO content =
                CmsContent.DTO.builder().oid("c").compOid("company").build();
        CmsContentPubEvent.DTO event = CmsContentPubEvent.DTO
                .builder()
                .cntOid("other")
                .compOid("company")
                .build();
        assertThrows(CmException.class, () -> CmsPubEventGuard.assertEvent(event, content));
        CmsContentRevision.DTO revision = CmsContentRevision.DTO
                .builder()
                .cntOid("other")
                .compOid("company")
                .build();
        assertThrows(CmException.class, () -> CmsPubEventGuard.assertRevision("c", revision));
        assertThrows(CmException.class, () -> CmsPubEventGuard.assertRevision("c", null));
    }

    @Test
    void 키의_필수값과_길이를_검사한다() {
        assertEquals("c:immediate", CmsPubEventGuard.buildKey("c", null));
        assertThrows(CmException.class, () -> CmsPubEventGuard.buildKey(" ", null));
        assertThrows(CmException.class, () -> CmsPubEventGuard.buildKey("c".repeat(100), 1L));
    }
}
