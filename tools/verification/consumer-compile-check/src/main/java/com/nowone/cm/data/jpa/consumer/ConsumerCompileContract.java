package com.nowone.cm.data.jpa.consumer;

import com.nowone.cm.data.jpa.persistence.abst.OffsetLimitPageable;
import com.nowone.cm.data.jpa.repository.CustomSimpleJpaRepository;
import com.nowone.cm.data.jpa.repository.SearchableJpaRepository;
import com.nowone.cm.data.jpa.support.JpaCriteriaSupport;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

/**
 * 최소 소비 클래스 — {@code now-cm-data-jpa}의 공개 API가
 * <strong>소비자 선언 없이</strong> 컴파일되는지 확인하기 위한 코드다.
 *
 * <p>사용하는 타입은 전부 라이브러리가 공개 시그니처로 노출하는 타입이다.</p> * <ul>
 *   <li>Spring Data: {@code SearchableJpaRepository}(JpaRepository·JpaSpecificationExecutor 상속),
 *       {@code CustomSimpleJpaRepository}(SimpleJpaRepository 상속), {@code OffsetLimitPageable}(Pageable 구현),
 *       {@code Page}, {@code Pageable}, {@code Sort}, {@code Specification}</li>
 *   <li>Jakarta Persistence: {@code EntityManager}, {@code TypedQuery}, {@code CriteriaBuilder},
 *       {@code CriteriaQuery}, {@code Root}, {@code Path}, {@code Predicate}, {@code JoinType}</li>
 * </ul>
 *
 * <p>엔티티 클래스는 참조하지 않는다. 엔티티의 {@code jakarta.validation} 애노테이션 타입이
 * 소비자 클래스패스에 없으면 컴파일이 실패할 수 있어, 이 검증의 대상(라이브러리 노출 계약)과
 * 섞지 않기 위함이다.</p>
 */
public final class ConsumerCompileContract {

    /** 인스턴스를 만들지 않는다. */
    private ConsumerCompileContract() {}

    /**
     * {@code Pageable} 구현이 소비자 클래스패스에서 컴파일되는지 확인한다.
     *
     * @return 오프셋/리밋 기반 페이지 조건
     */
    public static Pageable pageable() {
        return new OffsetLimitPageable(0, 10, Sort.unsorted());
    }

    /**
     * {@code JpaRepository}·{@code JpaSpecificationExecutor} 상속 타입이 노출되는지 확인한다.
     *
     * @param <E> 엔티티 타입
     * @param <ID> 식별자 타입
     * @return 검색 가능 리포지토리 타입 참조
     */
    public static <E, ID> SearchableJpaRepository<E, ID> searchableRepositoryType() {
        return null;
    }

    /**
     * {@code SimpleJpaRepository} 상속 타입과 생성자가 노출되는지 확인한다.
     *
     * @param <E> 엔티티 타입
     * @param <ID> 식별자 타입
     * @param domainClass 도메인 엔티티 클래스
     * @param entityManager 엔티티 매니저
     * @return 커스텀 리포지토리 인스턴스
     */
    public static <E, ID> CustomSimpleJpaRepository<E, ID> customRepository(
            Class<E> domainClass, EntityManager entityManager) {
        return new CustomSimpleJpaRepository<>(domainClass, entityManager);
    }

    /**
     * {@code Page} 반환 타입이 노출되는지 확인한다.
     *
     * @param <E> 엔티티 타입
     * @param pageable 페이지 조건
     * @return 페이지 결과
     */
    public static <E> Page<E> page(Pageable pageable) {
        return null;
    }

    /**
     * {@code Specification} 타입이 노출되는지 확인한다.
     *
     * @param <E> 엔티티 타입
     * @return 조건 정의
     */
    public static <E> Specification<E> specification() {
        return null;
    }

    /**
     * {@code TypedQuery}와 {@code Specification} 조합이 노출되는지 확인한다.
     *
     * @param <E> 엔티티 타입
     * @param entityManager 엔티티 매니저
     * @param specification 조건 정의
     * @param pageable 페이지 조건
     * @return 타입이 지정된 쿼리
     */
    public static <E> TypedQuery<E> typedQuery(
            EntityManager entityManager, Specification<E> specification, Pageable pageable) {
        return null;
    }

    /**
     * {@code Criteria*} 계열과 {@code JoinType}이 노출되는지 확인한다.
     *
     * @param <E> 엔티티 타입
     * @param criteriaBuilder 조건 빌더
     * @param criteriaQuery 쿼리
     * @param root 루트
     * @param paths 조인 경로 컨텍스트
     * @param joinType 조인 타입
     * @return 결합 조건
     */
    public static <E> Predicate predicate(
            CriteriaBuilder criteriaBuilder,
            CriteriaQuery<E> criteriaQuery,
            Root<E> root,
            JpaCriteriaSupport.Paths paths,
            JoinType joinType) {
        JpaCriteriaSupport.ensureJoin(root, "parent", joinType, paths);
        return criteriaBuilder.conjunction();
    }

    /**
     * {@code Path} 파라미터가 노출되는지 확인한다.
     *
     * @param <E> 엔티티 타입
     * @param path 경로
     * @param criteriaBuilder 조건 빌더
     * @return 결합 조건
     */
    public static <E> Predicate pathPredicate(Path<E> path, CriteriaBuilder criteriaBuilder) {
        return criteriaBuilder.isTrue(criteriaBuilder.conjunction());
    }
}
