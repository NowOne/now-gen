# now-hr 종합 분석 보고서 (2026-10-12 초도 분석)

> **대상:** `now-msa/now-hr` (13개 모듈, 운영 소스 93개 Java 파일)
> **산출 언어:** 한국어
> **참조:**
> - [01-code-smells.md](01-code-smells.md) - 코드 스멜 & 가독성
> - [02-performance.md](02-performance.md) - 성능 & 효율성
> - [03-spring-best-practices.md](03-spring-best-practices.md) - Modern Java & Spring
> - [04-exception-handling.md](04-exception-handling.md) - 예외 처리 & Null 안전성

---

## 0. 분석 메타

| 항목 | 값 |
|---|---|
| 분석 일자 | 2026-10-12 |
| 분석 대상 | `now-msa/now-hr` 운영 소스 |
| 분석 대상 파일 수 | **93** Java 파일 (운영 소스, `src/main/java`) |
| 프레임워크 기준 | Spring Boot 4.0+ / Spring Framework 7.x / JDK 25 |
| 분석 방식 | 정적 소스 검토 (read / ast_grep / grep) |
| 분석 도구 | `ast_grep_search` / `grep` / `read` / 라인 단위 확인 |
| 제외 경로 | `**/build/**`, `**/bin/**`, `**/src/test/**` |
| 도메인 | 사용자/그룹/메타(HR 마스터) |

---

## 1. 영역별 finding 집계

| 영역 | 문서 | 총건 | 🔴 High | 🟡 Medium | 🔵 Low |
|---|---|---:|---:|---:|---:|
| 코드 스멜 & 가독성 | [01-code-smells.md](01-code-smells.md) | **18** | 5 | 9 | 4 |
| 성능 & 효율성 | [02-performance.md](02-performance.md) | **10** | 2 | 5 | 3 |
| Modern Java & Spring | [03-spring-best-practices.md](03-spring-best-practices.md) | **9** | 1 | 6 | 2 |
| 예외 처리 & Null 안전성 | [04-exception-handling.md](04-exception-handling.md) | **11** | 4 | 4 | 3 |
| **합계** | — | **48** | **12** | **24** | **12** |

> **재검토 후 보정 (2026-10-12 재검토)**:
> - HR-SP-02는 self-invocation이 실제로는 발생하지 않음을 확인 → 🟡 Medium으로 강등.
> - HR-PF-02(캐시 put/get vs remove 키 불일치)를 가장 critical한 결함으로 식별.
> - 모듈 수: 13개 (now-hr-webmvc는 빈 디렉토리).

> now-hr 도메인은 CRUD + 이벤트리스너 위주의 표준 모듈로, now-cm 대비 절대 파일 수가 적고 외부 의존(공통 모듈) 활용도가 높다.
> 그럼에도 1) 캐시 키 전략의 silent failure(HR-PF-02), 2) DTO 필드 다중 복사·암호화·해싱의 반복 코드(HR-CS-01/02), 3) `personalEmail` 처리에서 명확한 **버그 1건**(HR-BUG-01), 4) REST Controller의 catch swallowing(HR-EX-01)이 발견되어 High 비중이 높다.

---

## 2. 영역별 핵심 결함 요약

### 2.1 🔴 High (12건) — 즉시 수정 필요

| #             | 영역     | 위치                                                                                                                 | 결함                                                                                                                                                                                                                              |
| ------------- | ------ | ------------------------------------------------------------------------------------------------------------------ | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| **HR-BUG-01** | 예외/도메인 | `HrUserJPAdapterRepository.updateToEntity` 411-424                                                                 | **`personalEmail` 갱신 로직 중복 + `dto.getUserEmail()` 오사용 버그.** `personalEmail`에 userEmail 값이 들어가거나, `personalEmailEnc/Hash`가 userEmail로 덮어쓰여질 수 있다. (현재 코드에 명백한 로직 결함)                                                             |
| **HR-CS-01**  | 코드 스멜  | `HrUserJPAdapterRepository.convertToEntity` 128-213                                                                | **30+ 필드를 setter로 일일이 복사하는 보일러플레이트 + 4쌍(원본/마스킹/암호화/해시)을 `if (dto.getXxx() != null)` 분기로 4번 반복 → 총 90+줄의 중복.** 필드 추가 시 4개 분기 모두 수정 필요.                                                                                           |
| **HR-CS-02**  | 코드 스멜  | `HrUserJPAdapterRepository.updateToEntity` 333-499                                                                 | **`updateToEntity`에 같은 setter 보일러플레이트 165줄 + `personalEmail` 중복 블록 + 오타 변수(`userEamil`/`personalEamil`).** 유지보수 비용 폭증.                                                                                                          |
| **HR-CS-03**  | 코드 스멜  | `DefaultHrGroupEventListener` 25-27 + `DefaultHrGroupMetaEventListener` 26-28 + `DefaultHrGroupInterService` 42-44 | **캐시 ID 상수가 3개 클래스에 중복 선언되며 키 전략이 상이** (Listener: `"HR_DEPT_LIST_ALL"` / Inter: `"HR_DEPT_LIST:compOid"`). 한쪽 변경 시 캐시 무효화 자체가 실패할 수 있다.                                                                                         |
| **HR-PF-01**  | 성능     | `DefaultHrGroupUserService.validateNoPeriodOverlap` 128-155 + `cleanupForOut` 365-384                              | **JPA `repository.list(sp)`를 for-loop 안에서 호출 → N+1/Full-Scan 위험.** `orgYn="N"` 관계의 N개 row를 1-row-씩 검증하면 N+1.                                                                                                                    |
| **HR-PF-02**  | 성능     | `DefaultHrGroupInterService.listGroupType` 104-131 vs `HrGroupEventListener.removeCache` 123-134                   | **🚨 캐시 put/get 키 (`"HR_DEPT_LIST:compOid"`)와 remove 키 (`"HR_DEPT_LIST_ALL"`)가 불일치 → 부서 변경 시에도 부서 목록 캐시가 절대 무효화되지 않음.** 테스트(`DefaultHrGroupInterServiceTest` line 90, 107, 128 등)도 잘못된 키(`HR_DEPT_LIST_ALL`)를 사용 중이므로 회귀 검증 불가. |
| **HR-SP-01**  | Spring | `HrUserJPAdapterRepository.convertToEntity` 172-181                                                                | **Line 173 `entity.setUserEmail(dto.getUserEmail())` (평문) 직후 line 177 `entity.setUserEmail(userEmailMask)` (마스킹)으로 즉시 덮어씀.** @DynamicUpdate로 최종 결과는 안전하나, setter 2회 호출이 의도를 흐리며 향후 `setUserEmail`만 호출하는 경로 추가 시 평문이 저장될 위험.     |
| **HR-EX-03**  | 예외     | `DefaultHrUserStatusService.resign` 135-145                                                                        | **`repository.get(userOid)`가 null일 때 `dto.getUserStatus()`에서 NPE.** 사용자 부재가 정상(반환)일 수 있는데, 예외 대신 NPE. 또한 사용자 본인의 status를 OUT으로 변경하지 않아 idempotent하지 않음.                                                                         |
| **HR-EX-04**  | 예외     | `DefaultHrUserStatusService.confirmAdmission` 81-133                                                               | **`beforeDTO`가 null일 때 NPE** (line 109 `beforeDTO.toBuilder()`). line 86의 contractor 가드는 null-safe이나 이후 toBuilder에서 NPE.                                                                                                        |

### 2.2 🟡 Medium (24건) — 단기 개선 권장

대표 사례:
- 모든 이벤트 리스너에서 `if (event.getEventType().equals(...))` 패턴 4-5회 반복 (한글 스위치 권장)
- `add`/`edit`/`remove` 반복 + `if (eventPublisher != null)` 가드 누락 (3 곳)
- `Map.of()` 미사용, `new HashMap<>()` 직접 생성 (3 곳)
- `getUserCount` GraphQL은 N+1, `findUserCount` JPQL도 GROUP BY로 풀스캔 위험
- `processList`가 `for (DTO : list) processedList.add(...)` 전형적 Anti-Pattern
- `DefaultHrGroupService.edit` 109-115: parent 변경 후 `updateChildrenPath` 호출 — 동시성 락 전략 부재

### 2.3 🔵 Low (12건) — 정리 권장

- 주석의 "원본 데이터 필요" 오타("원보")  
- 5개 클래스에서 `// @Slf4j` dead 주석 잔존
- `// @Autowired` dead 주석 4개
- `if (condition) true : false` 삼항식 잔존 (3 곳)
- `new ArrayList<>()` 명시적 타입, `List<DTO>` → `List.copyOf` 미사용
- `private` → `protected` 일관성 부족

---

## 3. 모듈별 파일 분포

| 모듈 | 운영 Java 수 | 주요 결함 |
|---|---:|---|
| now-hr-cmm | 7 | DTO 4종, HrConst, GroupType |
| now-hr-service | 6 | 인터페이스만 |
| now-hr-service-default | 16 | service 6 + validator 4 + event 6 (**HR-CS-02, HR-PF-01 발생**) |
| now-hr-persistence | 5 | 인터페이스만 |
| now-hr-persistence-jpa | 15 | **HrUserJPAdapterRepository(HR-CS-01/02, HR-BUG-01), HrGroupUserJPAdapterRepository(HR-PF-01)** |
| now-hr-persistence-rest | 5 | RestClient Repository |
| now-hr-persistence-rest-controller | 5 | **catch (Exception) 패턴 4개(HR-EX-01)** |
| now-hr-graphql-service | 5 | Gql Service 인터페이스 |
| now-hr-graphql-service-default | 5 | **processList 비효율** |
| now-hr-graphql-service-default-controller | 10 | DataLoader/QueryMapping |
| now-hr-inter | 2 | 인터페이스 |
| now-hr-inter-default | 2 | **listGroupType 캐시 키 결함(HR-PF-02)** |
| now-hr-webmvc-server | 10 | Global handler, Config |
| (now-hr-webmvc) | 0 | (빈 디렉토리) |
| **합계** | **93** | |

---

## 4. 우선순위 매트릭스 (액션 플랜)

| 우선순위 | 항목 | 영역 | 권장 작업 |
|---|---|---|---|
| **🚨 P0 (즉시)** | HR-PF-02 / HR-CS-03 | `DefaultHrGroupInterService` (put) vs `HrGroupEventListener` (remove) | **캐시 put/get 키 vs remove 키 불일치 → 부서 변경 시 캐시 무효화 영구 실패.** `HrCacheKeys` 유틸로 키 단일화. 테스트도 실제 키로 검증. |
| **P0 (즉시)** | HR-BUG-01 | `HrUserJPAdapterRepository:411-424` | 중복 블록 제거 + `dto.getPersonalEmail()` 사용. 회귀 테스트 필수 |
| **P0 (즉시)** | HR-EX-01 | Rest 컨트롤러 4개 | `catch (CmException)` + `catch (Exception)` 분리, 5xx에 로깅 추가 |
| **P0 (즉시)** | HR-EX-02, 03, 04 | `DefaultHrGroupUserService.remove` / `DefaultHrUserStatusService` | null 가드 또는 `Objects.requireNonNull` |
| **P0 (즉시)** | HR-CS-04 | `DefaultHrGroupUserService.invalidateRelation` | `itemStatus = ENABLED` → `DISABLED`로 변경 |
| **P1 (단기)** | HR-CS-01, 02 | `HrUserJPAdapterRepository` | 암호화/마스킹 헬퍼 추출 → `convertToEntity/updateToEntity` 165줄 → 50줄로 축소 |
| **P1 (단기)** | HR-PF-01 | `DefaultHrGroupUserService.validateNoPeriodOverlap` | DB 1회 조회 후 메모리 비교 또는 native query로 overlap 검사 |
| **P2 (중기)** | 이벤트 리스너 switch | `Hr*EventListener.on` | `switch (event.getEventType())` (Java 14+ pattern) 적용, `getEventType().equals` 4중 분기 제거 |
| **P2 (중기)** | `processList` 비효율 | `DefaultHrGroupUserGqlService.processList` | `list.replaceAll(processDTO)` |
| **P3 (정리)** | dead 주석 | 9개 파일 | `// @Slf4j`, `// @Autowired` 주석 제거 |
| **P3 (정리)** | `? true : false` | 3개 | 단순화 |

---

## 5. 종합 평가

### 강점
- ✅ 모든 필드가 `final`로 선언된 DTO + `@SuperBuilder` 패턴 일관성
- ✅ 생성자 주입 100% 적용 (필드 주입 없음)
- ✅ DTO에 `toDTO()`, `isUse()` 같은 도메인 메서드 응집
- ✅ 검증(`CmValidator`)/서비스/리포지토리 계층 분리 명확
- ✅ 이벤트 리스너의 `@TransactionalEventListener(AFTER_COMMIT)` + `@Async` + `REQUIRES_NEW` 패턴 일관성
- ✅ JPA `@Lock(LockModeType.PESSIMISTIC_WRITE)` 명시 (HrGroupJPARepository.findByOidForUpdate)
- ✅ 트랜잭션 전파(Propagation) 명확

### 약점
- ❌ `HrUserJPAdapterRepository`의 도메인 변환 메서드가 **boilerplate 천문학적** + 버그 1건
- ❌ `catch (Exception e)` 단순 패턴이 4곳에 잔존 (이벤트 envelope에 swallowing)
- ❌ null 가드 누락 5건 (특히 `DefaultHrUserStatusService`)
- ❌ 캐시 키 전략 일관성 부족 (`compOid` 미포함)
- ❌ N+1/성능 핫스팟 2건 (`validateNoPeriodOverlap`, `findUserCount` GROUP BY)
- ❌ 중복 상수/문자열 3건 (캐시 ID 2건 + USER 캐시 prefix 2건)
- ❌ `processList` 전형적 for-loop + `new ArrayList<>(size)` (Functional Style 미적용)
- ❌ `eventPublisher == null` 가드 누락 (HrGroupUser.remove)
- ❌ 트랜잭션 self-invocation 가능성 (`DefaultHrGroupService.add` → `processAdd` → `super.add`). 실제로는 `super.add` 호출이 self-invocation이 아니므로 @Transactional은 외부 진입에서만 적용되며, 부모 클래스 메서드에는 트랜잭션 전파가 발생하지 않을 수 있음. (`03-spring-best-practices.md` HR-SP-02 참조)

### now-cm 분석 대비
- now-cm(372 파일/90 finding) 대비 now-hr(93 파일/48 finding)는 약 **0.52 finding/파일** (now-cm 0.24의 2배).
- now-cm의 High 21건 vs now-hr High 12건 → now-hr에 **High 비율 25%**로 now-cm(23%)과 비슷하지만 **finding 밀도가 2배**.
- 원인은 `HrUserJPAdapterRepository`의 setter 보일러플레이트(HR-CS-01/02) + `personalEmail` 도메인 버그(HR-BUG-01) + Rest Controller catch 패턴 4건(HR-EX-01).
- now-hr만의 특징: **암호화/마스킹/해싱 3중 컬럼**(`enc`/`hash`/masked)을 다루는 도메인 특성상 변환 메서드가 3배로 비대화. 이 패턴이 반복되면 다른 도메인(예: now-corp, now-cms)에도 전파될 위험.

---

## 6. 권장 다음 단계

1. **P0 (당일)**: HR-BUG-01(즉시 hot-fix) + HR-EX-01 ~ 04(가드 추가)
2. **P1 (1주일)**: `HrUserJPAdapterRepository` 리팩토링 + `validateNoPeriodOverlap` N+1 제거
3. **P1 (1주일)**: 캐시 키 전략 + `processList` stream 적용
4. **P2 (2주일)**: 이벤트 리스너 switch + dead 주석 정리
5. **회귀 테스트**: `HrUserJPAdapterRepositoryTest`/`DefaultHrUserStatusServiceTest`/`DefaultHrGroupUserServiceTest`에 null·중복·버그 케이스 추가
