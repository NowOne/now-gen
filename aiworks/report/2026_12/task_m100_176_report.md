# 최종 결과보고서 — now-cm-event 스냅샷 격리·기본 라우팅·Javadoc 복구 (#176)

## 1. 요약

- **GitHub Issue / 마일스톤:** [NowOne/now-msa #176](https://github.com/NowOne/now-msa/issues/176) (하위 #177~#183), V1.0.0 (`m100`).
- **작업 브랜치 / 기준 커밋:** `local/task176` / `733f09e46` (`local/devel`).
- **최종 확정 커밋:** `9b26edc29` (Stage 5). Stage 6 최종 보고서·todo 커밋은 작성 시점에 미생성 상태이며, 선행 소비 감사 문서는 별도 커밋 대상이다.
- **승인 범위:** 작업지시자의 `/todaytodo #176 batch`에 따른 Stage 1~6 사전 일괄 승인. [수행계획서 v1](../../plans/2026_12/task_m100_176.md)·[구현계획서 v1](../../plans/2026_12/task_m100_176_impl.md)은 `46ed278ff`에 기록했다. 최종 결과 승인·통합·push·Issue 종료는 별도 승인 대상이다.
- **결과 / 상태 (2026-12-04):** #177~#181 구현·검증 완료, #182·#183은 정적 감사만 완료했다. 모듈 JUnit 29건 모두 통과, Javadoc 오류 6건·경고 2건에서 **0건·0건**으로 복구, 소비 모듈 5개 호환성 컴파일 통과. **최종 승인 대기.**

## 2. Issue #176 요구사항 대비 달성 현황

| 하위 이슈 | 요구사항 | 이번 작업 처리 | 근거 | 미처리 사유 |
| --- | --- | --- | --- | --- |
| [#177](https://github.com/NowOne/now-msa/issues/177) | EVT-01: 이벤트 메타데이터 스냅샷 격리 | 수동 생성 시 `params` 방어 복사·불변화, 빌더 경로 계약 확인 | `4ddb2c918`, [Stage 1](../../working/2026_12/task_m100_176_stage1.md) | DTO와 맵 값의 깊은 복사는 승인 범위 밖 |
| [#178](https://github.com/NowOne/now-msa/issues/178) | EVT-02: 기본 리스너 라우팅 | 표준 3종의 기본 라우팅 추가, 기존 `on` 재정의 유지 | `4ddb2c918`, [Stage 2](../../working/2026_12/task_m100_176_stage2.md), 소비 모듈 컴파일 | 빈 등록 및 런타임 연동은 #182 범위 |
| [#179](https://github.com/NowOne/now-msa/issues/179) | EVT-04: 자동 회귀 테스트 | 모듈 JUnit 테스트 소스 신설, 격리·라우팅·재정의 계약 고정 | `90d77d353`, [Stage 3](../../working/2026_12/task_m100_176_stage3.md) | Spring·DB 통합 테스트는 승인 범위 밖 |
| [#180](https://github.com/NowOne/now-msa/issues/180) | EVT-03: 공개 API Javadoc 생성 복구 | 옛 패키지 링크·HTML 단락·기본 생성자 주석 정리, 대상 HTML 6개 확인 | `362cb4eb2`, [Stage 4](../../working/2026_12/task_m100_176_stage4.md) | — |
| [#181](https://github.com/NowOne/now-msa/issues/181) | EVT-05: 대상 필드 검증 계약 | `hasValidTarget()` 제공, 문서화 및 회귀 테스트 | `9b26edc29`, [Stage 5](../../working/2026_12/task_m100_176_stage5.md) | 생성자 일괄 거부는 채택하지 않음. 소비 경계 적용은 #183 후속 |
| [#182](https://github.com/NowOne/now-msa/issues/182) | 발행 지점과 리스너 등록 대조 | 관리자 서버 설정과 대조해 등록 누락 후보·역방향 불일치 기록 | [소비 모듈 정적 감사 §2~4](../../working/2026_12/task_m100_176_consumer_audit.md) | 소비 모듈 소스 수정 및 격리 Spring 컨텍스트 검증은 별도 태스크 |
| [#183](https://github.com/NowOne/now-msa/issues/183) | 이력 기록의 요청 컨텍스트 의존 정리 | null 역참조·고정 시퀀스·비동기 경계의 근거 및 정책 선택지 기록 | [소비 모듈 정적 감사 §5~7](../../working/2026_12/task_m100_176_consumer_audit.md) | 정책 결정·소비 모듈 수정·Spring/DB 통합 검증은 별도 태스크 |

## 3. Stage별 결과

Java 파일 경로는 `now-cm/now-cm-event/src/{main,test}/java/com/nowone/cm/event/` 기준이다. 줄 번호는 해당 단계 보고서의 기록을 따른다.

| 단계 / 커밋 | 변경 파일·구현 지점 | 그 단계의 검증 결과 |
| --- | --- | --- |
| Stage 1 / `4ddb2c918` (Stage 1~2 합본) | `abst/AbstractEvent.java:57–75,179–184`: 생성 경로 문서와 수동 생성자의 얕은 복사. `abst/AbstractEventContractTest.java`: 생성·격리 계약 6건. `now-cm/now-cm-event/build.gradle:25–27`: 테스트 픽스처의 Lombok 설정만 승인 예외로 추가, 운영 의존성·버전 불변 | Stage 2와 합산 `test` 종료 0, 14/14. 모듈 포맷 적용 후 `spotlessJavaCheck` 종료 0 |
| Stage 2 / `4ddb2c918` | `abst/AbstractEventListener.java:5–16,24–26,35–47`: 기본 라우팅과 재정의 계약. `abst/AbstractEventContractTest.java`: 표준·미지원·null 라우팅 8건(이후 Stage 3에서 분리) | Stage 1과 합산 `test` 종료 0, 14/14. 최종 소비 모듈 5개 호환성 컴파일 종료 0(§5) |
| Stage 3 / `90d77d353` | `abst/AbstractEventContractTest.java:15–113`: 생성 계약 유지. `abst/AbstractEventListenerRoutingTest.java:16–66`: 타입별 콜백·무동작·직접 재정의 우선 계약을 별도 파일로 분리·보강 | `test` 종료 0, 15/15(생성 6·라우팅 9). 검사 재실행과 `build` 모두 종료 0 |
| Stage 4 / `362cb4eb2` | `EventPublisher.java:9`의 리스너 링크, `EventHistoryService.java:20–26`·`EventListener.java:21–26`의 단락, `abst/AbstractEventHistoryService.java:17–18`·`abst/AbstractEventListener.java:28–29`의 기본 생성자 주석 정리. `AbstractEvent.java`는 이 단계에서 수정하지 않았다 | `test` 종료 0, 15/15. `javadoc` 종료 0(오류·경고 0/0, HTML 6개 및 리스너 링크 확인), 검사 재실행과 `build` 종료 0 |
| Stage 5 / `9b26edc29` | `abst/AbstractEvent.java:20–23,208–222`: `hasValidTarget()` 및 생성 호환 문서. `abst/AbstractEventTargetValidationTest.java:13–54`: 정상·null·빈 문자열·공백 판정과 생성 호환 검증 | `test` 종료 0, 29/29(생성 6·라우팅 9·대상 14). `build`·`javadoc`·최종 `spotlessJavaCheck` 종료 0 |
| Stage 6 / 커밋 대기 | 선행 [소비 모듈 감사](../../working/2026_12/task_m100_176_consumer_audit.md)를 인용해 최종 보고서·[2026-12-04 todo](../../todos/2026_12/todo_20261204.md)·Git 무시 Workflow State를 갱신했다. 별도 `_stage6.md`는 이번 지시의 허용 목록에 없어 생성하지 않았다 | `git status --porcelain`으로 변경 범위 확인. Gradle·런타임 검증은 재실행하지 않았다 |

신규 테스트는 총 3개 파일이다. 단계별 포맷 검사 실패와 대상 모듈 한정 `spotlessApply` 실행은 선행 보고서에 기록되어 있다. 이는 계획서의 `spotlessApply` 금지 기재와 다르므로, 최종 `spotlessJavaCheck` 통과와 구분해 남긴다. Stage 6에서는 적용하지 않았다.

## 4. 결정 기록 D1~D6

| 결정 | 채택한 설계 | 채택하지 않은 대안 |
| --- | --- | --- |
| D1 | 수동 생성자는 `params == null ? null : Collections.unmodifiableMap(new LinkedHashMap<>(params))`로 기존 null 정책과 맵 격리를 보장한다. 빌더는 Lombok `@Singular`의 불변 맵을 유지한다. `dto`·`beforeDTO`는 참조를 보존한다 | 범용 깊은 복사, null→빈 맵의 일괄 정규화 |
| D2 | `AbstractEventListener.on(E)`에서 `ADD`→`onAdded`, `EDIT`→`onEdited`, `REMOVE`→`onRemoved`; 그 외 유형·null 유형·null 이벤트는 no-op이다. Spring 애노테이션과 `now-cm-cmm` 의존성은 추가하지 않았다. 기존 구현의 `on`이 우선하며 `HrGroupUserEventListener`도 도메인 전용 유형 2개를 자체 분기한다 | 콜백 수동 라우팅만 유지하거나, 기본 클래스에서 Spring 트랜잭션·비동기 처리를 강제하는 방식 |
| D3 | Spring·DB 없는 JUnit 5 계약 테스트 3개 파일. `testCompileOnly`·`testAnnotationProcessor`만 기존 `${lombokVersion}`으로 구성 | 운영/루트 Gradle 의존성 변경, 모듈 계약 테스트를 Spring 통합 테스트로 대체 |
| D4 | `com.bandisnc.cm.event.*` 참조를 `com.nowone.cm.event.*`로 교체하고 잘못 닫힌 단락·기본 생성자 주석을 수정 | Javadoc 진단 무시, 문서 복구에 라우팅·이력 동작 변경을 포함하는 방식 |
| D5 | `eventType`·`getTargetType()`·`getTargetOid()`가 모두 non-null/non-blank일 때만 참인 `hasValidTarget()`를 소비 경계의 선택적 검사로 제공 | 대상 미확정 이벤트를 모든 생성자에서 일괄 거부 |
| D6 | 소비 모듈 소스는 그대로 두고, 등록 대조와 요청 컨텍스트 의존 경로를 정적 감사로 기록 | 승인 없이 빈 등록·이력 정책 변경 또는 런타임 검증까지 확대 |

## 5. 최종 검증 결과

아래는 선행 검증에서 확정된 Gradle 태스크 결과다. Stage 6에서 새로 실행한 결과가 아니다.

| 명령(Gradle 태스크) | 종료 코드 | 결과 | 근거 |
| --- | ---: | --- | --- |
| `:now-cm:now-cm-event:test` | 0 | JUnit 실행 29 / 성공 29 / 실패 0 / 오류 0 / 건너뜀 0 | [Stage 5](../../working/2026_12/task_m100_176_stage5.md), 모듈 `build/test-results/test/` |
| `:now-cm:now-cm-event:build` | 0 | 테스트 태스크 포함, 해당 실행에서는 `test UP-TO-DATE`로 추가 실행 없음 | [Stage 5](../../working/2026_12/task_m100_176_stage5.md) |
| `:now-cm:now-cm-event:javadoc` | 0 | 기준선 오류 6건·경고 2건 → **오류 0건·경고 0건** | [Stage 4](../../working/2026_12/task_m100_176_stage4.md)·[Stage 5](../../working/2026_12/task_m100_176_stage5.md), 생성 HTML |
| `:now-cm:now-cm-event:spotlessJavaCheck` | 0 | 대상 모듈에만 포맷을 적용한 뒤 최종 검사 통과 | [Stage 5](../../working/2026_12/task_m100_176_stage5.md) |
| `:now-cms:now-cms-service-default:compileJava`<br>`:now-am:now-am-service-default:compileJava`<br>`:now-hr:now-hr-service-default:compileJava`<br>`:now-share:now-share-service-default:compileJava`<br>`:now-ct:now-ct-service-default:compileJava` | 0 | **BUILD SUCCESSFUL** (34 tasks), 5개 소비 모듈 호환성 컴파일 | 최종 소비 모듈 호환성 컴파일 결과 |

`now-cm/now-cm-event/build/docs/javadoc/com/nowone/cm/event/` 기준으로 `EventPublisher.html`, `EventHistoryService.html`, `EventListener.html`, `abst/AbstractEvent.html`, `abst/AbstractEventHistoryService.html`, `abst/AbstractEventListener.html` 6개를 확인했다. `EventPublisher.html`의 리스너 링크와 `abst/AbstractEvent.html#hasValidTarget()`의 링크도 확인했다.

## 6. 소비 모듈 정적 감사 — #182·#183

상세 근거와 후속 검증 제안은 [소비 모듈 정적 감사](../../working/2026_12/task_m100_176_consumer_audit.md)를 참조한다.

**#182 — 리스너 등록과 발행 대조.** AM 10·HR 5·SHARE 2·CMS 13·CT 3, 총 33개 리스너가 모두 `on`을 직접 재정의해 기본 라우팅 추가가 기존 메서드 동작을 바꾸지 않는다. 등록 판정은 저장소의 관리자 서버 설정 기준이다.

| 우선순위 | 정적 감사 결과 |
| --- | --- |
| P0 후보 | `AmEntityHashEventListener` 미등록(발행 3곳, `DefaultAmEntityHashService.java:78,94,113`), `HrGroupUserEventListener` 미등록(발행 2곳, `DefaultHrGroupUserService.java:192,248`) |
| P1 | CMS 13개 전부 미등록. `CmsBeanConfig.java:12–20`의 등록 블록이 통째로 주석 처리됨 |
| P2 | CT 3개 미등록. `now-ct`에 `*BeanConfig`가 없고 관리자 서버 설정에도 등록 근거 없음 |
| 역방향 불일치 | `ShareConfigEventListener`는 등록되어 있으나 `ShareConfig.Event` 발행 지점 0건 |

별도 #182 태스크에서 격리 Spring 컨텍스트로 빈 목록을 확인하고, 실제 트랜잭션의 커밋·롤백에 따른 리스너 호출과 이력 저장을 검증한다. AM P0 후보는 #183의 컨텍스트 정책을 먼저 확인한 뒤 등록을 검토한다.

**#183 — 요청 컨텍스트 null 경로.** `DefaultEventHistoryService.java:32`의 `CmScopedHelper.ctx()` 결과를 null 검사 없이 `:58–60`에서 역참조하며, `:52`의 `requestSeq=1`은 하드코딩이다. 동일 패턴은 이력 저장을 직접 호출하는 아래 네 리스너에도 있어 이력 경로 기준 총 5곳이다.

| 파일 | 컨텍스트 조회 / 역참조 | 고정 시퀀스 |
| --- | --- | --- |
| `AmEntityHashEventListener.java` | `:64` / `:90–91` | `:84` |
| `HrGroupEventListener.java` | `:73` / `:99–100` | `:93` |
| `HrGroupMetaEventListener.java` | `:100` / `:135–136` | `:129` |
| `HrUserMetaEventListener.java` | `:60` / `:95–96` | `:89` |

요청 필터 밖 실행, 컨텍스트 바인딩 없이 제출되거나 `CmRequestContextTaskDecorator`가 적용되지 않는 `@Async` 실행, 스케줄러·배치가 컨텍스트를 잃을 수 있는 경로다. 별도 #183 태스크에서 컨텍스트 유무별 실행과 시퀀스 요구사항을 검증한다. 누락 시 생략, 기본값 대체, 명시적 실패, 강제 전파는 선택지로만 남겼으며 정책은 결정하지 않았다.

## 7. 남은 위험·미해결·후속 조치

- **스냅샷 한계:** `params` 컨테이너만 격리한다. 맵 값과 DTO 내부 상태가 가변이면 비동기 소비 시 달라질 수 있다. 불변 DTO 전달 또는 소비 경계의 필요 필드 스냅샷을 별도 검토한다.
- **#182·#183 분리:** 빈 등록·커밋 연동과 컨텍스트·이력 저장 정책을 별도 태스크로 이관한다. CMS 활성화 의도, CT 배포 어셈블리, SHARE 발행 요구 및 `requestSeq` 채번 방식은 미확정이다.
- **#176 후속 검토:** 프로젝트 평가의 그래프 성능 감점 원인 및 개선 효과 측정, 이벤트·이력 로그의 민감정보 마스킹 범위, 비동기 전파 실패의 재시도·중복 처리 정책은 이번 검증에서 다루지 않았다.

## 8. 명시적 한계 — 미실행·미검증

| 항목 | 미실행 사유와 검증 한계 |
| --- | --- |
| 실제 발행·커밋·롤백, Spring 빈 등록, `@Async` 컨텍스트 전파 및 이력 저장 | 정적 감사·단위 테스트·호환성 컴파일의 범위를 벗어난다. #182 격리 Spring 컨텍스트와 #183 컨텍스트 유무별 검증은 별도 태스크 |
| 전체 스위트·GenTest·관리자 서버 테스트 | Batch 검증 범위 밖. 모듈 단위 테스트와 소비 모듈 컴파일만으로 전역 회귀를 입증하지 않음 |
| 운영 DB·DDL | 금지 범위. 운영 데이터·스키마·방언·이력 기록 결과를 검증하지 않음 |
| Graphify 갱신 | 허용 목록 밖 로컬 산출물 쓰기를 피하기 위해 미실행. 그래프 최신 상태·성능은 확인하지 않음 |

## 9. 승인 상태 및 다음 단계

**최종 결과 승인을 요청한다.** 계획서 §6의 Batch 사전 일괄 승인은 Stage 1~6 범위에만 적용한다. **최종 결과 승인 → `local/devel` 병합 → `devel` push → Issue #176 종료**는 순서대로 각각 작업지시자의 명시적 승인이 필요하다. 병합·push·Issue 조작은 이번 Batch에서 수행하지 않았다.
