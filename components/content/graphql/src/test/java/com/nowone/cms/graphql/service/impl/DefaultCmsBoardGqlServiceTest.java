package com.nowone.cms.graphql.service.impl;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cms.cmm.dto.CmsBoard;
import com.nowone.cms.graphql.service.CmsBoardGqlService;
import com.nowone.cms.service.CmsBoardService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * 게시판 GraphQL 서비스가 업무 서비스의 트리 계약 메소드에 위임하는지 검증한다.
 * move · disable · enable 은 업무 서비스가 changeParentOrder · changeUseYn 으로 위임한다.
 */
class DefaultCmsBoardGqlServiceTest {

    private CmsBoardService cmsBoardService;
    private CmsBoardGqlService gqlService;

    private final CmsBoard.DTO result = CmsBoard.DTO.builder().oid("board").build();

    /** 업무 서비스 목을 조립한다. */
    @BeforeEach
    void 준비한다() {
        cmsBoardService = mock(CmsBoardService.class);
        gqlService = new DefaultCmsBoardGqlService(cmsBoardService);
    }

    /** 부모 변경은 업무 서비스의 changeParentOrder 에 위임하고 preOid 를 그대로 전달한다. */
    @Test
    void 부모변경은_트리_계약_메서드에_위임한다() {
        when(cmsBoardService.changeParentOrder("board", "parent", "pre")).thenReturn(result);
        assertSame(result, gqlService.changeParentOrder("board", "parent", "pre"));
        verify(cmsBoardService).changeParentOrder("board", "parent", "pre");
    }

    /** 상태 변경은 업무 서비스의 changeUseYn 에 위임한다. */
    @Test
    void 상태변경은_트리_계약_메서드에_위임한다() {
        for (String useYn : new String[] {"Y", "N"}) {
            when(cmsBoardService.changeUseYn("board", useYn)).thenReturn(result);
            assertSame(result, gqlService.changeUseYn("board", useYn));
            verify(cmsBoardService).changeUseYn("board", useYn);
        }
    }

    /** 잘못된 상태 값은 업무 서비스가 거부하며 예외를 그대로 전달한다. */
    @Test
    void 잘못된_상태값은_업무_서비스의_거부를_전달한다() {
        when(cmsBoardService.changeUseYn("board", "X")).thenThrow(new CmException(CmErrorCode.DATA_VALIDATE_ERROR));
        assertThrows(CmException.class, () -> gqlService.changeUseYn("board", "X"));
    }
}
