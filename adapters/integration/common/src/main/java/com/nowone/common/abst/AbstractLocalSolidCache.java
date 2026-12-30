package com.nowone.common.abst;

import com.nowone.cm.cache.CmSolidCache;
import com.nowone.cm.cache.abst.AbstractCaffeineLoadingCache;
import com.nowone.share.inter.ShareSolidCacheInterService;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.function.Function;

/**
 * 공유 저장소와 로컬 Caffeine 캐시를 사용하는 2단 캐시.
 *
 * <p>공유 저장소를 먼저 변경한다. 공유 저장소와 로컬 캐시의 변경은 하나의
 * 원자적 작업이 아니며, 이 클래스는 다른 인스턴스의 로컬 캐시를 무효화하지 않는다.
 *
 * <p>seconds 인자는 공유 캐시의 TTL에만 적용된다. 로컬 캐시는 저장하거나
 * 로딩한 시점부터 cacheTime을 적용하므로 공유 캐시가 만료된 뒤에도 값이 남을 수 있다.
 * 공유 캐시의 만료 시점을 정확히 반영하려면 남은 TTL 조회와
 * 로컬 캐시의 항목별 만료 설정을 지원해야 한다.
 *
 * <p>여기서 사용하는 공유 서비스의 get/evict API는 그룹 없이 키만 받는다.
 * 따라서 같은 키는 그룹이 달라도 동일한 값과 타입을 나타내야 한다.
 */
public abstract class AbstractLocalSolidCache<T> extends AbstractCaffeineLoadingCache<T> implements CmSolidCache<T> {

    protected final ShareSolidCacheInterService shareSolidCacheService;
    private final String group;
    private final Class<T> clazz;

    private final long solidCacheTime;

    public AbstractLocalSolidCache(
            ShareSolidCacheInterService shareSolidCacheService,
            String group,
            Class<T> clazz,
            long cacheTime,
            long refreshTime,
            int maxSize,
            long solidCacheTime,
            ExecutorService cacheExecutor) {
        super(cacheTime, refreshTime, maxSize, createLoader(shareSolidCacheService, clazz, group), cacheExecutor);

        this.shareSolidCacheService = shareSolidCacheService;
        this.group = group;
        this.clazz = clazz;
        this.solidCacheTime = solidCacheTime;
    }

    private static <V> Function<String, V> createLoader(
            ShareSolidCacheInterService service, Class<V> clazz, String group) {
        Objects.requireNonNull(service, "shareSolidCacheService must not be null");
        Objects.requireNonNull(clazz, "clazz must not be null");
        requireGroup(group);
        return key -> service.get(key, clazz).orElse(null);
    }

    private static String requireGroup(String group) {
        Objects.requireNonNull(group, "group must not be null");
        if (group.trim().isEmpty()) {
            throw new IllegalArgumentException("group must not be blank");
        }
        return group;
    }

    protected String getGroup() {
        return group;
    }

    protected Class<T> getClazz() {
        return clazz;
    }

    @Override
    public void put(String key, T value) {
        put(key, value, solidCacheTime, null);
    }

    @Override
    public void put(String key, T value, long solidCacheTime) {
        put(key, value, solidCacheTime, null);
    }

    @Override
    public void put(String key, T value, String group) {
        put(key, value, 0L, group);
    }

    /**
     * 공유 저장소에 먼저 저장한 뒤 로컬 캐시에 저장한다.
     * seconds가 0이면 cacheTime을 사용하며, 음수이면 예외를 발생시킨다.
     * group이 null이면 기본 그룹을 사용한다.
     * 공유 서비스가 실패를 예외로 알리는 경우 해당 예외를 호출자에게 전달한다.
     */
    @Override
    public void put(String key, T value, long solidCacheTime, String group) {
        Objects.requireNonNull(key, "key must not be null");
        Objects.requireNonNull(value, "value must not be null");
        if (solidCacheTime < 0L) {
            throw new IllegalArgumentException("seconds must not be negative");
        }

        String resolvedGroup = requireGroup(group == null ? this.group : group);
        long effectiveSeconds = solidCacheTime == 0L ? getCacheTime() : solidCacheTime;
        if (effectiveSeconds <= 0L) {
            throw new IllegalArgumentException("effective seconds must be positive");
        }
        long milliseconds = Math.multiplyExact(effectiveSeconds, 1000L);

        shareSolidCacheService.put(key, value, milliseconds, resolvedGroup);
        super.put(key, value);
    }

    @Override
    public void remove(String key) {
        Objects.requireNonNull(key, "key must not be null");
        shareSolidCacheService.evict(key);
        super.remove(key);
    }

    /**
     * 공유 저장소에서는 기본 그룹의 항목을 삭제하고, 로컬 캐시는 전체 삭제한다.
     * 별도로 지정한 다른 그룹의 항목은 공유 저장소에 남는다.
     */
    @Override
    public void clear() {
        shareSolidCacheService.removeByGroup(group);
        super.clear();
    }
}
