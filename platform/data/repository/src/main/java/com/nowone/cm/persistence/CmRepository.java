/*
 * Copyright 2024 ⓒNowOne Co.,Ltd. ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2024-09-04 17:19:08
 */

package com.nowone.cm.persistence;

import com.nowone.cm.data.search.DataParam;
import com.nowone.cm.data.search.PageResult;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.dto.GeneralDTO;
import java.util.List;
import java.util.Map;

public interface CmRepository<D, ID> {

    /**
     * ID로 단건 조회. 없으면 null 리턴
     * @param id
     * @return
     */
    D get(ID id);

    /**
     * 검색 조건으로 단건 조회. 없으면 null 리턴
     * @param sp
     * @return
     */
    D getFirst(SearchParam sp);

    /**
     * 신규 데이터를 등록한다. 구현체는 ID 자동 발급이 필요할 경우
     * {@code IdGenerator}를 통해 키를 발급한 뒤 영속화해야 한다.
     *
     * <p>구현체는 반드시 트랜잭션({@code @Transactional}) 내에서 호출되어야 하며,
     * 등록 시각({@code insertTime}) / 수정 시각({@code updateTime}) 자동 갱신을 보장한다.</p>
     *
     * @param dto 등록할 DTO. {@code null} 허용하지 않음.
     * @return 영속화된 DTO (발급된 ID 포함)
     * @throws NullPointerException {@code dto}가 {@code null}인 경우
     * @throws IllegalArgumentException 도메인 유효성 검증 실패 시
     */
    D add(D dto);

    /**
     * 다건 등록. 배치 단위 처리/부분 실패 정책은 구현체에 명시한다.
     *
     * @implNote JPA 구현체는 기본적으로 {@code add}를 반복 호출하며,
     *           JDBC 구현체는 배치 INSERT를 사용할 수 있다.
     * @param dtoList 등록할 DTO 리스트. 이식 가능한 호출에는 {@code null} 리스트나 원소를 전달하지 않는다.
     *                JPA 구현은 {@code null} 또는 빈 리스트를 등록할 항목이 없는 것으로 처리한다.
     */
    void addAll(List<D> dtoList);

    /**
     * 단건 수정. {@code dto.oid} 또는 {@code dto.id}로 대상을 식별한다.
     * 식별 불가능한 경우 {@link IllegalArgumentException}을 던진다.
     *
     * @param dto 수정할 DTO. {@code null} 허용하지 않음.
     * @return 수정된 DTO
     */
    D edit(D dto);

    /**
     * 단건 삭제. {@code dto.oid} 또는 {@code dto.id}로 대상을 식별한다.
     *
     * @param dto 삭제할 DTO. {@code null} 허용하지 않음.
     * @return 삭제된 DTO (감사 로그/이력용 반환. 미사용 시 null 가능)
     */
    D remove(D dto);

    /**
     * 검색 조건으로 목록을 조회한다. 페이지 메타 정보는 포함하지 않는다.
     *
     * <p>JPA 구현은 {@link SearchParam#isNeedPage()}가 참이고 {@link SearchParam#isAll()}이
     * 거짓일 때만 페이징한다. {@link SearchParam.Builder#limit(int)}만 지정하면 반환 상한이
     * 보장되지 않는다. 페이징 시 {@link SearchParam#getOffset()}과
     * {@link SearchParam#getLimit()}이 유효하지 않으면 페이지 번호와 크기를 사용한다.
     *
     * @param sp 검색 조건. null 허용하지 않음.
     * @return 결과 리스트. 0건이면 빈 리스트(절대 null 아님).
     * @see #listWithPage(SearchParam) 페이지 메타가 필요한 경우
     */
    List<D> list(SearchParam sp);

    /**
     * 검색 조건으로 결과와 페이지 메타 정보를 조회한다.
     *
     * <p>JPA 구현은 {@link SearchParam#isNeedPage()}가 참이면 {@link SearchParam#isAll()}과
     * 무관하게 페이징한다. 두 플래그가 동시에 참이면 {@link #list(SearchParam)}와 동작이 다르다.
     *
     * @param sp 검색 조건. {@code null} 허용하지 않음.
     * @return 페이지 결과. {@code totalCount == 0} 이면 빈 리스트 반환 (절대 null 아님).
     */
    PageResult<D> listWithPage(SearchParam sp);

    /**
     * 검색 조건에 일치하는 행 수 (0 이상). 0은 결과 없음을 의미.
     * @param sp
     * @return
     */
    long count(SearchParam sp);

    /**
     * 테이블 전체 행 수.
     *
     * @return 0 이상의 정수. 테이블이 비어있어도 0 반환 (null 아님).
     */
    long countAll();

    /**
     * 구현체가 지원하는 경우 타입에 따른 저장소 동작을 수행한다.
     *
     * @implSpec 기본 구현은 인자에 관계없이 아무 동작도 하지 않고 호환성을 위해 빈 DTO를 반환한다.
     *           호출자는 이 반환값만으로 타입 미지원과 정상적인 빈 결과를 구분할 수 없다.
     * @param params 타입과 동작에 필요한 데이터
     * @return 구현체가 처리한 결과. 기본 구현은 빈 DTO를 반환한다.
     */
    default GeneralDTO callByType(DataParam params) {
        return new GeneralDTO(Map.of());
    }
}
