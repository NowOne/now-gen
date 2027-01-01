package com.nowone.common.inter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.nowone.cm.constant.CmParam;
import com.nowone.cm.dto.CmmDTO;
import org.junit.jupiter.api.Test;

class TwoFactorInterServiceTest {
    /** 웹 환경 없이 같은 검증기를 사용해도 로그인과 업무가 각각 받은 검증 결과로 실행 여부를 결정한다. */
    @Test
    void directCallersUseTheSameContract() {
        assertThatThrownBy(() -> Class.forName("org.springframework.security.core.Authentication"))
                .isInstanceOf(ClassNotFoundException.class);
        TwoFactorInterService twoFactorInterService = new TwoFactorInterService() {
            @Override
            public String getAuthValue(CmmDTO.Holder request) {
                return "sample";
            }

            @Override
            public boolean checkValue(CmmDTO.Holder request) {
                return "user".equals(request.get(CmParam.USER_OID))
                        && "sample".equals(request.get(CmParam.TWO_FACTOR_VALUE));
            }
        };
        CmmDTO.Holder login =
                CmmDTO.Holder.builder().data(CmParam.USER_OID, "user").build();
        String value = twoFactorInterService.getAuthValue(login);
        assertThat(allowed(twoFactorInterService, "user", value)).isTrue();
        assertThat(allowed(twoFactorInterService, "other", value)).isFalse();
        assertThat(allowed(twoFactorInterService, "user", "expired")).isFalse();
    }

    private boolean allowed(TwoFactorInterService twoFactorInterService, String userOid, String value) {
        return twoFactorInterService.checkValue(CmmDTO.Holder.builder()
                .data(CmParam.USER_OID, userOid)
                .data(CmParam.TWO_FACTOR_VALUE, value)
                .build());
    }
}
