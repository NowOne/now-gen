package com.nowone.cm.passwd.abst;

import com.nowone.cm.crypto.param.CryptoResult;
import com.nowone.cm.crypto.param.HashCryptoParam;
import com.nowone.cm.crypto.service.CryptoService;
import com.nowone.cm.passwd.IPasswordEncoder;
import com.nowone.cm.passwd.PasswdConst;
import com.nowone.cm.util.Base64Util;
import com.nowone.cm.util.ByteUtil;
import com.nowone.cm.util.ClrUtil;
import com.nowone.cm.util.HexUtil;
import java.nio.CharBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public abstract class AbstractPasswordEncoder implements IPasswordEncoder {

    private final Logger logger = LoggerFactory.getLogger(getClass());

    protected String algorithm = PasswdConst.SHA_512;

    protected CryptoService cryptoService;

    protected String encode = PasswdConst.HEX;

    // 기존 하위 클래스와의 호환을 위해 유지한다. 기본 비교 규칙은 저장 형식으로 정한다.
    protected boolean isCaseSensitive = false;

    public AbstractPasswordEncoder() {
        this(null, PasswdConst.SHA_512);
    }

    public AbstractPasswordEncoder(CryptoService cryptoService) {
        this(cryptoService, PasswdConst.SHA_512);
    }

    public AbstractPasswordEncoder(CryptoService cryptoService, String algorithm) {
        this(cryptoService, algorithm, PasswdConst.HEX, false);
    }

    public AbstractPasswordEncoder(CryptoService cryptoService, String algorithm, String encode) {
        this(cryptoService, algorithm, encode, false);
    }

    public AbstractPasswordEncoder(
            CryptoService cryptoService, String algorithm, String encode, boolean isCaseSensitive) {
        if (!isSupported(algorithm)) {
            throw new IllegalArgumentException("Unsupported password algorithm: " + algorithm);
        }
        String format = encode == null ? PasswdConst.HEX : encode.toUpperCase(Locale.ROOT);
        if (!PasswdConst.HEX.equals(format)
                && !PasswdConst.BASE64.equals(format)
                && !PasswdConst.BASE64URL.equals(format)) {
            throw new IllegalArgumentException("Unsupported password format: " + encode);
        }
        this.algorithm = algorithm;
        this.cryptoService = cryptoService;
        this.encode = format;
        this.isCaseSensitive = isCaseSensitive;
    }

    protected char[] toCharArray(CharSequence charSequence) {
        final int numChars = charSequence.length();
        char[] charArray = new char[numChars];
        if (charSequence instanceof CharBuffer charBuffer) {
            charBuffer.duplicate().get(charArray);
        } else {
            for (int i = 0; i < numChars; i++) {
                charArray[i] = charSequence.charAt(i);
            }
        }
        return charArray;
    }

    /** 쓰기 가능한 입력 버퍼만 논리 범위에서 지우고 원본 위치·한계·마크는 유지한다. */
    protected void clearInputBuffer(CharSequence input) {
        if (input instanceof CharBuffer charBuffer && !charBuffer.isReadOnly()) {
            CharBuffer view = charBuffer.duplicate();
            for (int index = view.position(); index < view.limit(); index++) {
                view.put(index, '\0');
            }
        }
    }

    protected String byteToString(byte[] bytes) {

        if (PasswdConst.BASE64.equals(encode)) {
            return Base64Util.toBase64(bytes);
        } else if (PasswdConst.BASE64URL.equals(encode)) {
            return Base64Util.toBase64Url(bytes);
        }

        return HexUtil.toHex(bytes);
    }

    protected String getEncode() {
        return this.encode;
    }

    protected String getAlgorithm() {
        return this.algorithm;
    }

    /**
     * 비밀번호가 이미 암호화 된 값으로 보내주는 경우 내부적으로 암복호화 하지 않는다.
     * @return
     */
    protected boolean isRaw() {
        return PasswdConst.NONE.equals(algorithm);
    }

    /**
     * 지원하는 알고리즘 여부
     * @param algorithm
     * @return
     */
    protected boolean isSupported(String algorithm) {

        if (algorithm == null) {
            return false;
        }

        if (PasswdConst.SHA_512.equals(algorithm)
                || PasswdConst.SHA_384.equals(algorithm)
                || PasswdConst.SHA_256.equals(algorithm)
                || PasswdConst.SHA_1.equals(algorithm)
                || PasswdConst.MD5.equals(algorithm)
                || PasswdConst.NONE.equals(algorithm)) {

            return true;
        }

        return false;
    }

    protected byte[] digestMsg(byte[] source, String algorithm) throws NoSuchAlgorithmException {

        if (cryptoService != null) {

            HashCryptoParam param =
                    HashCryptoParam.builder().msgBytes(source).algo(algorithm).build();
            CryptoResult result = cryptoService.digestMsg(param);
            try {
                return result.getResult();
            } finally {
                result.clear();
            }
        }

        MessageDigest digest = MessageDigest.getInstance(algorithm);
        digest.reset();
        digest.update(source);

        return digest.digest();
    }

    @Override
    public CharSequence getSaltPassword(CharSequence rawPassword, String salt) {
        if (rawPassword == null || salt == null) {
            return rawPassword;
        }
        char[] saltArray = salt.toCharArray();
        char[] password = null;
        try {
            password = toCharArray(rawPassword);
            return CharBuffer.wrap(ByteUtil.merge(saltArray, password));
        } finally {
            ClrUtil.clear(saltArray);
            ClrUtil.clear(password);
            clearInputBuffer(rawPassword);
        }
    }

    @Override
    public String encode(CharSequence rawPassword, String salt) {
        CharSequence saltedPassword = getSaltPassword(rawPassword, salt);
        try {
            return encode(saltedPassword);
        } finally {
            if (saltedPassword != rawPassword) {
                clearInputBuffer(saltedPassword);
            }
        }
    }

    @Override
    public String encode(CharSequence rawPassword) {

        if (rawPassword == null) {
            return null;
        }

        if (isRaw()) {
            return rawPassword.toString();
        }

        byte[] source = null;
        byte[] digest = null;
        char[] rawCharArray = null;
        try {
            rawCharArray = toCharArray(rawPassword);
            source = ByteUtil.charsToBytes(rawCharArray, true);
            digest = digestMsg(source, algorithm);
            return byteToString(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("Unexpected unsupported algorithm: " + algorithm, e);
        } finally {
            ClrUtil.clear(source);
            ClrUtil.clear(digest);
            ClrUtil.clear(rawCharArray);
            clearInputBuffer(rawPassword);
        }
    }

    @Override
    public boolean matches(CharSequence rawPassword, String encodedPassword) {
        if (!canVerify(rawPassword, encodedPassword)) {
            return false;
        }

        String computed = this.encode(rawPassword);
        if (isRaw()) {
            // NONE은 해시가 아닌 원문 표현이므로 형식 정규화나 문자 인코딩을 거치지 않는다.
            return encodedPassword.equals(computed);
        }
        if (PasswdConst.HEX.equalsIgnoreCase(encode)) {
            return constantTimeEquals(encodedPassword.toLowerCase(Locale.ROOT), computed.toLowerCase(Locale.ROOT));
        }
        return constantTimeEquals(encodedPassword, computed);
    }

    @Override
    public boolean matches(CharSequence rawPassword, String salt, String encodedPassword) {
        if (!canVerify(rawPassword, encodedPassword)) {
            return false;
        }
        CharSequence saltedPassword = getSaltPassword(rawPassword, salt);
        try {
            return matches(saltedPassword, encodedPassword);
        } finally {
            if (saltedPassword != rawPassword) {
                clearInputBuffer(saltedPassword);
            }
        }
    }

    private boolean canVerify(CharSequence rawPassword, String encodedPassword) {
        if (encodedPassword == null || encodedPassword.isEmpty()) {
            logger.warn("encodedPassword is null or empty.");
            return false;
        }
        return rawPassword != null;
    }

    /** 정규 저장 표현을 바이트 단위로 비교하고 비교용 배열을 지운다. */
    protected static boolean constantTimeEquals(String expected, String computed) {
        byte[] expectedBytes = expected.getBytes(StandardCharsets.UTF_8);
        byte[] computedBytes = null;
        try {
            computedBytes = computed.getBytes(StandardCharsets.UTF_8);
            return MessageDigest.isEqual(expectedBytes, computedBytes);
        } finally {
            ClrUtil.clear(expectedBytes);
            ClrUtil.clear(computedBytes);
        }
    }
}
