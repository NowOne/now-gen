package com.nowone.web.chat;

import java.net.URI;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.security.spec.PKCS8EncodedKeySpec;
import java.time.*;
import java.util.Base64;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

@ConditionalOnProperty(
        prefix = "now.chat.push",
        name = {"public-key", "private-key", "contact"})
public class WebPushTransport implements PushTransport {
    private final String publicKey;
    private final PrivateKey key;
    private final String contact;
    private final HttpClient client =
            HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();

    public WebPushTransport(
            @Value("${now.chat.push.public-key}") String publicKey,
            @Value("${now.chat.push.private-key}") String privateKey,
            @Value("${now.chat.push.contact}") String contact)
            throws GeneralSecurityException {
        if (!contact.matches("mailto:[a-zA-Z0-9._+%-]+@[a-zA-Z0-9.-]+")
                || Base64.getUrlDecoder().decode(publicKey).length != 65)
            throw new IllegalArgumentException("푸시 연락처 또는 공개 키 형식 오류");
        this.publicKey = publicKey;
        this.contact = contact;
        this.key = KeyFactory.getInstance("EC")
                .generatePrivate(new PKCS8EncodedKeySpec(Base64.getDecoder().decode(privateKey)));
    }

    public String publicKey() {
        return publicKey;
    }

    private static String encode(String value) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }

    // RFC 8292 VAPID. 메시지는 전송하지 않으며 서비스 워커가 로그인 세션으로 대상을 다시 조회한다.
    public int send(URI endpoint, String topic) throws Exception {
        String claims = "{\"aud\":\"https://" + endpoint.getHost() + "\",\"exp\":"
                + (Instant.now().getEpochSecond() + 3600) + ",\"sub\":\"" + contact + "\"}";
        String input = encode("{\"typ\":\"JWT\",\"alg\":\"ES256\"}") + "." + encode(claims);
        Signature signature = Signature.getInstance("SHA256withECDSAinP1363Format");
        signature.initSign(key);
        signature.update(input.getBytes(StandardCharsets.US_ASCII));
        String token = input + "." + Base64.getUrlEncoder().withoutPadding().encodeToString(signature.sign());
        HttpRequest request = HttpRequest.newBuilder(endpoint)
                .timeout(Duration.ofSeconds(5))
                .header("Authorization", "vapid t=" + token + ", k=" + publicKey)
                .header("TTL", "60")
                .header("Topic", topic)
                .POST(HttpRequest.BodyPublishers.noBody())
                .build();
        return client.send(request, HttpResponse.BodyHandlers.discarding()).statusCode();
    }
}
