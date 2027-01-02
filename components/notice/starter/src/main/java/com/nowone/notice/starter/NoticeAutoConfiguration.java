package com.nowone.notice.starter;

import com.nowone.cm.service.*;
import com.nowone.notice.jdbc.JdbcNoticeRepository;
import com.nowone.notice.jdbc.JdbcNoticeTemplateRepository;
import com.nowone.notice.persistence.NoticeRepository;
import com.nowone.notice.persistence.NoticeTemplateRepository;
import com.nowone.notice.service.DefaultNoticeCenter;
import com.nowone.notice.service.DefaultNoticeTemplates;
import com.nowone.notice.service.NoticeWorker;
import java.util.List;
import java.util.Optional;
import javax.sql.DataSource;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.config.FixedDelayTask;
import org.springframework.scheduling.config.ScheduledTaskRegistrar;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.EnableTransactionManagement;

@AutoConfiguration
@Profile("notice-jdbc")
@EnableTransactionManagement
@EnableConfigurationProperties(NoticeWorkerProperties.class)
public class NoticeAutoConfiguration {
    @Bean
    @ConditionalOnMissingBean
    NoticeRepository noticeRepository(DataSource dataSource) {
        return new JdbcNoticeRepository(dataSource);
    }

    @Bean
    @ConditionalOnMissingBean
    NoticeTemplateRepository noticeTemplateRepository(DataSource dataSource) {
        return new JdbcNoticeTemplateRepository(dataSource);
    }

    @Bean
    @ConditionalOnMissingBean
    NoticeCenter noticeCenter(
            NoticeRepository noticeRepository,
            PlatformTransactionManager platformTransactionManager,
            NoticeAudience noticeAudience,
            ApplicationEventPublisher applicationEventPublisher,
            List<NoticeRule> noticeRules) {
        return new DefaultNoticeCenter(
                noticeRepository, platformTransactionManager, noticeAudience, applicationEventPublisher, noticeRules);
    }

    @Bean
    @ConditionalOnMissingBean
    NoticeTemplates noticeTemplates(
            NoticeTemplateRepository noticeTemplateRepository,
            NoticeCenter noticeCenter,
            NoticeAudience noticeAudience,
            List<NoticeTemplates.Defaults> defaults,
            Optional<NoticeTemplates.Access> access) {
        return new DefaultNoticeTemplates(noticeTemplateRepository, noticeCenter, noticeAudience, defaults, access);
    }

    @Bean
    @ConditionalOnProperty(prefix = "now.notice.worker", name = "enabled", havingValue = "true")
    ScheduledTaskRegistrar noticeTasks(NoticeCenter noticeCenter, NoticeWorkerProperties noticeWorkerProperties) {
        ScheduledTaskRegistrar tasks = new ScheduledTaskRegistrar();
        tasks.addFixedDelayTask(new FixedDelayTask(
                new NoticeWorker(noticeCenter, noticeWorkerProperties.tenants(), noticeWorkerProperties.limit()),
                noticeWorkerProperties.delay(),
                noticeWorkerProperties.delay()));
        return tasks;
    }
}
