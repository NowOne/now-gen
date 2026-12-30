# 발행 이벤트 조회 JPQL 전환 수행·구현계획서 (통합 1부)

## 1. 작업 식별 및 승인 범위

- 버전: v1 / 작성일: 2026-11-09
- Provider / 프로젝트 / Issue: `github` / `NowOne/now-msa` / **Issue 없음**(저장소 유지보수 작업)
- 작업 브랜치: `local/task-pubevent-jpql` (**신규 생성함**, 기준 `f1ccabc47` = `devel` = `origin/devel`)
  - 대응 Issue 가 없어 `local/task{issue}` 규칙에서 벗어난다. 작업 식별자로 `pubevent-jpql` 을 사용한다.
  - 로컬 전용. 원격 push 하지 않는다.
- 시스템 날짜: `2026-11-09` → `yyyy_mm = 2026_11`, `yyyymmdd = 20261109`
- 작업 유형 / 위험도: `REFACTOR` + `DATABASE` / `LOW`
  - 근거: 동작을 바꾸지 않는 조회 표현 방식 전환이다. 스키마·공개 API·도메인 규칙은 변경하지 않는다.
- Task Tiering: **Standard Task (LOW~MEDIUM)** — 수행계획서 + 구현계획서 통합 단일 문서, 2단계.

### 1.1 작업지시자 지시

> "CmsContentPubEventJPARepository findByCompOidAndPubStatusAndScheduledTimeLessThanEqualOrCompOidAndPubStatusAndScheduledTimeIsNullOrderByScheduledTimeAscOidAsc 메소드 SearchParam으로 변경 가능?"
> → "jpql로 변경 가능?" → "진행 — 계획서 작성부터 (Hyper-Waterfall 표준 절차)"

## 2. 목표

`CmsContentPubEvent` 의 **대기 이벤트 조회**를 파생 쿼리에서 **명시적 `@Query` JPQL** 로 전환한다.
동작은 동일하게 유지하면서 조회 의도를 코드에 명시하고, 중복 파라미터를 제거한다.

## 3. 조사 결과 — SearchParam 으로는 왜 불가능한가

### 3.1 조건 그룹핑이 없다 (차단 요인)

`now-cm/now-cm-data-jpa/src/main/java/com/nowone/cm/data/jpa/persistence/abst/AbstractJPAAdapter.java:368-392`

```java
return isOr ? cb.or(predicates.toArray(new Predicate[0]))
             : cb.and(predicates.toArray(new Predicate[0]));
```

모든 컬럼 조건을 **AND 또는 OR 한 덩어리**로 결합한다. `isOr` 는 "전체를 OR 로" 만드는 플래그 하나이며
`SearchColumn` 에 그룹·중첩 개념이 없다. 따라서 `(A AND B AND (C OR D))` 형태를 표현할 수 없다.

### 3.2 요소별 가능 여부

| 구성 요소 | SearchParam | 근거 |
|---|---|---|
| `compOid` EQUAL · `pubStatus` EQUAL | 가능 | `OpType.EQUAL` |
| `scheduledTime <= now` | 가능 | `OpType.LE` → `cb.lessThanOrEqualTo` (`JpaCriteriaSupport:470-481`) |
| `scheduledTime IS NULL` | 가능 | `OpType.NULL` → `cb.isNull` (`JpaCriteriaSupport:551`) |
| **둘의 OR 그룹** | **불가능** | 그룹핑 부재 (3.1) |
| `ORDER BY scheduled_time ASC, oid ASC` | 가능 | 다중 정렬 `addSort` × 2 |
| `LIMIT n` | 가능 | `offset/limit` + `needPage=true` → `OffsetLimitPageable` (`AbstractJPAAdapter:442`) |

### 3.3 두 번의 조회로 분리하는 안은 기각

- 원래 쿼리는 `ORDER BY scheduled_time ASC` 에서 NULL 행의 위치가 **DB 기본 정렬**에 의존한다(H2 는 NULLS FIRST, PostgreSQL 은 ASC 에서 NULLS LAST). 분리 후 병합은 DB에 따라 다른 결과를 낸다.
- 후보를 `2N` 건 읽고 병합 후 `N`으로 절단해야 해 "전체 후보 중 상위 N건"과 의미가 달라진다.

### 3.4 현행 유지 사유(문서)

`now-cms/GLOSSARY.md` §10 에 이 메서드가 남는 이유가 이미 기록되어 있다.
> "대기 이벤트 배치 조회. OR 조건과 페이지 크기 제한이 있어 `SearchParam` 으로 표현하지 않는다"

→ **현행 판정은 유지**하고, 표현 방식만 JPQL 로 명시화한다.

## 4. 설계 결정

| # | 결정 | 근거 |
|---|---|---|
| D1 | 저장소 메서드를 **명시적 `@Query` JPQL** 로 전환하고 이름을 `findDueCandidates` 로 한다 | 파생 쿼리는 이름이 길고 SQL 구조를 숨긴다. JPQL 로 술어를 명시한다 |
| D2 | 중복 파라미터 `immediateCompOid`·`immediateStatus` 를 제거한다 | 호출부가 두 분기에 **같은 값**(`compOid`, `SCHEDULED`)을 넘기고 있어 논리적으로 중복이다 |
| D3 | `Pageable` 파라미터는 유지한다 | `@Query` + `Pageable` 조합은 Spring Data 가 지원하며 제한 동작이 동일하다 |
| D4 | 정렬은 `scheduled_time ASC, oid ASC` 그대로 둔다 | NULL 행 위치가 DB 기본 정렬에 의존하는 현행 동작을 보존한다 |
| D5 | **사용자 변경(`f1ccabc47` 패키지 이름 변경)으로 깨진 테스트 패키지를 복구한다** | 아래 §5 참조 |
| D6 | 공개 REST 오류 응답 스코프를 복구한다 | 아래 §5 참조 |

### 4.1 동등성 근거

| 항목 | 현행 파생 쿼리 | JPQL | 판정 |
|---|---|---|---|
| 생성 SQL | `where (compOid=? and pubStatus=? and scheduledTime<=?) or (compOid=? and pubStatus=? and scheduledTime is null)` | `where compOid=? and pubStatus=? and (scheduledTime<=? or scheduledTime is null)` | 호출부가 두 분기에 같은 값을 넘겼으므로 **논리적으로 동일** |
| 정렬 | `scheduled_time asc, oid asc` | 동일 | 동일 (NULL 위치도 동일) |
| 제한 | `Pageable` | 동일 | 동일 |
| 인덱스 | `idx_now_cms_cnt_pub_evt_comp_status_scheduled_time` (comp_oid, pub_status, scheduled_time) | 술어 형태 동일 | 동일. OR 두 갈래가 하나로 합쳐져 `comp_oid` 등치 조건이 접두어로 온다 |

## 5. 선행 사용자 변경으로 발생한 복구 항목 (D5·D6)

사용자가 `f1ccabc47`("패키지 이름 변경")로 `CmsPreviewTokenValidateController` 의 패키지를
`com.nowone.web.api.cms` → `com.nowone.web.mvc.spring.api.cms` 로 변경했다(#105 산출물).
두 가지가 파생된다.

### 5.1 D5 — 테스트 컴파일 깨짐 (차단)

- `now-cms/now-cms-webmvc-server/src/test/java/com/nowone/web/api/cms/CmsPreviewTokenValidateControllerTest.java` 의 패키지가 `com.nowone.web.api.cms` 로 남아 있어 **Main 클래스를 찾지 못한다.**
- 확인: `:now-cms:now-cms-webmvc-server:compileTestJava` → `cannot find symbol: class CmsPreviewTokenValidateController` (5건)
- 조치: 테스트 파일을 `com.nowone.web.mvc.spring.api.cms` 로 이동하고 패키지 선언을 정정한다. (순수 이동)

### 5.2 D6 — 공개 REST 오류 응답 스코프 이탈 (기능 저하)

- `GlobalErrorRestExceptionHandler` 는 `@RestControllerAdvice(value = "com.nowone.web.api")` 로 **JSON**(`CmmDTO.Response`) 오류 응답을 만든다.
- 패키지 이동 후 이 advice 가 컨트롤러를 더 이상 덮지 않아, 일반 `@ControllerAdvice`(`GlobalErrorExceptionHandler`, LOWEST_PRECEDENCE)가 **ModelAndView(HTML 오류 페이지)** 로 응답한다.
- 공개 미리보기 API 의 오류 응답 계약(GLOSSARY §5.10.7 · #105 최종 보고서 §6-4)이 깨진다.
- 조치: `GlobalErrorRestExceptionHandler` 의 대상 패키지에 `com.nowone.web.mvc.spring.api` 를 추가한다. (값 변경 없음)

## 6. 예상 영향 범위

```
now-cms/now-cms-persistence-jpa/src/main/java/com/nowone/cms/persistence/jpa/repository/CmsContentPubEventJPARepository.java   (JPQL 전환)
now-cms/now-cms-persistence-jpa/src/main/java/com/nowone/cms/persistence/jpa/CmsContentPubEventJPAdapterRepository.java      (호출부 인자 축소)
now-cms/now-cms-webmvc-server/src/test/java/com/nowone/web/api/cms/CmsPreviewTokenValidateControllerTest.java               (→ web/mvc/spring/api/cms 로 이동)
now-cms/now-cms-webmvc-server/src/main/java/com/nowone/web/mvc/spring/exception/GlobalErrorRestExceptionHandler.java      (오류 응답 스코프 복구)
now-cms/GLOSSARY.md                                                                                                          (§10 유지 사유 정정)
aiworks/plans/2026_11/task_m100_pubevent_jpql.md · aiworks/working/2026_11/task_m100_pubevent_jpql_stage*.md · aiworks/report/2026_11/task_m100_pubevent_jpql_report.md
aiworks/todos/2026_11/todo_20261109.md
```

- 위 목록 밖 파일 수정이 필요하면 **사전 재승인**을 요청한다.

## 7. 수락 조건

1. 대기 이벤트 조회가 기존과 **동일한 결과**를 반환한다(도래한 후보 + 즉시 발행(NULL) 후보, 회사·상태 필터, limit 적용).
2. `now-cms` 7개 모듈 회귀 테스트가 실패 0 이다.
3. `now-cms-webmvc-server` 테스트 컴파일이 복구되고, 공개 REST 오류 응답이 JSON(`CmmDTO.Response`)으로 유지된다.
4. `GLOSSARY.md` §10 의 유지 사유가 현행 구현과 일치한다.

## 8. 검증 경로

```bash
# 컴파일·테스트 (CMS 모듈만 — now-cm-gen:test 전체 실행 금지)
./gradlew :now-cms:now-cms-persistence-jpa:test \
          :now-cms:now-cms-service-default:test \
          :now-cms:now-cms-webmvc-server:test
./gradlew :now-cms:now-cms-cmm:test :now-cms:now-cms-persistence-jpa:test \
          :now-cms:now-cms-service-default:test :now-cms:now-cms-graphql-service-default:test \
          :now-cms:now-cms-graphql-service-default-controller:test :now-cms:now-cms-inter-default:test \
          :now-cms:now-cms-webmvc-server:test
./gradlew :now-cms:now-cms-persistence-jpa:spotlessCheck :now-cms:now-cms-webmvc-server:spotlessCheck
```

- **기존 회귀 테스트가 곧 검증 근거다**: `CmsPubEventConstraintTest`(실제 Spring Data 저장소로 후보 수·limit 검증) · `CmsPubEventWorkerIntegrationTest`(워커 선점·발행 경로 통합 검증).
- 금지: `:now-cm:now-cm-gen:test` 전체 실행 · 루트 `build`/`test` · `now-cm-webui` `dist/` 재생성 · 운영 DDL · 승인 없는 Issue 조작.

## 9. 구현 단계 (2단계)

| Stage | 내용 | 완료 기준 |
|---|---|---|
| 1 | JPQL 전환 + 어댑터 호출부 수정 + D5/D6 복구 + 검증 | 컴파일·테스트 통과, §7-1~3 충족 |
| 2 | `GLOSSARY.md` §10 정정 + 최종 결과보고서 + todo 갱신 | §7-4 충족, 최종 승인 요청 |

## 10. 위험 및 복구 원칙

| 위험 | 대응 |
|---|---|
| JPQL 오타로 쿼리가 깨짐 | 기존 회귀 테스트 2종이 즉시 드러낸다. 롤백은 커밋 1개 단위 |
| NULL 정렬 위치 변화 | JPQL 과 파생 쿼리의 ORDER BY 가 동일하므로 변화 없음 |
| 사용자가 아직 push 하지 않은 변경과 충돌 | 작업 시작 시 `git status` 로 미커밋 변경을 확인한다. 발견 시 중단하고 보고한다 |

## 11. Skill Router 결과

| 단계 | 선택된 Skill | 선택 이유 | 누락 |
|---|---|---|---|
| TASK_PLAN | (조사·설계만) | 표현 방식 전환이라 신규 도메인 설계가 아니다. `java-coding-standards` 는 구현 단계에서 준수 | - |
| STAGE_N | `java-coding-standards` (AGENTS.md §5 필수) | Java 소스 작성 규칙 | - |
| STAGE_N | `tdd` (후보) | 회귀 테스트가 이미 존재해 새 테스트 작성보다 **기존 테스트로 동등성 확인**하는 편이 정확하다 | - |

## 12. 다음 단계

1. 작업지시자가 이 문서를 **승인**한다.
2. 승인 후 Stage 1 착수 → 검증 → 보고 → Stage 2 → 최종 보고 → 최종 승인 → 통합(merge·push).
