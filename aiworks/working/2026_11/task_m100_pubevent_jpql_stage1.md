# Stage 1 완료보고서 — 발행 이벤트 조회 JPQL 전환

- Provider / 프로젝트 / Issue: github / NowOne/now-msa / Issue 없음(저장소 유지보수)
- Milestone: `m100`
- 브랜치: `local/task-pubevent-jpql` (기준 `f1ccabc47`)
- Stage: 1 / 2 — JPQL 전환 + 선행 변경 복구
- 작성일: 2026-11-09
- 대응 계획: `aiworks/plans/2026_11/task_m100_pubevent_jpql.md` v1 (승인)

---

## 1. 목표

`CmsContentPubEvent` 의 대기 이벤트 조회를 파생 쿼리에서 **명시적 `@Query` JPQL** 로 전환하고,
사용자 선행 변경(`f1ccabc47` 패키지 이름 변경)으로 파생된 손실 2건을 복구한다.

## 2. 변경 파일

| 파일 | 변경 내용 |
|---|---|
| `now-cms/now-cms-persistence-jpa/.../repository/CmsContentPubEventJPARepository.java` | 파생 쿼리 → `@Query` JPQL. 이름 `findDueCandidates`, 중복 파라미터 2개 제거 |
| `now-cms/now-cms-persistence-jpa/.../CmsContentPubEventJPAdapterRepository.java` | `findDue` 호출부 인자 축소(6 → 4) |
| `now-cms/now-cms-persistence-jpa/src/test/.../CmsPubEventConstraintTest.java` | 후보 집합 의미 assertions 추가(정렬 위치는 DB 의존이므로 검증하지 않음) |
| `now-cms/now-cms-webmvc-server/src/test/.../CmsPreviewTokenValidateControllerTest.java` | **패키지 이동** `com.nowone.web.api.cms` → `com.nowone.web.mvc.spring.api.cms` (D5 복구) |
| `now-cms/now-cms-webmvc-server/src/main/.../exception/GlobalErrorRestExceptionHandler.java` | `@RestControllerAdvice` 대상에 `com.nowone.web.mvc.spring.api` 추가 (D6 복구) |

## 3. 적용한 JPQL

```sql
select e
from CmsContentPubEventEntity e
where e.compOid = :compOid
  and e.pubStatus = :pubStatus
  and (e.scheduledTime <= :now or e.scheduledTime is null)
order by e.scheduledTime asc, e.oid asc
```

### 동등성 근거

| 항목 | 현행 파생 쿼리 | JPQL | 판정 |
|---|---|---|---|
| 술어 | `(compOid=? and pubStatus=? and scheduledTime<=?) or (compOid=? and pubStatus=? and scheduledTime is null)` | `compOid=? and pubStatus=? and (scheduledTime<=? or scheduledTime is null)` | 호출부가 두 분기에 **같은 값**을 넘겨 논리적으로 동일 |
| 정렬 | `scheduled_time asc, oid asc` | 동일 | 동일 (NULL 행 위치도 DB 기본 정렬 그대로) |
| 제한 | `Pageable` | 동일 | `@Query` + `Pageable` 동일 동작 |
| 인덱스 | `idx_now_cms_cnt_pub_evt_comp_status_scheduled_time` | 술어 형태 동일 | 동일. OR 두 갈래가 하나로 합쳐져 `comp_oid` 등치 조건이 접두어로 온다 |

## 4. 선행 사용자 변경 복구 (D5·D6)

### D5 — 테스트 컴파일 복구

사용자 커밋 `f1ccabc47`("패키지 이름 변경")이 `CmsPreviewTokenValidateController` 의 패키지를
`com.nowone.web.api.cms` → `com.nowone.web.mvc.spring.api.cms` 로 옮겼으나 테스트는 옛 패키지에 남아
**`:now-cms:now-cms-webmvc-server:compileTestJava` 가 실패**하고 있었다(`cannot find symbol` 5건).
테스트를 새 패키지로 이동해 복구했다.

### D6 — 공개 REST 오류 응답 스코프 복구

`GlobalErrorRestExceptionHandler` 는 `@RestControllerAdvice(value = "com.nowone.web.api")` 로
**JSON(`CmmDTO.Response`)** 오류 응답을 만든다. 컨트롤러가 패키지를 옮기면 이 advice 가 더 이상
적용되지 않아, 일반 `@ControllerAdvice`(`GlobalErrorExceptionHandler`)가 **ModelAndView(HTML 오류
페이지)** 로 응답하게 된다. 공개 미리보기 API 의 오류 응답 계약이 깨지므로 advice 대상 패키지에
`com.nowone.web.mvc.spring.api` 를 추가했다.

## 5. 검증 결과

| 명령 | 결과 | 근거 |
|---|---|---|
| `:now-cms:now-cms-persistence-jpa:compileJava` `:now-cms:now-cms-webmvc-server:compileJava` | PASS | `BUILD SUCCESSFUL` |
| `:now-cms:now-cms-persistence-jpa:test --tests *CmsPubEventConstraintTest*` | PASS | 4건 / 실패 0 |
| `:now-cms:now-cms-persistence-jpa:test` `:now-cms:now-cms-service-default:test` `:now-cms:now-cms-webmvc-server:test` | PASS | `BUILD SUCCESSFUL` |
| CMS 7개 모듈 회귀 | PASS | **405건 / 실패 0** (기준선과 동일, 신규 실패 0) |
| `spotlessApply` (cmm·persistence-jpa·webmvc-server) | PASS | `BUILD SUCCESSFUL` |

### 동등성 회귀 근거 (기존 테스트가 그대로 검증)

`CmsPubEventConstraintTest.도래한_회사별_대기_후보만_상한까지_조회한다` 가 실제 Spring Data 저장소로 다음을 검증한다.
JPQL 전환 후에도 동일하게 통과했다.

- 즉시 발행(`scheduled_time` NULL) 후보 **포함**
- 도래한(`scheduled_time <= now`) 후보 **포함**
- 미래 예약 · 다른 회사 · 다른 발행 상태 **제외**
- limit 10 → 2건 / limit 1 → 1건 / limit 0 → 0건

`CmsPubEventWorkerIntegrationTest`(워커 선점·발행 통합 경로)도 통과했다.

- 금지 항목 준수: `:now-cm:now-cm-gen:test` 미실행 · 루트 `build`/`test` 미실행 · `now-cm-webui` `dist/` 미재생성 · 운영 DDL 없음.

## 6. 잔여 위험·미해결

- **미실행**: 운영 DB 실행 계획 확인(인덱스 사용 동일성은 SQL 형태로 판단), 다중 스키마 검증(#108), `graphify update .`(Stage 2).
- `GLOSSARY.md` §10 의 유지 사유 문구는 현행과 여전히 일치하지만, "명시적 JPQL 로 유지" 라는 점을 반영할 Stage 2 문서 갱신이 남았다.
- 사용자 커밋 `f1ccabc47` 은 별도 브랜치에서 이미 `devel` 에 반영되어 있다. 본 작업은 그 위에 쌓였다.

## 7. 다음 단계

Stage 2 — `GLOSSARY.md` §10 정정 + 최종 결과보고서 + `aiworks/todos` 갱신 → 최종 승인 요청.
