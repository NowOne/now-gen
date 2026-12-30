package com.nowone.cm.event;

import com.nowone.cm.event.abst.AbstractEvent;

/**
 * 도메인 이벤트의 영속 저장소를 추상화한 인터페이스.
 * <p>
 * 이벤트는 일반적으로 변경 이력(audit trail), 외부 시스템 동기화, 분석/리포팅 등의
 * 목적으로 별도 저장소에 보관된다. 이 인터페이스는 저장 매체(JDBC, JPA, NoSQL,
 * 외부 API 등)에 대한 의존성을 분리하기 위해 도입되었다.
 * </p>
 *
 * @author bds-cm
 * @since 1.0.0
 */
public interface EventHistoryService {

    /**
     * 이벤트 이력을 저장소에 추가(append)한다.
     * <p>
     * 구현체는 다음 사항을 보장해야 한다:</p>
     * <ul>
     *   <li>{@code event} 가 {@code null} 이면 안 된다.</li>
     *   <li>저장 실패 시 구현체 정책에 맞는 예외(예: {@code EventPersistException})를 던진다.</li>
     *   <li>트랜잭션 경계는 구현체 또는 호출 측({@code @Transactional})에 의해 결정된다.</li>
     * </ul>
     *
     * @param event 저장할 도메인 이벤트 (null 불가)
     */
    void add(AbstractEvent<?> event);
}
