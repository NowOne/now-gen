package com.nowone.cm.cache.abst;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.LoadingCache;
import com.github.benmanes.caffeine.cache.Scheduler;
import java.time.Duration;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;

/**
 * Caffeine의 {@link LoadingCache}를 사용해 캐시 미스 시 {@code loader}로 데이터를 조회하는
 * 추상 캐시 구현체입니다.
 *
 * <p>{@code refreshTime} 필드는 호출자가 전달한 <b>요청값(초)</b>이며, 실제 적용되는
 * 갱신 주기는 {@link #resolveRefreshTime(long, long)} 해석 및 Caffeine 빌더의
 * {@code refreshAfterWrite} 정책에서 결정됩니다. 기존 갱신 동작은 변경하지 않습니다.</p>
 *
 * @param <T> 캐시 값 타입
 */
public abstract class AbstractCaffeineLoadingCache<T> extends AbstractBaseCaffeineCache<T> {

    protected final LoadingCache<String, T> cache;

    /**
     * 호출자가 요청한 refresh 주기 요청값(초).
     *
     * <p>기본 생성 경로에서는 {@code -1L}이 요청값으로 전달되며, 실제 유효 정책은
     * {@link #resolveRefreshTime(long, long)}과 Caffeine의 {@code refreshAfterWrite}
     * 설정을 통해 확인합니다.</p>
     */
    protected final long refreshTime; // LoadingCache 사용시 경신할 시간 cacheTime 보다는 작게;

    /** 비동기 작업용 Executor. null이면 Caffeine 기본 실행기를 사용한다. */
    protected final ExecutorService cacheExecutor;

    /**
     * 기본 캐시 만료 시간({@code DEFAULT_CACHE_TIME_SECONDS})과 요청값 {@code -1L},
     * 기본 최대 크기로 캐시를 생성합니다.
     *
     * <p>실제 유효 갱신 주기는 {@code cacheTime} 기준 폴백 계산(예: 기본 60초 만료 시
     * {@code refreshTime = -1L} 요청으로 55초 산출) 및 Caffeine 정책에서 확인합니다.</p>
     *
     * @param loader 키 조회 시 값을 적재하는 함수
     * @param cacheExecutor 비동기 로딩/갱신용 실행기({@code null} 가능)
     */
    public AbstractCaffeineLoadingCache(Function<String, T> loader, ExecutorService cacheExecutor) {
        this(DEFAULT_CACHE_TIME_SECONDS, -1L, DEFAULT_MAX_SIZE, loader, cacheExecutor);
    }

    /**
     * 명시된 만료 시간, refresh 요청값, 최대 크기, 로더, 실행기로 캐시를 생성합니다.
     *
     * @param cacheTime 캐시 만료 시간(초)
     * @param refreshTime 요청한 refresh 주기(초). 실제 적용값은 {@link #resolveRefreshTime(long, long)} 및
     *                    Caffeine 정책으로 결정됨
     * @param maxSize 최대 캐시 엔트리 수
     * @param loader 키 조회 시 값을 적재하는 함수({@code null} 불가)
     * @param cacheExecutor 비동기 작업용 실행기({@code null} 가능)
     */
    public AbstractCaffeineLoadingCache(
            long cacheTime, long refreshTime, int maxSize, Function<String, T> loader, ExecutorService cacheExecutor) {
        super(cacheTime, maxSize, loader);

        this.refreshTime = refreshTime;
        this.cacheExecutor = cacheExecutor;

        this.cache = buildCache();
    }

    /**
     * 외부에서 생성된 {@link LoadingCache}를 주입받는 생성자입니다.
     *
     * <p>이 경로에서는 {@link #buildCache()}를 호출하지 않고 {@code refreshTime} 필드에
     * {@code -1L}을 기록하므로, 실제 유효 갱신 정책은 주입된 {@code loadingCache} 인스턴스
     * 정책을 그대로 따릅니다.</p>
     *
     * @param loadingCache 외부 주입 {@link LoadingCache} 인스턴스
     */
    public AbstractCaffeineLoadingCache(LoadingCache<String, T> loadingCache) {
        super(loadingCache);

        this.refreshTime = -1L;
        this.cache = loadingCache;

        this.cacheExecutor = null;
    }

    @Override
    protected Cache<String, T> getCache() {
        return cache;
    }

    /**
     * 요청된 {@code refreshTime}과 {@code cacheTime}을 기준으로 갱신 주기(초)를 해석합니다.
     *
     * <ul>
     *   <li>{@code cacheTime <= 1L}: {@code -1L} 반환(갱신 정책 미설정)</li>
     *   <li>{@code refreshTime < 1L || refreshTime >= cacheTime}: {@code Math.max(1L, cacheTime - 5L)} 반환</li>
     *   <li>그 외: 명시된 {@code refreshTime} 반환</li>
     * </ul>
     *
     * @param cacheTime 캐시 만료 시간(초)
     * @param refreshTime 요청된 refresh 주기(초)
     * @return 해석된 갱신 주기(초) 또는 비활성 신호 {@code -1L}
     */
    private static long resolveRefreshTime(long cacheTime, long refreshTime) {
        if (cacheTime <= 1L) {
            return -1L;
        }
        if (refreshTime < 1L || refreshTime >= cacheTime) {
            return Math.max(1L, cacheTime - 5L);
        }
        return refreshTime;
    }

    /**
     * 요청값과 만료 설정을 바탕으로 Caffeine {@link LoadingCache}와 유효 갱신 정책을 구성합니다.
     *
     * <p>{@link #resolveRefreshTime(long, long)} 결과가 {@code 0L}보다 크면
     * {@code refreshAfterWrite(Duration.ofSeconds(rTime))}를 적용합니다. 실제 유효 정책은
     * 빌더/캐시 인스턴스에 반영된 설정으로 확인합니다.</p>
     *
     * @return 생성된 {@link LoadingCache}
     */
    private LoadingCache<String, T> buildCache() {

        Objects.requireNonNull(loader, "loader must not be null");

        Caffeine<Object, Object> builder = Caffeine.newBuilder()
                .scheduler(Scheduler.systemScheduler())
                .maximumSize(maxSize)
                .expireAfterWrite(cacheTime, TimeUnit.SECONDS)
                .recordStats();

        if (cacheExecutor != null) {
            builder.executor(cacheExecutor);
        }

        // 만료 시간이 짧아 갱신이 비활성화된 경우에는 갱신 정책을 설정하지 않는다.
        long rTime = resolveRefreshTime(cacheTime, refreshTime);
        if (rTime > 0L) {
            builder.refreshAfterWrite(Duration.ofSeconds(rTime));
        }

        // 부모의 cache 필드에 LoadingCache를 주입하여 다형성 유지
        return builder.<String, T>build(loader::apply);
    }

    @Override
    public Optional<T> get(String key) {
        if (key == null) {
            return Optional.empty();
        }
        // LoadingCache가 알아서 락을 잡고 Stamped 방어 및 로딩을 수행합니다.
        // (캐시 타입이 Cache<String, T>로 선언되어 있다면 LoadingCache로 형변환하거나 필드 타입을 LoadingCache로 명시)
        return Optional.ofNullable((cache).get(key));
    }
}
