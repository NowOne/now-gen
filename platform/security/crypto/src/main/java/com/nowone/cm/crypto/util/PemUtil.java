package com.nowone.cm.crypto.util;

import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.util.Base64Util;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.security.KeyFactory;
import java.security.NoSuchAlgorithmException;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.cert.Certificate;
import java.security.cert.CertificateEncodingException;
import java.security.cert.CertificateException;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.InvalidKeySpecException;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.regex.Pattern;

public class PemUtil {

    public static final String CERTIFICATE_BEGIN = "-----BEGIN CERTIFICATE-----";
    public static final String CERTIFICATE_END = "-----END CERTIFICATE-----";

    public static final String PUBLIC_KEY_BEGIN = "-----BEGIN PUBLIC KEY-----";
    public static final String PUBLIC_KEY_END = "-----END PUBLIC KEY-----";

    public static final String PRIVATE_KEY_BEGIN = "-----BEGIN PRIVATE KEY-----";
    public static final String PRIVATE_KEY_END = "-----END PRIVATE KEY-----";

    public static final String PRIVATE_KEY_RSA_BEGIN = "-----BEGIN RSA PRIVATE KEY-----";
    public static final String PRIVATE_KEY_RSA_END = "-----END RSA PRIVATE KEY-----";

    private static final Pattern LINE_BREAK_64 = Pattern.compile("(.{64})");

    private static final int MAX_PEM_LENGTH = 1024 * 1024;

    private static final Pattern BASE64_BODY = Pattern.compile("[A-Za-z0-9+/=\\s]+");

    public static String convertToPem(byte[] bytes) {

        if (bytes == null || bytes.length == 0) {
            return null;
        }

        String b64 = LINE_BREAK_64.matcher(Base64Util.toBase64(bytes)).replaceAll("$1\n");

        if (b64.isEmpty() || b64.charAt(b64.length() - 1) != '\n') {
            b64 += "\n";
        }

        return b64;
    }

    public static String convertToPem(byte[] bytes, String begin, String end) {
        String cert_begin = begin + "\n";
        String end_cert = end + "\n";
        String b64 = convertToPem(bytes);

        return cert_begin + b64 + end_cert;
    }

    public static String convertToPem(PublicKey publicKey) {
        return convertToPem(publicKey.getEncoded(), PUBLIC_KEY_BEGIN, PUBLIC_KEY_END);
    }

    private static byte[] decodePem(String pem, String begin, String end) {
        if (pem == null || pem.length() > MAX_PEM_LENGTH) {
            throw new CmException(CmErrorCode.CRYPTO_ERROR, "Invalid PEM size");
        }

        String value = pem.strip();

        if (!value.startsWith(begin) || !value.endsWith(end)) {
            throw new CmException(CmErrorCode.CRYPTO_ERROR, "Invalid PEM format");
        }

        String body =
                value.substring(begin.length(), value.length() - end.length()).strip();

        if (body.isEmpty() || !BASE64_BODY.matcher(body).matches()) {
            throw new CmException(CmErrorCode.CRYPTO_ERROR, "Invalid PEM Base64 body");
        }

        try {
            return Base64Util.decode(body.replaceAll("\\s+", ""));
        } catch (IllegalArgumentException e) {
            throw new CmException(CmErrorCode.CRYPTO_ERROR, e);
        }
    }

    /**
     * (PKCS#8) PKCS8EncodedKeySpec
     * @param privateKey
     * @return
     * @throws CertificateEncodingException
     */
    public static String convertToPem(PrivateKey privateKey) {
        return convertToPem(privateKey.getEncoded(), PRIVATE_KEY_BEGIN, PRIVATE_KEY_END);
    }

    public static String convertToPem(Certificate cert) {
        try {
            return convertToPem(cert.getEncoded(), CERTIFICATE_BEGIN, CERTIFICATE_END);
        } catch (CertificateEncodingException e) {
            throw new CmException(CmErrorCode.CRYPTO_ERROR, e);
        }
    }

    public static X509Certificate certificateFromCert(String pem) {

        try {
            byte[] encoded = decodePem(pem, CERTIFICATE_BEGIN, CERTIFICATE_END);
            InputStream inputStream = new ByteArrayInputStream(encoded);

            CertificateFactory cf = CertificateFactory.getInstance("X.509");
            return (X509Certificate) cf.generateCertificate(inputStream);
        } catch (CertificateException e) {
            throw new CmException(CmErrorCode.CRYPTO_ERROR, e);
        }
    }

    public static PublicKey publicKeyFromCert(String pem) {
        try {
            byte[] encoded = decodePem(pem, CERTIFICATE_BEGIN, CERTIFICATE_END);
            InputStream inputStream = new ByteArrayInputStream(encoded);

            CertificateFactory cf = CertificateFactory.getInstance("X.509");
            X509Certificate cert = (X509Certificate) cf.generateCertificate(inputStream);
            PublicKey publicKey = cert.getPublicKey();

            return publicKey;
        } catch (CertificateException e) {
            throw new CmException(CmErrorCode.CRYPTO_ERROR, e);
        }
    }

    public static PublicKey publicKeyFromPem(String pem) {

        if (pem.startsWith(CERTIFICATE_BEGIN)) {
            return publicKeyFromCert(pem);
        }

        try {
            byte[] encoded = decodePem(pem, PUBLIC_KEY_BEGIN, PUBLIC_KEY_END);
            KeyFactory kf = KeyFactory.getInstance("RSA");
            RSAPublicKey publicKey = (RSAPublicKey) kf.generatePublic(new X509EncodedKeySpec(encoded));
            return publicKey;
        } catch (Exception e) {
            throw new CmException(CmErrorCode.CRYPTO_ERROR, e);
        }
    }

    public static PrivateKey privateKeyFromPem(String pem) throws NoSuchAlgorithmException, InvalidKeySpecException {

        if (pem.startsWith(PRIVATE_KEY_RSA_BEGIN)) {
            return privateKeyFromRSAPem(pem);
        }

        try {
            byte[] encoded = decodePem(pem, PRIVATE_KEY_BEGIN, PRIVATE_KEY_END);
            KeyFactory kf = KeyFactory.getInstance("RSA");
            PKCS8EncodedKeySpec keySpec = new PKCS8EncodedKeySpec(encoded);
            RSAPrivateKey privateKey = (RSAPrivateKey) kf.generatePrivate(keySpec);
            return privateKey;
        } catch (Exception e) {
            throw new CmException(CmErrorCode.CRYPTO_ERROR, e);
        }
    }

    public static PrivateKey privateKeyFromRSAPem(String pem) {

        try {
            String rawStr = pem.replace(PRIVATE_KEY_RSA_BEGIN, "");
            rawStr = rawStr.replace(PRIVATE_KEY_RSA_END, "");
            rawStr = rawStr.replace("\n", "");

            byte[] pkcs1Bytes = decodePem(pem, PRIVATE_KEY_RSA_BEGIN, PRIVATE_KEY_RSA_END);

            // https://github.com/Mastercard/client-encryption-java/blob/master/src/main/java/com/mastercard/developer/utils/EncryptionUtils.java
            // We can't use Java internal APIs to parse ASN.1 structures, so we build a PKCS#8 key Java can understand
            int pkcs1Length = pkcs1Bytes.length;
            int totalLength = pkcs1Length + 22;
            byte[] pkcs8Header = new byte[] {
                0x30,
                (byte) 0x82,
                (byte) ((totalLength >> 8) & 0xff),
                (byte) (totalLength & 0xff), // Sequence + total length
                0x2,
                0x1,
                0x0, // Integer (0)
                0x30,
                0xD,
                0x6,
                0x9,
                0x2A,
                (byte) 0x86,
                0x48,
                (byte) 0x86,
                (byte) 0xF7,
                0xD,
                0x1,
                0x1,
                0x1,
                0x5,
                0x0, // Sequence: 1.2.840.113549.1.1.1, NULL
                0x4,
                (byte) 0x82,
                (byte) ((pkcs1Length >> 8) & 0xff),
                (byte) (pkcs1Length & 0xff) // Octet string + length
            };

            byte[] pkcs8bytes = new byte[pkcs8Header.length + pkcs1Bytes.length];
            System.arraycopy(pkcs8Header, 0, pkcs8bytes, 0, pkcs8Header.length);
            System.arraycopy(pkcs1Bytes, 0, pkcs8bytes, pkcs8Header.length, pkcs1Bytes.length);

            KeyFactory kf = KeyFactory.getInstance("RSA");
            PKCS8EncodedKeySpec keySpec = new PKCS8EncodedKeySpec(pkcs8bytes);
            RSAPrivateKey privateKey = (RSAPrivateKey) kf.generatePrivate(keySpec);
            return privateKey;
        } catch (Exception e) {
            throw new CmException(CmErrorCode.CRYPTO_ERROR, e);
        }
    }
}
