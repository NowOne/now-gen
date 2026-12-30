package com.nowone.cm.data.jpa.persistence.abst;

import com.nowone.cm.data.jpa.repository.SearchableJpaRepository;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.util.StringCheck;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import java.io.Serializable;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * JPA 사용시 상속 받는 추상 클래스. 몇 개의 메소드를 자동으로 생성 시켜 준다.
 *
 * @author 		나우원(NowOne)
 * @version 	2.0
 * @see
 *
 * @param <E> JPA Entity
 * @param <ID> JPA Entity ID
 *
 * [ Modification Information ]
 *
 */
public abstract class AbstractJPAGenericAdapter<E, ID extends Serializable> {

    // @PersistenceContext
    protected final EntityManager entityManager;

    protected AbstractJPAGenericAdapter(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    /**
     * JpaRepository 객체를 돌려준다.
     * @return
     */
    protected abstract SearchableJpaRepository<E, ID> getJPARepository();

    protected void flush() {
        getJPARepository().flush();
    }

    protected E saveEntity(E entity) {
        return getJPARepository().save(entity);
    }

    protected List<E> saveAll(List<E> entities) {
        return getJPARepository().saveAll(entities);
    }

    protected boolean existsById(ID id) {
        return getJPARepository().existsById(id);
    }

    protected E findById(ID id) {
        Optional<E> optEntity = getJPARepository().findById(id);

        if (optEntity.isPresent()) {
            return optEntity.get();
        }

        return null;
    }

    protected E insert(E entity) {
        entityManager.persist(entity);
        return entity;
    }

    protected E update(E entity) {
        return this.saveEntity(entity);
    }

    protected E delete(E entity) {
        getJPARepository().delete(entity);

        return entity;
    }

    protected E delete(ID id) {

        E entity = this.findById(id);
        if (entity != null) {
            getJPARepository().delete(entity);
        }

        return entity;
    }

    protected List<E> findAllEntity() {
        return getJPARepository().findAll();
    }

    protected long countAllEntity() {
        return getJPARepository().count();
    }

    /**
     * [xxx_xxx_table] 를 테이블 이름으로 변경
     * @param query
     * @param templateName
     * @param tableName
     * @return
     */
    protected String resolveTemplateQuery(String query, String templateName, String tableName) {

        if (StringCheck.isEmpty(query)) {
            throw new CmException(CmErrorCode.NULL_ERROR, new String[] {"query"});
        }

        if (StringCheck.isEmpty(templateName)) {
            throw new CmException(CmErrorCode.NULL_ERROR, new String[] {"templateName"});
        }

        if (StringCheck.isEmpty(tableName)) {
            throw new CmException(CmErrorCode.NULL_ERROR, new String[] {"tableName"});
        }

        return query.trim().replace(templateName, tableName);
    }

    protected long countNativeQuery(String query, Map<String, Object> params) {

        // Native Query 생성
        Query nativeQuery = entityManager.createNativeQuery(query);

        // 파라미터 바인딩 처리
        if (params != null && !params.isEmpty()) {
            params.forEach(nativeQuery::setParameter);
        }

        // 쿼리 실행 (UPDATE / DELETE / INSERT)
        return ((Number) nativeQuery.getSingleResult()).longValue();
    }

    protected int updateNativeQuery(String query, Map<String, Object> params) {
        //  변경된 영속성 컨텍스트 내용을 DB에 즉시 반영
        entityManager.flush();

        // Native Query 생성
        Query nativeQuery = entityManager.createNativeQuery(query);

        // 파라미터 바인딩 처리
        if (params != null && !params.isEmpty()) {
            params.forEach(nativeQuery::setParameter);
        }

        // 쿼리 실행 (UPDATE / DELETE / INSERT)
        int updatedCount = nativeQuery.executeUpdate();

        // 영속성 컨텍스트를 비우지 않는다. clear()는 주변 트랜잭션이 관리 중인 엔티티까지
        // 분리하여 이후 변경을 조용히 유실시키므로, flush()만으로 대기 변경을 보장한다.
        return updatedCount;
    }
}
