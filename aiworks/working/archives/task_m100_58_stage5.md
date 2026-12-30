# 단계 완료 보고서 - Block 부모 계층 무결성 및 부모 기반 Chunk 생성 안정화 Stage 5

## 1. 기본 정보

| 항목 | 내용 |
|---|---|
| 이슈 / 마일스톤 표기 | #58 / m100 |
| 작업 브랜치 | local/task58 |
| 단계 | 5 — 부모 기반 Chunk 분할·이미지 NPE 보완 |
| 대상 모듈 | now-ncf-chunker, now-ncf-chunker-default |
| 작성일 | 2026-09-30 |
| 단계 4 커밋 | 47325b718 — DOCX와 Markdown 부모 계층 안정화 |
| 상태 | 구현·검증·결과 승인 완료. 2026-09-30 단계 5 커밋·단계 6 진행 승인. |

## 2. 승인 및 진행 범위

- 작업지시자 승인에 따라 단계 4 소스·테스트·보고서와 관련 문서를 `47325b718`로 커밋했다.
- 커밋 후 작업 트리가 깨끗한 것을 확인하고 승인된 단계 5를 진행했다.
- Chunk 이미지 placeholder, 부모 변경 경계, Token target/max/overlap, 긴 Block, 구조형 Block provenance 및 Parent/Child 동등성을 검증했다.
- `splitOnParentChange`는 항상 사용하는 승인 정책을 유지했으며 옵션 기본값을 변경하지 않았다.
- Chunk에 `parentBlockIds` 필드를 새로 추가하거나 저장 전제로 사용하지 않았다.
- Parser·Embedding·Vector·Retrieval·RAG·DB/JPA는 변경하지 않았다.
- 단계 결과 보고 시 단계 5는 미커밋 상태였으며, 이후 작업지시자가 단계 5 커밋을 승인했다. merge·push·GitHub 이슈 수정·종료는 수행하지 않았다.

## 3. 구현 내용

### 3.1 `storeRef == null` 이미지 보존

`ChunkAccumulator.createImageParts()`가 `image.storeRef().contentType()`을 직접 호출하던 경로를 null-safe하게 변경했다.

- `storeRef`가 없으면 `contentType` 메타만 생략한다.
- `[IMAGE]` marker는 항상 보존한다.
- name, altText, resourceId, page/slide/sheet/section/row/column 위치는 각각 존재할 때 유지한다.
- Binary data를 Chunk 본문에 포함하지 않는 기존 정책을 유지한다.
- 구조형 IMAGE의 BlockRef offset은 계속 0/0이다.

테스트 fixture는 contentType/data를 받으면서도 항상 null storeRef를 만들던 오류를 고쳤다. 실제 저장 참조가 필요한 fixture에는 `StoreDTO.Ref`를 만들고, bare/미저장 이미지 fixture는 계속 null storeRef를 사용한다. 이로써 저장된 이미지의 contentType 보존과 미저장 이미지의 생략 정책을 각각 검증한다.

### 3.2 부모 변경 네 규칙 고정

기존 `ChunkAccumulator.shouldFlushByParentChange()` 알고리즘은 변경하지 않고 다음 네 규칙을 테스트로 고정했다.

1. `splitOnParentChange=false`이거나 현재 Chunk가 비어 있으면 부모 경계로 분할하지 않는다.
2. 새 Heading은 새 구조 경계이므로 현재 Chunk를 먼저 완료한다.
3. 현재 대표 부모와 다음 Block 부모가 같으면 같은 Chunk에 유지한다.
4. 다음 부모가 현재 Chunk 안의 Block ID이면 하위 구조 진입으로 보고 유지하고, 그 외 부모 변경은 분할한다.

동일 Heading 아래 본문·목록·하위 목록은 함께 유지하고, 형제 Heading 및 현재 Chunk와 무관한 부모 전환은 분리됨을 직접 기대값으로 검증했다.

### 3.3 부모 경계와 overlap

Token 단위를 문자 수로 고정한 결정적 테스트를 추가했다.

- 같은 부모 안에서 target/max 경계로 Chunk가 나뉘면 허용된 이전 Part overlap을 유지한다.
- 부모가 변경되면 이전 부모의 overlap을 다음 Chunk로 넘기지 않는다.
- 부모 경계 전후의 BlockOrders/BlockRefs가 서로 섞이지 않는다.
- maxTokens hard limit과 targetTokens 완료 조건을 함께 검증한다.

### 3.4 긴 Block·빈 Block·최종 잔여 Chunk

source offset을 반환하는 문자 기반 TextSplitter로 다음 조합을 검증했다.

- 긴 단일 TextBlock을 maxTokens에 따라 여러 Part로 분할한다.
- 같은 Block 내부 overlap은 의도된 중복으로 보존한다.
- 부모가 다른 빈 TextBlock은 기존 Chunk를 경계에서 완료하지만 자체 Chunk/BlockRef는 만들지 않는다.
- 이후 실제 본문과 `finish()`의 최종 잔여 Chunk를 누락하지 않는다.
- 긴 Block의 ref는 0..6, 4..10처럼 실제 원문 offset을 유지하고 구조형 ref는 0/0을 유지한다.

### 3.5 구조형 Block 및 동기/Streaming 동등성

부모 관계가 있는 Heading/List/Table/Image/Paragraph 문서를 네 경로로 검증했다.

- DefaultDocumentChunker
- DefaultStreamingChunker
- ParentChildDocumentChunker
- ParentChildStreamingChunker

동기/Streaming별 전체 `ChunkDTO.Info` record를 비교하고 다음 의미 필드를 검증했다.

- content, tokenCount, index, type, parentIndex
- blockOrders, blockIds, BlockRef와 source offset
- startLocation/endLocation
- role 및 parentContentSource 메타데이터

Table header와 row, null-storeRef 이미지 placeholder, List 본문, 두 번째 Heading 본문을 모두 보존한다. 모든 CHILD의 parentIndex가 실제 PARENT index를 가리키고 PARENT가 CHILD보다 먼저 방출됨을 확인했다.

`parentBlockIds`는 기존 선택적 진단 메타데이터로 남아 있지만 내용·참조·Parent/Child 관계 검증은 해당 키의 존재에 의존하지 않는다.

### 3.6 기존 의도된 중복 보존

전체 Chunk suite에서 다음 기존 검증이 통과했다.

- Table header 반복
- Text token overlap
- 여러 구조형 Part의 marker/content
- 반복되는 동일 `[IMAGE]` 본문
- Parent 원문 재구성 또는 구조형 fallback의 CHILD_DEDUP

정상 반복을 일반 문자열 중복으로 오인해 제거하는 변경은 하지 않았다.

## 4. 관련 파일

| 파일 | 변경 |
|---|---|
| `now-ncf-chunker/.../ChunkAccumulator.java` | null storeRef 이미지의 contentType 조건부 직렬화 |
| `now-ncf-chunker-default/.../ChunkTestFixtures.java` | contentType/data fixture의 실제 StoreDTO.Ref 생성 |
| `now-ncf-chunker-default/.../ChunkAccumulatorTest.java` | null storeRef 이미지 메타·placeholder·0/0 ref 검증 |
| `now-ncf-chunker-default/.../ParentBlockHierarchyChunkingTest.java` | 부모 경계 네 규칙·overlap·긴/빈/잔여 조합 확장 |
| `now-ncf-chunker-default/.../ChunkConsistencyTest.java` | 구조형 부모 문서의 네 Chunk 경로 동등성·parentIndex 검증 |

## 5. 검증 결과

### 5.1 핵심 단계 테스트

다음 세 테스트 클래스의 **28개 테스트가 모두 통과**했다.

| 테스트 | 실행 | 실패 |
|---|---:|---:|
| ChunkAccumulatorTest | 16 | 0 |
| ParentBlockHierarchyChunkingTest | 6 | 0 |
| ChunkConsistencyTest | 6 | 0 |
| 합계 | 28 | 0 |

추가로 기존 `ParentChildStructuredContentPreservationTest` 4개도 모두 통과해 대형 SHEET/IMAGE 분할, 반복 이미지, Parent 본문 재구성을 유지했다.

### 5.2 전체 Chunk 모듈 검증

```bash
./gradlew :now-ncf:now-ncf-chunker:test \
  :now-ncf:now-ncf-chunker-default:test \
  --console=plain
```

결과: **전체 71개 중 70개 통과, 기존 실패 1개, 오류·skip 없음.** `now-ncf-chunker`에는 테스트 소스가 없어 `NO-SOURCE`이며 main compile/jar는 통과했다.

선행 기준선은 64개 중 20개 실패였고, 그중 19개가 `image.storeRef().contentType()` NPE였다. 이번 단계에서 이미지 NPE 19건은 모두 해소됐다. 신규 테스트 7개가 추가돼 총 71개가 됐다.

남은 실패:

- `ParentChildSyncStreamingEquivalenceTest.chunkerNameAndVersionMatchSynchronous()`
  - synchronous 이름: `ParentChildDocumentChunker`
  - streaming 이름: `ParentChildStreamingChunker`
  - 테스트는 두 이름이 같고 최종적으로 `PARENT_CHILD`이기를 기대한다.

이 실패는 수행계획 기준선과 구현계획서 단계 5에 이미 기록된 기존 SPI/name 불일치다. Chunk 본문·refs·parentIndex 동등성 실패가 아니며, 이름 변경은 별도 호환성 판단 없이 수행하지 않았다.

### 5.3 정적 확인 및 그래프

- `git diff --check`: 통과.
- `graphify update .`: 완료. 3,203개 파일을 처리하여 48,966개 노드·93,113개 관계·4,347개 커뮤니티의 `graph.json`과 `GRAPH_REPORT.md`를 갱신했다.
- 기존 필수 label 누락 등 225건 추출 경고가 남아 있다. 전체 노드 수가 HTML 시각화 한도 5,000개를 초과하여 `graph.html` 생성은 생략됐다.
- 결과 보고 시 단계 5 커밋·merge·push·이슈 종료는 수행하지 않았다. 이후 단계 5 커밋과 단계 6 진행만 승인받았다.

## 6. 확인된 한계

1. ParentChild chunker name/version 테스트의 기존 실패 1건은 남아 있다.
2. `parentBlockIds` 메타데이터는 진단 편의를 위한 선택값이며 Chunk 영속 계약으로 승격하지 않았다.
3. Streaming Chunk는 이미 방출된 Chunk를 문서 전체 트랜잭션처럼 회수하지 않는다.
4. 부모가 없는 구버전 Block JSON을 rechunk해도 부모 계층을 새로 추론하지 않는다.
5. Embedding/Vector/Retrieval/RAG는 존재하지 않거나 이슈 범위 밖이므로 검증하지 않았다.
6. 전체 Parse → Block → Chunk 조합 및 매뉴얼 갱신은 단계 6 대상이다.

## 7. 다음 단계 및 승인 요청

- 2026-09-30 작업지시자가 단계 5 결과와 소스·테스트·보고서 및 관련 작업 문서 커밋을 승인했다.
- 단계 5를 커밋한 뒤 승인된 단계 6: **전체 흐름 검증·매뉴얼·최종 결과**를 진행한다.
- 단계 6 커밋·merge·push·이슈 종료에는 별도 승인이 필요하다.
