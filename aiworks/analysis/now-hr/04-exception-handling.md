# now-hr 예외 처리 & Null 안전성 분석

## 분석 메타

| 항목 | 값 |
|---|---|
| 분석 일자 | 2026-10-12 |
| 대상 루트 | `now-msa/now-hr` |
| 분석 대상 파일 수 | **93** Java 파일 (운영 소스) |
| 총 finding 수 | **11** |
| 심각도 분포 | 🔴 High **4** / 🟡 Medium **4** / 🔵 Low **3** |
| 분석 방식 | 정적 소스 검토 (`read`/`grep`/`ast_grep_search`) |

**분석 범위 (제외 경로):** `**/build/`, `**/bin/`, `**/src/test/**`

---

## 🔴 High

### [HR-EX-01] 4개 REST Controller — `catch (Exception e) { processError(e); }` 무차별 패턴

- **심각도**: 🔴 High
- **대상**:
  - `now-hr/now-hr-persistence-rest-controller/.../HrGroupUserRestRepositoryController.java:144-149, 159-165`
  - `now-hr/now-hr-persistence-rest-controller/.../HrUserRestRepositoryController.java:135-141, 153-159`
- **현재 문제**:
  ```java
  @PostMapping(value = "/rs_repository/deptUserCountHrGroupUser")
  public ResponseEntity<CmmDTO.Response<List<KeyValueDTO<Long>>>> deptUserCountHrHrGroupUserr(...) {
      String groupType = request.getParam("groupType");
      CmmDTO.Response<List<KeyValueDTO<Long>>> respResult = null;
      try {
          List<KeyValueDTO<Long>> result = repository.getUserCount(groupType);
          respResult = new CmmDTO.Response<List<KeyValueDTO<Long>>>(result);
      } catch (Exception e) {
          respResult = processError(e);   // ← 모든 예외를 동일한 envelope으로 swallowing
      }
      return ResponseEntity.ok(respResult);
  }
  ```
  - `processError(e)`는 `AbstractRepositoryRestController`의 protected 메서드. 내부 구현이 `CmException`/`RuntimeException`/`Exception`을 모두 동일한 envelope에 패킹.
  - **문제점**:
    1. **로그 누락**: catch 블록에서 `log.error(e.getMessage(), e)` 같은 로깅이 없음. 운영에서 장애 추적 불가.
    2. **타입 구분 없음**: `CmException`(도메인 검증), `IllegalArgumentException`(잘못된 인자), `RuntimeException`(시스템 오류), `Throwable`(심각)이 모두 동일하게 처리되어 클라이언트/모니터링에서 구분 불가.
    3. **HTTP 200 + body에 error**: `ResponseEntity.ok(respResult)`로 항상 200을 반환. 클라이언트 입장에서 `success`처럼 보이지만 body 안에는 error.
    4. **타입 안전한 응답**: `respResult` 변수가 `null`로 시작하고 catch에서 할당. `processError`가 null을 반환할 경우 NPE.
- **개선 코드**:
  ```java
  @PostMapping(value = "/rs_repository/deptUserCountHrGroupUser")
  public ResponseEntity<CmmDTO.Response<List<KeyValueDTO<Long>>>> deptUserCountHrGroupUser(
          @RequestBody CmmDTO.Request<HrGroupUser.Input> request) {
      String groupType = request.getParam("groupType");
      CmmDTO.Response<List<KeyValueDTO<Long>>> respResult;
      try {
          List<KeyValueDTO<Long>> result = repository.getUserCount(groupType);
          respResult = CmmDTO.Response.success(result);
      } catch (CmException e) {
          log.warn("[hr-group-user] domain validation failed: groupType={}, code={}", groupType, e.getErrorCode(), e);
          respResult = CmmDTO.Response.failure(e.getErrorCode(), e.getMessage());
      } catch (DataAccessException e) {
          log.error("[hr-group-user] data access failed: groupType={}", groupType, e);
          respResult = CmmDTO.Response.failure("DATA_ACCESS_ERROR", "데이터 조회에 실패했습니다.");
      } catch (Exception e) {
          log.error("[hr-group-user] unexpected error: groupType={}", groupType, e);
          respResult = CmmDTO.Response.failure("INTERNAL_ERROR", "일시적인 오류가 발생했습니다.");
      }
      return ResponseEntity.ok(respResult);
  }
  ```
  - 추가로 `@RestControllerAdvice`의 `GlobalRestExceptionHandler`에서 catch하지 못한 예외는 HTTP 500으로 자동 처리되도록 한다.
- **기대 효과**: 도메인/데이터/시스템 오류 구분, 로깅 강화, 클라이언트 디버깅 가능.

---

### [HR-EX-02] `DefaultHrGroupUserService.remove` — `dto`/`oid` null 가드 부재 + `invalidateRelation` 의미 반전 + repository 결과 null 가능성

- **심각도**: 🔴 High
- **대상**: `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupUserService.java:339-352`
- **현재 문제**:
  ```java
  @Override
  @Transactional
  public HrGroupUser.DTO remove(HrGroupUser.DTO dto) {
      String oid = dto.getOid();              // ← dto == null이면 NPE
      String updateUser = dto.getUpdateUser(); // ← dto == null이면 NPE

      HrGroupUser.DTO groupUser = repository.get(oid);
      validateExistingRelation(groupUser, oid);   // groupUser == null이면 throw

      HrGroupUser.DTO invalidatedRelation = repository.edit(invalidateRelation(groupUser, updateUser));
      if (isCurrentRepresentativeDept(groupUser)) {
          publishRepresentativeDeptChangeEvent(groupUser, invalidatedRelation, updateUser, "REMOVE", null);
      }
      return invalidatedRelation;
  }
  ```
  - `dto == null`이거나 `dto.getOid() == null`인 경우 line 84-85에서 NPE. 외부 호출자가 잘못된 인자를 전달하면 silent NPE.
  - `invalidateRelation` 메서드는 `itemStatus = ENABLED`로 설정 (HR-CS-04 의미 반전 버그, 별도 문서).
  - `repository.edit(...)`가 null을 반환할 가능성 (rare, but possible) — `invalidatedRelation` null이면 `return null`이 되고 호출자는 silently null을 받음.
  - **참고**: `eventPublisher` 가드는 line 92에서 호출되는 `publishRepresentativeDeptChangeEvent` 메서드 내부 (line 185)에서 처리되므로 OK.
- **개선 코드**:
  ```java
  @Override
  @Transactional
  public HrGroupUser.DTO remove(HrGroupUser.DTO dto) {
      String oid = dto == null ? null : dto.getOid();
      if (oid == null) {
          throw new CmException("oid", CmErrorCode.DATA_VALIDATE_ERROR, new String[] { "null" });
      }
      String updateUser = dto.getUpdateUser();

      HrGroupUser.DTO groupUser = repository.get(oid);
      validateExistingRelation(groupUser, oid);

      HrGroupUser.DTO invalidatedRelation = repository.edit(invalidateRelation(groupUser, updateUser));
      if (invalidatedRelation == null) {
          throw new CmException("removeFailed", CmErrorCode.DATA_NOT_FOUND, new String[] { oid });
      }
      if (isCurrentRepresentativeDept(groupUser)) {
          publishRepresentativeDeptChangeEvent(groupUser, invalidatedRelation, updateUser, "REMOVE", null);
      }
      return invalidatedRelation;
  }
  ```
- **기대 효과**: null 가드 일관화, repository 결과 null 시 명시적 예외.

---

### [HR-EX-03] `DefaultHrUserStatusService.resign` — `dto == null` NPE

- **심각도**: 🔴 High
- **대상**: `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrUserStatusService.java:135-145`
- **현재 문제**:
  ```java
  @Override
  public void resign(String userOid, String updateUser) {
      HrUser.DTO dto = repository.get(userOid);
      if (UserStatusType.OUT.isEquals(dto.getUserStatus())) {  // ← dto == null이면 NPE
          return;
      }
      hrGroupUserService.cleanupForOut(userOid, DateUtil.currentTime(), updateUser);
  }
  ```
  - `repository.get(userOid)`이 null 반환 시 line 139 NPE. 
  - 또한 `void` 반환으로 호출자가 결과를 알 수 없음 (HR-CS-13 참조).
  - 사용자 본인의 status를 OUT으로 변경하는 로직이 누락.
- **개선 코드**:
  ```java
  @Override
  @Transactional
  public void resign(String userOid, String updateUser) {
      if (userOid == null) {
          throw new CmException("userOid", CmErrorCode.DATA_VALIDATE_ERROR, new String[] { "null" });
      }
      HrUser.DTO dto = repository.get(userOid);
      if (dto == null) {
          throw new CmException("userNotFound", CmErrorCode.DATA_NOT_FOUND, new String[] { userOid });
      }
      if (UserStatusType.OUT.isEquals(dto.getUserStatus())) {
          return; // idempotent
      }
      // 1) 그룹 관계 종료
      hrGroupUserService.cleanupForOut(userOid, DateUtil.currentTime(), updateUser);
      // 2) 사용자 본인의 status를 OUT으로
      HrUser.DTO outDTO = dto.toBuilder()
              .userStatus(UserStatusType.OUT.name())
              .updateUser(updateUser)
              .build();
      repository.edit(outDTO);
  }
  ```
- **기대 효과**: null 가드, 사용자 status 갱신 누락 해소, idempotent 동작 명시.

---

### [HR-EX-04] `DefaultHrUserStatusService.confirmAdmission` — `beforeDTO == null` NPE

- **심각도**: 🔴 High
- **대상**: `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrUserStatusService.java:81-133`
- **현재 문제**:
  ```java
  @Override
  @Transactional
  public HrUser.DTO confirmAdmission(String userOid, String payloadDeptOid, String updateUser) {
      HrUser.DTO beforeDTO = repository.get(userOid);
      String plannedDeptOid = getPlannedDeptOid(userOid);
      boolean contractor = beforeDTO != null && UserDivisionType.CONTRACTOR.isEquals(beforeDTO.getDivision());
      // ↑ beforeDTO == null이면 contractor = false → contractor는 안전
      // ...
      HrUser.DTO activeDTO = beforeDTO.toBuilder()...   // ← beforeDTO == null이면 NPE
  ```
  - `beforeDTO.toBuilder()` (line 109)에서 NPE. `contractor` 변수가 null safe이지만 이후 코드에서 NPE.
- **개선 코드**:
  ```java
  @Override
  @Transactional
  public HrUser.DTO confirmAdmission(String userOid, String payloadDeptOid, String updateUser) {
      if (userOid == null) {
          throw new CmException("userOid", CmErrorCode.DATA_VALIDATE_ERROR, new String[] { "null" });
      }
      HrUser.DTO beforeDTO = repository.get(userOid);
      if (beforeDTO == null) {
          throw new CmException("userNotFound", CmErrorCode.DATA_NOT_FOUND, new String[] { userOid });
      }
      // ... 이하 동일
  }
  ```
- **기대 효과**: null 가드, 도메인 명확화.

---

## 🟡 Medium

### [HR-EX-05] `DefaultHrGroupUserService.normalizeAddPeriod` — `dto.getEndTime()` null NPE

- **심각도**: 🟡 Medium
- **대상**: `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupUserService.java:87-114`
- **현재 문제**:
  ```java
  protected HrGroupUser.DTO normalizeAddPeriod(HrGroupUser.DTO dto) {
      HrGroupUser.DTO.DTOBuilder builder = dto.toBuilder();
      long curTime = DateUtil.currentTime();

      if (dto.getJoinTime() == null || dto.getEndTime().equals(CmConst.Date.START_TIME)) {
          //                                     ^^^^^^^^^^^^^^^^^^^^^^^ dto.getEndTime() null이면 NPE
          builder.joinTime(curTime);
      }
      // ...
  }
  ```
  - `dto.getEndTime()`이 null이면 line 92에서 NPE. `orgYn="Y"`(대표 부서) 관계는 start_time/end_time이 모두 0이지만 null일 수도 있음 (DTO 직접 생성 시).
- **개선 코드**:
  ```java
  protected HrGroupUser.DTO normalizeAddPeriod(HrGroupUser.DTO dto) {
      HrGroupUser.DTO.DTOBuilder builder = dto.toBuilder();
      long curTime = DateUtil.currentTime();

      Long joinTime = dto.getJoinTime();
      Long endTime = dto.getEndTime();
      
      if (joinTime == null || Objects.equals(endTime, CmConst.Date.START_TIME)) {
          builder.joinTime(curTime);
      }
      // ... 이하 동일
  }
  ```
- **기대 효과**: null-safe NPE 차단.

---

### [HR-EX-06] `DefaultHrUserStatusService.removePlannedDept` — `dtoList.stream().forEach(hrUserMetaService::remove)` + null 가드

- **심각도**: 🟡 Medium
- **대상**: `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrUserStatusService.java:45-56`
- **현재 문제**:
  ```java
  protected void removePlannedDept(String userOid) {
      List<HrUserMeta.DTO> dtoList = hrUserMetaService.listUser(userOid);
      if (dtoList == null || dtoList.isEmpty()) {
          return;
      }
      dtoList.stream()
              .filter(meta -> HrConst.UserMeta.PLANNED_DEPT.equals(meta.getMetaType()))
              .forEach(hrUserMetaService::remove);
  }
  ```
  - `meta`가 null일 수 있는 경우(방어적 프로그래밍) NPE. 일반적으론 DTO list는 null이 아니지만, `listUser`가 빈 list 반환을 보장하지 않으면 NPE.
  - 또한 `forEach(hrUserMetaService::remove)`는 `hrUserMetaService.remove(meta)` 호출 → `@Transactional` 메서드이므로 자체 트랜잭션 시작. 매번 새 트랜잭션 (성능).
- **개선 코드**:
  ```java
  protected void removePlannedDept(String userOid) {
      List<HrUserMeta.DTO> dtoList = hrUserMetaService.listUser(userOid);
      if (dtoList == null || dtoList.isEmpty()) return;
      
      List<HrUserMeta.DTO> planned = dtoList.stream()
              .filter(Objects::nonNull)
              .filter(meta -> HrConst.UserMeta.PLANNED_DEPT.equals(meta.getMetaType()))
              .toList();
      
      if (planned.isEmpty()) return;
      hrUserMetaService.removeAll(planned);  // bulk 메서드
  }
  ```
  - 또는 그대로 두되 `Objects::nonNull` 가드만 추가.
- **기대 효과**: null 가드 + bulk 처리로 N+1 제거.

---

### [HR-EX-07] `DefaultHrGroupUserService.publishRepresentativeDeptChangeEvent` — `Map<String, Object> params` unchecked cast

- **심각도**: 🟡 Medium
- **대상**: `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupUserService.java:179-200`
- **현재 문제**:
  ```java
  protected void publishRepresentativeDeptChangeEvent(
          HrGroupUser.DTO previousRepresentativeDept,
          HrGroupUser.DTO savedRepresentativeDept,
          String actorUserOid,
          String sourceType,
          String changeReason) {
      if (eventPublisher == null || savedRepresentativeDept == null) {
          return;
      }
      String resolvedSourceType = StringCheck.isEmpty(sourceType, true) ? "SERVICE" : sourceType;
      java.util.Map<String, Object> params = new java.util.HashMap<>();
      params.put("actorUserOid", actorUserOid);
      params.put("sourceType", resolvedSourceType);
      params.put("changeReason", changeReason);

      eventPublisher.publish(new HrGroupUser.Event(
              HrGroupUser.Event.REPRESENTATIVE_DEPT_CHANGE,
              savedRepresentativeDept,
              previousRepresentativeDept,
              params));
  }
  ```
  - `params`는 `<String, Object>`로 어떤 값이든 받음. 리스너(HrGroupUserEventListener)에서 `event.getParams().get("actorUserOid")`로 가져올 때 형변환 + null 가능성.
  - 또한 `getEventType().equals(...)` 4중 분기 (HR-CS-06) 대신 Map params로 일반화하는 방향도 고려.
- **개선 코드**:
  ```java
  // 1) 타입 안전한 wrapper
  public record RepresentativeDeptChangeParams(
          String actorUserOid, String sourceType, String changeReason) {}
  
  protected void publishRepresentativeDeptChangeEvent(...) {
      // ...
      RepresentativeDeptChangeParams params = new RepresentativeDeptChangeParams(actorUserOid, sourceType, changeReason);
      eventPublisher.publish(new HrGroupUser.Event(
              HrGroupUser.Event.REPRESENTATIVE_DEPT_CHANGE,
              savedRepresentativeDept,
              previousRepresentativeDept,
              Map.of("params", params)));  // typed payload
  }
  ```
- **기대 효과**: 타입 안전성, 리스너 측에서 `instanceof RepresentativeDeptChangeParams` 검증 가능.

---

### [HR-EX-08] `DefaultHrGroupValidator.validateChangeUseYn` — `validateNoCurrentRepresentativeDeptInTree` 결과만 검증, 본 부서 자체는 검사 안 함

- **심각도**: 🟡 Medium
- **대상**: `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/validator/HrGroupValidator.java:44-47, 133-164`
- **현재 문제**:
  - `validateChangeUseYn` → `validateNotCurrentRepresentativeDept`(직속 부서만) + `validateNoCurrentRepresentativeDeptInTree`(트리 전체).
  - 그러나 `validateNoCurrentRepresentativeDeptInTree`에서 **자기 자신 부서는 제외하지 않음**. 즉, 본 부서에 대표 부서 관계가 있어도 tree 전체 검사로 cover되긴 함.
  - 단, **부서 자체가 use_yn 변경될 때 자기 자신의 `orgYn="Y"` 관계가 있는 경우는 `validateNotCurrentRepresentativeDept`로 잡힘** — 그러나 본 메서드 순서가 `validateNotCurrentRepresentativeDept(dto)` → `validateNoCurrentRepresentativeDeptInTree(dto)`로 **자기 자신 → 트리** 순이라 ok.
  - 잠재적 결함: `validateNoCurrentRepresentativeDeptInTree`의 `groupSp` 조건이 `fullPath` `LIKE_LAST`인데, `dto.getFullPath()`가 null이면 NPE 또는 잘못된 검색 결과.
- **개선 코드**:
  ```java
  private void validateNoCurrentRepresentativeDeptInTree(HrGroup.DTO dto) {
      if (!GroupType.DEPT.isEquals(dto.getGroupType())) return;
      if (dto.getFullPath() == null) return; // null guard
      
      // ... 이하 동일
  }
  ```
- **기대 효과**: null 가드.

---

## 🔵 Low

### [HR-EX-09] `DefaultHrGroupEventListener.addEventHistory` — `dto.getOid()` null 가능성 (REMOVE 이벤트는 dto null 가능)

- **심각도**: 🔵 Low
- **대상**: `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/event/HrGroupEventListener.java:88-117`
- **현재 문제**:
  ```java
  String targetType = event.getTargetType();
  String targetOid = dto.getOid();  // ← dto == null이면 NPE
  ```
  - REMOVE 이벤트는 보통 `dto`(after)를 null로 publish (이전 상태는 beforeDTO에 있음). 그러나 `addEventHistory`에서 `dto.getOid()` 호출 → NPE.
  - 다른 리스너(`HrGroupMetaEventListener:122-128`)는 `targetDTO = dto != null ? dto : beforeDTO`로 안전하게 처리.
- **개선 코드**:
  ```java
  protected void addEventHistory(HrGroup.Event event) {
      HrGroup.DTO beforeDTO = event.getBeforeDTO();
      HrGroup.DTO dto = event.getDto();
      
      // ... before, after
      
      HrGroup.DTO targetDTO = dto != null ? dto : beforeDTO;
      if (targetDTO == null || targetDTO.getOid() == null) {
          return; // 안전
      }
      String targetOid = targetDTO.getOid();
      // ...
  }
  ```
- **기대 효과**: NPE 차단.

---

### [HR-EX-10] `EventPublisher` 모든 `publish` 호출 — `event` null 가능성

- **심각도**: 🔵 Low
- **대상**: 모든 Service (7개)
- **현재 문제**: `eventPublisher.publish(event)` 호출 시 `event == null`이면 NPE (publisher 구현에 따라). **현재 코드에서는 모두 new Event()로 생성하므로 null 가능성은 낮지만, 향후 변경 시 안전망 부재**.
- **개선 코드**:
  - `EventPublisherSupport.publishIfPresent(event)` (HR-SP-09와 연동):
  ```java
  protected void publishEvent(AbstractEvent<?> event) {
      if (eventPublisher != null && event != null) {
          eventPublisher.publish(event);
      }
  }
  ```
- **기대 효과**: null 안전성 표준화.

---

### [HR-EX-11] `DefaultHrGroupService.remove` — `validateRemove` 실패 시 NPE 가능성

- **심각도**: 🔵 Low
- **대상**: `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupService.java:127-145`
- **현재 문제**:
  ```java
  @Override
  @Transactional
  public HrGroup.DTO remove(HrGroup.DTO dto) {
      HrGroup.DTO beforeDTO = get(dto.getOid());
      if (beforeDTO == null) {
          return null;
      }
      hrGroupValidator.validate(new ValidTarget<>(beforeDTO), "remove");  // type은 String
      // ...
  }
  ```
  - `"remove"`가 `String` (HR-SP-06 참조) — `ValidateType` enum으로 변경 권장.
  - `dto.getOid()` null일 가능성 — `get(null)`이 NPE 가능 (repository 구현에 따라). 가드 없음.
- **개선 코드**:
  ```java
  @Override
  @Transactional
  public HrGroup.DTO remove(HrGroup.DTO dto) {
      if (dto == null || dto.getOid() == null) {
          throw new CmException("oid", CmErrorCode.DATA_VALIDATE_ERROR, new String[] { "null" });
      }
      HrGroup.DTO beforeDTO = get(dto.getOid());
      if (beforeDTO == null) {
          return null; // 또는 예외
      }
      hrGroupValidator.validate(new ValidTarget<>(beforeDTO), ValidateType.REMOVE);
      // ...
  }
  ```
- **기대 효과**: null 가드, type 안전성.

---

## 영역별 finding 요약

| 영역 | 위치 | High | Medium | Low |
|---|---|---:|---:|---:|
| REST Controller | `now-hr-persistence-rest-controller` | 1 | 0 | 0 |
| Service Default | `now-hr-service-default` | 3 | 3 | 1 |
| Validator | `now-hr-service-default/validator` | 0 | 1 | 0 |
| Event Listener | `now-hr-service-default/event` | 0 | 0 | 1 |
| Common (EventPublisher) | (전체) | 0 | 0 | 1 |

---

## Null 안전성 매트릭스 (5개 핵심 Service)

| 클래스 / 메서드 | null 가드 위치 | 위험도 |
|---|---|---|
| `DefaultHrUserService.add` | `dto.getOid()` 빈값 가드 OK, `eventPublisher == null` OK | 🟢 Low |
| `DefaultHrUserService.edit` | `dto.getOid()` 빈값 가드 OK, `beforeDTO` 가능 | 🟡 Medium |
| `DefaultHrUserService.remove` | `beforeDTO == null` 시 null 반환 OK | 🟢 Low |
| `DefaultHrGroupService.add` | `dto.getParentOid()` null 가능 (root인 경우) | 🟢 Low (의도) |
| `DefaultHrGroupService.remove` | `dto.getOid()` null 가능 (가드 없음) | 🔵 Low |
| `DefaultHrGroupUserService.add` | `dto.getEndTime()` null NPE 가능 | 🟡 Medium (HR-EX-05) |
| `DefaultHrGroupUserService.remove` | `dto == null` 가드 없음 | 🔴 High (HR-EX-02) |
| `DefaultHrUserStatusService.confirmAdmission` | `beforeDTO == null` NPE | 🔴 High (HR-EX-04) |
| `DefaultHrUserStatusService.resign` | `dto == null` NPE | 🔴 High (HR-EX-03) |

---

## 모범 사례 (강점)

- ✅ 모든 검증 실패가 `CmException` + `CmErrorCode` enum으로 통일 (도메인 예외 일관성)
- ✅ 대부분의 DTO list 메서드가 `null || isEmpty()` 가드
- ✅ 트랜잭션 경계 + 도메인 예외 변환이 일관됨
- ✅ `@TransactionalEventListener(AFTER_COMMIT)` + `Propagation.REQUIRES_NEW`로 외부 트랜잭션과 격리

---

## 권장 작업 순서

1. **즉시 (P0)**: HR-EX-01 (REST Controller catch 분리 + 로깅) + HR-EX-02, 03, 04 (null 가드)
2. **단기 (P1)**: HR-EX-05, 06, 07, 08 (전반적 null/type-safe 강화)
3. **중기 (P2)**: HR-EX-09, 10, 11 (이벤트 null 가드 + Service 일관성)
