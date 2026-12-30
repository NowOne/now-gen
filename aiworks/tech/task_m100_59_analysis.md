# #59 NCF Block Canonical IR 분석

> 작성일: 2026-10-01 · 브랜치: `local/task59` · 마일스톤: `V1.0.0` / 문서 `m100`.
> 이슈 원문: https://github.com/NowOne/now-msa/issues/59 (`gh issue view 59 --repo NowOne/now-msa` 확인).
> 이슈 §29의 12섹션 형식이다. 상위 담당자가 oracle/explorer 결과를 통합한 확정 설계를 반영하며 분석 단계에서는 코드를 수정하지 않는다.
> 현재 구현 설명과 향후 변경 계약을 구분한다. 테스트 기준선은 별도 담당자가 소유하며 작성 중 결과 파일을 수신했다. 기준선은 BUILD FAILED이고 아래 분석은 실행 성공 증거가 아니다.

## 1. 현재 Block 구조

현재 Canonical 계약은 `now-ncf-cmm`의 `com.nowone.ncf.dto.BlockDTO`다. 과거 매뉴얼의 `DocumentBlock`이나 이슈의 개념적 `BlockType` 대신 실제 `BlockDTO.Block` 및 `BlockDTO.Type`을 사용한다.

| 현재 구성 | 내용 |
|---|---|
| Block 인터페이스 | `type()`, `order()`, default `blockId()`, `parentBlockId()`, `location()` |
| 7개 record | TextBlock, TableBlock, SheetBlock, ImageBlock, VideoBlock, AudioBlock, BreakBlock |
| Text payload | text와 TextAttrs |
| 구조형 payload | TableRow/rows, SheetDTO.CellValue/cells |
| 리소스 payload | storeRef/resourceId, 이미지 설명·크기, media duration/title 등 기존 속성 |
| Location | pageNo, slideNo, sheetName, sectionNo, rowNo, columnNo |
| TextAttrs | headingLevel, listType, listLevel, styleName, codeLanguage |
| metadata | 현재 공통 Block 계약 및 7 record에 없음. Document/Resource metadata와 책임이 다름 |

현재 enum은 `TITLE, HEADING, PARAGRAPH, LIST, QUOTE, CODE, TABLE, SHEET, IMAGE, VIDEO, AUDIO, PAGE_BREAK, SECTION_BREAK, UNKNOWN`이다. 이슈의 TITLE/HEADING/LIST/CODE/QUOTE/UNKNOWN 요구는 이미 충족하며 LIST_ITEM/FORMULA를 새로 추가할 근거가 없다.

`Blocks.withStructure()`와 선택적 `BlockStructureCopyable`이 기존 ID·parent 변경 접점이다. Flat Block 목록을 유지하고 직접 부모는 같은 Document의 논리 ID로 표현한다. ID는 DB row OID나 cross-version semantic identity가 아니다.

FLM은 여러 Block을 묶은 JSON batch를 `block_content`로 저장하고 기존 `FlmBlockJsonCodec`이 이를 Canonical record로 복원한다. 개별 Block의 JPA 부모 FK를 신설하지 않는다. `docs/manual/flm_parser_db.md`의 과거 개별 Block 관계 예시를 이번 DB 구조 변경 지시로 해석하지 않는다.

## 2. Parser별 Block 생성 현황

모든 포맷은 최종적으로 기존 Block 모델을 생성하며, 원본 포맷 모델은 포맷 구현 내부에 둔다. 아래 표의 타입은 대표 생성 경로이며 모든 fixture에 모든 타입이 나온다는 뜻이 아니다. 원본에서 확인되지 않는 Title/Heading/List를 새로 추측하지 않는다.

| Parser | 대표 생성 BlockType | Hierarchy | Location | Style 정보 | Streaming |
|---|---|---|---|---|---|
| PDF | HEADING/PARAGRAPH/LIST 및 기존 TABLE/IMAGE·Break 경로 | 기존 Layout/semantic 분류 + 공통 fallback | pageNo | 기존 TextAttrs와 Layout의 font/bounds 관찰 정보 | 페이지 단위 증분 FULL |
| DOC | HEADING/PARAGRAPH, TABLE/IMAGE | 기존 Heading 계층 | 확실한 section 정보 | 기존 Heading 속성 | 기존 동기 wrapper, NONE |
| DOCX | TITLE/HEADING/PARAGRAPH/LIST/TABLE/IMAGE | Heading/List 및 Table 이미지 직접 포함 | 기존 Location, 상세 body 위치는 확장 대상 | TextAttrs의 style/heading/list | native FULL |
| HWP | 기존 문단·표·이미지 추출 경로 | 확인된 구조와 공통 fallback만 사용 | 기존 section 정보 | 현재 지원 수준 유지 | 기존 동기 wrapper, NONE |
| HWPX | PARAGRAPH/TABLE/IMAGE | Table 이미지 직접 포함, 불확실한 Heading 추론 없음 | section, 상세 paragraph는 확장 대상 | 현재 지원 수준 유지 | native FULL |
| HTML | HEADING/PARAGRAPH/LIST/QUOTE/CODE/TABLE/IMAGE/SECTION_BREAK | Heading·중첩 List·Table 이미지 직접 포함 | 일반 Location null 가능, DOM 좌표 확장 대상 | TextAttrs의 tag/style/heading/list/code | callback FULL |
| PPT | TITLE/PARAGRAPH 및 기존 Table/Image 경로 | slide를 임의 parent로 바꾸지 않음 | slideNo | 기존 속성 유지 | 기존 동기 wrapper, NONE |
| PPTX | TITLE/PARAGRAPH/TABLE/IMAGE | placeholder로 기존 type 구분, slide parent 강제 안 함 | slideNo | 기존 속성 유지 | XML 증분 FULL |
| XLS | SHEET | grid/Sheet 구조, 임의 Heading parent 없음 | sheetName·셀 row/column | 셀 모델의 기존 표현 | event FULL |
| XLSX | SHEET | grid/Sheet 구조, 임의 Heading parent 없음 | sheetName·셀 row/column | 셀 모델의 기존 표현 | SAX/event FULL |
| TXT | PARAGRAPH | 명시 구조 없으면 null/fallback | null 가능, 원본 line 추적 시 metadata | TextAttrs.EMPTY 중심 | line/paragraph FULL |
| JSON | CODE | record 중심, 임의 hierarchy 없음 | null 가능 | codeLanguage=json 등 TextAttrs | 일반 JSON 동기 경로 |
| JSONL/NDJSON | CODE | line/record 중심 | null 가능, 실제 line/record 확장 대상 | codeLanguage 등 TextAttrs | 전용 FULL |
| Markdown | HEADING/PARAGRAPH/LIST/QUOTE/CODE/TABLE/SECTION_BREAK | Heading/List 직접 계층 | null 가능 | heading/list/code TextAttrs | block 상태 기반 FULL |
| Tika | PARAGRAPH 중심 fallback | 기존 공통 처리 | 확실한 위치만 사용 | 제한적 | 동기 adapter, NONE |

일반 JSON이 native FULL이라는 보장은 하지 않는다. JSONL/NDJSON의 전용 Streaming 경로와 구분한다. 과거 FLM 매뉴얼의 DOC/HWP/PPT `PARTIAL` 표기는 현재 adapter의 `NONE` 계약을 대체하지 않는다.

공식 Parser는 문서 전체 order를 0부터 연속으로 생성한다. headingLevel·styleName·listLevel은 TextAttrs에 이미 있으므로 metadata에 다시 쓰지 않는다. Title/Heading/Paragraph/List/Table/Image의 원본 판별 능력은 포맷별 현재 지원 범위를 유지하며 order·ID·직접 hierarchy·Location을 손실 없이 전달하는 데 집중한다.

추가 metadata의 확정 범위는 다음과 같다. 이 표는 구현 후보의 상한이며 **각 담당 경로에서 실제 확보한 값만** 적용한다.

| namespace 대상 | 보존할 원본 정보 | 적용 제한 |
|---|---|---|
| PDF | fontSize, bold, bounds | 현재 Layout 추출 결과가 있는 경우만, 새 Heading 알고리즘 없음 |
| HTML | tag, domPath | 실제 tag/경로, 추측 DOM 좌표 금지 |
| DOCX | bodyIndex | 동기/Streaming에서 같은 body 순번 의미 |
| HWPX | section/paragraph index | 동기/Streaming 좌표 의미 동등, Heading 추측 금지 |
| PPT/PPTX | shapeId, placeholder | library/XML에서 제공하는 경우만 |
| XLS/XLSX | range, sheet index | 실제 셀 범위와 시트 순번, ID 이름 변경 불필요 |
| TXT | line 좌표 | 원본 line을 확실히 추적할 수 있는 경우만 |
| JSON/JSONL | record/line | 경로에서 실제 제공되는 정보만 |

중첩 namespace Map/List는 JSON-safe 불변 snapshot이어야 한다. 인덱스 기준·단위·원본 위치 대응은 format 담당자가 테스트와 결과 문서로 남긴다. null/임의 placeholder 값으로 미확보 속성을 채우지 않는다.

## 3. Layout / Structure 처리 현황

현재 `now-ncf-parser`는 `DocumentLayoutAnalyzer`, `LayoutRegionPolicy`, `impl/DefaultLayoutRegionPolicy`, `LayoutBlockMapper`, `LayoutDTO`, `impl/LayoutDocumentBlockParser`를 제공한다. PDF에는 `PdfLayoutAnalyzer`, `PdfLayoutResult`, `PdfTextLayoutExtractor`, `PdfSemanticTextAnalyzer`가 있다.

`RegionType` 개념은 `LayoutDTO` 안의 Layout 분류다. 이를 별도 `RegionType.java`가 있어야 한다는 요구로 해석하거나 Canonical Type enum에 모두 복제하지 않는다.

| 계층 | 기존 책임 | 이번 처리 |
|---|---|---|
| Layout | 물리 영역·좌표·읽기 순서 및 포맷 관찰 정보 | 실제 관찰 metadata의 Block 전달 보완 |
| 포맷 Parser | 원본이 명시한 Heading/List/포함 관계 | 기존 직접 구조 보존 |
| BlockHierarchyResolver/Processor | null 구조의 제한적 fallback 및 session 흐름 | 기존 접점 재사용, metadata 손실 방지 |
| BlockHierarchyValidator | ID·parent·순환·깊이 및 기존 order 중복 무결성 | 비음수·엄격 증가 검사 추가 |

현재 Layout와 Resolver가 이슈의 Layout/Structure 책임을 나눠 수행하므로 `BlockStructureAnalyzer` 등 중복 SPI는 신설하지 않는다. 전체 문서 materialization을 강제하는 분석 단계를 기본 경로에 추가하지 않는다.

기존 #58의 직접 포함·전방 참조·Root/Break·깊이/Heading/List 제한·정상 완료 검증·오류/취소 보존 계약을 유지한다. 이미 제공된 parent는 임의로 덮어쓰지 않는다.

## 4. Chunker 의존성

`DefaultDocumentChunker`와 `DefaultStreamingChunker`는 공통 `ChunkAccumulator` 정책을 사용한다. `ParentChildDocumentChunker`는 `ParentChildStreamingChunker` session에 순차 공급하여 결과 정책을 공유한다. `ParentChunkContentBuilder`는 refs를 검증한 뒤 원문 재구성 또는 구조형 fallback을 수행한다.

- Block의 `type/order/blockId/parentBlockId/payload/location`이 청킹·경계·원본 추적 입력이다.
- `splitOnParentChange=true`는 기본값이며 명시적인 false opt-out을 유지한다. 기존 구조 경계의 hard flush에서 다른 문맥으로 overlap을 넘기지 않는다.
- Block parent와 Chunk `parentIndex`는 다른 관계다. metadata 추가로 이 둘을 변환·통합하지 않는다.
- Text offset은 원문 character offset, 구조형 TABLE/SHEET/IMAGE 등의 정상 ref는 0/0 정책이다. overlap·Table header 반복은 정상 중복이다.
- ParentChild의 child accumulator 교체·source cache prune은 문서 전체 order를 다시 시작하는 근거가 아니다. session의 순서 검증을 유지한다.
- 새 metadata를 모든 Chunk metadata에 복제하거나 token/embedding/권한을 Block에 넣지 않는다.
- Chunker/rechunk는 입력의 hierarchy를 소비하고 새로 추론하지 않는다. 구버전 parent 없는 JSON의 계층 보완은 재파싱 또는 별도 명시 작업이다.

추가 검증은 네 동기/Streaming 경로의 비음수·유일·증가 order 및 true/opt-out, content·token·refs·index·parentIndex·위치 동등성이다.

## 5. Issue와 현재 구현 비교

| 이슈 요구 | 현재 상태 / 판단 |
|---|---|
| Canonical IR 및 책임 분리 | 기존 Block 모델과 모듈 경계로 표현 가능. 계약 문서화 필요 |
| 최소 공통 모델 | ID/parent/order/type/payload/location 존재, 공통 metadata 추가 필요 |
| blockId와 hierarchy | #58 기반 구조·검증 존재. Document 내부 ID 의미 명확화 |
| global order | 공식 Parser 연속 순서 유지, 코어의 비음수·엄격 증가 검증 보완 |
| Type 검토 | 주요 text·구조형·media·Break 타입 이미 존재, enum 확장 없음 |
| Location | 기존 6필드 유지 가능, 부족한 세부좌표는 metadata |
| parser-specific 원본 정보 | Document/Resource metadata만으로 Block별 정보를 대신할 수 없음 |
| StructureAnalyzer | 기존 Layout/Resolver/Validator 재사용, 새 SPI 불필요 |
| Streaming / ParentChild | 기존 구조 유지, metadata·order 변경 회귀 검증 필요 |
| 저장 JSON 호환 | Gson writer와 Jackson 3 codec의 실제 호환 증거 필요 |
| provenance | 기존 BlockRef/상위 객체 추적 보존, 상위 식별자 중복 추가 안 함 |
| 향후 Knowledge 확장 | 기존 IR을 소비하는 별도 계층으로 가능, 미래 API는 이번 구현 아님 |

## 6. 반드시 변경할 부분

1. Block default metadata와 7종 마지막 Map component를 추가하고 null→empty/Map.copyOf를 적용한다. 기존 생성자 전부 유지한다.
2. `Blocks.withStructure()` 내장 복사 및 SPI 결과 검사에서 metadata를 보존한다.
3. ID는 Document 내부 식별자, parent는 동일 문서 직접 부모·전방 참조 가능, order는 global reading order라는 계약을 명확히 한다.
4. 기존 Validator와 ChunkAccumulator/ParentChild session에 비음수·엄격 증가 검증을 결합한다. 기존 중복 검사 유지, 처리 성공 후 lastOrder 갱신, reset/prune에 의한 검증 우회 금지다.
5. 실제 활용 가능한 Parser 원본 정보를 namespace로 보존한다. DOCX bodyIndex 및 HWPX section/paragraph의 동기·Streaming 의미를 맞춘다.
6. metadata가 없는 구버전/새 JSON을 실제 Gson JsonUtil→Jackson 3 FlmBlockJsonCodec으로 검증한다. 수동 JSON 렌더러도 parent·metadata를 출력한다.
7. Default·ParentChild 동기/Streaming, true/opt-out, hierarchy/order/Location/provenance 관련 회귀 테스트를 추가한다.

## 7. 변경하면 좋은 부분

- `JsonDocumentRenderer`의 null storeRef 처리를 작은 방어 코드로 보완한다. 부모/metadata 출력 검증을 막는 기존 결함은 직접 fixture로 확인한다.
- 확보 가능한 PDF bounds/font, HTML DOM, PPT shape, spreadsheet range, TXT/JSON 좌표를 잃지 않도록 한다. 각 lane이 확실히 확보한 속성까지만 구현하며 전체 포맷 기능 개선 과제로 확대하지 않는다.
- namespace별 인덱스 기준과 미지원 좌표를 명확히 문서화하고 직접 기대값 테스트를 연결한다.
- 실제 호출 경로가 읽기/쓰기 라이브러리 차이를 감추지 않도록 JSON codec 테스트를 강화한다. 새 serializer framework는 도입하지 않는다.

## 8. 유지할 부분

- 7개 record, 기존 enum, TextAttrs, Location 및 모든 기존 생성자·Parser/Chunker SPI.
- Flat 저장/발행 순서와 payload, 직접 parent/전방 참조, 정상 종료·취소·오류 계약 및 불투명 사용자 Block 경로.
- sparse/nonzero를 허용하는 코어 계약과 0부터 연속인 공식 Parser/FLM 저장 계약의 구분.
- XLS 시트 `order+1` 기반 ID 이름. 버전 간 ID 동일성을 약속하지 않으므로 rename은 불필요하다.
- 기존 Layout 분석·semantic 분류·Resolver 접점, 포맷별 실제 구조 판별 수준.
- Location null 허용, Resource와 Block 분리, 원본에서 확인하지 못한 좌표 생략.
- 기본 splitOnParentChange=true 및 명시 opt-out, token/overlap/structured 0/0·provenance·Parent 재구성.
- Document 단위 재생성·rechunk와 FLM CLOB JSON batch 저장. DB 관계·운영 migration은 변경하지 않는다.

## 9. 만들지 말아야 할 부분

- SECTION synthetic Block, BlockRole, ParsedBlock, BlockContent hierarchy 및 Page/Slide/Sheet/Message Location hierarchy.
- confidence, children, parent 객체, depth/rootBlockId/previousSibling/nextSibling 등 중복 공통 필드.
- Entity/Relation/Ontology/Embedding/Permission/Chunk token/LLM Summary를 Block 또는 parser metadata에 저장하는 구조.
- 기존 Layout와 Resolver를 중복하는 StructureAnalyzer SPI, 전체 문서 적재를 강제하는 기본 분석 경로.
- BlockMatcher/BlockDiff/DocumentDiff, cross-version matching·영구 semantic ID, Block 단위 incremental update.
- KnowledgeExtractor/KnowledgeStore/TypeDB/Neo4j adapter 및 미래 확장 API 구현.
- HWPX Heading 추측, 모든 Parser에 완벽한 hierarchy 강제, 원본에서 없는 좌표·style 생성, 원본 추출 엔진 전면 확장.
- 코어의 recursive deep freeze, 포맷 library 객체를 metadata로 노출, style/heading TextAttrs의 중복 저장.
- order normalization·무음 재정렬·재번호화, rechunk에서 parent 추론, DB/JPA/FK/CLOB 저장 정책 개편.

## 10. 영향받는 프로젝트/패키지/클래스

| 프로젝트 / 패키지 | 주요 클래스·경로 | 영향 |
|---|---|---|
| now-ncf-cmm / `com.nowone.ncf.dto` | BlockDTO.java, Blocks.java, BlockStructureCopyable.java | metadata·생성자·복사 계약 |
| now-ncf-parser / `com.nowone.ncf.parser.structure` | BlockHierarchyValidator, BlockHierarchyProcessor, DefaultBlockHierarchyResolver | order·metadata 보존·완료 계약 회귀 |
| now-ncf-parser / `layout`, `dto` | LayoutBlockMapper, DocumentLayoutAnalyzer, LayoutRegionPolicy, DefaultLayoutRegionPolicy, LayoutDTO | 기존 물리 관찰 정보 전달 |
| now-ncf-parser / `renderer.impl` | JsonDocumentRenderer | parent/metadata 출력, null storeRef |
| now-ncf-parser-default / 포맷별 패키지 | pdf/html/docx/hwpx/ppt/pptx/xls/xlsx/txt/json의 기존 BlockParser·Streaming 구현 | 원본 metadata와 동기·Streaming 좌표 |
| now-ncf-parser-default / 기타 경로 | doc/hwp/markdown/tika 및 공통 helper | 기존 생성자·계층·Streaming 계약 회귀 |
| now-ncf-chunker / `com.nowone.ncf.chunker.support` | ChunkAccumulator, ParentChunkContentBuilder | order·provenance 보존 |
| now-ncf-chunker-default / `com.nowone.ncf.chunk.impl` | DefaultDocumentChunker, DefaultStreamingChunker, ParentChildDocumentChunker, ParentChildStreamingChunker | session 순서·경계·동등성 |
| now-ncf-processing | 기존 processing/rechunk·Streaming 접점 | 소비자 컴파일 및 회귀, 계층 추론 신설 없음 |
| now-flm-service-default / `com.nowone.flm.service.ncf` | FlmBlockJsonCodec와 실제 JsonUtil writer 접점 | Gson→Jackson 3 legacy/new JSON |

실제 소스 루트는 `now-ncf/{모듈}/src/main/java/`, FLM codec은 `now-flm/now-flm-service-default/src/main/java/com/nowone/flm/service/ncf/FlmBlockJsonCodec.java`다. API 변경 영향은 해당 호출부 컴파일로 확인한다. 상세 수정 파일과 실행 증거는 각 구현 담당자가 소유한다.

## 11. 제안하는 최종 Block 구조

새 DTO가 아니라 **현재 구조를 확장하는 확정안**이다.

```text
FileItem (물리 원본 버전)
  → Document (논리 Aggregate)
    → Flat List<BlockDTO.Block>
      ├─ type / order
      ├─ blockId / parentBlockId
      ├─ 기존 타입별 payload
      ├─ 기존 Location (null 허용)
      └─ metadata (parser namespace별 JSON-safe 원본 snapshot)
        → 기존 Chunker → Chunk (검색용 파생 단위)
```

Block 공통 metadata default는 `Map.of()`이며 7개 record의 마지막 component는 `Map<String,Object> metadata`다. null은 빈 Map, 외곽 Map은 `Map.copyOf`로 처리한다. nested immutable snapshot은 Parser 책임이며 deep freeze는 만들지 않는다. 이전 canonical/편의 생성자는 전부 overload로 유지한다.

`parentBlockId`만이 직접 hierarchy이며 `order`는 독립적인 global reading order다. 코어는 `order>=0` 및 이전 성공 order보다 큰 값만 수용한다. `5,9,20`도 정상이다. 공식 Parser/FLM은 `0,1,2,...`를 생성·저장하며 코어에서 정규화하지 않는다.

Knowledge는 향후 이 IR을 소비하는 별도 의미 계층이다. 이 문서의 확장 설명은 Knowledge API 신설 승인이 아니다.

## 12. 구현 순서

| 단계 | 순서와 산출물 | 증거 담당 |
|---|---|---|
| 1 | 분석·baseline. 본 12섹션, 계획, 단계 1 보고 작성 | 문서 담당 / 별도 기준선 담당 |
| 2 | core. metadata·생성자·복사·ID/order 계약 | core 구현 담당 |
| 3 | structure+formats+renderer. 기존 Validator/SPI, 원본 metadata, JSON 출력 | structure / format 구현 담당 |
| 4 | codec+chunker. 실제 writer/reader, 네 청킹 경로 order/경계/provenance | codec / chunk 구현 담당 |
| 5 | integration+docs. 전체 파이프라인·수락 기준·실패 분류·후속 문서 | 상위 통합 담당자 |

진행 근거는 사용자 “모든 단계 승인 끝까지 완료” 지시다. 수행계획서를 먼저 작성하고 구현계획서로 구체화했으며, 기존 승인 범위는 계속 진행한다. Git 커밋/push/merge/close는 자동 수행하지 않고 별도 명시 요청을 요구한다.

### 기준선 및 검증 제한

- [별도 기준선 증거](task_m100_59_baseline.md): 작성 시작 시 대기 중이었으나 검토 중 결과 수신. 문서 담당자는 생성·실행하지 않았다. 별도 담당자의 실제 결과는 295개 실행·287개 통과·8개 실패, exit 1/BUILD FAILED다. chunker core와 FLM 테스트는 NO-SOURCE로 성공이 아니다. 최종 통합 판정은 대기 중이다.
- #58 역사적 실패 `6+1+1`을 현재 결과로 그대로 전재하지 않는다. 같은 분포의 현재 재현은 별도 #59 기준선의 실제 실행·XML·실패 식별자에 근거한다.
- 이번 담당 검증은 문서 참조경로·5단계·이슈 §28 수락 기준 누락 검토다. 코드 테스트 및 최종 통합 검증은 각 구현 담당자/상위 담당자에게 인계한다.
- 참고: [수행계획서](../plans/archives/task_m100_59.md), [구현계획서](../plans/archives/task_m100_59_impl.md), [단계 1 보고](../working/archives/task_m100_59_stage1.md).
