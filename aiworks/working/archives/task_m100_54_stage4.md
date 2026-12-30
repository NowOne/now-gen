# 단계 완료 보고서 - SHEET·IMAGE 청킹 무음 유실 제거 Stage 4

## 1. 기본 정보

| 항목 | 내용 |
|---|---|
| 이슈 번호 | #54 |
| 마일스톤 | m100 |
| 작업 브랜치 | local/task54 |
| 대상 모듈 | now-cm-parser |
| 단계 | Stage 4 - 네 청킹 경로 회귀 및 동기/스트리밍 동등성 검증 |
| 상태 | 완료 |

## 2. 작업 내용

- 네 청킹 경로(일반 동기·일반 streaming·Parent-Child 동기·Parent-Child streaming)가 모두 `ChunkAccumulator`를 경유하므로, SHEET/IMAGE 보존이 공통 적용됨을 경로별 테스트로 검증했다.
- 혼합 문서(Text → SHEET → IMAGE → Text)에서 본문·block order·blockId·BlockRef(구조형 offset 0/0) 보존과 동기/스트리밍 결과 동등성을 확인했다.
- **Oracle Gate 2차 보정 — `ParentChunkContentBuilder` structured-content 보존 fallback**:
  - 기존 `joinWithoutOverlap()`은 문자열 suffix/prefix 중복 제거를 무조건 적용하여, 서로 다른 child로 분리된 동일 `[SHEET]`/`[IMAGE]` placeholder·반복 메타를 정상 반복 내용임에도 삭제할 수 있었다.
  - 인접 child 중 하나라도 구조형(non-`TextBlock`) ref를 포함하면 중복 제거를 적용하지 않고 separator와 원문 child content를 모두 보존하도록 수정했다(`hasStructuredRef()` 추가).
  - `TextBlock`만 있는 child 사이에서는 기존 suffix/prefix overlap 제거 동작을 유지한다.
  - `canRebuildFromSource()`는 refs가 모두 `TextBlock`일 때만 `BLOCK` 재구성하고, 구조형이 섞이면 `CHILD_DEDUP` fallback으로 본문을 구성한다.
- 대형 SHEET/IMAGE를 낮은 child `maxTokens`로 여러 child로 분할한 뒤에도 parent 본문에 모든 셀·메타·marker가 보존되고 structured BlockRef(0/0)가 유지되는지 검증했다.

## 3. 관련 파일

| 파일 | 내용 |
|---|---|
| `now-cm/now-cm-parser/src/main/java/com/nowone/cm/parser/chunk/support/ParentChunkContentBuilder.java` | `joinWithoutOverlap(children, blockByOrder)`, `hasStructuredRef()` 추가 — 구조형 포함 시 콘텐츠 보존 우선 |
| `now-cm/now-cm-parser/src/test/java/com/nowone/cm/parser/chunk/DefaultDocumentChunkerTest.java` | 일반 동기 경로 4개(지원 판별, 혼합 순서 보존, SHEET 단독, IMAGE 단독) |
| `now-cm/now-cm-parser/src/test/java/com/nowone/cm/parser/chunk/DefaultStreamingChunkerTest.java` | 일반 streaming 동등성·보존 2개 |
| `now-cm/now-cm-parser/src/test/java/com/nowone/cm/parser/chunk/ParentChildDocumentChunkerTest.java` | Parent-Child 동기 child/parent 보존 2개 |
| `now-cm/now-cm-parser/src/test/java/com/nowone/cm/parser/chunk/ParentChildStreamingChunkerTest.java` | Parent-Child streaming 동등성·보존 2개 |
| `now-cm/now-cm-parser/src/test/java/com/nowone/cm/parser/chunk/ParentChildStructuredContentPreservationTest.java` | 구조형 분할 시 parent 콘텐츠 보존(동기·스트리밍) 4개 |

## 4. 검증 결과

```bash
./gradlew :now-cm:now-cm-parser:test
```

결과: **성공** — 모듈 테스트 29개 통과

- 동기/스트리밍 결과 `isEqualTo` 동등성 확인(일반·Parent-Child).
- 대형 SHEET(300행) 분할 시 parent에 모든 셀 값 보존, marker 미삭제.
- 대형 IMAGE(장문 altText) 분할 시 parent에 전체 메타 보존.
- 동일 placeholder `[IMAGE]` 2개가 parent에서 `[IMAGE]\n\n[IMAGE]`로 모두 보존(중복 제거로 인한 유실 없음).
- 동일 메타 IMAGE 2개도 parent에서 양쪽 모두 보존.
- `TextBlock`만 있는 문서는 `parentContentSource=BLOCK` 재구성 유지(회귀 없음).
- `TextBlock`·`TableBlock` 기존 청킹 결과 및 offset 규약(Text 실제 offset, 구조형 0/0) 유지.

## 5. Oracle Gate 결과

- 1차 검토에서 구조형 child가 섞인 Parent fallback의 문자열 중복 제거가 정상 반복 내용을 삭제할 수 있는 문제가 식별되었다.
- Stage 4에서 `ParentChunkContentBuilder` 보존 fallback으로 보정하고 `ParentChildStructuredContentPreservationTest` 4개로 재검증하여 **Oracle Gate 2차 PASS**를 완료했다.

## 6. 승인 기록

본 작업은 사용자 사전 일괄 승인(사용자 지시 "모두승인. 마지막까지 완료")에 따라 진행되었다. Stage 4의 경로별 회귀·동등성 검증 및 Oracle Gate 2차 보정 결과를 기록한다.

## 7. 다음 단계

Stage 5: 매뉴얼·문서 갱신 및 최종 빌드 검증.

---

**작성일**: 2026-09-11

**작성자**: AI Agent

**상태**: 완료
