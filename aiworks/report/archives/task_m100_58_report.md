# 최종 결과보고서 - Block 부모 계층 무결성 및 부모 기반 Chunk 생성 안정화

## 1. 작업 결과

| 항목 | 내용 |
|---|---|
| 이슈 | #58 |
| 마일스톤 표기 | m100 |
| 브랜치 | local/task58 |
| 범위 | Parse → Block → Chunk |
| 작성일 | 2026-09-30 |
| 상태 | 구현·단계별 검증·통합 검증·문서화·그래프 갱신 완료. 최종 결과 및 커밋 승인 완료 |

`BlockDTO.Block.parentBlockId` 도입 이후 Parser 계층 생성, 문서 완료 검증, Chunk 구조 경계를 안정화했다. CLOB JSON 저장 구조를 유지하고 JPA 관계, DB FK, Embedding/Vector/Retrieval/RAG는 추가하지 않았다.

## 2. 단계별 커밋과 결과

| 단계 | 커밋 | 주요 결과 |
|---|---|---|
| 1 | `05b2487c4` | 관계 limit/state/validator와 공통 Heading/List/Break 정책 |
| 2 | `d911ffa2a` | 정상 완료 검증, Streaming 오류·취소 계약, 사용자 Block 복사 SPI |
| 3 | `a4abc6ed1` | HTML 빈 Heading, 중첩 List, Table 이미지 전방 부모, callback 오류 |
| 4 | `47325b718` | DOCX Table 이미지, DOCX/Markdown 목록 및 동기·Streaming ID 정합 |
| 5 | `da11c3c0d` | Chunk 부모 경계·overlap, null-storeRef 이미지, provenance 동등성 |
| 6 | 커밋 승인 | Parse → Block → Chunk 통합 테스트, 매뉴얼, 최종 검증·보고 |

## 3. 최종 계약

### Block 관계

- 물리 구조는 Flat `List<Block>`이며 논리 관계는 `blockId`/`parentBlockId`다.
- Root 깊이 0, 최대 깊이 64, Heading 최대 32, List 최대 63이다.
- 전방 부모 참조를 허용하되 정상 문서 완료 전에 존재·순환·깊이를 검증한다.
- Parser가 지정한 부모를 Resolver가 덮어쓰지 않는다.
- PAGE_BREAK는 Heading/TITLE을 유지하고 List를 끝낸다.
- SECTION_BREAK는 Heading/List를 끝내고 TITLE fallback을 유지한다.

### 직접 포함 관계

- 실제 생성된 상위 List item이 하위 item의 직접 부모다.
- Table 내부 Image는 Table Block의 직접 자식이다.
- 빈 Heading/List item에 가짜 부모 ID를 만들지 않는다.
- HTML Table 이미지의 기존 선행 Flat 순서는 전방 참조로 유지한다.

### 완료·오류

- Standard는 accept가 정상 완료된 뒤에만 최종 관계를 검증한다.
- Streaming은 `DocumentCompleted` 전에 최종 관계를 검증한다.
- 실패·취소에서 미완성 관계 검증이 최초 오류를 대체하지 않는다.
- Streaming 전체 문서 rollback은 제공하지 않는다.

### 사용자 Block과 JSON

- 불투명 사용자 Block은 payload를 그대로 유지한다.
- 구조 복사가 필요하면 `BlockStructureCopyable`을 명시적으로 구현한다.
- 여러 Block을 한 CLOB JSON에 저장하는 기존 구조를 유지한다.
- 부모 있는 JSON은 검증 후 rechunk 가능하다.
- 부모 없는 구버전 JSON은 단순 rechunk로 부모를 새로 만들지 않는다.

### Chunk

- 표준 경로는 항상 `splitOnParentChange=true`를 사용한다.
- 구조 경계는 token overlap보다 강하며 이전 Section overlap을 초기화한다.
- 같은 Section의 정상 token overlap, Table header, 반복 IMAGE는 유지한다.
- null storeRef 이미지는 contentType만 생략하고 placeholder와 나머지 메타를 보존한다.
- Block `parentBlockId`와 CHILD Chunk `parentIndex`는 별도 관계다.
- `metadata.parentBlockIds`는 선택적 진단 정보이며 본문·저장·재생성의 전제가 아니다.

## 4. 수락 기준별 증거

| # | 수락 기준 | 결과 및 증거 |
|---:|---|---|
| 1 | 빈 HTML Heading 고아 방지 | `HtmlHierarchyStreamingTest` Standard/Streaming 통과 |
| 2 | 중복·자기참조·순환·없는 부모 검출 | parser structure validator/completion 테스트 통과 |
| 3 | 저장 배치 밖 정상 부모 허용 | 전방 참조 완료 검증 테스트 통과 |
| 4 | 깊이·Heading 상한과 전방 참조 | limit/validator 및 HTML Table 이미지 테스트·매뉴얼 반영 |
| 5 | 중첩 List·Table 이미지 직접 부모 | HTML/DOCX/Markdown 계층 테스트 통과 |
| 6 | Flat 순서·본문·타입·위치·provenance 보존 | 포맷 동등성·ChunkConsistency 테스트 통과 |
| 7 | 사용자 Block 확장 계약 | `CustomBlockHierarchyTest`, `BlocksTest` 통과 |
| 8 | 부모 기반 Chunk와 overlap 차단 | `ParentBlockHierarchyChunkingTest` 통과 |
| 9 | Chunk 본문·참조 정합 | `ChunkAccumulatorTest`, `ChunkConsistencyTest`, structured preservation 통과 |
| 10 | 동기/Streaming 동등성·실패 계약 | 포맷 계층 테스트, processing 통합 3개, completion 테스트 통과 |
| 11 | 저장 참조 없는 이미지 | 이미지 NPE 19건 해소, null-storeRef 직접 테스트 통과 |
| 12 | 신규 회귀와 기존 실패 분리 | 단계 3~6 보고서 및 아래 최종 검증표 |

## 5. 최종 검증 요약

| 모듈 | 결과 |
|---|---|
| now-ncf-cmm | 11/11 통과, build 성공 |
| now-ncf-parser | 92/92 통과, build 성공 |
| now-ncf-chunker | 테스트 NO-SOURCE, build 성공 |
| now-ncf-parser-default | 108개 중 102개 통과, 기존 DOCX/PDF 6개 실패 |
| now-ncf-chunker-default | 71개 중 70개 통과, 기존 chunker name 1개 실패 |
| now-ncf-processing | 13개 중 12개 통과, 기존 상대경로 fixture 1개 실패 |
| 신규 Parse → Block → Chunk 통합 | HTML/DOCX/Markdown 3/3 통과 |

전체 build가 모두 성공한 것으로 기록하지 않는다. parser-default, chunker-default, processing은 위의 무관 실패 때문에 build/test가 실패했다.

## 6. 변경된 주요 영역

- `now-ncf-cmm`: Block 구조 복사 SPI와 JSON 호환 테스트
- `now-ncf-parser`: 관계 state/limit/validator/resolver와 완료 lifecycle
- `now-ncf-parser-default`: HTML/DOCX/Markdown/DOC 계층 생성
- `now-ncf-chunker`: 부모 경계와 이미지 직렬화
- `now-ncf-chunker-default`: 계층·동등성·provenance 테스트
- `now-ncf-processing`: HTML/DOCX/Markdown 전체 통합 테스트
- `docs/manual/content-flow`: Parser/Chunker 관계·저장·제한 계약

## 7. 제외 및 잔여 한계

- JPA 관계, Lazy Loading, N+1, Cascade, DB FK, CLOB row 구조 변경 없음
- Chunk parentBlockIds 영속/조회 기능 없음
- Embedding/Vector/Retrieval/RAG 없음
- 신규 포맷·Parser 엔진 교체 없음
- 중첩 Table 완전 지원 아님
- DOCX numbering.xml numFmt 완전 해석 아님
- Streaming 전체 문서 rollback 없음
- 운영 데이터 마이그레이션 없음

## 8. 승인 및 후속 조치

- 2026-09-30 단계 6 및 최종 결과 커밋을 승인받았다.
- merge·push·squash·GitHub issue close는 수행하지 않았다.
- 이슈 종료는 작업지시자의 별도 승인 후에만 수행한다.
