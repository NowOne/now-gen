# 실패한 항목의 재시도와 만료 선점 복구

[GitHub #35](https://github.com/NowOne/now-gen/issues/35) · [REQ-074](../../../docs/requirements/coverage.md#req-074) · 2027-01-02 · 기준 `b8e5ccf`의 `local/task35` 작업본

## 변경 결과

[내장 스케줄러](../../../docs/design/business.md#실행-실패와-항목별-재시도)는 관리형 작업에서 회차 전체의 예외가 발생한 경우에만 설정한 한도까지 재실행한다. 기존 등록은 정규 주기를 유지한다. 공통 [JobRun](../../../platform/transaction/src/main/java/com/nowone/cm/service/JobRun.java)에서 성공·재예약·실패·선점 제외·선점 오류를 구분한다. [웹훅 처리](../../../components/content/application/src/main/java/com/nowone/cms/service/impl/DefaultCmsWebhookEventService.java)는 10분이 지난 선점을 회수할 때 구독별 한도를 확인하고 실패 기록과 재예약을 함께 커밋한다. 수동 재시도와 기존 처리 건수 반환 계약을 유지한다.

## 수락 조건 확인

- 변경 전 웹훅 시험 30건은 통과했지만 새 중단 복구 시험에서는 즉시 전송 0건을 기대한 시점에 1건을 전송했다. 수정 후 자동 재시도 0회인 구독은 실패 상태로 남고, 1회인 구독은 첫 실패 후 1분 뒤로 예약하며 두 번째 선점까지 만료되면 멈춘다. 기존 즉시 복구 기대값도 이 조건에 맞게 수정했다.
- [전달 통합 시험](../../../components/content/application/src/test/java/com/nowone/cms/service/impl/CmsWebhookDeliveryIntegrationTest.java)에서 첫 항목의 성공을 커밋하고 다음 항목의 전송 중단을 재현했다. 첫 항목은 한 번만 전달됐고 중단된 항목만 같은 멱등 키로 재전송됐다. 만료 경계 시각, 중복 회수, 재선점 뒤 이전 호출의 늦은 성공·실패를 검증했다. [워커 시험](../../../components/content/application/src/test/java/com/nowone/cms/service/worker/CmsWebhookWorkerIntegrationTest.java)에서는 H2 저장소를 유지한 채 워커의 Spring 컨텍스트를 닫고 다시 시작했다.
- 저장소 선점 오류를 정상 제외로 집계하면 일부 실패가 성공으로 보이던 문제도 재현했다. 오류 한 건과 성공 한 건은 부분 성공이며 처리 수는 1건이다. 다른 실행자가 먼저 선점한 건은 오류 없이 제외한다.
- [회차 재시도 시험](../../../platform/scheduler/src/test/java/com/nowone/cm/scheduler/JobRetryTest.java)에서 1초·2초·3초 상한 대기, 소진 및 성공 뒤 정규 주기 복귀를 확인했다. 별도 Spring 실행 시험에서는 80ms와 160ms로 설정한 두 번의 재시도와 1,500ms 정규 주기의 실제 호출 간격이 각각 99ms, 161ms, 1,501ms였다. [기존 동시 실행 시험](../../../platform/scheduler/src/test/java/com/nowone/cm/scheduler/JobConcurrencyTest.java)에서 중복 선점과 대기 한도, 재시작 시 누락한 회차를 임의로 재생하지 않는 동작을 확인했다. 누락 일정별 재개 방식 선택은 [#36](https://github.com/NowOne/now-gen/issues/36) 범위다.

## 검증과 제약

- OpenJDK 25에서 스케줄러 22건, 공통 서비스 15건, 웹훅 36건이 모두 통과했다. Java 색인, 요구사항 검증표와 문서 검사도 통과했다.
- 외부 전송은 시험 대역을 사용했다. 실제 운영 프로세스 강제 종료, 운영 DB와 Native Image는 시험하지 않았다. 수신처 반영 직후 송신 측 성공 커밋 전에 중단되면 다시 전송될 수 있다. 수신처도 이벤트 OID 기반 `Idempotency-Key`로 중복 반영을 막아야 한다. 회차 재시도 횟수는 메모리에서 관리하고 항목별 상태와 예약은 DB에 보존한다.

## 전체 회귀 검사

최종 `python -B project-test changed` 결과는 13개 도메인을 포함해 1,303건 통과, 실패·건너뜀·누락·미연결 조건 각 0건이다. 관련 시험 73건과 중복될 수 있어 따로 집계했다. 첫 전체 검사 중 공통 서비스 JAR 재빌드와 관리자 시험이 겹쳐 파일 읽기 오류 7건이 발생했다. 빌드를 마치고 전체 검사를 단독 재실행해 관리자 시험 9건을 포함한 정상 결과를 확인했다. 최종 근거는 작업 폴더의 `build/test-evidence/20270102-001420-51bfd7a1/result.md`와 `summary.json`에 있다.

```powershell
.\gradlew.bat :now-cm-scheduler:test --rerun :now-cm-service:test --rerun :now-cms-application:test --tests '*CmsWebhookDeliveryIntegrationTest' --tests '*DefaultCmsWebhookEventServiceTest' --tests '*CmsWebhookWorkerIntegrationTest' --rerun --console=plain
python -B project-test changed --plan
python -B project-test changed
```
