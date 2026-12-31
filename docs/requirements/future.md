---
type: Requirements
title: "후속 제품의 요구와 제외 범위"
description: "현재 출시 필수 범위와 분리해 검토할 후속 제품 기능 및 제외 경계를 정리한다."
tags: [요구사항, 후속, 범위]
---
# 후속 제품의 요구와 제외 범위

[요구 색인](README.md) · [구현 패턴](../design/patterns.md) · [검증](../review/checks.md)

별도 검토 대상이다. 1.0 필수 범위와 분리하며 과거 초안의 상세 SDK·파서·검색 설계는 구현 시 Git 이력에서 검토한다.

## 콘텐츠 처리 기능

### Connector / Loader

역할:

-   파일/스트림 로드
-   Local/Object Storage/URL 등 다양한 Source 추상화
-   Source metadata 전달
-   향후 Generic Connector SDK 제공

원칙:

``` text
Connector != Parser
```

Connector는 데이터를 가져오고 Parser는 콘텐츠 구조를 해석한다.

### Security Validation

현재/계획 기능:

-   Magic Byte 검사
-   PDF/OLE/ZIP 주요 포맷 검증
-   ZIP Entry 검사
-   Zip Bomb 제한
-   Macro/VBA 검사
-   Password-protected 문서 처리 정책
-   파일 크기/Entry 수/압축률 제한

이미지 등 불필요한 포맷에 과도한 검사를 적용하지 않고 위험도가 높은
컨테이너/문서 포맷을 중심으로 검증한다.

### Parser

현재 주요 대상:

``` text
DOC/DOCX
PDF
XLS/XLSX
PPT/PPTX
HWP/HWPX
HTML
TXT
MD
JSON/JSONL
Tika Fallback
```

Parser는 가능한 경우 다음을 반환한다.

-   Document metadata
-   DocumentBlock sequence
-   Text
-   Location
-   Block attributes
-   Image/Table/Sheet structure
-   Parser type/version/level

### Canonical Block Model

현재 중심 Block Type:

``` text
TITLE
HEADING
PARAGRAPH
LIST
QUOTE
CODE
TABLE
IMAGE
SHEET
PAGE_BREAK
SECTION_BREAK
UNKNOWN
```

`DocumentBlock`의 핵심 계약:

``` java
BlockDTO.Type type();
int order();
String blockId();
BlockDTO.Location location();
```

Location 모델:

``` text
pageNo
slideNo
sheetName
sectionNo
rowNo
columnNo
```

모든 포맷이 모든 Location 값을 제공할 필요는 없다.

### Streaming Parser

두 처리 경로를 지원한다.

``` text
Standard
Source → Parser → Result

Streaming
Source → StreamingParser → ParseEvent → Consumer
```

대용량 파일에서는 Streaming을 우선적으로 사용할 수 있도록 한다.

현재 설계 방향:

-   DOCX/HWPX: ZIP + StAX
-   PDF: Page 단위
-   XLSX: Row/Sheet streaming
-   HTML: Streaming 가능 구조
-   TXT/JSONL: Line 기반

### Chunker

추상 인터페이스:

``` text
DocumentChunker
TokenCounter
TokenSplitter
```

주요 전략:

-   TOKEN
-   SEMANTIC (optional)
-   TABLE
-   Parent/Child
-   NoChunk
-   향후 Structure-aware Chunker

Chunk 결과는 text만 저장하지 않는다.

``` text
chunkIndex
textContent
tokenCount
startBlockOrder
endBlockOrder
startOffset
endOffset
chunkHash
chunkerType
chunkerVersion
```

### Parent/Child Chunk

작은 Child Chunk는 검색 정확도를 담당하고, Parent Chunk는 넓은 문맥
제공을 담당한다.

``` text
Parent Chunk
  ├─ Child Chunk 1
  ├─ Child Chunk 2
  └─ Child Chunk 3
```

Parent는 기존 Child의 단순 문자열 합치기에 한정하지 않고
Heading/Section/Table 등 문서 구조를 기준으로 생성할 수 있도록
전략화한다.

### Chunk ↔ Block Mapping

`now_flm_chunk_block`을 이용하여 Chunk가 어떤 Block을 사용하는지
저장한다.

핵심 정보:

``` text
chunk_oid
block_oid
chunk_block_order
start_offset
end_offset
```

동일 Chunk 내에서 같은 Block을 중복 연결하지 않는 것을 기본 제약으로
한다.

### Provenance

최종 목표:

``` text
Search Result
    ↓
Chunk
    ↓
ChunkBlock
    ↓
Block
    ↓
Document
    ↓
File Item
    ↓
File
    ↓
Original Source
```

### Permission-aware Processing/Search

Multi-tenant `comp_oid`를 기본 범위로 유지한다.

권한 검색 시:

1.  IAM에서 사용자가 접근 가능한 범위를 계산한다.
2.  Vector/Search Engine에 Filter 조건으로 전달한다.
3.  Candidate 결과를 반환받는다.
4.  필요한 경우 IAM에서 최종 권한을 재검증한다.

NCF는 IAM 자체를 Vector Store metadata filter로 대체하지 않는다.

### Text Content Handling

HTML/TXT/MD 등 문자열 자산은 필요 시 DB Text/CLOB에 직접 저장한다.

TextFileDetector 방향:

-   BOM 유무에 의존하지 않음
-   UTF-8/MS949 등 판별
-   DB 저장 시 Java String 기준 Unicode 정규화
-   `maxBytes` + `maxChars` 이중 제한
-   작은 텍스트는 메모리 기반 최적화 가능

### Renderer

Canonical Block Model을 이용해:

-   Markdown
-   HTML
-   향후 PDF/기타 포맷

으로 변환한다.

Parser와 Renderer를 분리하여 원본 포맷과 출력 포맷의 결합을 줄인다.

------------------------------------------------------------------------
## 11. No LLM Strategy

### Core

다음 기능은 LLM 없이 완전히 동작한다.

``` text
Connector
Loader
Validation
Parser
Block Model
Chunker
Streaming
Version
Provenance
Permission
Renderer
```

### Optional Intelligence

별도 Plugin/Processor로 제공한다.

``` text
OCR
VLM Image Description
Semantic Chunking
Metadata Enrichment
Entity Extraction
Summary
Embedding
Reranking
LLM
```

### 장점

-   결과 재현성
-   비용 예측 가능
-   낮은 latency
-   Air-gapped deployment
-   On-premise 적합성
-   민감 데이터 외부 전송 최소화
-   특정 AI Vendor lock-in 방지
-   테스트 자동화 용이

------------------------------------------------------------------------

## 12. 비기능 요구사항

### Performance

-   대용량 입력에서 bounded memory 사용
-   Block bulk insert
-   Async processing
-   Streaming 지원
-   대형 Spreadsheet Cell 제한
-   최대 출력 문자 제한
-   ZIP Entry/Size 제한

### Reliability

Parser 상태:

``` text
PENDING
PARSING
COMPLETED
FAILED
```

필요 기능:

-   Retry
-   Idempotency
-   Failure isolation
-   Partial processing policy
-   Parser error code 표준화

### Security

-   Tenant isolation
-   Source permission 유지
-   Download permission 검증
-   Archive traversal 방지
-   Dangerous entry 차단
-   Macro/password policy
-   Audit trail

### Compatibility

주요 목표 환경:

-   Java 17/21+
-   Spring Boot
-   PostgreSQL
-   Oracle
-   MySQL/MariaDB
-   H2 for development/test
-   Object Storage abstraction

------------------------------------------------------------------------

## 13. Product KPI

단순 처리 건수보다 **콘텐츠 품질 + 운영 품질**을 측정한다.

### Parsing Quality KPI

  KPI                          의미                            목표 예시
  ---------------------------- ----------------------- -----------------
  Heading Recall               실제 Heading 보존율       ≥ 98% 주요 포맷
  Heading Hierarchy Accuracy   Level 정확도                        ≥ 97%
  Table Structure Accuracy     Row/Column 구조 보존         ≥ 97% Office
  Image Detection Recall       이미지 Block 식별                   ≥ 98%
  Reading Order Accuracy       원문 순서 보존               ≥ 97% Office
  Location Accuracy            Page/Sheet/Slide 위치     ≥ 98% 지원 포맷

수치는 초기 Benchmark Corpus 측정 후 확정한다.

### Streaming KPI

-   Peak memory / input size
-   First Block Latency
-   Blocks/sec
-   MB/sec
-   100MB+ XLSX 처리 성공률
-   대형 PDF 처리 성공률
-   대형 Archive 처리 성공률

### Provenance KPI

목표:

-   Chunk → Document 추적 성공률: 100%
-   Chunk → 사용 Block 추적 성공률: 100%
-   지원 포맷의 Chunk → Location 추적 성공률: 100%
-   File Version 식별률: 100%

### Operational KPI

-   Parse success rate
-   Retry success rate
-   평균 처리 시간
-   P95/P99 처리 시간
-   Parser별 오류율
-   Chunker별 오류율
-   처리 Queue depth
-   실패 원인 분포

### Incremental KPI

향후:

``` text
Reprocessed Blocks / Total Blocks
Recreated Chunks / Total Chunks
Re-embedded Chunks / Total Chunks
Incremental Time / Full Processing Time
```

------------------------------------------------------------------------
## 19. 제품 우선순위

현재 시점의 권장 우선순위:

``` text
1. Block Fidelity              ██████████
2. Provenance                  ██████████
3. Permission Integration      ██████████
4. Streaming Stability         █████████
5. Incremental Processing      █████████
6. Benchmark / Regression      █████████
7. Connector SDK               ████████
8. Enterprise Operations       ████████
9. Chunk Strategy              ████████
10. Parser Format Expansion    █████
11. LLM Features               ███
```

**새 Parser 추가보다 기존 주요 Parser의 정확도와 측정 가능성을 먼저
높인다.**

------------------------------------------------------------------------

## 20. 제품 의사결정 원칙

향후 기능 요청은 다음 질문으로 평가한다.

#### Q1. Content를 더 정확하게 구조화하는가?

Yes → 높은 우선순위.

#### Q2. 대용량 처리 안정성을 높이는가?

Yes → 높은 우선순위.

#### Q3. Source → Chunk 추적성을 높이는가?

Yes → 높은 우선순위.

#### Q4. Enterprise Permission/Version/Audit를 강화하는가?

Yes → 높은 우선순위.

#### Q5. 특정 LLM 또는 Framework에만 필요한 기능인가?

Yes → Core가 아니라 Adapter/Plugin 후보.

#### Q6. 이미 성숙한 외부 라이브러리가 잘 해결하는 문제인가?

Yes → 직접 재구현보다 Adapter/Fallback을 우선 검토.

------------------------------------------------------------------------

## 21. 제품 성공 기준

NCF의 성공은 "몇 개 파일 포맷을 지원하는가"로 판단하지 않는다.

성공 기준은 다음과 같다.

``` text
Can it preserve structure?
Can it stream large content?
Can every chunk be traced?
Can permissions be enforced?
Can processing be reproduced?
Can changes be processed incrementally?
Can downstream technology be replaced?
```

이 질문에 모두 Yes라고 답할 수 있을 때 NCF는 단순 Parser/Chunker가
아니라 독립적인 Enterprise Content Infrastructure가 된다.

------------------------------------------------------------------------
## 지식 모델의 경계
## 설계 원칙

1. 기존 업무 시스템을 원장으로 유지하고 Knowledge는 출처·버전이 있는 관계 지식을 투영한다.
2. 원천 사실·규칙으로 도출한 사실·미검증 주장을 구분한다. 권한에는 검증된 사실과 승인된 정책만 사용한다.
3. 관계 존재나 타입 분류만으로 권한을 부여하지 않는다. LLM의 추측·비결정적 판단을 허용 근거로 사용하지 않는다.
4. 최초 업무 사례는 가상 문서 READ다. 다른 자원·행위·정책으로 자동 확대하지 않는다.
5. 재현에는 Person 참조·source-version/sync-time 기반 사실 기준·적용 access-policy·요청 문맥·평가 시점 T와 실제 근거가 필요하다. snapshot 속성·인자는 사용하지 않는다.
6. 단일 스키마를 기본으로 하고 회사 관계를 테넌트 행 격리 조건으로 해석하지 않는다.
7. 문서 모델 선택은 운영 인가 전환 승인이 아니다. 최신성·철회·캐시·오류 처리는 별도 확정한다.

## 개념과 공통 명명

| 개념 | 의미 | 구분 |
| --- | --- | --- |
| Principal | 권한 부여의 대상이 될 수 있는 추상 주체 | 인증 Account가 아님 |
| Person | 현실의 개인 | HR 사용자 레코드와 자동 동일시하지 않음 |
| Organization | 회사·업무 조직의 공통 개념 | Company와 Group을 구분 |
| Affiliation | 사람과 조직 사이의 고용·계약·자문 등 업무 관계의 포괄 개념 | 이름 없는 범용 연결 하나로 평탄화하지 않음 |
| WorkforceUser | 유효한 업무 관계를 가진 Person의 조회 모델 | 별도 엔티티·Person 하위 타입이 아님 |
| Resource | 식별·관리·참조 대상 | 모든 사람·조직·지식 노드의 공통 상위가 아님 |
| AccessPolicy | 실행 타입 `access-policy`. action=READ, 선택 access-effect=DENY | 정책 객체 oid와 source-version을 구분. 별도 policy-version 타입 없음 |

공통 추상 부모 `base-entity`·`base-relation`은 **oid @key**, 필수 active·start-time, 선택 end-time을 소유한다. 구간은 `[start-time, end-time)`이며 datetime은 UTC로 정규화한 시간대 없는 값이다. source-system·source-oid·source-version·sync-time은 각각 선택(0..1)이다. 출처·버전은 별도 보존하되 완전성은 스키마 필수가 아니라 검증 대상이다. sync-time은 동기화 완료 시각이며 유효 시간과 다르다. 종료 없음과 미확인을 구분한다. 외부 원본 OID 재사용은 가능하지만 자동 자연인 매핑이나 운영 전역 유일성을 보장하지 않으며 발급·운영 유일성 계약은 미결이다.

### 이전 명칭과 실행 계약 매핑

| 이전 표기 | 현행 실행 계약 |
| --- | --- |
| DEPARTMENT / VIRTUAL | group-kind = DEPT / VR |
| 대표 / 일반 | membership-kind = REP / GEN |
| document-responsibility | resource-responsibility |
| policy-version | access-policy. 정책의 원천 버전은 source-version으로 별도 보존 |
| source-id | source-oid |
| observed-time | sync-time. 단순 관측이 아니라 동기화 완료 의미 |
| snapshot | 미사용. sync-time·source-version 기반 사실 기준과 실행 증거로 추적 |

TypeDB 3.15.0의 공식 오류 **ANN9**는 하위 타입의 `@abstract`를 허용하지 않는다. 따라서 principal·organization·resource·affiliation은 **논리 추상**이지만 스키마상 concrete다. 검증 계층에서 정확히 해당 타입인 인스턴스(`isa!`)가 각각 0개인지 확인한다. 하위 Person·Company·Group·Resource 3종·Employment·AdvisoryEngagement까지 0개라는 뜻이 아니다. 스키마의 실제 추상 부모는 base-entity·base-relation이다.

같은 기능은 통합 온톨로지 명칭을 사용한다. 그룹 계층은 `organization-hierarchy`, 그룹 구성원은 `organization-membership`, 자원 계층은 `resource-hierarchy`다. 명칭 통일이 원문 전체 스키마·정책의 채택을 뜻하지 않는다.

## 문서 열람 판단

직원 READ 후보를 찾는 것과 최종 접근 허용은 별개의 단계다. READ를 근거로 쓰기, 삭제, 관리자 지정이나 감사 상세 열람 권한을 부여하지 않는다.

내부 결과의 목표 의미는 ALLOW(완결된 허용), DENY(명시적 금지 또는 완결된 허용 근거 부재), INDETERMINATE(평가 불완전)다. 공개 API·사유 우선순위는 미결이다.

**현재 스키마의 금지 경로는 Person+Resource 단위이며 특정 Affiliation 한정 금지는 표현할 수 없다.** DENY access-policy를 policy-assignment로 Person에, policy-application으로 대상 Resource에 연결한다. assignment의 include-descendants는 금지 주체가 Group일 때 하위그룹 전파를 나타내며 application의 하위 책임그룹 허용 옵션과 구분한다. 이것이 affiliation 한정 금지를 Person 전체 금지로 확정·이관한다는 뜻은 아니다. 업무관계 한정 금지의 필요·스키마 확장, 관리 범위·지정은 미결이다. DN1/MG1을 권한 사실로 적재하지 않고 최종 ALLOW·관리 허용 차단 대상으로 유지한다. 최종 ALLOW/DENY 함수는 없으며 금지 우선 결합은 검증기 책임이다.

## 신뢰·시간·철회

유효 시간(start-time/end-time), sync-time, 원천 버전·변경 시각, 평가 시점 T를 구분한다. snapshot은 사용하지 않으며 같은 Knowledge read 거래에서 후보·근거를 확보하고 source-version·sync-time으로 사실 기준을 추적한다. 선택 출처의 누락·최신성 미확인을 “관계 없음”으로 처리하지 않는다.

퇴사·소속 종료·명시적 금지의 반영 지연과 캐시 철회 기준은 Q13 논의에서 보류했다. 임의의 운영 지연 수치를 만들거나 실시간 철회를 보장하지 않는다. 관계 종료는 해당 경로를 무효화하지만 다른 독립적인 유효 경로까지 자동 전역 금지하지 않는다.

## 관리와 설명

문서별 관리 지정은 해당 문서의 금지 등록·해제 범위다. READ와 관리·감사 권한을 분리하고 다른 문서·폴더·조직으로 확대하지 않는다. 관리자 지정·해제 주체(Q16)와 Person/Affiliation 적용 범위·기간·위임·철회는 미결이다.

감사 근거는 평가 참조·결과/사유·Person 및 승인된 문맥·access-policy oid·업무 관계와 소속·책임 부서·계층 경로·원천 참조·T·source-version·sync-time을 추적한다. 존재하지 않는 경로를 생성하지 않는다.

일반 사용자에게는 민감하지 않은 요약만 제공한다. 별도 감사 권한자에게만 허가된 범위의 상세 근거를 제공하며 문서 관리자라는 이유로 감사 권한을 부여하지 않는다. 비공개 문서 존재·다른 사람 소속·금지 원문·숨겨진 조상 메뉴가 설명으로 노출되지 않아야 한다.

## 원문 및 도메인 정합성

| 근거 | 채택과 경계 |
| --- | --- |
| 통합 온톨로지 §4~§6 | Person·Affiliation·Organization 개념과 동일 기능 명칭 채택. 혼합 그룹 계층·HR 직접 Person 매핑은 채택하지 않음 |
| 같은 원문 §3·§11·§18 | Resource·자원 계층 명칭 채택. 블록/청크·자원 권한 자동 상속 제외 |
| 인사 소속 규칙 | HR OID·재입사·SYSTEM·DEPT/VG·대표/일반 소속 원천 의미 보존 |
| 회사 용어집 | Company 소유권과 HR Group의 차이를 보존 |
| AM 용어집 | AmResource 보호용 트리와 범용 Resource 구분 |
| 아키텍처·소스 생성 규칙 | 실제 구현·DBML·생성·모듈 경계는 별도 계획·승인 |

## 적용 전 결정할 사항

| 미결 | 운영에 적용하기 전 필요한 결정 |
| --- | --- |
| Person 식별·외부 신뢰 | 자연인 원천·HR 매핑·입력 주체 신뢰·미확정 처리 |
| 원천 데이터 | Company/HR Group 대응·대표/일반 기간 투영·oid 발급/유일성 |
| 업무 관계와 소속 | 인정 종류·다중 Affiliation 결합·선택 affiliation 누락 처리·HR 투영 |
| 금지·관리 | Person+Resource 금지 구조와 업무관계 한정 요구의 차이. Affiliation 한정은 스키마 확장 필요·미결. 관리 지정·기간·철회도 미결 |
| 최신성 | 지연 허용·철회·캐시·장애 기준 |
| 자원 계층 | 범위·형제 순서 미모델링, oid 정렬 한계. 타입 조합·삭제/고아·표시 정책 |
| 감사 | 상세 권한·증거 범위·보존·개인정보 삭제 |

Knowledge 목차
