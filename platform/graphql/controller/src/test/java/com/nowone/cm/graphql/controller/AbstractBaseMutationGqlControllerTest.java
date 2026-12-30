package com.nowone.cm.graphql.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.dto.CmmDTO;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.service.LoggedInfoService;
import org.junit.jupiter.api.Test;

class AbstractBaseMutationGqlControllerTest {
    private final LoggedInfoService login = mock(LoggedInfoService.class);
    private final AbstractBaseMutationGqlController<CmmDTO.DTO, CmmDTO.Input, String> controller =
            new AbstractBaseMutationGqlController<>(null, login) {
                @Override
                protected CmmDTO.DTO inputToDTO(CmmDTO.Input input) {
                    applyAuditUser(input);
                    return CmmDTO.DTO
                            .builder()
                            .insertUser(input.getInsertUser())
                            .updateUser(input.getUpdateUser())
                            .build();
                }

                @Override
                protected CmmDTO.DTO idToDTO(String id) {
                    return CmmDTO.DTO
                            .builder()
                            .oid(id)
                            .updateUser(loginUserOid())
                            .build();
                }
            };

    /** 입력 회사가 달라도 요청 회사를 사용하고 필수 회사가 누락되면 기존 식별자와 오류 인자를 유지한다. */
    @Test
    void bindsOnlyRequestCompany() {
        CmmDTO.Input input = new CmmDTO.Input();
        input.setCompOid("other");
        CmException unbound = assertThrows(CmException.class, () -> controller.processInput(input));
        assertThat(unbound.getErrorId()).isEqualTo(CmErrorCode.NULL_ERROR.getErrorId());
        assertThat(unbound.getMsgArgs()).containsExactly("CmRequestContext.compOid");
        assertThat(input.getCompOid()).isEqualTo("other");
        ScopedValue.where(CmScopedHelper.CTX, new CmRequestContext("r", "s", "company"))
                .run(() -> controller.processInput(input));
        assertThat(input.getCompOid()).isEqualTo("company");
        ScopedValue.where(CmScopedHelper.CTX, new CmRequestContext("r", "s", null))
                .run(() -> {
                    CmException error = assertThrows(CmException.class, () -> controller.processInput(input));
                    assertThat(error.getErrorId()).isEqualTo(CmErrorCode.NULL_ERROR.getErrorId());
                    assertThat(error.getMsgArgs()).containsExactly("CmRequestContext.compOid");
                });
    }

    @Test
    void preservesProvidedFieldsAndUsesOneLookupPerConversion() {
        CmUserInfo user = mock(CmUserInfo.class);
        when(login.loginUser()).thenReturn(user);
        when(user.getOid()).thenReturn("actor");

        var dto = controller.inputToDTO(
                CmmDTO.Input.builder().insertUser("original").build());
        assertThat(dto.getInsertUser()).isEqualTo("original");
        assertThat(dto.getUpdateUser()).isEqualTo("actor");
        var second = controller.inputToDTO(
                CmmDTO.Input.builder().updateUser("custom").build());
        assertThat(second.getInsertUser()).isEqualTo("actor");
        assertThat(second.getUpdateUser()).isEqualTo("custom");
        assertThat(controller.idToDTO("id").getUpdateUser()).isEqualTo("actor");
        verify(login, times(3)).loginUser();
    }

    @Test
    void anonymousInputHasNoInventedAuditIdentity() {
        var dto = controller.inputToDTO(new CmmDTO.Input());
        assertThat(dto.getInsertUser()).isNull();
        assertThat(dto.getUpdateUser()).isNull();
        assertThat(controller.idToDTO("id").getUpdateUser()).isNull();
    }
}
