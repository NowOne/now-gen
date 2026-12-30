package com.nowone.cm.graphql.service;

import com.nowone.cm.data.search.PageResult;
import com.nowone.cm.data.search.SearchParam;
import java.util.List;

public interface GqlService<D, ID> {

    /**
     * 도메인 식별자로 DTO 한 건을 조회한다. 식별자 검증과 조회 실패 처리는 구현체 또는 하위 서비스가 담당한다.
     *
     * @param id 도메인에서 정의한 타입과 형식의 식별자
     * @return 조회한 DTO. 대상이 없을 때의 반환 또는 오류는 구현체와 하위 서비스의 계약을 따른다.
     */
    D get(ID id);

    /**
     * 입력 DTO로 대상을 등록한다. 필수 값 누락이나 중복 등 등록 오류는 구현체 또는 하위 서비스가 처리한다.
     *
     * @param dto 등록할 데이터를 담은 DTO
     * @return 하위 서비스에서 처리한 등록 결과 DTO
     */
    D add(D dto);

    /**
     * 입력 DTO로 기존 대상을 수정한다. 식별자 해석, 대상 부재 및 수정 오류는 구현체 또는 하위 서비스가 처리한다.
     *
     * @param dto 수정 대상 식별 정보와 변경할 데이터를 담은 DTO
     * @return 하위 서비스에서 처리한 수정 결과 DTO
     */
    D edit(D dto);

    /**
     * 입력 DTO가 지정한 대상을 삭제한다. 삭제에 사용할 키의 선택과 대상 부재 및 삭제 오류 처리는
     * 구현체 또는 하위 서비스의 계약을 따른다.
     *
     * @param dto 삭제 대상을 식별하는 데 필요한 정보를 담은 DTO
     * @return 하위 서비스에서 처리한 삭제 결과 DTO
     */
    D remove(D dto);

    /**
     * 검색 조건에 맞는 DTO 목록을 조회한다. 조건 누락이나 조회 실패는 구현체 또는 하위 서비스가 처리한다.
     *
     * @param sp 검색 조건과 정렬을 담은 파라미터
     * @return 조회된 DTO 목록. 일치 항목이 없을 때의 결과는 하위 서비스의 계약을 따른다.
     */
    List<D> list(SearchParam sp);

    /**
     * 검색 조건에 맞는 DTO를 페이지 단위로 조회한다. 조건이나 페이지 정보의 누락 및 조회 오류는
     * 구현체 또는 하위 서비스가 처리한다.
     *
     * @param sp 검색 조건과 정렬 및 페이지 정보를 담은 파라미터
     * @return DTO 목록과 페이지 정보를 담은 결과. 일치 항목이 없을 때의 결과는 하위 서비스의 계약을 따른다.
     */
    PageResult<D> listWithPage(SearchParam sp);

    /**
     * 검색 조건에 맞는 대상의 건수를 조회한다. 조건 누락이나 집계 오류는 구현체 또는 하위 서비스가 처리한다.
     *
     * @param sp 집계에 적용할 검색 조건을 담은 파라미터
     * @return 하위 서비스에서 집계한 조건 일치 건수
     */
    Long count(SearchParam sp);

    /**
     * 별도의 검색 조건 없이 전체 대상의 건수를 조회한다. 대상이 없을 때의 집계와 조회 오류는 하위 서비스의
     * 계약을 따른다.
     *
     * @return 하위 서비스에서 집계한 전체 건수
     */
    Long countAll();
}
