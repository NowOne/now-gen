package com.nowone.common.service.impl;

import com.nowone.cm.constant.EncodeType;
import com.nowone.cm.crypto.param.CryptoResult;
import com.nowone.cm.crypto.param.PkiCryptoParam;
import com.nowone.cm.crypto.service.CryptoService;
import com.nowone.cm.dto.CharArrayTime;
import com.nowone.cm.util.ByteUtil;
import com.nowone.cm.util.ClrUtil;
import com.nowone.common.inter.CryptoUtilInterService;
import com.nowone.share.cmm.dto.ShareServerKey;
import com.nowone.share.inter.ShareServerKeyInterService;
import java.security.KeyPair;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service("defaultCryptoUtilInterService")
public class DefaultCryptoUtilInterService implements CryptoUtilInterService {

    protected final String webPkiAlgo; // CryptoEnum.PKI_RSA_ECB_OAEP_SHA256;

    protected final CryptoService cryptoService;

    protected final ShareServerKeyInterService shareServerKeyService;

    public DefaultCryptoUtilInterService(
            CryptoService cryptoService,
            ShareServerKeyInterService shareServerKeyService,
            @Value("${web.pki.algo:RSA_ECB_OAEP_SHA256}") String webPkiAlgo) {
        this.cryptoService = cryptoService;
        this.shareServerKeyService = shareServerKeyService;

        this.webPkiAlgo = webPkiAlgo;
    }

    public CharArrayTime decryptWebPki(String compOid, String encData) {

        ShareServerKey.DTO serverKeyDTO = shareServerKeyService.getEncrypt();
        KeyPair keyPair = shareServerKeyService.toKeyPair(serverKeyDTO);

        PkiCryptoParam param = PkiCryptoParam.builder()
                .algo(webPkiAlgo)
                .privateKey(keyPair.getPrivate())
                .encMsg(encData)
                .encMsgEncode(EncodeType.BASE64)
                .build();

        CryptoResult cResult = cryptoService.decryptPki(param);

        byte[] decBytes = cResult.getResult();

        cResult.clear();

        char[] cArray = null;
        try {
            cArray = ByteUtil.bytesToChars(decBytes, true);

            return ByteUtil.splitTime(cArray, ',');
        } finally {
            ClrUtil.clear(decBytes);
            ClrUtil.clear(cArray);
        }
    }
}
