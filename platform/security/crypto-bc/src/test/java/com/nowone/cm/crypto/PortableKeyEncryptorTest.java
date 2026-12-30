package com.nowone.cm.crypto;

import com.nowone.cm.constant.EncodeType;
import com.nowone.cm.crypto.constant.CryptoEnum;
import com.nowone.cm.crypto.key.InitKeyService;
import com.nowone.cm.crypto.key.StaticKey;
import com.nowone.cm.crypto.key.impl.PropertyStaticKey;
import com.nowone.cm.crypto.key.impl.SecretInitKeyService;
import com.nowone.cm.crypto.param.CryptoResult;
import com.nowone.cm.crypto.param.HashCryptoParam;
import com.nowone.cm.crypto.service.CryptoService;
import com.nowone.cm.crypto.service.KeyPairCryptor;
import com.nowone.cm.crypto.service.PortableKeyCryptor;
import com.nowone.cm.crypto.service.StaticKeyCryptor;
import com.nowone.cm.crypto.service.impl.BouncyCastleCryptoService;
import com.nowone.cm.crypto.service.impl.DefaultKeyPairCryptor;
import com.nowone.cm.crypto.service.impl.DefaultPortableKeyCryptor;
import com.nowone.cm.crypto.service.impl.DefaultStaticKeyCryptor;
import com.nowone.cm.util.Base64Util;
import com.nowone.cm.util.UuidUtil;
import java.security.KeyPair;
import java.util.Arrays;
import org.junit.jupiter.api.Test;

public class PortableKeyEncryptorTest {

    /** 출처·상호 동등성은 미확정인 기존 고정 자료를 한 곳에서만 보존한다. */
    private record LegacyStaticFixture(String bdskisv, String yeksthash) {}

    private LegacyStaticFixture getLegacyStaticFixture() {
        String bdskisv = "d46f117dcd09a9898b24ac58d6c30448";
        String yeksthash =
                "387073deb5cdb9e4b994bfcd7aacec49bc0d6ee8d187951294b5c94e456477b7cb21.59cfea8f811bad4fbc4dc413eeaae4c67e16e6c26455d006169d9f94435ff6c825d1d9d0be0e2e0b54b0fa9aa56e";
        return new LegacyStaticFixture(bdskisv, yeksthash);
    }

    CryptoService getCryptoService() {
        return new BouncyCastleCryptoService();
    }

    StaticKey getStaticKey(InitKeyService initKeyService) {

        String yeksthash = getLegacyStaticFixture().yeksthash();

        byte[] resultByte = initKeyService.decrypt(yeksthash);

        String alg = CryptoEnum.BLOCK_ARIA_CBC_PKCS5;
        return new PropertyStaticKey(alg, resultByte);
    }

    InitKeyService getInitKeyService() {

        String bdskisv = getLegacyStaticFixture().bdskisv();

        CryptoService cryptoService = getCryptoService();
        // 고정 저장 자료와 portable encode/decode의 동일 역사 프로필만 CBC/SHA512로 지정한다.
        // 신규 제품 기본값이나 원래 봉투 형식은 바꾸지 않는다.
        return new SecretInitKeyService(
                cryptoService, bdskisv, CryptoEnum.BlockType.ARIA_CBC_PKCS5, CryptoEnum.HashType.SHA512);
    }

    /**
     * 출처·상호 동등성 미확정인 서버 저장 secret과 portable secret을 각각 독립 전체 출력과 비교한다.
     *
     */
    @Test
    public void test_decryptEncSecret() {

        // String clientId = "test_client_id";
        // String clientSecret =
        // "oyFI9TjrNiu7Y5_JsczCrWuZnKLhtTSNKzfOwZcLE7oYuscCCVgsn3xq4RrARslLxRPkO4WRpM1x6g2g115JPQ";

        CryptoService cryptoService = getCryptoService();

        // 이번 버전 암호화
        // String savedEncSecret =
        // "0Uz-UJX0kUOdGqBECq9WgFcUbIh-RKTgDkIHO0vI-58deIE35X8y_yYD4WCj6INCGL_tdJc8mhRPUr1Gx6k_JGCC8g49glg1qqRvVrtwDXM";
        // String clientEncSecret =
        // "9af0a185043235017561645ceeab70942c19556aede805ae2a703b85a3b9486449ff.d3ad9aace919346ee44f79a8d51b5862863cc733ba86760de51ab6a024511691cacbe80c017fd8174cafa833356f6686a35214f0a9a94d86c7f68df2f1badb3f76c3d814b2ec2ee53594d88e232b25d9147d1486d085cf6ac2e0adcc09e6";
        // String clientBdskisv = "42c98d73200013d402ba0d3f8bdb167f";

        // 테스트 용
        String savedEncSecret =
                "FOPHgDmxLiAJyXL5Bpm8MHVAaL4OxH13sq7ai3oPPBu483HN6ITAzT4a2Bhem1sGceK7iHhyC1MNhmSd4wOmLphReQ9KGn3oU99GMvMz23I";
        String clientEncSecret =
                "51a542a0f53e95a80067db4fee0d975b3040c85197e0c6b5d0a97efd05eadac3b9b6.f161568503d29ed2a027207f35866ef3499d5ae593da0b35b0e24111df5897cbb23b7af485adcc0fb405572b88ab225363ecd8b43b1bbf7d0b9fd17b5636cec063717e97142411e4cf4c6c9324bd79f8570dbfa860eb068435ed5026b6e1";
        String clientBdskisv = "136fc84054e0a0d47192e853a84a15b5";

        InitKeyService initKeyService = getInitKeyService();
        StaticKey staticKey = null;
        byte[] savedEncSecretBytes = null;
        byte[] savedByteSecret = null;
        byte[] clientByteSecret = null;
        byte[] staticMaterial = null;
        byte[] expectedServer = null;
        byte[] expectedClient = null;
        try {
            staticKey = getStaticKey(initKeyService);
            StaticKeyCryptor staticKeyEncryptor = new DefaultStaticKeyCryptor(cryptoService, staticKey);
            savedEncSecretBytes = Base64Util.decode(savedEncSecret);
            savedByteSecret = staticKeyEncryptor.decrypt(savedEncSecretBytes, (byte[]) null);

            PortableKeyCryptor portableKeyEncryptor = new DefaultPortableKeyCryptor(cryptoService, initKeyService);
            clientByteSecret = portableKeyEncryptor.decode(clientEncSecret, clientBdskisv);

            // 두 샘플의 생성 출처와 상호 동등성은 미확정이다. 서로 같다는 정책을 추정하지 않는다.
            // 각각의 입력을 독립 JCA 전체 출력 oracle과 대조하여 두 원래 SUT 경로를 검증한다.
            LegacyStaticFixture fixture = getLegacyStaticFixture();
            staticMaterial =
                    LegacyMessageFixtureContractTest.decryptLegacyCbcInitRecord(fixture.yeksthash(), fixture.bdskisv());
            expectedServer =
                    LegacyMessageFixtureContractTest.decryptLegacyStoredServerSecret(savedEncSecret, staticMaterial);
            expectedClient =
                    LegacyMessageFixtureContractTest.decryptLegacyCbcInitRecord(clientEncSecret, clientBdskisv);
            org.junit.jupiter.api.Assertions.assertTrue(
                    Arrays.equals(expectedServer, savedByteSecret), "서버 secret 독립 oracle 전체 출력 일치");
            org.junit.jupiter.api.Assertions.assertTrue(
                    Arrays.equals(expectedClient, clientByteSecret), "portable secret 독립 oracle 전체 출력 일치");
        } finally {
            clearLegacyBytes(savedEncSecretBytes);
            clearLegacyBytes(savedByteSecret);
            clearLegacyBytes(clientByteSecret);
            clearLegacyBytes(staticMaterial);
            clearLegacyBytes(expectedServer);
            clearLegacyBytes(expectedClient);
            if (staticKey != null) {
                staticKey.clear();
            }
        }
    }

    /** oracle·SUT 출력은 호출자 소유 배열이므로 성공·실패 모두에서 정리한다. */
    private void clearLegacyBytes(byte[] value) {
        if (value != null) {
            Arrays.fill(value, (byte) 0);
        }
    }

    /**
     * 암호화된 secret 생성
     *
     */
    @Test
    public void test_genEncSecret() {

        // String clientId = "test_client_id";
        // String clientSecret =
        // "oyFI9TjrNiu7Y5_JsczCrWuZnKLhtTSNKzfOwZcLE7oYuscCCVgsn3xq4RrARslLxRPkO4WRpM1x6g2g115JPQ";

        CryptoService cryptoService = getCryptoService();

        String value = UuidUtil.v7ToBase64Url() + cryptoService.getRandom(64).toStr(EncodeType.BASE64URL);
        HashCryptoParam hashParam = new HashCryptoParam(value, CryptoEnum.HashType.SHA512.name(), 3);
        CryptoResult hashResult = cryptoService.digestMsg(hashParam);

        byte[] keyBytes = hashResult.getResult();

        InitKeyService initKeyService = getInitKeyService();
        StaticKey staticKey = getStaticKey(initKeyService);
        StaticKeyCryptor staticKeyEncryptor = new DefaultStaticKeyCryptor(cryptoService, staticKey);
        byte[] savedByteSecret = staticKeyEncryptor.encrypt(keyBytes, (byte[]) null);

        String savedSecret = Base64Util.toBase64Url(savedByteSecret);

        org.junit.jupiter.api.Assertions.assertTrue(!savedSecret.isEmpty(), "저장 secret 봉투 존재");

        PortableKeyCryptor portableKeyEncryptor = new DefaultPortableKeyCryptor(cryptoService, initKeyService);

        String encClientSecret = portableKeyEncryptor.encode(hashResult.getResult());

        org.junit.jupiter.api.Assertions.assertTrue(!encClientSecret.isEmpty(), "portable secret 봉투 존재");
    }

    /**
     * 암호화된 publickey privatekey를 복호화
     *
     */
    @Test
    public void test_decreptKeyPair() {

        CryptoService cryptoService = getCryptoService();

        InitKeyService initKeyService = getInitKeyService();
        StaticKey staticKey = getStaticKey(initKeyService);
        StaticKeyCryptor staticKeyEncryptor = new DefaultStaticKeyCryptor(cryptoService, staticKey);

        KeyPairCryptor pairKeyEncryptor = new DefaultKeyPairCryptor(staticKeyEncryptor);

        String encPublicKey =
                "MIIBIjANBgkqhkiG9w0BAQEFAAOCAQ8AMIIBCgKCAQEAld3iVV1qKjd_V2C9jDMFBTP-abxNeBLDLbYOMXdvSSkscZEgbMbQhQBhCaSpY6df0AuAzp098bAQqLEkbz7RxvrA8fMHMXkeMUfc-eTLrB-TwhlmBkHII6YsgedYZ6RmGUgth35mHU5VseKV-K8BIhtKBZUyKh4cSMEBkcyVfBScVbL9GcxD-4gA-NHRL2JKo46eWQ9_S_DLijbuusiVsXSiUM1zn432wKvRheZpRZe_n4JHKSFR0mA3HB0Fy8SzXReZ2cDz5kiSr62__mcYJSAq-SVTgo0aTVZtY0-iR9hloxXBDiJayWV8uAyv8RdjB1d4qbg4ANQLDG5-y6hnvwIDAQAB";
        String encPrivateKey =
                "GjhzWC8hTk9cCYF8ZAiHQPKHu1gGAun-VDDQFeYgCydyISFfA6g2eMSmDTBhgttN7wOKNgJ_S3FtfFzoKo5_RnbdXonoYn-LgqaYlCWrkU3-mWFGSYDQL2vxEzg_6VNtkENA20Umqv_cH0GhT-Ys369cm92_D1oVZxY88LUzrlZ3puZnojEB8Oo9tJk-3hmT3XLukq2239eTvS1-7Vn2_8hef-OC_PPbODeDkaTsku7wtBtqodtrJUinByDw78Sfdp85RHcKYQqwmawiO_b7mo9bJF_b2tNTKT2ZAJGEqI6UcIt66KL_El1_e3vFDrXVUHOBWn1H_Kb36Pp46iy7eSlG937q1ICKI43DkzuC1MSSD2Ta7bqXpyomIHlEAbgAM6eRFdwJdane6xj1_apElwQNX8SDTaDZPih931tdGHjFeUhCcAx0lJBontuvOPQqo8l75yvO3ZUNeI2EXow5cr92Nad3HZ0EFnj3WR5pFGmcXeE-g7vQFTrQRLdHEyFgXmvZqbHT_9A6FgnkvGzEHZ_taA-aIRJRopBvOUQYPb4mXBtBHzkuY_EUaH_pIKKpdgN2_QpTKKm4YTq-lRlGKILwB3HSOON9YT4W9f0roh7EhXGsRqwVzwX_n2p0DWq_6dd-8aMS-EIqJ4yhl9YIW1AFpiDIng3RbMuRPAPlZ-5Gch_VxO1E0RRAFqdy1Nq7APyqHeNNCliEoeLuML0tKubWQsCfkRBxp5oipIHuZ9--rxDjIC2ovkOvEwx6hL4Ypu6yh5L0rLo5HXtzG9XyABJ__ColUCwZsq2RHPr6FqDGParbgVnbr6RtPJRI6PTYebv4svzVCSMGdSX_2DenKbcTjiFIgsvdkmK1HpPBVNHUUGkkpj75gvHL5QJDVCZgLllUeddgspr8Kz6k9YpneKdUFqnwlVHfS1_1JWnm0p2omgtaCxDJpXbut7kGHZic6MKO58iZlUbahX5ZqkBCO-s1hBl1Y0Kh-P_oCr0bnCZvfQ2IiAA6SgI9F4duPxWUjXEYXW9AgfouRH7KY04Yl33VffjUvwaTkq_zBFvNzRISzjZR0UwgWK5jXGUhq_8mzhj0P_213eKkB3JQFijlUhz-LxhBDt6G7k45LrjZUbm2ZpYm0JTLfah5bE99g-Q1tI1zmszdfCzqui0VLirAKIOWkl-FpfpoTFraOv90TQx_nWpeRvC-0hJlQvO-MotNAbHb633pbM-qtWOHzfxyKGqP7tz4sagnRPlNP4OL4mteg3LqyPMoRR8dktdsKlNlr_6Cz1AG2i-zvKAbF-twpKGr7F02rmNhKjswFjkr5USTa1hBUOHSAd0HtovFUbJUONIBBvgdgHdF5LpdiLyd72KI-O97PcOD6a8MRCoJZlwA1n5-nX2VuWb53AVzDZFUAd1ZRinOg8UKLSm12aN2ddtumlm3KKSwrChfo4bgW3Xu-Up9cK-bSsdpehPFMHffpQAoiP9OV5KcZZucQ0RvW3QKJ2ryV8P-sZ6Zj4JINMv9GiWAga_l3DHNCMQzfD79UJKzk1gXTmE7hZbEVaKaRyKCtlzUQx6UBizgY5knXqbBXQjHfZTtMoXszuhqns4I0V9mPCIbpnVvBMFtg95GNWNJYQeWOurr6zQMm3jpBOw";

        KeyPair keyPair = pairKeyEncryptor.toKeyPair(encPublicKey, encPrivateKey);

        org.junit.jupiter.api.Assertions.assertTrue(
                keyPair.getPrivate() != null && keyPair.getPublic() != null, "복호 키 쌍 존재");
    }
}
