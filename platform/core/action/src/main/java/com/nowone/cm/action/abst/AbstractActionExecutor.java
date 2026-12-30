package com.nowone.cm.action.abst;

import com.nowone.cm.action.CmAction;
import com.nowone.cm.action.CmActionExecutor;
import com.nowone.cm.action.CmActionRegistry;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;

/**
 * Action 실행
 *
 * @param <T>
 * @param <R>
 */
public abstract class AbstractActionExecutor<T, R> implements CmActionExecutor<T, R> {

    private final CmActionRegistry<T, R> registry;

    public AbstractActionExecutor(CmActionRegistry<T, R> registry) {
        this.registry = registry;
    }

    /**
     * 등록된 액션을 찾아 실행한다. 레지스트리가 던진 예외는 그대로 전파한다.
     *
     * @param actionName 비어 있거나 공백만으로 이루어지지 않은 액션 이름
     * @param param 액션에 전달할 인자
     * @return 액션이 반환한 실행 결과
     * @throws CmException 이름이 {@code null}, 빈 문자열 또는 공백뿐이면 {@code NULL_ERROR},
     *     유효한 이름을 액션으로 찾지 못하면 {@code NOT_FOUND}
     */
    @Override
    public R execute(String actionName, T param) {
        if (actionName == null || actionName.isBlank()) {
            throw new CmException(CmErrorCode.NULL_ERROR, new String[] {actionName});
        }

        CmAction<T, R> action = registry.getAction(actionName);

        // CmActionRegistry 계약은 null 반환을 금지한다. 비준수 구현의 null 반환은 입력 오류가 아니라
        // 유효한 이름을 액션으로 찾지 못한 경우이므로 방어적으로 NOT_FOUND로 처리한다.
        if (action == null) {
            throw new CmException(CmErrorCode.NOT_FOUND, new String[] {actionName});
        }

        return action.perform(param);
    }
}
