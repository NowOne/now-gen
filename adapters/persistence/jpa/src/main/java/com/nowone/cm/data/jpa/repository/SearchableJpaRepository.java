package com.nowone.cm.data.jpa.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.repository.NoRepositoryBean;

/**
 * 이 인터페이스 자체는 리포지토리 빈으로 생성하지 않도록 지정
 * @param <E>
 * @param <ID>
 */
@NoRepositoryBean
public interface SearchableJpaRepository<E, ID> extends JpaRepository<E, ID>, JpaSpecificationExecutor<E> {}
