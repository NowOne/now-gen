package com.nowone.cm.token.constant;

import java.util.Arrays;

/**
 * sso token type
 * @author nowone
 *
 */
public enum TokenResType {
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

    private TokenResType(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    public boolean isEqual(String v) {
        return value.equalsIgnoreCase(v);
    }

    public static TokenResType fromValue(String value) {
        return Arrays.stream(values())
                .filter(v -> v.value.equalsIgnoreCase(value))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown RespType: " + value));
    }
}
