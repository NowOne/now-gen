# 최종 결과 보고서 - Provenance 및 BlockRef 검증 강화

## 1. 기본 정보

| 항목 | 내용 |
|---|---|
| 이슈 번호 | #55 |
| 이슈 제목 | Provenance 및 BlockRef 검증 강화 |
| 마일스톤 | m100 |
| 작업 브랜치 | local/task55 |
| 대상 도메인 | now-cm |
| 대상 모듈 | now-cm-parser |
| 참조 매뉴얼 | `docs/manual/parser-chunker-developer-manual.md` |
| 참조 이슈 | #54 — SHEET/IMAGE structured serialization, structured BlockRef(0/0) 정상 정책 |
| 상태 | 완료 |

## 2. 작업 요약

`ChunkDTO.BlockRef` provenance의 무음 보정 경로를 제거하고 fail-fast 검증을 도입했다. 동일 문서/session 중복 `blockOrder`는 즉시 예외로 거부하고, Parent source 재구성은 raw `BlockRef` pre-merge 검증과 병합 ref 재검증으로 blockId 일치·Text offset `0 <= start < end <= text.length()`를 검증하며 무음 clamp를 제거했다. Table/Sheet/Image의 정상 structured 0/0과 혼합 parent의 `CHILD_DEDUP` fallback은 #54 정책 그대로 유지했고, streaming source-map lifecycle을 보정해 정상 `Text → Heading → finish()` 흐름의 오탐을 방지했다. `blockRefs` ↔ `blockOrders`/`blockIds`/`startLocation`/`endLocation` 정합성을 네 경로 회귀 테스트로 고정했다.

## 3. 주요 변경 내용

### 3.1 중복 blockOrder fail-fast

- `ChunkAccumulator`: session 전역 `seenBlockOrders` 집합을 추가하고 `accept()` 진입 시(part 생성 전) `block.order()` 중복을 즉시 `IllegalStateException`으로 거부. 네 경로 공통.
- `ParentChildDocumentChunker.createBlockMap()`: `putIfAbsent`로 문서 레벨 중복 order를 `IllegalArgumentException`으로 거부(무음 overwrite 제거).
- `ParentChildStreamingChunker`: session 전역 `seenBlockOrders`를 `accept()` 초기에 검사. heading reset으로 childAccumulator가 교체되거나 parent flush 후 `blockByOrder`가 prune되어도 order 유일성 유지.

### 3.2 Parent source 재구성 검증 및 무음 clamp 제거

`now-cm/now-cm-parser/src/main/java/com/nowone/cm/parser/chunk/support/ParentChunkContentBuilder.java`

- `validateChildRefs()`: 병합 전에 각 child의 raw `BlockRef`를 개별 검증하여 동일 BlockKey의 결함 ref(예: `start==end`)가 min/max 병합에 숨지 않게 한다.
- `validateAndCanRebuild()`/`validateRef()`/`validateTextRef()`: 병합 ref를 방어적으로 재검증. blockOrder 조회 실패, TextBlock blockId 불일치(양쪽 null은 일치, 한쪽만 null은 결함), text null/blank, offset 경계 위반 시 `IllegalArgumentException` fail-fast.
- 구조형(Table/Sheet/Image) ref는 정상 structured 0/0으로 offset 검증 생략, 전체 TextBlock 검증 통과 시 `BLOCK` 재구성, 구조형·혼합은 `CHILD_DEDUP` fallback 유지.
- `renderFromSource()`: `Math.min/Math.max` clamp와 `end <= start` 조기 `continue` 제거, 검증된 offset을 그대로 `text.substring(start, end)`에 사용.

### 3.3 streaming source-map lifecycle 보정

`now-cm/now-cm-parser/src/main/java/com/nowone/cm/parser/chunk/impl/ParentChildStreamingChunker.java`

- `pruneBlockCache(List<ChunkDTO.Info> upcoming)`로 변경. 방출된 parent의 block만 정리하고, 현재 parent에 편입된 child와 아직 parent에 편입될 child(현재 배치)가 참조하는 order를 모두 보존한다.
- 정상 `Text → Heading → finish()`에서 heading reset과 parent flush가 겹쳐도 heading block이 missing으로 오탐되지 않는다.

### 3.4 테스트(신규 24개, 총 53개)

`now-cm/now-cm-parser/src/test/java/com/nowone/cm/parser/chunk/`

| 테스트 | 개수 | 검증 내용 |
|---|---|---|
| `ProvenanceValidationTest` | 19 | 중복 order fail-fast 7, parent 재구성 검증 12(조회 실패·blockId 불일치·offset 경계·무clamp·동일 BlockKey 결함 병합 미은폐·구조형/혼합 CHILD_DEDUP) |
| `ChunkConsistencyTest` | 5 | 네 경로 `blockRefs`↔파생 필드 정합성 4, `Text→Heading→finish` lifecycle 1 |
| `ChunkTestFixtures` | - | `location` 지정 `text`/`heading` 헬퍼 확장 |

### 3.5 매뉴얼 갱신

`docs/manual/parser-chunker-developer-manual.md`

- 10.4 BlockRef "BlockRef 검증 계약" 추가(중복 order 금지, raw pre-merge + 병합 재검증, blockId 일치, Text offset 경계, 무음 clamp 없음, 구조형 0/0, 정합성 불변식, streaming source-map prune 정책).
- 11장 Parent 본문 재구성, 19장 변경 확인 목록 갱신.

## 4. 산출물

| 구분 | 경로 |
|---|---|
| 수행 계획서 | `aiworks/plans/task_m100_55.md` (승인 완료) |
| 구현 계획서 | `aiworks/plans/task_m100_55_impl.md` (승인 완료) |
| 단계 보고서 | `aiworks/working/task_m100_55_stage1.md` ~ `stage5.md` |
| 최종 보고서 | `aiworks/report/task_m100_55_report.md` |
| 오늘 할일 | `aiworks/todos/todo_20260911.md` |
| 소스 | `ChunkAccumulator.java`, `ParentChunkContentBuilder.java`, `ParentChildDocumentChunker.java`, `ParentChildStreamingChunker.java` |
| 테스트 | `ProvenanceValidationTest.java`, `ChunkConsistencyTest.java`, `ChunkTestFixtures.java` |

## 5. 수락 기준 충족

| 수락 기준 | 결과 |
|---|---|
| 동일 문서 중복 `blockOrder` → 즉시 예외 | 충족(`createBlockMap` `putIfAbsent`) |
| 동일 session 중복 `blockOrder` 순차 입력 → `accept()` 즉시 예외 | 충족(`ChunkAccumulator`·`ParentChildStreamingChunker` session 전역 집합) |
| blockOrder 조회 블록 없음 → parent 재구성 fail-fast | 충족 |
| blockId 불일치 TextBlock ref → fail-fast(양쪽 null 일치, 한쪽만 null 결함) | 충족 |
| Text offset `0 <= start < end <= text.length()` 위반 → fail-fast | 충족 |
| 정상 TextBlock ref → clamp 없이 검증된 offset으로 재구성 | 충족 |
| Table/Sheet/Image ref(0/0) → 정상 structured 정책 유지 | 충족 |
| 혼합 parent → `CHILD_DEDUP` fallback 유지 | 충족 |
| Text-only 문서 → `parentContentSource=BLOCK` 유지(#54 회귀 없음) | 충족 |
| 모든 chunk `blockRefs`↔`blockOrders`/`blockIds`/`startLocation`/`endLocation` 정합 | 충족(`ChunkConsistencyTest` 네 경로) |
| streaming source-map lifecycle 오탐 없음 | 충족(`Text→Heading→finish` 시나리오) |

## 6. Oracle Gate 결과

| 차수 | 결과 | 내용 |
|---|---|---|
| 1차 | 보정 | 중복 blockOrder의 무음 overwrite·병합 경로(accumulator session·문서 block map·streaming `blockByOrder`) 식별 → session 전역 seen-order·`putIfAbsent` fail-fast 보정 |
| 2차 | 보정 | 동일 BlockKey 결함 ref가 min/max 병합에 숨는 문제와 streaming source-map prune 오탐(`Text→Heading→finish`) 식별 → raw BlockRef pre-merge 검증·upcoming 보존 prune 보정 |
| 3차 | **PASS** | 모든 보정 반영 후 `ProvenanceValidationTest`·`ChunkConsistencyTest`·기존 #54 29개로 재검증 완료 |

## 7. 검증 결과

```bash
./gradlew :now-cm:now-cm-parser:compileTestJava
./gradlew :now-cm:now-cm-parser:test
./gradlew :now-cm:now-cm-parser:build
```

결과: **모두 성공**(`BUILD SUCCESSFUL`)

- `compileTestJava` → 성공
- `test` → **53개 테스트 통과**(#54 29개 + #55 신규 24개, failures=0, errors=0)
- `build` → 성공

```bash
./gradlew :now-cm:now-cm-parser-default:build
```

결과: **실패(본 이슈와 무관, 검증 대상 제외)**

- #54에서 확인한 local/devel 선행 DOCX 테스트 3건 실패(`ParseDTO.Metadata` epoch-millis 전환 후 `Instant` 기대값 잔존 2건, 혼합 DOCX 두 번째 표 기대값 1건)로 계속 제외하며, 성공으로 기록하거나 수정하지 않았다.

## 8. 영향 범위

| 영역 | 영향 |
|---|---|
| now-cm-parser(chunk 코어) | `ChunkAccumulator`·`ParentChunkContentBuilder`·`ParentChildDocumentChunker`·`ParentChildStreamingChunker` 검증 보강. core 계약(`BlockDTO`·`ChunkDTO`·`DocumentBlock`) 및 청커 인터페이스 시그니처 변경 없음 |
| now-cm-parser 테스트 | `ProvenanceValidationTest`·`ChunkConsistencyTest` 신규, `ChunkTestFixtures` 확장(총 53개) |
| 매뉴얼 | `parser-chunker-developer-manual.md` 10.4·11장·19장 갱신 |
| now-cm-parser-default | 소스·테스트 변경 없음. 빌드 실패 3건은 무관한 선행 DOCX 테스트 기대값 문제 |

## 9. 남은 리스크 및 후속 후보

| 항목 | 내용 |
|---|---|
| parser-default DOCX 테스트 3건 | #55와 무관한 선행 실패(epoch-millis 기대값 2건, 혼합 DOCX 표 기대값 1건). 별도 이슈로 정정 필요 |
| 중복 order 오탐 가능성 | order는 문서 내 유일 인덱스 전제. 오탐 시 재현 테스트로 원인 분리 |
| 신규 검증 framework | 이번 이슈는 기존 클래스 내부 검증으로 한정. 범용 framework 도입은 범위 제외 |
| #56 Streaming | StreamingLevel·동기 처리 동등성은 별도 이슈(#56) |

## 10. 최종 결론

#55 작업 범위인 Provenance 및 BlockRef 검증 강화를 완료했다. 중복 blockOrder fail-fast, Parent source 재구성의 raw pre-merge·blockId·offset 검증 및 무음 clamp 제거, structured fallback 유지, streaming source-map lifecycle 보정을 반영하고 Oracle Gate 3차 PASS를 달성했다. core 테스트 53개와 parser `:now-cm:now-cm-parser:build`를 통과했다. `now-cm-parser-default` 빌드 실패 3건은 #55와 무관한 선행 DOCX 테스트 기대값 문제로 본 작업의 성공 결과에 포함하지 않았다.

---

**작성일**: 2026-09-11

**작성자**: AI Agent

**상태**: 완료