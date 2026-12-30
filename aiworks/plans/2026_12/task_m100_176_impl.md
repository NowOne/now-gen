# 구현계획서 v1 — [now-cm-event] 프로젝트 평가 후속 조치: 이벤트 스냅샷 격리·라우팅 계약·문서 생성 복구

- **GitHub Issue / 마일스톤:** [NowOne/now-msa #176](https://github.com/NowOne/now-msa/issues/176) (상위 추적 이슈), V1.0.0 (`m100`)
- **브랜치 / 기준 커밋:** `local/task176` / `733f09e46` (`local/devel` 기준), 워크트리 `D:/now_works/wt/task176/now-msa`
- **작성일 / 분류:** 2026-12-04, HIGH / Batch, `BUG_FIX`, `TEST`, `DOCUMENTATION`.
- **승인 근거:** 작업지시자의 `/todaytodo #176 batch`로 [수행계획서 v1](task_m100_176.md)의 `mode: BATCH`·`batch.approved_stages: 1-6`과 상태 파일의 `workflow.mode: BATCH`·`approvals.batch_approval: APPROVED`를 기록한다. 수행계획서 v1·구현계획서 v1 및 Batch Stage 1~6이 사전 승인되었다.
- **상태:** 승인 완료. 다음 행동은 Stage 1 착수이며, 이 문서 작성 중에는 구현하거나 커밋하지 않는다.

소스 파일명은 [수행계획서 §5](task_m100_176.md#5-허용-파일-목록)의 전체 경로를 따른다. 각 Stage는 검증 증거와 해당 `_stageN.md` 보고서를 같은 Stage 커밋에 담는다. Git 무시 상태 파일은 커밋하지 않으며, 완료한 Stage의 자동 승인 근거를 상태 파일에 별도로 기록한다.

## 1. Stage 1 — EVT-01: `params` 격리 (#177)

| 항목 | 내용 |
| --- | --- |
| 목표 | 두 생성 경로의 `params` 컨테이너를 격리하고 DTO 참조 보존 계약을 문서화한다. |
| 대상 파일 | `AbstractEvent.java`, `AbstractEventContractTest.java`, `now-cm/now-cm-event/build.gradle`(테스트 전용 예외), `aiworks/working/2026_12/task_m100_176_stage1.md` |
| 구체 변경 | 시작 전 워크트리·브랜치·기준 커밋 및 문서 승인 범위를 확인한다. 수동 생성자는 null을 유지하고 null이 아닌 원본은 방어적으로 얕게 복사한 후 변경 불가 맵으로 감싼다. 빌더의 Lombok `@Singular` 로직은 그대로 두고 빈 맵 기본값·항목 복사·변경 불가 계약을 Javadoc에 바로 적는다. `dto`·`beforeDTO`는 원래 참조이며 발행자의 불변 DTO 또는 소비 경계 스냅샷이 필요하다고 명시한다. |
| 테스트 픽스처 | 모듈 `build.gradle`에서 `@SuperBuilder` 테스트 픽스처 컴파일에 필요한 Lombok만 `testCompileOnly`·`testAnnotationProcessor`로 지정하고 기존 `${lombokVersion}`을 재사용한다. 루트 Gradle과 운영(main) 의존성·버전은 변경하지 않는다. |
| 검증 명령 | `./gradlew :now-cm:now-cm-event:test` |
| 완료 판정 | 두 경로에서 발행된 이벤트의 원본 맵을 수정해도 이벤트 값이 바뀌지 않고, 이벤트의 맵 자체는 변경할 수 없다. 수동 생성자의 null은 보존된다. 모듈 테스트 종료 코드 0 및 신규 실패 0을 기록한다. |
| 롤백 단위 | Stage 1 커밋 1개 |

## 2. Stage 2 — EVT-02: 기본 라우팅과 기존 구현 컴파일 (#178)

| 항목 | 내용 |
| --- | --- |
| 목표 | 콜백만 구현하는 하위 클래스를 지원하고 기존 직접 구현의 호환성을 확인한다. |
| 대상 파일 | `AbstractEventListener.java`, `EventListener.java`(계약 Javadoc), `aiworks/working/2026_12/task_m100_176_stage2.md` |
| 구체 변경 | `public void on(E event)`에 내부 상수 `ADD`·`EDIT`·`REMOVE` 기준의 `onAdded`·`onEdited`·`onRemoved` 호출을 구현한다. null 이벤트, null 유형 또는 미지원 유형에서는 아무 콜백도 호출하지 않는다. `now-cm-cmm` 의존성을 추가하지 않는다. 기본 `on`에 Spring 애노테이션을 붙이지 않고, 메서드 애노테이션은 상속되지 않으므로 각 구체 구현에서 유지해야 한다고 문서화한다. |
| 검증 명령 | `./gradlew :now-cms:now-cms-service-default:compileJava`<br>`./gradlew :now-am:now-am-service-default:compileJava`<br>`./gradlew :now-hr:now-hr-service-default:compileJava`<br>`./gradlew :now-share:now-share-service-default:compileJava`<br>`./gradlew :now-ct:now-ct-service-default:compileJava` |
| 완료 판정 | 소비 모듈 5개가 모두 종료 코드 0으로 컴파일된다. 기준선의 구체 리스너 33개 및 도메인 전용 `HrGroupUserEventListener`의 직접 구현은 수정하지 않는다. 콜백만 구현하는 하위 클래스의 컴파일·라우팅은 Stage 3 픽스처로 고정한다. |
| 롤백 단위 | Stage 2 커밋 1개 |

## 3. Stage 3 — EVT-04: 단위 테스트 하네스와 회귀 검증 (#179)

| 항목 | 내용 |
| --- | --- |
| 목표 | 생성 경로별 메타데이터, 격리, 기본 라우팅을 결정적인 모듈 단위 테스트로 고정한다. |
| 대상 파일 | `AbstractEventContractTest.java`, `AbstractEventListenerRoutingTest.java`, `aiworks/working/2026_12/task_m100_176_stage3.md` |
| 구체 변경 | JUnit 5 픽스처를 `src/test/java`에 두고 네트워크·Spring 컨텍스트·DB를 사용하지 않는다. 수동 생성자 미지정/null과 빌더 미지정의 빈 맵 차이, 등록한 메타데이터, `dto`·`beforeDTO`의 참조 동일성 및 두 경로의 맵 격리를 고정한다. `on`을 재정의하지 않고 콜백만 구현한 픽스처에서 `ADD`·`EDIT`·`REMOVE`는 대응 콜백만 호출하고, 미지원 유형·null 유형·null 이벤트는 어느 콜백도 호출하지 않는지 검증한다. |
| 검증 명령 | `./gradlew :now-cm:now-cm-event:test`<br>`./gradlew :now-cm:now-cm-event:build` |
| 완료 판정 | JUnit 회귀 케이스가 실제 실행되고 `test`·모듈 `build`가 종료 코드 0을 반환한다. `NO-SOURCE`는 통과 증거로 인정하지 않고 신규 실패·기준선 초과 실패가 없어야 한다. |
| 롤백 단위 | Stage 3 커밋 1개 |

## 4. Stage 4 — EVT-03: 공개 API Javadoc 복구 (#180)

| 항목 | 내용 |
| --- | --- |
| 목표 | 기준선의 Javadoc 오류 6건·경고 2건을 해소하고 공개 타입 문서 생성을 복구한다. |
| 대상 파일 | `AbstractEvent.java`, `AbstractEventListener.java`, `AbstractEventHistoryService.java`, `EventListener.java`, `EventPublisher.java`, `EventHistoryService.java`, `aiworks/working/2026_12/task_m100_176_stage4.md` |
| 구체 변경 | `com.bandisnc.cm.event.*` 참조를 `com.nowone.cm.event.*`로 교체하고 잘못 닫힌 단락과 목록 구조를 수정한다. `AbstractEventHistoryService`·`AbstractEventListener`의 기본 생성자는 기존 접근 수준과 빈 동작을 보존하면서 문서 주석을 추가한다. 이 Stage에서 소스 로직은 바꾸지 않는다. |
| 검증 명령 | `./gradlew :now-cm:now-cm-event:javadoc`<br>`./gradlew :now-cm:now-cm-event:spotlessJavaCheck` |
| 완료 판정 | 종료 코드 0, 기준선 진단 8건 해소, `now-cm/now-cm-event/build/docs/javadoc/` 아래 대상 공개 타입 6개의 HTML 생성 및 수정한 링크 확인을 기록한다. |
| 롤백 단위 | Stage 4 커밋 1개 |

## 5. Stage 5 — EVT-05: 대상 검증 헬퍼 (#181)

| 항목 | 내용 |
| --- | --- |
| 목표 | 대상 미확정 이벤트의 생성을 막지 않으면서 소비 경계가 대상 필드를 명시적으로 검증할 수 있게 한다. |
| 대상 파일 | `AbstractEvent.java`, `AbstractEventTargetValidationTest.java`, `aiworks/working/2026_12/task_m100_176_stage5.md` |
| 구체 변경 | `hasValidTarget()`은 `eventType`·`getTargetType()`·`getTargetOid()` 모두 null도 blank도 아닐 때만 `true`를 반환한다. 각 필드에 null 또는 blank가 있을 때 `false`, 모두 유효할 때 `true`, 대상 미확정 이벤트도 생성 가능하다는 점을 테스트한다. 이력 저장 등 소비 경계에서 선택적으로 사용한다는 계약을 문서화하되 소비 모듈에는 적용하지 않는다. |
| 검증 명령 | `./gradlew :now-cm:now-cm-event:test`<br>`./gradlew :now-cm:now-cm-event:build`<br>`./gradlew :now-cm:now-cm-event:javadoc`<br>`./gradlew :now-cm:now-cm-event:spotlessJavaCheck` |
| 완료 판정 | 대상 검증 회귀 및 기존 계약 테스트가 통과하고, 모듈 빌드·Javadoc·Spotless 확인이 종료 코드 0이다. 갱신된 `AbstractEvent` HTML에 헬퍼 계약이 표시된다. |
| 롤백 단위 | Stage 5 커밋 1개 |

## 6. Stage 6 — 소비 모듈 정적 감사·최종 결과보고

| 항목 | 내용 |
| --- | --- |
| 목표 | #182 등록 누락 후보와 #183 컨텍스트 null 경로를 정적 근거로 남기고 미검증 항목을 후속 태스크에 이관한다. |
| 대상 파일 | `aiworks/working/2026_12/task_m100_176_consumer_audit.md`, `aiworks/working/2026_12/task_m100_176_stage6.md`, `aiworks/report/2026_12/task_m100_176_report.md`, `aiworks/todos/2026_12/todo_20261204.md` |
| 구체 변경 | #182는 발행 지점·이벤트·대응 리스너와 `CmsBeanConfig`·`AmBeanConfig`·`HrBeanConfig`의 빈 등록을 대조해 누락 후보와 근거 위치를 남긴다. #183은 `DefaultEventHistoryService`에서 요청 컨텍스트 조회부터 이력 저장까지 따라가며 null 가능 경로와 근거 위치를 남긴다. 격리 Spring 컨텍스트·DB를 요구하는 확인, 등록 변경, 소비 경계 스냅샷 및 헬퍼 적용은 후속 태스크에 이관한다. 최종 보고서에 설계·단계 커밋·변경 범위·검증 성적·미검증 한계를 종합하고 todo를 갱신한다. |
| 검증 명령·방법 | `git status --porcelain`으로 작업 범위를 확인한다. 감사 문서의 각 후보·경로를 명시된 발행 지점·설정·구현과 정적으로 대조하고, 앞 단계의 검증 기록이 §7을 충족하는지 확인한다. 소비 모듈 테스트는 실행하지 않는다. |
| 완료 판정 | 각 감사 항목에 위치·근거·확인 한계·이관 범위가 있고, 최종 보고서·todo와 Stage 6 보고서에 검증 결과 및 미실행 사유가 기록된다. 최종 승인 요청까지만 진행한다. |
| 롤백 단위 | Stage 6 커밋 1개 |

## 7. 검증 명령 및 통과 조건

```bash
./gradlew :now-cm:now-cm-event:test
./gradlew :now-cm:now-cm-event:build
./gradlew :now-cm:now-cm-event:javadoc
./gradlew :now-cm:now-cm-event:spotlessJavaCheck
./gradlew :now-cms:now-cms-service-default:compileJava
./gradlew :now-am:now-am-service-default:compileJava
./gradlew :now-hr:now-hr-service-default:compileJava
./gradlew :now-share:now-share-service-default:compileJava
./gradlew :now-ct:now-ct-service-default:compileJava
```

- 모든 Gradle 명령은 실제 실행 전에 같은 명령에 `--dry-run`을 붙여 작업 그래프를 확인한다. `build`의 하위 작업까지 검사해 금지 작업이 포함되면 실행하지 않고 중단 사유를 기록한다.
- **통과 조건:** Stage별 실행 명령의 종료 코드 0, 신규 테스트 실패 0·기준선 초과 실패 0, 허용 범위 준수, 강제 중단 조건 없음. 사전 기준선은 모듈 `compileJava` 성공, `javadoc` 오류 6건·경고 2건으로 실패이며 Stage 4 이후 `javadoc`은 반드시 0으로 종료해야 한다.
- **검증 증거:** 실제 실행 명령별 종료 코드와 JUnit 실행·성공·실패·오류·건너뜀 건수를 기록한다. 테스트가 없는 명령에는 해당 없음을, 실행하지 못한 검증에는 미실행 사유를 기록한다. dry-run은 실제 실행과 구분한다.
- **금지:** 전체 스위트, GenTest, 관리자 서버 테스트, `spotlessApply`, 운영 DDL, 원격 조작(push/merge/Issue), 운영 의존성·버전 변경. 포맷은 `spotlessJavaCheck`만 확인한다.
- **검증 한계:** JUnit 단위 테스트와 소비 모듈 컴파일은 빈 등록, 커밋·롤백과 이벤트 수신의 연동, 비동기 컨텍스트 전파, DB 이력 저장을 증명하지 않는다.

## 8. 허용 범위 및 승인 게이트

- 변경은 [수행계획서 v1 §5 허용 파일 목록](task_m100_176.md#5-허용-파일-목록)으로 제한한다. 테스트 전용 Lombok 예외 외의 빌드 설정을 바꾸지 않는다.
- 소스 변경 이후에는 `AGENTS.md` §9에 따라 `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .`로 Git 무시 로컬 산출물만 갱신한다. Graphify HTML 생성과 산출물 커밋은 금지하며 실행하지 못하면 사유를 기록한다.
- **예산:** 240분 / 30파일 / 12커밋. 검증 실패, 범위 초과, 미결 설계 결정, 예산 초과, 파괴적 조작이나 외부 조작 필요, 사용자의 미커밋 변경과 충돌이 생기면 즉시 중단한다. 미완료 Stage는 커밋하지 않으며 되돌리기는 별도 승인 후 Stage 커밋 1개 단위로 수행한다.
- **승인 게이트:** Stage 1~6의 사전 일괄 승인으로 최종 결과 승인·통합(merge)·push·Issue 종료를 대신할 수 없다. 각각 별도 승인 대상으로 남긴다.
