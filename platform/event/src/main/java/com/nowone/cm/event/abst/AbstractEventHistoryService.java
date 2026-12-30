package com.nowone.cm.event.abst;

import com.nowone.cm.event.EventHistoryService;

/**
 * {@link EventHistoryService} 구현체가 상속받는 추상 베이스 클래스.
 * <p>
 * 향후 공통 트랜잭션/로깅/메트릭 수집 훅(예: {@code beforeAdd}, {@code afterAdd})을
 * 추가하기 위한 베이스 클래스로, 현재는 직접적인 멤버를 제공하지 않는다.
 * </p>
 *
 * @author bds-cm
 * @since 1.0.0
 */
public abstract class AbstractEventHistoryService implements EventHistoryService {

    /** 별도 초기화 없이 이벤트 이력 서비스의 기본 상태를 구성한다. */
    public AbstractEventHistoryService() {}
}
