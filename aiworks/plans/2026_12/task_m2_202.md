---
mode: BATCH
batch:
  approved_stages: 1-4
  scope: 'aiworks/plans/2026_12/task_m2_202.md §5 허용 파일 목록'
  budget:
    max_minutes: 120
    max_files: 30
    max_commits: 6
  forbidden: '운영 DDL · Issue 조작 · push/merge'
---

# #202 수행계획서 v1 — 저장소 계약 정합성 및 검증 보완

## 1. 작업 기준 및 승인 상태

- [GitHub NowOne/now-msa#202](https://github.com/NowOne/now-msa/issues/202) · `OPEN` · 마일스톤 `m2`(GitHub #2, `V1.0.0`) · 담당 `NowOne`
- `local/task202` · 원본 저장소 기준 `../wt/task202/now-msa` · 착수 기준 `local/devel`의 `2f7a327d3`
- `HIGH` / Full 절차 + Batch 요청. 유형: `BUG_FIX`, `TEST`, `DOCUMENTATION`. 공통 SPI, 예외 계약 및 호출자 호환성에 영향이 있다.
- 작업지시자의 착수 승인은 로컬 브랜치·Worktree 생성과 초안 작성까지다. 이 문서의 `approved_stages`는 **승인 요청 범위**이며 아직 승인 증거가 아니다.
- [평가 보고서](../../agents/evaluation/reports/projects/now-cm/now-cm-repository/2026-12-06.md)의 EV-01~06을 기준으로 한다. 평가는 이전 커밋에서 수행됐으므로 이 Worktree 검증의 대체물이 아니다.

## 2. 목표 및 v1 기본안

1. **조회 상한(EV-01):** JPA의 `list`는 `needPage=true && isAll=false`일 때만 페이징한다. JPA의 `listWithPage`는 `needPage`를 우선하며 유효한 offset/limit 쌍이 없으면 page/size 규칙을 적용한다. 로컬 어댑터의 별도 동작을 JPA와 통일하거나 SPI에 무조건 상한을 약속하지 않는다. 상한 관련 호출자를 읽기 전용으로 조사한다. `DefaultCmsWebhookEventService`의 `needPage` 없는 제약 두 곳(현재 143–147, 188–194행)은 알려진 후속 점검 대상으로 기록하고, 이 Batch에서는 CMS 호출자를 변경하지 않는다. 그 외 수락 조건을 충족하는 데 범위 밖 수정이 새로 필요해지면 중단한다.
2. **트리 락(EV-02):** 기존 REST 추상 어댑터의 `lockByOid`만 지원 불가 예외로 즉시 실패하도록 한다. 원격 호출과 락 없는 쓰기로 진행하지 않는다. 신규 REST 쓰기 기능, 분산 락 도입, 루트 락 정책, JPA·서비스 운영 코드 변경은 하지 않는다. 지원 경로 검증은 대표 share JPA 트리의 격리 테스트에 한정한다.
3. **만료 삭제(EV-03):** `removeExpiresAt`는 기존 선택 정책을 유지하여 순서 미보장으로 명시한다. 상한, 실제 삭제 건수, 미만료 값 및 영구 값 보존은 고정한다. `removeOldest`의 FIFO와 구분하고 SQL·DBML·인덱스는 변경하지 않는다.
4. **공통 실패 의미 및 문서(EV-04~06):** `callByType` 기본 빈 DTO는 호환용으로 유지하고 미지원과 정상 빈 결과를 구별할 수 없음을 명시한다. `addAll(null)`은 이식 가능한 입력으로 보장하지 않고 JPA의 기존 무동작은 유지한다. 트리의 삭제된 매개변수 주석 및 캐시 키 삭제 설명을 정리한다. 기존 테스트 지원을 활용하고 DB·HTTP 테스트 의존성을 공통 SPI에 추가하지 않는다.

## 3. 수락 조건

- [ ] JPA 저장소 대역에서 offset/limit 단독 설정, `needPage`, `isAll`, 계산된 page/size에 따른 반환 및 인자가 공개 문서와 일치한다. 상한 의존 호출 조사 결과를 남긴다.
- [ ] REST 미지원 락은 `UnsupportedOperationException`으로 종료되고 그 뒤의 변경이 호출되지 않는다. 격리 DB의 대표 JPA 락 경로에서는 같은 부모 범위의 갱신이 직렬화되고 자식 순서·경로가 유지된다. 락 미지원 검증은 로컬 대역에 한정한다.
- [ ] 격리 H2의 DB 캐시·Solid 캐시에서 만료 건수가 상한보다 많을 때 삭제 건수와 잔여 행 수가 맞고, 상한이 0 이하이면 무동작이며 미만료·영구 값이 남는다. 서로 다른 만료값 중 어떤 행이 먼저 삭제되는지는 요구하지 않는다.
- [ ] `callByType` 기본 빈 응답, JPA `addAll`의 null/빈 리스트 무동작을 회귀 검증한다. 공개 시그니처·공통 의존성·스키마를 유지하고, 전체 회귀가 아닌 지정 계약 테스트와 포맷 검사를 통과한다.

## 4. Batch 단계

| Stage | 범위 | 완료 증거 |
| --- | --- | --- |
| 1 | EV-01: 조회 계약 문서·호출자 조사·JPA 페이지 테스트 | 플래그별 목록/페이지 결과, 상한 의존 호출 조사 결과 |
| 2 | EV-02/04: REST 락 미지원 즉시 실패 및 대표 JPA 락 검증 | 로컬 대역에서 변경 미호출, 격리 DB의 직렬화 및 트리 불변식 |
| 3 | EV-03/04: 만료 삭제 순서 미보장 명시 및 삭제 경계 테스트 | 두 캐시의 상한·삭제 건수·보존 결과, 기존 키/TTL 회귀 결과 |
| 4 | EV-05/06: 호환 기본 동작·주석 정리 및 종합 검증 | 기본 빈 결과·null/빈 배치 회귀 및 전체 승인 범위 diff 검토 |

Stage마다 검증 성공 후 허용 파일 범위의 소스·테스트와 해당 단계 보고서를 같은 로컬 커밋에 기록한다. 계획·할 일은 승인 이후 추적하며 최종 보고 및 할 일 갱신을 포함한 전체 커밋 수는 6개 이내로 제한한다.

## 5. 예상 영향 범위 — 허용 파일 목록

| Stage | 저장소 루트 기준 경로 |
| --- | --- |
| 1, 4 | `now-cm/now-cm-repository/src/main/java/com/nowone/cm/persistence/CmRepository.java` |
| 1 | `now-cm/now-cm-data-jpa/src/test/java/com/nowone/cm/data/jpa/persistence/abst/JpaPageContractTest.java` |
| 2, 4 | `now-cm/now-cm-repository/src/main/java/com/nowone/cm/persistence/CmTreeRepository.java` |
| 2 | `now-cm/now-cm-restclient-service/src/main/java/com/nowone/cm/restclient/AbstractTreeRestRepository.java` |
| 2 | `now-cm/now-cm-restclient-service/src/test/java/com/nowone/cm/restclient/AbstractTreeRestRepositoryTest.java` (신규) |
| 2 | `now-share/now-share-persistence-jpa/src/test/java/com/nowone/share/persistence/jpa/ShareGroupLockContractTest.java` (신규) |
| 3, 4 | `now-cm/now-cm-repository/src/main/java/com/nowone/cm/persistence/CmSolidCacheRepository.java` |
| 3 | `now-share/now-share-persistence-jpa/src/test/java/com/nowone/share/persistence/jpa/ShareCacheTtlContractTest.java` |
| 4 | `now-cm/now-cm-repository/src/test/java/com/nowone/cm/persistence/CmRepositoryContractTest.java` (신규) |
| 공통 | `aiworks/todos/2026_12/todo_20261206.md`, `aiworks/plans/2026_12/task_m2_202.md`, `aiworks/plans/2026_12/task_m2_202_impl.md` |
| 보고 | `aiworks/working/2026_12/task_m2_202_stage1.md`, `aiworks/working/2026_12/task_m2_202_stage2.md`, `aiworks/working/2026_12/task_m2_202_stage3.md`, `aiworks/working/2026_12/task_m2_202_stage4.md`, `aiworks/report/2026_12/task_m2_202_report.md` |
| 로컬 상태·탐색 (커밋 제외) | `.scratch/workflow/state/task_github_202.md`; `.graphifyrc` 정책에 따른 Graphify 로컬 산출물은 추적 변경 없이 처리 가능한 경우만 허용. HTML 생성 금지. |

수행계획 승인 대기 중에는 수행계획서·할 일·로컬 상태만 작성한다. 평가 보고서, 운영 코드(§5에 없는 경로), 공개 시그니처, 빌드 설정, 의존성, DBML, DB 방언 및 인덱스는 변경 금지다. 검증 중 허용되지 않은 변경이 필요하면 중단한다.

## 6. 검증 및 중단·복구

- 구현계획에서 각 대상 모듈의 정확한 FQCN과 종료 조건을 명시한다. 후보는 `JpaPageContractTest`, `JpaPageOffsetContractTest`, `AbstractJPAAdapterAddAllTest`, `AbstractTreeRestRepositoryTest`, `ShareGroupLockContractTest`, `ShareCacheTtlContractTest`, `ShareCacheKeyContractTest`, `CmRepositoryContractTest`다. `--offline --dry-run`으로 태스크 그래프를 먼저 확인하고, 기존 테스트 기준선과 대상 모듈 컴파일·포맷 검사 결과를 Stage 진입 전에 확보한다. 신규 테스트가 0건이거나 건너뛰면 성공으로 간주하지 않는다.
- 이전 평가에선 `now-cm-repository` 빌드·재컴파일 성공, JPA 페이지 3건·H2 캐시 15건 통과를 확인했다. #202 Worktree에서는 아직 실행하지 않았다. 운영 DB·외부 서비스·GenTest 및 루트 `build`/`test`는 실행하지 않는다.
- 반환·예외 차이를 일으키는 REST 템플릿의 범위는 대표 로컬 검증으로 확인한다. 격리 동시성 테스트는 명시적 트랜잭션과 동기화, 제한된 대기를 사용하고 환경 의존적인 지연을 성공 기준으로 삼지 않는다. 운영 방언·배포 환경의 보증은 범위 밖이다.
- 기준선/검증 실패, §5 범위 밖 변경, 새 설계 결정 필요, 예산 초과, 파괴 작업, 외부 연동, 사용자 변경 충돌 시 `hold=BLOCKED`로 중단한다. 마지막 성공 보고서·커밋을 유지하고 미완료 Stage는 커밋하지 않는다. 롤백 단위는 Stage 커밋이며 복구 실행 역시 별도 허용 범위에서만 한다.
- 분석 기준: `docs/manual/architecture.md`, `docs/manual/source-generation-workflow.md`, `docs/manual/persistence-jpa-guide.md`, `GLOSSARY-MAP.md`, `docs/db/dbml/share.dbml`. `now-cm/GLOSSARY.md` 및 `now-share/GLOSSARY.md`는 Worktree에서 확인되지 않았다. Worktree에 Graphify 그래프가 없어 이번 초안은 소스와 평가 문서로 대조했다.

## 7. 승인 요청

이 작업은 **Batch 모드**로 진행됩니다. Stage 1~4 까지는 자동 승인되므로, 이 계획서를 승인하시면 해당 범위가 사전 일괄 승인됩니다. 통합(merge·push)과 Issue 종료는 별도 승인 대상입니다.

승인 예: **“#202 수행계획서 v1을 Batch 모드로 승인합니다. Stage 1~4를 사전 일괄 승인합니다.”** `HIGH`의 구현계획 및 소스 수정·Stage 커밋 승인은 다음 게이트에서 별도로 받는다. 최종 승인도 별도다.
