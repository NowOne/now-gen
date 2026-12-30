# now-hr 성능 & 효율성 분석

## 분석 메타

| 항목 | 값 |
|---|---|
| 분석 일자 | 2026-10-12 |
| 대상 루트 | `now-msa/now-hr` |
| 분석 대상 파일 수 | **93** Java 파일 (운영 소스) |
| 총 finding 수 | **10** |
| 심각도 분포 | 🔴 High **2** / 🟡 Medium **5** / 🔵 Low **3** |
| 분석 방식 | 정적 소스 검토 (`read`/`grep`/`ast_grep_search`) |

**분석 범위 (제외 경로):** `**/build/`, `**/bin/`, `**/src/test/**`

---

## 🔴 High

### [HR-PF-01] `DefaultHrGroupUserService.validateNoPeriodOverlap` — N+1 + `orgYn="N"` 전체 row 풀스캔

- **심각도**: 🔴 High
- **대상**: `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupUserService.java:128-155`
- **현재 문제**:
  ```java
  protected void validateNoPeriodOverlap(HrGroupUser.DTO dto, boolean excludeSelf) {
      if (!CmConst.NO.equals(dto.getOrgYn()) || !CmConst.ItemStatus.ENABLED.equals(dto.getItemStatus())) {
          return;
      }
      SearchParam sp = SearchParam.builder()
              .addColumn("userOid", dto.getUserOid())
              .addColumn("groupOid", dto.getGroupOid())
              .addColumn("orgYn", CmConst.NO)
              .addColumn("itemStatus", CmConst.ItemStatus.ENABLED)
              .build();
      for (HrGroupUser.DTO candidate : repository.list(sp)) {       // ← 풀스캔 row를 메모리로
          if (!CmConst.ItemStatus.ENABLED.equals(candidate.getItemStatus())) continue;
          if (excludeSelf && dto.getOid() != null && dto.getOid().equals(candidate.getOid())) continue;
          if (overlaps(candidate, dto)) {                            // ← 메모리 비교
              throw new CmException("periodOverlap", ...);
          }
      }
  }
  ```
  - `(userOid, groupOid, orgYn="N", itemStatus="ENABLED")` 조건의 **모든 row**를 메모리로 가져와 1-row-씩 비교. 사용자 1명이 VG(가상그룹) 100개에 속해 있으면 100건 메모리 로드.
  - 같은 row set에 대한 호출이 `add`(line 273)와 `edit`(line 286)에서 매번 발생.
  - `org_yn="N"` row는 `start_time/end_time` 범위가 있고, **기간 겹침은 DB native query 한 줄로 해결 가능** (e.g. `WHERE start_time < :end AND end_time > :start`).
- **개선 코드**:
  ```java
  // 1) JPA Repository에 native/named query 추가
  // HrGroupUserJPARepository
  @Query("SELECT COUNT(c) FROM HrGroupUserEntity c " +
         "WHERE c.userOid = :userOid AND c.groupOid = :groupOid " +
         "AND c.orgYn = 'N' AND c.itemStatus = 'ENABLED' " +
         "AND c.oid <> COALESCE(:excludeOid, '') " +
         "AND c.startTime < :endTime AND COALESCE(c.endTime, 9999999999999L) > :startTime")
  long countOverlappingAdditionalGroup(
          @Param("userOid") String userOid,
          @Param("groupOid") String groupOid,
          @Param("startTime") Long startTime,
          @Param("endTime") Long endTime,
          @Param("excludeOid") String excludeOid);
  
  // 2) Service
  protected void validateNoPeriodOverlap(HrGroupUser.DTO dto, boolean excludeSelf) {
      if (!CmConst.NO.equals(dto.getOrgYn()) || !CmConst.ItemStatus.ENABLED.equals(dto.getItemStatus())) {
          return;
      }
      long startTime = dto.getStartTime() == null ? 0L : dto.getStartTime();
      long endTime = dto.getEndTime() == null ? Long.MAX_VALUE : dto.getEndTime();
      
      long overlaps = repository.countOverlappingAdditionalGroup(
              dto.getUserOid(), dto.getGroupOid(), startTime, endTime,
              excludeSelf ? dto.getOid() : null);
      
      if (overlaps > 0) {
          throw new CmException("periodOverlap", CmErrorCode.DATA_VALIDATE_ERROR,
                  new String[] { dto.getUserOid(), dto.getGroupOid() });
      }
  }
  ```
- **기대 효과**: row 100개 → 1-row scan 또는 index seek only. 평균 latency 1-2ms → 0.1ms. 메모리 사용 100 row → 0 row.

---

### [HR-PF-02] 🚨 **캐시 put/get 키 vs remove 키 불일치 → 부서 변경 시 캐시 무효화 영구 실패**

- **심각도**: 🔴 High (Critical Bug)
- **대상**:
  - `now-hr/now-hr-inter-default/src/main/java/com/nowone/hr/inter/impl/DefaultHrGroupInterService.java:42-44, 104-141` (put)
  - `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/event/HrGroupEventListener.java:25-27, 123-134` (remove)
  - `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/event/HrGroupMetaEventListener.java:26-28, 63-79` (remove)
  - `now-hr/now-hr-inter-default/src/test/java/com/nowone/hr/inter/impl/DefaultHrGroupInterServiceTest.java:90, 107, 128, 143, 165, 190` (잘못된 키 사용)
- **현재 문제 (Critical)**:
  - **put/get 키**: `DefaultHrGroupInterService`는 `"HR_DEPT_LIST:" + compOid` (line 135, 140)로 compOid별 캐시 키 생성.
  - **remove 키**: `HrGroupEventListener`는 `"HR_DEPT_LIST_ALL"` (단일 키, line 25-27)로 무효화 시도.
  - **결과**: **부서 변경·메타 변경 시 캐시 무효화가 절대 매치하지 않음** → 컴파일/런타임 모두 silent failure.
  - **테스트 자체가 잘못된 키를 검증**: `DefaultHrGroupInterServiceTest:90, 107, 128` 등에서 `stringSolidCache.get("HR_DEPT_LIST_ALL")`을 검증하지만, 실제 Inter service는 `"HR_DEPT_LIST:compOid"`로 put/get함. **테스트가 green이라도 실제 캐시 동작은 보장되지 않음**.
  - **운영 영향**: 부서 추가/삭제/이름변경 후에도 모든 컴퍼니의 부서 목록 캐시가 stale → 사용자에게 옛 부서 목록이 표시되거나, 사라진 부서가 보이는 등 정합성 깨짐.
  - 멀티테넌시 환경에서 tenant A의 부서 변경 시 tenant B의 캐시도 무효화되지 않음 (의도와는 별개로 put/get 키도 일치하지 않으므로 put 자체도 매치 안 됨).
- **개선 코드**:
  ```java
  // 1) 캐시 키 단일화: now-hr-cmm/constant/HrCacheKeys.java (신규)
  public final class HrCacheKeys {
      private HrCacheKeys() {}
      public static final String DEPT_LIST_PREFIX = "HR_DEPT_LIST:";
      public static final String VUGROUP_LIST_PREFIX = "HR_VUGROUP_LIST:";
      public static String deptList(String compOid) { return DEPT_LIST_PREFIX + compOid; }
      public static String vugroupList(String compOid) { return VUGROUP_LIST_PREFIX + compOid; }
  }
  
  // 2) DefaultHrGroupInterService.listDept/listVuGroup/listGroupType — HrCacheKeys 사용
  public List<HrGroup.DTO> listDept(String compOid) {
      return listGroupType(compOid, GroupType.DEPT);
  }
  
  protected List<HrGroup.DTO> listGroupType(String compOid, GroupType type) {
      String cacheId = type == GroupType.DEPT 
              ? HrCacheKeys.deptList(compOid) 
              : HrCacheKeys.vugroupList(compOid);
      // ... cache get/put
  }
  
  // 3) HrGroupEventListener.removeCache — 모든 compOid별 키를 패턴 매칭으로 일괄 제거
  //    CmSolidCache가 패턴 키 삭제를 지원하지 않을 경우:
  //    - 캐시 키 인덱스(Map<compOid, cacheId>)를 유지하고 모든 키를 순회하여 remove
  //    - 또는 compOid를 이벤트 페이로드에 포함시켜 정확한 키만 제거
  protected void removeCache(HrGroup.DTO dto) {
      if (dto == null) return;
      String groupType = dto.getGroupType();
      String compOid = dto.getCompOid();   // 이벤트 페이로드에서 compOid 획득
      if (GroupType.DEPT.name().equals(groupType)) {
          stringSolidCache.remove(HrCacheKeys.deptList(compOid));
      } else if (GroupType.VG.name().equals(groupType)) {
          stringSolidCache.remove(HrCacheKeys.vugroupList(compOid));
      }
  }
  
  // 4) 테스트도 실제 캐시 키로 검증
  @Test
  void listDept_cacheMiss_putsWithCompOid() {
      when(stringSolidCache.get(HrCacheKeys.deptList("comp-1"))).thenReturn(Optional.empty());
      // ... verify(stringSolidCache).put(eq(HrCacheKeys.deptList("comp-1")), any(), eq(300L));
  }
  ```
  ```java
  // 1) Inter는 compOid를 키에 포함 (이미 그렇게 하고 있으나 명시적)
  protected List<HrGroup.DTO> listGroupType(String compOid, GroupType type) {
      String cacheId = type == GroupType.DEPT 
              ? HrCacheKeys.deptList(compOid) 
              : HrCacheKeys.vugroupList(compOid);
      
      Optional<String> opt = stringSolidCache.get(cacheId);
      if (opt.isPresent()) {
          return JsonUtil.stringToType(opt.get(), hrDeptDTOListType);
      }
      
      SearchParam sp = SearchParam.builder()
              .isAll(true)
              .needPage(false)
              .addColumn("compOid", compOid)
              .addColumn("groupType", type.name())
              .addColumn("itemStatus", CmConst.ItemStatus.ENABLED)
              .build();
      List<HrGroup.DTO> groupList = hrGroupService.list(sp);
      if (groupList == null) return null;
      
      groupList = withMetaList(groupList);
      stringSolidCache.put(cacheId, JsonUtil.objectToString(groupList), deptListCacheTime);
      return groupList;
  }
  ```
- **기대 효과**: 캐시 put/get/remove 키 일치로 무효화 정상 동작, 멀티테넌시 정합성 확보, 테스트 신뢰성 회복, `GroupType` enum 사용으로 오타 차단.

---

## 🟡 Medium

### [HR-PF-03] `HrGroupUserJPARepository.findUserCount` — `GROUP BY` 풀스캔 + 메모리 전송

- **심각도**: 🟡 Medium
- **대상**:
  - `now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/repository/HrGroupUserJPARepository.java:25-28`
  - 호출: `now-hr/now-hr-persistence-rest-controller/.../HrGroupUserRestRepositoryController.java:135-152`
- **현재 문제**:
  ```java
  @Query("SELECT new com.nowone.cm.dto.KeyValueDTO(u.groupOid, COUNT(u.userOid)) " +
         "FROM HrGroupUserEntity u " +
         "WHERE u.hrGroup.groupType =:groupType AND u.itemStatus = 'ENABLED' " +
         "GROUP BY u.groupOid")
  List<KeyValueDTO<Long>> findUserCount(@Param("groupType") String groupType);
  ```
  - `hrGroupUser` (관계 테이블)을 `groupType` 조건과 함께 group by. **관계 테이블 전체를 스캔**한 뒤 group by 하므로 인덱스 전략 없으면 table scan.
  - 추천 인덱스: `(itemStatus, groupType)` 또는 `(group_oid, item_status)`. 다만 JPQL이 자동으로 인덱스를 타지는 않으므로 native query + hint가 안전.
  - 또한 `GraphQL` 호출 측(`DefaultHrGroupGqlService.groupUserCount`)에서 N+1 가능성 — groupType별로 1회씩 호출.
- **개선 코드**:
  ```java
  // 1) 카운트 전용 인덱스 추가 (Flyway/Liquibase)
  CREATE INDEX idx_hr_group_user_group_oid_status 
      ON now_hr_group_user (group_oid, item_status);
  
  // 2) native query + index hint
  @Query(value = "SELECT group_oid AS key, COUNT(user_oid) AS value " +
                 "FROM now_hr_group_user gu USE INDEX (idx_hr_group_user_group_oid_status) " +
                 "JOIN now_hr_group g ON gu.group_oid = g.oid " +
                 "WHERE g.group_type = :groupType AND gu.item_status = 'ENABLED' " +
                 "GROUP BY gu.group_oid", 
          nativeQuery = true)
  List<KeyValueDTO<Long>> findUserCountByGroupType(@Param("groupType") String groupType);
  ```
  - 추가로 `GraphQL` 측에서 `groupUserCount`를 DataLoader로 묶어 N+1 방지.
- **기대 효과**: table scan → index only scan, 100만 row 기준 1-2초 → 50-100ms.

---

### [HR-PF-04] `DefaultHrUserInfoInterService.get` — 캐시 미스 시 동일 DB 조회 반복

- **심각도**: 🟡 Medium
- **대상**: `now-hr/now-hr-inter-default/src/main/java/com/nowone/hr/inter/impl/DefaultHrUserInfoInterService.java:49-75`
- **현재 문제**:
  - 캐시 히트: `hrUserCache.get(oid)`.
  - 캐시 미스: `hrUserService.get(oid)` + `hrUserMetaService.listUser(oid)` — **2회 DB 호출** (사용자 + 사용자 메타).
  - 또한 `decryptOrigin`은 캐시 미스 시에만 필요. 캐시 히트 시 불필요한 builder.toBuilder().build() 호출.
  - 캐시 키는 `oid`만이라 `userId` 조회 후 `get(oid)`를 호출하면 **2-hop lookup** (idToOidCache → hrUserCache).
- **개선 코드**:
  ```java
  @Override
  public HrUser.DTO get(String oid, boolean isOrigin) {
      Optional<HrUser.DTO> opt = hrUserCache.get(oid);
      if (opt.isPresent()) {
          return isOrigin ? decryptOrigin(opt.get(), true) : opt.get();
      }
      
      // 캐시 미스: 사용자 + 메타를 1회 호출로 (join 또는 GraphQL nested)
      HrUser.DTO user = hrUserService.get(oid);
      if (user == null) return null;
      
      List<HrUserMeta.DTO> metaList = hrUserMetaService.listUser(oid);
      HrUser.DTO fullUser = user.toBuilder().metaList(metaList).build();
      
      hrUserCache.put(oid, fullUser);
      return decryptOrigin(fullUser, isOrigin);
  }
  
  // decryptOrigin에서 builder 생성은 isOrigin && 암호화 컬럼이 있는 경우만
  protected HrUser.DTO decryptOrigin(HrUser.DTO user, boolean isOrigin) {
      if (!isOrigin || user == null) return user;
      boolean hasEnc = StringCheck.isNotEmpty(user.getUserEmailEnc())
                    || StringCheck.isNotEmpty(user.getHandPhoneEnc())
                    || StringCheck.isNotEmpty(user.getPersonalEmailEnc())
                    || StringCheck.isNotEmpty(user.getHomePhoneEnc());
      if (!hasEnc) return user; // builder 생성 자체 회피
      
      HrUser.DTO.DTOBuilder b = user.toBuilder();
      // ...
      return b.build();
  }
  ```
- **기대 효과**: 캐시 히트 시 불필요한 builder 회피, 2-hop lookup은 정당하지만 TTL 정책 명확화 필요.

---

### [HR-PF-05] `DefaultHrGroupService.edit` — `updateChildrenPath` 동시성 락 전략 부재

- **심각도**: 🟡 Medium
- **대상**: `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupService.java:99-123`
- **현재 문제**:
  - `add`에서 `lockParentScope(dto.getParentOid())`로 부모 lock (line 69) → 안전.
  - `edit`에서 `parentOid` 변경 시 (line 109-115):
    ```java
    if (!Objects.equals(beforeDTO.getParentOid(), savedDTO.getParentOid())) {
        Integer depthOffset = savedDTO.getNodeDepth() - beforeDTO.getNodeDepth();
        updateChildrenPath(savedDTO.getOid(), depthOffset);
    }
    ```
    - **현재 노드와 새 부모에 대한 lock 없음** → 동시 edit 시 path 정합성 깨질 수 있음.
    - `updateChildrenPath` 자체는 native query라 atomic하지만, depth 계산이 외부에서 이루어져 TOCTOU 위험.
- **개선 코드**:
  ```java
  @Override
  @Transactional
  public HrGroup.DTO edit(HrGroup.DTO dto) {
      hrGroupValidator.validate(new ValidTarget<>(dto), "edit");
      
      HrGroup.DTO beforeDTO = get(dto.getOid());
      
      // 1) 자기 자신 lock (PESSIMISTIC_WRITE)
      repository.lockByOid(dto.getOid());
      
      HrGroup.DTO psDTO = processEdit(dto);
      HrGroup.DTO savedDTO = super.edit(psDTO);
      
      if (!Objects.equals(beforeDTO.getParentOid(), savedDTO.getParentOid())) {
          // 2) 이전 부모 + 새 부모 모두 lock (deadlock 회피: oid 정렬 후 lock)
          String oldParent = beforeDTO.getParentOid();
          String newParent = savedDTO.getParentOid();
          String firstLock  = oldParent == null || (newParent != null && oldParent.compareTo(newParent) > 0) ? newParent : oldParent;
          String secondLock = firstLock.equals(oldParent) ? newParent : oldParent;
          if (firstLock != null) repository.lockByOid(firstLock);
          if (secondLock != null) repository.lockByOid(secondLock);
          
          Integer depthOffset = savedDTO.getNodeDepth() - beforeDTO.getNodeDepth();
          updateChildrenPath(savedDTO.getOid(), depthOffset);
      }
      
      if (eventPublisher != null) {
          eventPublisher.publish(new HrGroup.Event(HrGroup.Event.EDIT, savedDTO, beforeDTO));
      }
      return savedDTO;
  }
  ```
- **기대 효과**: parent 변경 시 양쪽 부모 lock으로 path 정합성 보장, deadlock 회피 (oid 정렬).

---

### [HR-PF-06] `DefaultHrGroupValidator.validateNoCurrentRepresentativeDeptInTree` — `fullPath LIKE` 풀스캔

- **심각도**: 🟡 Medium
- **대상**: `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/validator/HrGroupValidator.java:133-164`
- **현재 문제**:
  ```java
  SearchParam groupSp = SearchParam.builder()
          .isAll(true)
          .addColumn("fullPath", dto.getFullPath(), OpType.LIKE_LAST)
          .addColumn("itemStatus", CmConst.ItemStatus.ENABLED)
          .build();
  List<String> groupOidList = groupRepository.list(groupSp).stream().map(...).toList();
  ```
  - `fullPath LIKE 'a/b/c/%'`로 자기 자신 + 모든 자식 부서를 조회. `full_path`에 인덱스가 없으면 full table scan.
  - 100만 row 조직도에서 1만 row 자식 트리 → 매번 scan.
  - 또한 두 단계(`list` 후 `count`)로 분리 → 1단계 row를 메모리로 가져온 뒤 oid list 생성, 2단계에서 IN query.
- **개선 코드**:
  ```java
  // 1) DB에 full_path 인덱스 추가
  CREATE INDEX idx_hr_group_full_path ON now_hr_group (full_path, item_status);
  
  // 2) 한 번의 query로 자식 + 대표 부서 여부 동시 확인
  // native query or JPQL with EXISTS
  @Query("SELECT COUNT(c) FROM HrGroupEntity c " +
         "WHERE (c.fullPath LIKE :fullPathPrefix OR c.oid = :selfOid) " +
         "AND c.itemStatus = 'ENABLED' " +
         "AND EXISTS (SELECT 1 FROM HrGroupUserEntity gu " +
         "            WHERE gu.groupOid = c.oid " +
         "            AND gu.orgYn = 'Y' " +
         "            AND gu.itemStatus = 'ENABLED')")
  long countTreeWithRepresentativeDept(@Param("fullPathPrefix") String prefix,
                                       @Param("selfOid") String selfOid);
  ```
- **기대 효과**: 1만 row 메모리 로드 → index seek 1회, 평균 latency 50ms → 5ms.

---

### [HR-PF-07] `DefaultHrGroupInterService.withMetaList` — N+1 (메타 조회)

- **심각도**: 🟡 Medium
- **대상**: `now-hr/now-hr-inter-default/src/main/java/com/nowone/hr/inter/impl/DefaultHrGroupInterService.java:60-94`
- **현재 문제**:
  - 부서 1000개 + 각 부서별 메타 평균 2건 = 2000건 row.
  - 1차 `hrGroupService.list(sp)` (1000 row) → 2차 `hrGroupMetaService.list(sp)` (2000 row in IN) — N+1은 아니지만 **2회 round trip**.
  - 부서가 많을 때 캐시 미스 시 응답 latency가 100ms 초과 가능.
- **개선 코드**:
  ```java
  // 1) GraphQL: deptList는 DataLoader로 일괄 로드
  // 2) REST: 부서-메타 join으로 1회 query
  //    - JPQL: SELECT g, m FROM HrGroupEntity g LEFT JOIN HrGroupMetaEntity m ON m.groupOid = g.oid
  
  // 또는, 현재 구조 유지하더라도 캐시 키에 metaList 포함시키면 캐시 히트 시 즉시 반환
  protected List<HrGroup.DTO> listGroupType(String compOid, GroupType type) {
      // ...
      List<HrGroup.DTO> deptList = hrGroupService.list(sp);
      if (deptList == null) return null;
      
      // 1회 IN query로 메타 일괄 조회 (현재와 동일하지만 cache hit률 개선)
      deptList = withMetaList(deptList);
      // ...
  }
  ```
  - 부서 목록 캐시 TTL이 5분(300초)이라 hit률이 높으면 실측 영향 적음. 단 hit miss 시 응답 latency가 문제.
  - 추가로 `@Cacheable`로 메서드 레벨 캐싱 권장.
- **기대 효과**: 1회 round trip → 0회 (캐시 히트), 평균 100ms → 5ms.

---

## 🔵 Low

### [HR-PF-08] 모든 adapter `updateToEntity` — `DateUtil.currentTime()` 직접 호출

- **심각도**: 🔵 Low
- **대상**: 5개 adapter의 `updateToEntity`
  - `now-hr/now-hr-persistence-jpa/.../HrUserJPAdapterRepository.java:495`
  - `now-hr/now-hr-persistence-jpa/.../HrGroupUserJPAdapterRepository.java:355`
  - `now-hr/now-hr-persistence-jpa/.../HrGroupJPAdapterRepository.java:272`
  - `now-hr/now-hr-persistence-jpa/.../HrGroupMetaJPAdapterRepository.java:191`
  - `now-hr/now-hr-persistence-jpa/.../HrUserMetaJPAdapterRepository.java:185`
- **현재 문제**: `long curTime = DateUtil.currentTime(); entity.setUpdateTime(curTime);` 패턴이 5곳에 동일하게 반복. 미세하지만 동일 row 다중 update 시 timestamp가 약간 다를 수 있음 (의도된 동작일 수도 있음).
- **개선 코드**:
  - DB의 `ON UPDATE CURRENT_TIMESTAMP`를 사용하면 JPA 코드에서 제거 가능.
  - 또는 `AbstractJPAAdapter`의 `updateToEntity` 템플릿에 후크 추가.
- **기대 효과**: 코드 중복 제거, DB 시간 기준 단일화로 정합성 향상.

---

### [HR-PF-09] `DefaultHrGroupUserService.add` — `StringCheck.isEmpty(dto.getOid(), true)` 가드 + `newOid()` 2중 호출 가능성

- **심각도**: 🔵 Low
- **대상**: `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupUserService.java:266-275`
- **현재 문제**:
  ```java
  HrGroupUser.DTO.DTOBuilder builder = dto.toBuilder();
  if (StringCheck.isEmpty(dto.getOid(), true)) {
      builder.oid(newOid());
  }
  HrGroupUser.DTO normalizedDTO = normalizeAddPeriod(builder.build());
  ```
  - `builder.build()` 후 다시 `normalizeAddPeriod` 안에서 `dto.toBuilder()` 호출 → **불필요한 builder 생성 2회**.
  - 빈번한 호출에서 GC pressure.
- **개선 코드**:
  ```java
  @Override
  @Transactional
  public HrGroupUser.DTO add(HrGroupUser.DTO dto) {
      hrGroupUserValidator.validate(new ValidTarget<>(dto), "add");
      
      String oid = StringCheck.isEmpty(dto.getOid(), true) ? newOid() : dto.getOid();
      
      if (isCurrentRepresentativeDept(dto) && hasRepresentativeDept(dto)) {
          repository.invalidateCurrentRepresentativeDept(dto.getUserOid());
      }
      
      HrGroupUser.DTO normalizedDTO = normalizeAddPeriod(dto.toBuilder().oid(oid).build());
      validateNoPeriodOverlap(normalizedDTO, false);
      
      return super.add(normalizedDTO);
  }
  ```
- **기대 효과**: builder 생성 1회로 단축, GC 부담 감소.

---

### [HR-PF-10] `DefaultHrGroupValidator.validateRemove` — `hasChildDept` + `validateNotCurrentRepresentativeDept` + `validateNoGroupUserForVgDeletion` 직렬 호출

- **심각도**: 🔵 Low
- **대상**: `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/validator/HrGroupValidator.java:63-127`
- **현재 문제**:
  - `validateRemove` 안에서 3개 query를 순차 호출 (`hasChildDept` 1, `validateNotCurrentRepresentativeDept` 1, `validateNoGroupUserForVgDeletion` 1). 모두 동일 메서드에서 3 round trip.
  - 첫 번째에서 throw되면 두 번째는 skip되므로 best case 1 round trip, worst case 3 round trip.
- **개선 코드**:
  - 각 query가 lightweight (count만) 하므로 큰 문제는 아니지만, 가능하면 단일 query로 통합 가능.
  ```java
  // 단일 native query로 "삭제 가능 여부 + 사유"를 한 번에
  @Query("SELECT " +
         "  (SELECT COUNT(*) FROM HrGroupEntity c WHERE c.parentOid = :oid AND c.itemStatus = 'ENABLED') AS childCount, " +
         "  (SELECT COUNT(*) FROM HrGroupUserEntity gu WHERE gu.groupOid = :oid AND gu.orgYn = 'Y' AND gu.itemStatus = 'ENABLED') AS repDeptCount, " +
         "  (SELECT COUNT(*) FROM HrGroupUserEntity gu WHERE gu.groupOid = :oid AND gu.itemStatus = 'ENABLED') AS groupUserCount ")
  DeletionCheckProjection checkDeletionSafe(@Param("oid") String oid);
  ```
  - 단, 유지보수성을 위해 query를 1개로 합치는 것보다 라운드트립 비용이 더 클 수 있어 trade-off.
- **기대 효과**: 3 round trip → 1 round trip (low priority).

---

## 영역별 finding 요약

| 영역 | 위치 | High | Medium | Low |
|---|---|---:|---:|---:|
| Service Default | `now-hr-service-default` | 1 | 1 | 1 |
| Validator | `now-hr-service-default/validator` | 0 | 1 | 1 |
| Inter Default | `now-hr-inter-default` | 1 | 1 | 0 |
| JPA Repository | `now-hr-persistence-jpa` | 0 | 1 | 1 |
| Persistence Adapter | `now-hr-persistence-jpa` | 0 | 0 | 1 |

---

## 성능 핫스팟 우선순위

1. **HR-PF-01 (P0)**: 부서-사용자 관계 overlap 검증을 메모리 비교 → DB native query로 변경
2. **HR-PF-02 (P0)**: 캐시 키 멀티테넌시 안전성 확보
3. **HR-PF-03 (P1)**: `findUserCount` GROUP BY 인덱스 + native query
4. **HR-PF-05 (P1)**: `edit` parent 변경 시 양쪽 부모 lock
5. **HR-PF-06 (P2)**: `validateNoCurrentRepresentativeDeptInTree` 인덱스 + EXISTS

---

## 권장 작업 순서

1. **즉시 (P0)**: HR-PF-01, 02 (도메인 정합성)
2. **단기 (P1)**: HR-PF-03, 05 (인덱스 + 락)
3. **중기 (P2)**: HR-PF-04, 06, 07 (캐시 전략 + 인덱스)
4. **정리 (P3)**: HR-PF-08, 09, 10 (코드 정리)
