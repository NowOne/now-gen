package com.nowone.cms.config;

import com.nowone.cms.persistence.jpa.CmsBoardJPAdapterRepository;
import com.nowone.cms.persistence.jpa.entity.CmsBoardEntity;
import com.nowone.cms.persistence.jpa.repository.CmsBoardJPARepository;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.context.annotation.Import;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@EntityScan(basePackageClasses = CmsBoardEntity.class)
@EnableJpaRepositories(basePackageClasses = CmsBoardJPARepository.class)
@Import(CmsBoardJPAdapterRepository.class)
class CmsBoardPersistence {}
