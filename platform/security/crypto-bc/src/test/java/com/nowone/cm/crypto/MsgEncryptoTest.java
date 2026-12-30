package com.nowone.cm.crypto;

import com.nowone.cm.constant.CmParam;
import com.nowone.cm.constant.EncodeType;
import com.nowone.cm.crypto.constant.CryptoEnum;
import com.nowone.cm.crypto.key.InitKeyService;
import com.nowone.cm.crypto.key.StaticKey;
import com.nowone.cm.crypto.key.impl.PropertyStaticKey;
import com.nowone.cm.crypto.key.impl.SecretInitKeyService;
import com.nowone.cm.crypto.msg.MsgDecrypt;
import com.nowone.cm.crypto.msg.MsgEncrypt;
import com.nowone.cm.crypto.param.CryptoResult;
import com.nowone.cm.crypto.service.CryptoService;
import com.nowone.cm.crypto.service.KeyPairCryptor;
import com.nowone.cm.crypto.service.StaticKeyCryptor;
import com.nowone.cm.crypto.service.impl.BouncyCastleCryptoService;
import com.nowone.cm.crypto.service.impl.DefaultKeyPairCryptor;
import com.nowone.cm.crypto.service.impl.DefaultStaticKeyCryptor;
import com.nowone.cm.util.json.JsonUtil;
import java.security.KeyPair;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

public class MsgEncryptoTest {

    protected CryptoService cryptoService = new BouncyCastleCryptoService();

    CryptoService getCryptoService() {
        return cryptoService;
    }

    StaticKey getStaticKey() {

        String bdskisv = "d46f117dcd09a9898b24ac58d6c30448";
        String yeksthash =
                "387073deb5cdb9e4b994bfcd7aacec49bc0d6ee8d187951294b5c94e456477b7cb21.59cfea8f811bad4fbc4dc413eeaae4c67e16e6c26455d006169d9f94435ff6c825d1d9d0be0e2e0b54b0fa9aa56e";

        CryptoService cryptoService = getCryptoService();
        // 초기 저장소의 고정 자료만 역사적 CBC/SHA512 프로필로 읽는다.
        // 현행 제품 기본 SHA256은 유지하며 이 테스트가 운영 자료 호환을 보장하지는 않는다.
        InitKeyService initKeyService = new SecretInitKeyService(
                cryptoService, bdskisv, CryptoEnum.BlockType.ARIA_CBC_PKCS5, CryptoEnum.HashType.SHA512);

        byte[] resultByte = initKeyService.decrypt(yeksthash);

        String alg = CryptoEnum.BLOCK_ARIA_CBC_PKCS5;
        return new PropertyStaticKey(alg, resultByte);
    }

    /**
     * 암호화된 publickey privatekey를 복호화
     *
     */
    KeyPair decreptKeyPair() {

        CryptoService cryptoService = getCryptoService();
        StaticKey staticKey = getStaticKey();
        StaticKeyCryptor staticKeyEncryptor = new DefaultStaticKeyCryptor(cryptoService, staticKey);

        KeyPairCryptor pairKeyEncryptor = new DefaultKeyPairCryptor(staticKeyEncryptor);

        String encPublicKey =
                "MIIBIjANBgkqhkiG9w0BAQEFAAOCAQ8AMIIBCgKCAQEAld3iVV1qKjd_V2C9jDMFBTP-abxNeBLDLbYOMXdvSSkscZEgbMbQhQBhCaSpY6df0AuAzp098bAQqLEkbz7RxvrA8fMHMXkeMUfc-eTLrB-TwhlmBkHII6YsgedYZ6RmGUgth35mHU5VseKV-K8BIhtKBZUyKh4cSMEBkcyVfBScVbL9GcxD-4gA-NHRL2JKo46eWQ9_S_DLijbuusiVsXSiUM1zn432wKvRheZpRZe_n4JHKSFR0mA3HB0Fy8SzXReZ2cDz5kiSr62__mcYJSAq-SVTgo0aTVZtY0-iR9hloxXBDiJayWV8uAyv8RdjB1d4qbg4ANQLDG5-y6hnvwIDAQAB";
        String encPrivateKey =
                "GjhzWC8hTk9cCYF8ZAiHQPKHu1gGAun-VDDQFeYgCydyISFfA6g2eMSmDTBhgttN7wOKNgJ_S3FtfFzoKo5_RnbdXonoYn-LgqaYlCWrkU3-mWFGSYDQL2vxEzg_6VNtkENA20Umqv_cH0GhT-Ys369cm92_D1oVZxY88LUzrlZ3puZnojEB8Oo9tJk-3hmT3XLukq2239eTvS1-7Vn2_8hef-OC_PPbODeDkaTsku7wtBtqodtrJUinByDw78Sfdp85RHcKYQqwmawiO_b7mo9bJF_b2tNTKT2ZAJGEqI6UcIt66KL_El1_e3vFDrXVUHOBWn1H_Kb36Pp46iy7eSlG937q1ICKI43DkzuC1MSSD2Ta7bqXpyomIHlEAbgAM6eRFdwJdane6xj1_apElwQNX8SDTaDZPih931tdGHjFeUhCcAx0lJBontuvOPQqo8l75yvO3ZUNeI2EXow5cr92Nad3HZ0EFnj3WR5pFGmcXeE-g7vQFTrQRLdHEyFgXmvZqbHT_9A6FgnkvGzEHZ_taA-aIRJRopBvOUQYPb4mXBtBHzkuY_EUaH_pIKKpdgN2_QpTKKm4YTq-lRlGKILwB3HSOON9YT4W9f0roh7EhXGsRqwVzwX_n2p0DWq_6dd-8aMS-EIqJ4yhl9YIW1AFpiDIng3RbMuRPAPlZ-5Gch_VxO1E0RRAFqdy1Nq7APyqHeNNCliEoeLuML0tKubWQsCfkRBxp5oipIHuZ9--rxDjIC2ovkOvEwx6hL4Ypu6yh5L0rLo5HXtzG9XyABJ__ColUCwZsq2RHPr6FqDGParbgVnbr6RtPJRI6PTYebv4svzVCSMGdSX_2DenKbcTjiFIgsvdkmK1HpPBVNHUUGkkpj75gvHL5QJDVCZgLllUeddgspr8Kz6k9YpneKdUFqnwlVHfS1_1JWnm0p2omgtaCxDJpXbut7kGHZic6MKO58iZlUbahX5ZqkBCO-s1hBl1Y0Kh-P_oCr0bnCZvfQ2IiAA6SgI9F4duPxWUjXEYXW9AgfouRH7KY04Yl33VffjUvwaTkq_zBFvNzRISzjZR0UwgWK5jXGUhq_8mzhj0P_213eKkB3JQFijlUhz-LxhBDt6G7k45LrjZUbm2ZpYm0JTLfah5bE99g-Q1tI1zmszdfCzqui0VLirAKIOWkl-FpfpoTFraOv90TQx_nWpeRvC-0hJlQvO-MotNAbHb633pbM-qtWOHzfxyKGqP7tz4sagnRPlNP4OL4mteg3LqyPMoRR8dktdsKlNlr_6Cz1AG2i-zvKAbF-twpKGr7F02rmNhKjswFjkr5USTa1hBUOHSAd0HtovFUbJUONIBBvgdgHdF5LpdiLyd72KI-O97PcOD6a8MRCoJZlwA1n5-nX2VuWb53AVzDZFUAd1ZRinOg8UKLSm12aN2ddtumlm3KKSwrChfo4bgW3Xu-Up9cK-bSsdpehPFMHffpQAoiP9OV5KcZZucQ0RvW3QKJ2ryV8P-sZ6Zj4JINMv9GiWAga_l3DHNCMQzfD79UJKzk1gXTmE7hZbEVaKaRyKCtlzUQx6UBizgY5knXqbBXQjHfZTtMoXszuhqns4I0V9mPCIbpnVvBMFtg95GNWNJYQeWOurr6zQMm3jpBOw";

        return pairKeyEncryptor.toKeyPair(encPublicKey, encPrivateKey);
    }

    byte[] getSyncKey() {
        CryptoService cryptoService = getCryptoService();

        CryptoResult cryptoResult = null;
        try {
            cryptoResult = cryptoService.getEncryptKey();

            return cryptoResult.getResult();
        } finally {
            cryptoResult.clear();
        }
    }

    Map<String, String> encryptWithSyncKey(Map<String, String> dataMap, byte[] syncKeyBytes, PublicKey publicKey) {

        MsgEncrypt msgEncrypt = null;
        try {
            msgEncrypt = MsgEncrypt.builder(cryptoService)
                    .paramStringMap(dataMap)
                    .dataKey(syncKeyBytes)
                    .blockAlgo(CryptoEnum.BLOCK_ARIA_CBC_PKCS5)
                    .macAlgo(CryptoEnum.MAC_SHA512)
                    .encoding(EncodeType.BASE64URL)
                    .publicKey(publicKey)
                    .isEncKey(true)
                    .build();

            return msgEncrypt.encrypt();
        } finally {
            if (msgEncrypt != null) msgEncrypt.clear();
        }
    }

    Map<String, String> decryptWithSyncKey(Map<String, String> encParams, PrivateKey privateKey) {
        String encsymka = encParams.get(CmParam.ENC_SYM_KEY); // encsymka 암호화된 sync키
        String encData = encParams.get(CmParam.ENCRYPT_DATA); //  enc_d_a 암호화된 데이타
        String macData = encParams.get(CmParam.ENCRYPT_DATA_MAC); // enc_d_a_m 암호화된 데이타 Mac

        MsgDecrypt msgDecrypt = null;
        try {
            msgDecrypt = MsgDecrypt.builder(cryptoService)
                    .encDataKey(encsymka)
                    .encData(encData)
                    .blockAlgo(CryptoEnum.BLOCK_ARIA_CBC_PKCS5)
                    .macAlgo(CryptoEnum.MAC_SHA512)
                    .encoding(EncodeType.BASE64URL)
                    .privateKey(privateKey)
                    .encDataMac(macData)
                    .build();

            return msgDecrypt.decrypt();
        } finally {
            if (msgDecrypt != null) msgDecrypt.clear();
        }
    }

    @Test
    public void test_crypto() {

        KeyPair keyPair = decreptKeyPair();

        byte[] syncKeyBytes = getSyncKey();

        Map<String, String> dataMap = new HashMap<>();
        dataMap.put("test", "test123");

        String jsonData = JsonUtil.objectToString(dataMap);

        // 출처 미확인 기존 키 fixture는 그대로 보존하며 업무 원문·봉투는 출력하지 않는다.

        Map<String, String> encParams = encryptWithSyncKey(dataMap, syncKeyBytes, keyPair.getPublic());

        Map<String, String> decParams = decryptWithSyncKey(encParams, keyPair.getPrivate());
        // builder의 paramStringMap은 값을 복사하고 자동 metadata를 추가하지 않는다.
        // JSON 문자열 맵의 모든 업무 값과 키 집합을 원본과 비교하며 원문을 진단에 넣지 않는다.
        org.junit.jupiter.api.Assertions.assertTrue(dataMap.equals(decParams), "메시지 전체 업무 값 보존");
        Map<String, String> wrongExpected = new HashMap<>(dataMap);
        wrongExpected.put("test", "different-synthetic-value");
        org.junit.jupiter.api.Assertions.assertFalse(wrongExpected.equals(decParams), "메시지의 다른 기대 업무 값 거부");
    }
}
