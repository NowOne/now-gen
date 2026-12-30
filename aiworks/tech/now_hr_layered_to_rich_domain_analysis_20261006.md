# now-hr Layered → Rich Domain 리팩토링 분석

| 항목 | 값 |
| --- | --- |
| 분석 대상 | `now-hr` 도메인 (5개 어그리게이트: HrUser / HrGroup / HrGroupUser / HrUserMeta / HrGroupMeta) |
| 현재 구조 | **엄격한 레이어드 + Anemic 도메인 모델** (DTO=record-like 데이터, Entity=JPA `@Getter/@Setter`, Service=두뇌) |
| 비교 대상 | **Rich Domain Model** (도메인 어그리게이트가 데이터 + 행위 + 불변식을 소유, 서비스는 얇은 오케스트레이터) |
| 관련 문서 | `now-hr/GLOSSARY.md` (Ubiquitous Language), `docs/reference/now-hr/membership.md` (확정 도메인 규칙 11섹션), `docs/manual/architecture.md` (현재 아키텍처 가이드) |

---

## 0. 결론 요약 (TL;DR)

| 항목 | 권고 |
| --- | --- |
| 전체 도메인 일괄 전환 | ❌ 비권장 (비용 대비 효과 낮음) |
| **점진적 부분 적용** | ✅ 권장 |
| 우선 적용 대상 | **HrGroupUser** → **HrUser** (불변식 밀도 高, 변경 빈도 中~高) |
| 후속 적용 후보 | HrGroup (트리 불변식) |
| 현행 유지 | HrUserMeta, HrGroupMeta (단순 key-value, 규칙 약함) |
| 핵심 전제 | `now-hr-domain-rules.md` 11섹션이 이미 존재하므로, "규칙이 무엇인가"는 합의됨. 남은 이슈는 "어디에 둘 것인가"뿐. |

**한 줄 결론**: `now-hr`의 도메인 규칙은 **이미 충분히 복잡하고 확정되어 있다**. 이 규칙을 **서비스 헬퍼의 산재 형태**로 둘 것인지, **어그리게이트로 응집시킬 것인지**가 이 리팩토링의 본질이며, 점진적 도입이 정답이다.

---

## 1. 현 상태 진단 (As-Is)

### 1.1 모듈 구조 (Layered + Interface-First)

`now-hr`는 14개 모듈로 분해된 엄격한 레이어드 아키텍처를 채택한다.

```
cmm ─ service ─ service-default ─ graphql-service / inter
              │
              └─ persistence (SPI) ─┬─ persistence-jpa
                                    └─ persistence-rest  ◀ 원격 어댑터
                                                       (persistence-rest-controller가 노출부)
```

핵심 원칙 (`docs/manual/architecture.md` §"Implementation Rules for AI"):

1. **Interface-First**: 모든 서비스·리포지토리는 인터페이스 우선.
2. **Strict Layering**: `Service`는 `JpaRepository`에 직접 의존 금지, `persistence` 인터페이스만 사용.
3. **cmm 순수성**: `cmm` 모듈은 외부 의존성 최소화, 순수 Java DTO/상수만.

이 원칙은 **기술 교체(JPA ↔ REST) 유연성**을 우선시한 좋은 설계이지만, 부작용으로 **도메인 행위가 들어갈 자리가 없다**.

### 1.2 Anemic 도메인의 증거

#### 1) DTO는 데이터만, 행위는 없음

`HrUser.DTO` (`now-hr/now-hr-cmm/src/main/java/com/nowone/hr/cmm/dto/HrUser.java`):

```java
public static class DTO extends CmmDTO.DTO {
    // ~30개 필드만 보유 (userId, userStatus, deptOid, ...)
    public boolean isUse() { return CmConst.ItemStatus.ENABLED.equals(itemStatus); }
    public boolean isEmailVerified() { return isYn(emailVfYn); }
    public boolean isPhoneVerified() { return isYn(phoneVfYn); }
    public boolean isSync() { return isYn(syncYn); }
}
```

→ "is…" 메서드 4개는 **단순 플래그 해석**일 뿐, **불변식 검증**(예: "ACTIVE + EMPLOYEE는 대표 부서 필수")은 어디에도 없다.

#### 2) JPA Entity는 `@Getter/@Setter` 직렬화 컨테이너

`HrUserEntity` (203줄): 검증·정책 메서드 0개. 순수 영속 컨테이너.

```java
@Getter @Setter
@EqualsAndHashCode(of = {"oid"}, callSuper = false)
@Entity @Table(name = "now_hr_user")
@DynamicUpdate
public class HrUserEntity extends AbstractEntity { /* 필드만 30개 */ }
```

#### 3) 모든 도메인 규칙이 `service-default`의 `protected` 헬퍼로 산재

`DefaultHrUserService` (235줄) 핵심 헬퍼:

| 헬퍼 메서드 | 구현된 도메인 규칙 | 출처 (`now-hr-domain-rules.md`) |
| --- | --- | --- |
| `validateAdmissionConfirmationRequired` | `EMPLOYEE` + `INIT → ACTIVE` 직접 전환 금지, 별도 승인 이벤트 필요 | §5.1 |
| `validateRehireCreatesNewHrUser` | `OUT → 다른 status` 전환 금지, 새 HrUser 생성해야 함 | §4.2, TBD(§11) |
| `addSystemDeptRelation` | `SYSTEM` division은 `orgYn = "N"`으로 시스템 부서 자동 가입 | §6 |
| `isSystemUser` / `systemDeptOid` | SYSTEM division 판정, 시스템 부서 OID 폴백 | §6 |

`DefaultHrGroupUserService` (385줄) 핵심 헬퍼:

| 헬퍼 메서드 | 구현된 도메인 규칙 | 출처 |
| --- | --- | --- |
| `isCurrentRepresentativeDept` / `hasRepresentativeDept` / `currentRepresentativeDept` | `orgYn = "Y"` 활성 관계가 대표 부서 진실 공급원 | §3.1 |
| `normalizeAddPeriod` / `normalizeEditPeriod` | `orgYn = "Y"`는 기간 무의미(`[START, END)`), `orgYn = "N"`은 `[start, end)` | §8.1 |
| `validateNoPeriodOverlap` / `overlaps` / `effectiveEndTime` | 같은 user × group × `orgYn = "N"` 활성 관계 overlap 금지 | §8.2 |
| `invalidateRelation` / `terminateRelation` / `cleanupForOut` | `OUT` 시 시작된 관계는 `end_time` 종료, 미래 예약은 `useYn = "N"` 무효화 | §8.3 |
| `publishRepresentativeDeptChangeEvent` / `publishFutureReservedRelationInvalidatedEvent` | 대표 부서 변경·미래 예약 무효화 이벤트 발행 | §3.2, §8.3 |

→ **GLOSSARY.md의 Ubiquitous Language가 정의하는 모든 어휘(Representative Department, Additional Group Relation, Planned Dept, vgPurpose, INIT transition 등)가 코드 어휘로 존재하지 않는다.** 서비스 헬퍼의 영문 약어(`validateNoPeriodOverlap`)만으로 규칙을 읽어내야 한다.

### 1.3 서비스의 God-Class 향기

| 클래스 | 줄 수 | `protected` 헬퍼 수 | 책임 폭 |
| --- | --- | --- | --- |
| `DefaultHrUserService` | 235 | 6+ | userStatus 전환 + division 정책 + 이벤트 + ID 생성 + 검증 |
| `DefaultHrGroupUserService` | 385 | 17+ | representative dept + period normalize + overlap + lifecycle + 이벤트 |
| `DefaultHrGroupService` | 185 | 7+ | 트리 조작 + type 불변식 + path 갱신 + lock |

→ 책임이 응집되지 않고, **테스트 단위는 서비스 단위**(즉, Spring Context + DB)로 강제된다.

---

## 2. Rich Domain Model로의 전환 (To-Be)

### 2.1 책임 이동 표

| 책임 | 현재 위치 | Rich Domain 후 |
| --- | --- | --- |
| 데이터 보관 | DTO(cmm) + Entity(jpa) | **Aggregate Root** (도메인 모듈) |
| 필드 단위 predicate (isUse, isYn) | DTO | Aggregate Root에 유지 (단순 해석은 도메인) |
| 불변식 검증 (overlap, division×status) | Service 헬퍼 | **Aggregate Root 메서드** (`validate…()`) |
| 상태 전이 (admit, rehire, out, terminate) | Service + EventPublisher | **Aggregate Root** (내부에서 이벤트 등록) |
| 도메인 이벤트 발생 | Service에서 `eventPublisher.publish(...)` | **Aggregate가 `registerEvent()`**, Service는 flush only |
| 트랜잭션 경계 | Service `@Transactional` | **유지** (트랜잭션은 여전히 오케스트레이션 관심사) |
| 영속화 (JPA / REST) | JPA Adapter / REST Adapter | **유지** (기술 교체 유연성 보존) |

### 2.2 어그리게이트 경계 제안

| 어그리게이트 | 루트 | 포함 엔티티 | 핵심 불변식 |
| --- | --- | --- | --- |
| `HrUser` | HrUser | (외부 참조) HrGroupUser, HrUserMeta | division × status 정책, 재입사 시 새 user, ACTIVE EMPLOYEE는 대표 부서 필수 |
| `HrGroup` | HrGroup | (외부 참조) HrGroupUser, HrGroupMeta | groupType 불변, DEPT는 parent 의미, VG는 parent 무시, fullPath 비동기 일관 |
| `HrGroupUser` | HrGroupUser | (단일 row, period는 값 객체) | representative 단일성, period `[start,end)` 반열림, `orgYn=N` overlap 금지, terminate vs invalidate |
| `HrUserMeta` | (별도 루트 불필요) | – | key-value 단순, 핵심 metaKey는 validation registry |
| `HrGroupMeta` | (별도 루트 불필요) | – | 동일 |

---

## 3. 필요성 분석 (왜 해야 하는가)

### 3.1 도메인 규칙의 서비스 누출 (가장 큰 이슈)

`now-hr-domain-rules.md` 11개 섹션 중 **§3, §4, §5, §6, §8** (5섹션, 핵심 트랜잭션 규칙) 이 모두 서비스 헬퍼로 흩어져 있다. 그 결과:

1. **규칙 발견 비용 ↑**: 신규 합류자가 "INIT→ACTIVE 거부는 어디서?"를 찾으려면 5개 서비스를 grep 해야 한다.
2. **규칙 누락 위험 ↑**: 새 호출 채널(예: gRPC, WebFlux) 추가 시 같은 헬퍼를 다시 구현해야 한다. 채널이 4개(MVC, GraphQL, Inter, REST)인 현재도 이 위험이 잠재되어 있다.
3. **규칙 충돌 위험 ↑**: 두 서비스가 같은 규칙을 각자 다르게 검증하는 일이 발견되지 않을 수 있다.

### 3.2 호출 채널 다중성에 따른 누설 가속화

`now-hr`는 4개 채널에 노출된다:

| 채널 | 진입점 | 비고 |
| --- | --- | --- |
| WebMvc/Thymeleaf | `webmvc-server` (예정/진행) | |
| GraphQL | `graphql-service-default-controller` | **이미 구현됨** |
| Inter 도메인 호출 | `inter-default` (다른 도메인 → now-hr 호출) | **이미 구현됨** |
| 원격 Repository | `persistence-rest-controller` → `persistence-rest` (다른 도메인의 리포지토리) | **이미 구현됨** |

→ 4개 채널 모두 `DefaultHr*Service`를 직접 호출한다. 채널이 늘어날수록 (예: gRPC) 같은 규칙이 복제될 위험이 증가한다. **Rich Domain은 이 복제를 한 곳에서 차단한다.**

### 3.3 God-Service 향기

- `DefaultHrGroupUserService` 385줄, protected 헬퍼 17+개 → "서비스가 스크립트가 됐다"는 전형적 신호.
- 새 헬퍼가 추가될수록 **테스트 가능한 최소 단위가 서비스 전체**가 된다.

### 3.4 테스트 가능성

- 현재: 도메인 규칙(예: overlap 검증) 테스트 시 Spring Context + JPA Repository mock + Service Bean 주입이 필요.
- Rich 후: `new HrGroupUserAggregate(...).addRelation(...)` 순수 POJO 단위 테스트. 빠르고 결정적(deterministic).

### 3.5 도메인 언어와 코드 구조의 괴리

`now-hr/GLOSSARY.md`는 "Representative Department Relation", "Additional Group Relation", "Planned Dept", "System Department" 같은 어휘를 명시하지만, 코드에는 `isCurrentRepresentativeDept`, `systemDeptOid` 같은 헬퍼명으로만 존재한다. **Ubiquitous Language가 코드 어휘로 환원되지 않은 상태.**

### 3.6 변경 비용의 누적이 위험

`now-hr-domain-rules.md` §3.2 (대표 부서 변경 5단계), §5.1 (INIT→ACTIVE 7단계) 같은 복합 트랜잭션은 **헬퍼가 한 군데라도 빠져도 데이터 무결성이 깨진다**. 현재 구조에서는 이런 복합 규칙이 여러 서비스 메서드에 분산되어 있어, 회귀 위험이 높다.

---

## 4. Rich Domain으로 얻는 장점

### 4.1 응집도 (Cohesion)

- 데이터 + 행위 + 불변식이 한 어그리게이트에 모인다.
- "HrUser가 어떻게 ACTIVE가 되는가"가 `HrUser.admit(plannedDeptOid, actor)` 한 메서드로 표현된다.

### 4.2 캡슐화된 불변식 (Encapsulated Invariants)

- 어그리게이트 외부에서 `deptOid` setter를 호출할 수 없게 됨 (현재는 모든 곳에서 가능).
- 대표 부서 중복, overlap 등 **불변식 위반이 컴파일/런타임에 즉시 차단**된다.

### 4.3 채널 독립성 (Channel Independence)

- MVC/GraphQL/Inter/REST 어느 채널이 호출하든 같은 `HrGroupUserAggregate`를 거친다.
- 새 채널(gRPC, Kafka consumer) 추가 시 도메인 로직 재구현 불필요.

### 4.4 도메인 이벤트 발생원 일원화

- 현재: `DefaultHrGroupUserService.edit(...)` 끝부분에 `eventPublisher.publish(new HrGroupUser.Event(...))` 호출.
- Rich 후: `aggregate.changeRepresentativeDeptTo(...)` 내부에서 `aggregate.registerEvent(REPRESENTATIVE_DEPT_CHANGE, before, after, params)` 만 호출. Service는 트랜잭션 커밋 직전 일괄 flush.
- **이벤트 누락 위험 제거** ("ADD 시만 발행하고 EDIT 시 빠뜨림" 같은 실수 차단).

### 4.5 테스트 단순화

```java
// Rich Domain: 도메인 규칙 순수 단위 테스트
@Test
void initToActive_requires_planned_dept_for_employee() {
    HrUser user = anEmployee().withStatus(INIT).build();
    user.setMeta("PLANNED_DEPT", activeDeptOid);
    assertThatThrownBy(() -> user.admit(activeDeptOid, "actor"))
        .isInstanceOf(DomainException.class);
}
```

Spring·DB·Mockito 없이도 1ms 단위로 실행.

### 4.6 변경 비용 감소 (Lower Cost of Evolution)

- "INIT→ACTIVE에 외부 승인 시스템 연동 추가" 같은 요구사항 시 `HrUser.admit()` 한 곳만 수정.
- 새 채널·새 클라이언트 영향 없음.

### 4.7 컨텍스트 매핑 일치 (Context Mapping Alignment)

- 코드 어휘 = GLOSSARY.md 어휘 = 도메인 규칙 문서 어휘.
- 신규 합류자 학습 비용 ↓, 탐색 비용 ↓.

### 4.8 명시적 어그리게이트 경계 = 잠재적 Bounded Context

- 어그리게이트가 명확해지면, 향후 **마이크로서비스 분리**(예: HrGroupUser만 별도 서비스) 시 경계 결정이 쉬워진다.

---

## 5. Rich Domain으로 발생하는 비용 / 단점

### 5.1 기존 아키텍처 가이드 충돌

`docs/manual/architecture.md`의 3대 원칙과 직접 충돌:

| 기존 원칙 | 충돌 지점 |
| --- | --- |
| "cmm은 순수 Java, 외부 의존 최소화" | cmm 또는 신설 도메인 모듈에 행위가 들어감 |
| "Strict Layering: Service는 persistence 인터페이스만 참조" | Aggregate가 영속화 책임을 어떻게 갖는지 재정의 필요 |
| "Interface-First: 서비스·리포지토리 인터페이스 우선" | Aggregate Root 자체가 인터페이스여야 하는지, 또는 구현체 직접 노출인지 |

→ **architecture.md 갱신** 또는 **도메인 모듈 신설 가이드 추가**가 선행되어야 한다.

### 5.2 모듈 경계 재설계

- 옵션 A: `now-hr-domain` 모듈 신설 (DDD 정통, 권장)
- 옵션 B: `now-hr-cmm` 확장 (단점: cmm이 더 이상 순수 Java가 아님)
- 옵션 C: Aggregate 인터페이스만 cmm, 구현체는 `now-hr-domain` (하이브리드)

어떤 옵션이든 **빌드 그래프 재설계**가 필요하며, 다른 12개 도메인과의 의존 방향을 먼저 확정해야 한다.

### 5.3 JPA 위배 비용

| 이슈 | 영향 |
| --- | --- |
| `@Transactional` 메서드 self-invocation 금지 | Aggregate 외부에서 트랜잭션 경계 시작 → 현재는 Service가 담당, Rich 후에도 Service가 트랜잭션 보유(권장) |
| `equals/hashCode` | JPA 엔티티는 oid 기반 동등성 필요 → 현재 `HrUserEntity`는 이미 `@EqualsAndHashCode(of={"oid"})` 채택, 패턴 재사용 가능 |
| Hibernate dirty checking | Aggregate가 setter로 자식 변경 시 자동 flush → 의도하지 않은 업데이트 가능 (read-modify-write 패턴 필요) |
| Lazy loading | Aggregate 내부에서 다른 Aggregate를 lazy로 참조하면 트랜잭션 경계 밖에서 예외 → Aggregate 간 참조는 ID로만 (Anemic 스타일) 권장 |

→ **JPA 친화적인 Aggregate 경계** 설계가 필수. Anemic 도메인보다 더 많은 JPA 패턴 지식이 필요하다.

### 5.4 영속성 추상화(REST 어댑터)와의 충돌

`now-hr`는 `persistence-rest` (원격 Repository 호출) 어댑터를 둔다. 이 경우:

- 원격 도메인의 Aggregate는 사실상 **DTO + ID 그래프**다. 행위가 없다.
- 로컬 Aggregate와 원격 Aggregate의 **동일성 보장 불가** (낙관적 잠금, version 등 추가 비용).
- Rich Domain은 **"내 서비스의 도메인"에 집중**하고, 원격 도메인은 여전히 DTO 매핑으로 두는 것이 현실적.

→ 즉, **Rich Domain은 `now-hr-persistence-jpa` 한정**으로 적용하고, `now-hr-persistence-rest`는 그대로 두는 비대칭이 자연스럽다. 이 비대칭을 명문화해야 한다.

### 5.5 Immutable + 행위의 충돌

현재 DTO는 `@SuperBuilder(toBuilder = true)` + `@Setter` 없음 (불변). 행위 메서드가 추가되면:

```java
// 현재: 불변 + 헬퍼는 toBuilder() 패턴
HrUser.DTO updated = dto.toBuilder().userStatus("ACTIVE").build();

// Rich 후: 불변 + Aggregate 메서드도 새 객체 반환
HrUserAggregate updated = aggregate.changeStatus(UserStatus.ACTIVE, actor);
```

→ 코드량은 비슷하거나 약간 증가. **이점은 행위가 도메인 어휘로 표현된다는 것뿐.**

### 5.6 학습·정착 비용

- DDD Aggregate / Domain Event / Value Object 패턴 학습 곡선.
- 기존 `AbstractCmService`, `AbstractTreeService` 활용도 축소 → 새 추상화 도입.
- `EventPublisher`를 Aggregate가 갖는다면, 테스트 시 `EventCollector` 같은 fake 필요 → 팀 합의 필요.

### 5.7 과잉 설계 위험

- `HrUserMeta`, `HrGroupMeta`는 단순 key-value CRUD다. Rich Domain으로 만들면 비용만 늘고 효과 없다.
- **"모든 도메인을 Rich로"가 아니라, "규칙 밀도가 높은 어그리게이트만 Rich로"** 가 정답.

### 5.8 리팩토링 범위

- 영향 모듈: `cmm`, `service`, `service-default`, `inter`, `inter-default`, `persistence`, `persistence-jpa`, `persistence-rest`, `graphql-*` 4개, `webmvc-server`
- 영향 어그리게이트: 3개 (HrUser, HrGroup, HrGroupUser)
- 도메인 규칙 11섹션 중 5섹션이 직접 영향
- **3~6 단계**로 분할하지 않으면 리스크 폭증

---

## 6. 절충안: 점진적 부분 적용 (Recommended Path)

### 6.1 적용 우선순위

| 순위 | 어그리게이트 | 규칙 밀도 | 변경 빈도 | 외부 영향 | 권고 |
| --- | --- | --- | --- | --- | --- |
| 1 | **HrGroupUser** | 最 (대표 부서 + period + overlap + lifecycle) | 中~高 (대표 부서 변경 빈번) | 大 (권한·조직도에 직결) | ✅ **선도 적용** |
| 2 | **HrUser** | 高 (INIT/OUT transition + division×status 정책) | 中 (입사/퇴사 흐름) | 大 (인증/세션) | ✅ **2차 적용** |
| 3 | **HrGroup** | 中 (트리 + type 불변식) | 低 (부서 구조는 안정) | 中 (조직도) | 🔶 **필요 시 적용** |
| 4 | HrUserMeta | 低 (key-value) | 中 (메타 추가) | 小 | ❌ **현행 유지** |
| 5 | HrGroupMeta | 低 (key-value) | 低 | 小 | ❌ **현행 유지** |

### 6.2 단계별 로드맵 (안)

#### Phase 0: 설계 + 표준화 (1~2주)

- 어그리게이트별 책임 매핑 표 작성
- `now-hr-domain-rules.md`의 각 규칙 → 어느 Aggregate 메서드에 위치할지 매핑
- 도메인 이벤트 카탈로그 (REPRESENTATIVE_DEPT_CHANGE, FUTURE_RESERVED_INVALIDATED, INIT_ADMITTED 등)
- 모듈 분리 결정 (옵션 A: `now-hr-domain` 신설 권장)
- `architecture.md` 갱신안 작성

#### Phase 1: HrGroupUser Aggregate (3~4주, 1차 파일럿)

1. `now-hr-domain` 모듈 신설
2. `HrGroupUserAggregate` (또는 `HrGroupUser` rich 도메인 객체) 정의
   - `addRelation(period, orgYn, group, ...)`, `changeRepresentativeDeptTo(...)`, `terminate(endTime)`, `invalidate(...)`, `cleanupForOut(...)` 등
   - 내부에서 `overlap`, `period normalize` 검증
   - `registerEvent(REPRESENTATIVE_DEPT_CHANGE, ...)` 등
3. `DefaultHrGroupUserService`를 thin facade로 축소
   - `@Transactional` + `repository.save(aggregate)` + `eventPublisher.publish(aggregate.pullEvents())` 만
4. 기존 `DefaultHrGroupUserService`는 deprecate 경고 + 새 facade와 이중 운용 (strangler fig)
5. 단위 테스트로 도메인 규칙 100% 커버

#### Phase 2: HrUser Aggregate (3~4주)

1. `HrUserAggregate` 정의: `admit(plannedDeptOid, actor)`, `out(actor)`, `changeStatus(...)`, `changeRepresentativeDeptSnapshot(...)` 등
2. `HrUserMeta`의 plannedDeptOid 참조는 ID로만 (cross-aggregate)
3. INIT→ACTIVE 자동화를 트리거하는 별도 application service (`AdmitUserService`)는 유지하되, 도메인 규칙은 Aggregate에서
4. `DefaultHrUserService` thin facade화

#### Phase 3: HrGroup Tree Aggregate (선택, 2~3주)

- 트리 fullPath 갱신을 Aggregate 내부에서 메시지 등록 → 비동기 핸들러
- type 불변식 캡슐화
- 우선순위 낮음, 여유 시 진행

#### Phase 4: 트랜잭션·이벤트 일원화 (1~2주)

- 모든 도메인 이벤트 발행을 Aggregate `registerEvent()`로 일원화
- Service의 직접 `eventPublisher.publish` 호출 제거
- 트랜잭션 커밋 후 이벤트 flush 패턴 (`TransactionalEventListener` 또는 수동)

#### 각 단계 종료 시

- 도메인 규칙 단위 테스트 (POJO) 80%+ 커버
- 통합 테스트 1건 이상으로 기존 동작과 동일성 보장
- 단계별 완료 보고서 (`aiworks/working/task_m{}_stage{}.md`)
- 승인 후 다음 단계 진행 (AGENTS.md 워크플로우 준수)

### 6.3 모듈 분리 옵션 비교

| 옵션 | 구조 | 장점 | 단점 |
| --- | --- | --- | --- |
| **A: `now-hr-domain` 신설** | cmm / service / domain / persistence 분리 | DDD 정통, 다른 도메인에 모범 | 모듈 수 +1, 빌드 그래프 복잡 |
| B: `cmm` 확장 | cmm이 도메인 행위까지 보유 | 모듈 수 유지 | cmm의 "순수 Java" 원칙 훼손 |
| C: 하이브리드 | cmm에 도메인 인터페이스, 도메인 모듈에 구현 | 인터페이스 안정 | 책임 분산, 추적 어려움 |

→ **옵션 A 권장**. 단, 다른 도메인에 확산하지 말고 `now-hr`에서만 pilot.

### 6.4 비대칭 전략

**원격 어댑터(`persistence-rest`)는 Rich Domain 대상에서 제외**한다.

- `now-hr`가 자기 서비스를 노출할 때(`persistence-rest-controller`): 내부 Aggregate는 JPA 친화, 외부에는 DTO로 직렬화.
- `now-hr`가 다른 서비스를 참조할 때(`persistence-rest`): 원격 도메인의 DTO만 사용, Rich 시도 안 함.

이 비대칭을 `architecture.md`에 명시.

---

## 7. 의사결정 가이드

### 7.1 이 리팩토링을 시작해야 하는 신호

- [x] 도메인 규칙 문서가 별도로 존재하고 100줄 이상이다 → **`now-hr-domain-rules.md` 238줄로 충족**
- [x] 서비스 클래스 1개가 300줄을 넘는다 → **`DefaultHrGroupUserService` 385줄로 충족**
- [x] 같은 규칙을 여러 곳에서 구현 위험이 있다 → **4개 채널에서 같은 서비스 호출, 충족**
- [ ] 단위 테스트가 통합 테스트로 강제된다 → **현재 상태 확인 필요 (별도 분석)**
- [x] 도메인 언어와 코드 어휘가 일치하지 않는다 → **GLOSSARY.md vs 헬퍼명, 충족**

### 7.2 이 리팩토링을 보류해도 되는 신호

- 도메인 규칙이 5개 미만이고 외부 시스템 연동이 없다 → Meta만 해당
- 팀 DDD 경험이 전혀 없고 학습 시간 확보가 어렵다 → Pilot 먼저 권장
- 향후 6개월 내 도메인 폐기/대체 예정 → 비용 회수 불가

### 7.3 의사결정 매트릭스

| 상황 | 권고 |
| --- | --- |
| 도메인 규칙 10개+, 외부 시스템 연동 多, MSA 분할 고려 | **Rich Domain 적극 채택** |
| 도메인 규칙 10개+, 단일 MSA 안에서 운용 | **점진적 부분 적용** (권장) |
| 도메인 규칙 5개 미만, 단순 CRUD | **현행 유지** (Meta 권장) |
| 팀 DDD 미경험 | **Phase 1을 pilot로, 정착 후 확대** |
| 다른 도메인(am, corp 등)도 동일 패턴 | **`now-hr-domain-rules.md`처럼 도메인 문서화 선행** 후 공통 프레임 |

---

## 8. 다음 단계 제안

1. **즉시 (1주)**: 작업지시자 보고 + 본 분석 문서 검토.
2. **승인 후 (2주)**: 수행 계획서 `aiworks/plans/task_m{}_rich_domain_phase0.md` 작성 → 승인.
3. **승인 후 (4주)**: Phase 1 (HrGroupUser) 구현 계획서 + 단계별 진행.
4. **Phase 1 완료 후 회고**: Rich Domain 적용의 효과(테스트 속도, 결함 감소, 변경 속도) 정량 측정 → Phase 2/3 진행 여부 결정.

**중요**: 본 문서는 **분석**이며, 코드 변경은 **작업지시자 승인 후** 진행한다 (AGENTS.md §"코드 사용시 주의사항" 준수).

---

## 9. 참고

- `now-hr/GLOSSARY.md` — Ubiquitous Language 정의
- `docs/reference/now-hr/membership.md` — 확정 도메인 규칙 11섹션 (이 문서의 규칙 인용 출처)
- `docs/manual/architecture.md` — 현재 레이어드 아키텍처 가이드 (충돌 지점 확인)
- `now-hr/now-hr-cmm/src/main/java/com/nowone/hr/cmm/dto/HrUser.java` — Anemic DTO 예
- `now-hr/now-hr-service-default/.../impl/DefaultHrUserService.java` — 규칙 누출 사례 1
- `now-hr/now-hr-service-default/.../impl/DefaultHrGroupUserService.java` — 규칙 누출 사례 2
- `now-hr/now-hr-service-default/.../impl/DefaultHrGroupService.java` — 트리 규칙 누출 사례
- `now-hr/now-hr-persistence-jpa/.../entity/HrUserEntity.java` — JPA Entity (현재 행동 없음)
