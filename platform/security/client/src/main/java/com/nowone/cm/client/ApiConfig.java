package com.nowone.cm.client;

import com.nowone.cm.util.StringCheck;
import com.nowone.cm.util.TypeCastUtil;
import java.security.PublicKey;
import java.util.HashMap;
import java.util.Map;

public class ApiConfig {

    private Map<String, String> propMap;

    private PublicKey publicKey;

    private PublicKey signKey;

    public static class Builder {

        private Map<String, String> propMap = new HashMap<>();

        private PublicKey publicKey;

        private PublicKey signKey;

        public Builder() {}

        public Builder(Map<String, String> map) {
            if (map != null && map.size() > 0) {
                for (Map.Entry<String, String> entry : map.entrySet()) {
                    prop(entry.getKey(), entry.getValue());
                }
            }
        }

        public Builder prop(String key, String value) {
            if (StringCheck.isNotEmpty(key) && StringCheck.isNotEmpty(value)) {
                propMap.put(key, value);
            }

            return this;
        }

        public Builder removeProp(String key) {
            propMap.remove(key);

            return this;
        }

        public Builder publicKey(PublicKey publicKey) {
            this.publicKey = publicKey;

            return this;
        }

        public Builder signKey(PublicKey signKey) {
            this.signKey = signKey;

            return this;
        }

        public ApiConfig build() {
            return new ApiConfig(this);
        }
    }

    public static Builder builder() {
        return new Builder();
    }

    public static Builder builder(Map<String, String> map) {
        return new Builder(map);
    }

    public Builder toBuilder() {
        return new Builder(propMap).publicKey(publicKey);
    }

    private ApiConfig(Builder builder) {
        this.propMap = builder.propMap;
        this.publicKey = builder.publicKey;
        this.signKey = builder.signKey;
    }

    public String getProp(String key, String defaultValue) {

        /*
        if( this.propMap == null  ) {
        	logger.info("[BandiSnc Client API] Client Manager not init: call init() method. please, set clientId and Secret!");
        	throw new BandiException(CommonErrorCode.CLIENT_API_NOT_INIT);
        }
        */

        String value = this.propMap.get(key);

        if (value != null && value.length() > 0) {
            return value.trim();
        }

        return defaultValue;
    }

    public String getProp(String key) {
        return this.getProp(key, null);
    }

    public int getPropInt(String key) {
        return getPropInt(key, 0);
    }

    public int getPropInt(String key, int defaultValue) {
        String value = getProp(key);

        return TypeCastUtil.getInt(value, defaultValue);
    }

    public long getPropLong(String key) {
        return getPropLong(key, 0L);
    }

    public long getPropLong(String key, long defaultValue) {
        String value = getProp(key);

        return TypeCastUtil.getLong(value, defaultValue);
    }

    public boolean getPropBoolean(String key) {
        return this.getPropBoolean(key, false);
    }

    public boolean getPropBoolean(String key, boolean defaultValue) {
        String value = getProp(key);

        return TypeCastUtil.getBoolean(value, defaultValue);
    }

    // ==============================

    public String getServerUrl() {
        return getProp(ApiConfigConst.SERVER_URL);
    }

    public String getClientId() {
        return getProp(ApiConfigConst.CLIENT_ID);
    }

    public String getClientSecret() {
        return getProp(ApiConfigConst.CLIENT_SECRET);
    }

    public PublicKey getPublicKey() {
        return this.publicKey;
    }

    public PublicKey getSignKey() {
        return this.signKey;
    }

    public void changePublicKey(String kid, String algo, PublicKey publicKey) {
        this.publicKey = publicKey;

        if (StringCheck.isNotEmpty(kid)) {
            propMap.put(ApiConfigConst.SERVER_PUBLIC_KID, kid);
        }

        if (StringCheck.isNotEmpty(algo)) {
            propMap.put(ApiConfigConst.SERVER_PUBLIC_ALGO, algo);
        }
    }

    public void changeSignKey(String kid, String algo, PublicKey signKey) {
        this.signKey = signKey;

        if (StringCheck.isNotEmpty(kid)) {
            propMap.put(ApiConfigConst.SERVER_SIGN_KID, kid);
        }

        if (StringCheck.isNotEmpty(algo)) {
            propMap.put(ApiConfigConst.SERVER_SIGN_ALGO, algo);
        }
    }
}
