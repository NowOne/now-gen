---
mode: BATCH
batch:
  approved_stages: 1-3
  scope: 'aiworks/plans/2026_12/task_m2_203.md §5 허용 파일 목록'
  budget:
    max_minutes: 120
    max_files: 30
    max_commits: 6
  forbidden: '운영 DDL · Issue 조작 · push/merge'
---

# #203 수행계획서 v1 — 트리 편집 무결성 및 HR 부서 비활성화 검증

- 공식 이슈: [GitHub NowOne/now-msa #203](https://github.com/NowOne/now-msa/issues/203) · 마일스톤 `m2` (V1.0.0) · 담당자 `NowOne`
- 위험도: **HIGH** (`BUG_FIX`, `TEST`). 공통 트리 서비스의 확장점과 HR·Share 소비자를 함께 점검한다.
- 작업 브랜치: `local/task203` (`local/devel`의 `62c98028d1b7f53a5ef1c9e01f378271da4db702` 기준). 워크트리: 원본 기준 `../wt/task203/now-msa`.
- 상태: **수행계획 승인 대기**. Batch 범위는 제안이며 아직 승인되지 않았다.

## 1. 배경 및 확인 근거

- SVC-01: `AbstractTreeService.processEdit`는 부모가 생략된 하위 노드 편집에서 루트 구조를 계산할 수 있다. `ShareGroupJPAdapterRepository.updateToEntity`는 `parentOid == null`이면 기존 부모를 유지하면서 계산된 경로·깊이를 저장할 수 있다. 실제 DB 저장 결과는 미확인이다.
- SVC-02: `AbstractTreeService.processChangeUseYn`이 기존 변경 전 검증 인자에 `null`을 넘겨 `DefaultHrGroupService.changeUseYn`이 `HrGroupValidator`의 대표 부서 규칙을 연결하지 못한다. 평가의 HR 테스트에서 업무 예외 미발생 두 건을 확인했다.
- 평가 기준선(2026-12-06, `2f7a327d3`): `now-cm-service:build` 종료 0(테스트 `NO-SOURCE`). HR 선택 테스트 19건 중 7건 성공, 12건 실패(업무 예외 미발생 2, 저장소 대역의 `null` 반환 3, 기본형 인자의 Mockito 매처 오류 3 및 후속 오류 4). 워크트리 기준과 평가 커밋 사이의 대상 서비스·Share 및 루트 Gradle 진입 파일 diff는 없었다. 이번 초안 단계에서 테스트를 재실행하지 않았으므로 최신 실행 통과로 취급하지 않는다.
- 기준 문서: `docs/manual/architecture.md`, `docs/manual/source-generation-workflow.md`, `docs/db/dbml/share.dbml`, `docs/db/dbml/hr.dbml`, 대표 부서 ADR, `GLOSSARY-MAP.md`, `docs/specs/now-hr/GLOSSARY.md`, `docs/specs/now-share/GLOSSARY.md`. `now-cm/GLOSSARY.md` 및 도메인 루트의 HR·Share 용어집은 없으며, Graphify 그래프도 이 워크트리에는 없다.

## 2. 목표와 수락 조건

1. Share 하위 그룹의 속성 편집은 DB에 저장된 `parentOid`, `fullPath`, `nodeDepth`, `sortOrder`를 보존한다. 명시적 부모·순서 변경은 기존 `changeParentOrder`에서 처리하고, 유효한 이동의 경로·깊이·형제 정렬과 실패 시 원자성을 격리 DB에서 확인한다.
2. HR에서 현재 대표 부서가 대상 또는 하위 부서이면 비활성화를 업무 예외로 거절하고 저장·이벤트가 없어야 한다. 대표 부서가 없는 정상 변경, 활성화 및 변경 불필요 경로는 기존 동작을 유지한다.
3. 평가에서 실패한 HR의 두 기존 테스트 클래스는 대역과 기본형 매처를 정리한 뒤 전건 통과한다. 공통 변경 전 계약과 Share 편집/이동 경계에 회귀 검증을 추가한다. 기존 API 시그니처·스키마·운영 설정은 변경하지 않는다.

## 3. 구현 방향과 제외 범위

- **Share에만 일반 편집 제약 적용:** 기존 노드의 구조 필드를 저장 명령에 사용한다. 부모 생략(`null`)은 변경하지 않음으로 해석한다. 명시적 부모를 현재 부모와 비교할 때만 기존 루트 정규화를 적용하며, 실제 부모가 달라지는 입력은 쓰기 전에 업무 예외로 거절한다. 별도 순서 변경은 기존 이동 경로를 사용한다. 관리자 GraphQL 스키마에 `changeParentOrder`가 이미 존재한다. 공통 `processEdit`의 다른 도메인 호출 규약은 바꾸지 않는다.
- **공통 서비스에 기존 서명을 유지하는 보호된 확장점:** 기존 변경 전 검증 콜백을 상태 변경 경로에서 사용할 수 있게 한다. HR은 비활성화 전 검증을 연결하고, Share 등 검증기를 전달하지 않는 기존 호출자는 기존 동작을 유지한다.
- SVC-03~09는 별도 추적 항목이다. 단, SVC-06 중 이번 두 결함을 검증하는 시험 대역 복구와 회귀 테스트만 포함한다. 권한 동작, 루트 동시 정렬 정책, 공개 GraphQL 계약, DBML 및 운영 DDL, 운영 데이터 보정, 다른 도메인 일괄 수정은 제외한다.

## 4. 단계와 증거

| Stage | 수행 범위 | 완료 증거 |
| --- | --- | --- |
| 1 | 공통 변경 전 검증 확장점, HR 정책 연결, 기존 실패 대역 복구 | 공통 회귀와 HR 두 선택 클래스 성공. 업무 예외 경로에서 저장·이벤트가 없어야 하고 정상 변경은 유지한다. |
| 2 | Share 일반 편집의 구조 보존과 이동 분리 | Share 단위 테스트로 부모 생략·동일 부모·명시적 구조 변경 및 미존재의 의미를 확인한다. 기존 이동 호출 경로 유지 확인. |
| 3 | Share-저장소 격리 통합 검증 및 세 모듈 품질 확인 | 단일 인메모리 H2에서 편집 재조회, 정상 이동 후 하위 구조 일치, 변경 실패 후 원래 값 유지. 대상 `spotlessCheck`와 관련 선택 테스트를 검증한다. |

단계별 정확한 Gradle 명령과 테스트 케이스는 별도 구현계획에 확정한다. 기본은 저장소 루트에서 대상 태스크를 **오프라인·테스트 FQCN 지정**으로 실행하고, 대역으로 분리할 수 없는 저장·롤백만 H2로 확인하는 것이다. HR 테스트 2종은 Stage 1에서 기존 12개 실패를 해결하여 종료 코드 0을 요구한다. 평가 기준선의 실패는 허용 목록이 아니다. Share 경로 갱신은 생성자에 전달된 native SQL을 실행하므로, 운영 DB용 SQL 대신 H2에서 동등한 테스트 전용 SQL을 주입해 공통 트랜잭션을 검증한다. 이 검증은 운영 DB SQL 자체나 동시성을 보증하지 않는다. 범위 안에서 실제 저장·롤백 증거를 확보할 수 없으면 대역으로 바꿔 통과 처리하지 않고 중단한다. 운영 서버, 공유 DB, 루트 전체 테스트, GenTest, 의존성 다운로드를 위한 외부 접속은 실행하지 않는다.

## 5. 예상 영향 범위 — 허용 파일 목록

아래 파일만 변경할 수 있다. 생산 소스는 세 클래스에 한정하고, Share의 빌드 파일은 **기존 저장소 어댑터 및 기존 버전의 H2를 통합 검증용 test 의존성으로만 연결**하는 변경만 허용한다. 새 운영 의존성은 추가하지 않는다.

```text
now-cm/now-cm-service/src/main/java/com/nowone/cm/service/abst/AbstractTreeService.java
now-cm/now-cm-service/src/test/java/com/nowone/cm/service/abst/AbstractTreeServiceTest.java
now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupService.java
now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrGroupLifecyclePolicyTest.java
now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrGroupServiceTest.java
now-share/now-share-service-default/src/main/java/com/nowone/share/service/impl/DefaultShareGroupService.java
now-share/now-share-service-default/src/test/java/com/nowone/share/service/impl/DefaultShareGroupServiceTest.java
now-share/now-share-service-default/src/test/java/com/nowone/share/service/impl/ShareGroupTreeIntegrationTest.java
now-share/now-share-service-default/build.gradle
aiworks/todos/2026_12/todo_20261206.md
aiworks/plans/2026_12/task_m2_203.md
aiworks/plans/2026_12/task_m2_203_impl.md
aiworks/working/2026_12/task_m2_203_stage1.md
aiworks/working/2026_12/task_m2_203_stage2.md
aiworks/working/2026_12/task_m2_203_stage3.md
aiworks/report/2026_12/task_m2_203_report.md
.scratch/workflow/state/task_github_203.md
```

상태 문서는 로컬 추적용이며 커밋하지 않는다. 원본 워크트리의 미추적 평가 보고서는 옮기거나 커밋하지 않는다. 파일 범위·테스트 경로·수락 조건의 추가 변경이 필요하면 자동 진행을 중단하고 재승인을 받는다.

## 6. 승인, 중단과 롤백

- 현재 요청은 **수행계획 v1 및 Stage 범위 승인**이다. 승인 후에도 별도 구현계획을 작성해 승인받는다. 소스 수정 및 단계 커밋 승인 전에는 구현하지 않는다.
- Stage 검증 종료 코드 0과 신규/기준선 초과 실패 0, 허용 파일 준수, 해당 Stage 로컬 커밋이 다음 단계의 조건이다. 검증 실패, 범위 밖 변경, 미결 설계, 예산 초과, 외부 연동, 파괴적 조작 또는 기존 변경 충돌 시 보류하고 사용자에게 확인한다.
- 롤백 단위는 검증된 Stage 커밋이다. 미완료 Stage는 커밋하지 않는다. 자동 되돌리기, 브랜치 삭제, 통합·push·Issue 종료는 승인하지 않은 상태에서 실행하지 않는다.
