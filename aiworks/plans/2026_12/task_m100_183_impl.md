# 구현계획서 v1 — [now-inter][P1] 이벤트 이력 기록의 요청 컨텍스트 의존 정리

- **Issue / 마일스톤:** [NowOne/now-msa #183](https://github.com/NowOne/now-msa/issues/183) / `m100`.
- **브랜치 / 기준 커밋:** `local/task183` / `cceac5a98` (`local/devel` 기준, `D:/now_works/wt/task183/now-msa`).
- **작성일 / 승인 범위:** 2026-12-05. 작업지시자 `/todaytodo #183 batch`의 [수행계획서 v1](task_m100_183.md)·구현계획서 v1과 Stage 1~5 사전 일괄 승인. D1~D4 세부값은 §6에 후속 확정 답변으로 기록한다.

대상 파일의 전체 경로는 [수행계획서 §5](task_m100_183.md#5-허용-파일-목록)를 따른다. 각 Stage의 검증 결과를 `_stageN.md`에 남기고 해당 Stage 변경과 함께 커밋한다. 상태 파일은 Git 무시 로컬 문서다. 아래의 변경과 명령은 후속 구현 레인용이며 문서 작성 레인에서는 실행하지 않는다.

## 1. Stage 1 — 컨텍스트 계약

| 항목 | 내용 |
| --- | --- |
| 목표 | 바인딩 컨텍스트 해석과 요청 시퀀스 계약을 `now-cm-cmm`에 추가한다. |
| 대상 파일 | `CmRequestContext.java`, `CmScopedHelper.java`, `CmRequestContextTest.java`, `aiworks/working/2026_12/task_m100_183_stage1.md` |
| 구체 변경 | `CmRequestContext`의 인스턴스별 `AtomicInteger`를 0으로 시작하고 `nextRequestSeq()`에서 `incrementAndGet()`을 반환한다. `CmScopedHelper.ctxOrSystem()`은 바인딩된 객체를 그대로 반환하고 미바인딩일 때 세션 ID `NO-SESSION`, 요청 ID `NO-REQUEST`, `compOid=null`인 새 객체를 매 호출마다 반환한다. 고정 문자열은 상수로 두되 컨텍스트 객체와 카운터를 공유하지 않는다. 기존 `ctx()`의 미바인딩 `null` 반환은 유지한다. 각 미바인딩 이력 호출의 첫 시퀀스가 항상 1임을 Javadoc에 적는다. |
| 검증 명령 | `./gradlew :now-cm:now-cm-cmm:test` |
| 완료 판정 | 격리 테스트로 바인딩된 원본 객체 반환과 같은 컨텍스트의 `1 → 2 → 3`, 다른 컨텍스트의 첫 값 `1`, 미바인딩 시 새 인스턴스·센티넬 ID·`compOid=null`·각 인스턴스 첫 값 `1`, 기존 `ctx()`의 미바인딩 계약을 확인한다. 종료 코드 0 및 신규·기준선 초과 실패 0. |
| 롤백 단위 | Stage 1 커밋 1개 |

## 2. Stage 2 — 이력 저장 경로 적용

| 항목 | 내용 |
| --- | --- |
| 목표 | D1·D2·D4를 `DefaultEventHistoryService.add`에 적용한다. |
| 대상 파일 | `DefaultEventHistoryService.java`, `DefaultEventHistoryServiceTest.java`(신규), `aiworks/working/2026_12/task_m100_183_stage2.md` |
| 구체 변경 | `event.getTargetType()`이 `null` 또는 `isBlank()`이면 경고를 1건 남기고 반환한다. 나머지는 `ctxOrSystem()`으로 컨텍스트를 해석하고 `nextRequestSeq()`로 채번하여 기존 이력 저장 경로를 호출한다. `targetOid=null`은 그대로 전달한다. `hasValidTarget()`은 강제 적용하지 않는다. 모듈 클래스패스 확인 후 기존 제공 로거를 사용하고 의존성은 추가하지 않는다. 실제 로거 선택 근거는 Stage 2 보고서에 남긴다. |
| 검증 명령 | `./gradlew :now-inter:common-impl:test` |
| 완료 판정 | Mockito로 `ShareEventHistoryInterService`를 스텁 처리하고 저장 인자를 확인한다. ① 바인딩: 원래 세션·요청 ID와 같은 요청의 연속 시퀀스가 전달된다. ② 미바인딩: 연속 호출에서도 센티넬과 건별 시퀀스 1로 저장이 호출된다. ③ 대상 유형 미확정: null·빈 문자열·공백을 저장하지 않고 각 호출에 경고 1건을 남긴다. 유효한 유형에 `targetOid=null`인 저장은 허용한다. 실제 저장소 없이 단위 테스트를 실행하고 종료 코드 0 및 신규·기준선 초과 실패 0을 기록한다. |
| 롤백 단위 | Stage 2 커밋 1개 |

## 3. Stage 3 — 동일 패턴 리스너 정합

| 항목 | 내용 |
| --- | --- |
| 목표 | 공통 서비스 밖에서 이력을 직접 저장하는 4개 리스너에서 동일 결함 패턴을 제거한다. |
| 대상 파일 | `AmEntityHashEventListener.java`, `HrUserMetaEventListener.java`, `HrGroupMetaEventListener.java`, `HrGroupEventListener.java`, `aiworks/working/2026_12/task_m100_183_stage3.md` |
| 구체 변경 | null 확인 없는 직접 컨텍스트 조회와 고정 시퀀스를 `ctxOrSystem()`·`nextRequestSeq()`로 대체한다. 각 이력 조립·저장 경로와 Spring 애노테이션을 유지한다. D4의 유형 스킵 정책을 리스너에 확대하지 않으며 빈 등록도 바꾸지 않는다. |
| 검증 명령 | `./gradlew :now-am:now-am-service-default:compileJava`<br>`./gradlew :now-hr:now-hr-service-default:compileJava` |
| 완료 판정 | 두 모듈 컴파일 종료 코드 0, 네 파일에서 기존 패턴이 제거되었는지 정적으로 검토한다. 격리 Spring 컨텍스트가 필요한 리스너 회귀 테스트는 미구축·미실행으로 별도 기록한다. |
| 롤백 단위 | Stage 3 커밋 1개 |

## 4. Stage 4 — 검증·문서 정합

| 항목 | 내용 |
| --- | --- |
| 목표 | 관련 모듈의 격리 회귀·컴파일·포맷 검사와 선행 감사 문서의 결론을 정합화한다. |
| 대상 파일 | `aiworks/working/2026_12/task_m100_176_consumer_audit.md`, `aiworks/working/2026_12/task_m100_183_stage4.md`, Git 무시 로컬 `graphify-out/` |
| 구체 변경 | 선행 감사를 #182 종결 결정(의도적 미등록)에 맞게 정정한다. 정적 빈 등록 사실은 보존하고 결함 후보·등록 권고 표현만 바로잡는다. #177 `params`와 DTO의 격리 차이, 이력의 소비 시점 DTO 직렬화, 발행 시점 스냅샷·깊은 복사 범위 제외, 격리 Spring 검증 한계를 Stage 보고서에 남긴다. 소스 변경 이후 Graphify 로컬 산출물만 갱신한다(`AGENTS.md` §9). |
| 검증 명령 | [수행계획서 §4](task_m100_183.md#4-검증-계획)의 `now-cm-cmm`·`common-impl`·`now-cm-event` `test`, AM·HR `compileJava`, 변경 모듈 4개의 `spotlessJavaCheck`.<br>그래프 갱신은 `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .`를 사용한다(셸에 맞게 환경 변수 설정, HTML 생성·산출물 커밋 금지). |
| 완료 판정 | Gradle 종료 코드 0, 신규·기준선 초과 실패 0, 명령별 JUnit 건수 기록. 감사 정정 내용과 런타임 미검증·스냅샷 한계가 문서에 표시된다. Graphify의 실행 결과 또는 미실행 사유를 별도 기록한다. |
| 롤백 단위 | Stage 4 커밋 1개(로컬 그래프 미포함) |

## 5. Stage 5 — 최종 결과보고서 및 todo 갱신

| 항목 | 내용 |
| --- | --- |
| 목표 | 승인된 계획의 달성 범위와 미충족 수락 조건을 최종 보고한다. |
| 대상 파일 | `aiworks/working/2026_12/task_m100_183_stage5.md`, `aiworks/report/2026_12/task_m100_183_report.md`, `aiworks/todos/2026_12/todo_20261205.md`, `.scratch/workflow/state/task_github_183.md`(커밋 제외) |
| 구체 변경 | D1~D6, Stage 커밋, 실제 검증 명령·종료 코드·JUnit 건수, 미실행 항목과 승인 근거를 정리하고 todo와 상태를 갱신한다. 최종 결과보고서 §8에 **“수락 조건 중 격리 Spring 컨텍스트 검증은 미충족”**을 명시한다. |
| 검증 명령 | `git status --porcelain`으로 범위를 확인하고 Stage별 검증 증거를 최종 보고서와 대조한다. 새 Gradle 검증은 실행하지 않는다. |
| 완료 판정 | 보고서·todo·상태에 완료/미실행 구분 및 최종 승인 대기가 기록된다. 명시적 승인 전 통합·push·Issue 종료를 하지 않는다. |
| 롤백 단위 | Stage 5 커밋 1개(로컬 상태 파일 미포함) |

## 6. 실행 전 작업지시자에게 물어야 할 결정 목록

작업지시자가 아래 사항을 모두 확정했다. 재질문할 미결 설계 값은 없다.

| 결정 | 질문 | 확정 답변 |
| --- | --- | --- |
| D1 | 사용할 센티넬 문자열은 무엇인가? | 세션 ID `NO-SESSION`, 요청 ID `NO-REQUEST`, `compOid=null`. |
| D2 | 카운터는 어떤 단위로 증가시키는가? | `CmRequestContext` 인스턴스별 `AtomicInteger(0)`에서 채번 호출당 `incrementAndGet()`을 한 번 수행한다. 첫 값 1, 이후 2, 3 순이며 미바인딩 이력은 D3에 따라 매번 1이다. |
| D3 | 헬퍼의 위치·명칭과 합성 컨텍스트의 수명은? | `now-cm/now-cm-cmm`의 `com.nowone.cm.context.CmScopedHelper.ctxOrSystem()`. 바인딩 객체는 그대로 반환하고 미바인딩이면 매 호출마다 `new CmRequestContext("NO-REQUEST", "NO-SESSION", null)`에 해당하는 새 객체를 반환한다. 공유 가변 정적 상태는 없다. |
| D4 | 무엇을 스킵하며 로거는 어떻게 정하는가? | `event.getTargetType()`이 `null` 또는 `isBlank()`인 경우만 경고 1건을 남기고 저장 없이 반환한다. `targetOid`는 nullable이며 `hasValidTarget()`은 문서화만 한다. 모듈 클래스패스 확인 후 기존 제공 로거 사용, 의존성 추가 없음. 실제 선택은 구현 레인이 보고한다. |

## 7. 검증 후속 항목 및 승인 게이트

- 이번 Batch 검증은 격리 단위 테스트까지로 승인됐다. 격리 Spring 컨텍스트(빈 목록·커밋 연동)는 **미구축·미실행**이고 공식 수락 조건 중 해당 검증은 **미충족**이다. 실제 `@Async` 전파와 함께 별도 승인 후속으로 남긴다.
- 실행 전 `--dry-run`으로 태스크를 확인한다. 모듈 한정 명령의 종료 코드와 JUnit 실행·성공·실패·오류·건너뜀 건수를 기록하고, 테스트가 없는 명령과 미실행은 구분한다. 전체 스위트·GenTest·관리자 서버 테스트·운영 및 공유 DB·운영 DDL·모듈 밖 자동 포맷은 금지한다.
- [수행계획서 §6](task_m100_183.md#6-중단-조건롤백승인-게이트)의 중단·자동 진행 조건을 그대로 적용한다. 실행 중 새 설계 결정이 필요해지면 추정하지 말고 즉시 중단·보고한다. 최종 결과 승인·통합(merge)·push·Issue 종료는 별도 승인 대상이다.
