package com.nowone.cm.token.jwt.impl;

import com.nowone.cm.constant.EncodeType;
import com.nowone.cm.crypto.constant.CryptoEnum;
import com.nowone.cm.crypto.param.CryptoResult;
import com.nowone.cm.crypto.param.HashCryptoParam;
import com.nowone.cm.crypto.param.PkiCryptoParam;
import com.nowone.cm.crypto.service.CryptoService;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.token.jwt.JwtTokenGenerator;
import com.nowone.cm.token.jwt.constant.JwtConst;
import com.nowone.cm.token.jwt.dto.JwtToken;
import com.nowone.cm.util.Base64Util;
import com.nowone.cm.util.DateUtil;
import com.nowone.cm.util.json.JsonUtil;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.interfaces.RSAPublicKey;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

public class DefaultJwtTokenGenerator implements JwtTokenGenerator {

    protected final CryptoService cryptoService;

    public DefaultJwtTokenGenerator(CryptoService cryptoService) {
        this.cryptoService = cryptoService;
    }

    /**
     * token의 header 값을 가져온다.
     * @param signInfo
     * @return
     */
    protected Map<String, Object> toHeaderMap(JwtToken.Token tokenInfo) {

        JwtToken.Sign signInfo = tokenInfo.getSign();

        Map<String, Object> headerMap = new HashMap<String, Object>();

        headerMap.put(JwtConst.JWT_TYP, JwtConst.JWT_TYPE_VALUE);
        headerMap.put(JwtConst.JWT_ALG, signInfo.getSignType().name());

        if (signInfo.getKid() != null) {
            headerMap.put(JwtConst.JWK_KID, signInfo.getKid());
        }

        return headerMap;
    }

    protected String toBase64Url(Map<String, Object> map) {
        String jsonStr = JsonUtil.objectToString(map);

        return Base64Util.toBase64Url(jsonStr);
    }

    protected Map<String, Object> toObjectMap(String payload64Url) {
        // 디코딩·JSON 변환만 오류 표준화한다. 암호 제공자 호출은 이 경계에 포함하지 않는다.
        try {
            String payload = new String(Base64Util.decodeUrl(payload64Url), StandardCharsets.UTF_8);
            Object parsed = JsonUtil.stringToObject(payload, Object.class);
            if (!(parsed instanceof Map<?, ?>)) {
                throw new CmException(CmErrorCode.TOKEN_INVALID);
            }
            // 객체 모양 확인 후 기존 Map 파서로 읽어 중복 키 거부와 수치 복원 전략을 보존한다.
            return JsonUtil.toObjectMap(payload);
        } catch (RuntimeException exception) {
            throw new CmException(CmErrorCode.TOKEN_INVALID, exception);
        }
    }

    protected static void requireToken(String token) {
        if (token == null) {
            throw new CmException(CmErrorCode.TOKEN_INVALID);
        }
    }

    /** 원문을 정규화하지 않고 세 세그먼트의 알파벳과 실제 디코딩 가능 여부를 검사한다. */
    private String[] compactSegments(String token) {
        requireToken(token);
        String[] segments = token.split("\\.", -1);
        if (segments.length != 3) {
            throw new CmException(CmErrorCode.TOKEN_INVALID);
        }
        for (String segment : segments) {
            if (!segment.matches("[A-Za-z0-9_-]+")) {
                throw new CmException(CmErrorCode.TOKEN_INVALID);
            }
            try {
                Base64Util.decodeUrl(segment);
            } catch (IllegalArgumentException exception) {
                throw new CmException(CmErrorCode.TOKEN_INVALID, exception);
            }
        }
        return segments;
    }

    @Override
    public Map<String, Object> getHeader(String token) {
        return toObjectMap(compactSegments(token)[0]);
    }

    @Override
    public Map<String, Object> getPayload(String token) {
        return toObjectMap(compactSegments(token)[1]);
    }

    @Override
    public Map<String, Object> getData(String token) {
        String[] segments = compactSegments(token);
        Map<String, Object> dataMap = toObjectMap(segments[0]);
        dataMap.putAll(toObjectMap(segments[1]));

        return dataMap;
    }

    @Override
    public String generate(JwtToken.Token tokenInfo) {

        JwtToken.Sign sign = tokenInfo.getSign();

        Map<String, Object> headerMap = toHeaderMap(tokenInfo);

        Map<String, Object> payloadMap = tokenInfo.getPayload();

        String head64Str = toBase64Url(headerMap);
        String payload64Str = toBase64Url(payloadMap);
        String signSource = head64Str + "." + payload64Str;

        PkiCryptoParam signParam = null;
        CryptoResult cryptoResult = null;
        try {

            signParam = PkiCryptoParam.builder()
                    .algo(sign.getSignType().name())
                    .msg(signSource)
                    .msgEncode(EncodeType.NONE)
                    .privateKey(sign.getKeyPair().getPrivate())
                    .build();
            cryptoResult = cryptoService.sign(signParam);
            String signedSource = cryptoResult.toStr(EncodeType.BASE64URL);

            return head64Str + "." + payload64Str + "." + signedSource;
        } finally {
            if (signParam != null) {
                signParam.clear();
            }

            if (cryptoResult != null) {
                cryptoResult.clear();
            }
        }
    }

    /**
     * sign 검사
     * @param checkInfo
     * @param signAlgo
     * @return
     */
    protected boolean verifySign(JwtToken.Check checkInfo, String signAlgo) {
        JwtToken.Sign sign = checkInfo.getSign();
        String token = checkInfo.getToken();

        int lastIndex = token.lastIndexOf('.');
        String message = token.substring(0, lastIndex);
        String signedStr = token.substring(lastIndex + 1);

        PkiCryptoParam signParam = null;

        try {
            signParam = PkiCryptoParam.builder()
                    .algo(signAlgo)
                    .msg(message)
                    .encMsg(signedStr)
                    .msgEncode(EncodeType.NONE)
                    .encMsgEncode(EncodeType.BASE64URL)
                    .publicKey(sign.getKeyPair().getPublic())
                    .build();

            boolean isValid = cryptoService.verifySign(signParam);

            return isValid || invalidSignature(checkInfo);

        } finally {
            if (signParam != null) {
                signParam.clear();
            }
        }
    }

    private boolean invalidSignature(JwtToken.Check checkInfo) {
        if (checkInfo.isThrowError()) {
            throw CmException.builder().errorCode(CmErrorCode.TOKEN_INVALID).build();
        }
        return false;
    }

    private boolean isSupportedSignatureType(CryptoEnum.SignType signType) {
        return switch (signType) {
            case RS256, RS384, RS512, PS256, PS384, PS512 -> true;
            case null, default -> false;
        };
    }

    /**
     * 기존 확장용 밀리초 만료 검사. validate의 NumericDate 경로는 이 wrapper를 호출하지 않는다.
     * @param checkInfo
     * @param expiredTime 만료 시각(밀리초), 현재 시각과 같으면 만료
     * @return
     */
    protected boolean checkExpireTime(JwtToken.Check checkInfo, long expiredTime) {
        long curTime = DateUtil.currentTime();

        if (curTime >= expiredTime) {
            if (checkInfo.isThrowError()) {
                // false 면 에러 발생
                throw CmException.builder().errorCode(CmErrorCode.TOKEN_EXPIRED).build();
            }

            return false;
        }

        return true;
    }

    /** JsonUtil이 복원한 유한 숫자만 초 단위 signed Long 범위에서 받아 소수를 보존한다. */
    private BigDecimal numericDate(Object value) {
        BigDecimal seconds;
        if (value instanceof Long longValue) {
            seconds = BigDecimal.valueOf(longValue);
        } else if (value instanceof Double doubleValue && Double.isFinite(doubleValue)) {
            seconds = BigDecimal.valueOf(doubleValue);
        } else {
            throw new CmException(CmErrorCode.TOKEN_INVALID);
        }
        if (seconds.compareTo(BigDecimal.valueOf(Long.MIN_VALUE)) < 0
                || seconds.compareTo(BigDecimal.valueOf(Long.MAX_VALUE)) > 0) {
            throw new CmException(CmErrorCode.TOKEN_INVALID);
        }
        return seconds;
    }

    /** 검증당 한 번 캡처한 현재 밀리초와 비교하며 long 곱셈이나 초 단위 절삭을 하지 않는다. */
    private boolean checkPayloadTime(JwtToken.Check checkInfo, Map<String, Object> payload, BigDecimal nowMillis) {
        BigDecimal expiry;
        BigDecimal notBefore;
        try {
            expiry = numericDate(payload.get(JwtConst.JWT_EXP));
            notBefore = payload.containsKey(JwtConst.JWT_NBF) ? numericDate(payload.get(JwtConst.JWT_NBF)) : null;
        } catch (CmException exception) {
            return invalidSignature(checkInfo);
        }
        if (nowMillis.compareTo(expiry.movePointRight(3)) >= 0) {
            if (checkInfo.isThrowError()) {
                throw new CmException(CmErrorCode.TOKEN_EXPIRED);
            }
            return false;
        }
        if (notBefore != null && nowMillis.compareTo(notBefore.movePointRight(3)) < 0) {
            return invalidSignature(checkInfo);
        }
        return true;
    }

    /**
     * provider hash 값
     * @param msg
     * @return
     */
    protected String toHash(String msg) {
        HashCryptoParam hashParam = null;
        CryptoResult cryptoResult = null;
        try {
            hashParam = HashCryptoParam.builder()
                    .algo(CryptoEnum.MD_SHA256)
                    .repeatCount(3)
                    .msg(msg)
                    .build();

            cryptoResult = cryptoService.digestMsg(hashParam);

            return cryptoResult.toStr(EncodeType.BASE64URL);

        } finally {
            if (hashParam != null) {
                hashParam.clear();
            }

            if (cryptoResult != null) {
                cryptoResult.clear();
            }
        }
    }

    /**
     * 이 서버에서 발행한 토큰인지 검사
     * @param checkInfo
     * @param checkProviderValue
     * @return
     */
    protected boolean checkValidProvider(JwtToken.Check checkInfo, String checkProviderValue) {

        String providerValue = checkInfo.getProviderValue();
        if (providerValue == null) {
            if (checkInfo.isThrowError()) {
                throw new CmException(CmErrorCode.TOKEN_PROVIDER_NOT_EQUAL);
            }
            return false;
        }
        String hashValue = toHash(providerValue);

        if (!Objects.equals(hashValue, checkProviderValue)) {
            if (checkInfo.isThrowError()) {
                // false 면 에러 발생
                throw CmException.builder()
                        .errorCode(CmErrorCode.TOKEN_PROVIDER_NOT_EQUAL)
                        .build();
            }

            return false;
        }

        return true;
    }

    @Override
    public boolean validate(JwtToken.Check checkInfo) {
        if (checkInfo == null) {
            throw new IllegalArgumentException("Check 설정은 필수입니다.");
        }
        String token = checkInfo.getToken();

        JwtToken.Sign sign = checkInfo.getSign();
        CryptoEnum.SignType expectedType = sign == null ? null : sign.getSignType();
        if (!isSupportedSignatureType(expectedType)) {
            return invalidSignature(checkInfo);
        }

        // 지원 타입의 키 설정 오류는 토큰 파싱 실패로 숨기지 않는다.
        if (sign.getKeyPair() == null || !(sign.getKeyPair().getPublic() instanceof RSAPublicKey rsaPublicKey)) {
            throw new IllegalArgumentException("RSA 공개키를 포함한 키 쌍이 필요합니다.");
        }

        Map<String, Object> protectedHeader;
        Map<String, Object> payload;
        byte[] signature;
        try {
            String[] segments = compactSegments(token);
            // 기존 getHeader 확장 지점을 유지하며 보호 헤더의 알고리즘을 읽는다.
            protectedHeader = getHeader(token);
            payload = getPayload(token);
            signature = Base64Util.decodeUrl(segments[2]);
        } catch (CmException exception) {
            return invalidSignature(checkInfo);
        }
        if (protectedHeader == null || !expectedType.name().equals(protectedHeader.get(JwtConst.JWT_ALG))) {
            return invalidSignature(checkInfo);
        }

        if (signature.length != (rsaPublicKey.getModulus().bitLength() + 7) / 8) {
            return invalidSignature(checkInfo);
        }
        // 실제 제공자 장애는 그대로 전파한다. 형식 검사 catch 안으로 옮기지 않는다.
        boolean isSignValid = verifySign(checkInfo, expectedType.name());
        if (!isSignValid) {
            // false 면
            return false;
        }

        BigDecimal nowMillis = BigDecimal.valueOf(DateUtil.currentTime());
        if (!checkPayloadTime(checkInfo, payload, nowMillis)) {
            return false;
        }

        // 헤더의 편의 조회 값은 검증 근거가 아니다. payload에 명시된 null도 무효다.
        if (payload.containsKey(JwtConst.BDS_CHKHS)) {
            if (!(payload.get(JwtConst.BDS_CHKHS) instanceof String providerValue)) {
                return invalidSignature(checkInfo);
            }
            boolean isValidProvider = checkValidProvider(checkInfo, providerValue);
            if (!isValidProvider) {
                // false 면
                return false;
            }
        }

        return true;
    }
}
