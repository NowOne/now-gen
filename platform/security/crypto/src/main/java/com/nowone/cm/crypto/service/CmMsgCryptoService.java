package com.nowone.cm.crypto.service;

import com.nowone.cm.crypto.msg.MsgDecrypt;
import com.nowone.cm.crypto.msg.MsgEncrypt;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.util.Map;

public interface CmMsgCryptoService {

    /**
     * Publickey로 암호화 된 값을 복호화 한다.
     * @param encValue
     * @param privateKey
     * @return
     */
    byte[] decryptAsym(String encValue, PrivateKey privateKey);

    /**
     * 암호화 한다.
     * dataKey 항상 복제 본을 보내야 한다. 완료후 파기한다.
     * @param dataParams
     * @param dataKey
     * @param publicKey
     * @param isEncKey
     * @param isMac
     * @return
     */
    MsgEncrypt msgEncrypt(
            Map<String, String> dataParams, byte[] dataKey, PublicKey publicKey, boolean isEncKey, boolean isMac);

    /**
     * 복호화 한다.
     * dataKey 항상 복제 본을 보내야 한다. 완료후 파기한다.
     * @param encParams
     * @param dataKey
     * @param privateKey
     * @return
     */
    MsgDecrypt msgDecrypt(Map<String, String> encParams, PrivateKey privateKey);
}
