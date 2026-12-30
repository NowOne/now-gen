package com.nowone.cm.crypto;

import com.nowone.cm.constant.EncodeType;
import com.nowone.cm.crypto.constant.CryptoEnum;
import com.nowone.cm.crypto.key.InitKeyService;
import com.nowone.cm.crypto.key.StaticKey;
import com.nowone.cm.crypto.key.impl.PropertyStaticKey;
import com.nowone.cm.crypto.key.impl.SecretInitKeyService;
import com.nowone.cm.crypto.msg.MsgDecrypt;
import com.nowone.cm.crypto.msg.MsgEncrypt;
import com.nowone.cm.crypto.param.CryptoParam;
import com.nowone.cm.crypto.param.CryptoResult;
import com.nowone.cm.crypto.service.CmMsgCryptoService;
import com.nowone.cm.crypto.service.CryptoService;
import com.nowone.cm.crypto.service.KeyPairCryptor;
import com.nowone.cm.crypto.service.StaticKeyCryptor;
import com.nowone.cm.crypto.service.impl.BouncyCastleCryptoService;
import com.nowone.cm.crypto.service.impl.DefaultKeyPairCryptor;
import com.nowone.cm.crypto.service.impl.DefaultMsgCryptoService;
import com.nowone.cm.crypto.service.impl.DefaultStaticKeyCryptor;
import com.nowone.cm.web.http.client.HttpUrlConnService.Result;
import java.io.IOException;
import java.security.KeyPair;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

public class MsgCryptoServiceTest {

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

        KeyPairCryptor keyPairEncryptor = new DefaultKeyPairCryptor(staticKeyEncryptor);

        String encPublicKey =
                "MIIBIjANBgkqhkiG9w0BAQEFAAOCAQ8AMIIBCgKCAQEAld3iVV1qKjd_V2C9jDMFBTP-abxNeBLDLbYOMXdvSSkscZEgbMbQhQBhCaSpY6df0AuAzp098bAQqLEkbz7RxvrA8fMHMXkeMUfc-eTLrB-TwhlmBkHII6YsgedYZ6RmGUgth35mHU5VseKV-K8BIhtKBZUyKh4cSMEBkcyVfBScVbL9GcxD-4gA-NHRL2JKo46eWQ9_S_DLijbuusiVsXSiUM1zn432wKvRheZpRZe_n4JHKSFR0mA3HB0Fy8SzXReZ2cDz5kiSr62__mcYJSAq-SVTgo0aTVZtY0-iR9hloxXBDiJayWV8uAyv8RdjB1d4qbg4ANQLDG5-y6hnvwIDAQAB";
        String encPrivateKey =
                "GjhzWC8hTk9cCYF8ZAiHQPKHu1gGAun-VDDQFeYgCydyISFfA6g2eMSmDTBhgttN7wOKNgJ_S3FtfFzoKo5_RnbdXonoYn-LgqaYlCWrkU3-mWFGSYDQL2vxEzg_6VNtkENA20Umqv_cH0GhT-Ys369cm92_D1oVZxY88LUzrlZ3puZnojEB8Oo9tJk-3hmT3XLukq2239eTvS1-7Vn2_8hef-OC_PPbODeDkaTsku7wtBtqodtrJUinByDw78Sfdp85RHcKYQqwmawiO_b7mo9bJF_b2tNTKT2ZAJGEqI6UcIt66KL_El1_e3vFDrXVUHOBWn1H_Kb36Pp46iy7eSlG937q1ICKI43DkzuC1MSSD2Ta7bqXpyomIHlEAbgAM6eRFdwJdane6xj1_apElwQNX8SDTaDZPih931tdGHjFeUhCcAx0lJBontuvOPQqo8l75yvO3ZUNeI2EXow5cr92Nad3HZ0EFnj3WR5pFGmcXeE-g7vQFTrQRLdHEyFgXmvZqbHT_9A6FgnkvGzEHZ_taA-aIRJRopBvOUQYPb4mXBtBHzkuY_EUaH_pIKKpdgN2_QpTKKm4YTq-lRlGKILwB3HSOON9YT4W9f0roh7EhXGsRqwVzwX_n2p0DWq_6dd-8aMS-EIqJ4yhl9YIW1AFpiDIng3RbMuRPAPlZ-5Gch_VxO1E0RRAFqdy1Nq7APyqHeNNCliEoeLuML0tKubWQsCfkRBxp5oipIHuZ9--rxDjIC2ovkOvEwx6hL4Ypu6yh5L0rLo5HXtzG9XyABJ__ColUCwZsq2RHPr6FqDGParbgVnbr6RtPJRI6PTYebv4svzVCSMGdSX_2DenKbcTjiFIgsvdkmK1HpPBVNHUUGkkpj75gvHL5QJDVCZgLllUeddgspr8Kz6k9YpneKdUFqnwlVHfS1_1JWnm0p2omgtaCxDJpXbut7kGHZic6MKO58iZlUbahX5ZqkBCO-s1hBl1Y0Kh-P_oCr0bnCZvfQ2IiAA6SgI9F4duPxWUjXEYXW9AgfouRH7KY04Yl33VffjUvwaTkq_zBFvNzRISzjZR0UwgWK5jXGUhq_8mzhj0P_213eKkB3JQFijlUhz-LxhBDt6G7k45LrjZUbm2ZpYm0JTLfah5bE99g-Q1tI1zmszdfCzqui0VLirAKIOWkl-FpfpoTFraOv90TQx_nWpeRvC-0hJlQvO-MotNAbHb633pbM-qtWOHzfxyKGqP7tz4sagnRPlNP4OL4mteg3LqyPMoRR8dktdsKlNlr_6Cz1AG2i-zvKAbF-twpKGr7F02rmNhKjswFjkr5USTa1hBUOHSAd0HtovFUbJUONIBBvgdgHdF5LpdiLyd72KI-O97PcOD6a8MRCoJZlwA1n5-nX2VuWb53AVzDZFUAd1ZRinOg8UKLSm12aN2ddtumlm3KKSwrChfo4bgW3Xu-Up9cK-bSsdpehPFMHffpQAoiP9OV5KcZZucQ0RvW3QKJ2ryV8P-sZ6Zj4JINMv9GiWAga_l3DHNCMQzfD79UJKzk1gXTmE7hZbEVaKaRyKCtlzUQx6UBizgY5knXqbBXQjHfZTtMoXszuhqns4I0V9mPCIbpnVvBMFtg95GNWNJYQeWOurr6zQMm3jpBOw";

        return keyPairEncryptor.toKeyPair(encPublicKey, encPrivateKey);
    }

    /**
     * 암호화된 publickey privatekey를 복호화
     *
     */
    KeyPair newEncopryKeyPair() {

        CryptoService cryptoService = getCryptoService();
        StaticKey staticKey = getStaticKey();
        StaticKeyCryptor staticKeyEncryptor = new DefaultStaticKeyCryptor(cryptoService, staticKey);

        KeyPairCryptor pairKeyEncryptor = new DefaultKeyPairCryptor(staticKeyEncryptor);

        KeyPair keyPair = cryptoService.generateKeyPair();

        String encPublicKey = pairKeyEncryptor.toStr(keyPair.getPublic());
        String encPrivateKey = pairKeyEncryptor.toStr(keyPair.getPrivate());

        // 실행 시 생성한 합성 키만 사용하며 키 봉투는 출력하지 않는다.
        org.junit.jupiter.api.Assertions.assertTrue(!encPublicKey.isEmpty() && !encPrivateKey.isEmpty(), "키 봉투 존재");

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

    @Test
    public void test_encDec() {
        CryptoService cryptoService = getCryptoService();
        CmMsgCryptoService msgCryptoService = new DefaultMsgCryptoService(cryptoService);

        byte[] dataKey = null;
        CryptoResult keyCryptoResult = null;
        try {
            CryptoResult cryptoResult = cryptoService.getEncryptKey();
            dataKey = cryptoResult.getResult();
        } finally {
            if (keyCryptoResult != null) {
                keyCryptoResult.clear();
            }
        }

        KeyPair keyPair = decreptKeyPair();

        Map<String, String> dataMap = new HashMap<>();
        dataMap.put("test", "test123");

        Map<String, String> encParams = null;
        MsgEncrypt msgEncrypt = null;
        try {
            msgEncrypt = msgCryptoService.msgEncrypt(dataMap, dataKey.clone(), keyPair.getPublic(), true, true);

            encParams = msgEncrypt.encrypt();

        } finally {
            if (msgEncrypt != null) {
                msgEncrypt.clear();
            }
        }

        MsgDecrypt msgDecrypt = null;
        try {
            msgDecrypt = msgCryptoService.msgDecrypt(encParams, keyPair.getPrivate());

            Map<String, String> decParams = msgDecrypt.decrypt();

            // paramStringMap은 업무 값을 복사하며 encryptPayload는 해당 맵을 그대로 JSON으로 만든다.
            // 이 경로는 생성 시각 등 자동 metadata를 추가하지 않으므로 전체 맵 동등성을 확인한다.
            org.junit.jupiter.api.Assertions.assertTrue(dataMap.equals(decParams), "메시지 전체 업무 값 보존");
            Map<String, String> wrongExpected = new HashMap<>(dataMap);
            wrongExpected.put("test", "different-synthetic-value");
            org.junit.jupiter.api.Assertions.assertFalse(wrongExpected.equals(decParams), "메시지의 다른 기대 업무 값 거부");
        } finally {
            if (msgDecrypt != null) {
                msgDecrypt.clear();
            }
        }
    }

    /**
     * datakey로 암호화 된 데이타를 복호화 한다.
     * @param value
     * @param dataKey
     * @return
     */
    protected String encryptByDataKey(String value, byte[] dataKey) {

        CryptoParam cryptoParam = null;
        CryptoResult cryptoResult = null;
        // CryptoEnum.BlockType blockType = CryptoEnum.BlockType.ARIA_CBC_PKCS5;

        try {

            cryptoParam = CryptoParam.builder()
                    .algo(CryptoEnum.BLOCK_AES_CBC_PKCS5)
                    .msg(value)
                    .msgEncode(EncodeType.NONE)
                    .keyBytes(dataKey)
                    .useIvFromKey(true)
                    .build();

            cryptoResult = cryptoService.encrypt(cryptoParam);

            return cryptoResult.toStr(EncodeType.BASE64URL);

        } finally {
            if (cryptoParam != null) {
                cryptoParam.clear();
            }

            if (cryptoResult != null) {
                cryptoResult.clear();
            }
        }
    }

    protected byte[] genDataKey() {

        CryptoResult keyCryptoResult = null;
        try {
            CryptoResult cryptoResult = cryptoService.getEncryptKey();
            return cryptoResult.getResult();
        } finally {
            if (keyCryptoResult != null) {
                keyCryptoResult.clear();
            }
        }
    }

    /**
     * data 암호화
     * @param dataMap
     * @return
     */
    protected MsgEncrypt genMsgEncrypt(Map<String, String> dataMap, byte[] dataKey, KeyPair keyPair) {
        CryptoService cryptoService = getCryptoService();
        CmMsgCryptoService msgCryptoService = new DefaultMsgCryptoService(cryptoService);

        return msgCryptoService.msgEncrypt(dataMap, dataKey.clone(), keyPair.getPublic(), true, true);
    }

    /**
     * data 암호화
     * @param dataMap
     * @return
     */
    protected MsgDecrypt genMsgDecrypt(Map<String, String> dataMap, KeyPair keyPair) {
        CryptoService cryptoService = getCryptoService();
        CmMsgCryptoService msgCryptoService = new DefaultMsgCryptoService(cryptoService);

        return msgCryptoService.msgDecrypt(dataMap, keyPair.getPrivate());
    }

    /** 실제 HTTP 없이 설정 누락과 응답 오류가 모두 비노출 실패가 되는지 확인한다. */
    @Test
    public void ssoManualGuardAndResponseContract() {
        Map<String, String> settings = new HashMap<>();
        int[] calls = {0};
        MsgCryptoSsoManualIntegrationTest.SsoTransport fake = request -> {
            calls[0]++;
            return new Result(200, "{\"enc_d_a\":\"synthetic\"}");
        };
        assertSafeSsoFailure(() -> MsgCryptoSsoManualIntegrationTest.exchange(
                settings, new String[] {"NOW_CRYPTO_SSO_CLIENT_ID"}, null, fake, value -> true));
        org.junit.jupiter.api.Assertions.assertTrue(calls[0] == 0, "설정 누락 시 통신 금지");
        settings.put("NOW_CRYPTO_SSO_OPT_IN", "true");
        assertSafeSsoFailure(() -> MsgCryptoSsoManualIntegrationTest.exchange(
                settings, new String[] {"NOW_CRYPTO_SSO_CLIENT_ID"}, null, fake, value -> true));
        org.junit.jupiter.api.Assertions.assertTrue(calls[0] == 0, "필수 설정 누락 시 통신 금지");
        settings.put("NOW_CRYPTO_SSO_CLIENT_ID", "synthetic-client");
        MsgCryptoSsoManualIntegrationTest.exchange(
                settings, new String[] {"NOW_CRYPTO_SSO_CLIENT_ID"}, null, fake, value -> "synthetic".equals(value));
        // 복호 콜백을 성공으로 고정하여 HTTP·본문 경계 자체가 오류를 거부하는지 확인한다.
        for (Result response : new Result[] {
            null,
            new Result(503, "{\"enc_d_a\":\"synthetic\"}"),
            new Result(200, ""),
            new Result(200, "{}"),
            new Result(200, "{")
        }) {
            assertSafeSsoFailure(() -> MsgCryptoSsoManualIntegrationTest.exchange(
                    settings, new String[] {"NOW_CRYPTO_SSO_CLIENT_ID"}, null, request -> response, value -> true));
        }
        // 정상 HTTP·봉투를 제공하고 복호 불일치만 독립적으로 거부하는지 검사한다.
        assertSafeSsoFailure(() -> MsgCryptoSsoManualIntegrationTest.exchange(
                settings,
                new String[] {"NOW_CRYPTO_SSO_CLIENT_ID"},
                null,
                request -> new Result(200, "{\"enc_d_a\":\"synthetic\"}"),
                value -> false));
        assertSafeSsoFailure(() -> MsgCryptoSsoManualIntegrationTest.exchange(
                settings,
                new String[] {"NOW_CRYPTO_SSO_CLIENT_ID"},
                null,
                request -> {
                    throw new IOException("synthetic-private-location");
                },
                value -> true));

        // 합성 설정과 암호화 완료 봉투 대역을 실제 token 요청 생성 경로에 전달한다.
        // transport를 대체하므로 이 URL에는 연결하지 않는다.
        Map<String, String> tokenSettings = new HashMap<>();
        tokenSettings.put("NOW_CRYPTO_SSO_OPT_IN", "true");
        for (String name : new String[] {
            "NOW_CRYPTO_SSO_CLIENT_ID", "NOW_CRYPTO_SSO_CLIENT_SECRET",
            "NOW_CRYPTO_SSO_INIT_KEY", "NOW_CRYPTO_SSO_ENCRYPTED_STATIC_KEY",
            "NOW_CRYPTO_SSO_ENCRYPTED_PRIVATE_KEY", "NOW_CRYPTO_SSO_PUBLIC_KEY",
            "NOW_CRYPTO_SSO_AUTH_CODE"
        }) {
            tokenSettings.put(name, "synthetic-setting");
        }
        tokenSettings.put("NOW_CRYPTO_SSO_BASE_URL", "https://sso-contract.invalid");
        tokenSettings.put("NOW_CRYPTO_SSO_EXPECTED_TOKEN_JSON", "{\"synthetic\":\"response\"}");
        Map<String, String> encryptedToken = new HashMap<>();
        encryptedToken.put("enc_d_a", "synthetic-envelope");
        int[] tokenCalls = {0};
        MsgCryptoSsoManualIntegrationTest.SsoTransport tokenFake = request -> {
            tokenCalls[0]++;
            org.junit.jupiter.api.Assertions.assertTrue(
                    "synthetic-corporation".equals(request.getParamMap().get("corpuid")),
                    "token 회사 식별자를 outer map으로 전달");
            org.junit.jupiter.api.Assertions.assertTrue(
                    "synthetic-envelope".equals(request.getParamMap().get("enc_d_a")), "token 암호화 봉투 보존");
            org.junit.jupiter.api.Assertions.assertFalse(
                    tokenSettings
                            .get("NOW_CRYPTO_SSO_CLIENT_ID")
                            .equals(request.getParamMap().get("corpuid")),
                    "회사 식별자를 client ID로 대체하지 않음");
            return new Result(200, "{\"enc_d_a\":\"synthetic\"}");
        };
        assertSafeSsoFailure(() -> MsgCryptoSsoManualIntegrationTest.exchangeToken(
                tokenSettings, encryptedToken, tokenFake, value -> true));
        org.junit.jupiter.api.Assertions.assertTrue(tokenCalls[0] == 0, "회사 설정 누락 시 token 통신 금지");
        tokenSettings.put("NOW_CRYPTO_SSO_CORP_ID", " ");
        assertSafeSsoFailure(() -> MsgCryptoSsoManualIntegrationTest.exchangeToken(
                tokenSettings, encryptedToken, tokenFake, value -> true));
        org.junit.jupiter.api.Assertions.assertTrue(tokenCalls[0] == 0, "회사 설정 공백 시 token 통신 금지");
        tokenSettings.put("NOW_CRYPTO_SSO_CORP_ID", "synthetic-corporation");
        MsgCryptoSsoManualIntegrationTest.exchangeToken(
                tokenSettings, encryptedToken, tokenFake, value -> "synthetic".equals(value));
        org.junit.jupiter.api.Assertions.assertTrue(tokenCalls[0] == 1, "token 요청 한 번 전달");
        assertExpectedSsoJsonContract();
    }

    /**
     * 복호 응답 대역을 실제 기대 JSON 검증기에 전달한다. 값·키 순서와 오류를 모의 boolean으로
     * 대체하지 않으며, 설정 오류는 검증기 생성에서 실패하여 transport가 호출되지 않아야 한다.
     */
    private void assertExpectedSsoJsonContract() {
        String[] expectedSettings = {
            "NOW_CRYPTO_SSO_EXPECTED_LOGIN_JSON",
            "NOW_CRYPTO_SSO_EXPECTED_TOKEN_JSON",
            "NOW_CRYPTO_SSO_EXPECTED_CHECKTOKEN_JSON"
        };
        String expectedJson = "{\"fixture\":\"synthetic\",\"sequence\":1}";
        for (String expectedSetting : expectedSettings) {
            Map<String, String> settings = new HashMap<>();
            settings.put("NOW_CRYPTO_SSO_OPT_IN", "true");
            int[] calls = {0};
            MsgCryptoSsoManualIntegrationTest.SsoTransport fake = request -> {
                calls[0]++;
                return syntheticSsoJsonResult(expectedJson);
            };
            for (String invalid : new String[] {
                null,
                "",
                " ",
                "null",
                "[]",
                "{}",
                "1",
                "true",
                "\"synthetic\"",
                "{",
                "{unquoted:1}",
                "{'fixture':'synthetic'}",
                "{\"fixture\":1} trailing",
                "{\"fixture\":1} {}"
            }) {
                if (invalid == null) {
                    settings.remove(expectedSetting);
                } else {
                    settings.put(expectedSetting, invalid);
                }
                assertSafeSsoFailure(() -> {
                    java.util.function.Predicate<String> validator =
                            MsgCryptoSsoManualIntegrationTest.expectedResponseValidator(settings, expectedSetting);
                    MsgCryptoSsoManualIntegrationTest.exchange(
                            settings, new String[] {expectedSetting}, null, fake, validator);
                });
                org.junit.jupiter.api.Assertions.assertTrue(calls[0] == 0, "기대 JSON 설정 오류 시 통신 금지");
            }
            settings.put(expectedSetting, expectedJson);
            java.util.function.Predicate<String> validator =
                    MsgCryptoSsoManualIntegrationTest.expectedResponseValidator(settings, expectedSetting);
            for (String matching : new String[] {expectedJson, " { \"sequence\" : 1, \"fixture\" : \"synthetic\" } "}) {
                MsgCryptoSsoManualIntegrationTest.exchange(
                        settings,
                        new String[] {expectedSetting},
                        null,
                        request -> syntheticSsoJsonResult(matching),
                        validator);
            }
            for (String mismatching : new String[] {
                "{\"arbitrary\":\"map\"}",
                "{\"fixture\":\"synthetic\"}",
                "{\"fixture\":\"synthetic\",\"sequence\":1,\"error\":\"synthetic\"}",
                "{\"fixture\":\"changed\",\"sequence\":1}",
                "{\"fixture\":\"synthetic\",\"sequence\":\"1\"}",
                "{}",
                "[]",
                "null",
                "{",
                "{fixture:'synthetic',sequence:1}",
                "{'fixture':'synthetic','sequence':1}",
                "{\"fixture\":\"synthetic\",\"sequence\":1} {}"
            }) {
                assertSafeSsoFailure(() -> MsgCryptoSsoManualIntegrationTest.exchange(
                        settings,
                        new String[] {expectedSetting},
                        null,
                        request -> syntheticSsoJsonResult(mismatching),
                        validator));
            }
        }
    }

    /** 외부 통신 없이 복호 문자열을 전달하는 봉투 대역이며 자료는 이 테스트에서 정의한 합성 값이다. */
    private Result syntheticSsoJsonResult(String decryptedJson) {
        return new Result(200, com.nowone.cm.util.json.JsonUtil.objectToString(Map.of("enc_d_a", decryptedJson)));
    }

    /** 실패 원문·cause가 JUnit 보고서로 전파되지 않는 고정 오류 경계를 검사한다. */
    private void assertSafeSsoFailure(org.junit.jupiter.api.function.Executable executable) {
        IllegalStateException failure =
                org.junit.jupiter.api.Assertions.assertThrows(IllegalStateException.class, executable, "SSO 오류 거부");
        org.junit.jupiter.api.Assertions.assertTrue(
                "수동 SSO 검증 실패".equals(failure.getMessage()) && failure.getCause() == null, "SSO 오류 진단 비노출");
    }

    @Test
    public void test_newEncopryKeyPair() {
        newEncopryKeyPair();
    }
}
