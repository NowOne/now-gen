package com.nowone.notice;

import com.nowone.cm.data.id.impl.DefaultIdGenerator;
import com.nowone.notice.persistence.jpa.*;
import jakarta.persistence.EntityManager;
import java.util.Map;
import javax.sql.DataSource;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.orm.jpa.LocalContainerEntityManagerFactoryBean;
import org.springframework.orm.jpa.SharedEntityManagerCreator;
import org.springframework.orm.jpa.vendor.HibernateJpaVendorAdapter;

/** 설치 SQL로 만든 실제 DB에 JPA 매핑과 업무 트랜잭션을 연결한다. */
final class NoticeJpaFixture implements AutoCloseable {
    private final LocalContainerEntityManagerFactoryBean factory = new LocalContainerEntityManagerFactoryBean();
    final JpaTransactionManager manager;
    final JpaNoticeRepository repository;
    final JpaNoticeTemplateRepository templates;

    NoticeJpaFixture(DataSource source) {
        factory.setDataSource(source);
        factory.setJpaVendorAdapter(new HibernateJpaVendorAdapter());
        factory.setPackagesToScan(NoticeOutboxEntity.class.getPackageName());
        factory.setJpaPropertyMap(Map.of("hibernate.hbm2ddl.auto", "validate"));
        factory.afterPropertiesSet();
        manager = new JpaTransactionManager(factory.getObject());
        EntityManager em = SharedEntityManagerCreator.createSharedEntityManager(factory.getObject());
        DefaultIdGenerator ids = new DefaultIdGenerator();
        repository = new JpaNoticeRepository(em, ids);
        templates = new JpaNoticeTemplateRepository(em, ids);
    }

    @Override
    public void close() {
        factory.destroy();
    }
}
