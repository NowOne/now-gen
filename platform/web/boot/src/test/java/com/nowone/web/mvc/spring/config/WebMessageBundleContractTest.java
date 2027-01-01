/*
 * Copyright 2026 NowOne ALL RIGHTS RESERVED
 * 소스의 저작권은 NowOne에게 있습니다.
 */
package com.nowone.web.mvc.spring.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.net.JarURLConnection;
import java.net.URISyntaxException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.context.support.ResourceBundleMessageSource;

class WebMessageBundleContractTest {

    private static final String MESSAGE_BASENAME = "messages/message";
    private static final String ERROR_BASENAME = "messages/message-error";
    private static final String ANCHOR_RESOURCE = "messages/message_ko.properties";
    private static final String REPEAT_ERROR = "error.validator.char.repeat.count.error";
    private static final String PUBLIC_FALLBACK_KEY = "error.public.fallback";
    private static final String ENGLISH_FALLBACK_MESSAGE = "Unable to process the request.";

    @ParameterizedTest
    @ValueSource(strings = {"ko", "en"})
    void localizedCopiesContainTheSameKeysAndValues(String language) throws IOException, URISyntaxException {
        List<URL> roots = bundleRoots();

        // 각 로더에 한 루트만 넣고 정확한 로케일 파일을 읽어 기본 번들로 대체되지 않도록 한다.
        try (URLClassLoader first = new URLClassLoader(new URL[] {roots.get(0)}, null);
                URLClassLoader second = new URLClassLoader(new URL[] {roots.get(1)}, null)) {
            for (String basename : List.of(MESSAGE_BASENAME, ERROR_BASENAME)) {
                String path = basename + "_" + language + ".properties";
                assertEquals(readProperties(first, path), readProperties(second, path), path);
            }
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"ko", "en"})
    void defaultBasenamesResolveTheSameMessagesInEitherRootOrder(String language)
            throws IOException, URISyntaxException {
        List<URL> roots = bundleRoots();
        Locale locale = Locale.forLanguageTag(language);
        boolean korean = "ko".equals(language);

        // 부모 클래스패스와 Spring 메시지 캐시를 공유하지 않고 각 순서에서 실제 첫 번째 사본을 조회한다.
        try (URLClassLoader forward = new URLClassLoader(new URL[] {roots.get(0), roots.get(1)}, null);
                URLClassLoader reverse = new URLClassLoader(new URL[] {roots.get(1), roots.get(0)}, null)) {
            assertMessages(forward, roots.get(0), locale, korean);
            assertMessages(reverse, roots.get(1), locale, korean);
        }
    }

    private static void assertMessages(URLClassLoader loader, URL firstRoot, Locale locale, boolean korean)
            throws IOException, URISyntaxException {
        for (String basename : List.of(MESSAGE_BASENAME, ERROR_BASENAME)) {
            String path = basename + "_" + locale.getLanguage() + ".properties";
            URL resource = loader.getResource(path);
            assertNotNull(resource, path);
            assertEquals(firstRoot, classpathRoot(resource), path);
        }

        ResourceBundleMessageSource messageSource = new ResourceBundleMessageSource();
        messageSource.setBundleClassLoader(loader);
        messageSource.setBasenames(MESSAGE_BASENAME, ERROR_BASENAME);
        messageSource.setDefaultEncoding(StandardCharsets.UTF_8.name());
        messageSource.setFallbackToSystemLocale(false);
        assertEquals(
                korean
                        ? "원본을 확인할 수 없습니다. 재조회한 후 다시 시도하세요."
                        : "The original record could not be verified. Reload it and try again.",
                messageSource.getMessage("error.edit.reload", null, locale));

        assertEquals(
                korean ? "사용자 등록" : "User registered", messageSource.getMessage("title.user.add.new", null, locale));
        assertEquals(
                korean ? "유효 시간이 만료되었습니다." : "The validity period has expired.",
                messageSource.getMessage("error.time.expired", null, locale));
        assertEquals(
                korean ? "Entity 키가 없습니다." : "Entity Key is null.",
                messageSource.getMessage("error.entity.key.null", null, locale));
        // 두 로더 순서에서 요청 언어의 대체 문구와 언어 미지정 기본 번들을 확인한다.
        assertEquals(
                korean ? "요청을 처리할 수 없습니다." : ENGLISH_FALLBACK_MESSAGE,
                messageSource.getMessage(PUBLIC_FALLBACK_KEY, null, locale));
        assertEquals(ENGLISH_FALLBACK_MESSAGE, messageSource.getMessage(PUBLIC_FALLBACK_KEY, null, Locale.ROOT));
        // checkNull이 제공하는 필드명과 인자명 두 값이 모두 사용자 메시지에 반영되어야 한다.
        assertEquals(
                korean ? "(sampleField)의 매개변수 arg0값이 없습니다." : "(sampleField) has no value for the parameter arg0.",
                messageSource.getMessage(
                        "error.validator.argument.is.null", new Object[] {"sampleField", "arg0"}, locale));

        // #205: 정상 두 인자는 표시하고, 이전 진단용 세 번째 인자를 넘겨도 화면에는 노출하지 않는다.
        String expectedRepeat = korean
                ? "(sampleField)는 같은 문자를 연속해서 4회 이상 포함할 수 없습니다."
                : "(sampleField) must not contain the same character 4 or more times in a row.";
        assertEquals(expectedRepeat, messageSource.getMessage(REPEAT_ERROR, new Object[] {"sampleField", 4}, locale));
        assertEquals(
                expectedRepeat,
                messageSource.getMessage(REPEAT_ERROR, new Object[] {"sampleField", 4, "diagnostic-marker"}, locale));
    }

    private static List<URL> bundleRoots() throws IOException, URISyntaxException {
        ClassLoader classLoader = WebMessageBundleContractTest.class.getClassLoader();
        List<URL> copies = Collections.list(classLoader.getResources(ANCHOR_RESOURCE));
        assertEquals(2, copies.size(), "web 및 webmvc-boot 번들 사본: " + copies);

        URL first = classpathRoot(copies.get(0));
        URL second = classpathRoot(copies.get(1));
        assertNotEquals(first, second, "두 번들 사본은 서로 다른 루트에 있어야 한다.");
        return List.of(first, second);
    }

    private static URL classpathRoot(URL resource) throws IOException, URISyntaxException {
        if ("jar".equals(resource.getProtocol())) {
            JarURLConnection connection = (JarURLConnection) resource.openConnection();
            return connection.getJarFileURL();
        }
        // 파일 URL은 messages/ 아래의 파일을 가리키므로 두 단계 위가 리소스 루트다.
        assertEquals("file", resource.getProtocol(), "지원하지 않는 리소스 URL: " + resource);
        return resource.toURI().resolve("../").toURL();
    }

    private static Properties readProperties(URLClassLoader loader, String path) throws IOException {
        URL resource = loader.findResource(path);
        assertNotNull(resource, () -> path + " 누락: " + loader.getURLs()[0]);

        Properties properties = new Properties();
        try (Reader reader = new InputStreamReader(resource.openStream(), StandardCharsets.UTF_8)) {
            properties.load(reader);
        }
        return properties;
    }
}
