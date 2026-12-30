package com.nowone.cm.action.abst;

import com.nowone.cm.action.CmDataMap;

/**
 * Action이 사용하는 입력 데이터 + 부가 컨텍스트(CmDataMap)를 묶는 컨테이너.
 * @param <T> 실제 도메인 데이터 타입
 */
public abstract class AbstractActionData<T> {

    private final T data;

    private final CmDataMap dataMap;

    public AbstractActionData(T data) {
        this(data, null);
    }

    public AbstractActionData(T data, CmDataMap dataMap) {

        this.data = data;
        this.dataMap = dataMap;
    }

    public T getData() {
        return this.data;
    }

    public CmDataMap getDataMap() {
        return this.dataMap;
    }
}
