package com.nowone.cm.client;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;

import com.nowone.cm.constant.CmParam;
import com.nowone.cm.crypto.key.CmKeyBundle;
import com.nowone.cm.crypto.msg.MsgDecrypt;
import com.nowone.cm.crypto.msg.MsgEncrypt;
import com.nowone.cm.crypto.service.CryptoService;
import com.nowone.cm.crypto.service.impl.BouncyCastleCryptoService;
import com.nowone.cm.crypto.service.impl.DefaultMsgCryptoService;
import com.nowone.cm.util.Base64Util;
import com.nowone.cm.util.json.JsonUtil;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentLinkedQueue;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;

abstract class ClientApiContractFixture {
    static final String LOGIN = "/api/sso/login";
    static final String TOKEN = "/api/sso/token";
    static final String CHECK_TOKEN = "/api/sso/checktoken";
    static final String PUBLIC_KEY = "/api/key/public";
    static final String CLIENT_ID = "contract-client";
    static final String NAMED_ID = "named-contract-client";
    static final String CLIENT_SECRET = "test-only-secret";
    static final String USER = "contract user";
    static final String PASSWORD = "contract password";
    static final String ALK_ID = "contract alk";
    static final String CODE = "contract + code";
    static final String TOKEN_VALUE = "contract + token";

    final CryptoService cryptoService = new BouncyCastleCryptoService();
    private final ConcurrentLinkedQueue<Request> received = new ConcurrentLinkedQueue<>();
    private HttpServer server;
    private KeyPair keyPair;

    @BeforeEach
    void startContractServer() throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        keyPair = generator.generateKeyPair();
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", this::respond);
        server.start();
    }

    @AfterEach
    void stopContractServer() {
        if (server != null) {
            server.stop(0);
        }
    }

    ApiConfig config(String clientId, boolean withPublicKey) {
        ApiConfig.Builder builder = ApiConfig.builder()
                .prop(
                        ApiConfigConst.SERVER_URL,
                        "http://127.0.0.1:" + server.getAddress().getPort())
                .prop(ApiConfigConst.CLIENT_ID, clientId)
                .prop(ApiConfigConst.CLIENT_SECRET, CLIENT_SECRET);
        if (withPublicKey) {
            builder.publicKey(keyPair.getPublic());
        }
        return builder.build();
    }

    String publicKeyResponse() {
        String publicKey = Base64Util.toBase64Url(keyPair.getPublic().getEncoded());
        return JsonUtil.objectToString(Map.of(
                ApiConfigConst.SERVER_PUBLIC_KEY, publicKey,
                ApiConfigConst.SERVER_SIGN_KEY, publicKey));
    }

    List<Request> requests() {
        return new ArrayList<>(received);
    }

    static Map<String, String> assertRequest(Request request, String path, String clientId, boolean encrypted) {
        assertThat(request.path()).isEqualTo(path);
        assertThat(request.method()).isEqualTo("POST");
        assertThat(request.contentType()).isEqualTo("application/x-www-form-urlencoded");
        assertThat(request.encrypted()).isEqualTo(encrypted);
        assertThat(request.fields())
                .containsEntry(CmParam.CLIENT_ID, clientId)
                .containsEntry(CmParam.CLIENT_SECRET, CLIENT_SECRET);
        return request.fields();
    }

    static void assertPassword(Map<String, String> fields) {
        assertThat(fields).containsEntry(CmParam.USER_ID, USER).doesNotContainKey(CmParam.USER_PW);
        assertThat(fields.get(CmParam.USER_PW_ENC)).isNotBlank().isNotEqualTo(PASSWORD);
    }

    static void assertAlk(Map<String, String> fields) {
        assertThat(fields)
                .containsEntry(CmParam.ALK_TYPE, "GPKI")
                .containsEntry(CmParam.ALK_SITE, "normal")
                .doesNotContainKey(CmParam.ALK_ID);
        assertThat(fields.get(CmParam.ALK_ID_ENC)).isNotBlank().isNotEqualTo(ALK_ID);
    }

    static String response(String path) {
        return switch (path) {
            case LOGIN -> "{\"login\":\"accepted\"}";
            case TOKEN -> "{\"token\":\"issued\"}";
            case CHECK_TOKEN -> "{\"valid\":\"true\"}";
            default -> throw new IllegalArgumentException("Unexpected endpoint: " + path);
        };
    }

    private void respond(HttpExchange exchange) throws IOException {
        try (exchange) {
            String path = exchange.getRequestURI().getPath();
            Map<String, String> form = readForm(exchange);
            String body = path.equals(PUBLIC_KEY) ? publicKeyResponse() : response(path);
            boolean encrypted = form.containsKey(CmParam.ENCRYPT_DATA);
            Map<String, String> fields = form;
            if (encrypted) {
                MsgDecrypt request = new DefaultMsgCryptoService(cryptoService).msgDecrypt(form, keyPair.getPrivate());
                try {
                    fields = request.decrypt();
                    CmKeyBundle keyBundle = request.getKeyBundle();
                    MsgEncrypt reply = MsgEncrypt.builder(cryptoService)
                            .source(body)
                            .dataKey(keyBundle.getKeyBytes())
                            .blockAlgo(keyBundle.getAlgo())
                            .encoding(request.getEncoding())
                            .isEncKey(false)
                            .build();
                    try {
                        body = JsonUtil.objectToString(Map.of(CmParam.ENCRYPT_DATA, reply.encryptString()));
                    } finally {
                        reply.clear();
                    }
                } finally {
                    request.clear();
                }
            }
            received.add(new Request(
                    path,
                    exchange.getRequestMethod(),
                    exchange.getRequestHeaders().getFirst("Content-Type"),
                    encrypted,
                    fields));
            byte[] bytes = body.getBytes(UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
            exchange.sendResponseHeaders(200, bytes.length);
            exchange.getResponseBody().write(bytes);
        }
    }

    private static Map<String, String> readForm(HttpExchange exchange) throws IOException {
        String body = new String(exchange.getRequestBody().readAllBytes(), UTF_8);
        Map<String, String> form = new HashMap<>();
        for (String field : body.split("&")) {
            String[] pair = field.split("=", 2);
            form.put(URLDecoder.decode(pair[0], UTF_8), URLDecoder.decode(pair[1], UTF_8));
        }
        return form;
    }

    record Request(String path, String method, String contentType, boolean encrypted, Map<String, String> fields) {}
}
