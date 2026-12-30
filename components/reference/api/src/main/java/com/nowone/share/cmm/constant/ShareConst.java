package com.nowone.share.cmm.constant;

public class ShareConst {

    /**
     * Cache Key
     */
    public static class CacheKey {

        public static final String COMMON_IP_PREFIX = "COMMON_IP:";

        public static final String CONFIG_MAP_PREFIX = "SHARE_CONFIG_MAP:";

        public static final String SHARE_CODE_PREFIX = "SHARE_CODE:";

        public static String configMap(String compOid) {
            return CONFIG_MAP_PREFIX + compOid;
        }

        public static String shareCode(String compOid, String codeType) {
            return SHARE_CODE_PREFIX + compOid + ":" + codeType;
        }

        public static String commonIp(String compOid) {
            return COMMON_IP_PREFIX + compOid;
        }
    }
}
