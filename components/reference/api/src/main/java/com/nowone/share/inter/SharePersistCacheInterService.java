package com.nowone.share.inter;

import java.util.Map;

/**
 * DB등에 저장
 * 로그인 관련 querystring, key 등 Cache 서비스
 *
 */
public interface SharePersistCacheInterService {

    String get(String groupId, String name);

    /**
     * 그룹의 항목을 이름과 값으로 반환한다. 단건 조회와 같이 만료 시각부터 제외하며 무기한 항목은 포함한다.
     * 그룹 ID가 null 또는 빈 문자열이거나 유효한 항목이 없으면 빈 맵을 반환한다.
     */
    Map<String, String> getByGroup(String groupId);

    /**
     * 그룹과 이름에 해당하는 값을 영속 캐시에 저장한다.
     * @param ttlMillis 만료까지의 밀리초. null 또는 0 이하면 만료 기한이 없다.
     */
    void set(String groupId, String name, String value, Long ttlMillis);

    void remove(String groupId, String name);

    /**
     * 그룹·이름의 값을 원자적으로 삭제하고 반환한다. 없거나 만료되었으면 null이다.
     * 삭제는 트랜잭션 안에서 원자적이며 외부 트랜잭션에 참여하면 그 롤백으로 복원될 수 있다.
     */
    String removeAndGet(String groupId, String name);

    void remove(String groupId);
}
