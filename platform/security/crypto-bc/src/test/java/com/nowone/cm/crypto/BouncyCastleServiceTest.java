package com.nowone.cm.crypto;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.nowone.cm.constant.EncodeType;
import com.nowone.cm.crypto.constant.CryptoEnum;
import com.nowone.cm.crypto.param.CryptoParam;
import com.nowone.cm.crypto.param.CryptoResult;
import com.nowone.cm.crypto.service.CryptoService;
import com.nowone.cm.crypto.service.impl.BouncyCastleCryptoService;
import com.nowone.cm.util.ByteUtil;
import com.nowone.cm.util.StringByteUtil;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.Arrays;
import javax.crypto.Cipher;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import org.bouncycastle.jce.provider.BouncyCastleProvider;
import org.junit.jupiter.api.Test;

public class BouncyCastleServiceTest {

    // 신규 왕복 원문은 테스트에서 정의한 합성 자료다. 기존 고정 벡터의 생성 출처는 미확인이다.

    CryptoService getCryptoService() {
        return new BouncyCastleCryptoService();
    }

    @Test
    public void test_encryptSeed() {

        CryptoService cryptoService = getCryptoService();

        byte[] msgBytes = StringByteUtil.toBytes("abcde");
        byte[] keyBytes =
                cryptoService.getEncryptKey(CryptoEnum.BlockKeyType.SEED_128).getResult();

        byte[] ivBytes = cryptoService.getRandom(16).getResult();

        byte[] keyBytes1 = ByteUtil.copy(keyBytes);
        byte[] ivBytes1 = ByteUtil.copy(ivBytes);

        CryptoParam encParam = CryptoParam.builder()
                .algo(CryptoEnum.BLOCK_SEED_CBC_PKCS5)
                .msgBytes(msgBytes)
                .keyBytes(keyBytes)
                .ivBytes(ivBytes)
                .build();

        CryptoResult encCryptoResult = cryptoService.encrypt(encParam);
        assertIndependentCbc("SEED", keyBytes1, ivBytes1, encCryptoResult.getResult());

        CryptoParam decParam = CryptoParam.builder()
                .algo(CryptoEnum.BLOCK_SEED_CBC_PKCS5)
                .encMsgBytes(encCryptoResult.getResult())
                .keyBytes(keyBytes1)
                .ivBytes(ivBytes1)
                .build();

        CryptoResult decCryptoResult = cryptoService.decrypt(decParam);

        // 실패 진단에 원문이나 키를 포함하지 않고 정상·오답 구별을 함께 검사한다.
        assertTrue("abcde".equals(decCryptoResult.toStr(EncodeType.NONE)), "SEED 왕복 원문 일치");
        assertFalse("wrong".equals(decCryptoResult.toStr(EncodeType.NONE)), "SEED 오답 거부");
    }

    @Test
    public void test_encryptAria() {

        CryptoService cryptoService = getCryptoService();

        byte[] msgBytes = StringByteUtil.toBytes("abcde");
        byte[] keyBytes =
                cryptoService.getEncryptKey(CryptoEnum.BlockKeyType.ARIA_256).getResult();
        byte[] ivBytes = cryptoService.getRandom(16).getResult();

        byte[] keyBytes1 = ByteUtil.copy(keyBytes);
        byte[] ivBytes1 = ByteUtil.copy(ivBytes);

        CryptoParam encParam = CryptoParam.builder()
                .algo(CryptoEnum.BLOCK_ARIA_CBC_PKCS5)
                .msgBytes(msgBytes)
                .keyBytes(keyBytes)
                .ivBytes(ivBytes)
                .build();

        CryptoResult encCryptoResult = cryptoService.encrypt(encParam);
        assertIndependentCbc("ARIA", keyBytes1, ivBytes1, encCryptoResult.getResult());

        CryptoParam decParam = CryptoParam.builder()
                .algo(CryptoEnum.BLOCK_ARIA_CBC_PKCS5)
                .encMsgBytes(encCryptoResult.getResult())
                .keyBytes(keyBytes1)
                .ivBytes(ivBytes1)
                .build();

        CryptoResult decCryptoResult = cryptoService.decrypt(decParam);

        assertTrue("abcde".equals(decCryptoResult.toStr(EncodeType.NONE)), "ARIA 왕복 원문 일치");
        assertFalse("wrong".equals(decCryptoResult.toStr(EncodeType.NONE)), "ARIA 오답 거부");

        /*
        key:crxv27GynwwIKMQ9zxysn3N/gbUEttgVcgegsxHALVM=
        		iv:PQYlR9Q3mvkU+NdO1v/ygg==
        		enc:S/43W3FMSoK8vqjE7uv/Bg==
        */

    }

    @Test
    public void test_decryptAriaString() {

        CryptoService cryptoService = getCryptoService();

        String msg = "abcde";
        String key = "crxv27GynwwIKMQ9zxysn3N/gbUEttgVcgegsxHALVM=";
        String iv = "PQYlR9Q3mvkU+NdO1v/ygg==";
        String encMsg = "S/43W3FMSoK8vqjE7uv/Bg==";

        CryptoParam decParam = CryptoParam.builder()
                .algo(CryptoEnum.BLOCK_ARIA_CBC_PKCS5)
                .encMsg(encMsg)
                .encMsgEncode(EncodeType.BASE64)
                .keyEncode(EncodeType.BASE64)
                .key(key)
                .iv(iv)
                .build();

        CryptoResult decCryptoResult = cryptoService.decrypt(decParam);

        String decMsg = decCryptoResult.toStr(EncodeType.NONE);
        assertTrue(msg.equals(decMsg), "ARIA 기존 벡터 원문 일치");
        assertFalse("wrong".equals(decMsg), "ARIA 기존 벡터 오답 거부");
    }

    @Test
    public void test_decryptAESString() {

        CryptoService cryptoService = getCryptoService();

        String msg = "abc한글";
        String key = "Vq5CrKDKoK+cJrgetEz8wJEAX1vAJRqpAnffFMkYXC0=";
        // String iv = "PQYlR9Q3mvkU+NdO1v/ygg==";
        String encMsg = "vX1rpBt3yvXTmLbB9ApIcA==";

        CryptoParam decParam = CryptoParam.builder()
                .algo(CryptoEnum.BLOCK_AES_CBC_PKCS5)
                .encMsg(encMsg)
                .encMsgEncode(EncodeType.BASE64)
                .keyEncode(EncodeType.BASE64)
                .key(key)
                // .iv(iv)
                .build();

        CryptoResult decCryptoResult = cryptoService.decrypt(decParam);

        String decMsg = decCryptoResult.toStr(EncodeType.NONE);
        assertTrue(msg.equals(decMsg), "AES 기존 벡터 원문 일치");
        assertFalse("wrong".equals(decMsg), "AES 기존 벡터 오답 거부");
    }
    /**
     * 동일 제공자의 독립 JCA 호출과 lightweight 경로를 교차 비교한다.
     * 다른 암호 구현체 검증이라고 주장하지 않으며 전역 provider 등록도 하지 않는다.
     */
    private void assertIndependentCbc(String algorithm, byte[] key, byte[] iv, byte[] actual) {
        try {
            Cipher cipher = Cipher.getInstance(algorithm + "/CBC/PKCS7Padding", new BouncyCastleProvider());
            cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(key, algorithm), new IvParameterSpec(iv));
            byte[] independentlyEncrypted = cipher.doFinal("abcde".getBytes(StandardCharsets.UTF_8));
            assertTrue(Arrays.equals(independentlyEncrypted, actual), "독립 CBC 암호문 일치");
        } catch (GeneralSecurityException ignored) {
            throw new IllegalStateException("독립 CBC 검증 준비 실패");
        }
    }
}
