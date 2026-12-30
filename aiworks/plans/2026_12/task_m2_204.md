---
mode: BATCH
batch:
  approved_stages: 1-4
  scope: 'aiworks/plans/2026_12/task_m2_204.md §5 허용 파일 목록'
  budget:
    max_minutes: 120
    max_files: 30
    max_commits: 6
  forbidden: '운영 DDL · Issue 조작 · push/merge'
---

# 수행계획서 v1 — GitHub #204: REST 저장소 요청 계약 및 원격 변경 안전성 보완

## 1. 작업 정보와 기준

- 2026-12-06 · [NowOne/now-msa #204](https://github.com/NowOne/now-msa/issues/204) · `m2` (V1.0.0) · `local/task204` · `../wt/task204/now-msa`
- 기준: `local/devel`의 `ad9b046cea79b223fe5b703da89b6cd81d167d29`. 공통 모듈 및 서비스 간 계약 영향으로 `HIGH`이며 `BUG_FIX`, `TEST`, `SECURITY`, `DOCUMENTATION`으로 분류한다.
- 사용자 승인으로 마일스톤을 지정했다. 수행계획서, 구현계획서, 소스 수정 및 로컬 Stage 커밋은 아직 미승인이다. 위 `approved_stages`는 승인 요청 범위이며 승인 증거가 아니다.
- 공식 이슈가 평가 근거다. 상세 평가 보고서는 원본 작업 트리의 로컬 파일로만 참조하며 승인 범위에 복사하거나 커밋하지 않는다.

## 2. 목표 및 수락 조건

| 항목 | 목표 및 수락 조건 |
|---|---|
| RC-01 | `callByType`의 송신·수신이 동일한 `CmmDTO.Request<DataParam>` 계약을 사용한다. 타입과 합성 값이 저장소 대역까지 전달되고 누락 입력은 기존 오류 봉투로 명시적으로 실패하며 저장소를 호출하지 않는다. |
| RC-02 | `getFirst`, `list`, `listWithPage`, `count`가 같은 변환을 사용한다. 이름 있는 옵션, 조건·연산자(스칼라 및 집합), 정렬 우선순위, 페이징, 논리 결합이 수신측 내부 조건으로 보존된다. 지원하지 않는 내부 전용 옵션은 조용히 무시하지 않고 명시적으로 거부·문서화한다. |
| RC-03 | RC-03 평가 흐름인 부모 이동·순서 변경은 REST를 조합한 경우 루트(빈 부모 값 포함)와 비루트 모두 첫 원격 쓰기 전에 차단한다. 기존 비루트 거부와 로컬 저장소의 정상 변경을 유지한다. 다른 트리 업무 명령은 이번에 다시 설계하지 않는다. |
| RC-08 | 격리된 Spring/Jackson 계약 테스트에서 요청 본문부터 서버 저장소 위임 및 응답 매핑을 검증한다. 정상 페이지·미존재·빈 HTTP 본문·원격 오류를 구분한다. 해당 조건을 만족하기 위한 국소 응답 수정 외 범용 오류 정책 개편은 제외한다. |
| RC-10 | **이번에는 배포하거나 경로를 신규 노출하지 않는다.** 서비스 신원·작업별 권한·전송 보안 및 서버 소유 필드 검증을 실제 조립 전 필수 조건으로 문서화한다. 배포 인가 검증은 완료로 표시하지 않는다. |

## 3. 채택안과 제외 범위

- 현행 URL, HTTP 메서드, `CmmDTO.Response` 봉투 및 도메인 저장소 SPI를 유지한다. 검색에서는 내부 객체를 직접 직렬화하지 않고 서버가 받는 전송용 모델로 변환한다. 구체 타입·테스트 픽스처는 구현계획서에서 확정한다.
- 원격 트리 이동 수요가 확인되지 않았으므로 쓰기 전에 중단하는 안을 채택한다. 단일 원격 트랜잭션 API 신설, 분산 락, 재시도 도입은 하지 않는다.
- RC-04~07·09의 일반 개선, 생성 템플릿 재생성, 배포·인프라·운영 DDL·공유 DB·실제 외부 서비스 접근은 제외한다. 전역 Jackson/보안 설정과 의존성 버전은 변경하지 않는다. 테스트에 필요한 기존 표준 의존성을 선언해야 한다면 §5의 모듈 `build.gradle`에서 테스트 범위로만 다룬다.
- #203이 `AbstractTreeService.java`의 상태 변경을 별도로 작업 중이다. #204는 부모 이동·순서 변경 경계만 다룬다. 구현 진입 전과 Stage 3 시작 전에 #203의 기준점과 변경 구간을 다시 대조한다. 실제 충돌 또는 범위 변경이 확인되면 `hold=BLOCKED`로 중단하고 대안을 임의 적용하지 않는다. 원본 작업 트리 또는 다른 Worktree의 수정본을 가져오지 않는다.

## 4. 단계 및 검증 계획

| Stage | 작업 | 성공 증거 |
|---|---|---|
| 1 | `callByType` 본문과 누락 입력 계약 | 해당 클라이언트 요청을 읽은 동일 형식의 서버 대역이 타입과 값을 받음. 잘못된 결과를 내는 기존 케이스가 회귀 테스트로 고정됨 |
| 2 | 4개 원격 검색 경로의 공통 전송 변환 | 서버 입력에서 재구성한 조건이 송신 의도와 같음. 집합·정렬·페이지·미지원 옵션 및 기존 기본값에 대한 테스트 통과 |
| 3 | 루트·비루트 원격 트리 이동 중단 | REST 대역에 원격 쓰기 0건, 기존 비루트 테스트 유지, 로컬 트리 서비스의 관련 회귀 테스트 통과 |
| 4 | HTTP 응답 경계 회귀 검증 및 배포 전제 문서화 | 동일 매퍼와 격리된 Spring 대역에서 정상 페이지·미존재·빈 본문·원격 오류를 구분. 조립 전 보안 전제와 미검증 사실 명시 |

구현 직전 승인된 Worktree에서 대상 Gradle 태스크를 dry-run으로 검사하고 오프라인 회귀 기준선을 남긴다. 평가 당시 REST 테스트 2건 통과는 참고값이며 Worktree 기준선으로 대체하지 않는다. 각 Stage는 필요한 `:now-cm:now-cm-restclient-service` 대상 테스트를 수행하고, 검색·트리 변경 Stage는 각각 `:now-cm:now-cm-data`, `:now-cm:now-cm-service`의 관련 테스트도 확인한다. 최종 검증에서는 대상 패키징, 관련 테스트 및 Spotless의 검사 태스크를 실행한다. 정확한 명령·테스트 필터는 승인 전 구현계획서에서 고정한다.

검증 책임은 Orchestrator에 있다. Exit code, JUnit XML, 대상 diff를 각 단계에서 확인하고 검증된 변경만 승인 범위 안에서 로컬 커밋한다. 루트 전체 `build/test`, GenTest, 외부 HTTP, 운영 서버 기동은 실행하지 않는다. Graphify는 소스 변경 후 HTML을 만들지 않는 갱신으로 확인하되 산출물은 Stage 커밋에 넣지 않는다.

## §5 허용 파일 목록

아래는 상한이며 전부 변경한다는 뜻은 아니다. 경로는 Worktree 루트 기준이다. 아래에 없는 파일 또는 파일명 변경이 필요하면 Stage를 중단하고 재승인한다.

| 범위 | 허용 경로 |
|---|---|
| REST Gradle(테스트 의존성만) | `now-cm/now-cm-restclient-service/build.gradle` |
| REST 클라이언트 | `now-cm/now-cm-restclient-service/src/main/java/com/nowone/cm/restclient/AbstractRestClient.java`, `now-cm/now-cm-restclient-service/src/main/java/com/nowone/cm/restclient/AbstractCmRestClient.java`, `now-cm/now-cm-restclient-service/src/main/java/com/nowone/cm/restclient/AbstractTreeRestRepository.java` |
| REST 서버 | `now-cm/now-cm-restclient-service/src/main/java/com/nowone/cm/restclient/controller/AbstractRepositoryRestController.java` |
| REST 테스트 | `now-cm/now-cm-restclient-service/src/test/java/com/nowone/cm/restclient/AbstractRestClientContractTest.java`, `now-cm/now-cm-restclient-service/src/test/java/com/nowone/cm/restclient/AbstractTreeRestRepositoryTest.java` |
| 검색 변환 및 테스트 | `now-cm/now-cm-data/src/main/java/com/nowone/cm/data/search/SearchParam.java`, `now-cm/now-cm-data/src/main/java/com/nowone/cm/data/search/SearchInput.java`, `now-cm/now-cm-data/src/test/java/com/nowone/cm/data/search/RestSearchContractTest.java` |
| 트리 서비스 경계 | `now-cm/now-cm-repository/src/main/java/com/nowone/cm/persistence/CmTreeRepository.java`, `now-cm/now-cm-service/src/main/java/com/nowone/cm/service/abst/AbstractTreeService.java`(부모 이동·순서 변경 경계만), `now-cm/now-cm-service/src/test/java/com/nowone/cm/service/abst/TreeMoveCapabilityTest.java` |
| 계약·업무 문서 | `docs/manual/architecture.md`(REST 절만), `aiworks/todos/2026_12/todo_20261206.md`, `aiworks/plans/2026_12/task_m2_204.md`, `aiworks/plans/2026_12/task_m2_204_impl.md`, `aiworks/working/2026_12/task_m2_204_stage{1,2,3,4}.md`(4개), `aiworks/report/2026_12/task_m2_204_report.md` |
| 로컬 상태(커밋 금지) | `.scratch/workflow/state/task_github_204.md` |

## 6. 위험, 롤백 및 승인

- 전송 모델이 달라지므로 서버 계약과 고정된 샘플로 하위 호환 영향부터 확인한다. 원격 트리 이동 거부는 의도된 제한이며 로컬 구현에는 그대로 적용하지 않는다.
- Stage 단위 원복이 가능하도록 검증·보고서와 해당 Stage 소스를 같은 로컬 커밋에 담는다. 검증 실패·범위 초과·미결 설계·예산 초과·파괴적 조작·외부 조작 필요·사용자 변경 충돌 중 하나라도 발생하면 자동 진행을 중단한다. 예산은 Stage 자동 실행의 허용 상한이지 임의 종료 시각이 아니다.
- `Hyper-Waterfall`과 `Skill Router`를 적용했고, `verification-planning`으로 검증 경로를 정리했다. `java-coding-standards`와 `tdd`는 설치 목록을 확인했으며 구현 승인 후 필요한 단계에서 적용한다.
- 현재 요청하는 승인은 **수행계획서 v1 및 지정된 Stage 범위의 사전 일괄 승인**이다. HIGH 작업이므로 구현계획서 v1 및 소스 수정·Stage 커밋 승인은 다음 별도 게이트다. 최종 결과 승인, 통합·push 및 Issue 종료는 자동 승인 범위 밖이다.
