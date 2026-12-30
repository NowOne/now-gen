package com.nowone.common.service.impl;

import com.nowone.cm.constant.CmParam;
import com.nowone.cm.dto.CmmDTO;
import com.nowone.common.inter.TwoFactorInterService;
import org.springframework.stereotype.Service;

/** 기존 문자 배열 호출용 모의 구현이다. 실제 인증은 솔루션이 별도 검증기로 대체한다. */
@Service("alwaysTrueTwoFactorInterService")
public class AlwaysTrueTwoFactorInterService implements TwoFactorInterService {

    @Override
    public boolean checkValue(CmmDTO.Holder request) {
        // 지원하지 않는 요청은 거부하고 인증값을 로그에 남기지 않는다.
        return request.get(CmParam.TWO_FACTOR_VALUE) instanceof char[] value && value.length > 0;
    }

    /**
     * 필요한 경우 구현해 주어야 함
     */
    @Override
    public String getAuthValue(CmmDTO.Holder request) {
        throw new UnsupportedOperationException();
    }
}
