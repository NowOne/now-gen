package com.nowone.cm.token.jwt.dto;

import com.nowone.cm.exception.CmException;
import com.nowone.cm.token.jwt.JwkGenerator;
import com.nowone.cm.token.jwt.constant.JwtConst;
import com.nowone.cm.token.jwt.impl.ECJwkGenerator;
import com.nowone.cm.token.jwt.impl.MLDSAJwkGenerator;
import com.nowone.cm.token.jwt.impl.RSAJwkGenerator;
import com.nowone.cm.util.Base64Util;
import com.nowone.cm.util.json.JsonUtil;
import java.math.BigInteger;
import java.security.KeyFactory;
import java.security.PublicKey;
import java.security.interfaces.ECPublicKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.RSAPublicKeySpec;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * RSA/EC/AKP 공개키 전용 JWKS 값 객체. Builder 키 다음 입력 키 순서와 중복을 유지한다.
 * kid/use/alg는 설명용 메타데이터이며 알고리즘이나 용도에 따른 키 선택을 수행하지 않는다.
 * 잘못된 키 입력은 원인을 보존하는 CmException으로 거부한다.
 */
public class JwtKey {

    private static final Map<String, JwkGenerator> DEFAULT_KEY_GENERATORS =
            Map.of("RSA", new RSAJwkGenerator(), "EC", new ECJwkGenerator(), "AKP", new MLDSAJwkGenerator());

    private List<PublicKey> keyList;

    private Map<PublicKey, String> kidMap;

    private Map<PublicKey, String> useMap; // sig (signature), enc (encryption)

    private Map<PublicKey, String> algMap;

    private String token;

    protected Map<String, JwkGenerator> keyGenMAP = DEFAULT_KEY_GENERATORS;

    public static class Builder {

        private List<PublicKey> keyList = new ArrayList<PublicKey>();

        private Map<PublicKey, String> kidMap = new HashMap<PublicKey, String>();

        private Map<PublicKey, String> useMap = new HashMap<PublicKey, String>();

        private Map<PublicKey, String> algMap = new HashMap<PublicKey, String>();

        private String token;

        public Builder() {}

        /** 지원 공개키 목록을 순서대로 추가하며 null 목록과 null 요소는 건너뛴다. */
        public Builder keyList(List<? extends PublicKey> list) {

            if (list != null && !list.isEmpty()) {
                for (PublicKey key : list) {
                    addKey(key);
                }
            }

            return this;
        }

        /** 지원 공개키를 추가한다. null은 기존 계약대로 건너뛴다. */
        public Builder addKey(PublicKey publicKey) {
            addKey(publicKey, null);

            return this;
        }

        /** 지원 공개키와 선택적인 키 식별자를 추가한다. */
        public Builder addKey(PublicKey publicKey, String keyId) {
            addKey(publicKey, keyId, null);

            return this;
        }

        /** 지원 공개키와 선택적인 식별자·용도를 추가한다. */
        public Builder addKey(PublicKey publicKey, String keyId, String use) {
            addKey(publicKey, keyId, use, null);

            return this;
        }

        /** 검증 성공 후에만 추가한다. 중복과 마지막 non-null 메타데이터를 보존하고 AKP alg를 정규화한다. */
        public Builder addKey(PublicKey publicKey, String keyId, String use, String alg) {

            if (publicKey != null) {
                String keyType = keyType(publicKey);
                Map<String, String> validated =
                        generator(DEFAULT_KEY_GENERATORS, keyType).toJwk(publicKey, keyId, use, alg);
                String effectiveAlg = validated.get(JwtConst.JWK_ALG);

                keyList.add(publicKey);

                if (keyId != null) {
                    kidMap.put(publicKey, keyId);
                }

                if (use != null) {
                    useMap.put(publicKey, use);
                }

                if (effectiveAlg != null) {
                    algMap.put(publicKey, effectiveAlg);
                }
            }

            return this;
        }

        /** null만 Builder 전용 경로이며, 명시 입력은 keys 배열을 가진 JWKS 객체여야 한다. */
        public Builder token(String token) {
            this.token = token;

            return this;
        }

        public JwtKey build() {
            return new JwtKey(this);
        }
    }

    private JwtKey(Builder builder) {
        // Builder 재사용 시 입력 키가 누적되지 않도록 독립 가변 사본에서 복원한다.
        this.keyList = new ArrayList<PublicKey>(builder.keyList);
        this.kidMap = new HashMap<PublicKey, String>(builder.kidMap);
        this.useMap = new HashMap<PublicKey, String>(builder.useMap);
        this.algMap = new HashMap<PublicKey, String>(builder.algMap);
        if (builder.token != null) {
            this.token = builder.token;
            parse();
        }
        this.keyList = List.copyOf(this.keyList);
        this.kidMap = Map.copyOf(this.kidMap);
        this.useMap = Map.copyOf(this.useMap);
        this.algMap = Map.copyOf(this.algMap);
        // 입력 원문 대신 Builder와 입력을 합친 최종 키 집합을 캐시한다.
        this.token = null;
    }

    public static Builder builder() {
        return new Builder();
    }

    /** Builder 키 다음 입력 키 순서의 수정 불가능한 공개키 목록을 반환한다. */
    public List<PublicKey> getKeyList() {
        return keyList;
    }

    /** 공개키에 마지막으로 지정된 non-null kid를 반환한다. */
    public String getKid(PublicKey key) {
        return kidMap.get(key);
    }

    /** 공개키의 용도 메타데이터를 반환하며 용도 검증은 수행하지 않는다. */
    public String getUse(PublicKey key) {
        return useMap.get(key);
    }

    /** 공개키의 알고리즘 메타데이터를 반환하며 알고리즘 선택은 수행하지 않는다. */
    public String getAlgo(PublicKey key) {
        return algMap.get(key);
    }

    /** 내부 키·메타데이터에 영향을 주지 않는 독립 JWK 목록과 맵 사본을 반환한다. */
    public List<Map<String, String>> getJwkList() {

        List<Map<String, String>> returnList = new ArrayList<Map<String, String>>();

        if (keyList == null || keyList.isEmpty()) {
            return returnList;
        }

        for (PublicKey publicKey : keyList) {
            returnList.add(toJwkMap(publicKey, kidMap.get(publicKey), useMap.get(publicKey), algMap.get(publicKey)));
        }

        return returnList;
    }

    /**
     * 최종 공개키 전체를 표준 {@code {"keys":[...]}} 객체를 돌려준다.
     * @return
     */
    public Map<String, Object> toJwkMap() {
        List<Map<String, String>> returnList = getJwkList();

        return Map.of("keys", returnList);
    }

    /**
     * 최종 공개키 전체를 표준 {@code {"keys":[...]}} 객체로 출력한다.
     * 종전 배열 출력과 호환되지 않으므로 배열 소비자는 keys 봉투를 읽도록 변경해야 한다.
     */
    public String toJwkString() {
        return JsonUtil.objectToString(toJwkMap());
    }

    /** 입력 원문이 아닌 최종 키 집합의 표준 JWKS 객체를 캐시하여 반환한다. */
    public String getToken() {

        if (token == null) {
            token = toJwkString();
        }

        return token;
    }

    /**
     * Java 키 구조로 생성기를 선택해 공개 파라미터를 가진 독립 JWK 맵으로 변환한다.
     */
    protected Map<String, String> toJwkMap(PublicKey publicKey, String kid, String use, String alg) {
        if (publicKey == null) {
            return null;
        }

        JwkGenerator jwkGenerator = generator(keyGenMAP, keyType(publicKey));

        return jwkGenerator.toJwk(publicKey, kid, use, alg);
    }

    protected void parse() {
        if (token == null) {
            return;
        }
        try {
            // Object로 읽고 실제 모양을 확인해 JSON 타입의 암묵적 문자열 변환을 막는다.
            Object parsed = JsonUtil.stringToObject(token, Object.class);
            if (!(parsed instanceof Map<?, ?> objMap) || !(objMap.get("keys") instanceof List<?> list)) {
                throw new IllegalArgumentException("JWKS object with keys array required");
            }
            for (Object element : list) {
                if (!(element instanceof Map<?, ?> rawMap)) {
                    throw new IllegalArgumentException("JWK object required");
                }
                Map<String, String> map = new HashMap<String, String>();
                for (String field : List.of(
                        JwtConst.JWK_KTY,
                        JwtConst.JWK_N,
                        JwtConst.JWK_E,
                        JwtConst.JWK_CRV,
                        JwtConst.JWK_X,
                        JwtConst.JWK_Y,
                        JwtConst.JWK_PUB,
                        JwtConst.JWK_KID,
                        JwtConst.JWK_ALG,
                        JwtConst.JWK_USE)) {
                    Object value = rawMap.get(field);
                    if (value != null && !(value instanceof String)) {
                        throw new IllegalArgumentException("JWK field must be string or null: " + field);
                    }
                    if (value instanceof String stringValue) {
                        map.put(field, stringValue);
                    }
                }

                String keyAlg = map.get(JwtConst.JWK_KTY);
                // null 값이어도 개인키 멤버의 존재 자체가 공개키 전용 계약을 위반한다.
                if (("EC".equals(keyAlg) && rawMap.containsKey("d"))
                        || ("AKP".equals(keyAlg) && rawMap.containsKey("priv"))) {
                    throw new IllegalArgumentException("Private JWK fields are not accepted");
                }
                JwkGenerator jwkGenerator = generator(keyGenMAP, keyAlg);

                PublicKey key = jwkGenerator.toPublicKey(map);

                String alg = map.get(JwtConst.JWK_ALG);
                String kid = map.get(JwtConst.JWK_KID);
                String use = map.get(JwtConst.JWK_USE);

                keyList.add(key);

                Optional.ofNullable(kid).ifPresent(v -> kidMap.put(key, v));
                Optional.ofNullable(alg).ifPresent(v -> algMap.put(key, v));
                Optional.ofNullable(use).ifPresent(v -> useMap.put(key, v));
            }
        } catch (CmException e) {
            throw e;
        } catch (RuntimeException e) {
            throw new CmException(e);
        }
    }

    /** Java 알고리즘명과 JOSE kty를 분리한다. 후보 선택 후 생성기가 실제 공개 파라미터를 검증한다. */
    private static String keyType(PublicKey publicKey) {
        try {
            if (publicKey instanceof RSAPublicKey) {
                return "RSA";
            }
            if (publicKey instanceof ECPublicKey) {
                return "EC";
            }
            String algorithm = publicKey.getAlgorithm();
            if ("ML-DSA".equals(algorithm)
                    || "ML-DSA-44".equals(algorithm)
                    || "ML-DSA-65".equals(algorithm)
                    || "ML-DSA-87".equals(algorithm)) {
                return "AKP";
            }
            throw new IllegalArgumentException("Unsupported public key type");
        } catch (CmException exception) {
            throw exception;
        } catch (RuntimeException exception) {
            throw new CmException(exception);
        }
    }

    private static JwkGenerator generator(Map<String, JwkGenerator> generators, String keyType) {
        JwkGenerator jwkGenerator = keyType == null ? null : generators.get(keyType);
        if (jwkGenerator == null) {
            throw new CmException(new IllegalArgumentException("Unsupported or missing JWK kty"));
        }
        return jwkGenerator;
    }

    protected BigInteger getPositiveBigInteger(String value) {
        if (value == null || !value.matches("[A-Za-z0-9_-]+")) {
            throw new IllegalArgumentException("Unsigned Base64URL integer required");
        }
        BigInteger result = new BigInteger(1, Base64Util.decodeUrl(value));
        if (result.signum() <= 0) {
            throw new IllegalArgumentException("Positive RSA parameter required");
        }
        return result;
    }

    protected RSAPublicKey toPublicKey(Map<String, String> map) {
        try {
            if (!"RSA".equals(map.get(JwtConst.JWK_KTY))) {
                throw new IllegalArgumentException("RSA kty required");
            }
            RSAPublicKeySpec spec = new RSAPublicKeySpec(
                    getPositiveBigInteger(map.get(JwtConst.JWK_N)), getPositiveBigInteger(map.get(JwtConst.JWK_E)));

            KeyFactory factory = KeyFactory.getInstance("RSA");

            return (RSAPublicKey) factory.generatePublic(spec);
        } catch (Exception e) {
            throw new CmException(e);
        }
    }
}
