package com.nowone.common.inter;

import com.nowone.cm.dto.CmmDTO;

/**
 * Two factor 인증을 구현한다.
 * Resource(name="${bean.two.factor.service:defaultTwoFactorService}")
 * @author nowone
 *
 */
public interface TwoFactorInterService {

    /**
     * two factor 데이터를 검증한다.
     * @param requestDto
     * @return
     */
    boolean checkValue(CmmDTO.Holder request);

    /**
     * auth value를 생성한다. 유효기간이 있으면 원래값 아니면 새로운 값을 생성하여 보내준다.
     * @param requestDto
     * @return
     */
    String getAuthValue(CmmDTO.Holder request);
}
