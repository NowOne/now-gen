package com.nowone.common.service.impl;

import com.nowone.cm.dto.CmmDTO;
import com.nowone.common.inter.TwoFactorInterService;
import org.springframework.stereotype.Service;

/** 기존 빈 이름과 호출 계약을 유지한다. 제공자가 없는 경우 입력값만으로 인증하지 않는다. */
@Service("alwaysTrueTwoFactorInterService")
public class AlwaysTrueTwoFactorInterService implements TwoFactorInterService {

    @Override
    public boolean checkValue(CmmDTO.Holder request) {
        return false;
    }

    /**
     * 필요한 경우 구현해 주어야 함
     */
    @Override
    public String getAuthValue(CmmDTO.Holder request) {
        throw new UnsupportedOperationException();
    }
}
