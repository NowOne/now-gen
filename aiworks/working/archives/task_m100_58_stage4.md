# 단계 완료 보고서 - Block 부모 계층 무결성 및 부모 기반 Chunk 생성 안정화 Stage 4

## 1. 기본 정보

| 항목 | 내용 |
|---|---|
| 이슈 / 마일스톤 표기 | #58 / m100 |
| 작업 브랜치 | local/task58 |
| 단계 | 4 — DOCX·Markdown 포함 관계와 포맷 회귀 |
| 대상 모듈 | now-ncf-parser-default |
| 작성일 | 2026-09-30 |
| 단계 3 커밋 | a4abc6ed1 — HTML 부모 계층 생성 안정화 |
| 상태 | 구현·검증·결과 승인 완료. 2026-09-30 단계 4 커밋·단계 5 진행 승인. |

## 2. 승인 및 진행 범위

- 작업지시자 승인에 따라 단계 3 소스·테스트·보고서와 관련 문서를 `a4abc6ed1`로 커밋했다.
- 커밋 후 작업 트리가 깨끗한 것을 확인하고 승인된 단계 4를 진행했다.
- DOCX Table 이미지, DOCX/Markdown 목록 계층, Markdown 합성 ID, DOC Heading 공통화를 수정했다.
- HWPX Table 이미지 경로는 기존에 직접 부모를 전달함을 확인했으며 소스를 변경하지 않았다.
- DOC/HWPX 신규 바이너리 fixture 생성이나 지원 범위 확대는 수행하지 않았다.
- Chunk·Embedding·저장 구조·JPA는 변경하지 않았다.
- 단계 결과 보고 시 단계 4는 미커밋 상태였으며, 이후 작업지시자가 단계 4 커밋을 승인했다. merge·push·GitHub 이슈 수정·종료는 수행하지 않았다.

## 3. 구현 내용

### 3.1 공통 Heading/List 상태 적용

`HeadingBlockHierarchy`의 자체 Heading map 계산을 단계 1의 `BlockHierarchyState`로 교체했다. 기존 클래스가 제공하던 다음 계약은 유지한다.

- Parser가 제공한 `blockId`와 명시적 `parentBlockId`를 보존한다.
- ID가 없을 때 포맷별 prefix와 order로 합성한다.
- 전체 Tree를 만들거나 본문을 보관하지 않는다.

추가로 다음 공통 정책을 적용한다.

- 연속 목록의 하위 level은 가장 가까운 상위 level 목록 항목을 직접 부모로 갖는다.
- 같은 level 형제와 목록이 아닌 Block 이후의 새 목록은 과거 목록 항목을 부모로 재사용하지 않는다.
- TITLE/HEADING/PAGE_BREAK/SECTION_BREAK 상태는 core 정책과 동일하다.
- 최대 Heading/List level과 관계 검증은 core limit·validator에서 계속 수행한다.

DOCX Standard와 Markdown Standard가 이 상태 객체를 사용한다. Legacy DOC의 별도 Heading map도 같은 객체로 대체하여 Heading 계산 중복을 제거했다.

### 3.2 DOCX Standard Table 이미지 직접 부모

DOCX Table Block을 먼저 생성한 뒤 해당 ID를 Table Cell 이미지 생성 경로에 전달한다.

- Table 내부 이미지의 `parentBlockId`는 `docx-table-{bodyIndex}`다.
- 문단 이미지는 Table 부모를 받지 않으며 기존 Section fallback을 유지한다.
- Flat 순서는 기존과 같이 TABLE → IMAGE다.
- 이미지 ID는 기존 Standard 형식 `docx-table-{bodyIndex}-img-{imageIndex}`를 유지한다.
- 이미지 본문 데이터, storeRef, 크기, alt, resourceId, 위치 정보는 기존 경로를 유지한다.

### 3.3 DOCX native Streaming Table 이미지 수집

기존 `readTableCell()`은 `docPr`와 `blip`를 읽지 않아 Cell 내부 그림 목록이 항상 비었다. 다음을 보완했다.

- `docPr`의 name/descr과 `blip`의 embed 관계 ID를 `Picture`로 수집한다.
- Table Block ID를 이미지의 직접 부모로 전달한다.
- 그림별 ID를 order 기반이 아니라 Standard와 같은 container별 image index 기반으로 생성한다.
- 관계나 ZIP entry가 없어 방출되지 않는 그림도 index를 소비하여 다음 그림의 ID가 원본 순서를 반영한다.
- Cell의 `w:t`에서 `getElementText()`가 소비한 종료 element만큼 depth를 감소시켜 Cell 이후 XML을 잘못 소비하지 않는다.

생성한 실제 DOCX fixture에서 Table 이미지 다음의 목록과 문단까지 모두 방출됨을 확인했다.

### 3.4 Markdown Standard/Streaming 정합

Markdown Standard의 수동 Heading-only 후처리를 공통 상태로 대체했다. Streaming은 기존 core resolver가 부모를 계산하되 생성 시점에 `markdown-block-{order}` ID를 명시한다.

- Standard/Streaming의 HEADING/LIST/PARAGRAPH/SECTION_BREAK ID prefix가 일치한다.
- Heading 직속 목록, 중첩 목록, 목록 이후 Paragraph, SECTION_BREAK 이후 Root를 동일하게 계산한다.
- 별도 Root 목록이 이전 목록 항목을 부모로 재사용하지 않는다.
- 동일 입력의 전체 Block record 목록이 Standard/Streaming에서 일치한다.
- Parser가 이미 제공한 ID는 공통 helper에서 변경하지 않는다.

Markdown parser가 별도 AST 없이 line 기반으로 처리하는 기존 한계는 유지한다. 목록 marker가 없는 들여쓴 연속 줄은 LIST가 아닌 Paragraph로 처리한다.

### 3.5 DOC/HWPX 영향 확인

- Legacy DOC의 Heading/본문/Table 부모 계산은 공통 상태 객체로 단순화했다.
- DOC 그림은 문서 끝에 일괄 추가하는 기존 추출 방식과 fallback 부모 정책을 유지했다.
- HWPX Standard/Streaming은 이미 Table ID를 이미지의 직접 부모로 전달한다.
- HWPX 중첩 Table의 이미지는 현재 외부 Table 부모로 평탄화하는 기존 정책이며, 이번 단계에서 새 지원으로 확대하지 않았다.
- DOC/HWPX 전용 신규 fixture가 없어 runtime 동등성 완료로 주장하지 않는다. 전체 모듈 컴파일과 기존 테스트 범위에서 신규 회귀가 없음을 확인했다.

## 4. 관련 파일

| 파일 | 변경 |
|---|---|
| `parser/support/HeadingBlockHierarchy.java` | 자체 Heading map을 공통 Heading/List/Break 상태로 교체 |
| `parser/doc/DocBlockParser.java` | Legacy DOC Heading 중복 계산 제거·공통 helper 적용 |
| `parser/docx/DocxBlockParser.java` | Table 이미지에 직접 Table 부모 전달 |
| `parser/docx/DocxStreamingDocumentParser.java` | Cell 그림 관계 수집·직접 부모·ID·XML depth 보완 |
| `parser/markdown/MarkdownBlockParser.java` | Standard의 공통 계층 상태 적용 |
| `parser/markdown/MarkdownStreamingDocumentParser.java` | 포맷별 합성 ID를 Standard와 통일 |
| `parser/docx/DocxBlockHierarchyTest.java` | 실제 생성 DOCX의 목록 경계·Table 이미지·후속 내용 검증 신규 |
| `parser/markdown/MarkdownBlockHierarchyTest.java` | 목록/Heading/Break와 Standard/Streaming 전체 Block 동등성 검증 신규 |

## 5. 검증 결과

### 5.1 단계 4 지정 테스트

```bash
./gradlew :now-ncf:now-ncf-parser-default:test \
  --tests '*BlockHierarchyTest' \
  --tests '*HtmlHierarchyStreamingTest' \
  --console=plain
```

결과: **BUILD SUCCESSFUL. 38개 테스트 통과, 실패·오류·skip 없음.**

| 테스트 | 실행 | 실패 |
|---|---:|---:|
| 기존 HtmlHierarchyStreamingTest | 35 | 0 |
| 신규 DocxBlockHierarchyTest | 1 | 0 |
| 신규 MarkdownBlockHierarchyTest | 2 | 0 |
| 합계 | 38 | 0 |

DOCX fixture는 TITLE → HEADING → level 0 LIST → level 1 LIST → TABLE → IMAGE → 새 level 1 LIST → PARAGRAPH 순서다. 다음을 검증했다.

- 첫 하위 목록은 바로 앞 상위 목록의 자식이다.
- Table은 목록 범위를 끝내고 Heading의 자식이다.
- Table 이미지는 Table의 직접 자식이며 Standard/Streaming ID와 Flat 위치가 같다.
- Table 뒤 level 1 목록은 이전 목록이 아니라 Heading으로 fallback한다.
- 이미지 Cell 뒤의 문단까지 유실 없이 방출한다.
- Table row/cell 본문과 image resourceId를 양 경로에서 보존한다.

Markdown은 타입·order·ID·parent·본문·attributes·Table 구조·위치를 포함한 전체 Block record 동등성을 검증했다.

### 5.2 전체 parser-default 빌드

```bash
./gradlew :now-ncf:now-ncf-parser-default:build --console=plain
```

결과: **BUILD FAILED. 전체 108개 중 102개 통과, 기존 실패 6개, 오류·skip 없음.** jar·sourcesJar·assemble은 완료됐지만 test 실패로 전체 build는 통과하지 않았다.

| 실패 테스트 | 선행 기준선 비교 |
|---|---|
| DocxDocumentParserTest — 문단·표 교차 문서의 body 순서 | 기존과 동일한 표 셀 기대값 불일치 (`:175`) |
| DocxDocumentParserTest — 실제 docs/test.docx 파싱 | 기존과 동일한 Block 수 기대값 불일치 (`:434`) |
| DocxDocumentParserTest — Core/Custom 메타데이터 | 기존과 동일한 Instant/epoch-millis 기대값 불일치 (`:85`) |
| PdfGoldenCorpusTest — 9페이지 의미 Block | 기존과 동일한 Heading 기대값 누락 (`:113`) |
| PdfGoldenCorpusTest — Heading/List Quality Gate | 기존과 동일한 품질 기준 미달 (`:127`) |
| PdfTextNormalizerTest — restoresBrokenTocLeader | 기존과 동일한 목차 점선 정규화 기대값 불일치 (`:14`) |

단계 3의 105개에 신규 테스트 3개가 추가됐다. 실패 이름·위치·원인은 기존 6건과 같고 신규 계층 테스트 실패는 없다. 기존 DOCX 실패 3건을 이번 계층 수정 완료로 잘못 기록하지 않는다.

### 5.3 정적 확인 및 그래프

- `git diff --check`: 통과.
- `graphify update .`: 완료. 3,202개 파일을 처리하여 48,931개 노드·93,048개 관계·4,345개 커뮤니티의 `graph.json`과 `GRAPH_REPORT.md`를 갱신했다.
- 기존 필수 label 누락 등 225건 추출 경고가 남아 있다. 전체 노드 수가 HTML 시각화 한도 5,000개를 초과하여 `graph.html` 생성은 생략됐다.
- 결과 보고 시 단계 4 커밋·merge·push·이슈 종료는 수행하지 않았다. 이후 단계 4 커밋과 단계 5 진행만 승인받았다.

## 6. 확인된 한계

1. **DOCX 목록 종류:** native Streaming은 document.xml의 numPr/ilvl을 사용하지만 numbering.xml의 numFmt까지 읽지 않아 목록 종류를 NUMBERED로 표현한다. 이번 단계의 직접 부모와 level 계산에는 영향이 없으며 BULLET/NUMBERED 완전 동등성을 새로 주장하지 않는다.
2. **DOCX 중첩 Table:** 현재 Streaming Table reader는 중첩 Table을 독립 Block 계층으로 모델링하지 않는다. 지원 완료로 기록하지 않는다.
3. **Legacy DOC 그림 위치:** HWPF 그림은 기존처럼 본문 위치가 아니라 문서 끝에 일괄 추가된다. 이번 단계는 Heading 계산 중복 제거만 수행했다.
4. **HWPX runtime fixture:** Table 이미지의 직접 부모 전달 코드를 정적으로 확인했지만 신규 바이너리 fixture 동등성 테스트는 없다.
5. **Markdown 연속 본문:** marker가 없는 들여쓴 줄을 상위 목록 항목의 continuation으로 모델링하지 않는다.
6. **전체 이슈 범위:** 아직 Chunk 이미지 NPE와 부모 변경 경계의 Chunk 회귀는 단계 5 대상이다.

## 7. 다음 단계 및 승인 요청

- 2026-09-30 작업지시자가 단계 4 결과와 소스·테스트·보고서 및 관련 작업 문서 커밋을 승인했다.
- 단계 4를 커밋한 뒤 승인된 단계 5: **부모 기반 Chunk 분할·이미지 NPE 보완**을 진행한다.
- 단계 5 이후의 구현·커밋·이슈 종료에는 별도 승인이 필요하다.
