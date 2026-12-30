# 구현 계획서 - Streaming 계약 및 동기 처리 동등성 확보

## 1. 기본 정보

| 항목 | 내용 |
|---|---|
| 이슈 번호 | #56 |
| 이슈 제목 | Streaming 계약 및 동기 처리 동등성 확보 |
| 대상 도메인 | now-cm |
| 대상 모듈 | now-cm-parser, now-cm-parser-default |
| 마일스톤 | V1.0.0 (m100) |
| 작업 브랜치 | local/task56 |
| 우선순위 | P1 |
| 참조 계획서 | `aiworks/plans/task_m100_56.md` (승인 완료) |
| 참조 매뉴얼 | `docs/manual/parser-chunker-developer-manual.md` |
| 참조 이슈 | #54(구조형 콘텐츠 보존·structured 0/0), #55(중복 order fail-fast·parent provenance 검증) |

## 2. 목표

Streaming 계약의 실제 메모리 절감 수준(`StreamingLevel`)을 구현과 일치시킨다. 전체 Document를 먼저 생성하는 `StandardStreamingDocumentParser`와 이를 위임하는 Doc/Hwp/Ppt wrapper의 레벨을 `NONE`으로 정정하고 SPI 기본값도 안전한 `NONE`으로 변경한다. `BackpressurePublisher`의 repeated invalid request terminal error 중복과 cancel 후 parse 실행 문제를 정정한다. Parent-Child 동기·streaming 결과의 heading/target/max/final residual 동등성을 고정하고 chunker name/version을 동일하게 맞춘다. Subscriber finish exactly once와 publisher·subscriber 통합을 테스트로 고정하며, #54/#55의 structured preservation·provenance 정책은 유지한다.

## 3. 참조 문서

| 문서 | 경로 | 내용 |
|---|---|---|
| 수행 계획서 | `aiworks/plans/task_m100_56.md` | 전체 작업 계획 및 수락 기준 |
| 개발 매뉴얼 | `docs/manual/parser-chunker-developer-manual.md` | 10장 청킹, 12장 스트리밍 처리, 16장 테스트 지침, 19장 변경 확인 목록 |
| streaming SPI | `now-cm/now-cm-parser/src/main/java/com/nowone/cm/parser/parse/streaming/` | `StreamingDocumentParser`, `StreamingLevel`, `ParseEvent`, `support/BackpressurePublisher`, `support/StreamingStatisticsCollector` |
| standard adapter | `now-cm/now-cm-parser/src/main/java/com/nowone/cm/parser/parse/streaming/impl/StandardStreamingDocumentParser.java` | 전체 Document 선생성 adapter, 현재 `FULL` 오분류 |
| wrapper 파서 | `now-cm/now-cm-parser-default/src/main/java/com/nowone/cm/parser/{doc,hwp,ppt}/` | `Doc/Hwp/PptStreamingDocumentParser` — Standard adapter 위임, 현재 `PARTIAL` 오분류 |
| 청킹 | `now-cm/now-cm-parser/src/main/java/com/nowone/cm/parser/chunk/` | `StreamingChunker`, `Chunker`, `impl/ParentChildDocumentChunker`, `impl/ParentChildStreamingChunker`, `support/StreamingChunkSubscriber` |
| 기존 테스트 | `now-cm/now-cm-parser/src/test/java/com/nowone/cm/parser/chunk/` | #54/#55의 53개 테스트와 `ChunkTestFixtures` |

## 4. 설계 요약 및 제약

- **StreamingLevel 정정**:
  - `StreamingDocumentParser.getStreamingLevel()` 기본값: `FULL` → `NONE`(구현체가 레벨을 선언하지 않으면 안전한 NONE).
  - `StandardStreamingDocumentParser.getStreamingLevel()`: `FULL` → `NONE`(`parser.parse(context)`로 전체 Document를 먼저 생성하는 호환 adapter).
  - `DocStreamingDocumentParser`·`HwpStreamingDocumentParser`·`PptStreamingDocumentParser`: `PARTIAL` → `NONE`(모두 Standard adapter를 위임).
  - `TikaStreamingDocumentParser`는 이미 `NONE`이므로 변경 없음. Xlsx/Xls/Txt/Pdf/Jsonl/Markdown/Hwpx/Docx/Html/Pptx 등 자체 증분 파서의 `FULL`은 유지(재검토만).
- **BackpressurePublisher 계약**:
  - invalid request(`request(n<=0)`): terminal error를 **한 번만** 전달. `terminated` 플래그를 두어 이후 invalid request·재요청은 무시하고 추가 terminal 신호를 보내지 않는다.
  - cancel 후 executor 시작 전: `run()` 진입 직후 `cancelled.get()`을 확인해 producer(parse)를 실행하지 않고, onComplete/onError 없이 종료한다.
  - onComplete/onError는 각각 최대 한 번(terminal exactly once).
- **Parent-Child 동등성**:
  - `ParentChildStreamingChunker`에 `getChunkerName()`="PARENT_CHILD", `getChunkerVersion()`="1.1.0" 오버라이드를 추가해 동기(`ParentChildDocumentChunker`)와 동일하게 맞춘다.
  - heading(splitOnHeading) reset 경계, target 도달, max 초과, finish 후 final residual(parent flush) 시나리오를 테스트로 고정한다.
  - 필요한 경우 동기 `ParentChildDocumentChunker`가 streaming `Session`에 blocks를 순차 공급해 결과를 비교하고, 불일치가 발견되면 동기 `groupChildren`과 streaming `appendChildren`의 그룹 경계 판정(headingBoundaryPending·target/max·residual)을 통일해 drift를 제거한다.
- **Subscriber finish exactly once**: `StreamingChunkSubscriber.finishChunks()`의 `chunkFinished` 가드를 유지하고, `DocumentCompleted` 이벤트와 `onComplete` 이중 경로에서 `session.finish()`가 정확히 1회 수행됨을 spy session으로 고정한다.
- **계약 불변**: `BlockDTO`·`ChunkDTO`·`DocumentBlock`·`DocumentParser` 시그니처 변경 없음. 외부 파서 파싱 로직·FLM/DB 저장 연동 변경 없음. #54/#55의 구조형 보존·provenance 정책 유지.

## 5. 단계별 계획

### 단계 1: StreamingLevel NONE 정정 및 레벨 테스트

**목표**: Standard adapter와 이를 위임하는 Doc/Hwp/Ppt wrapper, SPI 기본값의 StreamingLevel을 구현과 일치하는 `NONE`으로 정정한다.

**작업 내용**:

1. SPI 기본값 변경
   - `StreamingDocumentParser.getStreamingLevel()` default 반환값을 `StreamingLevel.FULL` → `StreamingLevel.NONE`으로 변경.
2. Standard adapter 정정
   - `StandardStreamingDocumentParser.getStreamingLevel()` 반환값을 `FULL` → `NONE`으로 변경.
3. wrapper 정정
   - `DocStreamingDocumentParser`·`HwpStreamingDocumentParser`·`PptStreamingDocumentParser`의 `getStreamingLevel()` 반환값을 `PARTIAL` → `NONE`으로 변경.
4. 레벨 현황 확인
   - `TikaStreamingDocumentParser`(이미 NONE) 및 Xlsx/Xls/Txt/Pdf/Jsonl/Markdown/Hwpx/Docx/Html/Pptx(`FULL` 유지)를 확인하고 결과를 단계 보고서에 기록.
5. 레벨 테스트 추가
   - parser 모듈: `StandardStreamingDocumentParser`가 `NONE`을 반환하는지 검증.
   - parser-default: `Doc/Hwp/PptStreamingDocumentParser`가 `NONE`을 반환하는지 검증(무관 선행 DOCX 실패와 분리해 대상 테스트 클래스 단위로 실행 가능).

**산출물**:
- `StreamingDocumentParser.java`, `StandardStreamingDocumentParser.java`, `Doc/Hwp/PptStreamingDocumentParser.java` 수정
- 레벨 검증 테스트 추가

**수용 기준(검증)**:
- `./gradlew :now-cm:now-cm-parser:test` 통과.
- Standard adapter·wrapper 3종·SPI 기본값이 모두 `NONE`인 테스트가 통과한다.
- 실제 증분 파서의 `FULL` 레벨은 변경되지 않는다.

**커밋 경계**:
- 레벨 정정과 레벨 테스트를 하나의 커밋으로 `local/task56`에 커밋한다.

**단계 완료 보고서**:
- `aiworks/working/task_m100_56_stage1.md` 작성 후 작업지시자 승인 요청

---

### 단계 2: BackpressurePublisher Flow 계약 보강

**목표**: repeated invalid request의 terminal error 중복 전달과 cancel 후 parse 실행 문제를 정정한다.

**작업 내용**:

1. terminal exactly once 구현
   - Subscription에 `terminated`(또는 `terminalSent`) 플래그 추가.
   - `request(n<=0)`: 이미 종료 상태이면 무시하고, 최초 invalid request에만 `cancel()` + `onError(IllegalArgumentException)`를 전달.
   - `run()`의 onComplete/onError 전달도 종료 상태이면 생략하도록 정리.
2. cancel 후 parse skip 구현
   - `run()` 진입 직후 `if(cancelled.get()) return;`로 producer(parse) 실행을 건너뛴다.
   - producer 예외·InterruptedException 처리도 cancelled 상태에서는 terminal 신호를 보내지 않도록 정리.
3. Publisher 테스트 추가
   - demand 정상 증가·감소(backpressure): `request(1)`당 `onNext` 1회.
   - `request(0)`·`request(-1)` 반복 → `onError` 1회만.
   - cancel 후 request → 신호 없음.
   - onSubscribe 단계에서 cancel(spy producer) → producer 미실행·terminal 신호 없음.
   - 정상 완료 시 `onComplete` 1회, 예외 시 `onError` 1회.

**산출물**:
- `BackpressurePublisher.java` 수정(terminal flag, cancel skip)
- `BackpressurePublisherTest`(신규) 또는 기존 테스트 확장

**수용 기준(검증)**:
- `./gradlew :now-cm:now-cm-parser:test` 실행 시 publisher 계약 테스트가 통과한다.
- onError/onComplete가 각각 최대 1회 전달되고, cancel 후 신호가 없다.

**커밋 경계**:
- publisher 계약 보강과 해당 테스트를 하나의 커밋으로 커밋한다.

**단계 완료 보고서**:
- `aiworks/working/task_m100_56_stage2.md` 작성 후 작업지시자 승인 요청

---

### 단계 3: ParentChild 동기·streaming 동등성 고정

**목표**: heading/target/max/final residual 시나리오에서 ParentChild 동기·streaming 결과의 동등성을 고정하고, chunker name/version을 동일하게 맞춘다.

**작업 내용**:

1. chunker name/version 통일
   - `ParentChildStreamingChunker`에 `getChunkerName()`="PARENT_CHILD", `getChunkerVersion()`="1.1.0" 오버라이드 추가(동기 `ParentChildDocumentChunker`와 동일).
2. 동등성 시나리오 테스트 추가
   - `splitOnHeading=true`에서 HEADING이 parent 경계를 여는 시나리오(heading reset).
   - child 누적이 targetTokens에 도달해 parent가 flush되는 시나리오(target).
   - child 누적이 parent maxTokens를 초과해 flush되는 시나리오(max).
   - 문서 종료 후 미완성 parent가 flush되는 시나리오(finish/final residual).
   - 각 시나리오에서 동기 `chunk(...)` 결과와 streaming `open()`+순차 `accept()`+`finish()` 결과를 `List<ChunkDTO.Info>`로 비교.
3. grouping drift 제거(필요 시)
   - 동기 chunker가 streaming `Session`에 blocks를 순차 공급해 결과를 비교하고, 불일치 발생 지점의 경계 판정(headingBoundaryPending·target/max·residual)을 동기·streaming에서 통일한다.
   - 동등성 판정 요소: `index`, `type`, `parentIndex`, `content`, `tokenCount`, `blockOrders`/`blockIds`/`blockRefs`(offset 포함), `startLocation`/`endLocation`, `metadata`(role/parentContentSource/childCount/chunker).
4. #54/#55 회귀 확인
   - `ParentChildStructuredContentPreservationTest`·`ProvenanceValidationTest`·`ChunkConsistencyTest`가 그대로 통과하는지 확인.

**산출물**:
- `ParentChildStreamingChunker.java` 수정(name/version, 필요 시 grouping 통일)
- 동기·streaming 동등성 테스트 추가

**수용 기준(검증)**:
- `./gradlew :now-cm:now-cm-parser:test` 실행 시 4개 시나리오(heading/target/max/final residual) 동등성 테스트가 통과한다.
- chunker name/version이 동기·streaming에서 동일하다.
- #54/#55 회귀 없음.

**커밋 경계**:
- 동등성 구현·name/version 통일과 해당 테스트를 하나의 커밋으로 커밋한다.

**단계 완료 보고서**:
- `aiworks/working/task_m100_56_stage3.md` 작성 후 작업지시자 승인 요청

---

### 단계 4: Subscriber finish exactly once 및 통합 회귀

**목표**: `StreamingChunkSubscriber`의 finish가 정확히 1회 수행됨을 고정하고, publisher·subscriber 통합과 #54/#55 회귀를 확인한다.

**작업 내용**:

1. finish exactly once 고정
   - `StreamingChunkSubscriber.finishChunks()`의 `chunkFinished` 가드를 확인·보강한다.
   - spy `StreamingChunker.Session`으로 `finish()` 호출 횟수를 검증하는 테스트 추가:
     - `DocumentCompleted` 이벤트만 도착 → 1회.
     - `DocumentCompleted` 이후 `onComplete` 도착 → 총 1회.
     - `onComplete`만 도착 → 1회.
2. publisher·subscriber 통합 테스트
   - `BackpressurePublisher<ParseEvent>` + `StreamingChunkSubscriber` 조합에서 request(1) backpressure로 Block 이벤트가 순차 소비되고, cancel 시 조기 종료되는지 검증.
   - Block 이벤트가 `session.accept`로 전달되고 완성 chunk가 consumer에 전달되는지 검증.
3. 전체 회귀 확인
   - #54/#55의 53개 테스트(구조형 보존·provenance)와 단계 1~3 신규 테스트가 모두 통과하는지 확인.

**산출물**:
- `StreamingChunkSubscriber.java` 수정(필요 시)
- finish exactly once·통합 테스트 추가

**수용 기준(검증)**:
- `./gradlew :now-cm:now-cm-parser:test` 실행 시 finish 1회·통합·회귀 테스트가 통과한다.
- `session.finish()`가 어떤 종료 경로에서도 정확히 1회 수행된다.

**커밋 경계**:
- subscriber·통합 테스트와 보강을 하나의 커밋으로 커밋한다.

**단계 완료 보고서**:
- `aiworks/working/task_m100_56_stage4.md` 작성 후 작업지시자 승인 요청

---

### 단계 5: 매뉴얼·문서 갱신 및 최종 빌드 검증

**목표**: 변경된 streaming 계약을 매뉴얼에 반영하고 지정 Gradle 검증을 통과시킨 뒤 문서·작업 상태를 마무리한다.

**작업 내용**:

1. 매뉴얼 갱신
   - `docs/manual/parser-chunker-developer-manual.md` 12장: StreamingLevel 정의를 현재 구현과 일치시키고, `StandardStreamingDocumentParser`와 이를 위임하는 wrapper가 `NONE`임을 명시. `BackpressurePublisher` 계약(terminal exactly once, cancel 후 parse skip), `StreamingChunkSubscriber` finish once를 반영.
   - 19장 변경 확인 목록: “Streaming 구현과 StreamingLevel이 실제 동작과 일치하는가?”·“backpressure, cancel, invalid demand” 항목을 보강.
2. 지정 Gradle 검증 실행
   - `./gradlew :now-cm:now-cm-parser:test`
   - `./gradlew :now-cm:now-cm-parser:build`
   - parser-default 레벨 정정 검증은 대상 테스트 클래스 단위로 실행(무관 선행 DOCX 실패 3건과 분리).
3. 문서·작업 상태 갱신
   - 단계 완료 보고서: `aiworks/working/task_m100_56_stage5.md`
   - 최종 결과 보고서: `aiworks/report/task_m100_56_report.md`
   - 오늘 할일: `aiworks/todos/todo_20260911.md`의 #56 상태 갱신
4. 커밋 정리
   - 타스크 브랜치(`local/task56`)에서 단계별 소스 커밋과 `_stage{N}.md`를 함께 커밋하고, 최종 보고서·할일 갱신도 커밋한다.
   - merge 전 `git status`로 미커밋 파일이 없는지 확인한다.

**산출물**:
- `docs/manual/parser-chunker-developer-manual.md` 갱신
- Gradle 검증 실행 결과
- `aiworks/working/task_m100_56_stage5.md`
- `aiworks/report/task_m100_56_report.md`
- `aiworks/todos/todo_20260911.md` 갱신

**수용 기준(검증)**:
- 위 2개 Gradle 명령이 모두 통과한다.
- 매뉴얼 12장·19장이 변경 후 코드와 일치한다.
- 수행 계획서 `aiworks/plans/task_m100_56.md`의 수락 기준(StreamingLevel NONE, publisher terminal once·cancel skip, 동기·streaming 동등성, chunker name/version, finish once, #54/#55 회귀)이 모두 테스트로 검증되었음을 최종 보고서에 기록한다.

**커밋 경계**:
- 매뉴얼 갱신을 하나의 커밋으로, 최종 보고서·할일 갱신을 별도 커밋으로 `local/task56`에 커밋한다.

**단계 완료 보고서**:
- `aiworks/working/task_m100_56_stage5.md` 작성 후 작업지시자 승인 요청

## 6. 통합 검증 계획

| 검증 항목 | 검증 방법 |
|---|---|
| StreamingLevel | Standard adapter·Doc/Hwp/Ppt wrapper·SPI 기본값 NONE 단위 테스트 |
| Publisher demand/cancel | request(1)당 onNext 1회, cancel 후 무신호, cancel-before-run parse skip(spy producer) |
| Publisher invalid/terminal | request(0)·request(-1) 반복 → onError 1회, onComplete/onError 최대 1회 |
| 동기·streaming 동등성 | heading/target/max/final residual 시나리오 content·metadata·refs·index 비교 |
| chunker name/version | streaming이 동기와 동일한 `PARENT_CHILD`/`1.1.0` 반환 |
| finish exactly once | DocumentCompleted+onComplete 이중 경로에서 session.finish() 1회(spy session) |
| 통합 | Publisher+Subscriber 조합의 backpressure·cancel·chunk 소비 |
| 회귀 | #54/#55의 53개 테스트 유지 |

```bash
./gradlew :now-cm:now-cm-parser:test
./gradlew :now-cm:now-cm-parser:build
```

> `:now-cm:now-cm-parser-default:test/build`의 무관 선행 DOCX 테스트 3건 실패는 #54에서 확인된 상태로, 레벨 정정 검증은 대상 테스트 클래스 단위로 분리해 실행한다.

## 7. 게이트 규칙(AGENTS.md 준수)

- 각 단계 완료 후 단계 완료 보고서(`aiworks/working/task_m100_56_stage{N}.md`)를 작성하고 작업지시자 승인을 받기 전까지 다음 단계를 진행하지 않는다.
- 각 단계의 소스 커밋과 함께 해당 단계 완료 보고서를 타스크 브랜치에서 커밋한다.
- 최종 결과 보고서(`aiworks/report/task_m100_56_report.md`)와 오늘 할일(`aiworks/todos/todo_20260911.md`) 갱신도 타스크 브랜치에서 커밋하며, merge 전 반드시 `git status`로 미커밋 파일이 없음을 확인한다.

## 8. 제외 범위

- Xlsx/Xls/Txt/Pdf/Jsonl/Markdown/Hwpx/Docx/Html/Pptx 등 실제 증분 파서의 `FULL` 레벨 구현 변경
- 포맷별 외부 파서(DocumentParser) 파싱 로직 변경 및 신규 포맷 추가
- 청크·파싱 결과의 DB/FLM 저장 연동
- `BlockDTO`·`ChunkDTO`·`DocumentBlock`·`DocumentParser` 등 core 계약 시그니처 변경
- `:now-cm:now-cm-parser-default`의 무관 선행 DOCX 테스트 수정

## 9. 리스크

| 리스크 | 영향 | 대응 |
|---|---|---|
| StreamingLevel 정정의 하위 소비자 영향 | 레벨 기반 분기 변경 | NONE 의미를 매뉴얼과 일치시켜 정정, 소비 지점 확인 |
| invalid request 중복 onError | reactive-streams 계약 위반 | terminated 플래그로 terminal exactly once 강제 |
| cancel-race 불필요 parse | 취소 후 리소스 낭비·이벤트 유출 | `run()` 시작 시 cancelled 확인으로 parse 생략 |
| 동기·streaming grouping drift | 경계에서 parent/child 불일치 | 4개 시나리오 테스트 고정, 필요 시 순차 공급 방식 채택 |
| chunker name/version 불일치 | 청크 메타데이터 혼란 | streaming에 동기와 동일한 오버라이드 |
| finish 중복 호출 | session.finish() 다중 실행 | `chunkFinished` 가드 유지·보강, 이중 경로 테스트 |
| #54/#55 회귀 | structured 보존·provenance 손상 | 기존 53개 테스트를 모든 단계 게이트로 유지 |
| parser-default 기지 실패와 혼동 | 검증 결과 오기록 | 무관 DOCX 실패 3건과 분리해 대상 테스트 단위로 실행 |

---

**작성일**: 2026-09-11

**작성자**: AI Agent

**상태**: 승인 완료(사용자 사전 일괄 승인)
