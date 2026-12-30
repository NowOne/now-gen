# 최종 결과 보고서 - SHEET·IMAGE 블록 청킹 무음 유실 제거

## 1. 기본 정보

| 항목 | 내용 |
|---|---|
| 이슈 번호 | #54 |
| 이슈 제목 | SHEET·IMAGE 블록의 무음 유실을 제거하거나 명시적으로 진단한다. |
| 마일스톤 | m100 |
| 작업 브랜치 | local/task54 |
| 대상 도메인 | now-cm |
| 대상 모듈 | now-cm-parser |
| 참조 매뉴얼 | `docs/manual/parser-chunker-developer-manual.md` |
| 상태 | 완료 |

## 2. 작업 요약

`ChunkAccumulator#createParts()`가 `SHEET`·`IMAGE` 블록을 `List.of()`로 반환해 청킹 결과에서 조용히 사라지던 분기를 제거하고, 두 블록을 structured part로 직렬화하여 청크 본문과 `BlockRef`(order/blockId)에 보존했다. `PAGE_BREAK`·`SECTION_BREAK`는 본문 정보가 없으므로 계속 제외했다. 일반·Parent-Child·일반 streaming·Parent-Child streaming 네 경로가 모두 `ChunkAccumulator`로 수렴하므로 단일 수정으로 공통 적용되었고, 회귀 테스트로 내용 보존과 동기/스트리밍 동등성을 검증했다. Oracle Gate 2차 보정으로 `ParentChunkContentBuilder`의 구조형 콘텐츠 보존 fallback도 반영했다.

## 3. 주요 변경 내용

### 3.1 `ChunkAccumulator` — Sheet/Image structured serialization

`now-cm/now-cm-parser/src/main/java/com/nowone/cm/parser/chunk/support/ChunkAccumulator.java`

- `createParts()` 분기 변경:
  ```java
  return switch(block.type()) {
      case TABLE -> createTableParts(block);
      case SHEET -> createSheetParts(block);
      case IMAGE -> createImageParts(block);
      case PAGE_BREAK, SECTION_BREAK -> List.of();
      default -> createTextParts(block);
  };
  ```
- `createSheetParts()`: `[SHEET] {sheetName}` 마커(이름 없으면 `[SHEET]`), 비공백 셀 row/column 오름차순 정렬, `R{row+1}C{column+1}={value}` 좌표·표시값(displayValue 우선, 없으면 value), 같은 행은 탭·다른 행은 줄바꿈. 셀이 없어도 placeholder part 생성.
- `createImageParts()`: `[IMAGE]` 마커 + `name`·`altText`·`contentType`·`resourceId` 고정 순서 메타, `location`은 non-null 필드만 표현. binary `data`는 절대 포함하지 않음. 메타가 없어도 placeholder part 생성.
- 두 직렬화 모두 결과가 `maxTokens`를 초과하면 기존 `structuredParts()`/`splitText()`로 분할하고, `structuredPart()`의 `SourceRange(block, 0, 0)`으로 `BlockRef`에 order·blockId를 보존한다.

### 3.2 `ParentChunkContentBuilder` — structured-content 보존 fallback

`now-cm/now-cm-parser/src/main/java/com/nowone/cm/parser/chunk/support/ParentChunkContentBuilder.java`

- 기존 `joinWithoutOverlap()`의 문자열 suffix/prefix 중복 제거가 서로 다른 child로 분리된 동일 `[SHEET]`/`[IMAGE]` placeholder·반복 메타를 정상 반복 내용임에도 삭제할 수 있어, 인접 child 중 하나라도 구조형(non-`TextBlock`) ref를 포함하면 중복 제거를 적용하지 않고 원문 child content를 모두 보존하도록 수정(`joinWithoutOverlap(children, blockByOrder)`, `hasStructuredRef()`).
- `TextBlock`만 있는 child 사이에서는 기존 suffix/prefix overlap 제거 동작 유지.
- refs가 모두 `TextBlock`이면 `parentContentSource=BLOCK` 재구성, 구조형이 섞이면 `CHILD_DEDUP` fallback(콘텐츠 보존 우선).

### 3.3 신규 core 청킹 테스트(29개)

`now-cm/now-cm-parser/src/test/java/com/nowone/cm/parser/chunk/`

| 테스트 | 개수 | 검증 내용 |
|---|---|---|
| `ChunkAccumulatorTest` | 15 | SHEET 직렬화 6, IMAGE 직렬화 5, break 제외 2, Text/Table 회귀 2 |
| `DefaultDocumentChunkerTest` | 4 | 일반 동기 경로: 지원 판별, 혼합 순서 보존, SHEET/IMAGE 단독 |
| `DefaultStreamingChunkerTest` | 2 | 일반 streaming ↔ 동기 동등성, SHEET/IMAGE 보존 |
| `ParentChildDocumentChunkerTest` | 2 | Parent-Child 동기: child/parent 보존, Text-only `BLOCK` 재구성 유지 |
| `ParentChildStreamingChunkerTest` | 2 | Parent-Child streaming ↔ 동기 동등성, child/parent 보존 |
| `ParentChildStructuredContentPreservationTest` | 4 | 구조형 분할 시 parent 콘텐츠 보존(대형 SHEET/IMAGE, 동일 placeholder·메타 반복) |
| `ChunkTestFixtures` | - | `DocumentBlock` fixture 헬퍼(외부 포맷 비의존) |

### 3.4 매뉴얼 갱신

`docs/manual/parser-chunker-developer-manual.md`

- 11장 "SHEET 및 IMAGE 청킹"으로 재작성: 구현 switch, SHEET/IMAGE 직렬화 규칙, 크기 분할·Provenance, 제외 정책, Parent 본문 재구성, placeholder·혼합 break 표현.
- 16장 테스트 지침, 19장 변경 확인 목록 갱신.

## 4. 산출물

| 구분 | 경로 |
|---|---|
| 수행 계획서 | `aiworks/plans/task_m100_54.md` (승인 완료) |
| 구현 계획서 | `aiworks/plans/task_m100_54_impl.md` (승인 완료) |
| 단계 보고서 | `aiworks/working/task_m100_54_stage1.md` ~ `stage5.md` |
| 최종 보고서 | `aiworks/report/task_m100_54_report.md` |
| 오늘 할일 | `aiworks/todos/todo_20260911.md` |
| 소스 | `now-cm/now-cm-parser/src/main/java/com/nowone/cm/parser/chunk/support/ChunkAccumulator.java`, `ParentChunkContentBuilder.java` |
| 테스트 | `now-cm/now-cm-parser/src/test/java/com/nowone/cm/parser/chunk/` |

## 5. 수락 기준 충족

| 수락 기준 | 결과 |
|---|---|
| `SHEET` 블록만 존재 → 청크 ≥ 1, 시트명·셀 표시값 포함 | 충족 |
| `IMAGE` 블록만 존재 → 청크 ≥ 1, 메타 포함 | 충족 |
| `IMAGE` binary `data` → 청크 본문 미포함 | 충족 |
| `SHEET`/`IMAGE` + Text 혼합 → 순서 보존·유실 없음 | 충족 |
| `BlockRef`에 SHEET/IMAGE order·blockId 포함, offset 0/0 | 충족 |
| `PAGE_BREAK`·`SECTION_BREAK` → 청크 미생성(기존 유지) | 충족 |
| `maxTokens` 초과 직렬화 → maxTokens 이내 분할 | 충족 |
| 네 청킹 경로 내용 보존, 동기/스트리밍 동등 | 충족 |
| 기존 Text/Table 동작·offset 규약 회귀 없음 | 충족 |

## 6. Oracle Gate

| 차수 | 결과 | 내용 |
|---|---|---|
| 1차 | 미통과(보정 대상 식별) | 구조형 child가 섞인 Parent fallback의 문자열 중복 제거가 동일 placeholder/반복 메타를 삭제할 수 있는 문제 식별 |
| 2차 | **PASS** | `ParentChunkContentBuilder` 구조형 콘텐츠 보존 fallback 보정 + `ParentChildStructuredContentPreservationTest` 4개로 재검증 |

## 7. 검증 명령/결과

```bash
./gradlew :now-cm:now-cm-parser:compileTestJava
./gradlew :now-cm:now-cm-parser:test
./gradlew :now-cm:now-cm-parser:build
```

결과: **모두 성공**(`BUILD SUCCESSFUL`)

- `compileTestJava` → 성공
- `test` → **29개 테스트 통과**(failures=0, errors=0)
- `build` → 성공

```bash
./gradlew :now-cm:now-cm-parser-default:build
```

결과: **실패(본 이슈와 무관)**

- #54와 무관한 local/devel 선행 DOCX 테스트 3건이 실패하여 실패한 상태이며, 이를 성공으로 기록하거나 수정하지 않았다.
- 구체 원인:
  - `ParseDTO.Metadata`의 epoch-millis 전환 후 `Instant` 기대값이 잔존한 테스트 2건
  - 혼합 DOCX에서 두 번째 표의 잘못된 기대값을 검증하는 테스트 1건

## 8. 영향 범위

| 영역 | 영향 |
|---|---|
| now-cm-parser(chunk 코어) | `ChunkAccumulator`·`ParentChunkContentBuilder` 수정. core 계약(`BlockDTO`·`ChunkDTO`·`DocumentBlock`) 및 청커 인터페이스 시그니처 변경 없음 |
| now-cm-parser 테스트 | `src/test/java/com/nowone/cm/parser/chunk/` 신규(테스트 29개 + fixture) |
| 매뉴얼 | `parser-chunker-developer-manual.md` 11·16·19장 갱신 |
| now-cm-parser-default | 소스·테스트 변경 없음. 빌드 실패 3건은 선행 DOCX 테스트 기대값 문제로 본 이슈와 무관 |

## 9. 남은 리스크 및 후속 후보

| 항목 | 내용 |
|---|---|
| parser-default DOCX 테스트 3건 | #54와 무관한 선행 실패(epoch-millis 기대값 2건, 혼합 DOCX 표 기대값 1건). 별도 이슈로 정정 필요 |
| OCR·이미지 vector화 | parser core 범위 외(상위 AI/RAG 모듈 책임) |
| SHEET 셀 병합·수식 | 셀 구조 완전 복원·계산은 범위 제외 |
| graphify 갱신 | 본 이슈에서 미수행. 이후 정리 시 `graphify update .` 적용 가능 |

## 10. 최종 결론

#54 작업 범위인 SHEET·IMAGE 블록 청킹 무음 유실 제거를 완료했다. `ChunkAccumulator#createParts()` 한 곳의 수정으로 일반·Parent-Child·streaming 네 경로에 SHEET/IMAGE structured 직렬화를 공통 적용하고, `PAGE_BREAK`·`SECTION_BREAK` 제외 정책을 유지했다. Oracle Gate 2차 PASS로 `ParentChunkContentBuilder` 구조형 콘텐츠 보존 fallback까지 검증했으며, 모듈 테스트 29개와 지정 Gradle 검증 3종을 통과했다. `now-cm-parser-default` 빌드 실패 3건은 #54와 무관한 선행 DOCX 테스트 기대값 문제로 본 작업의 성공 결과에 포함하지 않았다.

---

**작성일**: 2026-09-11

**작성자**: AI Agent

**상태**: 완료