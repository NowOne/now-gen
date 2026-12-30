package com.nowone.cm.data.persistence.impl;

import com.nowone.cm.data.persistence.abst.AbstractLocalDataAdapter;
import com.nowone.cm.data.search.SearchParam;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Objects;

/**
 * List와 Map을 이용한 로컬 DataService.
 * 생성자와 replace의 입력 목록에서 ID가 중복되거나 add에 이미 저장된 ID가 들어오면
 * {@link IllegalStateException}을 던진다. replace는 새 목록을 검증한 뒤 기존 데이터를 교체한다.
 * 조회 결과의 맵은 내부 상태와 분리된 얕은 복사본이다.
 */
public class DefaultMapDataAdapter extends AbstractLocalDataAdapter<Map<String, Object>, String> {

    private final Map<String, Map<String, Object>> dataById = new LinkedHashMap<>();

    protected final String keyName; // key 이름

    public DefaultMapDataAdapter() {
        this("key", null);
    }

    public DefaultMapDataAdapter(String keyName) {
        this(keyName, null);
    }

    public DefaultMapDataAdapter(List<Map<String, Object>> dataList) {
        this("key", dataList);
    }

    public DefaultMapDataAdapter(String keyName, List<Map<String, Object>> dataList) {
        this.keyName = Objects.requireNonNull(keyName, "keyName");
        insertCopies(dataById, dataList);
    }

    protected String getKeyName() {
        return keyName;
    }

    /**
     * 맵 컨테이너만 얕게 복사한다. 불변 값은 내부 상태에 영향을 줄 수 없지만,
     * 가변 값은 참조를 공유하므로 깊은 격리를 보장하지 않는다.
     *
     * @param data 복사할 맵
     * @return 새 {@link HashMap} 복사본. 입력이 {@code null}이면 {@code null}
     */
    private Map<String, Object> copy(Map<String, Object> data) {
        return data == null ? null : new HashMap<>(data);
    }

    private String requireKey(Map<String, Object> data) {
        Objects.requireNonNull(data, "data");
        return Objects.requireNonNull(getKey(data), keyName);
    }

    private void insertCopies(Map<String, Map<String, Object>> target, List<Map<String, Object>> dataList) {
        if (dataList == null) {
            return;
        }
        for (Map<String, Object> data : dataList) {
            insertCopy(target, data);
        }
    }

    @Override
    public void replace(List<Map<String, Object>> dataList) {
        Map<String, Map<String, Object>> replacement = new LinkedHashMap<>();
        insertCopies(replacement, dataList);
        dataById.clear();
        dataById.putAll(replacement);
    }

    @Override
    public Map<String, Object> get(String oid) {
        return oid == null ? null : copy(dataById.get(oid));
    }

    @Override
    public boolean isExist(String oid) {
        return oid != null && dataById.containsKey(oid);
    }

    @Override
    public Map<String, Object> add(Map<String, Object> dto) {
        return copy(insertCopy(dataById, dto));
    }

    private Map<String, Object> insertCopy(Map<String, Map<String, Object>> target, Map<String, Object> dto) {
        String key = requireKey(dto);
        Map<String, Object> newData = copy(dto);
        if (target.putIfAbsent(key, newData) != null) {
            throw new IllegalStateException("Data already exists: " + key);
        }
        return newData;
    }

    @Override
    public Map<String, Object> edit(Map<String, Object> dto) {
        String oid = requireKey(dto);
        Map<String, Object> savedMap = dataById.get(oid);
        if (savedMap == null) {
            throw new NoSuchElementException("Data not found: " + oid);
        }

        savedMap.putAll(dto);
        return copy(savedMap);
    }

    @Override
    public void remove(String oid) {
        if (oid != null) {
            dataById.remove(oid);
        }
    }

    @Override
    public void clear() {
        dataById.clear();
    }

    @Override
    public long count(SearchParam sp) {
        if (sp != null && !sp.hasConditions()) {
            return countAll();
        }
        return super.count(sp);
    }

    @Override
    public long countAll() {
        return dataById.size();
    }

    /**
     * 내부 상태와 분리된 수정 가능한 맵 복사본을 읽기 전용 목록으로 반환한다.
     * 각 맵은 얕은 복사본이므로 값 객체의 참조는 공유된다.
     *
     * @return 원소 맵의 얕은 복사본을 담은 읽기 전용 목록
     */
    @Override
    public List<Map<String, Object>> listAll() {
        return dataById.values().stream().map(this::copy).toList();
    }

    @Override
    public String getKey(Map<String, Object> dto) {
        if (dto == null) {
            return null;
        }

        return (String) dto.get(getKeyName());
    }

    @Override
    public Object getValue(Map<String, Object> dto, String name) {
        if (dto == null) {
            return null;
        }

        return dto.get(name);
    }
}
