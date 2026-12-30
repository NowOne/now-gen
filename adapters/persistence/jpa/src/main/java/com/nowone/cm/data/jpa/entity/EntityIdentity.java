package com.nowone.cm.data.jpa.entity;

/**
 * 공통 JPA 상위 엔티티의 동일성(equals) 판별을 지원하는 <strong>패키지 전용</strong> 헬퍼다.
 *
 * <p>엔티티 타입 경계는 "기준 베이스 클래스의 직접 서브클래스"로 판별한다. JPA 지연 로딩 프록시는
 * 엔티티 클래스의 동적 서브클래스이므로, 이 규칙은 프록시와 실제 엔티티를 같은 타입으로 취급한다.
 * 클래스 계층 메타데이터만 읽기 때문에 <strong>프록시를 초기화하지 않으며</strong>, Hibernate API에
 * 의존하지 않는다.</p>
 *
 * <p>이 클래스는 {@link AbstractTreeEntity}, {@link AbstractSolidCacheEntity}의 내부 구현 세부사항이며
 * 공개 API가 아니다.</p>
 */
final class EntityIdentity {

    /**
     * 인스턴스를 만들지 않는다.
     */
    private EntityIdentity() {}

    /**
     * 후보 객체의 구체 엔티티 타입을 판별한다.
     *
     * <p>후보 클래스의 계층을 거슬러 올라가 <strong>직접 상위가 기준 베이스 클래스인 첫 클래스</strong>를 반환한다.</p>
     * <ul>
     *   <li>엔티티 {@code E}({@code E}의 직접 상위가 기준 베이스 클래스) → {@code E}</li>
     *   <li>프록시 {@code P}({@code P}의 직접 상위가 {@code E}) → {@code E}</li>
     * </ul>
     *
     * @param baseType 기준 베이스 클래스(직접 서브클래스가 구체 엔티티 타입)
     * @param candidate 판별 대상 객체
     * @return 구체 엔티티 타입, 판별할 수 없으면 {@code null}
     */
    static Class<?> resolveEntityType(Class<?> baseType, Object candidate) {
        if (baseType == null || candidate == null) {
            return null;
        }

        Class<?> current = candidate.getClass();
        while (current != null && current.getSuperclass() != baseType) {
            current = current.getSuperclass();
        }
        return current;
    }
}
