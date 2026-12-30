package com.nowone.cm.action.abst;

import com.nowone.cm.action.CmAction;
import com.nowone.cm.action.CmActionRegistry;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * Action 등록
 *
 * @param <T>
 * @param <R>
 */
public abstract class AbstractActionRegistry<T, R> implements CmActionRegistry<T, R> {

    private final ConcurrentMap<String, CmAction<T, R>> actions = new ConcurrentHashMap<>();

    @Override
    public void register(String name, CmAction<T, R> action) {
        if (name == null || name.isBlank()) {
            throw new CmException(CmErrorCode.NULL_ERROR, new String[] {name});
        }
        if (action == null) {
            throw new CmException(CmErrorCode.NULL_ERROR, new String[] {name + " action"});
        }

        // 조회와 삽입을 한 연산으로 처리해 동시 등록에서도 기존 액션을 교체하지 않는다.
        CmAction<T, R> existing = actions.putIfAbsent(name, action);
        if (existing != null) {
            throw new CmException(CmErrorCode.ALREADY_NAME_EXIST, new String[] {name});
        }
    }

    @Override
    public CmAction<T, R> getAction(String name) {
        if (name == null || name.isBlank()) {
            throw new CmException(CmErrorCode.NULL_ERROR, new String[] {name});
        }

        CmAction<T, R> action = actions.get(name);
        if (action == null) {
            throw new CmException(CmErrorCode.NOT_FOUND, new String[] {name});
        }
        return action;
    }
}
