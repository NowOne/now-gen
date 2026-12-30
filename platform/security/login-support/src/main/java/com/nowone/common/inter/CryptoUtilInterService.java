package com.nowone.common.inter;

import com.nowone.cm.dto.CharArrayTime;

/**
 * Resource(name="${bean.crypto.util.service:defaultCryptoUtilService}")
 */
public interface CryptoUtilInterService {

    /**
     * browser에서 PKI로 암호화환 데이터를 복호화 한다.
     * @param compOid
     * @param encData
     * @return
     */
    CharArrayTime decryptWebPki(String compOid, String encData);
}
