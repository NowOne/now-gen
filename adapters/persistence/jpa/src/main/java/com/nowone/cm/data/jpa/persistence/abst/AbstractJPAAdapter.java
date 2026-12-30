package com.nowone.cm.data.jpa.persistence.abst;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.jpa.entity.AbstractEntity;
import com.nowone.cm.data.jpa.support.JpaCriteriaSupport;
import com.nowone.cm.data.search.PageResult;
import com.nowone.cm.data.search.SearchColumn;
import com.nowone.cm.data.search.SearchGroup;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.data.search.SearchSort;
import com.nowone.cm.data.search.SortOrderType;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.persistence.CmRepository;
import com.nowone.cm.util.DateUtil;
import com.nowone.cm.util.StringCheck;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.From;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Function;
import org.modelmapper.ModelMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.transaction.annotation.Transactional;

/**
 * JPA 사용시 상속 받는 추상 클래스. 몇 개의 메소드를 자동으로 생성 시켜 준다.
 *
 * @author 		나우원(NowOne)
 * @version 	2.0
 * @param <D>
 * @param <E> JPA Entity
 * @param <ID> JPA Entity ID
 *
 *  [ Modification Information ]
 */
public abstract class AbstractJPAAdapter<D, E, ID extends Serializable> extends AbstractJPAGenericAdapter<E, ID>
        implements CmRepository<D, ID> {

    protected final ModelMapper modelMapper;

    protected final IdGenerator idGenerator;

    protected final Class<E> entityClass;
    protected final Class<D> dtoClass;

    private static final int BATCH_SIZE = 100;

    protected AbstractJPAAdapter(
            Class<D> dtoClass,
            Class<E> entityClass,
            EntityManager entityManager,
            ModelMapper modelMapper,
            IdGenerator idGenerator) {
        super(entityManager);

        this.dtoClass = dtoClass;
        this.entityClass = entityClass;
        this.modelMapper = modelMapper;
        this.idGenerator = idGenerator;
    }

    /**
     * JpaSpecificationExecutor 객체를 돌려준다.
     * @return
     */
    protected JpaSpecificationExecutor<E> jpaSpec() {
        return this.getJPARepository();
    }

    protected E getEntity(ID id) {
        return this.findById(id);
    }

    /** 관리 엔티티를 한 번만 조회한다. 필드 선택과 트랜잭션은 도메인 어댑터가 결정한다. */
    protected D editExisting(ID id, D dto, BiConsumer<E, D> update) {
        E entity = getEntity(id);
        if (entity == null) {
            throw new CmException(CmErrorCode.DATA_NOT_FOUND);
        }
        update.accept(entity, dto);
        return convertToDTO(entity);
    }

    /**
     * 문자열 고유 아이디를 돌려준다.
     * @return
     */
    protected String newOid() {
        return idGenerator.id();
    }

    /**
     * DTO 클래스를 Entity로 변환한다.
     * @param entity
     * @return
     */
    protected E convertToEntity(D dto) {
        return (dto == null) ? null : modelMapper.map(dto, entityClass);
    }

    /**
     * Entity 클래스를 DTO로 변환한다.
     * @param entity
     * @return
     */
    protected D convertToDTO(E entity) {
        return this.convertToDTO(entity, false);
    }

    /**
     * Entity 클래스를 DTO로 변환한다.
     * 원본 데이터가 필요할 경우 isOrigin = true
     * @param entity
     * @param isOrigin
     * @return
     */
    protected D convertToDTO(E entity, boolean isOrigin) {
        return (entity == null) ? null : modelMapper.map(entity, dtoClass);
    }

    /**
     * Entity 목록을 DTO 목록으로 변환한다.
     * @param list
     * @return
     */
    protected List<D> convertListToDTO(List<E> entityList) {

        return convertListToDTO(entityList, false);
    }

    /**
     * Entity 목록을 DTO 목록으로 변환한다.
     * 원본 데이터가 필요할 경우 isOrigin = true
     * @param list
     * @param isOrigin
     * @return
     */
    protected List<D> convertListToDTO(List<E> entityList, boolean isOrigin) {
        if (entityList == null || entityList.isEmpty()) {
            return new ArrayList<>();
        }

        return entityList.stream().map((e) -> convertToDTO(e, isOrigin)).toList();
    }

    /**
     * Page의 리스트를 변형할대 Convert 객체를 되돌려 준다.
     * @return
     */
    protected Function<E, D> getDtoConverter(boolean isOrigin) {
        return (e) -> convertToDTO(e, isOrigin);
    }

    protected Page<D> getDtoPage(Page<E> pageInfo) {
        return getDtoPage(pageInfo, false);
    }

    protected Page<D> getDtoPage(Page<E> pageInfo, boolean isOrigin) {
        return pageInfo.map(getDtoConverter(isOrigin));
    }

    /* =====================================================
     * join/path helpers
     * ===================================================== */

    /**
     * onetoone onetomany 연관 메핑 이름 가져옴
     * 연관 메핑이 없으면 root 되돌려줌
     * @param column
     * @return
     */
    protected String getJoinName(String column) {
        if (column == null) return "root";
        int lastIndex = column.lastIndexOf('.');
        return (lastIndex == -1) ? "root" : column.substring(0, lastIndex);
    }

    /**
     * column 이름을 돌려줌
     * (dept.deptId -> deptId를 돌려줌)
     * @param column
     * @return
     */
    protected String getColumnName(String column) {
        if (column == null) return null;
        int lastIndex = column.lastIndexOf('.');
        return (lastIndex == -1) ? column : column.substring(lastIndex + 1);
    }

    /**
     * 페이징 쿼리에서 컬렉션 fetch join은 위험(중복/페이징 깨짐 one-to-many).
     * many-to-one, one-to-one은 페이징과 함께 사용 가능하다.
     *
     * <p>기본 정책: 페이징이 필요하면 fetch join을 금지한다. 서브 클래스에서
     * 안전한 to-one fetch를 페이징과 함께 허용하려면 이 메서드를 오버라이드한다.</p>
     *
     * @param searchParam
     * @param query
     * @return
     */
    protected boolean allowFetchJoin(SearchParam searchParam, CriteriaQuery<?> query) {
        // searchParam이 null이라는 건 페이징 요청이 아니라는 의미이므로 true 반환
        if (searchParam == null) {
            return true;
        }
        // 페이징이 필요 없을 때만 Fetch Join 허용
        return !searchParam.isNeedPage();
    }

    /**
     * SearchParam의 {@code isOrigin}을 안전하게 추출한다. null이면 false.
     */
    private static boolean isOrigin(SearchParam param) {
        return param != null && param.isOrigin();
    }

    /**
     * Eager fetch 경로를 선언한다. 기본 구현은 빈 맵이다.
     *
     * <p>이 경로들은 WHERE 절에서 사용되지 않더라도 즉시 로딩된다. 페이징 조회에서는
     * {@link #allowFetchJoin} 정책에 따라 적용 여부가 결정된다.</p>
     *
     * <ul>
     *   <li>to-one 관계: 페이징과 무관하게 안전 (예: dept 정보)</li>
     *   <li>to-many 관계: 페이징과 함께 사용 시 메모리 폭증, 결과 중복, total count
     *       오류 발생 가능. 별도 ID 페이징 후 두 번째 fetch를 권장한다.</li>
     * </ul>
     *
     * <p>서브 클래스에서 엔티티 연관에 맞게 오버라이드한다. 예:
     * <pre>{@code
     *   fetches.put("dept", JoinType.LEFT);
     * }</pre></p>
     */
    protected Map<String, JoinType> getFetchJoin(SearchParam searchParam) {
        return Collections.emptyMap();
    }

    /**
     * join할 이름과 JoinType을 돌려준다. predicate 경로와 fetch 경로를 결합한다.
     *
     * <p>{@link JpaCriteriaSupport#buildFetchPlan}에 위임하므로 fetch 경로가
     * 중복 join 없이 정확히 한 번만 등록된다.</p>
     */
    protected Map<String, JoinType> getJoinTypeMap(SearchParam searchParam) {
        Set<String> predicatePaths = JpaCriteriaSupport.extractPredicateJoinPaths(searchParam);
        Map<String, JoinType> fetchPaths = getFetchJoin(searchParam);
        return JpaCriteriaSupport.buildFetchPlan(predicatePaths, fetchPaths, false)
                .joins();
    }

    /**
     * count query 여부 검사
     * @param criteriaQuery
     * @return
     */
    protected boolean isCountQuery(CriteriaQuery<?> criteriaQuery) {
        Class<?> rt = criteriaQuery.getResultType();
        return rt == Long.class || rt == long.class;
    }

    /**
     * join/fetch 경로를 Criteria 쿼리에 적용한다.
     *
     * <p>동일 association에 대해 ensureJoin()과 ensureFetch()가 모두 호출되면
     * Hibernate SQL에 중복 JOIN이 생성된다. 따라서 fetch 대상 경로는 fetch를
     * 먼저 적용해 join과 fetch 그래프를 한 번에 만들고, 나머지 predicate 경로에
     * 대해서만 join을 추가한다.</p>
     */
    protected JpaCriteriaSupport.Paths processJoinFetch(Root<E> root, CriteriaQuery<?> query, SearchParam searchParam) {
        JpaCriteriaSupport.Paths paths = JpaCriteriaSupport.createPaths();

        boolean countQuery = isCountQuery(query);
        boolean fetchAllowed = !countQuery && allowFetchJoin(searchParam, query);

        Set<String> predicatePaths = JpaCriteriaSupport.extractPredicateJoinPaths(searchParam);
        Map<String, JoinType> fetchPaths = getFetchJoin(searchParam);

        JpaCriteriaSupport.FetchPlan plan = JpaCriteriaSupport.buildFetchPlan(predicatePaths, fetchPaths, fetchAllowed);

        // fetch 대상 경로를 먼저 적용 → ensureFetch가 내부적으로 JOIN까지 만든다.
        for (Map.Entry<String, JoinType> e : plan.fetches().entrySet()) {
            JpaCriteriaSupport.ensureFetch(root, e.getKey(), e.getValue(), paths);
        }
        // fetch로 이미 처리되지 않은 predicate 경로만 join으로 추가한다.
        for (Map.Entry<String, JoinType> e : plan.joins().entrySet()) {
            if (!plan.fetches().containsKey(e.getKey())) {
                JpaCriteriaSupport.ensureJoin(root, e.getKey(), e.getValue(), paths);
            }
        }

        return paths;
    }

    /**
     * join 경로가 준비되어 있지 않은 경우에도 안전하게 Path를 만들기 위해
     * joinPaths에 없으면 즉시 ensureJoin() 해서 보완한다.
     * @param root
     * @param paths
     * @param orgColumn
     * @return
     */
    protected Path<?> resolvePath(Root<E> root, JpaCriteriaSupport.Paths paths, String orgColumn) {
        String joinName = getJoinName(orgColumn);
        String column = getColumnName(orgColumn);

        if (StringCheck.isEmpty(column)) return root; // 방어

        if ("root".equals(joinName)) {
            return root.get(column);
        }

        From<?, ?> from = paths.joins().get(joinName);
        if (from == null) {
            // 안전 보완: join이 누락된 경우 INNER로 기본 생성(정책에 맞게 LEFT로 바꿔도 됨)
            JpaCriteriaSupport.ensureJoin(root, joinName, JoinType.INNER, paths);
            from = paths.joins().get(joinName);
        }

        return (from == null) ? root.get(column) : from.get(column);
    }

    /**
     * 함수 호출이나 다른 기능을 이용해서 Predicate를 자체적으로 만든다.
     * // 1. 함수 호출 시 리터럴 전달
     *	Expression<String> leftFunc = cb.function(
     *	    "MY_CHECK_FUNC",
     *	    String.class,
     *	    root.get("id"),
     *	    cb.literal(param1) // String을 Expression으로 변환
     *	);
     *
     *	// 2. LIKE 패턴 생성 (Expression끼리 결합)
     *	Expression<String> pattern = cb.concat(cb.literal(searchKeyword), "%");
     *
     *	// 3. 최종 조건 생성
     *	Predicate finalPredicate = cb.like(leftFunc, pattern);
     * @param root
     * @param cb
     * @param path
     * @param sc
     * @return
     */
    protected Predicate buildPredicate(Root<E> root, CriteriaBuilder cb, Path<?> path, SearchColumn sc) {

        return JpaCriteriaSupport.buildPredicate(cb, path, sc);
    }

    /**
     * SearchColumn을 특정 값을 변경할 때 사용
     * 예) handPhone일 경운 EQUAL이면 value값을 SHA-256(value)으로 만들어  handPhoneHash와 비교 필요
     * @param sc
     * @return
     */
    protected SearchColumn transformSearchColumn(SearchColumn sc) {
        return sc;
    }

    /* =====================================================
     * Specification
     * ===================================================== */

    protected Specification<E> getSpecification(SearchParam searchParam) {
        // null 검색 파라미터는 "필터 없음"으로 취급한다. Lambda는 lazy 실행되므로
        // searchParam 필드를 외부에서 캡처하지 말고 final 로컬 변수로 복사한다.
        final List<SearchColumn> columnList =
                (searchParam == null) ? Collections.emptyList() : searchParam.getColumnList();
        final boolean isOr = (searchParam != null) && searchParam.isOr();

        return (Root<E> root, CriteriaQuery<?> query, CriteriaBuilder cb) -> {
            JpaCriteriaSupport.Paths paths = processJoinFetch(root, query, searchParam);

            Function<SearchColumn, Predicate> condition = column -> columnPredicate(root, paths, cb, column);
            List<Predicate> predicates = new ArrayList<>();
            for (SearchColumn column : columnList) {
                Predicate predicate = condition.apply(column);
                if (predicate != null) {
                    predicates.add(predicate);
                }
            }
            SearchGroup group = searchParam == null ? null : searchParam.getGroup();
            if (group == null) {
                return predicates.isEmpty() ? cb.conjunction() : combine(cb, isOr, predicates);
            }
            Predicate nested = groupPredicate(cb, group, condition);
            return predicates.isEmpty() ? nested : cb.and(combine(cb, isOr, predicates), nested);
        };
    }

    /** 생략되는 조건과 상수 술어는 불필요한 INNER 조인을 유발하지 않는다. */
    private Predicate columnPredicate(
            Root<E> root, JpaCriteriaSupport.Paths paths, CriteriaBuilder cb, SearchColumn column) {
        if (column == null || StringCheck.isEmpty(column.getColumn())) {
            return null;
        }
        SearchColumn transformed = transformSearchColumn(column);
        if (JpaCriteriaSupport.isPredicateOmitted(transformed)) {
            return null;
        }
        Path<?> path = JpaCriteriaSupport.isPathIndependentPredicate(transformed)
                ? root
                : resolvePath(root, paths, transformed.getColumn());
        return buildPredicate(root, cb, path, transformed);
    }

    private Predicate groupPredicate(
            CriteriaBuilder cb, SearchGroup group, Function<SearchColumn, Predicate> condition) {
        List<Predicate> terms = new ArrayList<>();
        for (SearchColumn column : group.columnList()) {
            Predicate predicate = condition.apply(column);
            if (predicate == null) {
                throw new IllegalArgumentException("검색 그룹 조건 누락");
            }
            terms.add(predicate);
        }
        for (SearchGroup child : group.groups()) {
            terms.add(groupPredicate(cb, child, condition));
        }
        return combine(cb, group.or(), terms);
    }

    private Predicate combine(CriteriaBuilder cb, boolean or, List<Predicate> terms) {
        Predicate[] predicates = terms.toArray(Predicate[]::new);
        return or ? cb.or(predicates) : cb.and(predicates);
    }

    protected Specification<E> getCountSpecification(SearchParam searchParam) {
        return getSpecification(searchParam);
    }

    /* =====================================================
     * Sort / Pageable
     * ===================================================== */

    protected Sort toSort(List<SearchSort> searchSortList) {
        if (searchSortList == null || searchSortList.isEmpty()) return Sort.unsorted();
        ;

        List<Sort.Order> sortList = new ArrayList<>();
        // 정렬 설정
        for (SearchSort searchSort : searchSortList) {

            String orgColumn = searchSort.getColumn();
            SortOrderType order = searchSort.getOrder();
            if (StringCheck.isEmpty(orgColumn) || order == null) {
                continue;
            }

            String column = orgColumn;

            if (column.indexOf(".") == -1) {
                String joinName = getJoinName(column);

                if (joinName != null && !"root".equals(joinName)) {
                    column = joinName + "." + column;
                }
            }

            Sort.Direction dir = (order == SortOrderType.DESC) ? Sort.Direction.DESC : Sort.Direction.ASC;
            sortList.add(new Sort.Order(dir, column));
        }

        return sortList.isEmpty() ? Sort.unsorted() : Sort.by(sortList);
    }

    protected Pageable toPageable(SearchParam param) {
        if (param == null) return null;

        int offset = param.getOffset();
        int limit = param.getLimit();
        if (offset < 0 || limit <= 0) {
            // 불완전한 offset/limit은 버리고 0 기반 page/size에서 시작 위치를 계산한다.
            int page = Math.max(param.getPage(), 0);
            limit = param.getSize() > 0 ? param.getSize() : OffsetLimitPageable.DEFAULT_LIMIT;
            offset = (int) Math.min((long) page * limit, Integer.MAX_VALUE);
        }

        return OffsetLimitPageable.of(offset, limit, toSort(param.getSortList()));
    }

    /* =====================================================
     * Query execution (중복 제거)
     * ===================================================== */

    /**
     * 검색 조건으로 Entity 목록을 가져온다.
     *
     * @param param
     * @return
     */
    protected List<E> listEntityBySearchParam(SearchParam param) {
        Specification<E> spec = getSpecification(param);

        if (param != null && !param.isAll() && param.isNeedPage()) {
            Pageable pr = toPageable(param);
            // Slice가 다음 페이지를 확인하려고 한 행을 더 요청하므로 최대 크기는 기존 경로를 유지한다.
            if (pr.getPageSize() == Integer.MAX_VALUE) {
                return jpaSpec().findAll(spec, pr).getContent();
            }
            return jpaSpec().findBy(spec, query -> query.slice(pr).getContent());
        }

        Sort sort = toSort(param != null ? param.getSortList() : null);
        return jpaSpec().findAll(spec, sort);
    }

    /**
     * 검색 조건으로 목록을 가져온다.
     *
     * @param param
     * @return
     */
    protected Page<E> listEntityBySearchParamWithPage(SearchParam param) {
        Specification<E> spec = getSpecification(param);
        Pageable pr = toPageable(param);
        return jpaSpec().findAll(spec, pr);
    }

    /**
     * 검색 조건으로 목록을 가져온다.
     *
     * <p>{@code param}이 null이면 필터/정렬/페이징 없이 전체 목록을 반환한다.</p>
     */
    protected List<D> listBySearchParam(SearchParam param) {
        boolean includeOrigin = isOrigin(param);
        return convertListToDTO(listEntityBySearchParam(param), includeOrigin);
    }

    protected PageResult<D> toPageResult(Page<D> dtoPage) {
        return new PageResult<>(dtoPage.toList(), dtoPage.getNumber(), dtoPage.getSize(), dtoPage.getTotalElements());
    }

    /**
     * {@code param}이 null이면 필터 없이 전체를 1페이지로 반환한다.
     */
    protected PageResult<D> listBySearchParamWithPage(SearchParam param) {
        boolean includeOrigin = isOrigin(param);
        Page<E> entityPage = listEntityBySearchParamWithPage(param);
        return toPageResult(getDtoPage(entityPage, includeOrigin));
    }

    /**
     * {@code param}이 null이면 전체 카운트를 반환한다 ({@link #countAllEntity()}와 동일).
     */
    protected long countBySearchParam(SearchParam param) {
        if (param == null) {
            return this.countAllEntity();
        }
        Specification<E> spec = getCountSpecification(param);
        return jpaSpec().count(spec);
    }

    protected E getFirstEntity(SearchParam searchParam) {
        if (searchParam == null) return null;

        Specification<E> spec = getSpecification(searchParam);
        Sort sort = toSort(searchParam.getSortList());

        return jpaSpec()
                .findBy(spec, query -> {
                    if (sort != null && sort.isSorted()) {
                        query = query.sortBy(sort);
                    }

                    return query.first();
                })
                .orElse(null);
    }

    /**
     * native query로 목록을 받는다.
     * @param query
     * @param params
     * @return
     */
    @SuppressWarnings("unchecked")
    protected List<E> listNativeQuery(String query, Map<String, Object> params) {

        // Native Query 생성
        Query nativeQuery = entityManager.createNativeQuery(query, entityClass);

        // 파라미터 바인딩 처리
        if (params != null && !params.isEmpty()) {
            params.forEach(nativeQuery::setParameter);
        }

        return nativeQuery.getResultList();
    }

    /* =====================================================
     * public methods
     * ===================================================== */

    @Transactional(readOnly = true)
    public boolean isExist(ID id) {
        Objects.requireNonNull(id, "id must not be null");
        return this.existsById(id);
    }

    @Transactional
    public D save(D dto) {
        Objects.requireNonNull(dto, "dto must not be null");
        E entity = Objects.requireNonNull(convertToEntity(dto), "converted entity must not be null");
        E saved = saveEntity(entity);
        return convertToDTO(saved);
    }

    @Override
    @Transactional
    public D add(D dto) {
        Objects.requireNonNull(dto, "dto must not be null");
        E entity = Objects.requireNonNull(convertToEntity(dto), "converted entity must not be null");
        touchInsertUpdate(entity);
        E saved = insert(entity);
        return convertToDTO(saved);
    }

    @Override
    @Transactional
    public D edit(D dto) {
        Objects.requireNonNull(dto, "dto must not be null");
        E entity = Objects.requireNonNull(convertToEntity(dto), "converted entity must not be null");
        touchUpdate(entity);
        E saved = update(entity);
        return convertToDTO(saved);
    }

    @Transactional
    public D remove(ID id) {
        Objects.requireNonNull(id, "id must not be null");
        E saved = this.delete(id);
        return convertToDTO(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public D get(ID id) {
        Objects.requireNonNull(id, "id must not be null");
        return convertToDTO(getEntity(id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<D> list(SearchParam searchParam) {
        return listBySearchParam(searchParam);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<D> listWithPage(SearchParam searchParam) {
        if (searchParam != null && searchParam.isNeedPage()) {
            return listBySearchParamWithPage(searchParam);
        }
        return new PageResult<>(listBySearchParam(searchParam));
    }

    @Override
    @Transactional(readOnly = true)
    public long count(SearchParam searchParam) {
        return countBySearchParam(searchParam);
    }

    @Override
    @Transactional(readOnly = true)
    public long countAll() {
        return this.countAllEntity();
    }

    @Override
    @Transactional(readOnly = true)
    public D getFirst(SearchParam searchParam) {
        E entity = getFirstEntity(searchParam);
        if (entity == null) {
            return null;
        }
        return convertToDTO(entity, isOrigin(searchParam));
    }

    @Override
    @Transactional
    public void addAll(List<D> dtoList) {
        if (dtoList == null || dtoList.isEmpty()) {
            return;
        }

        int size = dtoList.size();
        for (int i = 0; i < size; i++) {

            add(dtoList.get(i));

            // BATCH_SIZE 단위로 flush만 수행한다. clear()는 주변 트랜잭션이 관리 중인
            // 엔티티까지 분리하므로 사용하지 않는다.
            if ((i + 1) % BATCH_SIZE == 0) {
                entityManager.flush();
            }
        }

        // 정확히 BATCH_SIZE의 배수여도 기존과 같이 마지막 flush를 수행한다.
        entityManager.flush();
    }

    /* =====================================================
     * timestamp helpers
     * ===================================================== */

    private void touchInsertUpdate(E entity) {
        if (entity instanceof AbstractEntity) {
            long curTime = DateUtil.currentTime();
            ((AbstractEntity) entity).setInsertTime(curTime);
            ((AbstractEntity) entity).setUpdateTime(curTime);
        }
    }

    private void touchUpdate(E entity) {
        if (entity instanceof AbstractEntity) {
            long curTime = DateUtil.currentTime();
            ((AbstractEntity) entity).setUpdateTime(curTime);
        }
    }
}
