# 중단 중 누락된 일정의 재개 방식 선택

[GitHub #36](https://github.com/NowOne/now-gen/issues/36) · [REQ-072](../../../docs/requirements/coverage.md#req-072) · 2027-01-02 · `58f0135` 기준 `local/task36` 작업본

## 변경 결과

[내장 스케줄러의 관리형 작업](../../../docs/design/business.md#중단-중-놓친-예약-재개)에 개발자가 재개 방식과 대상 시각을 받는 콜백을 등록한다. 기존 등록 방식은 유지했다. 첫 적용 업무인 CMS 웹훅은 FIRE_ONCE로 대기 항목을 한 번 조회한다. 조회 건수와 개별 항목의 재시도는 기존 제한을 따른다.

## 수락 조건과 결과

[회차 시험](../../../platform/scheduler/src/test/java/com/nowone/cm/scheduler/JobResumeTest.java)에서 예정 시각 1초, 2초, 3초를 놓치고 3.5초에 재개했다. 아래 기대값과 실제 콜백 기록이 일치했다.

| 방식 | 실행 횟수 | 대상 시각(초) |
|---|---:|---|
| SKIP | 0 | 없음 |
| FIRE_ONCE | 1 | 3.5 |
| FIRE_ALL | 3 | 1, 2, 3 |
| LATEST_ONLY | 1 | 3 |
| MANUAL | 재개 전 0, 재개 후 3 | 1, 2, 3 |
| CUSTOM | 2 | 1, 3 |

- 모든 방식에서 4.5초가 다음 예정 시각이었다. 3.6초와 4.499초에 다시 시작해도 처리한 시각이 반복되지 않았다. 첫 인계 중 종료한 경우 두 번째부터 처리했다. 이전 형식의 파일은 과거 회차를 만들지 않았다.
- 중복 선점 시 즉시 반복하지 않았다. [동시 실행 시험](../../../platform/scheduler/src/test/java/com/nowone/cm/scheduler/JobConcurrencyTest.java)에서 대기 건수와 시간 제한을 확인했다. 실패할 때마다 재시작해도 대기 100ms, 150ms 후 두 번으로 재시도가 끝났고 다음 누락분을 처리했다.
- 변경 전에는 다음 예정 시각이 있는 파일을 알 수 없는 속성으로 거절했다. 변경 후 [웹훅 통합 시험](../../../components/content/application/src/test/java/com/nowone/cms/service/worker/CmsWebhookWorkerIntegrationTest.java)에서 상한 10에 11을 요청하면 거절하고 저장값 1을 유지했다. 정규 기동과 세 회차 누락 모두 H2에 저장한 두 건 중 한 건만 전송 대역에 전달했다. 재기동 후 추가 전달은 없었다. [항목별 실패 시험](../../../components/content/application/src/test/java/com/nowone/cms/service/impl/CmsWebhookDeliveryIntegrationTest.java)도 통과했다.

## 검사

관련 시험 85건이 통과했다. 스케줄러 33건, 공통 서비스 15건, CMS 웹훅 37건이며 실패와 건너뜀은 없었다. 요구 검증표와 문서 검사도 통과했다.

13개 도메인을 포함한 전체 회귀 시험은 1,303건 통과, 실패·건너뜀·누락·미연결 조건 각 0건이다. 관련 시험과 중복될 수 있어 합산하지 않았다. 실행 근거는 작업 폴더의 `build/test-evidence/20270102-002910-45036ec1/result.md`와 `summary.json`에 있다.

```powershell
.\gradlew.bat :now-cm-scheduler:test --rerun :now-cm-service:test --rerun :now-cms-application:test --tests '*CmsWebhookDeliveryIntegrationTest' --tests '*DefaultCmsWebhookEventServiceTest' --tests '*CmsWebhookWorkerIntegrationTest' --rerun --console=plain
python -B project-test changed --plan
python -B project-test changed
```

## 적용 한계

단일 JVM과 회사별 예약 파일을 사용했다. 강제 전원 차단, 다중 서버, Native Image와 외부 HTTP는 시험하지 않았다. 회차 중복 방지를 위해 업무 인계 직전에 다음 시각을 저장한다. 저장과 업무 호출 사이에 장애가 나면 해당 회차는 누락될 수 있다. CMS 웹훅은 이후 정규 조회에서 미처리 항목을 다시 찾는다.
