package com.nowone.cms.service.impl;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.nowone.cm.data.search.PageResult;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.event.EventPublisher;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cms.cmm.dto.CmsWebhook;
import com.nowone.cms.persistence.CmsWebhookRepository;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

/** endpoint 입력 규칙·쓰기 전용 secret·조회 경계·이력 보존을 저장소 모형으로 검증한다. */
class DefaultCmsWebhookServiceTest {
    private CmsWebhookRepository cmsWebhookRepository;
    private EventPublisher eventPublisher;
    private DefaultCmsWebhookService service;

    /** 저장 명령을 그대로 반환하여 응답 제외와 저장 원문의 차이를 관찰한다. */
    @BeforeEach
    void 준비한다() {
        cmsWebhookRepository = mock(CmsWebhookRepository.class);
        eventPublisher = mock(EventPublisher.class);
        service = new DefaultCmsWebhookService(() -> "generated", cmsWebhookRepository, eventPublisher);
        when(cmsWebhookRepository.add(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(cmsWebhookRepository.edit(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(cmsWebhookRepository.get("hook")).thenReturn(command());
    }

    /** OID·기본값·정규화는 저장 명령에 반영되고 응답과 이벤트에는 secret이 없어야 한다. */
    @Test
    void 등록은_정규화하고_secret은_저장에만_사용한다() {
        CmsWebhook.DTO result = service.add(command().toBuilder()
                .oid(null)
                .eventTypes(" content_published,CONTENT_CREATED,Content_Published ")
                .build());
        ArgumentCaptor<CmsWebhook.DTO> captor = ArgumentCaptor.forClass(CmsWebhook.DTO.class);
        verify(cmsWebhookRepository).add(captor.capture());
        CmsWebhook.DTO stored = captor.getValue();
        assertEquals("generated", stored.getOid());
        assertEquals("CONTENT_PUBLISHED,CONTENT_CREATED", stored.getEventTypes());
        assertEquals(30000, stored.getTimeoutMs());
        assertEquals(3, stored.getRetryCount());
        assertEquals("ENABLED", stored.getItemStatus());
        assertEquals("private-secret", stored.getWebhookSecret());
        assertNull(result.getWebhookSecret());
        verify(eventPublisher).publish(any(CmsWebhook.Event.class));
    }

    /** HTTPS 외 스킴은 저장 전에 거부하며 입력 secret을 오류 메시지에 넣지 않는다. */
    @Test
    void 평문_URL은_거부한다() {
        assertError(
                CmErrorCode.DATA_VALIDATE_ERROR,
                () -> service.add(command().toBuilder()
                        .webhookUrl("http://example.com/hook")
                        .build()));
        verify(cmsWebhookRepository, never()).add(any());
        verifyNoInteractions(eventPublisher);
    }

    /** 이름·URL 필수값과 DBML의 네 문자열 최대 길이를 서비스 진입점에서 검증한다. */
    @Test
    void 필수값과_길이_초과는_거부한다() {
        assertError(
                CmErrorCode.REQUIRED_ERROR,
                () -> service.add(command().toBuilder().webhookName(" ").build()));
        assertError(
                CmErrorCode.REQUIRED_ERROR,
                () -> service.add(command().toBuilder().webhookUrl(null).build()));
        List<CmsWebhook.DTO> invalid = List.of(
                command().toBuilder().webhookName("n".repeat(101)).build(),
                command().toBuilder()
                        .webhookUrl("https://example.com/" + "u".repeat(500))
                        .build(),
                command().toBuilder().webhookSecret("s".repeat(257)).build(),
                command().toBuilder().eventTypes("e".repeat(501)).build());
        for (CmsWebhook.DTO dto : invalid) {
            assertError(CmErrorCode.DATA_VALIDATE_ERROR, () -> service.add(dto));
        }
        verify(cmsWebhookRepository, never()).add(any());
    }

    /** timeout 양 끝 경계는 허용하되 범위 이탈·음수 retry·알 수 없는 타입은 거부한다. */
    @Test
    void timeout_retry_구독값을_검증한다() {
        for (int timeout : List.of(1000, 600000)) {
            assertEquals(
                    timeout,
                    service.add(command().toBuilder()
                                    .timeoutMs(timeout)
                                    .retryCount(0)
                                    .build())
                            .getTimeoutMs());
        }
        for (int timeout : List.of(999, 600001)) {
            assertError(
                    CmErrorCode.DATA_VALIDATE_ERROR,
                    () -> service.add(command().toBuilder().timeoutMs(timeout).build()));
        }
        assertError(
                CmErrorCode.DATA_VALIDATE_ERROR,
                () -> service.add(command().toBuilder().retryCount(-1).build()));
        assertError(
                CmErrorCode.DATA_VALIDATE_ERROR,
                () -> service.add(command().toBuilder().eventTypes("UNKNOWN").build()));
        assertEquals(
                "", service.add(command().toBuilder().eventTypes(" ").build()).getEventTypes());
    }

    /** null 부분 수정은 기존 secret을 포함한 업무값을 유지하며 반환 DTO만 정제한다. */
    @Test
    void 부분수정은_기존값을_보존한다() {
        CmsWebhook.DTO before = command().toBuilder()
                .timeoutMs(1200)
                .retryCount(7)
                .eventTypes("CONTENT_CREATED")
                .build();
        when(cmsWebhookRepository.get("hook")).thenReturn(before);
        CmsWebhook.DTO result =
                service.edit(CmsWebhook.DTO.builder().oid("hook").build());
        ArgumentCaptor<CmsWebhook.DTO> captor = ArgumentCaptor.forClass(CmsWebhook.DTO.class);
        verify(cmsWebhookRepository).edit(captor.capture());
        CmsWebhook.DTO stored = captor.getValue();
        assertEquals(before.getWebhookName(), stored.getWebhookName());
        assertEquals(before.getWebhookUrl(), stored.getWebhookUrl());
        assertEquals(before.getWebhookSecret(), stored.getWebhookSecret());
        assertEquals(1200, stored.getTimeoutMs());
        assertEquals(7, stored.getRetryCount());
        assertEquals("CONTENT_CREATED", stored.getEventTypes());
        assertNull(result.getWebhookSecret());
    }

    /** 명시적 수정값은 정규화하고 빈 secret은 서명 해제를 위한 입력으로 그대로 저장한다. */
    @Test
    void 지정된_수정값은_검증하고_저장한다() {
        CmsWebhook.DTO result = service.edit(command().toBuilder()
                .webhookName("변경")
                .webhookUrl("https://changed.example/hook")
                .webhookSecret("")
                .eventTypes(" content_created,CONTENT_CREATED ")
                .timeoutMs(1000)
                .retryCount(0)
                .build());
        assertEquals("변경", result.getWebhookName());
        assertEquals("CONTENT_CREATED", result.getEventTypes());
        assertNull(result.getWebhookSecret());
        verify(cmsWebhookRepository)
                .edit(argThat(dto ->
                        "".equals(dto.getWebhookSecret()) && dto.getTimeoutMs() == 1000 && dto.getRetryCount() == 0));
        assertError(
                CmErrorCode.DATA_VALIDATE_ERROR,
                () -> service.edit(
                        command().toBuilder().webhookUrl("http://example.com").build()));
        assertError(
                CmErrorCode.DATA_VALIDATE_ERROR,
                () -> service.edit(command().toBuilder().timeoutMs(999).build()));
    }

    /** 존재하지 않는 행의 수정·상태 전환은 성공처럼 보이지 않게 DATA_NOT_FOUND로 통일한다. */
    @Test
    void 없는_endpoint의_수정과_상태전환은_거부한다() {
        assertError(
                CmErrorCode.DATA_NOT_FOUND,
                () -> service.edit(CmsWebhook.DTO.builder().oid("missing").build()));
        assertError(CmErrorCode.DATA_NOT_FOUND, () -> service.disable("missing"));
        assertError(CmErrorCode.DATA_NOT_FOUND, () -> service.enable("missing"));
        verify(cmsWebhookRepository, never()).edit(any());
    }

    /** 상태 전환 명령에는 endpoint OID와 상태만 담으며 하위 이벤트 저장소에는 의존하지 않는다. */
    @Test
    void 비활성화와_활성화는_상태만_전환한다() {
        assertEquals("DISABLED", service.disable("hook").getItemStatus());
        assertEquals("ENABLED", service.enable("hook").getItemStatus());
        verify(cmsWebhookRepository)
                .edit(argThat(dto -> "DISABLED".equals(dto.getItemStatus()) && dto.getWebhookSecret() == null));
        verify(cmsWebhookRepository)
                .edit(argThat(dto -> "ENABLED".equals(dto.getItemStatus()) && dto.getWebhookSecret() == null));
        verify(eventPublisher, times(2)).publish(any(CmsWebhook.Event.class));
    }

    /** remove가 물리 삭제를 호출하지 않고 이력을 보존하는 DELETED 마킹을 하는지 고정한다. */
    @Test
    void 삭제는_물리삭제가_아닌_마킹이다() {
        CmsWebhook.DTO result = service.remove(command());
        assertEquals("DELETED", result.getItemStatus());
        assertNull(result.getWebhookSecret());
        verify(cmsWebhookRepository, never()).remove(any(CmsWebhook.DTO.class));
        verify(cmsWebhookRepository).edit(argThat(dto -> "DELETED".equals(dto.getItemStatus())));
        assertNull(service.remove(CmsWebhook.DTO.builder().oid("missing").build()));
    }

    /** 조회 네 경로의 secret 제외와 페이징 메타데이터 보존·원본 불변성을 함께 검증한다. */
    @Test
    void 모든_조회응답은_secret을_제외한다() {
        SearchParam searchParam = SearchParam.builder().build();
        CmsWebhook.DTO original = command();
        when(cmsWebhookRepository.getFirst(searchParam)).thenReturn(original);
        when(cmsWebhookRepository.list(searchParam)).thenReturn(List.of(original));
        when(cmsWebhookRepository.listWithPage(searchParam)).thenReturn(new PageResult<>(List.of(original), 2, 4, 13));
        assertNull(service.get("hook").getWebhookSecret());
        assertNull(service.get("missing"));
        assertNull(service.getFirst(searchParam).getWebhookSecret());
        assertNull(service.list(searchParam).getFirst().getWebhookSecret());
        PageResult<CmsWebhook.DTO> page = service.listWithPage(searchParam);
        assertNull(page.getList().getFirst().getWebhookSecret());
        assertEquals(2, page.getPage());
        assertEquals(4, page.getSize());
        assertEquals(13, page.getTotalCount());
        assertEquals("private-secret", original.getWebhookSecret());
        verifyNoInteractions(eventPublisher);
    }

    /** 구독 검색은 회사 조건 없이 ENABLED만 조회하고 CSV 토큰을 부분문자열이 아닌 정확 비교한다. */
    @Test
    void 구독조회는_활성조건과_CSV_정확일치를_사용한다() {
        List<CmsWebhook.DTO> candidates = List.of(
                command().toBuilder().oid("all-null").eventTypes(null).build(),
                command().toBuilder().oid("all-blank").eventTypes(" ").build(),
                command().toBuilder()
                        .oid("matching")
                        .eventTypes(" content_created , content_published ")
                        .build(),
                command().toBuilder()
                        .oid("other")
                        .eventTypes("CONTENT_UNPUBLISHED")
                        .build(),
                command().toBuilder()
                        .oid("substring")
                        .eventTypes("XCONTENT_PUBLISHED")
                        .build());
        when(cmsWebhookRepository.list(any())).thenReturn(candidates);
        List<CmsWebhook.DTO> result = service.listByEventType(" Content_Published ");
        assertEquals(
                List.of("all-null", "all-blank", "matching"),
                result.stream().map(CmsWebhook.DTO::getOid).toList());
        assertTrue(result.stream().allMatch(dto -> dto.getWebhookSecret() == null));
        ArgumentCaptor<SearchParam> captor = ArgumentCaptor.forClass(SearchParam.class);
        verify(cmsWebhookRepository).list(captor.capture());
        assertEquals("ENABLED", captor.getValue().getColumnMap().get("itemStatus"));
        assertFalse(captor.getValue().getColumnMap().containsKey("compOid"));
    }

    /** 입력 DTO는 secret을 포함한 저장 원본이며 테스트 사이에서 공유하지 않는다. */
    private CmsWebhook.DTO command() {
        return CmsWebhook.DTO
                .builder()
                .oid("hook")
                .compOid("company")
                .webhookName("웹훅")
                .webhookUrl("https://example.com/hook")
                .webhookSecret("private-secret")
                .itemStatus("ENABLED")
                .build();
    }

    /** 공통 예외 코드를 비교하여 저장 이전에 규칙 위반이 차단되었음을 확인한다. */
    private void assertError(CmErrorCode expected, Runnable action) {
        CmException exception = assertThrows(CmException.class, action::run);
        assertEquals(expected.getErrorId(), exception.getErrorId());
    }
}
