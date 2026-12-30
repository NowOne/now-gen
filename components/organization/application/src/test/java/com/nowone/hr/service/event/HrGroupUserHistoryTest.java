package com.nowone.hr.service.event;

import static org.assertj.core.api.Assertions.assertThat;

import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.util.json.JsonUtil;
import com.nowone.hr.cmm.dto.HrGroupUser;
import com.nowone.share.cmm.dto.ShareHistory;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class HrGroupUserHistoryTest {

    /** 한 요청에서 처음과 다음 변경은 순번을 나누고, 발행 후 사유를 바꿔도 최초 값을 유지한다. */
    @Test
    void capturesEachChangeOnce() {
        CmRequestContext context = new CmRequestContext("request", "session", "company");
        ScopedValue.where(CmScopedHelper.CTX, context).run(() -> {
            Map<String, Object> params = new HashMap<>(Map.of("sourceType", "SERVICE", "changeReason", "발령"));
            ShareHistory.DTO first = change(params);
            params.put("changeReason", "정정");
            ShareHistory.DTO second = change(params);

            assertThat(first.getHistReason()).isEqualTo("발령");
            assertThat(second.getHistReason()).isEqualTo("정정");
            assertThat(first.getOid()).isNotBlank().isNotEqualTo(second.getOid());
            assertThat(first.getRequestId()).isEqualTo("request");
            assertThat(second.getRequestId()).isEqualTo("request");
            assertThat(first.getRequestSeq()).isEqualTo(1);
            assertThat(second.getRequestSeq()).isEqualTo(2);
            assertThat(first.getSessionId()).isEqualTo("session");
            assertThat(first.getEventTime()).isPositive();
            assertThat(JsonUtil.toStringMap(first.getHistAfter())).containsEntry("groupOid", "d\"2");
        });
    }

    /** 문맥 없는 두 건은 합성 요청 ID가 달라야 하며 REMOVE는 새 부서를 남기지 않는다. */
    @Test
    void isolatesSystemRequests() {
        ShareHistory.DTO first = change(Map.of("sourceType", "REMOVE"));
        ShareHistory.DTO second = change(Map.of("sourceType", "REMOVE"));
        assertThat(first.getRequestId()).isNotBlank().isNotEqualTo(second.getRequestId());
        assertThat(first.getSessionId()).isEqualTo(CmScopedHelper.SYSTEM_SESSION_ID);
        assertThat(first.getTargetKey2()).isNull();
        assertThat(first.getHistReason()).isNull();
    }

    private ShareHistory.DTO change(Map<String, Object> params) {
        HrGroupUser.DTO before =
                HrGroupUser.DTO.builder().userOid("user").groupOid("d1").build();
        return HrGroupUserEventListener.capture(new HrGroupUser.Event(
                HrGroupUser.Event.REPRESENTATIVE_DEPT_CHANGE,
                before.toBuilder().groupOid("d\"2").build(),
                before,
                params));
    }
}
