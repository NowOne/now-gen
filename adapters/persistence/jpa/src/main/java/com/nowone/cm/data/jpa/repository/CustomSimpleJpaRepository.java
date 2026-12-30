package com.nowone.cm.data.jpa.repository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.support.SimpleJpaRepository;

/**
 * SimpleJpaRepository protected 메소드 사용하기 위해 상속 BySimple !
 *
 * @author nowone
 *
 * @param <E>
 * @param <ID>
 */
public class CustomSimpleJpaRepository<E, ID> extends SimpleJpaRepository<E, ID> {

    public CustomSimpleJpaRepository(Class<E> domainClass, EntityManager em) {
        super(domainClass, em);
    }

    public TypedQuery<E> getQueryBySimple(Specification<E> spec, Pageable pageable) {

        return super.getQuery(spec, pageable);
    }
}
