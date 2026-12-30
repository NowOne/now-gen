package com.nowone.cm.data.jpa.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 *
 * 계층 구조 상속 받는 추상 클래스
 *
 * @author nowone
 * @since 2025. 11. 30.
 * @version
 * @see
 *
 * [ Modification Information ]
 *
 */
@Getter
@Setter
@MappedSuperclass
public abstract class AbstractTreeEntity extends AbstractEntity {

    private static final long serialVersionUID = 1L;

    @Id
    @Size(min = 1, max = 50)
    @Column(name = "oid", length = 50, nullable = false)
    private String oid;

    @Size(min = 0, max = 50)
    @Column(name = "parent_oid", length = 50, nullable = true)
    private String parentOid;

    @Size(min = 0, max = 500)
    @Column(name = "full_path", length = 500, nullable = true)
    private String fullPath;

    @Column(name = "sort_order")
    private Long sortOrder;

    @Column(name = "node_depth")
    private Integer nodeDepth;

    /**
     * JPA Proxy 대응을 위해 반드시 Getter 활용
     *
     * <p>동등성 판정 기준은 다음 세 가지다.</p>
     * <ol>
     *   <li><strong>동일한 구체 엔티티 타입</strong>이어야 한다. {@code oid}는 테이블별로만 유일하므로,
     *       서로 다른 테이블을 쓰는 형제 타입(예: CMS 보드와 분류)은 값이 같아도 동등하지 않다.</li>
     *   <li>프록시는 엔티티 클래스의 직접 서브클래스이므로 타입 판별은 프록시와 실제 엔티티를 동일하게 취급한다.</li>
     *   <li>식별자는 <strong>getter</strong>로만 읽는다. 필드 직접 접근은 프록시에서 {@code null}을 반환해
     *       동등 판정이 실패한다.</li>
     * </ol>
     */
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof AbstractTreeEntity)) return false;

        AbstractTreeEntity that = (AbstractTreeEntity) o;

        if (EntityIdentity.resolveEntityType(AbstractTreeEntity.class, this)
                != EntityIdentity.resolveEntityType(AbstractTreeEntity.class, that)) {
            return false;
        }

        String thisOid = getOid();
        String thatOid = that.getOid();

        return thisOid != null && thatOid != null && thisOid.equals(thatOid);
    }

    /**
     * 엔티티가 영속화되기 전/후 Hash 컬렉션(Set, Map)에서의 안정성을 위해 고정 상수 사용
     *
     * <p>{@code oid}는 영속화 시점에 정해지므로 식별자에서 해시를 만들면 ID 할당 전후에 해시가 바뀌어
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
