package com.nowone.cm.crypto;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.nowone.cm.constant.EncodeType;
import com.nowone.cm.crypto.constant.CryptoEnum;
import com.nowone.cm.crypto.key.InitKeyService;
import com.nowone.cm.crypto.key.impl.FixedSecretInitKeyService;
import com.nowone.cm.crypto.key.impl.SecretInitKeyService;
import com.nowone.cm.crypto.param.CryptoParam;
import com.nowone.cm.crypto.param.CryptoResult;
import com.nowone.cm.crypto.service.CryptoService;
import com.nowone.cm.crypto.service.impl.BouncyCastleCryptoService;
import com.nowone.cm.util.HexUtil;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

public class InitKeyServiceTest {

    CryptoService getCryptoService() {
        return new BouncyCastleCryptoService();
    }

    @Test
    public void test_secretInitEncrypt() {

        String orgKey = "b4d4eaedc800c0a54405549043ed86d652fba899a947223044c555a3a4b075e2";
        String bdskisv = "d46f117dcd09a9898b24ac58d6c30448";
        String yeksthash =
                "387073deb5cdb9e4b994bfcd7aacec49bc0d6ee8d187951294b5c94e456477b7cb21.59cfea8f811bad4fbc4dc413eeaae4c67e16e6c26455d006169d9f94435ff6c825d1d9d0be0e2e0b54b0fa9aa56e";
        String eckv = "59cfea8db9e4b994bfcd7aacec49bc0d6ee8d187951294b5c94e456477b7cb21=" + bdskisv;

        // 초기 저장소의 레거시 벡터 프로필(SHA512)을 테스트에서만 명시한다.
        // 현행 제품 기본값 SHA256은 유지하며, 이 벡터 검사가 운영 데이터 호환을 보장하지는 않는다.
        InitKeyService initKeyService = new SecretInitKeyService(
                getCryptoService(), bdskisv, CryptoEnum.BlockType.ARIA_CBC_PKCS5, CryptoEnum.HashType.SHA512);

        String result = initKeyService.encrypt(HexUtil.fromHex(orgKey), eckv);

        assertTrue(yeksthash.equals(result), "초기키 암호문 일치");
    }

    @Test
    public void test_secretInitDecrypt() {

        String orgKey = "b4d4eaedc800c0a54405549043ed86d652fba899a947223044c555a3a4b075e2";
        String bdskisv = "d46f117dcd09a9898b24ac58d6c30448";
        String yeksthash =
                "387073deb5cdb9e4b994bfcd7aacec49bc0d6ee8d187951294b5c94e456477b7cb21.59cfea8f811bad4fbc4dc413eeaae4c67e16e6c26455d006169d9f94435ff6c825d1d9d0be0e2e0b54b0fa9aa56e";

        // 초기 저장소의 레거시 벡터 프로필(SHA512)을 테스트에서만 명시한다.
        // 현행 제품 기본값 SHA256은 유지하며, 이 벡터 검사가 운영 데이터 호환을 보장하지는 않는다.
        InitKeyService initKeyService = new SecretInitKeyService(
                getCryptoService(), bdskisv, CryptoEnum.BlockType.ARIA_CBC_PKCS5, CryptoEnum.HashType.SHA512);

        byte[] resultByte = initKeyService.decrypt(yeksthash);

        String result = HexUtil.toHex(resultByte);

        assertTrue(orgKey.equals(result), "초기키 원문 일치");
    }

    Map<String, String> getInfoMap() {
        Map<String, String> infoMap = new HashMap<String, String>();

        infoMap.put("PID", "ProcessorID");
        infoMap.put("PIDF", "Identifier");

        return infoMap;
    }

    @Test
    public void test_fixedInitEncrypt() {

        Map<String, String> infoMap = getInfoMap();

        String orgKey = "b4d4eaedc800c0a54405549043ed86d652fba899a947223044c555a3a4b075e2";
        String yeksthash =
                "6bf493881f64a0f189974a3bb9895f16eadad0013c6c19a93edf7291c7fc2c4e40fbf1df631d163287c84b076c5ea762.0592aec69d33bffdc44c6c78b751144e5a1f47661d63e1e48218058ee103191b";

        InitKeyService initKeyService =
                new FixedSecretInitKeyService(getCryptoService(), infoMap, CryptoEnum.BlockType.ARIA_CBC_PKCS5);

        String result = initKeyService.encrypt(HexUtil.fromHex(orgKey), null);

        // 생성 출처 미확인 기존 fixture의 값은 실패 메시지에도 노출하지 않는다.
        assertTrue(yeksthash.equals(result), "고정 초기키 암호문 일치");
    }

    @Test
    public void test_fixedInitDecrypt() {

        Map<String, String> infoMap = getInfoMap();

        String orgKey = "b4d4eaedc800c0a54405549043ed86d652fba899a947223044c555a3a4b075e2";
        String yeksthash =
                "6bf493881f64a0f189974a3bb9895f16eadad0013c6c19a93edf7291c7fc2c4e40fbf1df631d163287c84b076c5ea762.0592aec69d33bffdc44c6c78b751144e5a1f47661d63e1e48218058ee103191b";

        InitKeyService initKeyService =
                new FixedSecretInitKeyService(getCryptoService(), infoMap, CryptoEnum.BlockType.ARIA_CBC_PKCS5);

        byte[] resultByte = initKeyService.decrypt(yeksthash);

        String result = HexUtil.toHex(resultByte);

        assertTrue(orgKey.equals(result), "고정 초기키 원문 일치");
    }

    @Test
    public void test_decryptoByInitKey() {

        String clientSecretEncMsg =
                "0Uz-UJX0kUOdGqBECq9WgFcUbIh-RKTgDkIHO0vI-58deIE35X8y_yYD4WCj6INCGL_tdJc8mhRPUr1Gx6k_JGCC8g49glg1qqRvVrtwDXM";
        String privateKeyEncMsg =
                "GjhzWC8hTk9cCYF8ZAiHQPKHu1gGAun-VDDQFeYgCydyISFfA6g2eMSmDTBhgttN7wOKNgJ_S3FtfFzoKo5_RnbdXonoYn-LgqaYlCWrkU3-mWFGSYDQL2vxEzg_6VNtkENA20Umqv_cH0GhT-Ys369cm92_D1oVZxY88LUzrlZ3puZnojEB8Oo9tJk-3hmT3XLukq2239eTvS1-7Vn2_8hef-OC_PPbODeDkaTsku7wtBtqodtrJUinByDw78Sfdp85RHcKYQqwmawiO_b7mo9bJF_b2tNTKT2ZAJGEqI6UcIt66KL_El1_e3vFDrXVUHOBWn1H_Kb36Pp46iy7eSlG937q1ICKI43DkzuC1MSSD2Ta7bqXpyomIHlEAbgAM6eRFdwJdane6xj1_apElwQNX8SDTaDZPih931tdGHjFeUhCcAx0lJBontuvOPQqo8l75yvO3ZUNeI2EXow5cr92Nad3HZ0EFnj3WR5pFGmcXeE-g7vQFTrQRLdHEyFgXmvZqbHT_9A6FgnkvGzEHZ_taA-aIRJRopBvOUQYPb4mXBtBHzkuY_EUaH_pIKKpdgN2_QpTKKm4YTq-lRlGKILwB3HSOON9YT4W9f0roh7EhXGsRqwVzwX_n2p0DWq_6dd-8aMS-EIqJ4yhl9YIW1AFpiDIng3RbMuRPAPlZ-5Gch_VxO1E0RRAFqdy1Nq7APyqHeNNCliEoeLuML0tKubWQsCfkRBxp5oipIHuZ9--rxDjIC2ovkOvEwx6hL4Ypu6yh5L0rLo5HXtzG9XyABJ__ColUCwZsq2RHPr6FqDGParbgVnbr6RtPJRI6PTYebv4svzVCSMGdSX_2DenKbcTjiFIgsvdkmK1HpPBVNHUUGkkpj75gvHL5QJDVCZgLllUeddgspr8Kz6k9YpneKdUFqnwlVHfS1_1JWnm0p2omgtaCxDJpXbut7kGHZic6MKO58iZlUbahX5ZqkBCO-s1hBl1Y0Kh-P_oCr0bnCZvfQ2IiAA6SgI9F4duPxWUjXEYXW9AgfouRH7KY04Yl33VffjUvwaTkq_zBFvNzRISzjZR0UwgWK5jXGUhq_8mzhj0P_213eKkB3JQFijlUhz-LxhBDt6G7k45LrjZUbm2ZpYm0JTLfah5bE99g-Q1tI1zmszdfCzqui0VLirAKIOWkl-FpfpoTFraOv90TQx_nWpeRvC-0hJlQvO-MotNAbHb633pbM-qtWOHzfxyKGqP7tz4sagnRPlNP4OL4mteg3LqyPMoRR8dktdsKlNlr_6Cz1AG2i-zvKAbF-twpKGr7F02rmNhKjswFjkr5USTa1hBUOHSAd0HtovFUbJUONIBBvgdgHdF5LpdiLyd72KI-O97PcOD6a8MRCoJZlwA1n5-nX2VuWb53AVzDZFUAd1ZRinOg8UKLSm12aN2ddtumlm3KKSwrChfo4bgW3Xu-Up9cK-bSsdpehPFMHffpQAoiP9OV5KcZZucQ0RvW3QKJ2ryV8P-sZ6Zj4JINMv9GiWAga_l3DHNCMQzfD79UJKzk1gXTmE7hZbEVaKaRyKCtlzUQx6UBizgY5knXqbBXQjHfZTtMoXszuhqns4I0V9mPCIbpnVvBMFtg95GNWNJYQeWOurr6zQMm3jpBOw";

        String bdskisv = "d46f117dcd09a9898b24ac58d6c30448";
        String yeksthash =
                "387073deb5cdb9e4b994bfcd7aacec49bc0d6ee8d187951294b5c94e456477b7cb21.59cfea8f811bad4fbc4dc413eeaae4c67e16e6c26455d006169d9f94435ff6c825d1d9d0be0e2e0b54b0fa9aa56e";

        CryptoService cryptoService = getCryptoService();
        // 아래 하위 키 복호에 쓰는 고정 자료는 역사적 CBC/SHA512 프로필이다.
        // 제품의 현행 기본값과 fixture 원문은 유지하며 운영 호환 보장으로 해석하지 않는다.
        InitKeyService initKeyService = new SecretInitKeyService(
                cryptoService, bdskisv, CryptoEnum.BlockType.ARIA_CBC_PKCS5, CryptoEnum.HashType.SHA512);

        byte[] resultByte = initKeyService.decrypt(yeksthash);

        CryptoParam decParam = CryptoParam.builder()
                .algo(CryptoEnum.BLOCK_ARIA_CBC_PKCS5)
                .encMsg(privateKeyEncMsg)
                .encMsgEncode(EncodeType.BASE64URL)
                .keyBytes(resultByte)
                .build();

        CryptoResult decCryptoResult = cryptoService.decrypt(decParam);

        assertTrue(decCryptoResult.getResult().length > 0, "기존 키 복호 결과 존재");
    }
}
