package com.nowone.share.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.nowone.share.persistence.jpa.ShareMessageJPAdapterRepository;
import com.nowone.share.persistence.jpa.entity.ShareMessageEntity;
import com.nowone.share.service.ShareMessageService;
import jakarta.persistence.EntityManager;
import java.util.UUID;
import org.hibernate.cfg.Configuration;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.jdbc.datasource.init.ScriptUtils;

/** 같은 DB에 있는 회사와 언어가 같은 키를 써도 재정의가 겹치지 않아야 한다. */
class ShareMessageIntegrationTest {
    @Test
    void overridesOnlyChangedLabelsAndRestoresPerCompanyAndLanguage() {
        try (var factory = new Configuration()
                .setProperty("hibernate.connection.url", "jdbc:h2:mem:message_" + UUID.randomUUID())
                .setProperty("hibernate.connection.username", "sa")
                .addAnnotatedClass(ShareMessageEntity.class)
                .buildSessionFactory()) {
            var resolver = new PathMatchingResourcePatternResolver();
            factory.runInTransaction(em -> em.unwrap(org.hibernate.Session.class)
                    .doWork(connection -> ScriptUtils.executeSqlScript(
                            connection, resolver.getResource("classpath:db/share/message.sql"))));
            factory.runInTransaction(em -> {
                ShareMessageService service =
                        new DefaultShareMessageService(new ShareMessageJPAdapterRepository(em), resolver);
                assertEquals("사용자", service.messages("corp-A", "ko").get("test.user"));
                service.change("corp-A", "ko", "test.save", "저장");
                assertEquals(0L, count(em));
                service.change("corp-A", "ko", "test.user", "사원");
                service.change("corp-B", "ko", "test.user", "고객");
                service.change("corp-A", "en", "test.user", "Employee");
                assertEquals(3L, count(em));
                assertEquals("사원", service.messages("corp-A", "ko").get("test.user"));
                assertEquals("고객", service.messages("corp-B", "ko").get("test.user"));
                assertEquals("Employee", service.messages("corp-A", "en").get("test.user"));
                assertEquals("User", service.messages("corp-B", "en").get("test.user"));
                service.change("corp-A", "ko", "test.user", "회원");
                assertEquals("회원", service.messages("corp-A", "ko").get("test.user"));
                service.change("corp-A", "ko", "test.user", "");
                assertEquals("사용자", service.messages("corp-A", "ko").get("test.user"));
                assertEquals("고객", service.messages("corp-B", "ko").get("test.user"));
                assertEquals("Employee", service.messages("corp-A", "en").get("test.user"));
                service.change("corp-B", "ko", "test.user", "사용자");
                assertEquals(1L, count(em));
                assertThrows(IllegalArgumentException.class, () -> service.messages("", "ko"));
                assertThrows(IllegalArgumentException.class, () -> service.change("corp-A", "ko", "unknown", "test"));
                assertThrows(IllegalArgumentException.class, () -> service.change("corp-A", "jp", "test.user", "test"));
                assertThrows(
                        IllegalArgumentException.class,
                        () -> service.change("corp-A", "ko", "test.user", "x".repeat(501)));
            });
        }
    }

    private static long count(EntityManager em) {
        em.flush();
        em.clear();
        return em.createQuery("select count(m) from ShareMessageEntity m", Long.class)
                .getSingleResult();
    }
}
