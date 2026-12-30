package com.nowone.cm.context;

import java.util.Map;

/** 솔루션이 지정한 이름과 일치하는 구현만 선택하고 잘못된 설정은 기동 시 거부한다. */
public final class BeanSelector {

    private BeanSelector() {}

    public static <T> T select(Map<String, T> candidates, String beanName, Class<T> type) {
        T selected = candidates.get(beanName);
        if (selected == null) {
            throw new IllegalStateException("No bean named '" + beanName + "' for type " + type.getName()
                    + ", candidates=" + candidates.keySet());
        }

        return selected;
    }
}
