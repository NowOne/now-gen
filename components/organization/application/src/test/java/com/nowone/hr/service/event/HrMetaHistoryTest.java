package com.nowone.hr.service.event;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;

import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.util.json.JsonUtil;
import com.nowone.hr.cmm.dto.HrGroupMeta;
import com.nowone.hr.cmm.dto.HrUserMeta;
import com.nowone.share.cmm.dto.ShareHistory;
import com.nowone.share.inter.ShareEventHistoryInterService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class HrMetaHistoryTest {

    /** 대상 없는 이벤트는 순번을 소비하지 않고 삭제는 이전 DTO로 대상을 복구한다. */
    @Test
    void preservesSnapshotsAndSequenceAcrossMetadata() {
        var history = mock(ShareEventHistoryInterService.class);
        var groups = new HrGroupMetaEventListener(null, null, history);
        var users = new HrUserMetaEventListener(history, null);
        var group = HrGroupMeta.DTO.builder().oid("group-meta").build();
        var user = HrUserMeta.DTO.builder().oid("user-meta").build();
        ScopedValue.where(CmScopedHelper.CTX, new CmRequestContext("req", "session", "company"))
                .run(() -> {
                    groups.on(new HrGroupMeta.Event("ADD", group, group));
                    users.on(new HrUserMeta.Event("EDIT"));
                    users.on(new HrUserMeta.Event("REMOVE", null, user));
                });

        var capture = ArgumentCaptor.forClass(ShareHistory.DTO.class);
        verify(history, times(2)).addEvent(capture.capture());
        verifyNoMoreInteractions(history);
        var add = capture.getAllValues().getFirst();
        assertThat(add.getRequestSeq()).isOne();
        assertThat(add.getTargetOid()).isEqualTo("group-meta");
        assertThat(add.getHistBefore()).isNull();
        assertThat(add.getHistAfter()).isEqualTo(JsonUtil.objectToString(group));
        var remove = capture.getAllValues().getLast();
        assertThat(remove.getRequestSeq()).isEqualTo(2);
        assertThat(remove.getRequestId()).isEqualTo("req");
        assertThat(remove.getTargetType()).isEqualTo("HrUserMeta");
        assertThat(remove.getTargetOid()).isEqualTo("user-meta");
        assertThat(remove.getHistBefore()).isEqualTo(JsonUtil.objectToString(user));
        assertThat(remove.getHistAfter()).isNull();
    }
}
