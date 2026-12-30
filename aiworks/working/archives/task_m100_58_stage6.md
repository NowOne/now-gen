# 단계 완료 보고서 - Block 부모 계층 무결성 및 부모 기반 Chunk 생성 안정화 Stage 6

## 1. 기본 정보

| 항목 | 내용 |
|---|---|
| 이슈 / 마일스톤 표기 | #58 / m100 |
| 작업 브랜치 | local/task58 |
| 단계 | 6 — 전체 흐름 검증·매뉴얼·최종 결과 |
| 대상 모듈 | now-ncf-cmm, parser, parser-default, chunker, chunker-default, processing |
| 작성일 | 2026-09-30 |
| 단계 5 커밋 | da11c3c0d — 부모 기반 Chunk 분할과 이미지 처리 안정화 |
| 상태 | 통합 테스트·전체 검증·매뉴얼·최종 보고서·그래프 갱신 완료. 2026-09-30 단계 6 결과 및 커밋 승인. |

## 2. 승인 및 진행 범위

- 작업지시자 승인에 따라 단계 5를 `da11c3c0d`로 커밋하고 승인된 단계 6을 진행했다.
- HTML·DOCX·Markdown의 Parse → Block → Chunk 통합 테스트를 processing 모듈에 추가했다.
- 기존 processing 완료·오류·rechunk 테스트와 전체 대상 모듈을 검증했다.
- Parser/Chunker 매뉴얼, 단계 보고서, 최종 결과보고서와 오늘 할일을 갱신했다.
- JPA/DB/CLOB 저장 구조, Embedding/Vector/Retrieval/RAG는 변경하지 않았다.
- 단계 6 커밋, merge·push·squash·GitHub 이슈 수정·종료는 수행하지 않았다.

## 3. 통합 테스트

### 3.1 배치 위치

`now-ncf-processing`은 parser-default와 chunker-default를 기존 API 의존하므로 통합 테스트를 이 모듈에 배치했다. 테스트를 위해 역방향 모듈 의존성을 추가하지 않았다.

POI는 parser-default의 구현 의존성이라 processing 테스트에 전이 노출되지 않는다. 별도 테스트 의존성을 추가하지 않고 OOXML ZIP을 직접 생성하는 결정적 DOCX fixture를 사용했다.

### 3.2 검증 포맷과 경로

| 포맷 | Standard | Streaming |
|---|---|---|
| HTML | HtmlDocumentParser → DefaultDocumentChunker | HtmlStreamingDocumentParser → ProcessingCoordinator → DefaultStreamingChunker |
| Markdown | MarkdownDocumentParser → DefaultDocumentChunker | MarkdownStreamingDocumentParser → ProcessingCoordinator → DefaultStreamingChunker |
| DOCX | DocxDocumentParser → DefaultDocumentChunker | DocxStreamingDocumentParser → ProcessingCoordinator → DefaultStreamingChunker |

각 포맷에서 다음을 함께 확인했다.

- 직접 기대한 `parentBlockId` 배열
- 직접 기대한 Chunk content와 구조 경계
- Standard/Streaming 전체 Block record 동등성
- Standard/Streaming 전체 Chunk record 동등성
- BlockRef/BlockOrders provenance
- DocumentCompleted 단일 전달과 terminal 오류 없음

HTML fixture는 중첩 List, H1/H2, Table, Image를 포함한다. Markdown fixture는 중첩 List, H1/H2, Table을 포함한다. DOCX fixture는 TITLE, Heading, Paragraph, 2단계 List, Table을 포함한다.

결과: `ParseBlockChunkHierarchyIntegrationTest` **3개 모두 통과**.

## 4. 매뉴얼 반영

### Parser

- Physical Flat / Logical Tree와 완료 시 관계 검증
- 전방 부모 참조와 정상 완료 시점
- Root/PAGE_BREAK/SECTION_BREAK 정책
- 빈 Heading과 가짜 부모 금지
- List/Table 이미지 직접 포함 관계와 중첩 Table 한계
- `BlockStructureCopyable` 사용자 Block 계약
- CLOB JSON 재생성 및 부모 없는 구버전 JSON 계약
- Standard/Streaming finish·오류·취소 순서

### Chunker

- 표준 흐름에서 `splitOnParentChange=true` 상시 적용
- 부모 경계 네 규칙과 hard flush 시 overlap 초기화
- null storeRef 이미지의 placeholder/나머지 메타 보존
- `parentBlockIds`의 선택적 진단 성격
- Block `parentBlockId`와 Chunk `parentIndex` 구분
- 부모 있는 JSON rechunk와 부모 없는 구버전 JSON의 비추론 계약

## 5. 최종 검증 결과

### 5.1 Processing

```bash
./gradlew :now-ncf:now-ncf-processing:test --console=plain
```

결과: **13개 중 12개 통과, 1개 실패**.

- 신규 Parse → Block → Chunk 통합 3개: 모두 통과
- StreamingProcessingCoordinator 3개: 모두 통과
- StreamingRechunkCoordinator 3개: 모두 통과
- DefaultDocumentProcessingService 4개 중 3개 통과
- 실패: `processAsyncWithWhenComplete()`가 모듈 작업 디렉터리 기준 `docs/test.docx`를 찾지 못해 `NoSuchFileException`

마지막 실패는 부모 계층 또는 Chunk 결과 오류가 아닌 기존 상대경로 fixture의 환경 의존 실패다. 무관 테스트를 이번 이슈에서 수정하지 않았다.

### 5.2 Core 모듈

```bash
./gradlew :now-ncf:now-ncf-cmm:build \
  :now-ncf:now-ncf-parser:build \
  :now-ncf:now-ncf-chunker:build \
  --console=plain
```

결과: **BUILD SUCCESSFUL**.

- cmm: 11개 통과
- parser: 92개 통과
- chunker: 테스트 소스 없음, compile/jar/build 통과

### 5.3 Parser-default

```bash
./gradlew :now-ncf:now-ncf-parser-default:build --console=plain
```

결과: **108개 중 102개 통과, 기존 실패 6개**. 단계 3~4 보고서와 동일한 DOCX 3개·PDF 3개이며 새 관련 실패가 없다.

### 5.4 Chunker-default

```bash
./gradlew :now-ncf:now-ncf-chunker-default:build --console=plain
```

결과: **71개 중 70개 통과, 기존 실패 1개**. `ParentChildDocumentChunker`와 `ParentChildStreamingChunker`의 name 기대값 불일치이며 내용·refs·parentIndex 동등성 실패가 아니다.

### 5.5 실패 분류

| 영역 | 실패 | #58 관련성 | 조치 |
|---|---:|---|---|
| parser-default DOCX | 3 | 무관한 기존 본문/fixture/메타 기대값 | 유지·보고 |
| parser-default PDF | 3 | 무관한 기존 golden/정규화 기대값 | 유지·보고 |
| chunker-default name | 1 | 기존 SPI 이름 기대값, 본문 무관 | 유지·보고 |
| processing path | 1 | 기존 상대경로 fixture 환경 의존 | 유지·보고 |

실패 빌드를 성공으로 기록하지 않았으며 신규 관련 실패를 기존 실패로 숨기지 않았다.

## 6. 수락 기준 연결

수행계획서의 12개 수락 기준은 `aiworks/report/task_m100_58_report.md`에 단계별 테스트와 파일 근거로 연결했다.

핵심 결과:

- 빈 HTML Heading 고아 부모 제거
- 중복 ID/order, 없는 부모, 자기참조, 순환, 깊이 검증
- 전방 참조와 정상 완료 검증
- HTML/DOCX/Markdown List·Table 이미지 관계 안정화
- 사용자 Block 확장 계약과 JSON payload 보존
- 부모 경계 Chunk, overlap 차단, 이미지 NPE 해소
- Standard/Streaming Block·Chunk 의미 동등성

## 7. 남은 한계

- HTML/DOCX 중첩 Table의 완전한 Block 계층 표현은 지원 완료가 아니다.
- DOCX Streaming은 numbering.xml numFmt를 읽지 않아 목록 종류 완전 동등성을 보장하지 않는다.
- Legacy DOC 그림은 기존처럼 문서 끝에 일괄 추가된다.
- Streaming은 이미 방출한 prefix를 전체 문서 트랜잭션처럼 회수하지 않는다.
- 부모 없는 구버전 JSON은 rechunk만으로 부모가 생기지 않는다.
- DB 관계 및 Embedding/Vector/Retrieval/RAG는 제외 범위다.

## 8. Graphify 갱신

```bash
graphify update .
```

- 3,207 files
- 49,067 nodes
- 93,263 edges
- 4,348 communities
- 기존 extraction warning 225건 유지
- 5,000 node 시각화 한도를 초과하여 HTML 생성 생략

## 9. 승인 기록

- 2026-09-30 작업지시자가 단계 6 결과와 최종 결과보고서·매뉴얼·통합 테스트·오늘 할일 커밋을 승인했다.
- merge·push·squash·GitHub 이슈 수정·종료는 이번 승인 범위에 포함하지 않는다.
- merge·push·이슈 close에는 별도 승인이 필요하다.
