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
import com.nowone.cm.crypto.service.StaticKeyCryptor;
import com.nowone.cm.crypto.service.impl.BouncyCastleCryptoService;
import com.nowone.cm.crypto.service.impl.DefaultStaticKeyCryptor;
import com.nowone.cm.util.Base64Util;
import com.nowone.cm.util.HexUtil;
import com.nowone.cm.util.UuidUtil;
import java.util.Arrays;
import org.junit.jupiter.api.Test;

public class ClientSecretTest {

    // 기존 레거시 fixture의 생성 출처는 미확인이다. 실행 시 생성하는 자료만 합성 자료다.

    CryptoService getCryptoService() {
        return new BouncyCastleCryptoService();
    }

    StaticKey getStaticKey() {

        String bdskisv = "d46f117dcd09a9898b24ac58d6c30448";
        String yeksthash =
                "387073deb5cdb9e4b994bfcd7aacec49bc0d6ee8d187951294b5c94e456477b7cb21.59cfea8f811bad4fbc4dc413eeaae4c67e16e6c26455d006169d9f94435ff6c825d1d9d0be0e2e0b54b0fa9aa56e";

        CryptoService cryptoService = getCryptoService();
        // 고정 레거시 자료는 초기 저장소의 CBC/SHA512 프로필로 읽는다. 제품 기본값은 변경하지 않는다.
        InitKeyService initKeyService = new SecretInitKeyService(
                cryptoService, bdskisv, CryptoEnum.BlockType.ARIA_CBC_PKCS5, CryptoEnum.HashType.SHA512);

        byte[] resultByte = initKeyService.decrypt(yeksthash);

        String alg = CryptoEnum.BLOCK_ARIA_CBC_PKCS5;
        return new PropertyStaticKey(alg, resultByte);
    }

    /**
     * 서버에 저장된 clientSecret과 보내준 clientSecret 비교
     *
     */
    @Test
    public void test_decryptSecret() {

        String savedEncSecret =
                "0Uz-UJX0kUOdGqBECq9WgFcUbIh-RKTgDkIHO0vI-58deIE35X8y_yYD4WCj6INCGL_tdJc8mhRPUr1Gx6k_JGCC8g49glg1qqRvVrtwDXM";

        // String clientId = "test_client_id";
        String clientSecret = "oyFI9TjrNiu7Y5_JsczCrWuZnKLhtTSNKzfOwZcLE7oYuscCCVgsn3xq4RrARslLxRPkO4WRpM1x6g2g115JPQ";

        CryptoService cryptoService = getCryptoService();

        StaticKey staticKey = getStaticKey();

        StaticKeyCryptor staticKeyEncryptor = new DefaultStaticKeyCryptor(cryptoService, staticKey);

        byte[] savedEncSecretBytes = Base64Util.decode(savedEncSecret);

        byte[] savedByteSecret = staticKeyEncryptor.decrypt(savedEncSecretBytes, null);

        byte[] clientByteSecret = Base64Util.decode(clientSecret);

        assertSecretMatch(savedByteSecret, clientByteSecret);
    }

    /**
     * 서버에 저장된 clientSecret과 보내준 clientSecret 비교
     *
     */
    @Test
    public void test_decryptSecret1() {

        String savedEncSecret =
                "VjW_wYMNlJ_Rlyr668TV1HrlJuJD8oKY6wtKObheoqUVEsiWUBngGs1NJUnBDn2psu7FJrILCJgatVWRffgL3wrSzzK3cNycG40lxcAptAo";

        CryptoService cryptoService = getCryptoService();

        StaticKey staticKey = getStaticKey();

        StaticKeyCryptor staticKeyEncryptor = new DefaultStaticKeyCryptor(cryptoService, staticKey);

        byte[] savedEncSecretBytes = Base64Util.decode(savedEncSecret);

        byte[] savedByteSecret = staticKeyEncryptor.decrypt(savedEncSecretBytes, null);

        // 기존 fixture를 보존하면서 별도 왕복 호출로 출력 대신 복호 결과를 검사한다.
        byte[] encryptedAgain = staticKeyEncryptor.encrypt(savedByteSecret.clone(), (byte[]) null);
        assertSecretMatch(savedByteSecret, staticKeyEncryptor.decrypt(encryptedAgain, null));
    }

    /**
     * 서버에 저장된 clientSecret과 보내준 암호화된 clientSecret 복호화 후 비교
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
                "VOHNHOEO9r8zNS3u5KeFv5kXQ-vn-yNQb1L5EtFa32s7qvHZz397IuB7jzGsEtLON--2j9Ao5G1gmjRVwqAeChc0ocOTpVziipWyLAx84ag";
        String clientEncSecret =
                "1312ff46e5a94afa14fa348039eec81ce1fad9bc3584af44d24409cccf6c57194d51.149170574ffe356637c25a542b0da3645c1952effc27533136732777a1f24059a1c6c50b1428885ce4d0ac053af207429c62eb3e8014f259afac374d33588b273ade187d9595b110bbb1d599e42f33e2bd9a4aa9581b743fa9e5d96005cb";
        String clientBdskisv = "53906aaa63ea4354ee90355a1aa6d843";

        StaticKey staticKey = getStaticKey();
        StaticKeyCryptor staticKeyEncryptor = new DefaultStaticKeyCryptor(cryptoService, staticKey);

        byte[] savedEncSecretBytes = Base64Util.decode(savedEncSecret);
        byte[] savedByteSecret = staticKeyEncryptor.decrypt(savedEncSecretBytes, null);

        // 저장된 client secret 역시 당시 기본 프로필인 CBC/SHA512를 명시한다.
        // 현행 신규 생성 경로의 GCM/SHA256 기본값이나 운영 호환 정책을 바꾸는 조치가 아니다.
        InitKeyService initKeyService = new SecretInitKeyService(
                cryptoService, clientBdskisv, CryptoEnum.BlockType.ARIA_CBC_PKCS5, CryptoEnum.HashType.SHA512);

        byte[] base64UrlByte = initKeyService.decrypt(clientEncSecret);

        byte[] clientByteSecret = Base64Util.decode(base64UrlByte);

        assertSecretMatch(savedByteSecret, clientByteSecret);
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
        HashCryptoParam hashParam = new HashCryptoParam(value, CryptoEnum.HashType.SHA512.name());
        CryptoResult hashResult = cryptoService.digestMsg(hashParam);

        byte[] keyBytes = hashResult.getResult();

        StaticKey staticKey = getStaticKey();
        StaticKeyCryptor staticKeyEncryptor = new DefaultStaticKeyCryptor(cryptoService, staticKey);
        byte[] savedByteSecret = staticKeyEncryptor.encrypt(keyBytes.clone(), (byte[]) null);

        String savedSecret = Base64Util.toBase64Url(savedByteSecret);

        assertSecretMatch(keyBytes, staticKeyEncryptor.decrypt(Base64Util.decode(savedSecret), null));

        String kStr = HexUtil.toHex(cryptoService.getEncryptKey().getResult());
        String ivStr = HexUtil.toHex(cryptoService.getRandom(16).getResult());

        InitKeyService initKeyService = new SecretInitKeyService(cryptoService);

        String encClientSecret = initKeyService.encrypt(hashResult.getResult(), kStr + "=" + ivStr);

        assertSecretMatch(keyBytes, initKeyService.decrypt(encClientSecret + ":" + ivStr));
    }

    /** 값 자체 대신 boolean으로 원문 일치와 단일 바이트 오답 거부를 확인한다. */
    private void assertSecretMatch(byte[] expected, byte[] actual) {
        org.junit.jupiter.api.Assertions.assertTrue(Arrays.equals(expected, actual), "secret 원문 일치");
        byte[] wrong = expected.clone();
        org.junit.jupiter.api.Assertions.assertTrue(wrong.length > 0, "secret 원문 존재");
        wrong[0] ^= 1;
        org.junit.jupiter.api.Assertions.assertFalse(Arrays.equals(wrong, actual), "secret 오답 거부");
    }
}
