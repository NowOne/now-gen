package com.nowone.cm.client;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.constant.CmParam;
import com.nowone.cm.constant.YnNType;
import com.nowone.cm.util.ClrUtil;
import java.util.HashMap;
import java.util.Map;

public class RequestParam {

    private String configName;

    private String requestUrl;

    private String method;
    private String contentType;
    private String content;

    private boolean useEncrypt = true;

    private boolean isThrow = true;

    /** service provider( client) 별 사용자만 로그인 가능 여부*/
    private boolean spOnly = false;

    private char[] pwChars = null;

    private char[] newPwChars = null;

    private char[] alkIdChars = null;

    /** 모든 요청 데이타를 저장하는 맵 */
    private Map<String, String> paramMap;

    private Map<String, String> headerMap;
    private Map<String, String> cookieMap;

    public static class Builder {

        private String configName = ClientHttpApi.DEFAULT_CONFIG;

        private String requestUrl;

        private String method = "POST";
        private String contentType = "application/x-www-form-urlencoded";
        private String content;

        private char[] pwChars = null;

        private char[] newPwChars = null;

        private char[] alkIdChars = null;

        private Map<String, String> paramMap = new HashMap<String, String>();

        private Map<String, String> headerMap;
        private Map<String, String> cookieMap;

        private boolean useEncrypt = true;

        private boolean isThrow = false;

        private boolean spOnly = false;

        public Builder() {

            initValue();
        }

        public Builder(Map<String, String> map) {
            if (map != null && map.size() > 0) {
                for (Map.Entry<String, String> entry : map.entrySet()) {
                    param(entry.getKey(), entry.getValue());
                }
            }

            initValue();
        }

        public Builder(RequestParam requestParam) {
            this.requestUrl = requestParam.requestUrl;
            this.useEncrypt = requestParam.useEncrypt;

            if (requestParam.paramMap != null) {
                this.paramMap = requestParam.getParamMap();
            }

            if (requestParam.headerMap != null) {
                this.headerMap = requestParam.getHeaderMap();
            }

            if (requestParam.cookieMap != null) {
                this.cookieMap = requestParam.getCookieMap();
            }
        }

        protected void initValue() {
            param(CmParam.IS_CLIENT_API, YnNType.Y.getValue());
        }

        public RequestParam build() {
            return new RequestParam(this);
        }

        public boolean isExist(String key) {
            return paramMap.containsKey(key);
        }

        public Builder param(String key, String value) {
            if (key == null || value == null) {
                return this;
            }

            paramMap.put(key, value);

            return this;
        }

        public Builder remove(String key) {
            paramMap.remove(key);

            return this;
        }

        public Builder configName(String configName) {
            this.configName = configName;

            return this;
        }

        public Builder method(String method) {
            this.method = method;

            return this;
        }

        public Builder contentType(String contentType) {
            this.contentType = contentType;

            return this;
        }

        public Builder content(String content) {
            this.content = content;

            return this;
        }

        public Builder requestUrl(String requestUrl) {
            this.requestUrl = requestUrl;

            return this;
        }

        public Builder clientId(String clientId) {
            return param(CmParam.CLIENT_ID, clientId);
        }

        public Builder secret(String secret) {
            return param(CmParam.CLIENT_SECRET, secret);
        }

        public Builder serverKeyId(String savedKid) {
            return param(CmParam.SERVER_KEY_ID, savedKid);
        }

        /**
         * sign 메세지
         * @param signMsg
         * @return
         */
        public Builder signMsg(String signMsg) {
            return param(CmParam.ENCRYPT_SIGN_MSG, signMsg);
        }

        /*
        public Builder clientRandom(String clientRandom) {
        	return set(CmParam.CLIENT_RANDOM, clientRandom);
        }

        public Builder versionInfo(String versionInfo) {
        	return set(CmParam.CLIENT_API_INFO, versionInfo);
        }
        */

        public Builder tokenLoginType(String tokenLoginType) {
            return param(CmParam.TOKEN_LOGIN_TYPE, tokenLoginType);
        }

        public Builder userId(String userId) {
            return param(CmParam.USER_ID, userId);
        }

        public Builder userPw(String userPw) {
            return pwChars(userPw.toCharArray());
        }

        public Builder newPw(String newPw) {
            return param(CmParam.USER_NEW_PW, newPw);
        }

        public Builder pwChars(char[] pwChars) {
            // 비밀번호 메모리 제거 위해서
            this.pwChars = pwChars;
            return this;
        }

        public Builder newPwChars(char[] newPwChars) {
            this.newPwChars = newPwChars;
            return this;
        }

        public Builder authCode(String authCode) {
            return param(CmParam.AUTH_CODE, authCode);
        }

        public Builder idToken(String idToken) {
            return param(CmParam.ID_TOKEN, idToken);
        }

        public Builder sid(String sid) {
            return param(CmParam.SID, sid); // "p_sid"
        }

        public Builder tokenResponseType(String tokenResType) {
            return param(CmParam.RESPONSE_TYPE, tokenResType);
        }

        public Builder twoFactor(String twoFactor) {
            return param(CmParam.TWO_FACTOR_VALUE, twoFactor);
        }

        public Builder idTokenExpiresIn(String idTokenExpiresIn) {
            return param(CmParam.ID_TOKEN_EXPIRES_IN, idTokenExpiresIn);
        }

        public Builder alk(char[] alkIdChars, String alkType, String alkSite) {
            this.alkIdChars = alkIdChars;
            param(CmParam.ALK_TYPE, alkType);

            return param(CmParam.ALK_SITE, alkSite);
        }

        public Builder redirectUri(String redirectUri) {
            return param(CmParam.REDIRECT_URI, redirectUri);
        }

        public Builder codeVerifier(String codeVerifier) {
            return param(CmParam.CODE_VERIFIER, codeVerifier);
        }

        public Builder twoFactorValue(String twoFactorValue) {
            return param(CmParam.TWO_FACTOR_VALUE, twoFactorValue);
        }

        public Builder onceId(String onceId) {
            return param(CmParam.ONCE_ID, onceId);
        }

        public Builder grantType(String grantType) {
            return param(CmParam.GRANT_TYPE, grantType);
        }

        public Builder oauthExpiresIn(String oauthExpiresIn) {
            return param(CmParam.OAUTH_EXPIRES_IN, oauthExpiresIn);
        }

        public Builder scope(String scope) {
            return param(CmParam.SCOPE, scope);
        }

        public Builder accessToken(String accessToken) {
            return param(CmParam.TOKEN, accessToken);
        }

        public Builder refreshToken(String refreshToken) {
            return param(CmParam.REFRESH_TOKEN, refreshToken);
        }

        public Builder accessType(String accessType) {
            return param(CmParam.ACCESS_TOKEN, accessType);
        }

        public Builder authCheckOnly(boolean authCheckOnly) {
            // 사용자 로그인 검사만
            return param(CmParam.AUTH_CHECK_ONLY, authCheckOnly ? CmConst.YES : CmConst.NO);
        }

        public Builder otpCode(String otpCode) {
            // otp library 중에 jdk 1.8 이상이 있어 문자열 처리
            return param(CmParam.OTP_CODE, otpCode);
        }

        /**
         * 시용자 정보도 같이 돌려줄지 여부
         * @param isClientApi
         * @return
         */
        public Builder withUserInfo(boolean isUserInfo) {
            return param(CmParam.WITH_USER_INFO, isUserInfo ? CmConst.YES : CmConst.NO);
        }

        /**
         * api 호출 시간
         * @param genTime
         * @return
         */
        public Builder genTime(String genTime) {
            return param(CmParam.GEN_TIME, genTime);
        }

        public Builder genTime(long genTime) {
            return genTime(genTime + "");
        }

        /**
         * 호출시 암호화 여부
         * @param useEncrypt
         * @return
         */
        public Builder useEncrypt(boolean useEncrypt) {
            this.useEncrypt = useEncrypt;
            return this;
        }

        /**
         * Service provider( client) 별 사용자만 로그인 가능 여부
         * @param spOnly
         * @return
         */
        public Builder spOnly(boolean spOnly) {
            this.spOnly = spOnly;
            return this;
        }

        public Builder headerMap(Map<String, String> map) {

            if (map != null && map.size() > 0) {

                if (headerMap == null) {
                    headerMap = new HashMap<String, String>();
                }

                for (Map.Entry<String, String> entry : map.entrySet()) {
                    headerMap.put(entry.getKey(), entry.getValue());
                }
            }

            return this;
        }

        public Builder setHeader(String key, String value) {
            if (key == null || value == null) {
                return this;
            }

            if (headerMap == null) {
                this.headerMap = new HashMap<String, String>();
            }

            headerMap.put(key, value);

            return this;
        }

        public Builder removeHeader(String key) {

            if (headerMap == null) {
                return this;
            }

            headerMap.remove(key);

            return this;
        }

        public Builder cookieMap(Map<String, String> map) {

            if (map != null && map.size() > 0) {

                if (cookieMap == null) {
                    cookieMap = new HashMap<String, String>();
                }

                for (Map.Entry<String, String> entry : map.entrySet()) {
                    cookieMap.put(entry.getKey(), entry.getValue());
                }
            }

            return this;
        }

        public Builder setCookie(String key, String value) {
            if (key == null || value == null) {
                return this;
            }

            if (cookieMap == null) {
                this.cookieMap = new HashMap<String, String>();
            }

            cookieMap.put(key, value);

            return this;
        }

        public Builder removeCookie(String key) {

            if (cookieMap == null) {
                return this;
            }

            cookieMap.remove(key);

            return this;
        }

        public Builder isThrow(boolean isThrow) {

            this.isThrow = isThrow;

            return this;
        }
    }

    private RequestParam(Builder builder) {
        this.requestUrl = builder.requestUrl;
        this.method = builder.method;
        this.contentType = builder.contentType;
        this.content = builder.content;

        this.configName = builder.configName;

        this.pwChars = builder.pwChars;
        this.newPwChars = builder.newPwChars;
        this.alkIdChars = builder.alkIdChars;

        this.useEncrypt = builder.useEncrypt;
        this.paramMap = builder.paramMap;
        this.headerMap = builder.headerMap;
        this.cookieMap = builder.cookieMap;

        this.spOnly = builder.spOnly;
        this.isThrow = builder.isThrow;
    }

    public RequestParam(Map<String, String> map) {
        paramMap = new HashMap<String, String>();

        if (map != null && map.size() > 0) {
            for (Map.Entry<String, String> entry : map.entrySet()) {
                paramMap.put(entry.getKey(), entry.getValue());
            }
        }
    }

    public static Builder builder() {
        return new Builder();
    }

    public static Builder builder(Map<String, String> map) {
        return new Builder(map);
    }

    public static Builder builder(RequestParam requestParam) {
        return new Builder(requestParam);
    }

    public boolean isExist(String key) {
        return paramMap.get(key) != null && paramMap.get(key).length() > 0;
    }

    public String get(String key) {
        return paramMap.get(key);
    }

    public String getConfigName() {
        return configName;
    }

    public String getRequestUrl() {
        return this.requestUrl;
    }

    public String getMethod() {
        return method;
    }

    public String getContentType() {
        return contentType;
    }

    public String getContent() {
        return content;
    }

    public char[] getPwChars() {
        return this.pwChars;
    }

    public char[] getNewPwChars() {
        return this.newPwChars;
    }

    public char[] getAlkIdChars() {
        return this.alkIdChars;
    }

    public boolean isEncrypt() {
        return this.useEncrypt;
    }

    public boolean isSpOnly() {
        return this.spOnly;
    }

    public String getClientId() {
        return paramMap.get(CmParam.CLIENT_ID);
    }

    public String getSecret() {
        return paramMap.get(CmParam.CLIENT_SECRET);
    }

    /*
    public String getRemoteIp() {
    	return paramMap.get(CmParam.REMOTE_IP);
    }
    */

    public String getIdToken() {
        return paramMap.get("id_token");
    }

    public String getUserId() {
        return paramMap.get(CmParam.USER_ID);
    }

    public boolean isThrow() {
        return isThrow;
    }

    /**
     * 결과 Map을 복사하여 돌려준다.
     * @return
     */
    public Map<String, String> getParamMap() {

        Map<String, String> returnMap = new HashMap<String, String>();

        if (this.paramMap != null && this.paramMap.size() > 0) {
            for (Map.Entry<String, String> entry : paramMap.entrySet()) {
                returnMap.put(entry.getKey(), entry.getValue());
            }
        }

        return returnMap;
    }

    public Map<String, String> getHeaderMap() {
        Map<String, String> returnMap = new HashMap<String, String>();

        if (this.headerMap != null && this.headerMap.size() > 0) {
            for (Map.Entry<String, String> entry : headerMap.entrySet()) {
                returnMap.put(entry.getKey(), entry.getValue());
            }
        }

        return returnMap;
    }

    public Map<String, String> getCookieMap() {
        Map<String, String> returnMap = new HashMap<String, String>();

        if (this.cookieMap != null && this.cookieMap.size() > 0) {
            for (Map.Entry<String, String> entry : cookieMap.entrySet()) {
                returnMap.put(entry.getKey(), entry.getValue());
            }
        }

        return returnMap;
    }

    public void clear() {

        ClrUtil.clear(pwChars);
        ClrUtil.clear(newPwChars);

        if (paramMap != null) {
            paramMap.clear();
            paramMap = null;
        }

        if (headerMap != null) {
            headerMap.clear();
            headerMap = null;
        }

        if (cookieMap != null) {
            cookieMap.clear();
            cookieMap = null;
        }
    }
}
