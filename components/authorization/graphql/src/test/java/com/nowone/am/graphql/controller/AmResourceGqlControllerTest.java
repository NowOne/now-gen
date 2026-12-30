package com.nowone.am.graphql.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.nowone.am.cmm.dto.AmPermHashList;
import com.nowone.am.cmm.dto.AmResource;
import com.nowone.am.graphql.service.AmResourceGqlService;
import com.nowone.cm.constant.CmConst;
import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.data.search.SearchInput;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.service.LoggedInfoService;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AmResourceGqlControllerTest {

    @Mock
    private AmResourceGqlService amResourceGqlService;

    @Mock
    private LoggedInfoService loggedInfoInterService;

    private AmResourceQueryGqlController queryController;
    private AmResourceMutationGqlController mutationController;

    @BeforeEach
    void setUp() {
        queryController = new AmResourceQueryGqlController(amResourceGqlService, loggedInfoInterService);
        mutationController = new AmResourceMutationGqlController(amResourceGqlService, loggedInfoInterService);
    }

    @Test
    void listPerms_shouldDelegateToService() {
        SearchInput.Param searchInput = new SearchInput.Param();
        List<AmPermHashList.DTO> expected =
                List.of(AmPermHashList.DTO.builder().oid("map-1").build());
        when(amResourceGqlService.listPerms(eq("res-1"), any(SearchParam.class)))
                .thenReturn(expected);

        List<AmPermHashList.DTO> result = queryController.listPerms("res-1", searchInput, null);

        assertSame(expected, result);
        verify(amResourceGqlService).listPerms(eq("res-1"), any(SearchParam.class));
    }

    @Test
    void changeParentOrder_shouldDelegateToService() {
        AmResource.DTO expected = resource("res-1");
        when(amResourceGqlService.changeParentOrder("res-1", "parent-1", "pre-1"))
                .thenReturn(expected);

        AmResource.DTO result = mutationController.changeParentOrder("res-1", "parent-1", "pre-1", null);

        assertSame(expected, result);
        verify(amResourceGqlService).changeParentOrder("res-1", "parent-1", "pre-1");
    }

    @Test
    void changeUseYn_shouldDelegateToService() {
        AmResource.DTO expected = resource("res-1");
        when(amResourceGqlService.changeUseYn("res-1", CmConst.NO)).thenReturn(expected);

        AmResource.DTO result = mutationController.changeUseYn("res-1", CmConst.NO, null);

        assertSame(expected, result);
        verify(amResourceGqlService).changeUseYn("res-1", CmConst.NO);
    }

    @Test
    void addPermList_shouldDelegateToService() {
        List<String> permList = List.of("perm-1", "perm-2");
        AmResource.DTO expected = resource("res-1");
        when(amResourceGqlService.addPermList("res-1", permList)).thenReturn(expected);

        AmResource.DTO result = mutationController.addPermList("res-1", permList, null);

        assertSame(expected, result);
        verify(amResourceGqlService).addPermList("res-1", permList);
    }

    @Test
    void removePerm_shouldDelegateToService() {
        AmResource.DTO expected = resource("res-1");
        when(amResourceGqlService.removePerm("res-1", "perm-1")).thenReturn(expected);

        AmResource.DTO result = mutationController.removePerm("res-1", "perm-1", null);

        assertSame(expected, result);
        verify(amResourceGqlService).removePerm("res-1", "perm-1");
    }

    @Test
    void get_shouldDelegateToInheritedQueryService() {
        AmResource.DTO expected = resource("res-1");
        when(amResourceGqlService.get("res-1")).thenReturn(expected);

        AmResource.DTO result = queryController.get("res-1", null);

        assertSame(expected, result);
        verify(amResourceGqlService).get("res-1");
    }

    /** 요청 회사와 다른 입력을 보내도 등록 DTO에는 요청 회사와 입력한 리소스 정보가 담겨야 한다. */
    @Test
    void add_shouldConvertInputAndDelegateToInheritedMutationService() {
        AmResource.Input input =
                AmResource.Input.builder().oid("res-1").resName("Resource 1").build();
        input.setCompOid("client-company");
        CmRequestContext context = new CmRequestContext("request", "session", "request-company");
        AmResource.DTO expected = resource("res-1");
        when(amResourceGqlService.add(any(AmResource.DTO.class))).thenReturn(expected);

        AmResource.DTO result =
                ScopedValue.where(CmScopedHelper.CTX, context).call(() -> mutationController.add(input, null));

        assertSame(expected, result);
        ArgumentCaptor<AmResource.DTO> captor = ArgumentCaptor.forClass(AmResource.DTO.class);
        verify(amResourceGqlService).add(captor.capture());
        AmResource.DTO saved = captor.getValue();
        assertEquals("res-1", saved.getOid());
        assertEquals("Resource 1", saved.getResName());
        assertEquals("request-company", saved.getCompOid());
    }

    private AmResource.DTO resource(String oid) {
        return AmResource.DTO.builder().oid(oid).build();
    }
}
