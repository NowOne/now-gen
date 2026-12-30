package com.nowone.cm.action.impl;

import com.nowone.cm.action.CmDataMap;
import com.nowone.cm.action.InterActionParam;
import com.nowone.cm.action.abst.AbstractActionExecutor;

/**
 * {@link InterActionParam}을 입력으로 받아 등록된 인터랙션을 실행하고 {@link CmDataMap} 결과를
 * 반환하는 실행기 구현체입니다.
 *
 * <p>액션 이름 허용 규칙·{@code null} 처리·예외 코드({@link com.nowone.cm.exception.CmException}
 * 등) 및 반환값 정책은 {@link AbstractActionExecutor}, {@link InterActionRegistry},
 * 대상 액션 구현체 계약을 따릅니다.</p>
 */
public class InterActionExecutor extends AbstractActionExecutor<InterActionParam, CmDataMap> {

    /**
     * 지정된 {@link InterActionRegistry}를 사용해 {@code InterActionExecutor}를 생성합니다.
     *
     * @param registry 실행할 인터랙션을 조회할 레지스트리({@code null} 허용 여부는 상위 클래스 계약 따름)
     */
    public InterActionExecutor(InterActionRegistry registry) {
        super(registry);
    }
}
