package com.nowone.share.service.impl;

import com.google.gson.JsonParser;
import com.nowone.share.persistence.ShareMessageRepository;
import com.nowone.share.service.ShareMessageService;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import org.springframework.aot.hint.RuntimeHints;
import org.springframework.aot.hint.RuntimeHintsRegistrar;
import org.springframework.context.annotation.ImportRuntimeHints;
import org.springframework.core.io.ResourceLoader;
import org.springframework.core.io.support.ResourcePatternUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.Assert;

/** 원본만 캐시한다. 회사별 변경값은 새 요청마다 해당 회사에서 다시 읽는다. */
@Service
@ImportRuntimeHints(DefaultShareMessageService.Hints.class)
public class DefaultShareMessageService implements ShareMessageService {
    public static final class Hints implements RuntimeHintsRegistrar {
        @Override
        public void registerHints(RuntimeHints hints, ClassLoader classLoader) {
            hints.resources().registerPattern("META-INF/now/messages/*.json");
        }
    }

    private final ShareMessageRepository repository;
    private final Map<String, Map<String, String>> originals;

    public DefaultShareMessageService(ShareMessageRepository repository, ResourceLoader resources) {
        this.repository = repository;
        originals = Map.of("ko", load(resources, "ko"), "en", load(resources, "en"));
    }

    private static Map<String, String> load(ResourceLoader resources, String language) {
        var messages = new HashMap<String, String>();
        try {
            var resolver = ResourcePatternUtils.getResourcePatternResolver(resources);
            for (var file : resolver.getResources("classpath*:META-INF/now/messages/" + language + ".json")) {
                var json = JsonParser.parseString(file.getContentAsString(StandardCharsets.UTF_8))
                        .getAsJsonObject();
                for (var entry : json.entrySet()) {
                    String key = entry.getKey();
                    Assert.isTrue(key.matches("[a-zA-Z][a-zA-Z0-9_.-]{0,99}"), "잘못된 메시지 키 " + key);
                    String text = entry.getValue().getAsString();
                    Assert.hasText(text, "비어 있는 메시지 " + key);
                    String previous = messages.putIfAbsent(key, text);
                    Assert.state(previous == null || previous.equals(text), "모듈 메시지 키 충돌 " + key);
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return Map.copyOf(messages);
    }

    private Map<String, String> original(String company, String language) {
        Assert.hasText(company, "로그인 회사가 필요합니다.");
        Assert.isTrue(language != null && originals.containsKey(language), "지원하지 않는 언어입니다.");
        return originals.get(language);
    }

    @Override
    @Transactional(readOnly = true)
    public Map<String, String> messages(String company, String language) {
        var messages = new HashMap<>(original(company, language));
        repository.overrides(company, language).forEach((key, value) -> messages.replace(key, value));
        return Map.copyOf(messages);
    }

    @Override
    @Transactional
    public void change(String company, String language, String key, String value) {
        var source = original(company, language);
        Assert.isTrue(key != null && source.containsKey(key), "등록되지 않은 메시지입니다.");
        Assert.isTrue(value != null && value.length() <= 500, "문구는 500자까지 허용합니다.");
        String text = value.strip();
        repository.replace(
                company, language, key, text.isEmpty() || source.get(key).equals(text) ? null : text);
    }
}
