package com.nowone.solutions.content;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.id.impl.DefaultIdGenerator;
import com.nowone.cm.event.impl.SpringEventPublisher;
import com.nowone.cms.persistence.jpa.CmsBoardJPAdapterRepository;
import com.nowone.cms.persistence.jpa.entity.CmsBoardEntity;
import com.nowone.cms.persistence.jpa.repository.CmsBoardJPARepository;
import com.nowone.cms.service.impl.DefaultCmsBoardService;
import com.nowone.cms.service.impl.DefaultCmsStaffAccess;
import com.nowone.flm.persistence.jpa.FlmFileFolderJPAdapterRepository;
import com.nowone.flm.persistence.jpa.entity.FlmFileFolderEntity;
import com.nowone.flm.persistence.jpa.repository.FlmFileFolderJPARepository;
import com.nowone.flm.service.impl.DefaultFlmFileFolderService;
import org.modelmapper.ModelMapper;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Profile;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabase;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseBuilder;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseType;

/** 이 솔루션이 사용할 두 업무의 저장소와 서비스만 명시적으로 조립한다. */
@Configuration(proxyBeanMethods = false)
@EntityScan(basePackageClasses = {CmsBoardEntity.class, FlmFileFolderEntity.class})
@EnableJpaRepositories(basePackageClasses = {CmsBoardJPARepository.class, FlmFileFolderJPARepository.class})
@Import({
    SpringEventPublisher.class,
    CmsBoardJPAdapterRepository.class,
    DefaultCmsBoardService.class,
    DefaultCmsStaffAccess.class,
    FlmFileFolderJPAdapterRepository.class,
    DefaultFlmFileFolderService.class
})
class ContentComponents {
    /** 예제 프로필의 테이블 생성과 제거는 외부 데이터 소스 설정이 있더라도 새 메모리 DB에만 적용한다. */
    @Bean
    @Profile("demo")
    EmbeddedDatabase demoDatabase() {
        return new EmbeddedDatabaseBuilder()
                .generateUniqueName(true)
                .setType(EmbeddedDatabaseType.H2)
                .build();
    }

    @Bean
    IdGenerator idGenerator() {
        return new DefaultIdGenerator();
    }

    @Bean
    ModelMapper modelMapper() {
        return new ModelMapper();
    }
}
