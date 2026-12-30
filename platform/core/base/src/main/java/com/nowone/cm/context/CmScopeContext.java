package com.nowone.cm.context;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.Callable;

/**
 * 요청 범위의 문자열 컨텍스트를 전달하는 전역 {@link ScopedValue} 유틸리티.
 *
 * <p>호출자가 전달한 Map은 바인딩 전에 복사하며, 조회 시에는 수정 불가능한 view를 반환한다. 기존 호환성을 위해 {@link
 * #setValue(String, String)}를 통한 명시적 변경만 허용한다. 재바인딩된 작업은 실행할 때마다 독립 Map을 사용하므로 반복·병렬 실행 간
 * 변경 내용이 공유되지 않는다.
 */
public class CmScopeContext {

    public static final ScopedValue<Map<String, String>> CONTEXT = ScopedValue.newInstance();

    private static final Map<String, String> EMPTY = Collections.emptyMap();

    public static Map<String, String> getMap() {
        return CONTEXT.isBound() ? Collections.unmodifiableMap(CONTEXT.get()) : EMPTY;
    }

    public static void setValue(String key, String value) {

        if (!CONTEXT.isBound()) {
            return;
        }

        if (key == null || value == null) {
            return;
        }

        CONTEXT.get().put(key, value);
    }

    public static String getValue(String key) {
        if (!CONTEXT.isBound()) {
            return null;
        }

        return CONTEXT.get().get(key);
    }

    /**
     * 주어진 map으로 스코프 바인딩 후 실행
     * @param map
     * @param runnable
     */
    public static void withRun(Map<String, String> map, Runnable runnable) {
        Map<String, String> scopedMap = map == null ? new HashMap<>() : new HashMap<>(map);
        ScopedValue.where(CONTEXT, scopedMap).run(runnable);
    }

    /**
     * 현재 컨텍스트를 스냅샷 떠서 다른 스레드에서 재바인딩할 Runnable 생성
     * @param task
     * @return
     */
    public static Runnable rebind(Runnable task) {
        Map<String, String> snapshot = new HashMap<>(getMap());
        return () -> ScopedValue.where(CONTEXT, new HashMap<>(snapshot)).run(task);
    }

    /**
     * 현재 컨텍스트를 스냅샷 떠서 Callable에도 적용하고 싶을 때
     * @param <T>
     * @param task
     * @return
     */
    public static <T> Callable<T> rebind(Callable<T> task) {
        Map<String, String> snapshot = new HashMap<>(getMap());
        return () -> ScopedValue.where(CONTEXT, new HashMap<>(snapshot)).<T, Exception>call(task::call);
    }
}
