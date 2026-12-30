package com.nowone.cm.event.abst;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import lombok.Getter;
import lombok.Singular;
import lombok.experimental.SuperBuilder;

/**
 * 도메인 이벤트의 공통 속성과 규약을 정의하는 추상 베이스 클래스.
 *
 * <p>모든 도메인 이벤트는 다음 네 가지 정보를 포함한다:
 * <ul>
 *   <li>{@link #eventType} - 업무적으로 의미 있는 이벤트 분류 (예: "ADD", "EDIT", "REMOVE")</li>
 *   <li>{@link #dto} - 변경 후(또는 신규) 데이터</li>
 *   <li>{@link #beforeDTO} - 변경 전 데이터 (Added 이벤트인 경우 {@code null})</li>
 *   <li>{@link #params} - 부가 메타데이터 (예: 요청자 ID, 트랜잭션 ID)</li>
 * </ul>
 * <p>하위 클래스는 {@link #getTargetType()} 와 {@link #getTargetOid()} 를 통해
 * 이벤트가 가리키는 도메인 객체의 식별 정보를 제공해야 한다.
 * 대상 미확정 이벤트는 생성 단계에서 거부되지 않는다. 이력 저장 등 소비 경계에서
 * {@link #hasValidTarget()} 로 검증한다.</p>
 *
 * <h2>객체 생성 진입점 (Entry Points)</h2>
 * <p>
 * 이 클래스는 의도적으로 <b>두 가지 객체 생성 진입점</b>을 제공한다.
 * 둘은 컴파일·런타임에서 공존하며, 각각 다른 사용 시나리오에 최적화되어 있다.
 * </p>
 *
 * <h3>1. {@link lombok.experimental.SuperBuilder} — 정식 진입점 (Recommended)</h3>
 * <pre>{@code
 * MyEvent event = MyEvent.builder()
 *     .eventType("ADD")
 *     .dto(memberDto)
 *     .beforeDTO(null)
 *     .param("actorId", "user01")        // @Singular 가 params 의 단일 항목 추가 메서드를 생성
 *     .param("txId", txId)
 *     .build();
 * }</pre>
 * <ul>
 *   <li>{@code @SuperBuilder(toBuilder = true)} 에 의해 빌더 클래스와 {@code toBuilder()} 메서드가 자동 생성된다.</li>
 *   <li>{@link #params} 에 {@code param(k, v)} 로 항목을 추가한다. 빌더는 {@code @Singular} 가 만든 수정 불가 맵을 저장한다.</li>
 *   <li>{@code toBuilder()} 로 기존 인스턴스를 기반으로 한 수정 사본을 만들 수 있다.</li>
 * </ul>
 *
 * <h3>2. 수동 public 생성자 — 편의/레거시 호환 진입점</h3>
 * <pre>{@code
 * MyEvent event = new MyEvent("ADD", memberDto);                  // 변경 후만
 * MyEvent event = new MyEvent("EDIT", afterDto, beforeDto);       // 변경 전/후
 * MyEvent event = new MyEvent("REMOVE", removedDto, null, params); // 전체
 * }</pre>
 * <ul>
 *   <li>짧은 호출이 가능해 빠른 프로토타이핑·단위 테스트·레거시 호출처 유지에 적합하다.</li>
 *   <li>{@code params} 가 {@code null} 이면 그대로 저장하고, 그 외에는 얕은 복사본을 수정 불가 맵으로 감싸 저장한다.</li>
 *   <li>호출 시점의 의도를 전달하기 어렵고, 인자 순서 변경에 취약하다.</li>
 * </ul>
 *
 * <h3>두 진입점의 동작 차이</h3>
 * <table>
 *   <caption>진입점별 {@code params} 초기화 정책</caption>
 *   <tr><th scope="col">진입점</th><th scope="col">{@code params} 저장값</th></tr>
 *   <tr><td>빌더 (build)</td><td>{@code @Singular} 가 만든 수정 불가 맵. 항목 미지정 시 빈 맵.</td></tr>
 *   <tr><td>수동 생성자</td><td>수정 불가 복사본. 인자 미지정 또는 {@code null} 지정 시 {@code null}.</td></tr>
 * </table>
 * <p>
 * 따라서 {@link com.nowone.cm.event.EventListener} 와 {@link com.nowone.cm.event.EventHistoryService}
 * 구현체는 {@code params} 가 {@code null} 일 수 있음을 고려해야 한다.
 * </p>
 *
 * <h3>스냅샷 범위</h3>
 * <p>두 진입점 모두 {@code params} 가 {@code null} 이 아니면 맵의 항목을 방어적으로 얕게
 * 복사해 수정 불가 맵으로 저장한다. 발행 후 원본 맵에 항목을 추가하거나 제거해도 이벤트의
 * 맵은 바뀌지 않지만, 값 객체의 참조는 그대로 유지된다.</p>
 * <p>{@code dto} 와 {@code beforeDTO} 는 받은 참조를 그대로 보존하며 스냅샷을 보장하지 않는다.
 * 발행자는 불변 DTO를 전달하거나, 소비자가 처리 경계에서 스냅샷을 취해야 한다.
 * 이벤트는 범용 깊은 복사를 수행하지 않는다.</p>
 *
 * <h3>권장 사용 패턴</h3>
 * <ul>
 *   <li><b>신규 코드</b>: 빌더 사용 (가독성 및 빈 메타데이터 처리에 유리)</li>
 *   <li><b>테스트/단순 호출</b>: 수동 생성자 사용 (보일러플레이트 최소화)</li>
 *   <li><b>레거시 호환</b>: 기존 수동 생성자 호출은 그대로 유지</li>
 * </ul>
 *
 * @param <D> 이벤트가 담는 데이터 타입 (보통 DTO)
 * @author bds-cm
 * @since 1.0.0
 */
@Getter
@SuperBuilder(toBuilder = true)
public abstract class AbstractEvent<D> {

    /**
     * 이벤트의 업무 분류 코드.
     * <p>
     * 예: "ADD", "EDIT", "REMOVE". 리스너가 {@code eventType} 을 기준으로
     * 적절한 핸들러로 라우팅할 수 있다.
     * </p>
     */
    protected final String eventType;

    private final String traceId = UUID.randomUUID().toString();

    /** 기존 발행자의 추적 키를 유지하며 미지정 시 이벤트마다 같은 식별자를 재사용한다. */
    public String getTraceId() {
        Object supplied = params == null ? null : params.get("traceId");
        return supplied instanceof String id && !id.isBlank() ? id : traceId;
    }

    /**
     * 변경 후(또는 신규) 도메인 데이터.
     */
    protected final D dto;

    /**
     * 변경 전 도메인 데이터. 신규 생성 이벤트에서는 {@code null}.
     */
    protected final D beforeDTO;

    /**
     * 수정 불가 부가 메타데이터. 수동 생성 경로에서는 {@code null} 일 수 있다.
     */
    @Singular
    protected final Map<String, Object> params;

    /**
     * 수동 생성자 (편의/레거시 진입점): 이벤트 타입만 지정한다.
     * <p>
     * 신규 코드는 가능하면 {@link lombok.experimental.SuperBuilder} 를 통한
     * 빌더 진입점 사용을 권장한다. 이 생성자는 빠른 단위 테스트 작성이나
     * 레거시 호출처 호환을 위해 유지된다.
     * </p>
     *
     * @param eventType 이벤트 분류 코드
     */
    public AbstractEvent(String eventType) {
        this(eventType, null);
    }

    /**
     * 수동 생성자 (편의/레거시 진입점): 이벤트 타입과 신규 데이터를 지정한다.
     * <p>
     * 신규 코드는 가능하면 {@link lombok.experimental.SuperBuilder} 를 통한
     * 빌더 진입점 사용을 권장한다. 이 생성자는 빠른 단위 테스트 작성이나
     * 레거시 호출처 호환을 위해 유지된다.
     * </p>
     *
     * @param eventType 이벤트 분류 코드
     * @param dto       변경 후(또는 신규) 데이터
     */
    public AbstractEvent(String eventType, D dto) {
        this(eventType, dto, null);
    }

    /**
     * 수동 생성자 (편의/레거시 진입점): 변경 전/후 데이터를 모두 지정한다.
     * <p>
     * 신규 코드는 가능하면 {@link lombok.experimental.SuperBuilder} 를 통한
     * 빌더 진입점 사용을 권장한다. 이 생성자는 빠른 단위 테스트 작성이나
     * 레거시 호출처 호환을 위해 유지된다.
     * </p>
     *
     * @param eventType 이벤트 분류 코드
     * @param dto       변경 후(또는 신규) 데이터
     * @param beforeDTO 변경 전 데이터 (신규 이벤트인 경우 {@code null})
     */
    public AbstractEvent(String eventType, D dto, D beforeDTO) {
        this(eventType, dto, beforeDTO, null);
    }

    /**
     * 수동 생성자 (편의/레거시 진입점): 모든 필드를 지정한다.
     * <p>
     * 신규 코드는 가능하면 {@link lombok.experimental.SuperBuilder} 를 통한
     * 빌더 진입점 사용을 권장한다. 이 생성자는 빠른 단위 테스트 작성이나
     * 레거시 호출처 호환을 위해 유지된다.
     * </p>
     * <p>
     * {@code params} 가 {@code null} 이면 그대로 저장한다. 그 외에는 항목을
     * 얕게 복사한 수정 불가 맵을 저장한다.
     * </p>
     *
     * @param eventType 이벤트 분류 코드
     * @param dto       변경 후(또는 신규) 데이터
     * @param beforeDTO 변경 전 데이터 (신규 이벤트인 경우 {@code null})
     * @param params    부가 메타데이터 (없으면 {@code null})
     */
    public AbstractEvent(String eventType, D dto, D beforeDTO, Map<String, Object> params) {
        this.eventType = eventType;
        this.beforeDTO = beforeDTO;
        this.dto = dto;
        this.params = params == null ? null : Collections.unmodifiableMap(new LinkedHashMap<>(params));
    }

    /**
     * 이벤트가 가리키는 도메인 타겟의 타입.
     * <p>
     * 일반적으로 대상 엔티티의 단순 클래스명(예: "Member", "Order")을 반환한다.
     * 리스너/이력 조회 시 이벤트를 분류하는 키로 사용된다.
     * </p>
     *
     * @return 대상이 확정된 경우 비어 있지 않은 타입명
     */
    public abstract String getTargetType();

    public enum AuditCategory {
        BUSINESS,
        INTEGRATION
    }

    /** 외부 연계 이벤트만 재정의한다. 일반 업무 이벤트의 기본 분류는 유지한다. */
    public AuditCategory auditCategory() {
        return AuditCategory.BUSINESS;
    }

    /**
     * 이벤트가 가리키는 도메인 타겟의 식별자(OID).
     * <p>
     * 대상 엔티티의 PK/UUID 등 고유 식별값을 문자열로 반환한다.
     * </p>
     *
     * @return 대상이 확정된 경우 비어 있지 않은 식별자
     */
    public abstract String getTargetOid();

    /**
     * 이력 저장 등 소비 경계에서 이벤트의 필수 대상 정보가 모두 채워졌는지 검사한다.
     * 생성 단계에서는 대상 미확정 이벤트도 허용한다.
     *
     * @return 이벤트 유형, 대상 유형, 대상 식별자가 모두 {@code null} 이 아니고
     *         {@link String#isBlank()} 가 모두 {@code false} 이면 {@code true}
     */
    public boolean hasValidTarget() {
        return hasText(eventType) && hasText(getTargetType()) && hasText(getTargetOid());
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
