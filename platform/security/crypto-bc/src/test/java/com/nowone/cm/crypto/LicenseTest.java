package com.nowone.cm.crypto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.nowone.cm.crypto.license.LicenseSign;
import com.nowone.cm.crypto.license.impl.DefaultLicenseSign;
import com.nowone.cm.crypto.service.CryptoService;
import com.nowone.cm.crypto.service.impl.BouncyCastleCryptoService;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.util.Base64Util;
import java.security.KeyPair;
import org.junit.jupiter.api.Test;

public class LicenseTest {

    CryptoService getCryptoService() {
        return new BouncyCastleCryptoService();
    }

    @Test
    public void test_genLicense() {

        CryptoService cryptoService = getCryptoService();

        KeyPair pairKey = cryptoService.generateKeyPair();

        String source = "test";

        LicenseSign licenseSign = new DefaultLicenseSign(getCryptoService(), pairKey);

        String license = licenseSign.sign(source);

        // sign/verify의 기존 계약은 X.509 공개키 바이트의 Base64URL 표현이다.
        // 내부 토큰 키로 폴백하지 않고, 발급 시 생성한 쌍의 신뢰된 외부 공개키를 명시한다.
        String publicKeyStr = Base64Util.toBase64Url(pairKey.getPublic().getEncoded());

        boolean result = licenseSign.verify(license, publicKeyStr);

        assertTrue(result, "신뢰된 외부 공개키로 생성 라이선스 검증");

        // 토큰 안에 발급 공개키가 있어도 다른 외부 키로 검증하면 거부되어야 한다.
        KeyPair otherPairKey = cryptoService.generateKeyPair();
        String otherPublicKeyStr =
                Base64Util.toBase64Url(otherPairKey.getPublic().getEncoded());
        assertFalse(licenseSign.verify(license, otherPublicKeyStr), "다른 외부 공개키 거부");

        // 현행 3분할 형식 정책과 서명에 결합된 본문 무결성을 안전한 합성 자료로 확인한다.
        String[] parts = license.split("\\.", -1);
        assertTrue(parts.length == 3, "생성 라이선스의 기존 3분할 형식 유지");
        String twoPartLicense = parts[0] + "." + parts[1];
        assertFalse(licenseSign.verify(twoPartLicense, publicKeyStr), "2분할 라이선스 거부");
        String changedBodyLicense =
                Base64Util.toBase64Url("different-synthetic-source") + "." + parts[1] + "." + parts[2];
        assertFalse(licenseSign.verify(changedBodyLicense, publicKeyStr), "본문 변조 라이선스 거부");

        // 빈 외부 키는 X.509 키 생성의 InvalidKeySpecException을 CRYPTO_ERROR로 전달한다.
        // 기대 예외를 소비하여 토큰·키·cause를 출력하지 않고 기존 거부 정책만 확인한다.
        CmException emptyKeyFailure =
                assertThrows(CmException.class, () -> licenseSign.verify(license, ""), "빈 외부 공개키 거부");
        assertTrue(
                CmErrorCode.CRYPTO_ERROR.getErrorId().equals(emptyKeyFailure.getErrorId()), "빈 외부 공개키의 기존 암호 오류 코드 유지");
    }

    @Test
    public void test_verifyLicense() {
        String license =
                "eyJvaWQiOiJoS1Y1dkJRRFRQU2xlYndVQXh6MGNBIiwiY29tcGFueU9pZCI6Ik9TSEhYczFTUU9XaHgxN05VbERsS3ciLCJjb21wYW55TmFtZSI6IuuMgO2VnOqxtOyEpO2Yke2ajCIsInVzZXJDb3VudCI6MCwidXNlckNvbnVudFdhcm4iOjkwLCJ1c2VyQ29udW50QWxsb3ciOjExMCwiYXBwIjoiU1NPIiwiY2xpZW50TGlzdCI6WyJzc29fY2xpZW50IiwidGVzdF9jbGllbnRfaWQiLCJJQ01TIiwiQ09OUyIsIkNFUlQiXSwic3RhcnRUaW1lIjowLCJlbmRUaW1lIjowLCJ1bkxpbWl0ZWQiOnRydWV9.d0WRW_jtOgOSf2Dr8b4lw5Z1vO-4o7ie_m1seHOFzjBp-vUnCdPnnE3aTt_gpJ4GQnwTgvwTvMXyR9MVqR_H42q5QOPi0-w9LIl5LmA7k4JHkqIPyjk_T-jBzYCSSpMpCqVthfWZR4GACNxcH6I1DVQ_6Rp_pPgUm57QapMxigzfiKNnC1kqkFFAVrWJ5w5WKT2nEkIiAISeGrH_O6vA-nJJ1YJSStdOG8Rin-Xgb_Xfy-S3chIgMgRUQWn4Cx-vsqxrxLHw8C-bnzYQJ5aP6y5eFM-rt617TU6O130xUOTCvMLEM76teFALoj0TARBZwNuWWreoG5odDk68D5FTtg.MIIBIjANBgkqhkiG9w0BAQEFAAOCAQ8AMIIBCgKCAQEAqYf0MJSMayb6sRJyyqHpO0KS-yQDi4-05q1fN2c-CvTSfU6HDcJ69Q-Ta8MPA9UJ-TnaUbCml4Y6A6ZrkSwyI3U2IxkWTTFwN9AdnYEwV1cfD7kzbd9r-eoP6Plp2W-kW8ieQkNNuZ07-uxan98wWSnUSOaTXHIsPpcJKWC8IwS--XKSyd4J-jUHcqCYd0R8BoLeeHfZe2B3Cr8bW7j1_GgZa9QDBSFvCSGmrPXiclWz7IUynRQcWrw9zwyQBaLdGmaCFIL3lqdTHEM-1pmlW2_Q0z3-JpmUdYTyD9h_Zt6OS_k7Q2sH7BDL-aBE8rSHe1wKqNDwB9bz8f5vqOOLMwIDAQAB";

        KeyPair keyPair = null;
        LicenseSign licenseSign = new DefaultLicenseSign(getCryptoService(), keyPair);

        String publicKeyStr =
                "MIIBIjANBgkqhkiG9w0BAQEFAAOCAQ8AMIIBCgKCAQEAqYf0MJSMayb6sRJyyqHpO0KS-yQDi4-05q1fN2c-CvTSfU6HDcJ69Q-Ta8MPA9UJ-TnaUbCml4Y6A6ZrkSwyI3U2IxkWTTFwN9AdnYEwV1cfD7kzbd9r-eoP6Plp2W-kW8ieQkNNuZ07-uxan98wWSnUSOaTXHIsPpcJKWC8IwS--XKSyd4J-jUHcqCYd0R8BoLeeHfZe2B3Cr8bW7j1_GgZa9QDBSFvCSGmrPXiclWz7IUynRQcWrw9zwyQBaLdGmaCFIL3lqdTHEM-1pmlW2_Q0z3-JpmUdYTyD9h_Zt6OS_k7Q2sH7BDL-aBE8rSHe1wKqNDwB9bz8f5vqOOLMwIDAQAB";
        boolean result = licenseSign.verify(license, publicKeyStr);

        assertEquals(true, result);
    }
}
