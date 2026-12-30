# NCF 앞으로 해야 할 일 --- 중요도 중심 개발 Roadmap

> 기준일: 2026-09-16\
> 기준 구조: 현재 NCF Parser / Block / Chunker / Streaming / Processing
> 아키텍처\
> 목적: 이미 구현된 기능을 다시 나열하기보다 **앞으로 무엇을 먼저
> 완성해야 하는지**를 중요도 순으로 정리한다.

------------------------------------------------------------------------

# 1. 결론

현재 NCF는 Parser 종류를 더 늘리는 단계보다 **이미 만들어진 Core를 운영
가능한 플랫폼으로 완성하는 단계**가 더 중요하다.

앞으로의 우선순위는 다음 순서가 적절하다.

  -----------------------------------------------------------------------------
  우선순위       해야 할 일               중요도       핵심 이유
  -------------- ------------------ ------------------ ------------------------
  P0-1           Golden Corpus /          최우선       Parser 결과가 맞는지
                 Block Quality Gate                    자동으로 증명해야 함

  P0-2           Persistence              최우선       Chunk → Block → Document
                 Integrity                             역추적이 DB에서도
                                                       정확해야 함

  P0-3           Durable Processing       최우선       재시도/취소/장애복구가
                 Job                                   없는 Processing은 운영
                                                       플랫폼이 아님

  P0-4           Streaming Stress       매우 높음      대용량 문서 처리의 실제
                 Verification                          안정성을 검증해야 함

  P0-5           Hash / Fingerprint     매우 높음      Incremental Processing의
                 Foundation                            전제 조건

  P1-1           Incremental               높음        전체 재처리 비용을
                 Processing                            줄이는 핵심 경쟁력

  P1-2           Outbox /                  높음        DB와 Search/Vector
                 Observability                         정합성 및 운영 추적

  P1-3           Connector Runtime         높음        외부 Enterprise Source를
                                                       실제 NCF 입력으로 연결

  P1-4           Permission-aware          높음        Enterprise 검색에서 필수
                 Retrieval                             

  P1-5           Search / Vector           높음        Chunk를 실제 검색/RAG에
                 Projection                            연결

  P2             Vector/Embedding         후순위       Core와 데이터 신뢰성이
                 최적화, RAG                           먼저 완성되어야 함
  -----------------------------------------------------------------------------

핵심 순서는 다음과 같다.

``` text
Quality
  ↓
Persistence
  ↓
Durable Runtime
  ↓
Fingerprint
  ↓
Incremental
  ↓
Connector / Search / Permission
  ↓
Vector / RAG
```

------------------------------------------------------------------------

# 2. P0-1 --- Golden Corpus / Block Quality Gate

## 왜 가장 먼저 해야 하는가

현재 Parser는 DOCX, PDF, XLSX, PPTX, HWPX, HTML, JSON/JSONL 등 다양한
포맷을 처리한다.

하지만 Parser가 많아지는 것보다 더 중요한 것은 다음 질문에 자동으로 답할
수 있는 것이다.

``` text
Heading이 정말 Heading으로 나왔는가?
Table의 행/열 구조가 유지되는가?
Image가 Paragraph로 잘못 변환되지 않는가?
Block order가 안정적인가?
Location이 정확한가?
Standard와 Streaming 결과가 의미적으로 같은가?
```

이 검증 기반이 없으면 Parser 수정이 다른 포맷이나 Streaming 결과를
깨뜨려도 발견하기 어렵다.

## 해야 할 일

``` text
Golden Corpus
  ├─ DOCX
  ├─ PDF
  ├─ XLS/XLSX
  ├─ PPT/PPTX
  ├─ HWP/HWPX
  ├─ HTML
  ├─ TXT/Markdown
  └─ JSON/JSONL
```

각 테스트 문서에 `expected.json` 형태의 기대 결과를 둔다.

검증 대상:

``` text
Block Type
Block order
blockId
Heading level
Table row/cell
Image Block
Location
Statistics
Standard ↔ Streaming equivalence
```

특히 다음 회귀 테스트를 P0로 둔다.

``` text
이미지가 PARAGRAPH로 변환되지 않음
PDF decoration image 제거
Table header 보존
DOCX Heading level 보존
XLSX sheet/row/column Location 보존
JSONL record 순서 보존
```

## 완료 기준

``` text
Parser 변경 → Golden Test 자동 실행
Streaming Parser 변경 → Standard와 semantic comparison
Block model 변경 → 전체 포맷 regression 실행
```

이 단계가 완료되어야 Parser Core를 안정적인 기반으로 볼 수 있다.

------------------------------------------------------------------------

# 3. P0-2 --- Persistence Integrity

NCF의 중요한 경쟁력은 단순히 Chunk text를 만드는 것이 아니라 **검색된
Chunk에서 원본까지 정확히 돌아갈 수 있는 것**이다.

현재 목표 관계:

``` text
now_flm_file
  ↓
now_flm_file_item
  ↓
now_flm_document
  ↓
now_flm_block
  ↑
now_flm_chunk
  ↓
now_flm_chunk
```

가장 중요한 테이블은 `now_flm_chunk`이다.

``` text
Chunk
 ↓
어떤 Block을 사용했는가
 ↓
Block의 어느 구간을 사용했는가
 ↓
원본 Document/FileItem은 무엇인가
```

를 정확하게 복원할 수 있어야 한다.

## 해야 할 일

### 3.1 Block 저장 확정

`now_flm_block`은 canonical Block 하나를 하나의 row로 저장한다.

Streaming에서 100\~200개를 모아 저장하는 것은 **bulk insert buffer**이지
BlockBatch 데이터 모델이 아니다.

### 3.2 Chunk ↔ Block mapping

반드시 검증해야 한다.

``` text
chunk_block_order
block_oid
start_offset
end_offset
```

규칙:

``` text
동일 Chunk에서 동일 Block 중복 사용 금지
서로 다른 Chunk에서 overlap으로 동일 Block 사용 가능
Block order와 DB OID mapping 정확성 보장
```

### 3.3 Transaction

권장 단위:

``` text
Document
  + Blocks
  + Chunks
  + ChunkBlock mappings
```

중간 실패 시 반쪽짜리 Document가 current 상태가 되면 안 된다.

### 3.4 Provenance Test

다음 검증을 자동화한다.

``` text
Chunk text
  ↓ reconstruct
ChunkBlock
  ↓
Block
  ↓
Document
```

가능한 Chunk는 원본 Block에서 다시 구성했을 때 동일한 의미를 가져야
한다.

------------------------------------------------------------------------

# 4. P0-3 --- Durable Processing Job

현재 `DocumentProcessingService`의:

``` text
process()
processAsync()
stream()
processStreaming()
rechunk()
rechunkStreaming()
```

은 Core 처리 API다.

특히 `processAsync()`는 Durable Job이 아니다.

서버가 재시작되면 작업 상태를 복구할 수 있는 **운영 Job 계층**이 별도로
필요하다.

## 필요한 구조

``` text
ProcessingJob
  ↓
ProcessingJobItem
  ↓
Queue
  ↓
Worker
  ↓
DocumentProcessingService
```

Job에서 필요한 기능:

``` text
PENDING
RUNNING
COMPLETED
FAILED
CANCEL_REQUESTED
CANCELLED
```

추가로:

``` text
retry_count
next_retry_time
worker_id
lease_until
heartbeat_time
error_code
error_message
```

가 필요하다.

## 반드시 구현할 기능

### Retry

재시도 가능한 오류와 불가능한 오류를 구분한다.

``` text
Temporary IO / Provider timeout → Retry
Invalid document              → No Retry
Encrypted document            → Policy decision
Unsupported format            → No Retry
DB transient failure          → Retry
```

### Cancel

Streaming은:

``` text
Flow.Subscription.cancel()
```

까지 연결되어야 한다.

### Idempotency

같은 JobItem이 두 번 실행되어도 중복 Document/Chunk가 생성되지 않아야
한다.

### 서버 재시작 복구

``` text
RUNNING
+ lease expired
→ recoverable
```

구조가 필요하다.

------------------------------------------------------------------------

# 5. P0-4 --- Streaming Stress Verification

Streaming 구현이 존재하는 것과 **실제로 대용량에서 안정적인 것**은
다르다.

다음 크기를 기준으로 실제 테스트가 필요하다.

``` text
20 MB
50 MB
100 MB
300 MB
500 MB+
```

특히 XLSX/PDF/JSONL/HWPX/DOCX를 우선한다.

## 측정해야 할 값

``` text
peak heap
processing time
blocks/sec
chunks/sec
DB batch latency
queue depth
GC pause
cancel latency
error recovery
```

## 핵심 검증

``` text
Parser가 Consumer보다 무한히 앞서가지 않는가?
Backpressure가 실제로 동작하는가?
DB가 느려지면 메모리가 계속 증가하지 않는가?
cancel 후 InputStream/ZipFile/PDF resource가 닫히는가?
finish()에서 마지막 Chunk가 유실되지 않는가?
```

`StreamingLevel.FULL`은 단순히 Publisher를 사용하는 것이 아니라 전체
canonical Block List를 먼저 만들지 않는다는 의미를 유지해야 한다.

------------------------------------------------------------------------

# 6. P0-5 --- Hash / Fingerprint Foundation

Incremental Processing을 구현하기 전에 fingerprint 체계를 먼저 확정해야
한다.

권장:

``` text
source_hash
parser_hash
block_hash
chunk_hash
chunker_options_hash
```

## 의미

### source_hash

``` text
SHA-256(original bytes)
```

원본이 동일한지 확인한다.

### parser_hash

다음을 포함한다.

``` text
parserName
parserVersion
parser options
normalization options
parsing에 영향을 주는 security options
```

### block_hash

Block 내용/구조 변경 검출에 사용한다.

초기에는 하나의 hash로 시작하고 필요하면 나중에:

``` text
content_hash
structure_hash
location_hash
```

로 확장한다.

### chunk_hash

Chunk text fingerprint다.

Embedding 재사용 판단에 중요하다.

------------------------------------------------------------------------

# 7. P1-1 --- Incremental Processing

Fingerprint가 완성되면 전체 재처리 대신 변경된 부분만 처리할 수 있다.

목표:

``` text
원본 동일
+ Parser 동일
+ Chunker 동일
→ 아무 작업 없음
```

``` text
Parser 동일
+ Chunker 변경
→ stored Block 재사용
→ rechunk()
```

``` text
Embedding model만 변경
→ Parser X
→ Chunker X
→ re-embed
```

``` text
일부 Block 변경
→ changed region
→ affected chunks
→ local rechunk
```

## 필요한 핵심 컴포넌트

``` text
BlockMatcher
BlockSequenceDiff
ChangedRegionResolver
ChunkImpactResolver
IncrementalPlanner
IncrementalExecutor
```

중요한 원칙:

> Incremental 결과는 Full Processing 결과와 논리적으로 같아야 한다.

판단이 불확실하면 최적화보다 더 넓은 재처리를 선택한다.

------------------------------------------------------------------------

# 8. P1-2 --- Outbox / Observability

Parser 성공 직후 Search/Vector를 직접 호출하지 않는 것이 좋다.

권장:

``` text
DB Transaction
  ├─ Document
  ├─ Block
  ├─ Chunk
  ├─ ChunkBlock
  └─ Outbox
       ↓ commit
Worker
  ↓
Search / Vector
```

이 구조가 있어야 DB 저장 성공 후 Search 장애가 발생해도 복구할 수 있다.

## Metrics

최소 다음은 측정한다.

``` text
parse duration
chunk duration
block count
chunk count
input bytes
peak/estimated memory
retry count
failure count
streaming mode
parserName/version
chunkerName/version
```

운영에서 다음 질문에 답할 수 있어야 한다.

``` text
어떤 파일이 실패했는가?
어떤 Parser에서 실패했는가?
몇 번째 재시도인가?
현재 어느 stage인가?
Search index까지 완료되었는가?
```

------------------------------------------------------------------------

# 9. P1-3 --- Connector Runtime

Connector 명세는 NCF Core와 분리해서 구현한다.

``` text
External Source
  ↓
Connector
  ├─ authentication
  ├─ discovery
  ├─ change detection
  ├─ checkpoint
  ├─ source metadata / ACL
  └─ download / export
  ↓
Persistent Original
  ↓
now_flm_file_item
  ↓
ContentResource
```

우선 구현할 Connector는 범용성과 테스트 편의성을 기준으로 선택한다.

추천 시작 순서:

``` text
1. Local/File Connector
2. HTTP Connector
3. S3 Connector
4. Database Connector
5. Google Drive / Enterprise SaaS
```

중요한 것은 Connector가 Parser를 호출하는 방식이 아니라 **local
original을 안정적으로 만드는 것**이다.

------------------------------------------------------------------------

# 10. P1-4 --- Permission-aware Retrieval

Enterprise RAG에서는 검색 정확도보다 먼저 권한 누출 방지가 보장되어야
한다.

현재 기본 구조:

``` text
SecurityContext
  ↓
Application / IAM
  ↓
PermissionScope
  ↓
Search / Vector pre-filter
  ↓
Candidate
  ↓
distinct fileOid
  ↓
IAM final recheck
  ↓
Authorized Chunk
```

현재 permission anchor는:

``` text
fileOid
```

로 두는 것이 가장 단순하다.

다음은 금지한다.

``` text
Chunk마다 allowedUsers 대량 저장
Vector Store에서 IAM rule 계산
Parser에서 권한 판단
Chunker에서 권한 판단
권한 검증 전 LLM에 Chunk 전달
```

Parent/Neighbor expansion과 Citation도 final authorization 이후에
수행한다.

------------------------------------------------------------------------

# 11. P1-5 --- Search / Vector Projection

Search와 Vector는 Source of Truth가 아니다.

``` text
Application / FLM DB
  ↓
Projection
  ↓
Search / Vector
```

언제든 재구축할 수 있어야 한다.

최소 metadata:

``` text
chunkOid
compOid
fileOid
documentOid
chunkHash
```

검색 결과의 identity는 `chunkOid`를 기준으로 하고, 실제 Citation은 DB
provenance에서 만든다.

``` text
Search Candidate
  ↓ chunkOid
now_flm_chunk
  ↓
now_flm_block
  ↓
Document / FileItem
```

LLM이 Citation을 만들어내도록 하지 않는다.

------------------------------------------------------------------------

# 12. P2 --- Vector / Embedding / RAG

이 부분은 중요하지만 지금 가장 먼저 할 작업은 아니다.

이유:

``` text
Block이 틀리면 Embedding도 틀림
Provenance가 틀리면 Citation도 틀림
Job이 없으면 운영이 불안정함
Permission이 없으면 Enterprise 적용이 어려움
```

따라서 다음 순서를 유지한다.

``` text
Reliable Content
  ↓
Reliable Provenance
  ↓
Reliable Processing
  ↓
Reliable Retrieval
  ↓
AI
```

Embedding provider, Vector DB, Reranker, LLM은 교체 가능한 downstream
adapter로 유지한다.

------------------------------------------------------------------------

# 13. 지금 당장 구현할 순서

실제 개발 작업 단위로 줄이면 다음 순서를 권장한다.

## 1단계

``` text
Golden Corpus
Expected Block JSON
Parser regression test
Standard/Streaming equivalence test
```

## 2단계

``` text
FlmBlock Batch JSON persistence
FlmChunk range persistence
Block Batch range integrity
transaction integrity
Chunk → Block Batch provenance reconstruction test
```

## 3단계

``` text
ProcessingJob
ProcessingJobItem
Worker
Retry
Cancel
Idempotency
```

## 4단계

``` text
source_hash
parser_hash
block_hash
chunk_hash
chunker_options_hash
```

## 5단계

``` text
BlockMatcher
ChangedRegionResolver
ChunkImpactResolver
IncrementalPlanner
rechunk integration
```

## 6단계

``` text
Outbox
Search projection
Permission pre-filter
IAM final recheck
```

## 7단계

``` text
Connector Runtime
Vector/Embedding
RAG
```

------------------------------------------------------------------------

# 14. 당분간 우선순위를 낮춰도 되는 일

현재 시점에서는 다음 작업에 과도하게 시간을 쓰지 않는 것이 좋다.

``` text
새 Parser 포맷을 계속 추가
LLM 기반 Parser
복잡한 Semantic Chunker
Vector DB 제품별 Adapter 다수 구현
RAG Prompt 최적화
AI Summary
OCR/Caption 고도화
범용 Workflow/BPMN Engine
Connector 종류를 한꺼번에 확장
```

이 기능들은 Core 품질과 운영 기반이 안정된 이후 추가해도 늦지 않다.

------------------------------------------------------------------------

# 15. 최종 목표

NCF의 경쟁력은 Parser 개수 자체가 아니다.

최종적으로 다음을 만족하는 플랫폼이 되어야 한다.

``` text
어떤 Enterprise Source에서 가져왔는지 안다.
            ↓
원본 FileItem을 보존한다.
            ↓
문서 구조를 정확한 Block으로 만든다.
            ↓
대용량도 안정적으로 Streaming 처리한다.
            ↓
Chunk가 어느 원본 Block에서 왔는지 안다.
            ↓
변경된 부분만 다시 처리할 수 있다.
            ↓
실패하면 재시도하고 서버 재시작 후 복구할 수 있다.
            ↓
권한 있는 Chunk만 검색한다.
            ↓
정확한 원문 Citation을 제공한다.
            ↓
필요할 때만 Vector / LLM을 연결한다.
```

따라서 현재 가장 중요한 세 가지를 다시 압축하면 다음과 같다.

> **1. Block Quality를 자동으로 증명한다.**\
> **2. Chunk Provenance를 DB에서 완전히 보장한다.**\
> **3. Processing을 장애 복구 가능한 Durable Runtime으로 만든다.**

이 세 가지가 완성된 다음 Incremental → Connector → Permission/Search →
Vector/RAG 순서로 확장하는 것이 현재 NCF 구조에 가장 잘 맞는다.
