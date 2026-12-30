package com.nowone.cm.crypto.key;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.nowone.cm.constant.EncodeType;
import com.nowone.cm.crypto.AbstractCryptoTest;
import com.nowone.cm.crypto.LegacyMessageFixtureContractTest;
import com.nowone.cm.crypto.constant.CryptoEnum;
import com.nowone.cm.crypto.key.impl.PropertyStaticKey;
import com.nowone.cm.crypto.key.impl.SecretInitKeyService;
import com.nowone.cm.crypto.service.CryptoService;
import com.nowone.cm.crypto.service.StaticKeyCryptor;
import com.nowone.cm.crypto.service.impl.BouncyCastleCryptoService;
import com.nowone.cm.crypto.service.impl.DefaultStaticKeyCryptor;
import com.nowone.cm.util.HexUtil;
import java.util.Arrays;
import org.junit.jupiter.api.Test;

/**
 * ARIA_CBC 데이터를 ARIA_GCM으로 변경
 */
public class CBCToGCMInitKeyServiceTest extends AbstractCryptoTest {

    protected CryptoService getCryptoService() {
        return new BouncyCastleCryptoService();
    }

    protected InitKeyService getCBCInitKeyService(String iv) {
        // 원본 CBC 자료의 역사적 SHA512 프로필만 명시하며 현행 GCM writer는 그대로 둔다.
        return new SecretInitKeyService(
                getCryptoService(), iv, CryptoEnum.BlockType.ARIA_CBC_PKCS5, CryptoEnum.HashType.SHA512);
    }

    protected StaticKey getCBCStaticKey(String yeksthash, String iv) {
        String algo = CryptoEnum.BLOCK_ARIA_CBC_PKCS5;
        InitKeyService initKeyService = getCBCInitKeyService(iv);

        return new PropertyStaticKey(algo, initKeyService.decrypt(yeksthash));
    }

    protected InitKeyService getGCMInitKeyService(String iv) {
        return new SecretInitKeyService(getCryptoService(), iv, CryptoEnum.BlockType.ARIA_GCM_NOPAD);
    }

    protected StaticKey getGCMStaticKey(String yeksthash, String iv) {
        String algo = CryptoEnum.BLOCK_ARIA_GCM_NOPAD;
        // 2026-06-09 고정 GCM 자료는 당시 SHA512/16바이트 IV 파생 recipe로만 읽는다.
        // 현재 신규 쓰기의 SHA256/12바이트 파생을 우회하거나 제품 기본값을 변경하지 않는다.
        return new PropertyStaticKey(algo, LegacyMessageFixtureContractTest.decryptLegacyGcmInitRecord(yeksthash, iv));
    }

    protected StaticKey getGCMStaticKey() {
        String yeksthash =
                "5c13c6d9a4cdc800c0a54405549043ed86d652fba899a947223044c555a3a4b075e2.b4d4eae1d7ab75c658cc402c92ad597b99b0ec239de9b222c74314fdadf92d7a1c63803046bae3ccf9a3a40b24ef";
        String iv = "25b0ed0615f9cc2fc9ea541b";

        return getGCMStaticKey(yeksthash, iv);
    }

    protected CryptoService getGCMCryptoService() {
        return new BouncyCastleCryptoService();
    }

    protected StaticKey getOldStaticKey(String oldYeksthash, String oldBdskisv) {
        return getCBCStaticKey(oldYeksthash, oldBdskisv);
    }

    protected StaticKey getOldStaticKey() {
        String oldBdskisv = "d46f117dcd09a9898b24ac58d6c30448";
        String oldYeksthash =
                "387073deb5cdb9e4b994bfcd7aacec49bc0d6ee8d187951294b5c94e456477b7cb21.59cfea8f811bad4fbc4dc413eeaae4c67e16e6c26455d006169d9f94435ff6c825d1d9d0be0e2e0b54b0fa9aa56e";

        return getCBCStaticKey(oldYeksthash, oldBdskisv);
    }

    protected StaticKeyCryptor getStaticKeyCryptor(StaticKey staticKey) {
        return new DefaultStaticKeyCryptor(getCryptoService(), staticKey);
    }

    @Test
    public void test_serverDekCBCToGCM() {

        CryptoService cryptoService = getGCMCryptoService();

        StaticKey staticKey = getOldStaticKey();

        String keyStr = HexUtil.toHex(staticKey.getValue());

        // 생성 출처 미확인 레거시 자료의 키·IV 및 전환 봉투는 출력하지 않는다.

        String baseIv = "ccb3d1fba5d0756e80f85d60";
        InitKeyService inputInitKeyService = getGCMInitKeyService(baseIv);

        byte[] newIvByte = cryptoService.getRandomByte(12);
        String newIvStr = HexUtil.toHex(newIvByte);

        String eckv = keyStr + "=" + newIvStr;

        String encDekStr = inputInitKeyService.encrypt(staticKey.getValue(), eckv);

        // String newKey =
        // "5c13c6d9a4cdc800c0a54405549043ed86d652fba899a947223044c555a3a4b075e2.b4d4eae1d7ab75c658cc402c92ad597b99b0ec239de9b222c74314fdadf92d7a1c63803046bae3ccf9a3a40b24ef";
        // newKey += ":25b0ed0615f9cc2fc9ea541b";

        String newKey = encDekStr + ":" + newIvStr;
        byte[] decKeyBytes = inputInitKeyService.decrypt(newKey);
        String decKeyStr = HexUtil.toHex(decKeyBytes);

        assertTrue(keyStr.equals(decKeyStr), "전환 키 원문 일치");
        assertFalse(("wrong-" + keyStr).equals(decKeyStr), "전환 키 오답 거부");
    }

    @Test
    public void test_clientSecretCBCToGCM() {

        StaticKeyCryptor oldStaticKeyCryptor = getStaticKeyCryptor(getOldStaticKey());

        String cbcEncSecret =
                "0Uz-UJX0kUOdGqBECq9WgFcUbIh-RKTgDkIHO0vI-58deIE35X8y_yYD4WCj6INCGL_tdJc8mhRPUr1Gx6k_JGCC8g49glg1qqRvVrtwDXM";

        byte[] decCbcBytes = oldStaticKeyCryptor.decrypt(cbcEncSecret, EncodeType.BASE64URL);

        StaticKeyCryptor staticKeyCryptor = getStaticKeyCryptor(getGCMStaticKey());

        String ndwEncSecret = staticKeyCryptor.encrypt(decCbcBytes.clone(), EncodeType.BASE64URL);

        byte[] decNewEncSecretBytes = staticKeyCryptor.decrypt(ndwEncSecret, EncodeType.BASE64URL);
        assertConvertedPlaintext(decCbcBytes, decNewEncSecretBytes);
    }

    @Test
    public void test_privateKeyCBCToGCM() {

        StaticKeyCryptor oldStaticKeyCryptor = getStaticKeyCryptor(getOldStaticKey());

        String encPrivateKey =
                "GjhzWC8hTk9cCYF8ZAiHQPKHu1gGAun-VDDQFeYgCyd4w25Gmp0fPCZ89cQQwhkUF4S2MztHNIs5TU0NHaCmTNZK6kQC67aHSfq1yPOMRiou1OkuXIOXu5r2BABEb3e4UiZKNm7m9tVNxnxVqjjsG_5QcwS5Jpln9rahQS8jyufeyeq9cCn06B8Zgx290MQZggz7CbCz5dM_7Ywls9TW7S5nDRp3Qy5dxbkQACehc8t5Aa5Ugtuj-aDOj4cAiY0Ng5S74buBYMoeBSWPNkFHACtw7lsx6oRP2rPyVThShiGCvcnTlI-9Q4tFqH7GH1G5H_ZCOaqt7wd0JH0mFEX-LilJGUmFQT9iGtseUdIt2u79-hmyNJnUPAuu2W7gEs84RgPy0Jsrggy82aJjHbdX6_PHpPNfoeyajlz0Q1bu_fh-qAZzXJnMQDEFkht66VvbA33-j5HPB6MJHpLpR2tNjyL8NpulkA5yBoWq8Vf5Jmm8XxXJfSP3DLtt8qVhYC-UlMkv5pIyy7DGlMiUGyYisrkLWt4ZU1eApM1Te5NeA5L2YKkxAbAR_qGlYav7uWpJ_jLOqhfMCImMRl7uDBIPEED9vM8xTD8h2NdI0YmynHqXSCIFQO-T5Y8JUM0wpprzBzNuvP3fx4YCe68YlmYDCtDoKKt6kSAWhA4j-zDSbJFbtSIwV-6hLNQFSjThk9KrrLdPJylGXr0FmdiQlbKmYxIWXjcEB2OKSgQWAQrtZwgVNRGEiFIO18zBTlCZa9KQp7tZ7NCkVIZrLEqlAe0UaN-_w7F5aGwl8ATByszw7h8OtL3ADp3fiGaeHhk7BXevCqSpAchygaNo_66NO2XoKuYGCByldhPGJSAyvQgSkj9AaCmHAHIs9nzrqN0MdrrZW170urfIP9KRZAG5y0eLwdiFaoEqj72dC690bVIiWxzjXrCfvlDekUQkaJy3uBIqpBxWeaXhF5M-nIKJbVq-uu1OsnVN9C14925BiGwcfFPbH6YKKaT9gheDFaXqRDzlvPp0d8dkMNudVNQZqenUwbY7qj9GUd-WKujm02fZxEumUYCN_8YhAyAqWbIg4tlPxQcjuM8BM3-dGEymVh-Gkl68-pR-sEKH25oxHpdDvegLQbSogmeRmA6nYvANYEhtT7FKwVE9eQLoRHj13hGPgXjk1_IH5Jg3Lpnp3l60HWmISmqVW4ewQQSp2h6xr-nReP0eOGdjKsN-yNGDIy3dEfRUzTgRUE9qTOPT0G6ekG3uUbeoWFRmJQHkYExc1cx6eJnH04osBhK2Cfwn78m6qFCxZPFUEiSVUTWLNQRgkxJJ1U87zlLxtvQOa0fhL4NyvPQDOoxS47-x5qPvrrTZ6Ea6Hvnv3dl8ikCtaAoAaEVv-JY21lKEHUUt1DbuTgeshcAVIJPImrMCjJgBLpF-jF5PEfdaK3VD9tEYGJjSluZpfH9UzkDSQQkTtSAKFVyMFAuquCwO6IP0hCez6sWKZr3kT54PX8MNH0Q68u_qu_H4i7SVrTApjCqZCaF8MvaZQO_T5vzBJuIFcc_5XPifoO2r9xRcgpedoXi7bgyn3WnAa7JNDXAvd8LTag-BQ42XJoskm8E6ef90TR3eRAKH1u14Lser4Xh_QdJAlWU6TcI";

        byte[] decCbcBytes = oldStaticKeyCryptor.decrypt(encPrivateKey, EncodeType.BASE64URL);

        StaticKeyCryptor staticKeyCryptor = getStaticKeyCryptor(getGCMStaticKey());

        String ndwEncSecret = staticKeyCryptor.encrypt(decCbcBytes.clone(), EncodeType.BASE64URL);

        byte[] decNewEncSecretBytes = staticKeyCryptor.decrypt(ndwEncSecret, EncodeType.BASE64URL);
        assertConvertedPlaintext(decCbcBytes, decNewEncSecretBytes);
    }
    /** CBC 복호 원문을 보존하여 GCM 복호 결과와 비교하고 오답도 구별한다. */
    private void assertConvertedPlaintext(byte[] expected, byte[] actual) {
        assertTrue(Arrays.equals(expected, actual), "CBC GCM 전환 원문 일치");
        byte[] wrong = expected.clone();
        assertTrue(wrong.length > 0, "전환 원문 존재");
        wrong[0] ^= 1;
        assertFalse(Arrays.equals(wrong, actual), "CBC GCM 전환 오답 거부");
    }
}
