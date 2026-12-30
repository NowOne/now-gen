# 단계 완료 보고서 - Provenance 및 BlockRef 검증 강화 Stage 2

## 1. 기본 정보

| 항목 | 내용 |
|---|---|
| 이슈 번호 | #55 |
| 마일스톤 | m100 |
| 작업 브랜치 | local/task55 |
| 대상 모듈 | now-cm-parser |
| 단계 | Stage 2 - 동일 문서/session 중복 blockOrder fail-fast 구현 |
| 상태 | 완료 |

## 2. 작업 내용

- `ChunkAccumulator.accept()`에 session 전역 `seenBlockOrders` 집합을 추가하고, `null` block skip 이후 `block.order()` 중복을 즉시 감지해 `IllegalStateException`(메시지에 blockOrder 포함)으로 거부한다. 네 청킹 경로가 모두 이 누적기를 경유하므로 공통 적용된다.
- `ParentChildDocumentChunker.createBlockMap()`을 `putIfAbsent` 방식으로 변경해 문서 레벨 중복 order를 `IllegalArgumentException`으로 거부한다(무음 overwrite 제거).
- `ParentChildStreamingChunker`에 session 전역 `seenBlockOrders`를 추가하고 `accept()` 초기에 검사한다. heading reset으로 childAccumulator가 교체되거나 parent flush 후 `blockByOrder`가 prune되어도 order 유일성은 session 전역 집합으로 유지된다.
- `ProvenanceValidationTest`의 중복 order 검증 테스트 7개를 구현했다.

## 3. 관련 파일

| 파일 | 내용 |
|---|---|
| `now-cm/now-cm-parser/src/main/java/com/nowone/cm/parser/chunk/support/ChunkAccumulator.java` | `seenBlockOrders` + `accept()` 중복 검사 |
| `now-cm/now-cm-parser/src/main/java/com/nowone/cm/parser/chunk/impl/ParentChildDocumentChunker.java` | `createBlockMap()` `putIfAbsent` 중복 검사 |
| `now-cm/now-cm-parser/src/main/java/com/nowone/cm/parser/chunk/impl/ParentChildStreamingChunker.java` | session `seenBlockOrders` + `accept()` 초기 검사 |
| `now-cm/now-cm-parser/src/test/java/com/nowone/cm/parser/chunk/ProvenanceValidationTest.java` | 중복 order fail-fast 7개(null skip, 동기·streaming·PC 동기·PC streaming, heading reset·prune 후 재입력) |

## 4. 검증 결과

```bash
./gradlew :now-cm:now-cm-parser:test
```

결과: **성공**

- 동일 accumulator session·Default 동기·Default streaming·PC 동기·PC streaming 중복 order → 즉시 `IllegalStateException`/`RuntimeException`(blockOrder 포함).
- `null` block은 order 등록 없이 기존대로 skip.
- heading reset·parent flush·prune 후 같은 order 재입력도 session 전역 집합으로 거부.
- 정상 문서(유일 order)는 기존 #54 테스트 회귀 없이 통과.

## 5. 승인 기록

본 작업은 사용자 사전 일괄 승인(사용자 지시 "모두승인. 마지막까지 완료")에 따라 진행되었다. Stage 2의 중복 blockOrder fail-fast 구현 결과를 기록한다.

## 6. 다음 단계

Stage 3: Parent source 재구성 provenance 검증 및 무음 clamp 제거.

---

**작성일**: 2026-09-11

**작성자**: AI Agent

**상태**: 완료