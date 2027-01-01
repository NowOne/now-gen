package com.nowone.share.graphql.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.graphql.service.GqlService;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.share.cmm.dto.ShareCode;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;

class ShareCodeRowValidationTest {
    private final GqlService<ShareCode.DTO, String> service = mock(GqlService.class);
    private final LoggedInfoService logged = mock(LoggedInfoService.class);
    private final ShareCodeMutationGqlController controller = new ShareCodeMutationGqlController(service, logged);

    /** 버전을 알아도 비로그인·타사 사용자·타사 지정 요청은 원본 조회나 저장을 시도하지 않는다. */
    @Test
    void deniesForeignOrMissingActor() {
        ShareCode.Input input =
                ShareCode.Input.builder().oid("code").updateTime(1L).build();
        ScopedValue.where(CmScopedHelper.CTX, new CmRequestContext("req", "session", "A"))
                .run(() -> {
                    assertThrows(CmException.class, () -> controller.edit(input, null));
                    when(logged.loginUser())
                            .thenReturn(
                                    CmUserInfo.builder().oid("u").compOid("B").build());
                    assertThrows(CmException.class, () -> controller.edit(input, null));
                    when(logged.loginUser())
                            .thenReturn(
                                    CmUserInfo.builder().oid("u").compOid("A").build());
                    assertThrows(
                            CmException.class,
                            () -> controller.edit(input.toBuilder().compOid("B").build(), null));
                    controller.edit(input, null);
                });
        verify(service)
                .edit(org.mockito.ArgumentMatchers.argThat(
                        dto -> "A".equals(dto.getCompOid()) && "u".equals(dto.getUpdateUser())));
        org.mockito.Mockito.verifyNoMoreInteractions(service);
    }

    /** 정상 경계 100행과 오류가 섞인 여러 행의 좌표 및 사유를 검증한다. 사전 검사는 쓰기를 호출하지 않는다. */
    @Test
    void reportsAllCells() {
        ShareCode.Input valid = ShareCode.Input.builder()
                .codeType("유".repeat(20))
                .code("x".repeat(200))
                .codeName("명".repeat(200))
                .codeNote("다".repeat(2000))
                .sortOrder(0L)
                .build();
        assertTrue(controller.validateRows(Collections.nCopies(100, valid)).isEmpty());
        ShareCode.Input first =
                valid.toBuilder().codeType("a".repeat(21)).code("   ").build();
        ShareCode.Input second = valid.toBuilder()
                .codeName("a".repeat(201))
                .codeNote("a".repeat(2001))
                .defaultSortOrder(true)
                .build();
        assertEquals(
                List.of(
                        "1:1:codeType:maxLength",
                        "1:2:code:required",
                        "3:3:codeName:maxLength",
                        "3:4:codeNote:maxLength",
                        "3:5:sortOrder:conflict"),
                controller.validateRows(List.of(first, valid, second)).stream()
                        .map(issue -> issue.row() + ":" + issue.column() + ":" + issue.field() + ":" + issue.reason())
                        .toList());
        verifyNoInteractions(service);
    }

    /** 한도는 입력 변환 전, 시스템 예외는 발생한 행에서 중단해야 한다. */
    @Test
    void failsBeforeBusinessProcessing() {
        ShareCode.Input later = mock(ShareCode.Input.class);
        assertThrows(CmException.class, () -> controller.validateRows(Collections.nCopies(101, later)));
        assertThrows(CmException.class, () -> controller.validateRows(List.of()));
        ShareCode.Input failed = mock(ShareCode.Input.class);
        when(failed.toDTO()).thenThrow(new IllegalStateException());
        assertThrows(IllegalStateException.class, () -> controller.validateRows(List.of(failed, later)));
        verify(later, never()).toDTO();
        verifyNoInteractions(service);
    }

    /** 버전 없는 외부 요청이 내부 부분 변경으로 처리되지 않도록 막는다. */
    @Test
    void rejectsMissingEditVersion() {
        ShareCode.Input input =
                ShareCode.Input.builder().oid("code").codeName("누락").build();
        CmException error = assertThrows(CmException.class, () -> controller.edit(input, null));
        assertEquals("DATA_VALIDATE_ERROR", error.getErrorId());
        assertEquals("error.edit.reload", error.getMsgId());
        verifyNoInteractions(service);
    }
}
