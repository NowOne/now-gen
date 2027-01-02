package com.nowone.web.mvc.controller.a2ui;

import com.nowone.cm.a2ui.A2uiDraftService;
import com.nowone.cm.a2ui.A2uiPageCatalog;
import com.nowone.cm.a2ui.A2uiPageRepository;
import com.nowone.cm.a2ui.A2uiPageService;
import com.nowone.cm.a2ui.A2uiPageValidator;
import com.nowone.cm.a2ui.impl.DefaultA2uiDraftService;
import com.nowone.cm.a2ui.impl.DefaultA2uiPageCatalog;
import com.nowone.cm.a2ui.impl.DefaultA2uiPageService;
import com.nowone.cm.a2ui.impl.FileA2uiPageRepository;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import tools.jackson.databind.ObjectMapper;

/** 관리자 서버의 페이지 저장 방식을 구성한다. */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(A2uiPageStore.Settings.class)
public class A2uiPageStore {
    @ConfigurationProperties("now.a2ui")
    public record Settings(Path directory) {}

    private static Path root(Settings settings) {
        return settings.directory() != null
                ? settings.directory()
                : Path.of(System.getProperty("user.home"), ".nowone", "a2ui");
    }

    @Bean
    A2uiPageRepository a2uiPageRepository(ObjectMapper objectMapper, Settings settings) {
        return new FileA2uiPageRepository(objectMapper, root(settings));
    }

    @Bean
    com.nowone.cm.a2ui.A2uiFavorites a2uiFavorites(ObjectMapper mapper, Settings settings) {
        return new com.nowone.cm.a2ui.impl.DefaultA2uiFavorites(
                mapper, root(settings).resolve("navigation"));
    }

    @Bean
    A2uiDraftService a2uiDraftService(ObjectMapper objectMapper, Settings settings) {
        return new DefaultA2uiDraftService(
                new FileA2uiPageRepository(objectMapper, root(settings).resolve("editor-drafts")), objectMapper);
    }

    @Bean
    A2uiPageCatalog a2uiPageCatalog(ObjectMapper objectMapper) throws IOException {
        try (InputStream input = new ClassPathResource("a2ui/a2ui-admin.catalog.json").getInputStream()) {
            return new DefaultA2uiPageCatalog(objectMapper, input);
        }
    }

    @Bean
    A2uiPageService a2uiPageService(A2uiPageRepository a2uiPageRepository, A2uiPageValidator a2uiPageValidator) {
        return new DefaultA2uiPageService(a2uiPageRepository, a2uiPageValidator);
    }
}
