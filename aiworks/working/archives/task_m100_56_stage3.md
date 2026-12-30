# 단계 완료 보고서 - Streaming 계약 및 동기 처리 동등성 Stage 3

## 1. 기본 정보

| 항목 | 내용 |
|---|---|
| 이슈 번호 | #56 |
| 마일스톤 | m100 |
| 작업 브랜치 | local/task56 |
| 대상 모듈 | now-cm-parser |
| 단계 | Stage 3 - ParentChild 동기·streaming session 위임과 identity 통일 |
| 상태 | 완료 |

## 2. 작업 내용

- **동기·streaming session 위임**: `ParentChildDocumentChunker.chunk()`가 기존의 독자 `groupChildren`/`createParent`/`createChild`/`createBlockMap`/`startsWithHeading` 로직을 제거하고, 내부적으로 `ParentChildStreamingChunker`의 `Session`에 문서 blocks를 **순차 공급**하도록 재작성했다.
  - 두 경로가 동일한 heading reset·target 도달·max 초과·finish residual(parent flush) 경계 판정을 사용하므로 grouping drift가 구조적으로 제거된다.
  - 동기 경로의 중복 blockOrder fail-fast·parent provenance 검증은 streaming Session(`seenBlockOrders`·`ChunkAccumulator`)과 `ParentChunkContentBuilder`를 그대로 경유해 유지된다.
- **identity 통일**: `ParentChildStreamingChunker`에 `getChunkerName()`="PARENT_CHILD", `getChunkerVersion()`="1.1.0" 오버라이드를 추가해 동기와 동일한 chunker identity를 반환한다.
- `ParentChildSyncStreamingEquivalenceTest` 5개를 구현했다.

## 3. 관련 파일

| 파일 | 내용 |
|---|---|
| `now-cm/now-cm-parser/.../chunk/impl/ParentChildDocumentChunker.java` | streaming Session 위임으로 재작성(독자 grouping 로직 제거) |
| `now-cm/now-cm-parser/.../chunk/impl/ParentChildStreamingChunker.java` | `getChunkerName()`/`getChunkerVersion()` 오버라이드 추가 |
| `now-cm/now-cm-parser/src/test/java/com/nowone/cm/parser/chunk/ParentChildSyncStreamingEquivalenceTest.java` | heading/target/max/finish residual 동등성·name/version 일치 5개 |

## 4. 검증 결과

```bash
./gradlew :now-cm:now-cm-parser:test
```

결과: **성공**

- heading boundary: `splitOnHeading` 경계에서 동기·streaming chunk 시퀀스가 동등.
- target 도달 flush, max 초과 flush, finish residual(parent flush) 각각 동등.
- content·metadata(role/parentContentSource/childCount/chunker)·blockRefs·index(parentIndex 포함) 기준 비교.
- chunker name/version이 동기·streaming에서 동일(`PARENT_CHILD`/`1.1.0`).
- #54/#55의 `ParentChildStructuredContentPreservationTest`·`ProvenanceValidationTest`·`ChunkConsistencyTest` 회귀 없음.

## 5. 승인 기록

본 작업은 사용자 사전 일괄 승인(사용자 지시 "모두승인. 마지막까지 완료")에 따라 진행되었다. Stage 3의 ParentChild session 위임·identity 통일 결과를 기록한다.

## 6. 다음 단계

Stage 4: subscriber finish exactly once 및 통합 회귀.

---

**작성일**: 2026-09-11

**작성자**: AI Agent

**상태**: 완료