package com.nowone.cms.graphql.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.cms.cmm.dto.CmsContent;
import com.nowone.cms.graphql.service.CmsContentGqlService;
import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * {@link CmsContentMutationGqlController} 의 입력 위조 검사 계약 검증.
 *
 * <p>회사와 사용자 정보는 서버 소유 값이므로 요청에서 받지 않는다. 상태·서비스중 포인터·감사 값이
 * 요청으로 들어오면 거부한다. {@code draftRevOid} 는 수정 요청에서만 기대값으로 받는다.</p>
 */
@ExtendWith(MockitoExtension.class)
class CmsContentGqlControllerTest {

    private static final String COMP_OID = "company-1";

    private static final String USER_OID = "user-1";

    private static final String SCHEMA_ID = "schema-1";

    @Mock
    private CmsContentGqlService cmsContentGqlService;

    @Mock
    private LoggedInfoService loggedInfoService;

    private CmsContentMutationGqlController controller;

    @BeforeEach
    void setUp() {
        controller = new CmsContentMutationGqlController(
                org.mockito.Mockito.mock(com.nowone.cms.graphql.service.CmsWritingService.class),
                cmsContentGqlService,
                loggedInfoService);
    }

    @Test
    void 로그인하지_않으면_거부한다() {
        when(loggedInfoService.isLogin()).thenReturn(false);

        CmException exception = assertThrows(CmException.class, () -> inScope(() -> controller.add(input(null), null)));

        assertEquals(CmErrorCode.NOT_LOGIN.getErrorId(), exception.getErrorId());
        verify(cmsContentGqlService, never()).add(any());
    }

    @Test
    void 요청_컨텍스트가_없으면_거부한다() {
        when(loggedInfoService.isLogin()).thenReturn(true);
        when(loggedInfoService.loginUser()).thenReturn(userInfo(COMP_OID));

        CmException exception = assertThrows(CmException.class, () -> controller.add(input(null), null));

        assertEquals(CmErrorCode.ACCESS_DENIED.getErrorId(), exception.getErrorId());
    }

    @Test
    void 로그인_사용자의_회사가_요청_회사와_다르면_거부한다() {
        when(loggedInfoService.isLogin()).thenReturn(true);
        when(loggedInfoService.loginUser()).thenReturn(userInfo("company-other"));

        CmException exception = assertThrows(CmException.class, () -> inScope(() -> controller.add(input(null), null)));

        assertEquals(CmErrorCode.ACCESS_DENIED.getErrorId(), exception.getErrorId());
    }

    /** 다른 회사의 요청으로는 이력을 복원하거나 휴지통 상태를 바꾸지 못한다. */
    @Test
    void rejectsRecoveryAcrossCompanies() {
        when(loggedInfoService.isLogin()).thenReturn(true);
        when(loggedInfoService.loginUser()).thenReturn(userInfo("company-other"));

        assertThrows(CmException.class, () -> inScope(() -> controller.restore("post", "rev", "draft")));
        assertThrows(CmException.class, () -> inScope(() -> controller.trash("post", "draft", 1L)));
        assertThrows(CmException.class, () -> inScope(() -> controller.recover("post", "draft", 1L)));
        org.mockito.Mockito.verifyNoInteractions(cmsContentGqlService);
    }

    @Test
    void 위조한_회사_값을_보내면_거부한다() {
        when(loggedInfoService.isLogin()).thenReturn(true);
        when(loggedInfoService.loginUser()).thenReturn(userInfo(COMP_OID));

        CmsContent.Input input = input(null);
        input.setCompOid("company-forged");

        CmException exception = assertThrows(CmException.class, () -> inScope(() -> controller.add(input, null)));

        assertEquals(CmErrorCode.ACCESS_DENIED.getErrorId(), exception.getErrorId());
    }

    @Test
    void 상태와_서비스중_포인터를_보내면_거부한다() {
        when(loggedInfoService.isLogin()).thenReturn(true);
        when(loggedInfoService.loginUser()).thenReturn(userInfo(COMP_OID));

        CmsContent.Input statusInput = input(null);
        statusInput.setCntStatus("PUBLISHED");
        CmException statusException =
                assertThrows(CmException.class, () -> inScope(() -> controller.add(statusInput, null)));
        assertEquals(CmErrorCode.DATA_VALIDATE_ERROR.getErrorId(), statusException.getErrorId());

        CmsContent.Input pointerInput = input(null);
        pointerInput.setLiveRevOid("rev-forged");
        CmException pointerException =
                assertThrows(CmException.class, () -> inScope(() -> controller.add(pointerInput, null)));
        assertEquals(CmErrorCode.DATA_VALIDATE_ERROR.getErrorId(), pointerException.getErrorId());

        CmsContent.Input itemStatusInput = input(null);
        itemStatusInput.setItemStatus("DELETED");
        CmException itemStatusException =
                assertThrows(CmException.class, () -> inScope(() -> controller.add(itemStatusInput, null)));
        assertEquals(CmErrorCode.DATA_VALIDATE_ERROR.getErrorId(), itemStatusException.getErrorId());
    }

    @Test
    void 감사_값을_보내면_거부한다() {
        when(loggedInfoService.isLogin()).thenReturn(true);
        when(loggedInfoService.loginUser()).thenReturn(userInfo(COMP_OID));

        CmsContent.Input input = input(null);
        input.setInsertTime(99L);

        CmException exception = assertThrows(CmException.class, () -> inScope(() -> controller.add(input, null)));

        assertEquals(CmErrorCode.DATA_VALIDATE_ERROR.getErrorId(), exception.getErrorId());
    }

    @Test
    void 서버_소유_값이_적용된_명령을_서비스에_전달한다() {
        when(loggedInfoService.isLogin()).thenReturn(true);
        when(loggedInfoService.loginUser()).thenReturn(userInfo(COMP_OID));
        when(cmsContentGqlService.add(any()))
                .thenReturn(CmsContent.DTO.builder().oid("content-1").build());

        inScope(() -> controller.add(input(null), null));

        ArgumentCaptor<CmsContent.DTO> captor = ArgumentCaptor.forClass(CmsContent.DTO.class);
        verify(cmsContentGqlService).add(captor.capture());
        CmsContent.DTO command = captor.getValue();

        assertEquals(COMP_OID, command.getCompOid());
        assertEquals(USER_OID, command.getOwnerUserOid());
        assertEquals(USER_OID, command.getInsertUser());
        assertEquals(USER_OID, command.getUpdateUser());
        assertEquals(USER_OID, command.getLoginOid());
        assertEquals("제목", command.getCntTitle());
        assertEquals("본문", command.getCntBody());
        assertNull(command.getCntStatus());
        assertNull(command.getDraftRevOid());
        assertNull(command.getLiveRevOid());
        assertNull(command.getItemStatus());
    }

    @Test
    void 최초_저장에는_콘텐츠_oid를_보낼_수_없다() {
        when(loggedInfoService.isLogin()).thenReturn(true);
        when(loggedInfoService.loginUser()).thenReturn(userInfo(COMP_OID));

        CmException exception =
                assertThrows(CmException.class, () -> inScope(() -> controller.add(input("content-1"), null)));

        assertEquals(CmErrorCode.DATA_VALIDATE_ERROR.getErrorId(), exception.getErrorId());
    }

    @Test
    void 최초_저장에는_작업중_리비전_oid를_보낼_수_없다() {
        when(loggedInfoService.isLogin()).thenReturn(true);
        when(loggedInfoService.loginUser()).thenReturn(userInfo(COMP_OID));

        CmsContent.Input input = input(null);
        input.setDraftRevOid("draft-forged");

        CmException exception = assertThrows(CmException.class, () -> inScope(() -> controller.add(input, null)));

        assertEquals(CmErrorCode.DATA_VALIDATE_ERROR.getErrorId(), exception.getErrorId());
    }

    @Test
    void 수정_저장에는_콘텐츠_oid가_반드시_있어야_한다() {
        when(loggedInfoService.isLogin()).thenReturn(true);
        when(loggedInfoService.loginUser()).thenReturn(userInfo(COMP_OID));

        CmException exception =
                assertThrows(CmException.class, () -> inScope(() -> controller.edit(input(null), null)));

        assertEquals(CmErrorCode.DATA_VALIDATE_ERROR.getErrorId(), exception.getErrorId());
    }

    @Test
    void 수정은_작업중_리비전_oid를_기대값으로_보존한다() {
        when(loggedInfoService.isLogin()).thenReturn(true);
        when(loggedInfoService.loginUser()).thenReturn(userInfo(COMP_OID));
        when(cmsContentGqlService.edit(any()))
                .thenReturn(CmsContent.DTO.builder().oid("content-1").build());

        CmsContent.Input input = input("content-1");
        input.setDraftRevOid("draft-1");

        inScope(() -> controller.edit(input, null));

        ArgumentCaptor<CmsContent.DTO> captor = ArgumentCaptor.forClass(CmsContent.DTO.class);
        verify(cmsContentGqlService).edit(captor.capture());

        assertEquals("draft-1", captor.getValue().getDraftRevOid());
    }

    @Test
    void 수정은_기존_소유자를_심각하지_않도록_위조_소유자를_거부한다() {
        when(loggedInfoService.isLogin()).thenReturn(true);
        when(loggedInfoService.loginUser()).thenReturn(userInfo(COMP_OID));

        CmsContent.Input input = input("content-1");
        input.setOwnerUserOid("owner-forged");

        // 수정 경로에서는 소유자 값을 서버가 보존하므로, 입력의 소유자 값은 무시된다.
        inScope(() -> controller.edit(input, null));

        ArgumentCaptor<CmsContent.DTO> captor = ArgumentCaptor.forClass(CmsContent.DTO.class);
        verify(cmsContentGqlService).edit(captor.capture());

        assertEquals(USER_OID, captor.getValue().getOwnerUserOid());
    }

    @Test
    void 삭제는_회사와_사용자를_서버_소유_값으로_전달한다() {
        when(loggedInfoService.isLogin()).thenReturn(true);
        when(loggedInfoService.loginUser()).thenReturn(userInfo(COMP_OID));
        when(cmsContentGqlService.remove(any()))
                .thenReturn(CmsContent.DTO.builder().oid("content-1").build());

        inScope(() -> controller.remove("content-1", null));

        ArgumentCaptor<CmsContent.DTO> captor = ArgumentCaptor.forClass(CmsContent.DTO.class);
        verify(cmsContentGqlService).remove(captor.capture());

        assertEquals("content-1", captor.getValue().getOid());
        assertEquals(COMP_OID, captor.getValue().getCompOid());
        assertEquals(USER_OID, captor.getValue().getUpdateUser());
    }

    @Test
    void 게이트는_단일_인스턴스를_반환한다() {
        assertNotNull(controller.gateMutation());
        assertEquals(controller.gateMutation(), controller.gateMutation());
    }

    @Test
    void 리뷰_제출은_로그인_사용자와_콘텐츠를_서버_소유_값으로_전달한다() {
        when(loggedInfoService.isLogin()).thenReturn(true);
        when(loggedInfoService.loginUser()).thenReturn(userInfo(COMP_OID));
        when(cmsContentGqlService.submitReview(any(), any()))
                .thenReturn(CmsContent.DTO.builder().oid("content-1").build());

        inScope(() -> controller.submitReview(reviewRequest("content-1", null), null));

        // 회사는 스키마로 구분되므로 위임 인자에는 회사 값이 없다.
        ArgumentCaptor<String> cntCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> reviewerCaptor = ArgumentCaptor.forClass(String.class);
        verify(cmsContentGqlService).submitReview(cntCaptor.capture(), reviewerCaptor.capture());

        assertEquals("content-1", cntCaptor.getValue());
        assertEquals(USER_OID, reviewerCaptor.getValue());
    }

    @Test
    void 리뷰_승인과_반려는_피드백을_그대로_전달한다() {
        when(loggedInfoService.isLogin()).thenReturn(true);
        when(loggedInfoService.loginUser()).thenReturn(userInfo(COMP_OID));
        CmsContent.ReviewTarget target = new CmsContent.ReviewTarget("approval", "draft", 2L);
        when(cmsContentGqlService.approveReview(any(), any(), any(), any()))
                .thenReturn(CmsContent.DTO.builder().oid("content-1").build());
        when(cmsContentGqlService.rejectReview(any(), any(), any(), any()))
                .thenReturn(CmsContent.DTO.builder().oid("content-1").build());

        inScope(() -> controller.approveReview(
                reviewRequest("content-1", "승인합니다").toBuilder()
                        .reviewTarget(target)
                        .build(),
                null));
        inScope(() -> controller.rejectReview(
                reviewRequest("content-1", "제목을 고쳐 주세요").toBuilder()
                        .reviewTarget(target)
                        .build(),
                null));

        ArgumentCaptor<String> approveCaptor = ArgumentCaptor.forClass(String.class);
        verify(cmsContentGqlService).approveReview(any(), any(), approveCaptor.capture(), eq(target));
        assertEquals("승인합니다", approveCaptor.getValue());

        ArgumentCaptor<String> rejectCaptor = ArgumentCaptor.forClass(String.class);
        verify(cmsContentGqlService).rejectReview(any(), any(), rejectCaptor.capture(), eq(target));
        assertEquals("제목을 고쳐 주세요", rejectCaptor.getValue());
    }

    @Test
    void 리뷰_요청이_없으면_거부한다() {
        when(loggedInfoService.isLogin()).thenReturn(true);
        when(loggedInfoService.loginUser()).thenReturn(userInfo(COMP_OID));

        CmException exception =
                assertThrows(CmException.class, () -> inScope(() -> controller.submitReview(null, null)));

        assertEquals(CmErrorCode.DATA_VALIDATE_ERROR.getErrorId(), exception.getErrorId());
        verify(cmsContentGqlService, never()).submitReview(any(), any());
    }

    @Test
    void 리뷰_요청에_콘텐츠_oid가_없으면_거부한다() {
        when(loggedInfoService.isLogin()).thenReturn(true);
        when(loggedInfoService.loginUser()).thenReturn(userInfo(COMP_OID));

        CmException exception = assertThrows(
                CmException.class, () -> inScope(() -> controller.submitReview(reviewRequest(null, null), null)));

        assertEquals(CmErrorCode.DATA_VALIDATE_ERROR.getErrorId(), exception.getErrorId());
        verify(cmsContentGqlService, never()).submitReview(any(), any());
    }

    @Test
    void 리뷰는_로그인하지_않으면_거부한다() {
        when(loggedInfoService.isLogin()).thenReturn(false);

        CmException exception = assertThrows(
                CmException.class,
                () -> inScope(() -> controller.approveReview(reviewRequest("content-1", null), null)));

        assertEquals(CmErrorCode.NOT_LOGIN.getErrorId(), exception.getErrorId());
        verify(cmsContentGqlService, never()).approveReview(any(), any(), any(), any());
    }

    @Test
    void 리뷰_입력에는_서버_소유_값을_담을_수_없다() {
        Set<String> fields = Arrays.stream(CmsContent.ReviewRequest.class.getDeclaredFields())
                .map(Field::getName)
                .collect(Collectors.toSet());

        // 리뷰 처리자와 이전/결과 상태는 서버가 계산한다. 입력 타입에 필드가 없어야 위조할 수 없다.
        assertEquals(Set.of("cntOid", "feedback", "reviewTarget"), fields);
        assertEquals(
                Set.of("approvalOid", "draftRevOid", "version"),
                Arrays.stream(CmsContent.ReviewTarget.class.getDeclaredFields())
                        .map(Field::getName)
                        .collect(Collectors.toSet()));
    }

    /**
     * 로그인 사용자 정보를 만든다.
     *
     * @param compOid 회사 OID
     * @return 로그인 사용자
     */
    private CmUserInfo userInfo(String compOid) {
        return CmUserInfo.builder().oid(USER_OID).compOid(compOid).build();
    }

    /**
     * 요청 컨텍스트를 바인딩한 상태로 작업을 수행한다.
     *
     * @param work 수행할 작업
     */
    private void inScope(Runnable work) {
        CmRequestContext context = new CmRequestContext("request-1", "session-1", COMP_OID, SCHEMA_ID);

        ScopedValue.where(CmScopedHelper.CTX, context).run(work);
    }

    /**
     * 저장 입력을 만든다.
     *
     * @param contentOid 콘텐츠 OID. 최초 저장이면 null
     * @return 저장 입력
     */
    private CmsContent.Input input(String contentOid) {
        return CmsContent.Input.builder()
                .oid(contentOid)
                .cntType("POST")
                .cntTitle("제목")
                .cntBody("본문")
                .build();
    }

    /**
     * 리뷰 요청을 만든다.
     *
     * @param cntOid 대상 콘텐츠 OID
     * @param feedback 리뷰 피드백
     * @return 리뷰 요청
     */
    private CmsContent.ReviewRequest reviewRequest(String cntOid, String feedback) {
        return CmsContent.ReviewRequest.builder()
                .cntOid(cntOid)
                .feedback(feedback)
                .build();
    }
}
