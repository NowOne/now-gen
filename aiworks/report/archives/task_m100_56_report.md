# 최종 결과 보고서 - Streaming 계약 및 동기 처리 동등성 확보

## 1. 기본 정보

| 항목 | 내용 |
|---|---|
| 이슈 번호 | #56 |
| 이슈 제목 | Streaming 계약 및 동기 처리 동등성 확보 |
| 마일스톤 | m100 |
| 작업 브랜치 | local/task56 |
| 대상 도메인 | now-cm |
| 대상 모듈 | now-cm-parser, now-cm-parser-default |
| 참조 매뉴얼 | `docs/manual/parser-chunker-developer-manual.md` |
| 참조 이슈 | #54(구조형 콘텐츠 보존·structured 0/0), #55(중복 order fail-fast·parent provenance 검증) |
| 상태 | 완료 |

## 2. 작업 요약

Streaming 계약을 구현과 일치시키고 동기·streaming 동등성을 확보했다. StreamingLevel을 `NONE`으로 정정(SPI 기본값·Standard adapter·Doc/Hwp/Ppt wrapper)하고, `BackpressurePublisher`를 single dispatcher ordering/terminal/cancel 계약으로 재작성했다. `ParentChildDocumentChunker`가 streaming Session에 blocks를 순차 공급하도록 위임해 grouping drift를 제거하고 chunker identity를 통일했다. Subscriber finish exactly once와 동기·streaming 동등성을 회귀 테스트로 고정했다. Oracle Gate 1·2·3차 보정 후 사용자 승인 예외 재검토 PASS를 완료했다.

## 3. 주요 변경 내용

### 3.1 StreamingLevel NONE 정정

| 파일 | 변경 |
|---|---|
| `StreamingDocumentParser.java`(SPI) | 기본값 `FULL` → `NONE`(레벨 미선언 시 안전한 NONE) |
| `StandardStreamingDocumentParser.java` | `FULL` → `NONE`(전체 Document 선생성 adapter) |
| `DocStreamingDocumentParser.java` | `PARTIAL` → `NONE`(Standard adapter 위임) |
| `HwpStreamingDocumentParser.java` | `PARTIAL` → `NONE` |
| `PptStreamingDocumentParser.java` | `PARTIAL` → `NONE` |
| `StreamingLevel.java` | javadoc 기준 재정의 — 중간 표준 모델(`ParseDTO.Document`/`DocumentBlock`) materialization과 `ParseEvent` emission 방식 기준. auxiliary format model 적재만으로는 FULL 여부를 판정하지 않음 |

`TikaStreamingDocumentParser`는 이미 NONE. Xlsx/Xls/Txt/Pdf/Jsonl/Markdown/Hwpx/Docx/Html/Pptx 등 실제 증분 파서의 `FULL`은 이번 범위에서 유지.

### 3.2 BackpressurePublisher single dispatcher ordering/terminal/cancel

`now-cm/now-cm-parser/.../parse/streaming/support/BackpressurePublisher.java`

- state monitor(demand/cancel/terminal 전이·signal 예약·wait 해제)와 **단일 signal dispatcher**(producer/run thread) 분리, subscriber callback은 lock 밖에서 직렬 전달.
- onNext는 dispatcher가 예약·전달하므로 terminal은 예약된 onNext가 모두 전달된 뒤에만 전달된다(신호 순서).
- invalid request(`request(n<=0)`): `terminalReserved`+`pendingError`로 예약하고 demand 대기 producer를 즉시 깨움. 반복 invalid·이후 요청은 무시되어 `onError` exactly once.
- cancel: 이후 어떤 신호도 없음, cancel 후 request·invalid 무시. cancel-first linearize → 무신호, invalid-first → terminal exactly once.
- cancel-race: onSubscribe 단계 cancel로 executor가 producer를 시작하기 전이면 `run()` 진입 시 cancelled 확인으로 parse/emitter 작업 skip.
- callback 안 request/cancel 재진입 deadlock 없음.

### 3.3 ParentChild 동기·streaming session 위임과 identity 통일

- `ParentChildDocumentChunker.chunk()`: 독자 `groupChildren`/`createParent`/`createChild`/`createBlockMap`/`startsWithHeading` 로직을 제거하고 `ParentChildStreamingChunker`의 `Session`에 문서 blocks를 **순차 공급**하도록 재작성. 동일한 heading reset·target/max flush·finish residual 경계를 사용해 grouping drift 제거. 중복 order fail-fast·parent provenance 검증은 streaming Session과 `ParentChunkContentBuilder` 경유로 유지.
- `ParentChildStreamingChunker`: `getChunkerName()`="PARENT_CHILD", `getChunkerVersion()`="1.1.0" 오버라이드로 동기와 identity 통일.

### 3.4 subscriber finish 및 테스트(신규 25건, core 총 78건)

`now-cm/now-cm-parser/src/test/java/com/nowone/cm/parser/`

| 테스트 | 개수 | 검증 내용 |
|---|---|---|
| `StreamingLevelTest` | 2 | Standard adapter NONE, SPI 기본값 NONE |
| `BackpressurePublisherTest` | 13 | backpressure, invalid once, cancel-race skip, cancel 무신호, terminal once, 신호 순서, 재진입 무차단 |
| `StreamingChunkSubscriberTest` | 5 | finish exactly once 3종 경로, Block 전달, publisher+subscriber 통합 backpressure |
| `ParentChildSyncStreamingEquivalenceTest` | 5 | heading/target/max/finish residual 동등성, chunker name/version 일치 |

`now-cm/now-cm-parser-default/` — `LegacyStreamingLevelTest` 3건(Doc/Hwp/Ppt wrapper NONE).

### 3.5 매뉴얼 갱신

`docs/manual/parser-chunker-developer-manual.md`

- 12장: StreamingLevel 기준 재정의, NONE/PARTIAL/FULL 현재 분류, `BackpressurePublisher 계약`, `StreamingChunkSubscriber 계약`, `Parent-Child 동기·streaming 동등성` 절 추가.
- 19장 변경 확인 목록: StreamingLevel 일치, publisher demand/cancel/invalid/terminal, subscriber finish once 항목 보강.

## 4. 산출물

| 구분 | 경로 |
|---|---|
| 수행 계획서 | `aiworks/plans/task_m100_56.md` (승인 완료) |
| 구현 계획서 | `aiworks/plans/task_m100_56_impl.md` (승인 완료) |
| 단계 보고서 | `aiworks/working/task_m100_56_stage1.md` ~ `stage5.md` |
| 최종 보고서 | `aiworks/report/task_m100_56_report.md` |
| 오늘 할일 | `aiworks/todos/todo_20260911.md` |
| 소스 | `StreamingDocumentParser`, `StreamingLevel`, `StandardStreamingDocumentParser`, `BackpressurePublisher`, `Doc/Hwp/PptStreamingDocumentParser`, `ParentChildDocumentChunker`, `ParentChildStreamingChunker` |
| 테스트 | `StreamingLevelTest`, `BackpressurePublisherTest`, `StreamingChunkSubscriberTest`, `ParentChildSyncStreamingEquivalenceTest`, `LegacyStreamingLevelTest` |

## 5. 수락 기준 충족

| 수락 기준 | 결과 |
|---|---|
| `StandardStreamingDocumentParser` StreamingLevel NONE | 충족 |
| `Doc/Hwp/PptStreamingDocumentParser` NONE | 충족(`LegacyStreamingLevelTest` 3건) |
| SPI 기본값 NONE | 충족 |
| `request(0)`/`request(-1)` 반복 → `onError` 1회 | 충족(반복 invalid 무시) |
| cancel 후 executor 시작 전 → producer(parse) 미실행·무신호 | 충족 |
| onComplete/onError 각각 최대 1회 | 충족 |
| ParentChild 동기·streaming heading/target/max/final residual 동등 | 충족(session 위임, 4개 시나리오) |
| chunker name/version 동일 | 충족(`PARENT_CHILD`/`1.1.0`) |
| subscriber finish exactly once | 충족(3종 종료 경로) |
| #54/#55 정책 회귀 없음 | 충족(기존 53개 + 신규 25개 = 78개) |

## 6. Oracle Gate 흐름

| 차수 | 결과 | 내용 |
|---|---|---|
| 1차 | 보정 | StreamingLevel 오분류(Standard `FULL`, Doc/Hwp/Ppt `PARTIAL`, SPI 기본값 `FULL`) 식별 → `NONE` 정정 및 레벨 테스트 추가 |
| 2차 | 보정 | BackpressurePublisher의 반복 invalid request 중복 `onError`·cancel-race 불필요 parse·신호 순서 문제 식별 → single dispatcher ordering/terminal/cancel 재작성 및 13개 테스트 |
| 3차 | 보정 | ParentChild 동기·streaming grouping drift와 chunker identity 불일치 식별 → 동기 chunker의 streaming Session 위임·name/version 통일 및 5개 동등성 테스트 |
| 최종 | **사용자 승인 예외 재검토 PASS** | 1·2·3차 보정 반영 상태에서 전체 회귀(78건) 및 계약 검증을 사용자 승인 예외로 재검토해 PASS |

## 7. 검증 결과

```bash
./gradlew :now-cm:now-cm-parser:compileTestJava
./gradlew :now-cm:now-cm-parser:test
./gradlew :now-cm:now-cm-parser:build
```

결과: **모두 성공**(`BUILD SUCCESSFUL`)

- `compileTestJava` → 성공
- `test` → **78개 테스트 통과**(#54/#55 53개 + #56 신규 25개, failures=0, errors=0)
- `build` → 성공

```bash
./gradlew :now-cm:now-cm-parser-default:test --tests "*LegacyStreamingLevelTest*"
```

결과: **성공** — wrapper 레벨 검증 3건 통과

`:now-cm:now-cm-parser-default:build` 전체는 local/devel 선행 DOCX 테스트 3건 실패로 검증 대상에서 제외하며, 성공으로 기록하거나 수정하지 않았다.

### graphify 갱신 한계

`graphify update .`는 `graph.json`/`GRAPH_REPORT`를 갱신한 뒤 콘솔 tip 출력의 CP949 인코딩 `UnicodeEncodeError`로 **종료 코드가 실패**했다. 그래프 파일 갱신은 완료됐으나 프로세스 종료 코드는 실패로, 성공으로 과장하지 않고 한계로 기록한다.

## 8. 영향 범위

| 영역 | 영향 |
|---|---|
| now-cm-parser(streaming·chunk 코어) | StreamingLevel 정정, BackpressurePublisher 재작성, ParentChild session 위임·identity 통일. core 계약(`BlockDTO`·`ChunkDTO`·`DocumentBlock`) 시그니처 변경 없음 |
| now-cm-parser 테스트 | 신규 25건 추가(총 78건) |
| now-cm-parser-default | Doc/Hwp/Ppt wrapper 레벨 정정, `LegacyStreamingLevelTest` 3건. 외부 파서 파싱 로직 변경 없음 |
| 매뉴얼 | `parser-chunker-developer-manual.md` 12장·19장 갱신 |
| graphify-out | 그래프 파일 갱신(종료 코드 실패 — CP949 한계) |

## 9. 남은 리스크 및 후속 후보

| 항목 | 내용 |
|---|---|
| parser-default DOCX 테스트 3건 | #56과 무관한 선행 실패(epoch-millis 기대값 2건, 혼합 DOCX 표 기대값 1건). 별도 이슈로 정정 필요 |
| graphify 종료 코드 | CP949 `UnicodeEncodeError`로 인한 비정상 종료. 인코딩 처리 개선 후 재실행 가능 |
| 실제 증분 파서 FULL 레벨 | 레벨 분류는 유지. 각 파서의 증분성은 별도 검증 대상 |
| FLM/DB 저장 연동 | 범위 제외. 청크 저장·상태 전이는 상위 서비스 책임 |

## 10. 최종 결론

#56 작업 범위인 Streaming 계약 및 동기 처리 동등성 확보를 완료했다. StreamingLevel NONE 정정(SPI/Standard/Doc·Hwp·Ppt), BackpressurePublisher single dispatcher ordering/terminal/cancel 계약, ParentChild 동기·streaming session 위임과 identity 통일, subscriber finish exactly once를 반영하고 Oracle Gate 1·2·3차 보정 후 사용자 승인 예외 재검토 PASS를 달성했다. core 테스트 78건과 wrapper 레벨 테스트 3건, parser `:now-cm:now-cm-parser:build`를 통과했다. `now-cm-parser-default` 전체 빌드 실패 3건은 무관한 선행 DOCX 테스트 문제로 본 작업의 성공 결과에 포함하지 않았고, graphify 종료 코드 실패는 한계로 기록했다.

---

**작성일**: 2026-09-11

**작성자**: AI Agent

**상태**: 완료