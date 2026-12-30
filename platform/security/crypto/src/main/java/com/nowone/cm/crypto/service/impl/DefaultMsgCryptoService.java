package com.nowone.cm.crypto.service.impl;

import com.nowone.cm.constant.CmParam;
import com.nowone.cm.constant.EncodeType;
import com.nowone.cm.crypto.constant.CryptoEnum;
import com.nowone.cm.crypto.key.PasswdKey;
import com.nowone.cm.crypto.key.impl.DefaultPasswdKey;
import com.nowone.cm.crypto.msg.MsgDecrypt;
import com.nowone.cm.crypto.msg.MsgEncrypt;
import com.nowone.cm.crypto.param.CryptoResult;
import com.nowone.cm.crypto.param.PkiCryptoParam;
import com.nowone.cm.crypto.service.CmMsgCryptoService;
import com.nowone.cm.crypto.service.CryptoService;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.util.ByteUtil;
import com.nowone.cm.util.ClrUtil;
import java.security.GeneralSecurityException;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.util.Map;
import javax.crypto.SecretKey;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public class DefaultMsgCryptoService implements CmMsgCryptoService {

    private CryptoService cryptoService;

    /** encrypt algorithem */
    protected String blockAlgo = CryptoEnum.BLOCK_ARIA_GCM_NOPAD;

    /** Mac 알고리즘 */
    protected String macAlgo = CryptoEnum.MAC_SHA256;

    /** PKI 알고리즘 */
    protected String pkiAlgo = CryptoEnum.PKI_RSA_ECB_OAEP_SHA256;

    /** byte 문자열 인코딩 */
    private EncodeType encoding = EncodeType.BASE64URL;

    private static final String PBKDF2_ALGO = "PBKDF2WithHmacSHA256";
    private static final int PBKDF2_ITERATIONS = 600_000;
    private static final int PBKDF2_KEY_BITS = 256;

    public DefaultMsgCryptoService(CryptoService cryptoService) {
        this.cryptoService = cryptoService;
    }

    public DefaultMsgCryptoService(
            CryptoService cryptoService, String blockAlgo, String macAlgo, String pkiAlgo, EncodeType encoding) {
        this.cryptoService = cryptoService;

        if (blockAlgo != null) this.blockAlgo = blockAlgo;
        if (macAlgo != null) this.macAlgo = macAlgo;
        if (pkiAlgo != null) this.pkiAlgo = pkiAlgo;
        if (encoding != null) this.encoding = encoding;
    }

    public PasswdKey getPBKDF2(byte[] bytes, byte[] salt) {

        char[] kssChars = null;
        PBEKeySpec spec = null;
        SecretKey tmp = null;
        try {
            if (salt == null) salt = new byte[16];
            kssChars = ByteUtil.bytesToChars(bytes, true);
            spec = new PBEKeySpec(kssChars, salt, PBKDF2_ITERATIONS, PBKDF2_KEY_BITS);
            SecretKeyFactory factory = SecretKeyFactory.getInstance(PBKDF2_ALGO);
            tmp = factory.generateSecret(spec);
            return new DefaultPasswdKey(tmp.getEncoded());
        } catch (GeneralSecurityException e) {
            throw new CmException(e);
        } finally {
            if (tmp != null) ClrUtil.clear(tmp.getEncoded());
            ClrUtil.clear(kssChars);
            ClrUtil.clear(spec); // PBEKeySpec 자체 정리
        }
    }

    /**
     * public key 암호화 되어 있는 값을 복호화 한다.
     * @param encKey
     * @return
     */
    public byte[] decryptAsym(String encValue, PrivateKey privateKey) {
        CryptoResult pkiResult = null;
        PkiCryptoParam pkiParam = null;
        try {
            pkiParam = PkiCryptoParam.builder()
                    .algo(pkiAlgo)
                    .encMsg(encValue)
                    .encMsgEncode(encoding)
                    .privateKey(privateKey)
                    .build();
            pkiResult = cryptoService.decryptPki(pkiParam);
            return pkiResult.getResult();
        } finally {
            if (pkiResult != null) pkiResult.clear();
            if (pkiParam != null) pkiParam.clear();
        }
    }

    @Override
    public MsgEncrypt msgEncrypt(
            Map<String, String> dataParams, byte[] dataKey, PublicKey publicKey, boolean isEncKey, boolean isMac) {
        return MsgEncrypt.builder(cryptoService)
                .paramStringMap(dataParams)
                .dataKey(dataKey)
                .blockAlgo(blockAlgo)
                .macAlgo(macAlgo)
                .encoding(encoding)
                .publicKey(publicKey)
                .isEncKey(isEncKey)
                .isMac(isMac)
                .build();
    }

    @Override
    public MsgDecrypt msgDecrypt(Map<String, String> encParams, PrivateKey privateKey) {
        String encsymka = encParams.get(CmParam.ENC_SYM_KEY); // encsymka 암호화된 sync키
        String encData = encParams.get(CmParam.ENCRYPT_DATA); //  enc_d_a 암호화된 데이타
        String macData = encParams.get(CmParam.ENCRYPT_DATA_MAC); // enc_d_a_m 암호화된 데이타 Mac

        return MsgDecrypt.builder(cryptoService)
                .encDataKey(encsymka)
                .encData(encData)
                .encDataMac(macData)
                .blockAlgo(blockAlgo)
                .macAlgo(macAlgo)
                .encoding(encoding)
                .privateKey(privateKey)
                .build();
    }
}
