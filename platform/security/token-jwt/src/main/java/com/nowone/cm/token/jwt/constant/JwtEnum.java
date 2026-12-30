package com.nowone.cm.token.jwt.constant;

/**
 * 토큰 암호화 알고리즘 상수
 * @author nowone
 *
 */
public final class JwtEnum {

    private JwtEnum() {}

    /**
     * token 응답
     */
    public enum RespType {
        // sso token type
        NONE("none"),
        // SSO_TOKEN("sso_token"),    // sso token
        CODE("code"), // authorization_code
        ID_TOKEN("id_token"), // open id
        TOKEN("token"), // oauth token
        REFRESH_TOKEN("refresh_token"), // oauth access token
        SAML_TOKEN("saml_token") // SAML 토큰
    ;

        private String value;

        private RespType(String value) {
            this.value = value;
        }

        public String getValue() {
            return value;
        }

        public boolean isEqual(String value) {
            return this.value.equals(value);
        }

        public static RespType fromValue(String value) {
            for (RespType v : values()) {
                if (v.getValue().equalsIgnoreCase(value)) {
                    return v;
                }
            }

            throw new IllegalArgumentException();
        }
    }
}
