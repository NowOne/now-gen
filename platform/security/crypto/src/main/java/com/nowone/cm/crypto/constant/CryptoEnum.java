package com.nowone.cm.crypto.constant;

public final class CryptoEnum {

    // 문자열
    public static final String MD_MD5 = "MD5";
    public static final String MD_SHA1 = "SHA1";
    public static final String MD_SHA224 = "SHA224";
    public static final String MD_SHA256 = "SHA256";
    public static final String MD_SHA384 = "SHA384";
    public static final String MD_SHA512 = "SHA512";

    public static final String KEY_AES_128 = "AES_128";
    public static final String KEY_AES_192 = "AES_192";
    public static final String KEY_AES_256 = "AES_256";
    public static final String KEY_SEED_128 = "SEED_128";
    public static final String KEY_ARIA_128 = "ARIA_128";
    public static final String KEY_ARIA_192 = "ARIA_192";
    public static final String KEY_ARIA_256 = "ARIA_256";

    public static final String BLOCK_AES_CBC_NOPAD = "AES_CBC_NOPAD";
    public static final String BLOCK_AES_CBC_PKCS5 = "AES_CBC_PKCS5";
    public static final String BLOCK_AES_GCM_NOPAD = "AES_GCM_NOPAD";
    public static final String BLOCK_SEED_CBC_NOPAD = "SEED_CBC_NOPAD";
    public static final String BLOCK_SEED_CBC_PKCS5 = "SEED_CBC_PKCS5";
    public static final String BLOCK_ARIA_CBC_NOPAD = "ARIA_CBC_NOPAD";
    public static final String BLOCK_ARIA_CBC_PKCS5 = "ARIA_CBC_PKCS5";
    public static final String BLOCK_ARIA_GCM_NOPAD = "ARIA_GCM_NOPAD";

    public static final String KEY_PAIR_RSA_1024 = "RSA_1024";
    public static final String KEY_PAIR_RSA_2048 = "RSA_2048";
    public static final String KEY_PAIR_RSA_4096 = "RSA_4096";

    public static final String PKI_RSA_ECB_PKIC1 = "RSA_ECB_PKIC1";
    public static final String PKI_RSA_ECB_OAEP_SHA1 = "RSA_ECB_OAEP_SHA1";
    public static final String PKI_RSA_ECB_OAEP_SHA256 = "RSA_ECB_OAEP_SHA256";

    public static final String SIGN_HS256 = "HS256";
    public static final String SIGN_HS384 = "HS384";
    public static final String SIGN_HS512 = "HS512";
    public static final String SIGN_RS_SHA1 = "RS_SHA1";
    public static final String SIGN_RS256 = "RS256";
    public static final String SIGN_RS384 = "RS384";
    public static final String SIGN_RS512 = "RS512";
    public static final String SIGN_PS256 = "PS256";
    public static final String SIGN_PS384 = "PS384";
    public static final String SIGN_PS512 = "PS512";

    public static final String MAC_SHA256 = "SHA256";
    public static final String MAC_SHA384 = "SHA384";
    public static final String MAC_SHA512 = "SHA512";

    // 기본 알고리즘 저장하는  키 이름
    public static final String INST_KEY = "KEY";
    public static final String INST_KEY_PAIR = "KEY_PAIR";
    public static final String INST_SIGN = "SIGN";
    public static final String INST_CIPHER = "CIPHER";
    public static final String INST_ASYN_CIPHER = "ASYN_CIPHER";
    public static final String INST_MAC = "MAC";
    public static final String INST_MESSAGE_DIGEST = "MESSAGE_DIGEST";
    public static final String INST_SECURE_RANDOM = "SECURE_RANDOM";
    public static final String INST_KEY_FACTORY = "KEY_FACTORY";

    public static final String PW_PBKDF2_SHA1 = "PBKDF2_SHA1";
    public static final String PW_PBKDF2_SHA256 = "PBKDF2_SHA256";
    public static final String PW_PBKDF2_SHA512 = "PBKDF2_SHA512";

    private CryptoEnum() {}

    public enum PwHashType {
        PBKDF2_SHA1("PBKDF2", 160),
        PBKDF2_SHA256("PBKDF2", 256),
        PBKDF2_SHA512("PBKDF2", 512);

        private final String algorithm;
        private final int length;

        private PwHashType(String algorithm, int length) {
            this.algorithm = algorithm;
            this.length = length;
        }

        public String getAlgorithm() {
            return this.algorithm;
        }

        public int getLength() {
            return this.length;
        }
    }

    public enum BlockKeyType {
        AES_128("AES", 128),
        AES_192("AES", 192),
        AES_256("AES", 256),
        SEED_128("SEED", 128),
        ARIA_128("ARIA", 128),
        ARIA_192("ARIA", 192),
        ARIA_256("ARIA", 256);

        private final String algorithm;
        private final int length;

        private BlockKeyType(String algorithm, int length) {
            this.algorithm = algorithm;
            this.length = length;
        }

        public String getAlgorithm() {
            return this.algorithm;
        }

        public int getLength() {
            return this.length;
        }
    }

    public enum BlockType {
        AES_CBC_NOPAD("AES", "CBC", "NOPAD"),
        AES_CBC_PKCS5("AES", "CBC", "PKCS5"),
        AES_GCM_NOPAD("AES", "GCM", "NOPAD"),
        SEED_CBC_NOPAD("SEED", "CBC", "NOPAD"),
        SEED_CBC_PKCS5("SEED", "CBC", "PKCS5"),
        ARIA_CBC_NOPAD("ARIA", "CBC", "NOPAD"),
        ARIA_CBC_PKCS5("ARIA", "CBC", "PKCS5"),
        ARIA_GCM_NOPAD("ARIA", "GCM", "NOPAD");

        private final String algorithm;
        private final String mode;
        private final String padding;

        private BlockType(String algorithm, String mode, String padding) {
            this.algorithm = algorithm;
            this.mode = mode;
            this.padding = padding;
        }

        public String getAlgorithm() {
            return this.algorithm;
        }

        public String getMode() {
            return this.mode;
        }

        public String getPadding() {
            return this.padding;
        }
    }

    public enum HashType {
        MD5("MD5", 32),
        SHA1("SHA", 40),
        SHA224("SHA", 56),
        SHA256("SHA", 64),
        SHA384("SHA", 96),
        SHA512("SHA", 128);

        private final String algorithm;
        private final int length;

        private HashType(String algorithm, int length) {
            this.algorithm = algorithm;
            this.length = length;
        }

        public String getAlgorithm() {
            return this.algorithm;
        }

        public int getLength() {
            return this.length;
        }
    };

    public enum PkiKeyType {
        RSA_1024("RSA", 1024),
        RSA_2048("RSA", 2048),
        RSA_4096("RSA", 4096);

        private final String algorithm;
        private final int length;

        private PkiKeyType(String algorithm, int length) {
            this.algorithm = algorithm;
            this.length = length;
        }

        public String getAlgorithm() {
            return this.algorithm;
        }

        public int getLength() {
            return this.length;
        }
    }

    public enum PkiType {
        RSA_ECB_PKIC1("RSA", "ECB", "PKIC1"),
        RSA_ECB_OAEP_SHA1("RSA", "ECB", "OAEP_SHA1"),
        RSA_ECB_OAEP_SHA256("RSA", "ECB", "OAEP_SHA256");

        private final String algorithm;
        private final String mode;
        private final String padding;

        private PkiType(String algorithm, String mode, String padding) {
            this.algorithm = algorithm;
            this.mode = mode;
            this.padding = padding;
        }

        public String getAlgorithm() {
            return this.algorithm;
        }

        public String getMode() {
            return this.mode;
        }

        public String getPadding() {
            return this.padding;
        }
    }

    public enum MacType {
        SHA256("SHA", 64),
        SHA384("SHA", 96),
        SHA512("SHA", 128);

        private final String algorithm;
        private final int length;

        private MacType(String algorithm, int length) {
            this.algorithm = algorithm;
            this.length = length;
        }

        public String getAlgorithm() {
            return this.algorithm;
        }

        public int getLength() {
            return this.length;
        }
    }

    public enum KeySpecType {
        PKCS8, // private key
        X509, // public key
        SECRET; // secret key
    }

    public enum RandomType {
        SHA1,
        SHA256_PRNG,
        SHA256_DRBG;
    }

    public enum KeyFactoryType {
        RSA("RSA");

        private final String algorithm;

        private KeyFactoryType(String algorithm) {
            this.algorithm = algorithm;
        }

        public String getAlgorithm() {
            return this.algorithm;
        }
    }

    public enum SignType {
        HS256("HS", 256),
        HS384("HS", 384),
        HS512("HS", 512),

        RS_SHA1("RS", 40),
        RS256("RS", 256),
        RS384("RS", 384),
        RS512("RS", 512),

        PS256("PS", 256),
        PS384("PS", 384),
        PS512("PS", 512);

        private final String algorithm;
        private final int length;

        private SignType(String algorithm, int length) {
            this.algorithm = algorithm;
            this.length = length;
        }

        public String getAlgorithm() {
            return this.algorithm;
        }

        public int getLength() {
            return this.length;
        }

        public boolean isRSA() {
            return this == RS_SHA1
                    || this == RS256
                    || this == RS384
                    || this == RS512
                    || this == PS256
                    || this == PS384
                    || this == PS512;
        }
    }
}
