# 내장 스케줄러의 실행 범위와 중복 처리

[GitHub #34](https://github.com/NowOne/now-gen/issues/34) · [REQ-073](../../../docs/requirements/coverage.md#req-073) · 2027-01-01 · 기준 `f249a10`에서 분기한 `local/task34` 작업본

## 동작

기존 등록 방식은 같은 회사와 작업 이름의 실행이 겹치면 다음 호출을 건너뛴다. CMS 예약 발행은 회사마다 따로 선점한다. 관리형 작업의 개발자는 [등록 계약](../../../platform/transaction/src/main/java/com/nowone/cm/service/JobScheduler.java)에서 범위와 처리 방식, 대기 건수 및 시간을 지정한다. [설정 예시와 동작 범위](../../../docs/design/business.md#같은-시간에-도착한-작업-처리)를 참고한다. 관리자가 지정할 수 있는 인수 및 예약 파일 형식은 유지했다.

## 수락 조건별 검증

- 변경 전 [중복 실행 시험](../../../platform/scheduler/src/test/java/com/nowone/cm/scheduler/JobConcurrencyTest.java)에서 같은 회사의 중복 1건까지 실행되어 예상 2회 대신 3회가 기록됐다. 변경 후 같은 회사의 두 번째 호출을 건너뛰고 다른 회사의 호출을 실행해 2회가 됐다. 앞선 작업이 끝난 뒤에는 다시 실행됐다.
- 기본 조합 외에 전역·회사·작업·업무 키별로 실행 대상을 비교했다. 병렬 방식은 같은 인수의 실행이 겹쳤다. 대기는 같은 요청 두 건의 순서를 유지했고 병합은 그중 한 건만 남겼다. 전역 범위에서도 회사·작업 이름·인수가 다르면 합치지 않았다. 대기 한도 5건을 넘긴 호출과 30밀리초의 대기 시간을 넘긴 호출은 실행하지 않았다.
- 대기 도중 인터럽트와 예약 교체, 업무 예외 이후의 선점 해제를 확인했다. 1초 주기 예약 파일의 수정 시각을 60초 전으로 설정하고 새 스케줄러에서 복원했다. 즉시 재실행 없이 1초 후 시작하는 트리거 하나만 등록됐다. 실제 CMS 발행·웹훅 시험에서는 두 워커의 중복 선점과 개별 항목 실패 후 후속 처리를 확인했다.
- JUnit에서 동시 실행 시험 14건을 한 JVM 안에서 20회 반복해 280회 통과했다. 별도 반복 횟수는 아래 시험 집계에 합산하지 않았다.

## 판정과 재현

**최종 통과** · 계약 시험 수정 후 `python -B project-test changed`로 13개 도메인을 다시 검사했다. 1,303건 통과, 실패·건너뜀·누락·미연결 조건 각 0건이다. 로컬 기록은 `build/test-evidence/20270101-234959-60b52220/result.md`와 같은 폴더의 `summary.json`에 있다. 아래 직접 실행한 시험은 전체 집계와 중복될 수 있어 합산하지 않는다.

- OpenJDK 25에서 스케줄러 18건, 공통 서비스 15건, CMS 38건, 전자결재 작업자 6건, 관리자 예약 2건이 통과했다. 실패·오류·건너뜀은 0건이다. 첫 관리자 검사와 전체 검사 간 결과 파일 경합은 순차 재실행으로 해소했다. Java 색인과 문서 검사도 통과했다.
- 최초 `python -B project-test changed`의 13개 도메인 포함 결과는 1,301건 통과, 1건 실패, 누락·건너뜀 0건이다. 로컬 실행 기록은 `build/test-evidence/20270101-232955-0561ec34/result.md`와 같은 폴더의 `summary.json`에 있다.
- [기존 CMS GraphQL 계약 시험](../../../solutions/admin/src/test/java/com/nowone/cms/graphql/CmsContentGraphQlContractTest.java)은 입력 필드 두 개를 기대한다. [실제 스키마](../../../components/content/graphql/src/main/resources/graphqlall/cms/cms.content.graphqls)에는 전자결재 연동 커밋 `1e4ffee`에서 추가한 `reviewTarget`도 있다. #34 변경이 없는 `local/devel`의 `f249a10`에서 동일 시험을 단독 실행해 12건 중 같은 1건의 실패를 재현했다. 실제 스키마는 유지하고 계약 시험을 수정했다. 최상위 입력은 콘텐츠 ID·의견·선택적 결재 대상으로 한정했다. 조회와 입력의 결재 대상은 각각 요청 ID, 작업본 ID, 결재 버전의 이름과 타입 및 필수 여부가 일치해야 한다. 수정 후 CMS 계약 시험 13건과 관리자 예약 2건, 스케줄러 18건이 통과했다.
- 단일 JVM의 내장 실행자 기준이다. 운영 서버의 강제 종료, 여러 JVM의 분산 선점과 Native Image는 시험하지 않았다. 항목별 재시도와 만료 선점 복구는 [#35](https://github.com/NowOne/now-gen/issues/35), 누락 일정 재개 규칙은 [#36](https://github.com/NowOne/now-gen/issues/36)에서 다룬다.

```powershell
.\gradlew.bat :now-cm-scheduler:test --rerun :now-cm-service:test --rerun :now-cms-application:test --tests '*CmsSchedulerTest' --tests '*CmsPubEventWorkerIntegrationTest' --tests '*CmsWebhookWorkerIntegrationTest' --rerun :now-approval-application:test --tests '*ApprovalWorkerTest' --rerun :now-admin-mvc-server:test --tests '*AdminScheduleControllerTest' --rerun --continue --console=plain
python -B project-test changed
.\gradlew.bat :now-admin-mvc-server:test --tests '*CmsContentGraphQlContractTest' --rerun
```
