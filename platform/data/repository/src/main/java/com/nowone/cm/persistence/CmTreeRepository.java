/*
 * Copyright 2024 ⓒNowOne S&C Co.,Ltd. ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2024-09-04 17:19:08
 */

package com.nowone.cm.persistence;

public interface CmTreeRepository<D, ID> extends CmRepository<D, ID> {

    /**
     * 루트로 부모를 변경하거나 루트 형제 순서를 바꾸기 전에 저장소의 지원 여부를 검증한다.
     *
     * @throws UnsupportedOperationException 구현체가 루트 부모·순서 변경을 지원하지 않는 경우
     * @implSpec 기본 구현은 기존 로컬 저장소 동작을 유지하기 위해 아무 작업도 하지 않는다.
     */
    default void validateRootMoveSupported() {}

    /**
     * {@code sortOrder} 보다 큰 모든 형제 노드의 {@code sortOrder}를
     * {@code value}만큼 증가시킨다.
     *
     * @param parentOid 대상 부모 노드 ID
     * @param sortOrder 기준 정렬 값(이 값보다 큰 형제들의 정렬값이 조정 대상)
     * @param value     증가량 (보통 {@code 1}, 감소 시 음수)
     * @return 영향을 받은 행 수 (0 이상)
     */
    int plusSiblingSortOrder(ID parentOid, long sortOrder, int value);

    /**
     * 자기 자신과 자식의 모든 useYn변경
     * @param oid
     * @param useYn
     */
    void changeSelfAndChildrenUseYn(ID oid, String useYn);

    /**
     * 부모중에 useYn의 개수
     * @param oid
     * @param useYn
     * @return
     */
    long countParentUseYn(ID oid, String useYn);

    /**
     * 자기 자신과 자식중에 useYn의 개수
     * @param oid
     * @param useYn
     * @return
     */
    long countSelfAndChildrenUseYn(ID oid, String useYn);

    /**
     * 자식의 모든 group path를 변경시킨다.
     * @param parentOid
     * @param depthOffset 변경된 depth 차이 (new - old)
     */
    int updateChildrenPath(ID parentOid, int depthOffset);

    /**
     * 현재 트랜잭션에서 지정한 노드에 배타 락을 획득한다.
     *
     * <p>호출자는 락이 필요한 작업에 이를 지원하는 구현체를 사용해야 한다.
     * 락 미지원은 대상 노드 부재와 다르며, 미지원 예외를 무시하고 변경을 계속해서는 안 된다.
     *
     * @param oid 락을 획득할 노드의 식별자
     * @return 락을 획득한 노드의 DTO
     * @throws UnsupportedOperationException 구현체가 현재 트랜잭션에 대한 배타 락을 지원하지 않는 경우
     * @implSpec 락 미지원 구현체는 일반 조회로 대체하거나 성공처럼 반환하지 않고 즉시 예외를 던진다.
     */
    D lockByOid(ID oid);
}
