# now-hr 코드 스멜 & 가독성 분석

## 분석 메타

| 항목 | 값 |
|---|---|
| 분석 일자 | 2026-10-12 |
| 대상 루트 | `now-msa/now-hr` |
| 분석 대상 파일 수 | **93** Java 파일 (운영 소스) |
| 총 finding 수 | **18** |
| 심각도 분포 | 🔴 High **5** / 🟡 Medium **9** / 🔵 Low **4** |
| 분석 방식 | 정적 소스 검토 (`read`/`grep`/`ast_grep_search`) + 라인 단위 확인 |

**분석 범위 (제외 경로):** `**/build/`, `**/bin/`, `**/src/test/**`

---

## 🔴 High

### [HR-CS-01] `HrUserJPAdapterRepository.convertToEntity` — 30+ 필드 setter 보일러플레이트 + 4쌍(원본/마스킹/암호화/해시) 분기 반복

- **심각도**: 🔴 High
- **대상**: `now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/HrUserJPAdapterRepository.java:127-213` (87줄)
- **현재 문제**:
  - DTO 필드 30+개를 `entity.setXxx(dto.getXxx())` 형태로 1:1 복사.
  - 추가로 `userEmail/personalEmail/handPhone/homePhone` 4개 필드에 대해 `if (dto.getXxx() != null)` 분기 안에서 **원본/마스킹/암호화/해시 4단 작업을 반복**.
  - 이 패턴은 `convertToEntity`(128-213), `updateToEntity`(333-499), `convertToDTO`(221-303) 3곳에 모두 존재.
  - 필드 1개 추가 시 3개 메서드 × setter + 4중 분기(원본/마스킹/암호화/해시) = 12곳 수정 필요. 누락 위험 매우 높음.
- **개선 코드**:
  ```java
  // 1) 평범한 필드는 BeanUtils 또는 ModelMapper로 일괄 복사
  @Override
  protected HrUserEntity convertToEntity(HrUser.DTO dto) {
      if (dto == null) return null;
      HrUserEntity entity = modelMapper.map(dto, HrUserEntity.class);
      entity.setOid(dto.getOid()); // identifier는 명시
      
      // 2) 암호화/마스킹/해싱은 별도 헬퍼로 추출
      applyEncryptedFields(entity, dto);
      return entity;
  }
  
  /**
   * 4개 PII 필드(원본/마스킹/암호화/해시) 일괄 처리.
   * 필드 추가 시 이 한 곳만 수정.
   */
  private void applyEncryptedFields(HrUserEntity entity, HrUser.DTO dto) {
      applyPiiField(entity, dto.getUserEmail(), this::setEmailFields);
      applyPiiField(entity, dto.getHandPhone(), this::setHandPhoneFields);
      applyPiiField(entity, dto.getPersonalEmail(), this::setPersonalEmailFields);
      applyPiiField(entity, dto.getHomePhone(), this::setHomePhoneFields);
  }
  
  private void applyPiiField(HrUserEntity entity, String raw, BiConsumer<String, EncryptedValue> setter) {
      if (raw == null) return;
      String normalized = normalize(raw);
      String masked = mask(normalized);
      String enc = encryptData(normalized);
      String hash = hashData(normalized);
      setter.accept(entity, new EncryptedValue(masked, enc, hash));
  }
  ```
- **기대 효과**: 87줄 → 25줄로 축소, 필드 추가/수정 지점 단일화, 가독성 향상, HR-BUG-01·HR-SP-01 같은 회귀 버그 차단.

---

### [HR-CS-02] `HrUserJPAdapterRepository.updateToEntity` — 165줄의 setter 보일러플레이트 + 중복 + 오타

- **심각도**: 🔴 High
- **대상**: `now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/HrUserJPAdapterRepository.java:333-499` (165줄)
- **현재 문제**:
  1. `if (dto.getXxx() != null) { entity.setXxx(dto.getXxx()); }` 패턴 30+회 반복.
  2. **`personalEmail` 처리 중복 블록 (라인 411-424)** — 이 자체가 HR-BUG-01의 원인이자 HR-SP-01의 데이터 결함. 두 번째 블록에서 `dto.getUserEmail()`을 호출하여 `personalEmail` 마스킹·암호화·해싱을 userEmail로 덮어씀.
  3. **오타 변수** `userEamil`/`personalEamil`(라인 244, 252, 273, 281) — 동일 클래스 내부 `convertToDTO`에서 식별자 철자 오류. 컴파일은 통과하지만 코드 가독성·유지보수성 저하.
  4. `@DynamicUpdate`가 entity에 설정되어 있어 setter 호출은 효율적이지만, **이렇게 많은 if 분기 자체가 의도를 흐림**.
- **개선 코드**:
  ```java
  /**
   * 수정시 입력값 검사하여 변경한다.
   * ModelMapper + 명시적 dirty-check로 단순화.
   */
  protected HrUserEntity updateToEntity(HrUserEntity entity, HrUser.DTO dto) {
      // 1) PII 필드 (암호화/마스킹/해시)는 별도 헬퍼
      applyPiiIfChanged(entity, dto, dto.getUserEmail(), this::setEmailFields);
      applyPiiIfChanged(entity, dto, dto.getHandPhone(), this::setHandPhoneFields);
      applyPiiIfChanged(entity, dto, dto.getPersonalEmail(), this::setPersonalEmailFields); // BUG FIX
      applyPiiIfChanged(entity, dto, dto.getHomePhone(), this::setHomePhoneFields);
      
      // 2) 일반 필드는 ModelMapper로 일괄 (null은 skip)
      PartialUpdate.copyNonNull(dto, entity, HrUserEntity.class);
      
      // 3) audit 컬럼
      entity.setUpdateUser(dto.getUpdateUser());
      entity.setUpdateTime(DateUtil.currentTime());
      return entity;
  }
  ```
- **기대 효과**: 165줄 → 30줄로 축소, `personalEmail` 중복·오타 버그(HR-BUG-01) 원천 차단, 신규 필드 추가 시 3곳 → 1곳 수정.

---

### [HR-CS-03] 🚨 캐시 ID 상수가 3개 클래스에 중복 선언 + 키 전략 불일치로 캐시 무효화 영구 실패

- **심각도**: 🔴 High (HR-PF-02와 연동)
- **대상**:
  - `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/event/HrGroupEventListener.java:25-27` (remove)
  - `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/event/HrGroupMetaEventListener.java:26-28` (remove)
  - `now-hr/now-hr-inter-default/src/main/java/com/nowone/hr/inter/impl/DefaultHrGroupInterService.java:42-44` (put/get)
  - `now-hr/now-hr-inter-default/src/test/java/com/nowone/hr/inter/impl/DefaultHrGroupInterServiceTest.java:90, 107, 128, 143, 165, 190` (잘못된 키 검증)
- **현재 문제**:
  - **`hrDeptCacheListId = "HR_DEPT_LIST_ALL"`** 가 `HrGroupEventListener`, `HrGroupMetaEventListener` 두 클래스에 각각 `protected static`으로 중복 선언 (총 4번).
  - **`hrDeptCacheListId = "HR_DEPT_LIST"`** 가 `DefaultHrGroupInterService`에 별도 선언 (앞 4번과 다름).
  - **캐시 동작**:
    - `put/get`: `DefaultHrGroupInterService`는 `"HR_DEPT_LIST:" + compOid` 형태로 키 생성
    - `remove`: 두 Listener는 `"HR_DEPT_LIST_ALL"` 단일 키로 무효화
    - → **put/get 키와 remove 키가 일치하지 않아 부서 변경 시에도 부서 목록 캐시는 절대 무효화되지 않음**
  - `protected static` 가시성으로 인해 서브클래스 외부 변경도 가능.
  - 테스트(`DefaultHrGroupInterServiceTest`)가 `HR_DEPT_LIST_ALL`을 검증 → **실제 캐시 동작과 다른 키를 검증하므로 회귀 검증 무효**.
- **개선 코드**:
  ```java
  // now-hr-cmm/src/main/java/com/nowone/hr/cmm/constant/HrCacheKeys.java (신규)
  public final class HrCacheKeys {
      private HrCacheKeys() {}
      
      public static final String DEPT_LIST_PREFIX = "HR_DEPT_LIST:";
      public static final String VUGROUP_LIST_PREFIX = "HR_VUGROUP_LIST:";
      public static final String USER_ID_PREFIX = "USER:";
      
      /** put/get: per-compOid 키 */
      public static String deptList(String compOid) { return DEPT_LIST_PREFIX + compOid; }
      public static String vugroupList(String compOid) { return VUGROUP_LIST_PREFIX + compOid; }
      public static String userId(String userId) { return USER_ID_PREFIX + userId; }
  }
  ```
  ```java
  // 1) DefaultHrGroupInterService — HrCacheKeys 사용
  public List<HrGroup.DTO> listDept(String compOid) {
      return listGroupType(compOid, GroupType.DEPT);
  }
  
  protected List<HrGroup.DTO> listGroupType(String compOid, GroupType type) {
      String cacheId = type == GroupType.DEPT 
              ? HrCacheKeys.deptList(compOid) 
              : HrCacheKeys.vugroupList(compOid);
      // ...
  }
  
  // 2) HrGroupEventListener.removeCache — 이벤트 페이로드의 compOid로 정확한 키 제거
  protected void removeCache(HrGroup.DTO dto) {
      if (dto == null) return;
      String cacheId = toCacheId(dto.getGroupType(), dto.getCompOid());
      if (cacheId != null) stringSolidCache.remove(cacheId);
  }
  
  protected String toCacheId(String groupType, String compOid) {
      if (GroupType.DEPT.name().equals(groupType)) return HrCacheKeys.deptList(compOid);
      if (GroupType.VG.name().equals(groupType)) return HrCacheKeys.vugroupList(compOid);
      return null;
  }
  
  // 3) 테스트도 실제 캐시 키로 검증
  @Test
  void listDept_cacheMiss_putsWithCompOidKey() {
      when(stringSolidCache.get(HrCacheKeys.deptList("comp-1"))).thenReturn(Optional.empty());
      // ... verify(stringSolidCache).put(eq(HrCacheKeys.deptList("comp-1")), any(), eq(300L));
  }
  ```
- **기대 효과**: 캐시 put/get/remove 키 일치 → 무효화 정상 동작. 명명 규칙 통일 (테스트/Listener/Inter 모두 `HrCacheKeys` 참조). 4번 중복 상수 → 1개 유틸로 단일화.

---

### [HR-CS-04] `DefaultHrGroupUserService.invalidateRelation` — 의미 반전 오류

- **심각도**: 🔴 High
- **대상**: `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupUserService.java:202-208`
- **현재 문제**:
  - 메서드명 `invalidateRelation`(관계 무효화)이지만 본문은 `itemStatus(CmConst.ItemStatus.ENABLED)`로 설정 — **무효화가 아니라 활성화**를 의미함.
  - 호출자(`remove` line 346)에서 "무효화된 relation"으로 의도하지만 실제 DB는 `ENABLED`로 설정되어 정상 관계처럼 조회됨.
  - `remove` 호출 직후 `publishRepresentativeDeptChangeEvent`에서 groupUser (원본 ENABLED) + invalidatedRelation (ENABLED이지만 의미상 무효화되어야 함) 둘 다 ENABLED 상태로 이벤트가 발행되어, 리스너 측 이력 추적이 잘못된 상태로 남음.
- **개선 코드**:
  ```java
  /**
   * 관계를 무효화한다. itemStatus는 DISABLED로, updateTime/actor는 명시.
   * "invalidate"의 의미는 "더 이상 유효하지 않다"이므로 DISABLED가 맞다.
   */
  protected HrGroupUser.DTO invalidateRelation(HrGroupUser.DTO relation, String actorUserOid) {
      return relation.toBuilder()
              .itemStatus(CmConst.ItemStatus.DISABLED)   // <-- 버그 수정
              .updateUser(actorUserOid)
              .updateTime(DateUtil.currentTime())
              .build();
  }
  ```
  - 추가로 `remove`/`cleanupForOut`에서 호출 결과를 사용하는 모든 곳(`changedRelations`)이 의도대로 동작하는지 회귀 테스트 필수.
- **기대 효과**: 의미-구현 불일치 해소, 대표 부서 삭제 후 `orgYn="N"`/`itemStatus="ENABLED"`인 zombie row 잔존 문제 차단.

> **참고 (JPQL `invalidateCurrentRepresentativeDeptByUserOid`는 의도된 동작)**: `now-hr-persistence-jpa/.../repository/HrGroupUserJPARepository.java:30-33` 의 JPQL은 `u.orgYn = 'N', u.itemStatus = 'ENABLED'`로 설정하지만, 이 메서드의 의미는 "대표 부서 박탈"(`orgYn='Y' → 'N'`)이지 "관계 무효화"가 아니다. itemStatus를 ENABLED로 유지하는 것은 의도된 동작이므로 HR-CS-04의 수정 대상이 아니다.

---

### [HR-CS-05] `DefaultHrGroupUserService.cleanupForOut` 365-384 — `for` 루프 + `repository.list()` 패턴

- **심각도**: 🔴 High (성능 + 가독성 + 잠재적 트랜잭션 결함)
- **대상**: `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupUserService.java:365-384`
- **현재 문제**:
  - `@Transactional` 메서드 안에서 `for (HrGroupUser.DTO relation : repository.list(sp))` 패턴으로 1-row-씩 `repository.edit` 호출 → N+1.
  - 각 `edit`은 `@Transactional`로 표시되지 않은 adapter의 `edit`이므로, 외부 트랜잭션 의존 (self-invocation은 아니지만 LAZY-Loading 위험).
  - 동일 패턴이 `validateNoPeriodOverlap` 128-155에도 존재.
- **개선 코드**:
  ```java
  @Override
  @Transactional
  public List<HrGroupUser.DTO> cleanupForOut(String userOid, Long outTime, String updateUser) {
      SearchParam sp = SearchParam.builder()
              .addColumn("userOid", userOid)
              .addColumn("orgYn", CmConst.NO)
              .addColumn("itemStatus", CmConst.ItemStatus.ENABLED)
              .build();
      
      // 1회 조회 + 메모리 분기 + 벌크 update (불필요한 row 단위 select 제거)
      List<HrGroupUser.DTO> relations = repository.list(sp);
      List<HrGroupUser.DTO> toTerminate = relations.stream()
              .filter(r -> isStartedAt(r, outTime))
              .toList();
      List<HrGroupUser.DTO> toInvalidate = relations.stream()
              .filter(r -> isFutureReservedAt(r, outTime))
              .toList();
      
      if (!toTerminate.isEmpty()) {
          repository.bulkTerminateAdditionalGroup(toTerminate, outTime, updateUser);
      }
      if (!toInvalidate.isEmpty()) {
          repository.bulkInvalidateAdditionalGroup(toInvalidate, updateUser);
      }
      
      // 이벤트 발행은 그대로 (도메인 이벤트 의미 보존)
      toInvalidate.forEach(r -> publishFutureReservedRelationInvalidatedEvent(r, r, updateUser, outTime));
      
      return Stream.concat(toTerminate.stream(), toInvalidate.stream()).toList();
  }
  ```
  - 추가로 `HrGroupUserJPARepository`에 `@Modifying @Query` 기반 bulk update 메서드 추가.
- **기대 효과**: N+1 제거, 트랜잭션 내에서 row 단위 lock 점유 시간 단축, 가독성 향상 (단일 stream 파이프라인).

---

## 🟡 Medium

### [HR-CS-06] 모든 이벤트 리스너 — `if (eventType.equals(...)) else if ...` 4중 분기

- **심각도**: 🟡 Medium
- **대상**:
  - `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/event/HrUserEventListener.java:42-54`
  - `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/event/HrGroupEventListener.java:50-65`
  - `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/event/HrGroupUserEventListener.java:27-32`
  - `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/event/HrGroupMetaEventListener.java:50-57`
  - `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/event/HrUserMetaEventListener.java:34-42`
- **현재 문제**: 모든 리스너의 `on(Event event)` 메서드가 4-5개의 `if (Xxx.Event.ADD.equals(event.getEventType()))` 분기로 구성. Java 14+의 `switch (event.getEventType())` 또는 Java 17의 `switch` 표현식으로 단순화 가능.
- **개선 코드**:
  ```java
  @Override
  @Async
  @Transactional(propagation = Propagation.REQUIRES_NEW)
  @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
  public void on(HrGroup.Event event) {
      switch (event.getEventType()) {
          case HrGroup.Event.ADD -> onAdded(event);
          case HrGroup.Event.EDIT -> onEdited(event);
          case HrGroup.Event.REMOVE -> onRemoved(event);
          case HrGroup.Event.PATH_CHANGE -> onPathChanged(event);
          case HrGroup.Event.USE_YN_CHANGE -> onUseChanged(event);
          default -> log.debug("Unhandled event type: {}", event.getEventType());
      }
  }
  ```
- **기대 효과**: 4-5중 분기 → 단일 switch, 정적 분석으로 미처리 case 검출 가능, default 명시로 silent miss 차단.

---

### [HR-CS-07] `DefaultHrGroupInterService.listGroupType` — 두 메서드 본문 중복

- **심각도**: 🟡 Medium
- **대상**: `now-hr/now-hr-inter-default/src/main/java/com/nowone/hr/inter/impl/DefaultHrGroupInterService.java:104-141`
- **현재 문제**: `listDept`/`listVuGroup`이 각각 `listGroupType(compOid, "DEPT", ...)`/`listGroupType(compOid, "VG", ...)` 호출. **본문은 한 메서드인데 groupType/cacheId 문자열을 매번 인자로 전달** — enum으로 추출 가능.
- **개선 코드**:
  ```java
  @Override
  public List<HrGroup.DTO> listDept(String compOid) {
      return listGroupType(compOid, GroupType.DEPT);
  }
  
  @Override
  public List<HrGroup.DTO> listVuGroup(String compOid) {
      return listGroupType(compOid, GroupType.VG);
  }
  
  protected List<HrGroup.DTO> listGroupType(String compOid, GroupType type) {
      String cacheId = switch (type) {
          case DEPT -> HrCacheKeys.deptList(compOid);
          case VG -> HrCacheKeys.vugroupList(compOid);
      };
      // ... cache logic
  }
  ```
- **기대 효과**: 문자열 `"DEPT"`/`"VG"` 2회 → enum 1회, 캐시 키 명명 오류 차단 (HR-PF-02와 연동).

---

### [HR-CS-08] `DefaultHrGroupUserGqlService.processList` — for-loop + `new ArrayList<>(size)`

- **심각도**: 🟡 Medium
- **대상**: `now-hr/now-hr-graphql-service-default/src/main/java/com/nowone/hr/graphql/service/impl/DefaultHrGroupUserGqlService.java:70-83`
- **현재 문제**:
  ```java
  List<HrGroupUser.DTO> processedList = new ArrayList<>(list.size());
  for (HrGroupUser.DTO dto : list) {
      processedList.add(processDTO(dto, jobMap));
  }
  return processedList;
  ```
  Functional style을 사용하지 않음. 또한 `processDTO` 안에서 `if (jobOid != null) { ... dtoBuilder.build(); }` — `jobOid`가 null이면 builder를 새로 만들지 않아도 되므로 분기 자체를 단순화 가능.
- **개선 코드**:
  ```java
  protected List<HrGroupUser.DTO> processList(List<HrGroupUser.DTO> list) {
      if (list == null || list.isEmpty()) return list;
      Map<String, String> jobMap = shareModelService.getCodeMap("JOB");
      return list.stream().map(d -> processDTO(d, jobMap)).toList();
  }
  
  protected HrGroupUser.DTO processDTO(HrGroupUser.DTO dto, Map<String, String> jobMap) {
      if (dto == null || dto.getJobOid() == null) return dto;
      return dto.toBuilder().jobName(jobMap.get(dto.getJobOid())).build();
  }
  ```
- **기대 효과**: 13줄 → 4줄, `Stream.toList()` (JDK 16+) 불변 리스트, 의도 명확.

---

### [HR-CS-09] `DefaultHrUserGqlService.processDTO` — 3중 if 분기

- **심각도**: 🟡 Medium
- **대상**: `now-hr/now-hr-graphql-service-default/src/main/java/com/nowone/hr/graphql/service/impl/DefaultHrUserGqlService.java:37-75`
- **현재 문제**: `if (positionOid != null || gradeOid != null || dutyOid != null)` 외부 분기 + 내부 3개 if. **3번의 `shareModelService.getCodeMap(...)` 호출이 분기 안에 있어 외부 분기에서 가드를 걸었음에도 내부에서 항상 3회 호출될 위험** (코드를 다시 보면 외부 분기가 있으니 1회만 호출되긴 함, 의도가 불명확).
- **개선 코드**:
  ```java
  protected HrUser.DTO processDTO(HrUser.DTO dto) {
      if (dto == null) return null;
      
      HrUser.DTO.DTOBuilder b = null;
      b = applyIfPresent(b, dto, HrUser.DTO::getPositionOid, "POSITION", HrUser.DTO.DTOBuilder::positionName);
      b = applyIfPresent(b, dto, HrUser.DTO::getGradeOid,     "GRADE",    HrUser.DTO.DTOBuilder::gradeName);
      b = applyIfPresent(b, dto, HrUser.DTO::getDutyOid,      "DUTY",     HrUser.DTO.DTOBuilder::dutyName);
      return b == null ? dto : b.build();
  }
  
  private <V> HrUser.DTO.DTOBuilder applyIfPresent(
          HrUser.DTO.DTOBuilder b, HrUser.DTO dto,
          Function<HrUser.DTO, String> getter, String codeType,
          BiConsumer<HrUser.DTO.DTOBuilder, String> setter) {
      String oid = getter.apply(dto);
      if (oid == null) return b;
      if (b == null) b = dto.toBuilder();
      setter.accept(b, shareModelService.getCodeMap(codeType).get(oid));
      return b;
  }
  ```
- **기대 효과**: 3중 분기 → 1줄, getCodeMap 호출이 실제로 필요할 때만 발생 (현재 코드도 1회만 호출되지만 의도가 더 명확), `Builder` 패턴 활용.

---

### [HR-CS-10] `DefaultHrGroupInterService.listGroupUser` — 동일 메서드 2개 오버로드, `for` 루프 본문 중복

- **심각도**: 🟡 Medium
- **대상**: `now-hr/now-hr-inter-default/src/main/java/com/nowone/hr/inter/impl/DefaultHrGroupInterService.java:144-184`
- **현재 문제**:
  - `listGroupUser(String, String)`과 `listGroupUser(String, List<String>)` 두 오버로드가 `List<String> userOidList = new ArrayList<>(...); for(...) userOidList.add(...); return userOidList;` 본문을 100% 중복.
  - `listNames` (200-203)도 `for (HrGroup.DTO dto : list) map.put(...)` — `Collectors.toMap` 가능.
- **개선 코드**:
  ```java
  @Override
  public List<String> listGroupUser(String compOId, String groupOid) {
      SearchParam sp = SearchParam.builder()
              .isAll(true)
              .addColumn("compOId", compOId)
              .addColumn("groupOid", groupOid)
              .addColumn("itemStatus", CmConst.ItemStatus.ENABLED)
              .build();
      return extractUserOids(hrGroupUserService.list(sp));
  }
  
  @Override
  public List<String> listGroupUser(String compOId, List<String> groupOidList) {
      if (groupOidList == null || groupOidList.isEmpty()) return List.of();
      SearchParam sp = SearchParam.builder()
              .isAll(true)
              .addColumn("compOId", compOId)
              .addColumn("groupOid", SearchParam.toStr(groupOidList), OpType.IN)
              .addColumn("itemStatus", CmConst.ItemStatus.ENABLED)
              .build();
      return extractUserOids(hrGroupUserService.list(sp));
  }
  
  private static List<String> extractUserOids(List<HrGroupUser.DTO> list) {
      return list.stream().map(HrGroupUser.DTO::getUserOid).toList();
  }
  
  @Override
  public Map<String, String> listNames(List<String> oidList) {
      SearchParam sp = SearchParam.builder()
              .addColumn("oid", SearchParam.toStr(oidList), OpType.IN)
              .build();
      return hrGroupService.list(sp).stream()
              .collect(Collectors.toMap(HrGroup.DTO::getOid, HrGroup.DTO::getGroupName, (a, b) -> a));
  }
  ```
- **기대 효과**: 2개 오버로드 본문 중복 제거, `for` 루프 → Stream, `Collectors.toMap` 활용.

---

### [HR-CS-11] `DefaultHrGroupUserService.normalizeAddPeriod` — 가독성 + Dead Local Variable

- **심각도**: 🟡 Medium
- **대상**: `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupUserService.java:87-114`
- **현재 문제**:
  - `Long startTime = dto.getStartTime();` (line 96) 후 **실제로는 builder 경로에서만 사용되지 않음** — 변수 할당만 하고 4개 분기 중 어디에서도 read되지 않음 (dead local).
  - `dto.getEndTime()` null일 때 NPE (HR-EX-05).
  - 4개 분기 (`orgYn=Y` / `orgYn=N` + endTime null / `orgYn=N` + endTime 있음 / else)가 중첩 if + early return으로 분기.
- **개선 코드**:
  ```java
  protected HrGroupUser.DTO normalizeAddPeriod(HrGroupUser.DTO dto) {
      long curTime = DateUtil.currentTime();
      HrGroupUser.DTO.DTOBuilder b = dto.toBuilder();
      
      // joinTime이 없거나 0이면 현재 시각으로
      if (dto.getJoinTime() == null || dto.getJoinTime() == CmConst.Date.START_TIME) {
          b.joinTime(curTime);
      }
      
      // 대표 부서 관계(DEPT) → 영구 범위
      if (CmConst.YES.equals(dto.getOrgYn())) {
          return b.startTime(CmConst.Date.START_TIME)
                  .endTime(CmConst.Date.END_TIME)
                  .build();
      }
      
      // 일반 부서 관계(N) → endTime 없으면 영구, 있으면 그대로
      Long endTime = dto.getEndTime();
      if (endTime == null || endTime.equals(CmConst.Date.START_TIME)) {
          b.endTime(CmConst.Date.END_TIME);
      }
      return b.build();
  }
  ```
- **기대 효과**: dead local `startTime` 제거, null-safe, 분기 의도 명확.

---

### [HR-CS-12] `HrUserJPAdapterRepository` — 오타 변수 `userEamil`/`personalEamil` (4건)

- **심각도**: 🟡 Medium
- **대상**: `now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/HrUserJPAdapterRepository.java:244, 247, 252, 255, 273, 281`
- **현재 문제**: 변수명 `userEamil` (a-m-i-l 아닌 a-i-m-l) / `personalEamil` 오타 4건. 컴파일은 통과하지만 검색·디버깅 시 발견하기 어려움. 신규 개발자가 `userEmail`로 검색하면 못 찾을 수 있음.
- **개선 코드**:
  ```java
  String userEmail = entity.getUserEmail();
  String userEmailEnc = null;
  if (isOrigin && StringCheck.isNotEmpty(entity.getUserEmailEnc())) {
      userEmail = decryptData(entity.getUserEmailEnc());
  } else if (!isOrigin) {
      userEmailEnc = entity.getUserEmailEnc();
  }
  // ...
  return HrUser.DTO.builder()
          .userEmail(userEmail)
          .userEmailEnc(userEmailEnc)
          // ...
          ;
  ```
- **기대 효과**: 4건의 오타 변수 식별자 정리, 검색·리팩토링 도구 정확성 향상.

---

### [HR-CS-13] `DefaultHrUserStatusService.resign` — 의미 불명확한 early return

- **심각도**: 🟡 Medium
- **대상**: `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrUserStatusService.java:135-145`
- **현재 문제**:
  - `resign` 메서드는 사용자 퇴사 처리. `dto == null`인 경우(사용자 부재) NPE (HR-EX-03).
  - `UserStatusType.OUT.isEquals(dto.getUserStatus())`인 경우 **silent return** — 호출자는 결과를 알 수 없음. 이미 OUT인지, 정상 처리됐는지 구분 불가.
  - `hrGroupUserService.cleanupForOut(...)`은 void 반환. **사용자 본인의 status 변경은 누락** — `addStatusEvent` 같은 후속 작업이 필요한데 호출되지 않음.
- **개선 코드**:
  ```java
  @Override
  @Transactional
  public void resign(String userOid, String updateUser) {
      HrUser.DTO dto = repository.get(userOid);
      if (dto == null) {
          throw new CmException("userNotFound", CmErrorCode.DATA_NOT_FOUND, new String[] {userOid});
      }
      if (UserStatusType.OUT.isEquals(dto.getUserStatus())) {
          return; // idempotent
      }
      // 1) 그룹 관계 무효화
      hrGroupUserService.cleanupForOut(userOid, DateUtil.currentTime(), updateUser);
      // 2) 사용자 상태 OUT으로 변경
      HrUser.DTO outDTO = dto.toBuilder()
              .userStatus(UserStatusType.OUT.name())
              .updateUser(updateUser)
              .build();
      repository.edit(outDTO);
  }
  ```
- **기대 효과**: idempotent 동작 명시, 사용자 status 갱신 누락 해소, null 시 명시적 예외.

---

### [HR-CS-14] `HrGroupJPAdapterRepository.lockByOid` — lock 결과 미사용

- **심각도**: 🟡 Medium
- **대상**: `now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/HrGroupJPAdapterRepository.java:302-305`
- **현재 문제**:
  ```java
  @Override
  public void lockByOid(String oid) {
      jpaRepository.findByOidForUpdate(oid);  // Optional 사용 안 함
  }
  ```
  JPQL `@Lock(PESSIMISTIC_WRITE)` + `SELECT`를 호출하여 락을 잡지만, **Optional 결과를 사용하지 않음**. 부재 시 잠금 실패가 silently ignore됨. 의도(lock 획득 후 트랜잭션 내 사용)라면 lock 결과 검증 필요.
- **개선 코드**:
  ```java
  @Override
  public void lockByOid(String oid) {
      if (oid == null) return;
      jpaRepository.findByOidForUpdate(oid)
              .orElseThrow(() -> new CmException("groupNotFound", CmErrorCode.DATA_NOT_FOUND, new String[] {oid}));
  }
  ```
  - 또는 의도가 "없어도 OK"라면 메서드명을 `tryLockByOid`로 변경하고 Optional return.
- **기대 효과**: 잠금 대상 부재 시 silent miss 차단, 도메인 예외로 일관성 유지.

---

## 🔵 Low

### [HR-CS-15] `// @Slf4j` 데드 주석 — 5개 파일

- **심각도**: 🔵 Low
- **대상**:
  - `now-hr/now-hr-persistence-jpa/.../HrGroupMetaJPAdapterRepository.java:28`
  - `now-hr/now-hr-persistence-jpa/.../HrUserMetaJPAdapterRepository.java:28`
  - `now-hr/now-hr-persistence-jpa/.../HrGroupUserJPAdapterRepository.java:38`
  - `now-hr/now-hr-persistence-jpa/.../HrGroupJPAdapterRepository.java:30`
  - `now-hr/now-hr-persistence-jpa/.../HrUserJPAdapterRepository.java:40`
- **현재 문제**: 주석 처리된 `@Slf4j`가 그대로 남아 있어 "필요해서 주석 처리한 것"인지 "잔존한 dead code"인지 모호. Lombok `@Slf4j` 활성화 시 자동으로 `log` 필드가 만들어지지만, dead 상태가 유지.
- **개선 코드**: 주석 5개 모두 삭제. 추후 로깅이 필요하면 그 시점에 추가.

---

### [HR-CS-16] `// @Autowired` 데드 주석 — 4개 파일

- **심각도**: 🔵 Low
- **대상**:
  - `now-hr/now-hr-persistence-jpa/.../HrGroupMetaJPAdapterRepository.java:33`
  - `now-hr/now-hr-persistence-jpa/.../HrUserMetaJPAdapterRepository.java:33`
  - `now-hr/now-hr-persistence-jpa/.../HrGroupUserJPAdapterRepository.java:43`
  - `now-hr/now-hr-persistence-jpa/.../HrGroupJPAdapterRepository.java:35`
- **현재 문제**: `@Autowired`는 생성자 주입 이전 시대의 잔재. 모든 클래스가 이미 생성자 주입을 사용하므로 불필요.
- **개선 코드**: 4개 주석 모두 삭제.

---

### [HR-CS-17] `? true : false` 삼항식 — 4건

- **심각도**: 🔵 Low
- **대상**:
  - `now-hr/now-hr-persistence-rest-controller/.../HrUserRestRepositoryController.java:151` (`CmConst.YES.equals(...) ? true : false`)
  - `now-hr/now-hr-service-default/.../DefaultHrGroupUserService.java:78` (`return this.count(sp) > 0 ? true : false;`)
  - `now-hr/now-hr-graphql-service-default-controller/.../HrUserQueryGqlController.java:87, 98` (`(isOrigin != null) ? isOrigin : false`)
- **현재 문제**: 불필요한 삼항식. `boolean`을 직접 반환 가능.
- **개선 코드**:
  ```java
  // Before
  return this.count(sp) > 0 ? true : false;
  boolean isOriginValue = (isOrigin != null) ? isOrigin : false;
  boolean isOrigin = CmConst.YES.equals(request.getParam("isOrigin")) ? true : false;
  
  // After
  return this.count(sp) > 0;
  boolean isOriginValue = isOrigin != null && isOrigin;
  boolean isOrigin = CmConst.YES.equals(request.getParam("isOrigin"));
  ```

---

### [HR-CS-18] 주석 한글 오타 — "원보" → "원본"

- **심각도**: 🔵 Low
- **대상**: `now-hr/now-hr-persistence-jpa/.../HrUserJPAdapterRepository.java:230`
- **현재 문제**: `// 원보 데이터 필요` → "원본"이 정확한 표기.
- **개선 코드**: 주석을 `// 원본 데이터 필요`로 수정.

---

## 영역별 finding 요약

| 영역 | 위치 | High | Medium | Low |
|---|---|---:|---:|---:|
| JPA Adapter Repository | `now-hr-persistence-jpa` | 3 | 1 | 3 |
| Service Default | `now-hr-service-default` | 2 | 4 | 0 |
| Event Listener | `now-hr-service-default` | 1 | 1 | 0 |
| Inter Default | `now-hr-inter-default` | 0 | 2 | 0 |
| GraphQL Service Default | `now-hr-graphql-service-default` | 0 | 1 | 0 |
| REST Controller | `now-hr-persistence-rest-controller` | 0 | 0 | 1 |

---

## 권장 작업 순서

1. **즉시 (P0)**: HR-BUG-01 (별도 문서) + HR-CS-04 (의미 반전)
2. **단기 (P1)**: HR-CS-01, 02, 03, 05 (boilerplate + 중복 + 성능 N+1)
3. **중기 (P2)**: HR-CS-06 ~ 14 (switch, stream, 오타, 가드)
4. **정리 (P3)**: HR-CS-15 ~ 18 (dead 주석, 삼항식, 오타)
