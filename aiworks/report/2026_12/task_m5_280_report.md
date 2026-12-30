# [#280](https://github.com/NowOne/now-msa/issues/280) 그룹별 소속 기간과 이력 검증

부서 이동 시각 200에 이전 부서 인원은 집계에서 빠지고 새 부서에는 한 명이 잡혔다. 같은 사람의 가상 그룹은 250에 바뀌었다. 두 유형 모두 변경 전후의 그룹과 기간이 조회됐다. 기존 서비스와 저장소가 이 조건을 충족해 [조회 통합 시험](../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/HrGroupUserQueryIntegrationTest.java) 두 건을 추가했다. [기능 판정표](../../../docs/prd/now-msa/STATUS.md#req-13)는 구현 커밋 시점의 검증 대기 상태다. [최종 승인과 통합 결과](#local-devel-integration)는 아래에 기록했다.

## 수락 결과

| 조건 | 입력과 관찰값 |
| --- | --- |
| REQ-013.1 | 같은 u1이 부서 A에서 A1로, 가상 그룹 B에서 B1로 이동했다. 99에는 부서가 없고 100부터 A만 한 명이었다. 149에는 가상 그룹이 없고 150부터 B만 한 명이었다. 199와 200의 부서는 A와 A1, 249와 250의 가상 그룹은 B와 B1이었다. 300에 부서는 비고 B1만 남았으며 350에 가상 그룹도 비었다. |
| REQ-013.2 | 종료 처리 후 사용자 이력에서 A [100, 200), A1 [200, 300), B [150, 250), B1 [250, 350)을 유형별로 대조했다. 별도 H2 두 곳에 동일한 소속 키를 넣고 한쪽만 200에 종료했다. 다른 쪽의 종료 시각은 400이었다. |

기준 시각은 JPA의 `findUserCount`에 직접 전달했다. 유효 인원과 `groupList`의 사용자 이력을 따로 읽었다. 회사별 기간은 독립 H2 두 곳으로, 회사 전환과 만료·무효화는 기존 캐시 시험으로 확인했다. 실제 다중 회사 서버 요청부터 스키마 전환까지 잇는 시험은 이번 H2 검사의 범위를 벗어난다. 동적 규칙은 이슈에서 제외했다.

## 재현과 회귀

[계획](../../plans/2026_12/task_m5_280.md)과 [수락 기준](../../../docs/prd/now-msa/ACCEPTANCE.md#req-13)을 적용했다. 아래 명령은 전용 작업 폴더에서 사용했다. 로컬 통합 후 핵심 검사로 두 번째 명령을 다시 실행한다.

```powershell
python -B scripts/worktree.py gradle --offline --console=plain --max-workers=4 -x :now-cm:now-cm-webui:minifyJS :now-hr:now-hr-service-default:compileJava :now-hr:now-hr-service-default:test --rerun :now-hr:now-hr-service-default:spotlessCheck :now-hr:now-hr-inter-default:test --tests "*DefaultHrGroupInterServiceTest" --rerun
python -B scripts/worktree.py gradle --offline --console=plain --max-workers=4 -x :now-cm:now-cm-webui:minifyJS :now-hr:now-hr-service-default:test --tests '*HrGroupUserQueryIntegrationTest' --rerun :now-hr:now-hr-inter-default:test --tests '*DefaultHrGroupInterServiceTest' --rerun
```

- 첫 조회 시험에서 문자열 정렬로 A1이 A 앞에 와 이력 단언 한 건이 실패했다. 그룹 키·시작·종료를 튜플로 비교한 뒤 11건이 통과했다. 기존 시험의 부서 기본값과 단언을 유지했다.
- HR 서비스 333건과 그룹 연동 8건이 통과했다. 실패·오류·생략은 0건이었다. 컴파일, Spotless와 문서 검사도 통과했다. 문서 검사는 기존 Python 패키지와 전용 작업 폴더의 UI 의존성을 준비한 뒤 `python -B scripts/check-docs.py`로 확인했다.
- `now-hr` 기준선과 단계 Gate가 각각 56건을 통과했다. 아키텍처 경계 1건도 통과했다. final은 동일한 후보 트리의 단계 근거와 환경을 대조했다. 실행별 원본은 로컬 `aiworks/quiality/2026-12-28/hyper-waterfall/21-13-47_now-hr` 아래에 있다. 여러 검사에 포함된 동일 시험은 합산하지 않았다.

## 검증 1회차 · FINAL

### 1. 대상과 독립성

[GitHub #280](https://github.com/NowOne/now-msa/issues/280) 최초 승인과 계획 v1에 따라 구현에 참여하지 않은 별도 세션 `/root/verify280`이 검증했다. Standard MEDIUM Batch 1단계, 규칙은 기준 커밋의 AGENTS.md와 독립 검증 절차를 따랐다. 2026-12-28 21:27:52~21:30:07 KST, Windows 11, JDK 25.0.1, Gradle 9.1.0, H2에서 실행했다.

- 작업 폴더 `D:/nowworks/wt/task280/now-msa`, 브랜치 `local/task280`, 기준 `9d867baaef2d2bd5998967f00c022e6fc7dab3ed`
- 검증 HEAD f36aeb51477ed91fc9bb12e84a2f610b72788e1a · 트리 6c4b45b74fab277beb8e5b1584ac3222ad8c9ec5

시작과 종료 시 커밋·트리·인덱스·작업 파일이 일치했고 미추적 파일은 없었다. 계획서와 PRD 진행 현황, Java 통합 시험만 변경됐다.

### 2. 수락 조건과 설계 검토

| ID | 직접 확인한 결과 | 판정 |
| --- | --- | --- |
| REQ-013.1 | `switchesDepartmentAndVirtualGroupAtDifferentInstants`에서 200과 250의 변경이 분리됐다. 시작 전 99·149와 종료 시각 300·350에 해당 유형의 인원이 없었다. 시작 시각인 100·150에는 각 한 명이었다. | PASS |
| REQ-013.2 | 소속 이력의 그룹별 네 기간과 `keepsMembershipPeriodsSeparateAcrossCompanySchemas`의 종료값 200·400을 확인했다. 기존 회사별 캐시 분리·만료·삭제 시험도 통과했다. | PASS |

기존 조회의 부서 유형 기본값을 유지했다. 기존 단언의 완화·삭제나 시험 제외가 없고 PRD 집계가 새 판정 행과 일치했다.

### 3. 검사와 회귀 비교

검증자가 위 품질 폴더의 기준선·단계·최종 `evidence.json`을 직접 확인했다. 기준선과 단계의 사례 ID 및 환경이 일치했다. 두 모듈의 `build/test-results/test`에서 서비스 XML 27개와 연동 XML 한 개를 대조했다. 조회와 연동 19건을 직접 재실행한 뒤 첫 명령의 Spotless 뒤에 `--rerun-tasks`를 추가해 41개 태스크를 새로 실행했다. 서비스와 연동 결과는 위 자체 검사와 일치했다. Gradle 두 명령, 문서 검사와 `git diff --check HEAD~1 HEAD`가 모두 종료 코드 0을 반환했다.

### 4. 결함과 재검증

신규 회귀와 차단 결함은 발견되지 않았다. 첫 회차에서 변경 범위와 기존 시험의 단언을 대조했다.

### 5. 추가 시험과 한계

핵심 소속 전환과 회사별 이력을 다시 확인했다. 필수 검사 누락은 없었다. 회사별 독립 저장소와 캐시를 각각 확인한 범위는 위 수락 결과에 명시했다.

### 6. 회차 판정

- 판정 PASS

검증자가 변경 전후 트리와 시험 결과를 대조해 두 조건의 충족을 확인했다. 결과 기록 이외의 변경이 생기면 해당 검증을 다시 수행한다.

## 승인과 실행 예산

작업지시자가 채팅에서 #280 Batch 최초 실행과 로컬 단계 커밋을 승인했다. 이후 승인 범위와 통합 근거는 아래에 기록했다. 보고서 커밋을 포함해 파일 4개와 커밋 2개를 사용한다. 보고서 작성까지 적극 실행 약 20분으로 120분·35개 파일·6개 커밋 한도 안에 있다.

<a id="local-devel-integration"></a>

## local/devel 통합 검증

2026-12-28 작업지시자가 채팅에서 “#280 최종 승인. 로컬 통합하고 검증 통과하면 이슈 종료해 줘.”라고 승인했다. 승인 메시지와 보고서 커밋을 대조한 뒤 `local/devel`에서 `git merge --ff-only`로 승인한 커밋 `09cf509e59e802c9f83183a56fb871894166eb35`을 통합했다. 통합 트리 `80be8cf240f8c708f03d01256c7296406cc3da86`는 작업 브랜치와 일치했다.

- 위 두 번째 Gradle 명령으로 REQ-013.1과 REQ-013.2를 다시 실행했다. 소속 조회 11건과 그룹 연동 8건이 통과했다. JUnit XML에 실패·오류·생략은 모두 0건이었다.
- `python -B scripts/quality/gate.py qualityGate --domain now-hr --offline` 실행 결과는 PASS였다. 통합 커밋과 Gradle 입력 지문을 대조했다. 로컬 실행 원본은 `aiworks/quiality/2026-12-28/gate/21-41-20_now-hr_qualityGate/summary.json`이다.

문서 검사에서 오류 0건을 확인하고 승인 SHA와 독립 검증 트리를 다시 대조했다. 2026-12-28 21:45:20 KST에 [GitHub #280](https://github.com/NowOne/now-msa/issues/280)을 종료했다. 종료 후 조회한 상태는 `CLOSED`, 사유는 `COMPLETED`였다. [REQ-013](../../../docs/prd/now-msa/STATUS.md#req-13)을 완료로 기록했다.
