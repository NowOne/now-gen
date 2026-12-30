package com.nowone.cm.action.impl;

import com.nowone.cm.action.CmDataMap;
import com.nowone.cm.action.InterAction;
import com.nowone.cm.action.InterActionParam;
import com.nowone.cm.action.abst.AbstractActionRegistry;
import java.util.Map;

/**
 * 이름 기반으로 {@link InterAction}을 보관·조회하는 레지스트리 구현체입니다.
 *
 * <p>생성자에서 전달된 맵이 {@code null}이거나 비어 있으면 아무 항목도 등록하지 않고 반환하며,
 * 비어 있지 않은 경우 각 엔트리를 상위 레지스트리의 {@code register} 계약에 따라 등록합니다.
 * 허용 이름 규칙·{@code null} 처리·중복/미등록 예외 코드({@code NULL_ERROR},
 * {@code ALREADY_NAME_EXIST}, {@code NOT_FOUND} 등) 및 {@code null} 미반환 조회 계약은
 * 상위 클래스 및 {@link com.nowone.cm.action.CmActionRegistry} 계약을 따릅니다.</p>
 */
public class InterActionRegistry extends AbstractActionRegistry<InterActionParam, CmDataMap> {

    /**
     * 초기 액션 맵으로 {@code InterActionRegistry}를 생성합니다.
     *
     * @param actionMap 액션 이름을 키로, {@link InterAction}을 값으로 가지는 맵({@code null} 또는
     *     빈 맵이면 등록을 생략하고 반환; 키·값의 허용 규칙과 예외 코드는 상위 등록 계약 따름)
     * @throws com.nowone.cm.exception.CmException 초기 엔트리 등록 중 이름·액션 유효성 실패
     *     ({@code NULL_ERROR}) 또는 중복 이름({@code ALREADY_NAME_EXIST}) 등 상위 등록 예외 발생 시
     */
    public InterActionRegistry(Map<String, InterAction> actionMap) {

        if (actionMap == null || actionMap.isEmpty()) {
            return;
        }

        actionMap.forEach(this::register);
    }
}
