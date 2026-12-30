package com.nowone.cm.client;

import com.nowone.cm.crypto.constant.CryptoEnum;
import com.nowone.cm.crypto.key.InitKeyService;
import com.nowone.cm.crypto.key.impl.SecretInitKeyService;
import com.nowone.cm.crypto.service.CryptoService;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.token.jwt.dto.JwtKey;
import com.nowone.cm.util.Base64Util;
import com.nowone.cm.util.ClrUtil;
import com.nowone.cm.util.StringCheck;
import com.nowone.cm.util.json.JsonUtil;
import com.nowone.cm.web.http.client.HttpUrlConnService.Result;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.security.KeyFactory;
import java.security.PublicKey;
import java.security.spec.KeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public abstract class AbstractClientApiManager {

    private final Logger logger = LoggerFactory.getLogger(AbstractClientApiManager.class);

    protected Map<String, ApiConfig> configMap = new HashMap<>();

    protected boolean initialized = false;

    protected ClientHttpApi clientHttpApi;

    protected CryptoService cryptoService;

    protected String defaultCryptServiceName = "BOUNCY_CASTLE";

    protected CryptoService getCryptoService() {
        return getCryptoService(defaultCryptServiceName);
    }

    /**
     * 암호화 모듈 설정
     * @param cryptServiceName
     * @return
     * @throws CmException
     */
    protected CryptoService getCryptoService(String cryptServiceName) {

        if (cryptoService != null) {
            return cryptoService;
        }

        if (StringCheck.isEmpty(cryptServiceName)) {
            cryptServiceName = defaultCryptServiceName;
        }

        try {

            String className = null;

            if (className == null) {
                if ("BOUNCY_CASTLE".equals(cryptServiceName)) {
                    className = "com.nowone.cm.crypto.service.impl.BouncyCastleCryptoService";
                } else if ("DREAM3_JAVA".equals(cryptServiceName)) {
                    className = "com.nowone.crypto.service.impl.Magic30JavaBaseCryptoService";
                } else if ("DEFAULT".equals(cryptServiceName)) {
                    className = "com.nowone.crypto.service.impl.DefaultBaseCryptoService";
                } else {
                    className = "com.nowone.crypto.service.impl.MagicJavaBaseCryptoService";
                }
            }

            Class<?> c = Class.forName(className);

            // Class.get[Declared]Constructor().newInstance()
            this.cryptoService = (CryptoService) c.getDeclaredConstructor().newInstance();

            // logger.info("[BandiSnc Client API] Load Crypto Service:{}, className:{}", cryptoLibType, className);

            return cryptoService;
        } catch (Exception e) {

            logger.error("getCryptoService error");

            throw new CmException(e);
        }
    }

    /**
     * 초기화는 한 번만 할 수 있다.
     */
    public void init() {

        if (initialized) {
            return;
        }

        String cryptServiceName = null;
        for (Map.Entry<String, ApiConfig> entry : configMap.entrySet()) {
            cryptServiceName = entry.getValue().getProp(ApiConfigConst.CRYPTO_SERVICE);

            if (StringCheck.isNotEmpty(cryptServiceName)) {
                break;
            }
        }

        if (StringCheck.isEmpty(cryptServiceName)) {
            cryptServiceName = defaultCryptServiceName;
        }

        this.clientHttpApi = ClientHttpApi.builder()
                .cryptoService(getCryptoService(cryptServiceName))
                .config(configMap)
                .build();

        initialized = true;
    }

    // config 설정 ==================

    public void setConfig(String propPath) {

        Map<String, String> propMap = loadFromFile(propPath);

        ApiConfig config = ApiConfig.builder(propMap).build();

        setConfig(config);
    }

    public void setConfig(ApiConfig config) {
        setConfig(ClientHttpApi.DEFAULT_CONFIG, config);
    }

    public void setConfig(String confitName, String propPath) {
        Map<String, String> propMap = loadFromFile(propPath);

        ApiConfig config = ApiConfig.builder(propMap).build();
        setConfig(confitName, config);
    }

    public void setConfig(String confitName, ApiConfig config) {
        if (isInit()) {
            return;
        }

        config = applyImportedClientSecret(config);

        String encPublicKey = config.getProp(ApiConfigConst.SERVER_PUBLIC_KEY);
        if (StringCheck.isNotEmpty(encPublicKey)) {
            PublicKey publicKey = this.getPublicKey(encPublicKey);
            String kid = config.getProp(ApiConfigConst.SERVER_PUBLIC_KID);

            config = config.toBuilder()
                    .publicKey(publicKey)
                    .prop(ApiConfigConst.SERVER_PUBLIC_KID, kid)
                    .build();
        }

        configMap.put(confitName, config);
    }

    private ApiConfig applyImportedClientSecret(ApiConfig config) {
        String clientInfoPath = config.getProp(ApiConfigConst.CLIENT_INFO_PATH);
        String inlineSecret = config.getProp(ApiConfigConst.CLIENT_ENC_SECRET);
        boolean fromFile = StringCheck.isNotEmpty(clientInfoPath);
        if (!fromFile && StringCheck.isEmpty(inlineSecret)) {
            return config;
        }

        try {
            // 명시된 파일이 우선한다. 선택한 입력에 문제가 있어도 인라인이나 평문으로 전환하지 않는다.
            String yeksthash = fromFile ? loadClientInfoFromFile(clientInfoPath) : inlineSecret;
            String bdskisv = config.getProp(ApiConfigConst.CLIENT_SN_BDSKISV);
            if (StringCheck.isEmpty(yeksthash) || StringCheck.isEmpty(bdskisv)) {
                throw new CmException(CmErrorCode.CRYPTO_ERROR);
            }

            String clientSecret = decryptoSecret(yeksthash, bdskisv);
            if (StringCheck.isEmpty(clientSecret)) {
                throw new CmException(CmErrorCode.CRYPTO_ERROR);
            }
            return config.toBuilder()
                    .prop(ApiConfigConst.CLIENT_SECRET, clientSecret)
                    .build();
        } catch (RuntimeException e) {
            // 파일 경로, 공급자 메시지, 구조화된 인자와 원인을 호출자에게 전달하지 않는다.
            throw new CmException(CmErrorCode.CRYPTO_ERROR);
        }
    }

    public boolean isInit() {
        return initialized;
    }

    // == properties =============
    /**
     * 프로퍼티 파일을 로딩한다.
     * @param propPath
     * @return
     * @throws CmException
     */
    protected Map<String, String> loadFromFile(String propPath) {

        InputStream is = null;
        try {

            if (propPath.startsWith("classpath:")) {
                // classpath에 있을 경우
                String subPropPath = propPath.substring("classpath:".length());
                is = ClassLoader.getSystemResourceAsStream(subPropPath);
            } else {
                is = new FileInputStream(propPath);
            }

            Properties props = new Properties();
            props.load(is);

            Map<String, String> propMap = new HashMap<>();

            for (String key : props.stringPropertyNames()) {
                propMap.put(key, props.getProperty(key));
            }

            return propMap;
        } catch (IOException e) {

            logger.error("loadFromFile error", e);

            throw new CmException(e);
        } finally {
            if (is != null) {
                try {
                    is.close();
                } catch (IOException e) {
                    // todo nothing
                }
            }
        }
    }

    /**
     * 명시된 비밀 파일에서 기존 암호화 값을 읽는다.
     * @param clientInfoPath
     * @return
     * @throws CmException
     */
    protected String loadClientInfoFromFile(String clientInfoPath) {

        if (clientInfoPath == null) {
            return null;
        }

        try (InputStream is = new FileInputStream(clientInfoPath)) {
            Properties props = new Properties();
            props.load(is);

            return props.getProperty(ApiConfigConst.YEKST_HASH);
        } catch (IOException | IllegalArgumentException | SecurityException e) {
            throw new CmException(CmErrorCode.CRYPTO_ERROR);
        }
    }

    // public key =======================

    protected PublicKey getPublicKey(String encPublicKey) {
        byte[] pubBytes = Base64Util.decode(encPublicKey);

        return getPublicKey(pubBytes);
    }

    /**
     * byte[]를 이용해서 공개키를 생성한다.
     * @param keyBytes
     * @return
     * @throws CmException
     */
    protected PublicKey getPublicKey(byte[] keyBytes) {
        if (keyBytes == null) {
            return null;
        }

        KeySpec keySpec = new X509EncodedKeySpec(keyBytes);
        try {
            KeyFactory kf = KeyFactory.getInstance("RSA");
            PublicKey publicKey = kf.generatePublic(keySpec);

            return publicKey;
        } catch (Exception e) {
            logger.error("getPublicKey error", e);

            throw new CmException(CmErrorCode.CRYPTO_ERROR, e);
        } finally {
            ClrUtil.clear(keyBytes);
        }
    }

    /**
     * 암호화된 secret 복호화
     * @param yeksthash
     * @param bdskisv
     * @return
     */
    protected String decryptoSecret(String yeksthash, String bdskisv) {
        int ivSeparator = yeksthash.indexOf(':');
        String body = ivSeparator < 0 ? yeksthash : yeksthash.substring(0, ivSeparator);
        int partSeparator = body.indexOf('.');
        // 기존 split이 무시하던 여분 필드나 명시됐지만 누락된 IV는 통과시키지 않는다.
        if (partSeparator <= 0
                || partSeparator == body.length() - 1
                || body.indexOf('.', partSeparator + 1) >= 0
                || (ivSeparator >= 0
                        && (ivSeparator == yeksthash.length() - 1 || yeksthash.indexOf(':', ivSeparator + 1) >= 0))) {
            throw new CmException(CmErrorCode.CRYPTO_ERROR);
        }

        byte[] resultBytes = null;

        try {

            InitKeyService initKeyService =
                    new SecretInitKeyService(getCryptoService(), bdskisv, CryptoEnum.BlockType.ARIA_CBC_PKCS5);

            resultBytes = initKeyService.decrypt(yeksthash);

            return Base64Util.toBase64(resultBytes);
        } finally {
            ClrUtil.clear(resultBytes);
        }
    }

    /**
     * jwk 형식의 sign key를 가져온다.
     * @param configName
     */
    protected void signKeyFromServer(String configName) {
        RequestParam param = RequestParam.builder()
                .configName(configName)
                .requestUrl("/api/key/signjwk")
                .useEncrypt(false)
                .build();

        Result result = clientHttpApi.call(param);

        String content = result.getContent();

        JwtKey jwtKey = JwtKey.builder().token(content).build();

        ApiConfig config = configMap.get(configName);

        PublicKey signKey = jwtKey.getKeyList().get(0);
        if (config != null && signKey != null) {
            String kid = jwtKey.getKid(signKey);
            String algo = jwtKey.getAlgo(signKey);

            config.changeSignKey(kid, algo, signKey);
        }
    }

    /**
     * 서버의 public key를 가져온다.
     */
    protected void publicKeyFromServer(String configName) {
        RequestParam param = RequestParam.builder()
                .configName(configName)
                .requestUrl("/api/key/public")
                .useEncrypt(false)
                .build();

        Result result = clientHttpApi.call(param);

        String content = result.getContent();

        Map<String, String> dataMap = JsonUtil.toStringMap(content);

        ApiConfig config = configMap.get(configName);

        if (config != null) {
            String kid = dataMap.get(ApiConfigConst.SERVER_PUBLIC_KID);
            String encPublicKey = dataMap.get(ApiConfigConst.SERVER_PUBLIC_KEY);
            String algo = dataMap.get(ApiConfigConst.SERVER_PUBLIC_ALGO);

            PublicKey publicKey = this.getPublicKey(encPublicKey);

            if (publicKey != null) {
                config.changePublicKey(kid, algo, publicKey);
            }

            // sign
            String signKid = dataMap.get(ApiConfigConst.SERVER_SIGN_KID);
            String signEncPublicKey = dataMap.get(ApiConfigConst.SERVER_SIGN_KEY);
            String signAlgo = dataMap.get(ApiConfigConst.SERVER_SIGN_ALGO);

            PublicKey signKey = this.getPublicKey(signEncPublicKey);

            if (signKey != null) {
                config.changeSignKey(signKid, signAlgo, signKey);
            }
        }
    }

    /**
     * api call TODO: 후처리 필요
     * @param param
     * @return
     */
    public String call(RequestParam param) {

        ApiConfig config = configMap.get(param.getConfigName());
        if (config.getPublicKey() == null || config.getSignKey() == null) {
            // public key가 없으면 서버에서 가져온다.
            publicKeyFromServer(param.getConfigName());
        }

        Result result = clientHttpApi.call(param);

        return result.getContent();
    }
}
