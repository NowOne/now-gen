package com.nowone.share.inter.impl;

import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.util.DateUtil;
import com.nowone.share.cmm.dto.ShareDbCache;
import com.nowone.share.inter.SharePersistCacheInterService;
import com.nowone.share.service.ShareDbCacheService;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

/**
 * PersistCache(재현 불가능 데이터) 서비스.
 *
 * <p><strong>키 계약</strong></p>
 * <ul>
 *   <li>키 형식은 {@code encode(groupId) + ":" + name} 이다.</li>
 *   <li>{@code encode} 는 그룹 식별자에만 적용되며 {@code %} → {@code %25}, {@code :} → {@code %3A} 로
 *       치환한다(퍼센트를 먼저 치환해야 {@code "%3A"} 를 입력한 그룹과 충돌하지 않는다).</li>
 *   <li>{@code name} 에는 {@code :} 가 포함될 수 있다. 이름 추출은 <strong>첫 번째 구분자 이후 전체</strong>다.</li>
 *   <li>그룹 식별자는 요청 파라미터에서 오므로 구분자를 포함할 수 있다. 인코딩을 통해
 *       <strong>서로 다른 그룹·이름 조합이 같은 키를 만들 수 없도록</strong> 보장한다.</li>
 * </ul>
 *
 * <p><strong>그룹 태그 계약</strong></p>
 * <ul>
 *   <li>그룹 조회의 검색 컬럼명은 엔티티의 실제 속성명인 {@code cacheGroup} 이다.</li>
 *   <li>DB 그룹 태그에는 <strong>인코딩하지 않은 원본 그룹 식별자</strong>를 저장한다.
 *       그룹 조회와 그룹 단위 제거({@code removeByGroup})가 이 같은 태그 기준을 쓴다.</li>
 *   <li>그룹 항목 판정은 키 접두사(구분자 포함)로 한다. 구분자가 없으면 {@code "abc"} 조회에
 *       {@code "abcd"} 그룹 항목이 섞이고 이름이 깨진다.</li>
 * </ul>
 */
@Service("defaultSharePersistCacheInterService")
public class DefaultSharePersistCacheInterService implements SharePersistCacheInterService {

    /** PersistCache 키의 그룹/이름 구분자. */
    private static final String KEY_SEPARATOR = ":";

    /** 그룹 식별자의 {@code %} 인코딩 값. */
    private static final String ENCODED_PERCENT = "%25";

    /** 그룹 식별자의 {@code :} 인코딩 값. */
    private static final String ENCODED_COLON = "%3A";

    /** 그룹 조회 검색 컬럼명. 엔티티 속성명({@code cacheGroup})과 일치해야 한다. */
    private static final String CACHE_GROUP_COLUMN = "cacheGroup";

    protected final ShareDbCacheService shareDbCacheService;

    public DefaultSharePersistCacheInterService(ShareDbCacheService shareDbCacheService) {
        this.shareDbCacheService = shareDbCacheService;
    }

    /**
     * PersistCache 키를 만든다.
     *
     * <p>형식은 {@code encode(groupId) + ":" + name} 이고, 인코딩은 그룹 식별자에만 적용한다.
     * {@code get}·{@code set}·{@code remove(groupId, name)} 이 모두 이 메서드를 사용하므로
     * 키 생성 규칙은 세 경로에서 동일하다.</p>
     *
     * @param groupId 그룹 식별자
     * @param name 항목 이름
     * @return PersistCache 키
     */
    String getKey(String groupId, String name) {
        return encodeGroupId(groupId) + KEY_SEPARATOR + name;
    }

    /**
     * 그룹 식별자를 키 접두사로 안전하게 인코딩한다.
     *
     * <p>{@code %} 와 {@code :} 만 치환한다. 퍼센트를 먼저 치환해야 {@code "%3A"} 를 입력한 그룹이
     * {@code ":"} 를 포함한 그룹과 같은 키를 만들지 않는다.</p>
     *
     * @param groupId 그룹 식별자
     * @return 인코딩된 그룹 접두
     */
    static String encodeGroupId(String groupId) {
        if (groupId == null) {
            return "";
        }
        return groupId.replace("%", ENCODED_PERCENT).replace(":", ENCODED_COLON);
    }

    @Override
    public String get(String groupId, String name) {
        return shareDbCacheService.getValueByKey(getKey(groupId, name));
    }

    @Override
    public Map<String, String> getByGroup(String groupId) {
        if (groupId == null || groupId.isEmpty()) {
            return Map.of();
        }

        // 검색 컬럼명은 엔티티의 실제 속성명(cacheGroup)과 일치해야 한다.
        // 그룹 태그에는 원본 그룹 식별자가 저장되므로 값도 원본을 그대로 쓴다.
        SearchParam sp =
                SearchParam.builder().addColumn(CACHE_GROUP_COLUMN, groupId).build();

        List<ShareDbCache.DTO> list = shareDbCacheService.list(sp);

        if (list == null || list.isEmpty()) {
            return Map.of();
        }

        // 키 접두사는 구분자를 포함해야 한다. 구분자가 없으면 "abc" 조회에 "abcd" 항목이 섞인다.
        String prefix = encodeGroupId(groupId) + KEY_SEPARATOR;

        Map<String, String> map = new HashMap<>(list.size());

        long now = DateUtil.currentTime();
        for (ShareDbCache.DTO dto : list) {
            Long expiresAt = dto.getExpiresAt();
            if (expiresAt != null && expiresAt <= now) {
                continue;
            }

            String key = dto.getCacheKey();
            // key가 null이거나 형식이 맞지 않으면 스킵
            if (key == null || !key.startsWith(prefix)) {
                continue;
            }

            String cacheName = key.substring(prefix.length());

            map.put(cacheName, dto.getCacheValue());
        }

        return map;
    }

    @Override
    public void set(String groupId, String name, String value, Long ttlMillis) {

        String key = getKey(groupId, name);

        long effectiveTtl = ttlMillis == null ? 0L : Math.max(0L, ttlMillis);

        // 그룹 태그는 원본 그룹 식별자로 저장한다(조회·removeByGroup 과 같은 기준).

        shareDbCacheService.saveValue(key, value, effectiveTtl, groupId);
    }

    @Override
    public void remove(String groupId, String name) {
        String key = getKey(groupId, name);

        shareDbCacheService.removeByKey(key);
    }

    @Override
    public String removeAndGet(String groupId, String name) {
        return shareDbCacheService.removeAndGetValueByKey(getKey(groupId, name));
    }

    @Override
    public void remove(String groupId) {
        shareDbCacheService.removeByGroup(groupId);
    }
}
