# 단계 완료 보고서 - Provenance 및 BlockRef 검증 강화 Stage 1

## 1. 기본 정보

| 항목 | 내용 |
|---|---|
| 이슈 번호 | #55 |
| 마일스톤 | m100 |
| 작업 브랜치 | local/task55 |
| 대상 모듈 | now-cm-parser |
| 단계 | Stage 1 - provenance 결함 현황 분석 및 재현 테스트 기반 구성 |
| 상태 | 완료 |

## 2. 작업 내용

- provenance 무음 보정 경로를 분석했다(소스 수정 없음).
  - `ParentChunkContentBuilder.renderFromSource()`의 offset clamp(`Math.min/Math.max`)와 `end <= start` 조기 `continue`.
  - `ParentChildDocumentChunker.createBlockMap()`의 `Map.put` 무음 overwrite.
  - `ParentChildStreamingChunker.accept()`의 `blockByOrder.put` 무음 overwrite와 parent flush 후 `pruneBlockCache()`가 향후 재구성에 필요한 block까지 정리할 수 있는 문제.
  - `ChunkAccumulator.createBlockRefs()`의 동일 `BlockKey(order, blockId)` 범위 병합이 정상 분할 조각을 합치지만, 결함 ref가 병합에 숨을 수 있는 여지.
  - 분석 결론을 단계 보고서에 기록했다.
- 재현 테스트 기반을 구성했다.
  - `ProvenanceValidationTest` 신규: 중복 blockOrder 무음 동작, 범위 밖 offset clamp 보정 동작을 명시하는 재현 테스트와 이후 fail-fast 기대값으로 전환할 구조.
  - `ChunkTestFixtures` 확장: `location`을 지정하는 `text`/`heading` 헬퍼 추가.

## 3. 관련 파일

| 파일 | 내용 |
|---|---|
| `now-cm/now-cm-parser/src/test/java/com/nowone/cm/parser/chunk/ProvenanceValidationTest.java` | 중복 order·parent 재구성 검증 재현 테스트 신규 |
| `now-cm/now-cm-parser/src/test/java/com/nowone/cm/parser/chunk/ChunkTestFixtures.java` | `location` 지정 `text`/`heading` 헬퍼 확장 |

## 4. 검증 결과

```bash
./gradlew :now-cm:now-cm-parser:compileTestJava
```

결과: **성공**(`BUILD SUCCESSFUL`)

## 5. 승인 기록

본 작업은 사용자 사전 일괄 승인(사용자 지시 "모두승인. 마지막까지 완료")에 따라 진행되었다. Stage 1의 현황 분석과 재현 테스트 기반 결과를 기록한다.

## 6. 다음 단계

Stage 2: 동일 문서/session 중복 blockOrder fail-fast 구현.

---

**작성일**: 2026-09-11

**작성자**: AI Agent

**상태**: 완료