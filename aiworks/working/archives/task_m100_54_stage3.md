# 단계 완료 보고서 - SHEET·IMAGE 청킹 무음 유실 제거 Stage 3

## 1. 기본 정보

| 항목 | 내용 |
|---|---|
| 이슈 번호 | #54 |
| 마일스톤 | m100 |
| 작업 브랜치 | local/task54 |
| 대상 모듈 | now-cm-parser |
| 단계 | Stage 3 - IMAGE structured part 직렬화 구현 |
| 상태 | 완료 |

## 2. 작업 내용

- `ChunkAccumulator#createParts()`의 `IMAGE` 분기를 `createImageParts(block)`로 연결하고, 제외 목록을 `PAGE_BREAK`·`SECTION_BREAK`만 남겼다.
  ```java
  return switch(block.type()) {
      case TABLE -> createTableParts(block);
      case SHEET -> createSheetParts(block);
      case IMAGE -> createImageParts(block);
      case PAGE_BREAK, SECTION_BREAK -> List.of();
      default -> createTextParts(block);
  };
  ```
- `createImageParts(DocumentBlock)`를 구현했다.
  - `ImageBlock`이 아니면 `List.of()`.
  - `[IMAGE]` 마커에 `name`·`altText`·`contentType`·`resourceId`를 고정 순서로 `key=value` 결합.
  - `location`이 있으면 non-null 필드만 `pageNo`·`slideNo`·`sheetName`·`sectionNo`·`rowNo`·`columnNo`로 표현.
  - binary `data()`는 절대 포함하지 않음.
  - 메타가 전혀 없어도 `[IMAGE]` 마커 part를 생성해 무음 유실을 방지.
  - 결과 텍스트를 기존 `structuredParts()`로 넘겨 `maxTokens` 초과 시 분할하고, `structuredPart()`의 `SourceRange(block, 0, 0)`으로 `BlockRef`에 order·blockId를 보존.
- `PAGE_BREAK`·`SECTION_BREAK`는 계속 청크 part를 만들지 않음을 테스트로 고정했다.

## 3. 관련 파일

| 파일 | 내용 |
|---|---|
| `now-cm/now-cm-parser/src/main/java/com/nowone/cm/parser/chunk/support/ChunkAccumulator.java` | `createParts()` IMAGE 분기, `createImageParts()`·`appendMeta()` 추가, 제외 목록 축소 |
| `now-cm/now-cm-parser/src/test/java/com/nowone/cm/parser/chunk/ChunkAccumulatorTest.java` | IMAGE 메타·binary 제외·location·placeholder·BlockRef·분할 5개, break 제외 2개 |

## 4. 검증 결과

```bash
./gradlew :now-cm:now-cm-parser:test
```

결과: **성공**

- IMAGE 메타 직렬화(`[IMAGE] name=chart.png altText=Q1 chart contentType=image/png resourceId=res-123 pageNo=1`), binary `data` 미포함.
- 메타 없는 이미지도 `[IMAGE]` placeholder로 보존, location 필드만 렌더링(`[IMAGE] slideNo=2 sheetName=Sheet1`).
- `blockRefs` order·blockId 보존, offset 0/0.
- `maxTokens` 초과 이미지 메타 분할(각 청크 `maxTokens` 이하) 및 marker·메타 보존.
- `PAGE_BREAK`·`SECTION_BREAK` 단독·혼합 모두 청크 미생성(텍스트는 보존).

## 5. 승인 기록

본 작업은 사용자 사전 일괄 승인(사용자 지시 "모두승인. 마지막까지 완료")에 따라 진행되었다. Stage 3의 IMAGE 직렬화 및 break 제외 정책 결과를 기록한다.

## 6. 다음 단계

Stage 4: 네 청킹 경로 회귀 및 동기/스트리밍 동등성 검증.

---

**작성일**: 2026-09-11

**작성자**: AI Agent

**상태**: 완료
