package com.nowone.cm.dto.validator;

import java.util.Map;

/**
 * validate 타겟 파라미터
 * @param <D>
 */
public class ValidTarget<D> {

    public final D dto;

    public final D otherDTO;

    public final Map<String, Object> data;

    public ValidTarget(D dto) {
        this(dto, null);
    }

    public ValidTarget(D dto, D otherDTO) {
        this(dto, otherDTO, null);
    }

    public ValidTarget(D dto, D otherDTO, Map<String, Object> data) {
        this.dto = dto;
        this.otherDTO = otherDTO;
        this.data = data;
    }

    /**
     * 선택 메타데이터를 조회한다. 맵을 제공하지 않았거나 키가 없으면 {@code null}을 반환한다.
     * 호출자는 키에 대응하는 값 타입을 지정해야 한다.
     *
     * @param name 메타데이터 키
     * @param <T> 메타데이터 값의 타입
     * @return 대응하는 값 또는 {@code null}
     */
    @SuppressWarnings("unchecked")
    public <T> T get(String name) {
        return data == null ? null : (T) data.get(name);
    }
}
