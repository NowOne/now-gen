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

    /** 문자열·문자 배열은 입력만으로 인증할 수 없으므로 빈 요청과 함께 모의 구현에서 거부한다. */
    @Test
    void placeholderRejectsUnsupportedValues() {
        AlwaysTrueTwoFactorInterService service = new AlwaysTrueTwoFactorInterService();
        CmmDTO.Holder request =
                CmmDTO.Holder.builder().data(CmParam.TWO_FACTOR_VALUE, "sample").build();
        assertThat(service.checkValue(request)).isFalse();
        assertThat(service.checkValue(CmmDTO.Holder.builder()
                        .data(CmParam.TWO_FACTOR_VALUE, "sample".toCharArray())
                        .build()))
                .isFalse();
        assertThat(service.checkValue(CmmDTO.Holder.builder().build())).isFalse();
    }
}
