package com.nowone.cm.data.jpa.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;
import java.io.Serializable;
import java.util.Arrays;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Getter
@Setter
@NoArgsConstructor
@MappedSuperclass
public abstract class AbstractSolidCacheEntity implements Serializable {
    private static final long serialVersionUID = 1L;

    @Id
    @JdbcTypeCode(SqlTypes.BINARY)
    @Column(name = "cache_id", nullable = false, length = 16)
    protected byte[] cacheId; // UUIDv7 bytes(16)

    @Column(name = "key_hash", nullable = false)
    private Long keyHash;

    @Column(name = "cache_key", length = 512, nullable = false)
    protected byte[] cacheKey;

    @Column(name = "cache_group", length = 50, nullable = false)
    protected String cacheGroup;

    // 캐시 값은 JDBC LOB 식별자가 아닌 바이트 배열로 읽고 쓴다.
    @JdbcTypeCode(SqlTypes.LONG32VARBINARY)
    @Column(name = "cache_value", nullable = false, length = Integer.MAX_VALUE)
    protected byte[] cacheValue;

    @Column(name = "byte_size", nullable = false)
    protected Long byteSize;

    @Column(name = "insert_time", nullable = false)
    protected Long insertTime;

    @Column(name = "expires_at")
    protected Long expiresAt;

    protected AbstractSolidCacheEntity(
            byte[] id, Long keyHash, byte[] key, byte[] value, Long ttlMillis, String group) {
        long now = System.currentTimeMillis();
        this.cacheId = id;
        this.cacheKey = key;
        this.keyHash = keyHash;
        this.cacheGroup = group;
        this.cacheValue = value;
        this.byteSize = (value == null) ? 0L : (long) value.length;
        this.insertTime = now;
        // TTL이 있으면 현재시간 + TTL, 없으면 0 or null (영구저장)
        this.expiresAt = (ttlMillis != null && ttlMillis > 0) ? now + ttlMillis : null;
    }

    /**
     * JPA Proxy 대응을 위해 반드시 Getter 활용
     *
     * <p>동등성 판정 기준은 다음 세 가지다.</p>
     * <ol>
     *   <li><strong>동일한 구체 엔티티 타입</strong>이어야 한다. {@code cache_id}는 테이블별 PK이므로,
     *       서로 다른 캐시 테이블(예: Solid Cache와 DB Cache)은 값이 같아도 동등하지 않다.</li>
     *   <li>프록시는 엔티티 클래스의 직접 서브클래스이므로 타입 판별은 프록시와 실제 엔티티를 동일하게 취급한다.</li>
     *   <li>식별자는 <strong>getter</strong>로만 읽는다. 필드 직접 접근은 프록시에서 {@code null}을 반환해
     *       동등 판정이 실패한다.</li>
     * </ol>
     */
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof AbstractSolidCacheEntity)) return false;

        AbstractSolidCacheEntity that = (AbstractSolidCacheEntity) o;

        if (EntityIdentity.resolveEntityType(AbstractSolidCacheEntity.class, this)
                != EntityIdentity.resolveEntityType(AbstractSolidCacheEntity.class, that)) {
            return false;
        }

        byte[] thisId = getCacheId();
        byte[] thatId = that.getCacheId();

        return thisId != null && thatId != null && Arrays.equals(thisId, thatId);
    }

    /**
     * 엔티티가 영속화되기 전/후 Hash 컬렉션(Set, Map)에서의 안정성을 위해 고정 상수 사용
     *
     * <p>{@code cache_id}는 할당 시점에 정해지므로 식별자에서 해시를 만들면 ID 할당 전후에 해시가 바뀌어
     * 해시 집합 조회가 유실된다. 따라서 ID와 무관한 고정 상수를 반환한다.</p>
     *
     * <p><strong>트레이드오프:</strong> 동일 타입 엔티티 다수가 한 해시 집합에 모이면 조회가 선형 시간으로
     * 나빠진다. 현재 프로덕션에서 이 엔티티를 해시 키로 쓰지 않으므로 실측 영향은 없다.</p>
     */
    @Override
    public int hashCode() {
        return 31;
    }
}
