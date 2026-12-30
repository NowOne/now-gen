package com.nowone.common.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.dto.CmmDTO;
import com.nowone.cm.event.abst.AbstractEvent;
import com.nowone.cm.service.LogDataService;
import com.nowone.login.cmm.dto.LoginHistory;
import com.nowone.login.inter.LoginHistoryInterService;
import com.nowone.share.cmm.dto.ShareHistory;
import com.nowone.share.inter.ShareEventHistoryInterService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.core.env.Environment;

class DefaultEventHistoryServiceTest {

    private static final String TARGET_TYPE = "TestTarget";
    private static final String TARGET_OID = "target-1";

    private final ShareEventHistoryInterService shareEventHistoryInterService =
            mock(ShareEventHistoryInterService.class);
    private final DefaultEventHistoryService historyService =
            new DefaultEventHistoryService(shareEventHistoryInterService);

    /** 실제 요청의 첫 이벤트에는 요청 식별자와 순번 1을 담고, 버전은 사전 조회 없이 저장소에서 정한다. */
    @Test
    void savesBoundRequestIdentifiersAndFirstSequence() {
        CmRequestContext context = new CmRequestContext("request-1", "session-1", "company-1");

        ScopedValue.where(CmScopedHelper.CTX, context)
                .run(() -> historyService.add(new TestEvent(CmConst.Event.EDIT, TARGET_TYPE, TARGET_OID)));

        ShareHistory.DTO history = captureHistory();
        assertThat(history.getSessionId()).isEqualTo("session-1");
        assertThat(history.getRequestId()).isEqualTo("request-1");
        assertThat(history.getCompOid()).isEqualTo("company-1");
        assertThat(history.getRequestSeq()).isEqualTo(1);
        assertThat(history.getTargetVersion()).isNull();
    }

    /** 두 번 모두 이력을 남기되, 미바인딩 호출마다 새 컨텍스트를 사용해 순번은 각각 1이다. */
    @Test
    void savesSentinelIdentifiersWhenNoContextIsBound() {
        TestEvent event = new TestEvent(CmConst.Event.EDIT, TARGET_TYPE, TARGET_OID);

        assertThat(CmScopedHelper.ctx()).isNull();
        historyService.add(event);
        historyService.add(event);

        ArgumentCaptor<ShareHistory.DTO> captor = ArgumentCaptor.forClass(ShareHistory.DTO.class);
        verify(shareEventHistoryInterService, times(2)).addEvent(captor.capture());
        assertThat(captor.getAllValues()).allSatisfy(history -> {
            assertThat(history.getSessionId()).isEqualTo(CmScopedHelper.SYSTEM_SESSION_ID);
            assertThat(history.getRequestId()).isEqualTo(CmScopedHelper.SYSTEM_REQUEST_ID);
            assertThat(history.getRequestSeq()).isEqualTo(1);
        });
    }

    /** 대상 유형이 null, 빈 문자열 또는 공백이면 버전 조회와 저장 모두 요청하지 않는다. */
    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" \t"})
    void skipsVersionLookupAndStorageWhenTargetTypeIsMissing(String targetType) {
        historyService.add(new TestEvent(CmConst.Event.EDIT, targetType, TARGET_OID));

        verifyNoInteractions(shareEventHistoryInterService);
    }

    /** 이력 DB는 대상 식별자의 null을 허용하므로 더 엄격한 선택적 검증 결과와 무관하게 저장한다. */
    @Test
    void savesEventWithNullableTargetOid() {
        TestEvent event = new TestEvent(CmConst.Event.EDIT, TARGET_TYPE, null);

        assertThat(event.hasValidTarget()).isFalse();
        historyService.add(event);

        ShareHistory.DTO history = captureHistory();
        assertThat(history.getTargetType()).isEqualTo(TARGET_TYPE);
        assertThat(history.getTargetOid()).isNull();
    }

    /** 수정 이벤트의 변경 전·후 DTO는 각각 이력의 JSON 문자열로 저장한다. */
    @Test
    void savesSerializedBeforeAndAfterDtosForEdit() {
        historyService.add(new TestEvent(CmConst.Event.EDIT, TARGET_TYPE, TARGET_OID));

        ShareHistory.DTO history = captureHistory();
        assertThat(history.getHistBefore()).isEqualTo("{\"name\":\"before\"}");
        assertThat(history.getHistAfter()).isEqualTo("{\"name\":\"after\"}");
    }

    /** 추가 이벤트는 변경 전 DTO가 전달되어도 이를 기록하지 않는 기존 규칙을 유지한다. */
    @Test
    void omitsBeforeDtoForAdd() {
        historyService.add(new TestEvent(CmConst.Event.ADD, TARGET_TYPE, TARGET_OID));

        ShareHistory.DTO history = captureHistory();
        assertThat(history.getHistBefore()).isNull();
        assertThat(history.getHistAfter()).isEqualTo("{\"name\":\"after\"}");
    }

    /** 동일 스코프에서 이력을 연속 저장하면 첫 순번 1을 다시 사용하지 않고 2를 발급한다. */
    @Test
    void incrementsSequenceForMultipleEventsInSameRequest() {
        CmRequestContext context = new CmRequestContext("request-1", "session-1", "company-1");
        TestEvent event = new TestEvent(CmConst.Event.EDIT, TARGET_TYPE, TARGET_OID);

        ScopedValue.where(CmScopedHelper.CTX, context).run(() -> {
            historyService.add(event);
            historyService.add(event);
        });

        ArgumentCaptor<ShareHistory.DTO> captor = ArgumentCaptor.forClass(ShareHistory.DTO.class);
        verify(shareEventHistoryInterService, times(2)).addEvent(captor.capture());
        assertThat(captor.getAllValues())
                .extracting(ShareHistory.DTO::getRequestSeq)
                .containsExactly(1, 2);
    }

    /** 같은 수정 이벤트의 저장 단계를 비교한다. 원본이 없는 경우 복원 불가를 명시한다. */
    @ParameterizedTest(name = "appliesHistoryDetailByTarget({index})")
    @ValueSource(strings = {"NONE", "SUMMARY", "SNAPSHOT", "DIFF", "HYBRID"})
    void appliesHistoryDetailByTarget(String mode) {
        Environment environment = mock(Environment.class);
        when(environment.getProperty(
                        "now.history.TestTarget.level", HistoryPayload.Level.class, HistoryPayload.Level.SNAPSHOT))
                .thenReturn(HistoryPayload.Level.valueOf(mode));
        new DefaultEventHistoryService(shareEventHistoryInterService, environment)
                .add(new TestEvent(CmConst.Event.EDIT, TARGET_TYPE, TARGET_OID));
        if (mode.equals("NONE")) {
            verifyNoInteractions(shareEventHistoryInterService);
            return;
        }
        ShareHistory.DTO saved = captureHistory();
        if (mode.equals("SUMMARY") || mode.equals("DIFF")) {
            assertThat(saved.getHistBefore()).isNull();
            assertThat(saved.getHistSummary()).contains("복원 불가");
            if (mode.equals("DIFF")) assertThat(saved.getHistAfter()).contains("name", "before", "after");
            else assertThat(saved.getHistAfter()).isNull();
        } else {
            assertThat(saved.getHistBefore()).contains("before");
            assertThat(saved.getHistAfter()).contains("after");
            if (mode.equals("HYBRID")) assertThat(saved.getHistSummary()).contains("변경 필드 1");
        }
    }

    /** 웹훅 비밀과 중첩 인증 토큰을 제한하고 복구 불가능한 이력에 변경 전 원문을 남기지 않는다. */
    @Test
    void omitsRestrictedHistoryValues() {
        record Secret(String webhookSecret, String name, java.util.Map<String, String> nested) {}
        Secret payload = new Secret("private-value", "visible", java.util.Map.of("access_token", "raw-token"));
        historyService.add(new AbstractEvent<Secret>(CmConst.Event.EDIT, payload, payload) {
            @Override
            public String getTargetType() {
                return "CmsWebhook";
            }

            @Override
            public String getTargetOid() {
                return "webhook-1";
            }
        });
        ShareHistory.DTO saved = captureHistory();
        assertThat(saved.getHistBefore()).isNull();
        assertThat(saved.getHistAfter()).contains("visible").doesNotContain("raw-token", "private-value");
        assertThat(saved.getHistSummary()).contains("복원 불가");
    }

    /** 이력이 한 번만 저장되었는지 검증하고 해당 호출의 DTO를 반환한다. */
    private ShareHistory.DTO captureHistory() {
        ArgumentCaptor<ShareHistory.DTO> captor = ArgumentCaptor.forClass(ShareHistory.DTO.class);
        verify(shareEventHistoryInterService).addEvent(captor.capture());
        verifyNoMoreInteractions(shareEventHistoryInterService);
        return captor.getValue();
    }

    /** 대상 메타데이터와 직렬화할 DTO를 가진 테스트용 이벤트. */
    private static class TestEvent extends AbstractEvent<TestDto> {

        private final String targetType;
        private final String targetOid;

        private TestEvent(String eventType, String targetType, String targetOid) {
            super(eventType, new TestDto("after"), new TestDto("before"));
            this.targetType = targetType;
            this.targetOid = targetOid;
        }

        @Override
        public String getTargetType() {
            return targetType;
        }

        @Override
        public String getTargetOid() {
            return targetOid;
        }
    }

    private record TestDto(String name) {}

    /** 사람 식별 연결의 생성·변경·해제 이력에는 복원 가능한 표식이나 연결 명칭을 남기지 않는다. */
    @Test
    void excludesPersonLinkFromHistory() {
        var row = java.util.Map.of("metaType", "PERSON_OID", "metaValue", "person-key", "metaName", "profile-name");
        HistoryPayload payload = HistoryPayload.capture(HistoryPayload.Level.SNAPSHOT, "EDIT", row, row);
        assertThat(payload.before()).isNull();
        assertThat(payload.after()).doesNotContain("person-key", "profile-name");
    }

    /** 공통 요청 순번으로 로그인·업무·연계를 상관 분석하되 로그인 원문을 업무 감사에 복제하지 않는다. */
    @Test
    void correlatesLoginBusinessAndIntegration() {
        LoginHistoryInterService logins = mock(LoginHistoryInterService.class);
        CmRequestContext context = new CmRequestContext("req", "sid", "company");
        ScopedValue.where(CmScopedHelper.CTX, context).run(() -> {
            new DefaultLogDataInterService(logins)
                    .addLog(
                            LogDataService.LOGIN_HISTORY,
                            CmmDTO.Holder.builder()
                                    .data("authType", "IDPW")
                                    .data("sessionId", "sid")
                                    .build());
            historyService.add(new TestEvent("EDIT", "HrUser", "user"));
            historyService.add(new TestEvent("ADD", "Webhook", "delivery") {
                @Override
                public AuditCategory auditCategory() {
                    return AuditCategory.INTEGRATION;
                }
            });
        });
        ArgumentCaptor<LoginHistory.DTO> login = ArgumentCaptor.forClass(LoginHistory.DTO.class);
        verify(logins).add(login.capture());
        assertThat(login.getValue().getFirstStr()).isEqualTo("req");
        assertThat(login.getValue().getSecondStr()).isEqualTo("1");
        assertThat(login.getValue().getAuthType()).isEqualTo("IDPW");
        ArgumentCaptor<ShareHistory.DTO> records = ArgumentCaptor.forClass(ShareHistory.DTO.class);
        verify(shareEventHistoryInterService, times(2)).addEvent(records.capture());
        assertThat(records.getAllValues())
                .extracting(ShareHistory.DTO::getRequestId)
                .containsOnly("req");
        assertThat(records.getAllValues())
                .extracting(ShareHistory.DTO::getRequestSeq)
                .containsExactly(2, 3);
        assertThat(records.getAllValues())
                .extracting(ShareHistory.DTO::getHistSystem)
                .containsExactly("BUSINESS", "INTEGRATION");
    }

    /** 웹훅 전달 전문과 응답 및 요청 자격은 복원 불가능한 제한 필드다. */
    @Test
    void omitsDeliveryAndCredentials() {
        var row = java.util.Map.of(
                "payload",
                "raw-body",
                "responseBody",
                "raw-result",
                "passBytes",
                "raw-password",
                "handPhone",
                "01099998888",
                "status",
                "SUCCESS");
        HistoryPayload result = HistoryPayload.capture(HistoryPayload.Level.SNAPSHOT, "ADD", null, row);
        assertThat(result.after()).contains("SUCCESS").doesNotContain("raw-", "01099998888");
    }
}
