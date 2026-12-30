package com.nowone.cm.token.jwt.dto;

import com.nowone.cm.crypto.constant.CryptoEnum;
import com.nowone.cm.token.jwt.constant.JwtEnum;
import java.security.Key;
import java.security.KeyPair;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.ToString;

/**
 * Token 생성 정보
 */
public class JwtToken {

    @Getter
    @ToString
    @Builder(toBuilder = true)
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Token {

        private Sign sign; // sign

        private String encType; // 암호화

        private String token;

        private JwtEnum.RespType respType;

        private Map<String, Object> payload;
    }

    @Getter
    @ToString
    @Builder(toBuilder = true)
    @AllArgsConstructor
    @NoArgsConstructor
    public static class Sign {
        /** 토큰 암호화 알고리즘 */
        private CryptoEnum.SignType signType;

        /** 암호화 key */
        private Key secretKey;

        /** 비대칭 키  */
        private KeyPair keyPair;

        /** 키 아이디 (비대칭키 아이디) */
        private String kid;
    }

    @Getter
    @ToString
    @Builder(toBuilder = true)
    @AllArgsConstructor
    @NoArgsConstructor
    public static class Check {

        private Sign sign; // sign

        @Builder.Default
        private boolean throwError = false; // 검사실패시 에러 발생 여부

        /** 생성된 토큰 */
        private String token;

        private String providerValue; // 이서버에 발행한 토큰이 맞는지 검사
    }
}
