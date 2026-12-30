package com.nowone.common.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.nowone.cm.constant.CmParam;
import com.nowone.cm.dto.CmmDTO;
import com.nowone.share.cmm.dto.ShareServerKey;
import com.nowone.share.inter.ShareServerKeyInterService;
import org.junit.jupiter.api.Test;

class AuthenticationBoundaryTest {

    /** 서로 다른 가상 바이트를 넣어 화면용 인코딩이 공개 필드만 선택하고 URL 문자를 변환하는지 확인한다. */
    @Test
    void publicEncodingUsesOnlyPublicField() {
        ShareServerKeyInterService shareServerKeyInterService = mock(ShareServerKeyInterService.class);
        when(shareServerKeyInterService.getEncrypt())
                .thenReturn(ShareServerKey.DTO
                        .builder()
                        .publicKey("-_8")
                        .privateKey("AQI")
                        .build());
        assertThat(new ServerKeyPairInterService(shareServerKeyInterService).publicToBase64())
                .isEqualTo("+/8=");
    }

    /** 현재 인증 제공자의 문자열과 값이 없는 요청은 모의 구현에서 검증 성공으로 처리하지 않는다. */
    @Test
    void placeholderRejectsUnsupportedValues() {
        AlwaysTrueTwoFactorInterService service = new AlwaysTrueTwoFactorInterService();
        CmmDTO.Holder request =
                CmmDTO.Holder.builder().data(CmParam.TWO_FACTOR_VALUE, "sample").build();
        assertThat(service.checkValue(request)).isFalse();
        assertThat(service.checkValue(CmmDTO.Holder.builder().build())).isFalse();
    }
}
