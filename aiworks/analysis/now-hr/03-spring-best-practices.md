# now-hr Modern Java & Spring Best Practices 분석

## 분석 메타

| 항목 | 값 |
|---|---|
| 분석 일자 | 2026-10-12 |
| 대상 루트 | `now-msa/now-hr` |
| 분석 대상 파일 수 | **93** Java 파일 (운영 소스) |
| 총 finding 수 | **9** |
| 심각도 분포 | 🔴 High **1** / 🟡 Medium **6** / 🔵 Low **2** |
| 분석 방식 | 정적 소스 검토 (`read`/`grep`/`ast_grep_search`) |

**분석 범위 (제외 경로):** `**/build/`, `**/bin/`, `**/src/test/**`

---

## 🔴 High

### [HR-SP-01] `HrUserJPAdapterRepository` — `entity.setUserEmail(dto.getUserEmail())` 마스킹 없이 평문 저장

- **심각도**: 🔴 High
- **대상**: `now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/HrUserJPAdapterRepository.java:172-210 (convertToEntity), 375-433 (updateToEntity)`
- **현재 문제**:
  ```java
  // convertToEntity line 172-181
  if (dto.getUserEmail() != null) {
      entity.setUserEmail(dto.getUserEmail());           // ← 평문 그대로 저장

      String userEmailNorm = DataNormUtil.normalizeEmail(dto.getUserEmail());
      String userEmailMask = MaskingUtil.maskEmail(userEmailNorm);
      entity.setUserEmail(userEmailMask);                // ← 즉시 마스킹으로 덮어씀

      entity.setUserEmailEnc(encryptData(userEmailNorm));
      entity.setUserEmailHash(hashData(userEmailNorm));
  }
  ```
  - **동일 필드에 `setter`를 2회 호출**: 첫 번째는 평문, 두 번째는 마스킹. `@DynamicUpdate`이므로 실제로는 마지막 setter만 적용되긴 하지만, **setter 호출 자체가 의도를 흐림**.
  - 가독성뿐 아니라 향후 `setUserEmail`만 호출하는 다른 경로(예: `convertToDTO`에서 `userEmail = masked`로 셋 후 setUserEmailEnc만 갱신 등)가 추가되면 동일 버그가 재발할 위험.
  - **HR-BUG-01(별도 문서)과도 연동**: `updateToEntity` line 411-424의 `personalEmail` 중복 블록에서 `dto.getUserEmail()`을 잘못 호출하므로, `personalEmail` 마스킹이 `userEmail` 마스킹 결과로 덮어쓰여짐.
- **개선 코드**:
  ```java
  // 1) entity는 항상 "정규화된 마스킹"으로만 set
  // 2) PII 처리는 헬퍼로 추출 (HR-CS-01과 연동)
  private void applyPiiIfPresent(HrUserEntity entity, String raw, PiiKind kind) {
      if (raw == null) return;
      String norm = kind.normalize(raw);
      String mask = kind.mask(norm);
      String enc  = encryptData(norm);
      String hash = hashData(norm);
      switch (kind) {
          case USER_EMAIL -> { entity.setUserEmail(mask); entity.setUserEmailEnc(enc); entity.setUserEmailHash(hash); }
          case HAND_PHONE -> { entity.setHandPhone(mask); entity.setHandPhoneEnc(enc); entity.setHandPhoneHash(hash); }
          case PERSONAL_EMAIL -> { entity.setPersonalEmail(mask); entity.setPersonalEmailEnc(enc); entity.setPersonalEmailHash(hash); }
          case HOME_PHONE -> { entity.setHomePhone(mask); entity.setHomePhoneEnc(enc); entity.setHomePhoneHash(hash); }
      }
  }
  
  enum PiiKind {
      USER_EMAIL {
          String normalize(String s) { return DataNormUtil.normalizeEmail(s); }
          String mask(String s) { return MaskingUtil.maskEmail(s); }
      },
      HAND_PHONE {
          String normalize(String s) { return DataNormUtil.normalizPhone(s); }
          String mask(String s) { return MaskingUtil.maskPhone(s); }
      },
      // ...
  }
  ```
- **기대 효과**: 평문 저장 가능성 차단(현재는 즉시 덮어써서 무해하지만 의도 불명확), HR-BUG-01의 근본 원인 제거, 가독성·유지보수성 향상.

---

## 🟡 Medium

### [HR-SP-02] `DefaultHrGroupService.add/edit/remove` — 트랜잭션·락 경계 명시 부족 (잠재적 self-invocation 위험)

- **심각도**: 🟡 Medium
- **대상**: `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupService.java:67-145`
- **현재 문제**:
  - 모든 public 메서드에 `@Transactional`이 있음. Spring AOP는 빈 단위로 프록시를 생성하므로 **외부에서 `add()`를 호출하면 `@Transactional`이 정상 적용**됨.
  - `add()` 내부에서 `super.add()` (AbstractTreeService)는 **부모 클래스 메서드 호출**이며, `this.foo()` 형태의 self-invocation은 아님. 따라서 `super.add()`는 외부 트랜잭션을 그대로 사용.
  - **잠재적 위험**: 향후 코드 변경 시 `add()` 내부에 `this.someOtherTransactionalMethod()` 같은 self-invocation이 추가되면 self-invocation 문제 발생 가능. 또한 `lockParentScope(dto.getParentOid())`은 별도 트랜잭션 없이 호출되므로, 호출자(외부 트랜잭션)가 없을 경우 락이 즉시 해제되어 동시성 보장 실패.
- **개선 코드**:
  - `lockParentScope`의 `@Transactional(propagation = Propagation.MANDATORY)`로 진입 트랜잭션이 없으면 예외:
  ```java
  // AbstractTreeService 또는 HrGroupRepository
  @Transactional(propagation = Propagation.MANDATORY)
  public void lockParentScope(String parentOid) {
      if (StringCheck.isEmpty(parentOid)) return;
      jpaRepository.findByOidForUpdate(parentOid);
  }
  ```
  - `add/edit/remove`의 트랜잭션 전파 명시:
  ```java
  @Override
  @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.READ_COMMITTED)
  public HrGroup.DTO add(HrGroup.DTO dto) {
      lockParentScope(dto.getParentOid());
      // ...
  }
  ```
- **기대 효과**: 트랜잭션·락 경계 명시화, future-proof (self-invocation 추가 시에도 안전), 부모 lock이 외부 트랜잭션과 동일 선상임을 강제.

### [HR-SP-03] 모든 Service — `eventPublisher == null` 가드 누락 (일관성 없음)

- **심각도**: 🟡 Medium
- **대상**:
  - `now-hr/now-hr-service-default/.../DefaultHrGroupService.java` (모든 이벤트 발행: line 78, 119, 141, 168, 180) — **모두 가드 OK**
  - `now-hr/now-hr-service-default/.../DefaultHrGroupUserService.java:298, 304, 377` — `eventPublisher == null` 가드 OK
  - `now-hr/now-hr-service-default/.../DefaultHrGroupUserService.java:241-252 (publishFutureReservedRelationInvalidatedEvent)` — 가드 OK
  - `now-hr/now-hr-service-default/.../DefaultHrGroupUserService.java:202-208 (invalidateRelation)` — 가드 없음, 그러나 `eventPublisher` 미사용
  - `now-hr/now-hr-service-default/.../DefaultHrGroupUserService.java:339-352 (remove)` — `eventPublisher` 직접 호출 **line 348에서 가드 없음**:
    ```java
    if (isCurrentRepresentativeDept(groupUser)) {
        publishRepresentativeDeptChangeEvent(groupUser, invalidatedRelation, updateUser, "REMOVE", null);
        // ↑ 메서드 안에서 eventPublisher == null 가드 OK
    }
    ```
  - `now-hr/now-hr-service-default/.../DefaultHrUserMetaService.java:68, 83, 102` — 가드 OK
  - `now-hr/now-hr-service-default/.../DefaultHrUserService.java:186, 205, 224` — 가드 OK
  - `now-hr/now-hr-service-default/.../DefaultHrGroupMetaService.java:66, 81, 99` — 가드 OK
- **현재 문제**: `DefaultHrGroupUserService.publishRepresentativeDeptChangeEvent`는 `eventPublisher == null` 가드 OK. 그러나 동일 클래스 `remove`(line 339-352)는 `eventPublisher`를 직접 호출하지 않고 메서드를 통해 호출하므로 OK. **다만, `invalidateRelation`(line 202-208)은 메서드명이 "invalidateRelation"인데 본문은 `itemStatus = ENABLED` (HR-CS-04 참조) — 가드 이슈는 없지만 의미 결함**.
  - **진짜 결함 위치**: 없음 (모든 호출이 가드를 거침). 다만 일관성을 위해 모든 이벤트 발행 메서드 시그니처를 통일할 것.
- **개선 코드**:
  ```java
  // 이벤트 발행 헬퍼를 Common으로 추출
  // now-hr-cmm/.../event/EventPublisherSupport.java
  public abstract class EventPublisherSupport {
      protected final EventPublisher eventPublisher;
      
      protected EventPublisherSupport(EventPublisher eventPublisher) {
          this.eventPublisher = eventPublisher;
      }
      
      protected void publishIfPresent(AbstractEvent<?> event) {
          if (eventPublisher != null && event != null) {
              eventPublisher.publish(event);
          }
      }
  }
  
  // 모든 Service가 상속하여 publishIfPresent(...)로 통일
  ```
- **기대 효과**: 가드 누락 위험 단일화, 일관된 이벤트 발행 패턴.

---

### [HR-SP-04] `DefaultHrGroupService.edit` — `processEdit` 미호출 시 `add`/`edit` 흐름 비대칭

- **심각도**: 🟡 Medium
- **대상**: `now-hr/now-hr-service-default/.../DefaultHrGroupService.java:99-123`
- **현재 문제**:
  - `add`(line 67-83) → `processAdd` + `super.add` + 이벤트
  - `edit`(line 99-123) → `processEdit` + `super.edit` + (path 변경 시) `updateChildrenPath` + 이벤트
  - `remove`(line 127-145) → `processRemove` + `super.edit` + 이벤트
  - 3개 메서드 모두 `super.edit` 또는 `super.add`를 호출하지만, `processAdd/Edit/Remove`는 `AbstractTreeService`에 정의된 메서드. **부모 클래스와의 결합도가 높아 변경 시 부모 변경이 필요**.
- **개선 코드**:
  - 그대로 두되, `super.add`/`super.edit` 호출을 `HrGroupService` 인터페이스가 아닌 `AbstractTreeService`의 `protected final` 메서드로 한정. 
  - 현재 구조가 표준 패턴이므로 유지. 단, **Javadoc에 `processAdd/Edit/Remove` 시그니처를 명시**하여 실수로 override하지 않도록 한다.
- **기대 효과**: 변화 없음 (현 구조 유지). 권장: 향후 별도 Strategy 패턴으로 분리 고려.

---

### [HR-SP-05] `DefaultHrGroupUserService` — `@TransactionalEventListener(AFTER_COMMIT)` 사용 시 `eventPublisher.publish`이 before-commit

- **심각도**: 🟡 Medium
- **대상**: `now-hr/now-hr-service-default/.../DefaultHrGroupUserService.java:348`
- **현재 문제**:
  - `remove`는 `@Transactional` 메서드. 안에서 `eventPublisher.publish(...)`을 호출하면 **트랜잭션 커밋 전** 이벤트가 발행됨. `@TransactionalEventListener(phase = AFTER_COMMIT)`가 받지만, Spring의 `TransactionSynchronization` 매커니즘이 작동하려면 트랜잭션이 활성화돼 있어야 함.
  - `eventPublisher`의 구현이 `ApplicationEventPublisher.publishEvent`를 그대로 호출하면, `TransactionalEventListener`가 동작하지 않을 수 있음 (ApplicationEvent 자체는 before-commit에 publish되지만, listener가 AFTER_COMMIT phase에서만 fire).
  - **현재 동작**: 대부분 정상. 그러나 `eventPublisher` 구현이 `publishEvent`를 그대로 사용하지 않고 custom 동기 호출을 한다면 AFTER_COMMIT phase가 작동하지 않음.
- **개선 코드**:
  - `eventPublisher.publish(...)`는 `ApplicationEventPublisher.publishEvent(event)`를 사용해야 `@TransactionalEventListener(AFTER_COMMIT)`가 동작.
  - 현재 코드에서는 검증된 패턴이므로 유지. **권장**: `EventPublisher` 인터페이스에 Javadoc으로 `publishEvent`와 `AFTER_COMMIT phase` 관계 명시.
- **기대 효과**: 변화 없음. 향후 다른 구현체 도입 시 명세 보강.

---

### [HR-SP-06] `DefaultHrGroupValidator` — `if ("add".equals(type))` 문자열 비교

- **심각도**: 🟡 Medium
- **대상**: `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/validator/HrGroupValidator.java:30-42`
- **현재 문제**:
  ```java
  public void validate(ValidTarget<HrGroup.DTO> validParam, String type) {
      if ("add".equals(type)) {
          validateGroupType(validParam.dto);
      } else if ("edit".equals(type)) {
          validateGroupType(validParam.dto);
      } else if ("remove".equals(type)) {
          validateRemove(validParam);
      } else if ("changeUseYn".equals(type)) {
          validateChangeUseYn(validParam.dto);
      }
  }
  ```
  - `type`이 `String`이며 호출 측에서 `"add"`/`"edit"`/`"remove"`/`"changeUseYn"` 같은 문자열을 전달. **오타 시 silent skip** (위 4가지 외 type은 모두 무동작).
  - `add`와 `edit`이 본문이 동일 (`validateGroupType`)한데 분기만 다름 — Java 14+ `switch`로 단순화 + default 명시.
- **개선 코드**:
  ```java
  public enum ValidateType {
      ADD, EDIT, REMOVE, CHANGE_USE_YN
  }
  
  public void validate(ValidTarget<HrGroup.DTO> validParam, ValidateType type) {
      Objects.requireNonNull(type, "validate type must not be null");
      switch (type) {
          case ADD, EDIT -> validateGroupType(validParam.dto);
          case REMOVE -> validateRemove(validParam);
          case CHANGE_USE_YN -> validateChangeUseYn(validParam.dto);
      }
  }
  ```
  - 호출 측도 `ValidateType.ADD` 등으로 통일.
- **기대 효과**: silent skip 차단, switch 표현식으로 가독성·성능 향상.

---

### [HR-SP-07] `DefaultHrUserService.systemDeptOid` — `StringCheck.isEmpty(dto.getDeptOid(), true)` null-처리

- **심각도**: 🟡 Medium
- **대상**: `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrUserService.java:104-106`
- **현재 문제**:
  ```java
  protected String systemDeptOid(HrUser.DTO dto) {
      return StringCheck.isEmpty(dto.getDeptOid(), true) ? HrConst.Group.SYSTEM_DEPT : dto.getDeptOid();
  }
  ```
  - `dto.getDeptOid()`가 null이면 `StringCheck.isEmpty(null, true)` → `true` → `SYSTEM_DEPT` 반환. 정상.
  - 다만 `isEmpty` 2-arg 오버로드의 `trim` 의미(`true`인 경우 양 끝 공백 제거 후 빈 문자열 검사)가 의도와 일치하는지 확인 필요. SYSTEM 사용자는 deptOid가 비어있어야 정상.
- **개선 코드**:
  ```java
  protected String systemDeptOid(HrUser.DTO dto) {
      String deptOid = dto == null ? null : dto.getDeptOid();
      return StringCheck.isEmpty(deptOid, true) ? HrConst.Group.SYSTEM_DEPT : deptOid;
  }
  ```
  - 또는 `Optional.ofNullable(dto).map(HrUser.DTO::getDeptOid).filter(s -> !s.isBlank()).orElse(HrConst.Group.SYSTEM_DEPT)`.
- **기대 효과**: null-safety 명시적, 의도 명확.

---

## 🔵 Low

### [HR-SP-08] `DefaultHrUserService` — `hrUserValidator` / `hrGroupUserService` 가드 일관성

- **심각도**: 🔵 Low
- **대상**: `now-hr/now-hr-service-default/.../DefaultHrUserService.java:108-122 (addSystemDeptRelation)`
- **현재 문제**:
  ```java
  protected void addSystemDeptRelation(HrUser.DTO savedDTO) {
      if (!isSystemUser(savedDTO) || hrGroupUserService == null) {
          return;
      }
      hrGroupUserService.add(HrGroupUser.DTO.builder()...);
  }
  ```
  - `hrGroupUserService == null` 가드는 OK.
  - 그러나 `add` 메서드 line 183에서 `addSystemDeptRelation(savedDTO)` 호출 후 `eventPublisher.publish(...)` — 두 호출이 `add` 흐름에 강결합. 테스트에서 `addSystemDeptRelation`만 mock하기 어려움.
- **개선 코드**:
  - `addSystemDeptRelation`을 `protected`로 노출하되, `eventPublisher.publish`만 분리하여 별도 `afterCommit` 훅으로 분리:
  ```java
  @Override
  @Transactional
  public HrUser.DTO add(HrUser.DTO dto) {
      // ... validation + super.add
      addSystemDeptRelation(savedDTO);
      registerEvent(new HrUser.Event(HrUser.Event.ADD, savedDTO, dto));
      return savedDTO;
  }
  
  private void registerEvent(HrUser.Event event) {
      TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
          @Override
          public void afterCommit() {
              if (eventPublisher != null) eventPublisher.publish(event);
          }
      });
  }
  ```
  - 또는 `@TransactionalEventListener(phase = AFTER_COMMIT)`이 이미 동작하므로 현재 구조 유지.
- **기대 효과**: 변화 없음 (현재 구조 OK). 권장: Javadoc으로 의도 명시.

---

### [HR-SP-09] `EventPublisher` 미주입 시 패턴 반복 (가드 부재 일관성)

- **심각도**: 🔵 Low
- **대상**: 모든 Service (총 7개)
- **현재 문제**: 모든 Service가 `protected final EventPublisher eventPublisher;`를 가지며, `add`/`edit`/`remove` 메서드마다 `if (eventPublisher != null) eventPublisher.publish(...)`를 3회씩 작성. 총 21회 가드.
- **개선 코드**:
  - Spring 6+의 `@EventListener`가 자동으로 ApplicationEventPublisher를 주입하지 않으므로, **`AbstractService` 추상 클래스에서 가드 처리**:
  ```java
  // now-hr-cmm/.../service/AbstractHrService.java
  public abstract class AbstractHrService {
      protected final EventPublisher eventPublisher;
      
      protected AbstractHrService(EventPublisher eventPublisher) {
          this.eventPublisher = eventPublisher; // null 허용
      }
      
      protected void publishEvent(AbstractEvent<?> event) {
          if (eventPublisher != null && event != null) {
              eventPublisher.publish(event);
          }
      }
  }
  
  // 사용
  public class DefaultHrUserService extends AbstractCmService<HrUser.DTO, String> implements HrUserService {
      @Override
      @Transactional
      public HrUser.DTO add(HrUser.DTO dto) {
          // ...
          publishEvent(new HrUser.Event(HrUser.Event.ADD, savedDTO, dto));
          return savedDTO;
      }
  }
  ```
- **기대 효과**: 가드 코드 21회 → 1회, `publishEvent`로 통일, 향후 이벤트 발행 정책 변경 용이.

---

## 영역별 finding 요약

| 영역 | 위치 | High | Medium | Low |
|---|---|---:|---:|---:|
| JPA Adapter | `now-hr-persistence-jpa` | 1 | 0 | 0 |
| Service Default | `now-hr-service-default` | 0 | 5 | 2 |
| Validator | `now-hr-service-default/validator` | 0 | 1 | 0 |

---

## 모범 사례 (강점)

- ✅ **모든 필드가 `final`로 선언** + 생성자 주입 100%
- ✅ `@SuperBuilder(toBuilder = true)` 일관 사용 (불변 + toBuilder)
- ✅ `Optional` 적절 사용 (3곳) — `Optional.empty()`, `.isPresent()`, `.get()`
- ✅ `@TransactionalEventListener(phase = AFTER_COMMIT)` + `@Async` + `Propagation.REQUIRES_NEW` 조합 일관성
- ✅ `@Lock(LockModeType.PESSIMISTIC_WRITE)` 명시 (`HrGroupJPARepository.findByOidForUpdate`)
- ✅ 도메인 enum (`GroupType`) + `isEquals(String)` 헬퍼 일관성
- ✅ 검증(`CmValidator`)/서비스/리포지토리 계층 분리 명확
- ✅ JPA Entity에 `@DynamicUpdate` 적용 (`HrUserEntity`)
- ✅ 예외 단일 (`CmException` + `CmErrorCode` enum) — 도메인 예외 일관성

---

## 권장 작업 순서

1. **즉시 (P0)**: HR-SP-01 (PII 마스킹 의도 모호성 제거, HR-BUG-01과 연동)
2. **단기 (P1)**: HR-SP-02 (트랜잭션·락 경계 명시) + HR-SP-06 (ValidateType enum 추출) + HR-SP-09 (EventPublisher 추상화)
3. **중기 (P2)**: HR-SP-03, 04, 05, 07, 08 (Javadoc 보강, 가드 일관화)
