package com.nowone.share.persistence.jpa.repository;

import com.nowone.cm.data.jpa.repository.SearchableJpaRepository;
import com.nowone.cm.util.DateUtil;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.NoRepositoryBean;
import org.springframework.data.repository.query.Param;

/** 두 캐시의 조회와 일괄 정리 계약. 소비 잠금과 개별 삭제의 트랜잭션 설정은 각 저장소에 둔다. */
@NoRepositoryBean
public interface ShareCacheRows<E> extends SearchableJpaRepository<E, byte[]> {
    /**
     * (key_hash, cache_key)로 엔티티를 가져온다. cache_key가 전역 유일하므로 결과는 최대 1건이다.
     * @param keyHash 캐시 키 해시
     * @param cacheKey 캐시 키 바이트
     * @return 캐시 엔티티
     */
    @Query("SELECT e FROM #{#entityName} e WHERE e.keyHash = :keyHash AND e.cacheKey = :cacheKey")
    Optional<E> findByKey(@Param("keyHash") Long keyHash, @Param("cacheKey") byte[] cacheKey);

    // 유효한 캐시 조회 (만료되지 않았거나 만료시간이 없는 경우)
    @Query("SELECT e FROM #{#entityName} e WHERE e.keyHash = :keyHash AND e.cacheKey = :cacheKey "
            + "AND (e.expiresAt IS NULL OR e.expiresAt > :now)")
    Optional<E> findActive(@Param("keyHash") Long keyHash, @Param("cacheKey") byte[] cacheKey, @Param("now") Long now);

    //  만료된 데이터만 일괄 삭제
    @Modifying
    @Query("DELETE FROM #{#entityName} e WHERE e.expiresAt IS NOT NULL AND e.expiresAt < :now")
    int deleteExpired(@Param("now") Long now);

    /** 기준 시각 전에 만료된 삭제 후보를 요청한 한도까지 조회한다. 순서는 보장하지 않는다. */
    @Query("SELECT e.cacheId FROM #{#entityName} e WHERE e.expiresAt IS NOT NULL AND e.expiresAt < :now")
    List<byte[]> findExpiredIds(@Param("now") Long now, Pageable pageable);

    /** 후보 조회 후 갱신된 행을 보호하기 위해 같은 기준 시각으로 만료를 다시 확인하고 실제 삭제 건수를 반환한다. */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("DELETE FROM #{#entityName} e WHERE e.cacheId IN :cacheIds "
            + "AND e.expiresAt IS NOT NULL AND e.expiresAt < :cutoff")
    int deleteExpiredByCacheIdIn(@Param("cacheIds") List<byte[]> cacheIds, @Param("cutoff") Long cutoff);

    // FIFO 대상 cacheId를 오래된 순으로 N개 조회
    @Query("select e.cacheId from #{#entityName} e order by e.insertTime asc")
    List<byte[]> findOldestCacheIds(Pageable pageable);

    /** 용량 정리 시에는 만료 여부와 관계없이 지정한 ID를 삭제한다. */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("delete from #{#entityName} e  where e.cacheId in :cacheIds")
    int deleteByCacheIdIn(@Param("cacheIds") List<byte[]> cacheIds);

    default int deleteExpiredBatch(int limit) {
        if (limit <= 0) return 0;
        long cutoff = DateUtil.currentTime();
        List<byte[]> ids = findExpiredIds(cutoff, PageRequest.of(0, limit));
        return ids.isEmpty() ? 0 : deleteExpiredByCacheIdIn(ids, cutoff);
    }

    default int deleteOldestBatch(int limit) {
        if (limit <= 0) return 0;
        List<byte[]> ids = findOldestCacheIds(PageRequest.of(0, limit));
        return ids.isEmpty() ? 0 : deleteByCacheIdIn(ids);
    }
}
