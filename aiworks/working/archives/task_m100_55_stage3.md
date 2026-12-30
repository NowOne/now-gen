# 단계 완료 보고서 - Provenance 및 BlockRef 검증 강화 Stage 3

## 1. 기본 정보

| 항목 | 내용 |
|---|---|
| 이슈 번호 | #55 |
| 마일스톤 | m100 |
| 작업 브랜치 | local/task55 |
| 대상 모듈 | now-cm-parser |
| 단계 | Stage 3 - Parent source 재구성 provenance 검증 및 무음 clamp 제거 |
| 상태 | 완료 |

## 2. 작업 내용

- `ParentChunkContentBuilder`에 raw Text BlockRef pre-merge 검증과 병합 ref 재검증을 도입했다.
  - `validateChildRefs(children, blockByOrder)`: 병합 전에 각 child의 raw `BlockRef`를 개별 검증한다. 동일 BlockKey(blockOrder, blockId)에 정상 ref와 결함 ref(`start==end` 등)가 섞여도 `mergeBlockRefs`의 min/max 병합이 결함을 숨기지 않는다.
  - `validateAndCanRebuild(refs, blockByOrder)`: 병합 ref를 방어적으로 재검증하고 전체 ref가 TextBlock으로 재구성 가능한지 판정한다.
  - `validateRef`/`validateTextRef`: blockOrder 조회 실패, TextBlock blockId 불일치(한쪽만 null 포함, 양쪽 모두 null이면 일치), text null/blank, offset `0 <= start < end <= text.length()` 위반 시 `IllegalArgumentException`으로 fail-fast.
- 구조형(Table/Sheet/Image) ref는 정상 structured 0/0으로 offset 검증을 생략하고, 전체 ref가 구조형이거나 혼합이면 `CHILD_DEDUP` fallback을 유지한다.
- `renderFromSource()`의 무음 clamp(`Math.min/Math.max`)와 `end <= start` 조기 `continue`를 제거하고, 검증을 통과한 offset을 그대로 `text.substring(start, end)`에 사용한다.
- `ProvenanceValidationTest`의 parent 재구성 검증 테스트 12개를 구현했다.

## 3. 관련 파일

| 파일 | 내용 |
|---|---|
| `now-cm/now-cm-parser/src/main/java/com/nowone/cm/parser/chunk/support/ParentChunkContentBuilder.java` | `validateChildRefs`(pre-merge), `validateAndCanRebuild`/`validateRef`/`validateTextRef`/`sameBlockId`, `renderFromSource` clamp 제거 |
| `now-cm/now-cm-parser/src/test/java/com/nowone/cm/parser/chunk/ProvenanceValidationTest.java` | parent 검증 12개(조회 실패, blockId 불일치·한쪽 null, 양쪽 null 성공, zero-length·end 초과, 정상 offset 무clamp, 동일 BlockKey 결함 병합 미은폐 2건, 정상 분할 병합, 구조형/혼합 CHILD_DEDUP) |

## 4. 검증 결과

```bash
./gradlew :now-cm:now-cm-parser:test
```

결과: **성공**

- blockOrder 조회 실패·blockId 불일치·offset 위반 → fail-fast(메시지에 blockOrder·blockId·offset 포함).
- 양쪽 모두 null blockId는 일치로 재구성 성공, 한쪽만 null은 결함.
- 동일 BlockKey의 `start==end`/`end==length` 결함 ref가 병합에 숨지 않고 거부.
- 정상 TextBlock ref는 clamp 없이 정확한 substring으로 재구성(BLOCK), 정상 분할 조각(0..5+5..11)은 병합 후 0..11 재구성.
- 구조형(0/0)·혼합 parent는 `CHILD_DEDUP` fallback으로 콘텐츠 보존(#54 회귀 없음).

## 5. 승인 기록

본 작업은 사용자 사전 일괄 승인(사용자 지시 "모두승인. 마지막까지 완료")에 따라 진행되었다. Stage 3의 parent provenance 검증·clamp 제거 결과를 기록한다.

## 6. 다음 단계

Stage 4: blockRefs·파생 필드 정합성 회귀 테스트 고정 및 streaming source-map lifecycle 보정.

---

**작성일**: 2026-09-11

**작성자**: AI Agent

**상태**: 완료