# 구현 계획서 - Provenance 및 BlockRef 검증 강화

## 1. 기본 정보

| 항목 | 내용 |
|---|---|
| 이슈 번호 | #55 |
| 이슈 제목 | Provenance 및 BlockRef 검증 강화 |
| 대상 도메인 | now-cm |
| 대상 모듈 | now-cm-parser |
| 마일스톤 | V1.0.0 (m100) |
| 작업 브랜치 | local/task55 |
| 우선순위 | P1 |
| 참조 계획서 | `aiworks/plans/task_m100_55.md` (승인 완료) |
| 참조 매뉴얼 | `docs/manual/parser-chunker-developer-manual.md` |
| 참조 이슈 | #54 — SHEET/IMAGE structured serialization, structured BlockRef(0/0) 정상 정책, `ParentChunkContentBuilder` 구조형 콘텐츠 보존 fallback |

## 2. 목표

`ChunkDTO.BlockRef` provenance의 무음 보정 경로를 제거하고 fail-fast 검증을 도입한다.

- 동일 문서/session 중복 `blockOrder` → 즉시 예외(무음 overwrite·병합 제거).
- Parent source 재구성에서 blockOrder 조회 블록의 blockId 일치와 TextBlock offset `0 <= start < end <= text.length()` 검증, `renderFromSource()` 무음 clamp 제거.
- Text provenance 결함은 fail-fast, Table/Sheet/Image 정상 structured 0/0과 혼합 parent `CHILD_DEDUP` fallback은 #54 정책 그대로 유지.
- `blockRefs` ↔ `blockOrders`/`blockIds`/`startLocation`/`endLocation` 정합성을 네 청킹 경로 회귀 테스트로 고정.

## 3. 참조 문서

| 문서 | 경로 | 내용 |
|---|---|---|
| 수행 계획서 | `aiworks/plans/task_m100_55.md` | 전체 작업 계획 및 수락 기준 |
| 개발 매뉴얼 | `docs/manual/parser-chunker-developer-manual.md` | 10.4 BlockRef, 11장 Parent 본문 재구성, 16장 테스트 지침, 19장 변경 확인 목록 |
| 누적기 | `now-cm/now-cm-parser/src/main/java/com/nowone/cm/parser/chunk/support/ChunkAccumulator.java` | `accept()` session 수신, `createBlockRefs()` 병합, `SourceRange` |
| parent 빌더 | `now-cm/now-cm-parser/src/main/java/com/nowone/cm/parser/chunk/support/ParentChunkContentBuilder.java` | `canRebuildFromSource()`/`renderFromSource()`(무음 clamp), `joinWithoutOverlap()`, `hasStructuredRef()` |
| Parent-Child 동기 | `now-cm/now-cm-parser/src/main/java/com/nowone/cm/parser/chunk/impl/ParentChildDocumentChunker.java` | `createBlockMap()`(무음 overwrite), parent 생성 |
| Parent-Child streaming | `now-cm/now-cm-parser/src/main/java/com/nowone/cm/parser/chunk/impl/ParentChildStreamingChunker.java` | session `blockByOrder` 등록, `pruneBlockCache()` |
| 블록·청크 모델 | `now-cm/now-cm-parser/src/main/java/com/nowone/cm/parser/model/BlockDTO.java`, `ChunkDTO.java` | `DocumentBlock`, `BlockRef`(blockOrder·blockId·startOffset·endOffset), `Info`(blockOrders·blockIds·startLocation·endLocation) |
| 기존 테스트 | `now-cm/now-cm-parser/src/test/java/com/nowone/cm/parser/chunk/` | #54의 29개 테스트와 `ChunkTestFixtures` |

## 4. 설계 요약 및 제약

- **#54 structured 0/0 정상 정책**: Table/Sheet/Image는 `structuredPart()`의 `SourceRange(block, 0, 0)`을 정상으로 간주한다. offset 경계 검증은 `TextBlock` ref에만 적용한다. 단독 구조형 문서와 혼합 parent는 `parentContentSource=CHILD_DEDUP` fallback(`joinWithoutOverlap`)을 유지한다.
- **중복 order 검출**:
  - `ChunkAccumulator.accept()`: session 진입 직후(part 생성 전, null block skip 이후) `Set<Integer>`에 `block.order()`를 기록하고 중복이면 즉시 예외. 네 경로(동기·streaming·PC 동기 child·PC streaming child)가 모두 이 누적기를 경유하므로 공통 적용된다.
  - `ParentChildDocumentChunker.createBlockMap()`: `Map.putIfAbsent(order, block)` 반환이 기존 값이면 문서 레벨 중복으로 즉시 예외.
  - `ParentChildStreamingChunker.accept()`: `blockByOrder.put` 전 `containsKey` 검사로 이중 안전장치(주 검출은 child 누적기).
  - 예외는 `IllegalStateException`(session)·`IllegalArgumentException`(문서 입력) 계열로 통일하고 메시지에 `blockOrder`를 포함한다.
- **Parent 재구성 검증 흐름**(`ParentChunkContentBuilder.build`):
  1. `mergeBlockRefs(children)`로 병합.
  2. 병합된 각 ref에 대해 resolve·검증 수행 — 재구성 경로 결정과 무관하게 항상 실행.
     - `blockByOrder.get(ref.blockOrder())`가 `null` → fail-fast(provenance 결함).
     - 블록이 `TextBlock`이면: (a) blockId 일치 — 양쪽 모두 null이면 일치, 한쪽만 null이거나 불일치면 fail-fast, (b) text가 null/blank이면 fail-fast, (c) `0 <= start < end <= text.length()` 위반 시 fail-fast.
     - 블록이 구조형(`TableBlock`/`SheetBlock`/`ImageBlock`/`BreakBlock`)이면 structured로 표시하고 offset 검증 생략(0/0 정상 정책).
  3. 전체 ref가 TextBlock으로 검증 통과 시에만 `renderFromSource()`(BLOCK 재구성), 그 외는 `joinWithoutOverlap()`(CHILD_DEDUP).
- **무음 clamp 제거**: `renderFromSource()`에서 `Math.max(0, Math.min(...))` clamp와 `end <= start` 조기 `continue`를 제거한다. 검증을 통과한 ref만 도달하므로 `text.substring(start, end)`를 그대로 사용한다.
- **계약 불변**: `BlockDTO`·`ChunkDTO`·`DocumentBlock`·청커 인터페이스 시그니처는 변경하지 않는다. 수정은 `ChunkAccumulator`(중복 검사), `ParentChunkContentBuilder`(검증+clamp 제거), 두 Parent-Child 청커(order 등록부)로 한정한다.
- **테스트 기반**: #54의 `ChunkTestFixtures`를 재사용하고, provenance 결함 fixture(중복 order, blockId 불일치, offset 범위 위반, 조회 실패)를 추가한다. `DocumentBlock`을 직접 구성해 결정적으로 검증한다.

## 5. 단계별 계획

### 단계 1: provenance 결함 현황 분석 및 재현 테스트 기반 구성

**목표**: 무음 보정 경로(무음 clamp, 중복 order overwrite, 동일 BlockKey 병합)를 확인하고 재현 테스트로 현재 동작을 고정한다.

**작업 내용**:

1. 현황 분석(소스 수정 없음)
   - `ParentChunkContentBuilder.renderFromSource()`의 offset clamp와 `end <= start` 조기 continue 위치 확인.
   - `ParentChildDocumentChunker.createBlockMap()`·`ParentChildStreamingChunker.accept()`의 `Map.put` 무음 overwrite 확인.
   - `ChunkAccumulator.createBlockRefs()`의 동일 `BlockKey(order, blockId)` 범위 병합 동작 확인(같은 블록의 분할 조각 병합은 정상 범위).
   - 분석 결론을 단계 보고서에 기록.

2. 재현 테스트 추가(현재 동작을 명시하는 테스트)
   - `ChunkAccumulatorTest`(또는 신규 `ProvenanceValidationTest`):
     - 중복 `blockOrder` 주입 시 현재 무음 merge/overwrite 동작을 재현.
     - 범위 밖 Text offset을 가진 ref가 parent 재구성에서 clamp로 보정되는 동작을 재현.
   - 재현 테스트는 이후 단계에서 예외 기대값으로 전환한다.
   - `ChunkTestFixtures`에 결함 fixture(중복 order 문서, blockId 불일치, offset 위반) 헬퍼 추가.

3. 정합성 불변식 문서화
   - 모든 chunk에 대해 `blockOrders` = `blockRefs` 순서의 distinct blockOrder, `blockIds` = non-null blockId의 distinct 목록, `startLocation` = refs 순서 첫 non-null location, `endLocation` = 마지막 non-null location 임을 테스트 주석으로 고정.

**산출물**:
- `now-cm/now-cm-parser/src/test/java/com/nowone/cm/parser/chunk/ProvenanceValidationTest.java` 추가(재현)
- `ChunkTestFixtures.java` 확장(결함 fixture)

**수용 기준(검증)**:
- `./gradlew :now-cm:now-cm-parser:compileTestJava` 통과.
- `./gradlew :now-cm:now-cm-parser:test` 실행 시 재현 테스트가 현재 무음 보정 동작을 명확히 보여준다.
- 결함 시나리오가 테스트로 고정되어 있다.

**커밋 경계**:
- 재현 테스트·fixture를 하나의 커밋으로 `local/task55`에 커밋한다.

**단계 완료 보고서**:
- `aiworks/working/task_m100_55_stage1.md` 작성 후 작업지시자 승인 요청

---

### 단계 2: 동일 문서/session 중복 blockOrder fail-fast 구현

**목표**: 중복 `blockOrder`가 무음으로 덮어써지거나 병합되지 않도록 세 진입점에서 즉시 예외 처리한다.

**작업 내용**:

1. `ChunkAccumulator.accept()` 중복 검사
   - session 필드에 `Set<Integer> seenBlockOrders` 추가.
   - `accept(DocumentBlock block)` 진입 직후(기존 null block skip 이후) `block.order()`를 검사하고 중복이면 `IllegalStateException`(메시지에 blockOrder 포함)을 발생.
   - `finish()`에서 상태 정리 여부는 불필요(세션 종료 후 재사용 금지 규약 유지).
2. `ParentChildDocumentChunker.createBlockMap()` 중복 검사
   - `putIfAbsent` 사용: 기존 값이 있으면 `IllegalArgumentException`(문서 레벨 중복)을 발생.
3. `ParentChildStreamingChunker.accept()` 중복 검사
   - `blockByOrder.put` 전 `containsKey(block.order())` 검사로 이중 안전장치. 주 검출은 child 누적기(`childAccumulator.accept`)가 수행한다.
4. 테스트 구현
   - `ChunkAccumulatorTest`(또는 `ProvenanceValidationTest`): 동일 session에서 동일 order 재입력 → 예외. `null` block은 예외 없이 skip.
   - `ParentChildDocumentChunkerTest`: 중복 order 문서 → 예외.
   - `ParentChildStreamingChunkerTest`: 중복 order 순차 입력 → 예외.
   - 단계 1의 재현 테스트를 예외 기대값으로 전환.

**산출물**:
- `ChunkAccumulator.java` 수정(중복 order 검사)
- `ParentChildDocumentChunker.java` 수정(`createBlockMap` 중복 검사)
- `ParentChildStreamingChunker.java` 수정(`blockByOrder` 등록 전 검사)
- 관련 테스트 확장

**수용 기준(검증)**:
- `./gradlew :now-cm:now-cm-parser:test` 실행 시 중복 order 예외 테스트가 통과한다.
- 정상 문서(유일 order)는 기존 #54 테스트 회귀 없이 통과한다.

**커밋 경계**:
- 중복 order 검증 구현과 해당 테스트를 하나의 커밋으로 커밋한다.

**단계 완료 보고서**:
- `aiworks/working/task_m100_55_stage2.md` 작성 후 작업지시자 승인 요청

---

### 단계 3: Parent source 재구성 provenance 검증 및 무음 clamp 제거

**목표**: `ParentChunkContentBuilder`에서 blockId 일치·Text offset 경계를 검증하고 fail-fast로 전환하며, `renderFromSource()`의 무음 clamp를 제거한다.

**작업 내용**:

1. ref resolve·검증 로직 구현
   - `build()`에서 `mergeBlockRefs` 후, 병합된 각 ref에 대해 resolve·검증을 수행하는 private 메서드 추가.
     - `blockByOrder.get(ref.blockOrder())`가 `null` → fail-fast.
     - `TextBlock` ref: blockId 일치(양쪽 null 허용, 한쪽만 null·불일치 시 fail-fast), text null/blank 시 fail-fast, `0 <= start < end <= text.length()` 위반 시 fail-fast.
     - 구조형 ref: structured로 표시(offset 검증 생략, 0/0 정상 정책).
   - 검증 예외 메시지에 blockOrder·blockId·offset을 포함한다.
2. 재구성 경로 결정
   - 전체 ref가 TextBlock으로 검증 통과 → `renderFromSource()`(BLOCK).
   - 구조형 ref 포함 또는 조합 요건 미충족 → `joinWithoutOverlap()`(CHILD_DEDUP) — #54 fallback 유지.
   - `canRebuildFromSource()`는 검증 통과 결과 기반으로 정리한다(null 블록은 더 이상 CHILD_DEDUP으로 흘러가지 않고 fail-fast).
3. 무음 clamp 제거
   - `renderFromSource()`에서 `Math.max(0, Math.min(...))` clamp와 `end <= start` 조기 `continue` 제거.
   - 검증된 `start`·`end`를 그대로 `text.substring(start, end)`에 사용.
4. 테스트 구현
   - 조회 실패(order 누락) → fail-fast.
   - blockId 불일치(한쪽 null 포함) → fail-fast.
   - `start<0`, `start>=end`, `end>length` 각각 → fail-fast.
   - 정상 TextBlock ref → clamp 없이 정확한 substring 재구성(BLOCK), 기존 `parentContentSource=BLOCK` 유지.
   - Table/Sheet/Image ref(0/0) 단독·혼합 → `CHILD_DEDUP` 유지(#54 `ParentChildStructuredContentPreservationTest` 회귀 확인).
   - 단계 1의 clamp 재현 테스트를 예외 기대값으로 전환.

**산출물**:
- `ParentChunkContentBuilder.java` 수정(resolve·검증, clamp 제거)
- `ParentChildStructuredContentPreservationTest` 및 신규 provenance 테스트 확장

**수용 기준(검증)**:
- `./gradlew :now-cm:now-cm-parser:test` 실행 시 Text provenance 결함 fail-fast와 구조형 0/0·혼합 `CHILD_DEDUP` 유지 테스트가 통과한다.
- 무음 clamp 경로가 제거되었음을 테스트로 확인한다.

**커밋 경계**:
- parent 검증·clamp 제거 구현과 해당 테스트를 하나의 커밋으로 커밋한다.

**단계 완료 보고서**:
- `aiworks/working/task_m100_55_stage3.md` 작성 후 작업지시자 승인 요청

---

### 단계 4: blockRefs·파생 필드 정합성 회귀 테스트 고정

**목표**: `blockRefs`와 `blockOrders`/`blockIds`/`startLocation`/`endLocation`의 정합성 불변식을 네 청킹 경로에서 회귀 테스트로 고정한다.

**작업 내용**:

1. 정합성 헬퍼 추가
   - 테스트 헬퍼(assertion utility): 주어진 `ChunkDTO.Info`에 대해
     - `blockOrders` == `blockRefs` 순서의 distinct blockOrder
     - `blockIds` == `blockRefs`의 non-null blockId distinct 목록
     - `startLocation` == refs 순서 첫 non-null location, `endLocation` == 마지막 non-null location
     - TextBlock ref: `0 <= start < end <= text.length()`
     - 구조형(Table/Sheet/Image) ref: `start==0 && end==0`
     을 단언.
2. 경로별 적용
   - `DefaultDocumentChunkerTest`: 혼합 문서(Text+SHEET+IMAGE+Table) chunk 정합성.
   - `DefaultStreamingChunkerTest`: streaming chunk 정합성.
   - `ParentChildDocumentChunkerTest`: child·parent 양쪽의 blockRefs와 파생 필드 정합성, parent `blockOrders`/`blockIds`가 refs 기준과 일치.
   - `ParentChildStreamingChunkerTest`: streaming parent·child 정합성 및 동기 결과와의 동등성 유지.
   - `ParentChildStructuredContentPreservationTest`: 구조형 ref(0/0) 포함 parent의 refs·파생 필드 정합성.
3. 회귀 확인
   - #54의 SHEET/IMAGE 직렬화·break 제외·동기/스트리밍 동등성 29개 테스트가 그대로 통과하는지 확인.

**산출물**:
- 정합성 테스트 헬퍼 및 네 경로 테스트 확장

**수용 기준(검증)**:
- `./gradlew :now-cm:now-cm-parser:test` 전체 통과(기존 29개 + 신규 정합성·결함 테스트).
- 모든 chunk에서 정합성 불변식이 충족된다.

**커밋 경계**:
- 정합성 회귀 테스트를 하나의 커밋으로 커밋한다.

**단계 완료 보고서**:
- `aiworks/working/task_m100_55_stage4.md` 작성 후 작업지시자 승인 요청

---

### 단계 5: 매뉴얼·문서 갱신 및 최종 빌드 검증

**목표**: 변경된 검증 정책을 매뉴얼에 반영하고 지정 Gradle 검증을 통과시킨 뒤 문서·작업 상태를 마무리한다.

**작업 내용**:

1. 매뉴얼 갱신
   - `docs/manual/parser-chunker-developer-manual.md` 10.4 BlockRef: 중복 blockOrder 금지, Text offset 경계·blockId 일치 검증과 fail-fast, 구조형 0/0 정상 정책을 반영.
   - 11장 Parent 본문 재구성: 검증된 BLOCK 재구성 / 구조형·혼합 `CHILD_DEDUP` fallback 정책 갱신.
   - 19장 변경 확인 목록: BlockRef·원문 offset 정확성 항목 보강.
2. 지정 Gradle 검증 실행
   - `./gradlew :now-cm:now-cm-parser:test`
   - `./gradlew :now-cm:now-cm-parser:build`
3. 문서·작업 상태 갱신
   - 단계 완료 보고서: `aiworks/working/task_m100_55_stage5.md`
   - 최종 결과 보고서: `aiworks/report/task_m100_55_report.md`
   - 오늘 할일: `aiworks/todos/todo_20260911.md`의 #55 상태 갱신
4. 커밋 정리
   - 타스크 브랜치(`local/task55`)에서 단계별 소스 커밋과 `_stage{N}.md`를 함께 커밋하고, 최종 보고서·할일 갱신도 커밋한다.
   - merge 전 `git status`로 미커밋 파일이 없는지 확인한다.

**산출물**:
- `docs/manual/parser-chunker-developer-manual.md` 갱신
- Gradle 검증 실행 결과
- `aiworks/working/task_m100_55_stage5.md`
- `aiworks/report/task_m100_55_report.md`
- `aiworks/todos/todo_20260911.md` 갱신

**수용 기준(검증)**:
- 위 2개 Gradle 명령이 모두 통과한다.
- 매뉴얼 10.4·11장·19장이 변경 후 코드와 일치한다.
- 수행 계획서 `aiworks/plans/task_m100_55.md`의 수락 기준(중복 order 예외, blockId 일치, Text offset 경계, 무음 clamp 제거, 구조형 0/0·혼합 CHILD_DEDUP 유지, 정합성)이 모두 테스트로 검증되었음을 최종 보고서에 기록한다.

**커밋 경계**:
- 매뉴얼 갱신을 하나의 커밋으로, 최종 보고서·할일 갱신을 별도 커밋으로 `local/task55`에 커밋한다.

**단계 완료 보고서**:
- `aiworks/working/task_m100_55_stage5.md` 작성 후 작업지시자 승인 요청

## 6. 통합 검증 계획

| 검증 항목 | 검증 방법 |
|---|---|
| 중복 order fail-fast | 동기·streaming·PC 동기·PC streaming에서 동일 `blockOrder` 주입 시 즉시 예외 검증 |
| blockId 일치 | blockOrder 조회 블록과 ref blockId 불일치(한쪽 null 포함) fixture fail-fast |
| Text offset 경계 | `start<0`·`start>=end`·`end>length` fixture fail-fast |
| 무음 clamp 제거 | 범위 밖 offset이 clamp 대신 예외로 거부되는지 검증 |
| 구조형 0/0 정책 | Table/Sheet/Image ref 0/0 유지, 단독·혼합 parent `CHILD_DEDUP` 유지 |
| 파생 필드 정합성 | `blockRefs` 기준 `blockOrders`/`blockIds`/`startLocation`/`endLocation` 불변식 네 경로 검증 |
| 회귀 | #54의 SHEET/IMAGE·break 제외·동기/스트리밍 동등성 29개 테스트 유지 |

```bash
./gradlew :now-cm:now-cm-parser:test
./gradlew :now-cm:now-cm-parser:build
```

> `:now-cm:now-cm-parser-default:build`는 #54에서 확인된 무관한 선행 DOCX 테스트 3건 실패로 검증 대상에서 제외한다(수정하지 않음).

## 7. 게이트 규칙(AGENTS.md 준수)

- 각 단계 완료 후 단계 완료 보고서(`aiworks/working/task_m100_55_stage{N}.md`)를 작성하고 작업지시자 승인을 받기 전까지 다음 단계를 진행하지 않는다.
- 각 단계의 소스 커밋과 함께 해당 단계 완료 보고서를 타스크 브랜치에서 커밋한다.
- 최종 결과 보고서(`aiworks/report/task_m100_55_report.md`)와 오늘 할일(`aiworks/todos/todo_20260911.md`) 갱신도 타스크 브랜치에서 커밋하며, merge 전 반드시 `git status`로 미커밋 파일이 없음을 확인한다.

## 8. 제외 범위

- 신규 범용 validation framework 도입(기존 클래스 내부 검증으로 한정)
- 청크·BlockRef 결과의 DB 저장 및 FLM 파일 상태 전이 연동
- #56 Streaming 계약·동기 처리 동등성(별도 이슈)
- `BlockDTO`·`ChunkDTO`·`DocumentBlock` 및 청커 인터페이스 시그니처 변경
- 포맷별 `DocumentParser` 구현 변경, 신규 포맷 추가
- `:now-cm:now-cm-parser-default`의 무관 선행 DOCX 테스트 수정

## 9. 리스크

| 리스크 | 영향 | 대응 |
|---|---|---|
| 중복 order fail-fast 오탐 | 정상 문서 거부 | order 유일성 전제를 문서화하고, 오탐 시 재현 테스트로 원인 분리 |
| Text offset 검증이 구조형 0/0 오탐 | Table/Sheet/Image parent 오작동 | 검증을 TextBlock ref로 한정, 구조형 0/0은 정상 분기 유지 |
| blockId null 처리 모호 | 불필요한 fail-fast | 양쪽 null 일치 허용, 한쪽만 null이면 결함 |
| fail-fast 예외 타입·메시지 불일치 | 상위 계층 오류 처리 혼란 | 예외 타입 통일, 메시지에 blockOrder·blockId·offset 포함 |
| 무음 clamp 제거로 기존 문서 런타임 예외 | 배포 후 회귀 | 재현 테스트로 결함 문서화, 파급을 계획서에 명시 |
| 정합성 테스트의 구현 세부 과의존 | 리팩터링 취약 | `blockRefs` 기준 불변식 검증 방식 유지 |
| #54 구조형 fallback 회귀 | parent 콘텐츠 보존 손상 | `ParentChildStructuredContentPreservationTest` 유지·회귀 확인 |

---

**작성일**: 2026-09-11

**작성자**: AI Agent

**상태**: 승인 완료(사용자 사전 일괄 승인)
