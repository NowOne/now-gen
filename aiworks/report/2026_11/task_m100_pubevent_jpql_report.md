# 최종 결과보고서 — 발행 이벤트 조회 JPQL 전환

- Provider / 프로젝트 / Issue: github / NowOne/now-msa / **Issue 없음**(저장소 유지보수)
- Milestone: `V1.0.0` → `m100`
- 브랜치: `local/task-pubevent-jpql` (기준 `f1ccabc47` = `devel` = `origin/devel`)
- 작성일: 2026-11-09
- 실행 모드: **Interactive** (Stage 1·2 각 단계 승인)
- 대응 계획: `aiworks/plans/2026_11/task_m100_pubevent_jpql.md` v1 (승인)

---

## 1. 목표와 결과

`CmsContentPubEvent` 의 **대기 이벤트 조회**를 파생 쿼리에서 **명시적 `@Query` JPQL** 로 전환했다.
동작·정렬·제한은 동일하게 유지하며, 조회 의도를 코드에 명시하고 중복 파라미터를 제거했다.

작업지시자 질문("SearchParam으로 변경 가능?" → "jpql로 변경 가능?")에 대한 결론과 그 실행이다.

---

## 2. 조사 결론 — SearchParam 으로는 왜 불가능한가

`now-cm/now-cm-data-jpa/.../abst/AbstractJPAAdapter.java:368-392`

```java
return isOr ? cb.or(predicates.toArray(new Predicate[0]))
             : cb.and(predicates.toArray(new Predicate[0]));
```

모든 컬럼 조건을 **AND 또는 OR 한 덩어리**로 결합하며 `isOr` 는 "전체를 OR 로" 만드는 플래그 하나다.
`SearchColumn` 에 그룹·중첩 개념이 없어 `(A AND B AND (C OR D))` 를 표현할 수 없다.

| 구성 요소 | SearchParam | 근거 |
|---|---|---|
| `compOid`/`pubStatus` EQUAL | 가능 | `OpType.EQUAL` |
| `scheduledTime <= now` | 가능 | `OpType.LE` → `cb.lessThanOrEqualTo` |
| `scheduledTime IS NULL` | 가능 | `OpType.NULL` → `cb.isNull` |
| **둘의 OR 묶음** | **불가능** | 조건 그룹핑 부재 |
| `ORDER BY scheduled_time ASC, oid ASC` | 가능 | 다중 정렬 |
| `LIMIT n` | 가능 | `offset/limit` + `needPage=true` → `OffsetLimitPageable` |

**두 번의 조회로 분리하는 안은 기각**했다. NULL 행의 정렬 위치가 DB 기본 정렬에 의존하고(H2 NULLS FIRST, PostgreSQL ASC 에서 NULLS LAST), 후보를 `2N` 건 읽고 병합 후 절단해야 해 “전체 후보 중 상위 N건”과 의미가 달라진다.

→ **`GLOSSARY.md` §10 의 현행 유지 판정(“SearchParam 으로 표현하지 않는다”)은 그대로 유효**하고, 표현 방식만 JPQL 로 명시화했다.

---

## 3. 구현 내용

### 3.1 저장소 (JPQL 전환)

```java
@Query("""
        select e
        from CmsContentPubEventEntity e
        where e.compOid = :compOid
          and e.pubStatus = :pubStatus
          and (e.scheduledTime <= :now or e.scheduledTime is null)
        order by e.scheduledTime asc, e.oid asc
        """)
List<CmsContentPubEventEntity> findDueCandidates(
        @Param("compOid") String compOid,
        @Param("pubStatus") String pubStatus,
        @Param("now") Long now,
        Pageable pageable);
```

| 항목 | 현행 파생 쿼리 | JPQL | 판정 |
|---|---|---|---|
| 술어 | `(compOid=? and pubStatus=? and scheduledTime<=?) or (compOid=? and pubStatus=? and scheduledTime is null)` | `compOid=? and pubStatus=? and (scheduledTime<=? or scheduledTime is null)` | 호출부가 두 분기에 같은 값을 넘겨 **논리적으로 동일** |
| 정렬 | `scheduled_time asc, oid asc` | 동일 | NULL 위치도 동일 |
| 제한 | `Pageable` | 동일 | `@Query` + `Pageable` 동일 동작 |
| 인덱스 | `idx_now_cms_cnt_pub_evt_comp_status_scheduled_time` | 술어 형태 동일 | 동일. OR 두 갈래가 하나로 합쳐져 `comp_oid` 등치 조건이 접두어로 온다 |

- 이름: `findDueCandidates`
- 제거된 중복 파라미터: `immediateCompOid` · `immediateStatus`
- 어댑터 `findDue` 호출부 인자 6 → 4

### 3.2 선행 사용자 변경으로 파생된 손실 복구 (D5·D6)

사용자 커밋 `f1ccabc47`("패키지 이름 변경")이 `CmsPreviewTokenValidateController` 를
`com.nowone.web.api.cms` → `com.nowone.web.mvc.spring.api.cms` 로 옮겼다.

| # | 손실 | 복구 |
|---|---|---|
| D5 | 테스트가 옛 패키지에 남아 `:now-cms:now-cms-webmvc-server:compileTestJava` 실패(`cannot find symbol` 5건) | 테스트를 새 패키지로 이동 |
| D6 | `GlobalErrorRestExceptionHandler`(`@RestControllerAdvice(value = "com.nowone.web.api")`)가 컨트롤러를 덮지 않아 공개 REST 오류가 **HTML(ModelAndView)** 로 바뀌는 계약 이탈 | advice 대상에 `com.nowone.web.mvc.spring.api` 추가 → JSON `CmmDTO.Response` 유지 |

### 3.3 테스트 보강

`CmsPubEventConstraintTest.도래한_회사별_대기_후보만_상한까지_조회한다` 에 후보 **집합** 의미 assertions 를
추가했다. 정렬 위치는 DB 기본 정렬에 의존하므로 검증하지 않는다.

---

## 4. 검증 결과

| 대상 | 결과 | 근거 |
|---|---|---|
| CMS 7개 모듈 회귀 | **PASS** | **405건 / 실패 0** (신규 실패 0) |
| `now-cms-persistence-jpa` | PASS | 35건 / 실패 0 |
| `now-cms-service-default` | PASS | 233건 / 실패 0 |
| `now-cms-webmvc-server` | PASS | 10건 / 실패 0 (D5 복구 확인) |
| `CmsPubEventConstraintTest` | PASS | 4건 / 실패 0 |
| `spotlessApply` | PASS | `BUILD SUCCESSFUL` |
| 금지 항목 준수 | PASS | `:now-cm:now-cm-gen:test` 미실행 · 루트 `build`/`test` 미실행 · `now-cm-webui` `dist/` 미재생성 · 운영 DDL 없음 |

### 동등성 회귀 근거

기존 테스트가 그대로 JPQL 전환의 동등성을 검증한다.

- 즉시 발행(`scheduled_time` NULL) 후보 **포함**
- 도래한(`scheduled_time <= now`) 후보 **포함**
- 미래 예약 · 다른 회사 · 다른 발행 상태 **제외**
- limit 10 → 2건 / limit 1 → 1건 / limit 0 → 0건
- `CmsPubEventWorkerIntegrationTest` — 워커 선점·발행 통합 경로 통과

### 커밋 이력

| Stage | 커밋 | 내용 |
|---|---|---|
| 1 | `8b68d9627` | JPQL 전환 + D5/D6 복구 + 테스트 보강 |
| 1 | `43991749e` | Stage 1 보고서·상태·todo |
| 2 | (이 커밋) | GLOSSARY §10 정정 + 최종 보고서 + todo 갱신 |

---

## 5. 문서 반영

- `now-cms/GLOSSARY.md` §10 — 유지 사유를 현행 구현에 맞게 정정(`findDueCandidates`, 명시적 `@Query` JPQL, OR 묶음)
- `aiworks/plans/2026_11/task_m100_pubevent_jpql.md` — 수행·구현계획서(통합 1부)
- `aiworks/working/2026_11/task_m100_pubevent_jpql_stage1.md` — Stage 1 보고서
- `aiworks/report/2026_11/task_m100_pubevent_jpql_report.md` — 본 보고서
- `aiworks/todos/2026_11/todo_20261109.md` — 작업 기록

---

## 6. 잔여 위험 (3건)

1. **운영 DB 실행 계획은 확인하지 않았다.** 인덱스 사용이 동일하다는 판단은 SQL 형태와 인덱스 정의에서 왔고, 운영 DB의 실행 계획은 별도 확인 대상이다.
2. **NULL 행의 정렬 위치는 DB 기본 정렬에 의존한다.** 현행 동작을 그대로 보존한 것이지만, DB를 바꾸면 “즉시 발행 대상”이 도래한 예약보다 먼저 나올지 달라질 수 있다. dialect 별 고정 정렬이 필요하면 별도 결정이다.
3. **사용자 커밋 `f1ccabc47` 의 패키지 변경이 공개 REST 오류 응답 스코프를 바꾸는 부작용을 만들었다.** D6 으로 복구했지만, 서버의 REST 컨트롤러 패키지 규칙(어느 패키지가 JSON 오류를 받는지)은 별도로 정리할 필요가 있다.

## 7. 다음 단계 (작업지시자 승인 대기)

1. 최종 보고서 승인
2. 승인 후 통합: `local/task-pubevent-jpql` → `local/devel` → `devel` merge · `origin/devel` push
3. Issue 가 없는 작업이므로 Issue 종료 대상이 없다
