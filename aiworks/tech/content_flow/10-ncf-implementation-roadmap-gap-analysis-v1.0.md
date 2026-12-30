# Now Content Flow (NCF)

## Implementation Roadmap & Gap Analysis v1.0

**재작성 기준일:** 2026-09-16\
**상태:** Current Architecture Gap Analysis\
**기준:** 2026-09-16 NCF Core 구현 + 최신 Architecture Specifications\
**목적:** 현재 NCF 구현 상태를 다시 평가하고, 이미 해결된 Gap과 남은
제품화 Gap을 분리하여 다음 구현 순서를 확정한다.

------------------------------------------------------------------------

# 1. Executive Summary

기존 v1.0에서 가장 큰 P0 Gap 중 하나였던 **End-to-End Streaming
Processing**은 이번 구현으로 상당 부분 해소되었다.

기존 상태:

``` text
Streaming Parser
    ↓
ParseEvent
    ↓
[여기서 종료]

Streaming Chunker / Persistence orchestration 없음
```

현재 상태:

``` text
Streaming Parser
    ↓
StreamingProcessingCoordinator
    ↓
StreamingProcessingEvent
    ├─ DocumentStarted
    ├─ Block
    ├─ Chunks
    └─ DocumentCompleted
    ↓
StreamingProcessingSubscriber
    ↓
StreamingProcessingSink
    ↓
Application / FLM Persistence
```

또한 PDF Block Fidelity가 크게 개선되었다.

``` text
PDF
 ├─ Text / Paragraph
 ├─ Ruled Table
 ├─ Borderless Table
 └─ Image
      ├─ altText
      └─ caption
```

특히 기존 PDF에서 표가 모두 `PARAGRAPH`로 평탄화되거나 그림 caption이
독립 Paragraph로 남던 문제를 개선했다.

현재 NCF의 핵심 평가는 다음과 같다.

> **Parser/Chunker/Streaming Transformation Core는 MVP Core 기준으로
> 높은 완성도에 도달했다.**
>
> 이제 개발 중심을 Parser 종류 추가에서 **Block Fidelity 검증,
> Persistence Integrity, Incremental Processing, Enterprise Runtime,
> Connector, Permission-aware Retrieval**로 이동해야 한다.

------------------------------------------------------------------------

# 2. 상태 정의

  상태          의미
  ------------- -----------------------------------------------------
  IMPLEMENTED   핵심 기능이 실제 코드로 구현됨
  PARTIAL       핵심 일부는 구현되었으나 제품 수준 보강 필요
  REFACTOR      동작하지만 책임/계약/모듈 경계를 개선할 필요가 있음
  MISSING       현재 확인 가능한 구현에서 해당 기능이 없음
  VERIFY        구현은 있으나 실제 대용량/통합 환경 검증이 필요
  IMPROVED      기존 Gap이 최근 구현으로 의미 있게 개선됨

------------------------------------------------------------------------

# 3. 현재 핵심 아키텍처

``` text
External Enterprise Sources
 File / S3 / NAS / URL / DB / Mail / Drive / Wiki / API
                         │
                         ▼
                Connector / Application
                 discover / change / ACL
                         │
                         ▼
                  download / export
                         │
                         ▼
              now_flm_file_item / storage
                         │
                         ▼
                   ContentResource
                         │
                         ▼
┌──────────────────────────────────────────────────────────┐
│                    NCF Core                              │
│                                                          │
│ Security SPI → Parser → Layout → Canonical Block         │
│                                  │                       │
│                                  ▼                       │
│                               Chunker                    │
│                                  │                       │
│                   ┌──────────────┼──────────────┐        │
│                   ▼              ▼              ▼        │
│              Provenance       Rechunk       Streaming    │
│                                  │                       │
│                                  ▼                       │
│                              Processing                  │
└──────────────────────────────────┬───────────────────────┘
                                   │
                                   ▼
                         Application / FLM
                    Persistence / Job / Retry / Outbox
                                   │
                   ┌───────────────┼────────────────┐
                   ▼               ▼                ▼
                 IAM            Search           Vector
                   │               │                │
                   └──── Permission-aware Retrieval ┘
                                   │
                                   ▼
                          Optional RAG / LLM
```

핵심 Architecture Rule:

``` text
Parser
  does NOT know:
  Connector / Chunker / DB / IAM / Search / Vector / LLM

Chunker
  does NOT know:
  file format / Connector / DB / IAM / Search / Vector / LLM

Processing
  coordinates:
  Parser + Chunker + Streaming + Rechunk

Application / FLM
  coordinates:
  FileItem + OID + DB + Job + Retry + Outbox + active version

IAM
  calculates:
  RBAC / ABAC / period / group cascade / ALLOW / DENY

Retrieval
  coordinates:
  PermissionScope + Search + Vector + final permission recheck + Citation

RAG
  optional downstream
```

------------------------------------------------------------------------

# 4. 모듈 구조 재평가

현재 NCF 명칭 기준 주요 모듈:

``` text
now-ncf-cmm
now-ncf-parser
now-ncf-parser-default
now-ncf-chunker
now-ncf-chunker-default
now-ncf-chunker-langchain4j
now-ncf-processing
now-ncf-security
```

## 4.1 now-ncf-cmm

### 상태: IMPLEMENTED / IMPROVED

Canonical Model의 중심이다.

주요 모델:

``` text
BlockDTO
ChunkDTO
DocDTO
SheetDTO
StoreDTO
```

`BlockDTO.Type`은 문서의 주요 의미 구조를 표현할 수 있는 수준이다.

최근 중요한 변경:

``` java
ImageBlock(
    int order,
    String blockId,
    String name,
    StoreDTO.Ref storeRef,
    Integer width,
    Integer height,
    String altText,
    String caption,
    String resourceId,
    Location location
)
```

`caption`이 `altText`와 분리되었다.

의미:

``` text
caption
= 원본 문서에 실제 표시된 그림 설명

altText
= 이미지 의미를 설명하는 접근성/대체 텍스트
```

PDF 예:

``` text
caption
= [그림 2-1. 공개SW 마이그레이션 추진절차 요약]

altText
= 공개SW 마이그레이션 추진절차 요약
```

기존 9개 인자 `ImageBlock` 생성자는 호환성을 위해 유지한다.

### 남은 Gap

``` text
parentBlockId
공통 blockLevel
headingPath
bbox / visual coordinates
merged-cell model
source structural path
generic relation model
```

기존 Gap 중 `caption relation`은 **부분 해결**되었다.

------------------------------------------------------------------------

# 5. Block Fidelity

## 상태: IMPLEMENTED + IMPROVED + 지속 개선

NCF Parser 품질의 중심은 더 많은 Block Type을 추가하는 것이 아니다.

우선순위:

``` text
1. Block Type correctness
2. Reading Order
3. Table structure
4. Image separation/linkage
5. Heading hierarchy
6. Location
7. List structure
8. Header/Footer
9. Advanced metadata
```

현재 강점:

``` text
TextBlock
TableBlock
SheetBlock
ImageBlock
VideoBlock
AudioBlock
BreakBlock
Location
TextAttrs
TableRow
Image caption / altText separation
```

## 핵심 변화

기존:

``` text
PDF
 └─ text extraction 중심
      ├─ table → PARAGRAPH
      └─ figure caption → PARAGRAPH
```

현재:

``` text
PDF Page
 ├─ Paragraph
 ├─ TableBlock
 │    ├─ RULED
 │    └─ BORDERLESS
 └─ ImageBlock
      ├─ caption
      └─ altText
```

따라서 PDF는 단순 text extractor에서 **layout-aware structural parser**
방향으로 이동했다.

------------------------------------------------------------------------

# 6. PDF Table Fidelity

## 상태: IMPROVED / VERIFY

기존 실제 문서 테스트에서 표가 다수 존재하지만:

``` text
tableCount = 0
```

으로 나오는 문제가 확인되었다.

이를 해결하기 위해 PDF Table Detection이 추가되었다.

## 6.1 Ruled Table

``` text
PDFGraphicsStreamEngine
 ├─ horizontal lines
 └─ vertical lines
        ↓
grid region detection
        +
TextPosition
        ↓
row / column / cell assignment
        ↓
TableBlock
```

지원:

``` text
수평/수직 ruling line
grid 영역
row/column
cell text
header row
table caption/name
page location
```

## 6.2 Borderless Table

선이 없는 표도 TextPosition 정렬을 이용해 검출한다.

보수적 기본 조건:

``` text
2 columns 이상
3 rows 이상
동일/안정적인 column structure
반복되는 column X alignment
```

2행 표는 명시적 Table caption이 있는 경우에 한해 허용하는 방향이다.

목적은 다음 오탐을 방지하는 것이다.

``` text
일반 문단
좌우로 떨어진 텍스트
일반 문단
```

을 TABLE로 잘못 판단하지 않아야 한다.

## 남은 Gap

``` text
rowspan
colspan
multi-line cell merge
header inference 강화
numeric/right alignment
nested table
borderless confidence score
table bbox
```

### 우선순위

P0 Quality Verification.

새로운 Table 기능을 더 넣기 전에 Golden PDF Corpus로 Precision/Recall을
측정해야 한다.

------------------------------------------------------------------------

# 7. PDF Image / Figure Fidelity

## 상태: IMPROVED

기존:

``` text
PARAGRAPH
"[그림 2-1. 공개SW 마이그레이션 추진절차 요약]"

IMAGE
altText = null
```

현재:

``` text
IMAGE
caption =
"[그림 2-1. 공개SW 마이그레이션 추진절차 요약]"

altText =
"공개SW 마이그레이션 추진절차 요약"
```

Figure Caption Resolver가 다음을 사용한다.

``` text
TextPosition
Image Placement
Page
Vertical distance
Horizontal overlap
Caption pattern
```

인식 대상 예:

``` text
[그림 2-1. ...]
[도 3-1. ...]
Figure 2-1. ...
Fig. 2. ...
```

연결된 caption은 일반 Paragraph에서 제거하여 Renderer/Chunk 결과에서
중복되는 것을 방지한다.

### AltText 우선순위

향후 최종 정책은 다음이 적합하다.

``` text
1. PDF 실제 /Alt metadata
2. 명시적 Figure caption 기반 deterministic inference
3. OCR/VLM description (optional)
4. null
```

NCF의 LLM-independent Core 원칙과도 맞는다.

## 남은 Gap

``` text
PDF native /Alt extraction 검증
figure bbox
caption below image
multi-line caption
one caption → multiple image relation
image grouping
diagram/chart semantic type
```

------------------------------------------------------------------------

# 8. Parser 구현

## 상태: IMPLEMENTED

핵심 Parser family는 이미 충분하다.

``` text
DOC
DOCX
HTML
HWP
HWPX
JSON
JSONL
Markdown
PDF
PPT
PPTX
Tika
TXT
XLS
XLSX
```

대부분 다음 책임이 분리되어 있다.

``` text
*DocumentParser
*StreamingDocumentParser
*BlockParser
*InputValidator
*MetadataParser
*StatisticsParser
*ParseLimits
```

### 전략 변경

앞으로의 중심은:

``` text
Parser 종류 추가
        ↓ priority down

Block Fidelity
Streaming Stability
Chunk Traceability
        ↓ priority up
```

이다.

------------------------------------------------------------------------

# 9. Streaming Parser

## 상태: IMPLEMENTED

기존 구성:

``` text
StreamingDocumentParser
AbstractStreamingDocumentParser
StandardStreamingDocumentParser
StreamingDocumentParserResolver
BackpressurePublisher
ParseEvent
```

Parser 수준 streaming은 안정적인 기반을 갖고 있다.

------------------------------------------------------------------------

# 10. End-to-End Streaming Processing

## 상태: IMPLEMENTED Core / VERIFY Persistence

이 항목은 기존 v1.0에서 **P0 PARTIAL**이었지만 현재 가장 크게 개선된
영역이다.

추가된 핵심 계약:

``` text
StreamingProcessingCoordinator
StreamingProcessingEvent
StreamingProcessingSink
StreamingProcessingSubscriber
```

## 10.1 StreamingProcessingEvent

``` text
DocumentStarted
Block
Chunks
DocumentCompleted
```

`Chunks`는 하나의 `StreamingChunker.Session.accept()` 또는 `finish()`가
반환한 chunk list를 그대로 유지한다.

이 결정은 Parent/Child Chunk에서 매우 중요하다.

``` text
Block
 ↓
session.accept()
 ↓
[PARENT, CHILD, CHILD]
 ↓
StreamingProcessingEvent.Chunks
 ↓
Persistence
```

Parent/Child 관계를 event boundary에서 깨지 않는다.

## 10.2 Coordinator

동작:

``` text
one chunker Session per subscription

parser request(1)
       ↓
DocumentStarted
       ↓
Block
       ↓
session.accept(block)
       ↓
Chunks
       ↓
...
DocumentCompleted
       ↓
session.finish()
       ↓
final Chunks
       ↓
complete
```

지원:

``` text
finish exactly once
cancellation propagation
error propagation
backpressure
parser metadata
chunker metadata
```

## 10.3 StreamingProcessingSubscriber

DB/Application sink가 event 처리를 끝낸 뒤 다음 event를 요청한다.

``` text
request(1)
   ↓
sink.accept(event)
   ↓
DB persistence
   ↓
return
   ↓
request(1)
```

따라서 DB가 느려지면 upstream도 느려지는 backpressure boundary가
형성된다.

### 남은 VERIFY

``` text
100MB+ XLSX
500+ page PDF
large HWPX
large ZIP
slow DB
cancellation during persistence
failure/retry cleanup
peak memory
thread starvation
```

------------------------------------------------------------------------

# 11. Streaming Persistence Boundary

## 상태: IMPLEMENTED Integration Boundary / PARTIAL Product

NCF Processing Core는 DB/FLM을 모른다.

``` text
NCF Processing
      ↓
StreamingProcessingSink
      ↓
FLM Application
      ↓
Persistence
```

이 경계가 구현되었다.

예제 통합:

``` text
FlmStreamingProcessingSinkFactory
DefaultFlmStreamingProcessingSink
DefaultFlmDocumentParseService
```

역할:

``` text
DocumentStarted
 → FlmDocument PARSING

Block
 → BlockBatch buffer

Chunks
 → Chunk persistence

DocumentCompleted
 → flush blocks
 → COMPLETED

error
 → FAILED
```

## Block Batch

현재 integration 기본값:

``` text
maxCount = 100
maxBytes = 2MB
```

과거 문서의 200개 권장은 실제 구현값과 맞춰 갱신해야 한다.

여기서 `BlockBatch`는 **streaming write buffer**와 DB canonical model을
구분해야 한다.

현재 권장 persistence 기준:

``` text
now_flm_block
  = canonical Block row

BlockBatch
  = Application persistence buffer
  = 예: 100~200 blocks 또는 byte threshold 단위 bulk insert
```

`now_flm_block` 자체를 여러 Block을 담는 JSON batch row로 고정하면
`now_flm_chunk_block.block_oid` 기반 provenance와 개별 Block 조회/검증이
복잡해진다.

따라서 제품화 시 우선 검증할 방향은:

``` text
Streaming event
  ↓
bounded Block buffer
  ↓
bulk insert now_flm_block rows
  ↓
chunk-block mapping
```

이다.

별도 `block_batch` table은 실제 DB row-volume/throughput benchmark에서
필요성이 확인될 때 추가한다.

------------------------------------------------------------------------

# 12. Parent/Child Streaming Persistence

## 상태: IMPROVED

기존 위험:

``` java
saveChunks(chunks) {
    Map<Integer, String> chunkOidMap = new HashMap<>();
}
```

Streaming event마다 `saveChunks()`가 호출되면 Parent OID map이 초기화될
수 있었다.

현재 개선:

``` text
DefaultFlmStreamingProcessingSink
  chunkOidMap
      ↑
document stream lifetime
```

즉 Parent/Child가 서로 다른 `Chunks` event에 존재해도 document stream
동안 mapping을 유지한다.

동시에 Coordinator는 `accept()` 결과 list를 하나의 `Chunks` event로
유지하므로 관계 보존이 이중으로 강화된다.

------------------------------------------------------------------------

# 13. Chunker Core

## 상태: IMPLEMENTED

지원:

``` text
DefaultDocumentChunker
DefaultStreamingChunker
PassThroughDocumentChunker
ParentChildDocumentChunker
ParentChildStreamingChunker
ChunkAccumulator
ParentChunkContentBuilder
```

Options:

``` text
targetTokens
maxTokens
overlapTokens
```

Parent/Child:

``` text
PARENT
CHILD
parentIndex
```

Chunker Core는 현재 Parser Core와 함께 NCF에서 가장 강한 영역이다.

------------------------------------------------------------------------

# 14. Chunk Provenance

## 상태: IMPLEMENTED in-memory / PARTIAL persistence

현재 `ChunkDTO.Info`의 핵심 provenance summary:

``` text
index
content
tokenCount
blockOrders
blockIds
startLocation
endLocation
metadata
```

정확한 persistence provenance는 `now_flm_chunk_block`에서 유지한다.

``` text
chunkOid
blockOid
chunkBlockOrder
startOffset
endOffset
```

Offset contract는 Java String 기준 `[startOffset, endOffset)`로
유지한다.

중요:

``` text
ChunkDTO.Info.blockIds
= Parser source identity

FlmBlock.oid
= persistence identity
```

둘은 Application/FLM persistence mapping에서 연결하며 동일 ID라고
가정하지 않는다.

## Persistence 방향

`now_flm_chunk`의 summary range:

``` text
start_block_order
end_block_order
start_offset
end_offset
```

는 빠른 조회와 일반적인 연속 Chunk 표현에 사용한다.

정확한 Chunk↔Block provenance의 Source of Truth는:

``` text
now_flm_chunk_block
```

로 유지한다.

즉 `now_flm_chunk_block`은 비연속 Chunk에서만 사용하는 optional 구조가
아니라 citation/traceability를 위한 canonical relation으로 본다.

### 남은 Gap

실제 운영 FLM persistence에서 다음 integrity를 자동 검증해야 한다.

``` text
Chunk
 ↓
Block / BlockBatch
 ↓
Document
 ↓
FileItem
 ↓
File
```

------------------------------------------------------------------------

# 15. Standard / Streaming Equivalence

## 상태: IMPLEMENTED Foundation / 확대 필요

Chunker에는 이미 equivalence test 기반이 있다.

앞으로 Parser Golden Corpus 전체에 다음을 적용해야 한다.

``` text
Standard Parser
      vs
Streaming Parser
```

검증 대상:

``` text
type
order
text
table
image
caption
altText
location
chunk text
block refs
parent/child
```

100% binary equality가 아니라 **semantic equivalence**를 기준으로 한다.

------------------------------------------------------------------------

# 16. Security / Archive / Asset

## Security Validation

### 상태: IMPLEMENTED

``` text
Magic Byte
Macro Policy
Encrypted Document Policy
Zip Security Policy
VirusScanner abstraction
```

## ZIP

### 상태: IMPLEMENTED Core / PARTIAL Product

지원:

``` text
entry path
nested archive option
zip slip protection
expanded-size limit
compression-ratio limit
temporary file cleanup
```

남은 제품 Gap:

``` text
Archive Job
entry-level status
entry retry
maxNestedDepth
per-entry lifecycle
```

## Asset

### 상태: IMPLEMENTED Core

``` text
AssetAnalyzer
AssetFilter
AssetHandler
AssetStorage
AssetStrategyResolver
Image Asset Analyzer
Generic Binary Asset
```

PDF Image caption/altText 개선으로 Asset와 Block semantic linkage가
이전보다 좋아졌다.

------------------------------------------------------------------------

# 17. Renderer

## 상태: IMPLEMENTED

``` text
Markdown
HTML
JSON
Plain Text
```

Canonical Block → Renderer 구조는 유지한다.

추가 검증 대상:

``` text
ImageBlock.caption
ImageBlock.altText
TableBlock
Parent/Child structured content
```

Renderer가 caption을 중복 출력하지 않는지 Golden test가 필요하다.

------------------------------------------------------------------------

# 18. Processing Job

## 상태: SPECIFIED / Runtime MISSING --- P0

아직 제품화에서 가장 큰 Gap 중 하나다.

필요:

``` text
ProcessingJob
ProcessingJobItem
JobStatus
JobItemStatus
JobWorker
ItemWorker
lease
heartbeat
cancel
retry
```

Streaming Core가 구현되었으므로 이제 Job Runtime을 그 위에 얹을
시점이다.

------------------------------------------------------------------------

# 19. Retry / Recovery

## 상태: SPECIFIED / Runtime MISSING --- P0

필요:

``` text
retryable error classification
stage-aware retry
max attempts
backoff
lease recovery
partial persistence cleanup
idempotency
```

특히 Streaming Persistence가 생겼기 때문에 실패 시:

``` text
Document PARSING
Blocks partially persisted
Chunks partially persisted
```

상태에서 어떻게 재시작할지를 명확히 해야 한다.

------------------------------------------------------------------------

# 20. Incremental Processing

## 상태: PARTIAL Foundation / 주요 구현 MISSING

이미 있는 기반:

``` text
parserName / parserVersion / parserLevel
chunkerName / chunkerVersion
ChunkDTO.Info provenance summary
now_flm_chunk_block persistence design
chunkHash / parserHash schema design
DocumentProcessingService.rechunk(...)
DocumentProcessingService.rechunkStreaming(...)
```

필요한 핵심:

``` text
source_hash
parser_hash
block_hash
chunk_hash
chunker_options_hash
ProcessingFingerprint
BlockMatcher
IncrementalPlanner
ChunkImpactResolver
```

권장 fingerprint chain:

``` text
FileItem
 source_hash
     │
     ▼
Document
 parser_hash
     │
     ▼
Block / BlockBatch
 block_hash
     │
     ▼
Chunk
 chunk_hash
 chunker_options_hash
     │
     ▼
Embedding / Index
 model/index fingerprint
```

### P0 Incremental Foundation

``` text
1. source_hash
2. block_hash
3. chunker_options_hash
4. ProcessingFingerprint utility
5. same-result reuse
6. existing Block → rechunk/rechunkStreaming 연결
7. chunk hash → embedding reuse
8. Full vs Incremental equivalence test
```

------------------------------------------------------------------------

# 21. Connector SDK

## 상태: SPECIFIED / Runtime 구현 필요 --- P1

최신 Connector architecture의 핵심은 NCF Parser가 외부 Resource를 직접
읽지 않는 것이다.

``` text
External Source
  ↓
Connector
  ├─ authentication
  ├─ discovery
  ├─ change detection
  ├─ checkpoint
  ├─ source ACL/metadata
  └─ download/export
  ↓
persistent original
  ↓
now_flm_file_item
  ↓
ContentResource
  ↓
NCF Processing
```

필요한 Connector-side 핵심 계약:

``` text
ContentConnector
ConnectorCapabilities
ConnectorContext
SourceResource
ContentChange
ConnectorCheckpoint
DownloadTarget
DownloadResult
SourceMapping
ConnectorRegistry
```

`ContentResource`는 Connector metadata model이 아니라 NCF Core의
already-acquired binary input abstraction이다.

LangChain4j Data Loader 같은 외부 loader를 활용하더라도 Connector
Adapter에서 사용하고 Parser/Chunker Core로 가져오지 않는다.

순서는 Job Runtime과 local-original persistence 안정화 이후가 적절하다.

------------------------------------------------------------------------

# 22. Permission-aware Retrieval

## 상태: SPECIFIED Security SPI / Runtime Integration MISSING

NCF 원칙:

``` text
IAM = source of truth
Vector Store = permission engine 아님
```

흐름:

``` text
SecurityContext
 ↓
Application/IAM PermissionScope
 ↓
Search / Vector pre-filter
 ↓
candidate oversampling
 ↓
distinct fileOid
 ↓
Application/IAM batch final recheck
 ↓
Authorized Chunk
 ↓
Parent/Neighbor expansion
 ↓
provenance-backed Citation
```

필요:

``` text
SearchFilter AST
SearchPermissionFilterAdapter
PermissionAwareSearchService
candidate oversampling
progressive fetch
batch final recheck
citation authorization
authorized-only Rerank/Context/LLM
```

Parser module이 Permission을 알지 않도록 경계를 유지해야 한다.

------------------------------------------------------------------------

# 23. Search / Vector / Embedding

## 상태: SPECIFIED / Runtime MISSING / 후속

순서가 중요하다.

``` text
Persistence Integrity
      ↓
Job / Outbox
      ↓
Search Adapter
      ↓
Permission-aware Retrieval
      ↓
Incremental reuse optimization
      ↓
Vector / Embedding
      ↓
Optional RAG
```

Vector/RAG를 먼저 구현하면 NCF 핵심인 provenance/permission/lifecycle이
뒤늦게 억지로 붙게 된다.

------------------------------------------------------------------------

# 24. Observability

## 상태: FOUNDATION + SPECIFIED --- P1

현재 기반:

``` text
DocumentProcessingListener
StreamingStatisticsCollector
Logging listener
```

필요 metric:

``` text
input bytes
parse duration
first block latency
peak memory
block count
table count
image count
chunk count
batch duration
DB backpressure duration
retry count
queue depth
outbox lag
embedding reuse
```

Core Parser/Chunker가 Micrometer에 직접 종속되지 않도록
Processing/Application boundary에서 구현한다.

------------------------------------------------------------------------

# 25. Golden Corpus / Regression

## 상태: FOUNDATION / P0로 승격 권장

지금부터 Parser 개발의 가장 중요한 품질 인프라다.

초기 권장:

``` text
DOCX   30~50
PDF    30~50
XLSX   20~30
PPTX   15~20
HWPX   30~50
HTML   15~20
MD     10~15
TXT    10
JSON   10
```

총 약:

``` text
170~255 files
```

하지만 파일 수보다 edge-case coverage가 중요하다.

## PDF Golden Cases

이번 실제 PDF를 반드시 corpus에 포함할 가치가 있다.

검증:

``` text
ruled table
borderless table
figure caption
image altText
caption paragraph removal
reading order
page location
tableCount
imageCount
standard/streaming equivalence
```

## Quality Gate

Tier A:

``` text
text loss
block reorder
table corruption
wrong source mapping
provenance corruption
security bypass
```

하나라도 발생하면 release 차단.

Tier B:

``` text
heading misclassification
image miss
location degradation
list hierarchy regression
table miss / false positive
caption linkage regression
```

threshold 초과 시 차단.

------------------------------------------------------------------------

# 26. 현재 성숙도 재평가

정확한 제품 완성률을 퍼센트로 표현하는 것은 현재 source/test
evidence만으로는 과도하게 정밀하다. 현재는 **상태 기반 maturity**가 더
적절하다.

``` text
Parser Core                  IMPLEMENTED
Chunker Core                 IMPLEMENTED
Streaming Core               IMPLEMENTED / VERIFY at scale
Block Fidelity Core          IMPLEMENTED / continuous quality work
PDF Structural Fidelity      IMPROVED / VERIFY
Chunk Provenance Runtime      IMPLEMENTED
Provenance Persistence       SPECIFIED / integration VERIFY
Streaming Persistence        integration boundary exists / VERIFY
Rechunk                      IMPLEMENTED
Incremental Processing       foundation exists / planner runtime missing
Enterprise Job Runtime       SPECIFIED / runtime missing
Connector Platform           SPECIFIED / runtime implementation needed
Permission Retrieval         Security SPI + specification / integration missing
Search Integration           SPECIFIED / adapter runtime missing
Vector / Embedding           SPECIFIED / optional runtime missing
RAG                          OPTIONAL downstream
```

현재 가장 중요한 변화는 Streaming과 Rechunk가 더 이상 신규 architecture
Gap이 아니라는 점이다.

이제 큰 Gap은 Core transformation보다 다음 Application/Platform 계층에
집중된다.

``` text
Golden Quality Gate
Persistence Integrity
Durable Job / Retry
Incremental Planner
Connector Runtime
Permission-aware Retrieval
Search/Vector Projection Runtime
```

------------------------------------------------------------------------

# 27. Gap 변화 요약

## 기존 Gap → 현재

``` text
End-to-End Streaming Coordinator
PARTIAL → IMPLEMENTED Core

Streaming Parser → Chunker 연결
MISSING/PARTIAL → IMPLEMENTED

Streaming Sink Boundary
MISSING → IMPLEMENTED

DB backpressure propagation
PARTIAL → IMPLEMENTED design / VERIFY runtime

Parent/Child streaming OID mapping
RISK → IMPROVED

PDF ruled table
MISSING → IMPLEMENTED / VERIFY

PDF borderless table
MISSING → IMPLEMENTED / VERIFY

PDF figure caption relation
MISSING → IMPLEMENTED

ImageBlock caption field
MISSING → IMPLEMENTED

caption vs altText semantics
AMBIGUOUS → EXPLICIT
```

현재 큰 Gap:

``` text
Golden quality benchmark automation
Persistent provenance integrity verification
Processing Job runtime
Retry / Recovery / Idempotency
Incremental hash chain + planner
Outbox runtime
Operational metrics / reconciliation
Connector runtime
Search Adapter runtime
Permission-aware Retrieval integration
Vector / Embedding lifecycle
```

------------------------------------------------------------------------

# 28. Revised P0

현재 즉시 개발 우선순위다.

## P0-1. Golden Parser Benchmark

이제 Parser 기능 추가보다 먼저 해야 한다.

``` text
DOCX
PDF
XLSX
PPTX
HWPX
```

측정:

``` text
Block Type accuracy
Reading Order
Table precision/recall
Image recall
Caption linkage
Location
Standard/Streaming equivalence
```

특히 PDF Table Detection은 heuristic이므로 반드시 regression corpus가
필요하다.

## P0-2. Persistence Integrity

``` text
Document
 ↓
BlockBatch
 ↓
Chunk
 ↓
Provenance
```

transaction/error/retry 상황까지 검증한다.

## P0-3. Processing Job Runtime

Processing Job 명세는 완료되었으므로 이제 구현 단계다.

``` text
Job
JobItem
Worker
lease
heartbeat
cancel
status
```

## P0-4. Retry / Idempotency / Cleanup

Streaming partial persistence를 안전하게 재처리할 수 있어야 한다.

## P0-5. Fingerprint Foundation

Incremental Processing 명세에서 정의한 Application/FLM orchestration을
구현한다.

``` text
source_hash
parser_hash
block_hash
chunk_hash
chunker_options_hash
```

## P0-6. Large Document Stress Test

``` text
100MB+ XLSX
500+ page PDF
large HWPX
large ZIP
slow persistence sink
```

검증:

``` text
no OOM
no event loss
no reorder
no provenance loss
bounded memory
cancellation
```

------------------------------------------------------------------------

# 29. Revised P1

``` text
1. Incremental Planner
2. Block sequence diff
3. Changed region resolver
4. Affected chunk resolver
5. Local re-chunk executor
6. Outbox
7. Observability/Metrics
8. Connector runtime / provider adapters
9. Archive Job/Entry lifecycle
10. Search Adapter runtime
11. Permission-aware Retrieval integration
12. PDF fidelity advanced features
```

PDF advanced:

``` text
merged cells
multi-line cells
bbox
native /Alt
multi-line figure caption
caption below image
confidence scoring
```

------------------------------------------------------------------------

# 30. Revised P2

``` text
Processing Profiles
Blue/Green Parser Processing
Connector ChangeSet
Version comparison API/UI
Embedding lifecycle
Vector adapters
semantic chunking
optional OCR/VLM enrichment
RAG
```

LLM 기능은 Core 완성보다 앞서지 않는다.

------------------------------------------------------------------------

# 31. 구현 Dependency Order

추천 순서는 다음과 같다.

``` text
[현재 Core 기반]
Parser / Layout / Block
Streaming Parser
Chunker / Parent-Child
Streaming Coordinator
Rechunk / Streaming Rechunk
Security SPI
        │
        ▼
[1] Golden Corpus + Quality Gate
        │
        ▼
[2] Persistence Integrity
        │
        ▼
[3] Durable Processing Job
    Retry / Cancel / Idempotency
        │
        ├─────────────────────┐
        ▼                     ▼
[4] Hash / Fingerprint    [5] Outbox / Metrics
        │                     │
        ▼                     │
[6] Incremental Planner       │
        │                     │
        └──────────┬──────────┘
                   ▼
          [7] Connector Runtime
                   │
                   ▼
          [8] Search Projection
                   │
                   ▼
          [9] Permission-aware Retrieval
                   │
                   ▼
         [10] Vector / Embedding Lifecycle
                   │
                   ▼
         [11] Optional RAG / AI
```

Connector는 외부 다운로드를 담당하지만 NCF Core dependency가 아니므로,
Job/FileItem persistence가 안정화된 뒤 provider별 adapter를 병렬 개발할
수 있다.

Search/Vector는 Parser/Chunker 완료 여부보다 **Persistence + Outbox +
Permission boundary**가 안정적인지가 더 중요한 선행조건이다.

------------------------------------------------------------------------

# 32. 앞으로 Parser 개발 시 판단 기준

Parser 변경은 다음 순서로 판단한다.

``` text
Does it preserve more true structure?
        ↓
Does it introduce false structure?
        ↓
Does it preserve reading order?
        ↓
Does it preserve provenance?
        ↓
Does Standard == Streaming semantically?
        ↓
Does it keep bounded memory?
        ↓
Is it deterministic?
```

이번 PDF Table/Figure 개선도 이 기준으로 평가해야 한다.

특히:

``` text
표를 더 많이 찾았다
```

만으로 성공이 아니다.

``` text
실제 표를 TABLE로 찾고
일반 문장을 TABLE로 오인하지 않고
원래 순서와 page를 보존하며
Standard/Streaming 결과가 같아야 한다.
```

------------------------------------------------------------------------

# 33. 제품 차별화 관점

NCF가 경쟁해야 하는 영역은 Parser format 개수가 아니다.

``` text
Many Formats
```

보다:

``` text
Important Enterprise Formats
        ↓
Deep Structural Fidelity
        ↓
Streaming at Scale
        ↓
Traceable Blocks
        ↓
Reliable Chunks
        ↓
Permission-safe Retrieval
        ↓
Incremental Reprocessing
```

이 더 중요하다.

현재 PDF 개선은 이 전략과 정확히 일치한다.

기존:

``` text
PDF → text
```

에서:

``` text
PDF
 → reading structure
 → table structure
 → image
 → caption
 → provenance
```

로 이동했기 때문이다.

------------------------------------------------------------------------

# 34. 최종 핵심 우선순위

기존 v1.0의 우선순위를 현재 구현 기준으로 다시 정렬하면:

``` text
1. Golden Parser/Block Fidelity Benchmark
2. Persistence Integrity 완성
3. Processing Job + Retry + Cancel + Idempotency
4. Large-document Streaming Stress Verification
5. Hash/Fingerprint Foundation
6. Incremental Planner/Executor
7. Outbox + Observability
8. Connector Runtime
9. Search Projection/Adapter Runtime
10. Permission-aware Retrieval Integration
11. Vector/Embedding Lifecycle
12. RAG / Optional AI
```

`StreamingProcessingCoordinator`는 더 이상 신규 P0 구현 항목이 아니다.

현재는:

``` text
IMPLEMENTED Core
+ production stress verification 필요
```

로 이동한다.

------------------------------------------------------------------------

# 35. 최종 Gap Map

``` text
                         CURRENT NCF

Parser / Layout ──────────────────── IMPLEMENTED
  │
Canonical Block ──────────────────── IMPLEMENTED
  │
PDF Table/Image Fidelity ─────────── IMPROVED / VERIFY
  │
Streaming Parser ─────────────────── IMPLEMENTED
  │
Chunker / Parent-Child ───────────── IMPLEMENTED
  │
Chunk Provenance Runtime ─────────── IMPLEMENTED
  │
Streaming Coordinator ────────────── IMPLEMENTED
  │
Rechunk / Streaming Rechunk ──────── IMPLEMENTED
  │
Security / Permission SPI ────────── IMPLEMENTED CONTRACT
  │
  ▼
Persistence Integrity ────────────── SPECIFIED / VERIFY
  │
Job / Retry / Recovery ───────────── SPECIFIED / RUNTIME MISSING
  │
Hash / Fingerprint ───────────────── PARTIAL FOUNDATION
  │
Incremental ──────────────────────── SPECIFIED / PLANNER MISSING
  │
Connector ────────────────────────── SPECIFIED / RUNTIME MISSING
  │
Search Projection ────────────────── SPECIFIED / RUNTIME MISSING
  │
Permission Retrieval ─────────────── SPECIFIED / INTEGRATION MISSING
  │
Vector / Embedding ───────────────── SPECIFIED / OPTIONAL RUNTIME
  │
RAG ──────────────────────────────── OPTIONAL / DOWNSTREAM
```

------------------------------------------------------------------------

# 36. 다음 구현 Target

다음 개발 묶음은 여전히 세 가지가 가장 효과적이다.

``` text
Golden Corpus / Quality Gate
          +
Persistence Integrity
          +
Durable Processing Job Runtime
```

단, 최신 명세가 완료되었기 때문에 각 묶음의 목적이 더 명확해졌다.

``` text
Golden Corpus
= Parser/Block/Streaming semantic correctness를 자동 보증

Persistence Integrity
= Chunk → Block → Document → FileItem provenance를 DB에서 보증

Processing Job
= process/processStreaming/rechunk/rechunkStreaming을
  durable retryable enterprise execution으로 승격
```

이 세 가지 다음에
`Hash/Fingerprint → Incremental Planner → Outbox → Connector/Search Runtime`을
연결하는 것이 가장 자연스럽다.

------------------------------------------------------------------------

# 37. 최종 결론

현재 NCF는 초기 v1.0 분석 시점보다 중요한 단계가 하나 더 진행되었다.

이전:

``` text
Strong Parser/Chunker Library
        +
Partial Streaming
```

현재:

``` text
Strong Parser/Chunker Core
        +
End-to-End Streaming Core
        +
Improved PDF Structural Fidelity
        +
Persistence Boundary
```

따라서 앞으로 개발 중심은 명확하다.

``` text
Parser 종류 추가
        ↓
우선순위 낮춤

Block Fidelity Regression
Streaming Production Verification
Persistent Provenance
Job Runtime
Incremental Processing
Permission-safe Retrieval
        ↓
우선순위 높임
```

NCF의 다음 경쟁력은 **더 많은 문서를 읽는 것**이 아니라:

> **기업 문서의 의미 구조를 정확하게 보존하고, 대용량에서도 안정적으로
> 처리하며, 검색된 Chunk에서 원본 Block·문서·버전·권한까지 신뢰성 있게
> 역추적할 수 있는 것**

에 있다.

이 방향을 유지하면 NCF의 제품 중심축은 다음과 같이 정리된다.

``` text
Block Fidelity
      +
Streaming Stability
      +
Provenance Integrity
      +
Durable Processing Runtime
      +
Incremental Processing
      +
Permission-aware Retrieval
```

이 여섯 축이 NCF Enterprise Content Processing Platform의 핵심이다.

------------------------------------------------------------------------

# Appendix A. 2026-09-16 Architecture Decision Summary

현재 명세 세트에서 일관되게 적용해야 하는 결정:

``` text
1. External Source download는 Connector/Application 책임이다.
2. now_flm_file_item이 local-original version 기준점이다.
3. NCF Processing은 ContentResource에서 시작한다.
4. ContentResource에 arbitrary source metadata()를 넣지 않는다.
5. Parser → Layout → Block은 Search/IAM/Connector를 모른다.
6. Chunker는 file format/Search/IAM을 모른다.
7. ChunkDTO.Info가 현재 runtime Chunk output이다.
8. now_flm_chunk_block이 persisted Chunk↔Block provenance의 Source of Truth다.
9. Processing은 process/processStreaming + rechunk/rechunkStreaming을 제공한다.
10. processAsync는 durable Job이 아니다.
11. Durable Job/Retry/Outbox/Audit는 Application/FLM 책임이다.
12. IAM은 permission Source of Truth다.
13. fileOid가 현재 permission anchor다.
14. Vector/Search는 IAM engine이 아니라 projection/retrieval engine이다.
15. final IAM recheck 후에만 Rerank/Expansion/Citation/LLM으로 전달한다.
16. Search/Vector는 Application/FLM DB에서 재구축 가능한 projection이다.
17. Search mapping change는 Reindex만 수행한다.
18. Embedding model change는 Reembed만 수행한다.
19. Chunker change는 stored Blocks에서 Rechunk한다.
20. Parser change만 Reparse를 요구한다.
21. Permission change는 Parser/Chunk/Embedding rebuild를 요구하지 않는다.
22. LangChain4j Data Loader는 필요 시 Connector-side adapter다.
23. Search/Vector/Embedding/RAG provider는 NCF Core optional extension이다.
```

------------------------------------------------------------------------

# Appendix B. Roadmap Completion Gates

## Gate 1 --- Transformation Quality

``` text
Golden Corpus
Block fidelity metrics
Standard/Streaming equivalence
Large-document stress
```

## Gate 2 --- Persistence Reliability

``` text
Document/Block/Chunk transaction integrity
now_flm_chunk_block provenance integrity
partial failure cleanup
idempotent persistence
```

## Gate 3 --- Enterprise Runtime

``` text
Job/JobItem
lease/heartbeat
retry/backoff
cancel
outbox
metrics/audit
```

## Gate 4 --- Incremental Runtime

``` text
source_hash
parser_hash
block_hash
chunk_hash
chunker_options_hash
BlockMatcher
ChangedRegion
ChunkImpactResolver
rechunk integration
```

## Gate 5 --- Source Platform

``` text
Connector discovery/change
download/export
FileItem local original
checkpoint
source ACL projection
```

## Gate 6 --- Retrieval Platform

``` text
Search projection
PermissionScope pre-filter
final IAM recheck
authorized citation
Vector/Embedding lifecycle
optional RAG
```
