# #59 단계 3 검증 보고 — 구조 검증·포맷 metadata·JSON 렌더러

## 1. 승인·범위·현재 판정

| 항목 | 내용 |
|---|---|
| 이슈 / 마일스톤 | #59 / m100 |
| 작성일 | 2026-10-01 |
| 작업 브랜치 | 작업지시자가 확인한 `local/task59`. 이 검증 담당자는 Git 조회도 실행하지 않음 |
| 계획 | [구현 계획서](../../plans/archives/task_m100_59_impl.md) 단계 3 |
| 기준선 | [구현 전 기준선](../../tech/task_m100_59_baseline.md): parser-default 108개 / 실패 6개 |
| 실행 전제 | Office 및 PDF/HTML/text writer가 모두 종료·reconcile되었으며 동일 모듈 active writer 없음 |
| 담당 범위 | parser-default의 #59 변경·신규 Java 파일 한정 포맷, focused/전체 테스트, 신규 fixture schema 교정 및 승인된 B1/N1 수정, 본 보고서 |
| 수정 금지 준수 | 공유 support/cmm/parser core/chunker/build.gradle, 기존 golden/fixture 기대값, Git 및 graphify를 수정·실행하지 않음 |
| 판정 | **B1/N1 수정·직접 검증 완료. 최신 신규 포맷 23개 전부 통과. 전체 parser-default는 기존 6개 실패로 BUILD FAILED. parent 최종 gate 대기** |

- 첫 focused 실행과 두 번째 실행은 각각 신규 HWPX fixture 1개 실패로 종료했다. 실패 및 교정 이력은 아래에 모두 기록한다.
- 최초 검증에서는 신규 ZIP fixture의 container qualified name 및 package media type만 교정했다. 이후 독립 oracle 리뷰의 B1/N1에 대해 승인된 HTML source path 안전 처리와 PPTX 명시적 FOOTER mapping을 수정했다. 기존 payload/구조 정책과 기존 golden/fixture 기대값은 변경하지 않았다.
- 최초 최종 focused는 **11개 클래스 / 19개 테스트 / failures 0 / errors 0 / skipped 0**이었다. B1/N1 수정 후 지정된 HTML+PPTX focused는 **2개 클래스 / 7개 테스트 / failures 0 / errors 0 / skipped 0**이다.
- **최신 전체 실행은 27개 XML / 131개 테스트 / 통과 125 / failures 6 / errors 0 / skipped 0**이다. 11개 metadata 클래스의 신규 **23개**가 모두 통과했고, 기존 108개는 통과 102 / 실패 6으로 기준선과 동일하다.
- 작업지시자가 독립 oracle 리뷰의 parent reconcile 완료를 전달했다. 해당 리뷰 지적의 수정·직접 검증 근거는 §8에 기록한다. 최종 통합 판정은 parent 책임이며 현재 fixture 통과를 미검증 포맷·입력 전체의 정확성 보장으로 확대하지 않는다.

## 2. 선행 core·structure 검증 참조

이 담당자는 core/parser 테스트를 다시 실행하지 않았다. 작업지시자가 유효하다고 전달한 선행 증거와 현재 XML을 읽기 전용으로 재집계했다.

| 범위 | 기존 | 신규 | 전체 | failures / errors / skipped | 근거 |
|---|---:|---:|---:|---|---|
| core / now-ncf-cmm | 11 | 67 | **78** | **0 / 0 / 0** | [단계 2 보고서](task_m100_59_stage2.md), XML 2개 |
| structure·renderer / now-ncf-parser | 92 | 45 | **137** | **0 / 0 / 0** | 기존 XML 11개, 작업지시자의 structure 완료 증거 |
| format / now-ncf-parser-default | 108 | 23 | **131** | **6 / 0 / 0** | B1/N1 수정 후 최신 전체 실행 XML 27개 |

parser 신규 45개는 `BlockOrderValidationTest` 19개, `ParserMetadataPreservationTest` 6개, `JsonDocumentRendererTest` 20개다. 비음수·유일·증가 order, sparse/nonzero 정상 입력, metadata 구조 복사 및 JSON parent/metadata/null storeRef 계약의 선행 증거로 참조한다.

- core XML timestamp: `2026-10-01T14:01:40.440Z`~`14:01:40.854Z`.
- parser XML timestamp: `2026-10-01T14:21:08.273Z`~`14:21:09.418Z`.
- 재집계 로그: `build/task_m100_59_stage3_reference_xml.log`, 집계 명령 **exit 0**.
- XML 위치: `now-ncf/now-ncf-cmm/build/test-results/test/`, `now-ncf/now-ncf-parser/build/test-results/test/`.
- parser-default 실행의 의존 모듈 `compileJava UP-TO-DATE` 표시는 위 core/parser 테스트 재실행 성공의 증거가 아니다.

## 3. 변경 파일 한정 Spotless/Palantir

저장소의 기존 `palantirJavaFormat('2.100.0')`, unused import 제거, trailing whitespace/newline 설정을 사용했다. Git 기반 파일 목록이나 전체 모듈 target을 쓰지 않고, 종료된 writer의 변경·신규 파일 **37개를 명시적으로 지정**했다. 신규/untracked Java도 포함한다.

임시 init script: `C:\Users\nowone\AppData\Local\Temp\opencode\SpotlessPalantir59.gradle`. `projectsEvaluated`에서 해당 프로젝트 Java target만 교체하며 저장소 build.gradle은 변경하지 않는다. 로그에 37개 전체 target을 출력했다.

### main 25개

경로 접두어: `now-ncf/now-ncf-parser-default/src/main/java/com/nowone/ncf/parser/`.

- `doc/DocBlockParser.java`
- `docx/DocxBlockParser.java`, `docx/DocxStreamingDocumentParser.java`
- `hwpx/HwpxBlockParser.java`, `hwpx/HwpxStreamingDocumentParser.java`, `hwpx/HwpxSourceCoordinates.java`
- `ppt/PptBlockParser.java`
- `pptx/PptxBlockParser.java`, `pptx/PptxStreamingDocumentParser.java`, `pptx/PptxShapeMetadata.java`
- `xls/XlsBlockParser.java`, `xls/XlsStreamingDocumentParser.java`
- `xlsx/XlsxBlockParser.java`, `xlsx/XlsxStreamingDocumentParser.java`
- `pdf/PdfBlockParser.java`, `pdf/PdfSemanticTextAnalyzer.java`
- `html/HtmlParserCallback.java`, `html/HtmlParserEngine.java`, `html/HtmlStreamingDocumentParser.java`
- `txt/TxtBlockParser.java`, `txt/TxtStreamingDocumentParser.java`
- `json/JsonBlockParser.java`, `json/JsonlStreamingDocumentParser.java`
- `markdown/MarkdownBlockParser.java`, `markdown/MarkdownStreamingDocumentParser.java`

### test 12개

경로 접두어: `now-ncf/now-ncf-parser-default/src/test/java/com/nowone/ncf/parser/`.

- 아래 §5의 11개 `*CanonicalIrMetadataTest.java`.
- `docx/OfficeCanonicalIrMetadataTestSupport.java`.

기존 `DocxDocumentParserTest`, `PdfGoldenCorpusTest`, `PdfTextNormalizerTest` 및 기존 fixture/리소스는 포맷 target에도 포함하지 않았다. 교정 후 동일 37개 target으로 포맷을 다시 실행했다.

## 4. 최초 검증 실행 명령·exit·증거 — 이력 보존

작업 디렉터리: `D:\now_works\now-msa`. Java: Temurin `25.0.3+9-LTS`, JAVA_HOME `D:\project\java\jdk25`. Wrapper: 기존 Gradle 9.1.0. 모든 실행은 직렬이다. 저장 부모 디렉터리는 `Test-Path`로 존재를 확인했다.

```powershell
# 포맷: 최초 실행 및 fixture 교정 후 재실행에 동일 명령 사용
.\gradlew.bat :now-ncf:now-ncf-parser-default:spotlessJavaApply --init-script "C:\Users\nowone\AppData\Local\Temp\opencode\SpotlessPalantir59.gradle" --console=plain

# focused: fixture 교정 전/중간/후 총 3회
.\gradlew.bat :now-ncf:now-ncf-parser-default:test --tests '*CanonicalIrMetadataTest' --console=plain

# 전체: 최종 focused 통과 후 1회
.\gradlew.bat :now-ncf:now-ncf-parser-default:test --console=plain
```

각 Gradle 호출에 `2>&1 | Tee-Object -FilePath <아래 로그>`를 붙였다. 파이프라인 직후 `$code=$LASTEXITCODE`를 보존하고 exit marker를 터미널에 출력한 뒤 `exit $code`로 실패 코드를 전달했다. exit marker는 로그 파일 내부가 아니라 해당 터미널 실행 출력에 있다.

| 순서 | 실행 | 실제 exit / Gradle 결과 | XML tests / failures / errors / skipped | 로그 (`build/` 하위) |
|---|---|---|---|---|
| 1 | 변경 37개 한정 포맷 | **0 / BUILD SUCCESSFUL, 10s** | 해당 없음 | `task_m100_59_stage3_format.log` |
| 2 | focused 1 | **1 / BUILD FAILED, 29s** | **19 / 1 / 0 / 0** | `task_m100_59_stage3_focused_1.log` |
| 3 | container/manifest XML 교정 후 focused 2 | **1 / BUILD FAILED, 16s** | **19 / 1 / 0 / 0** | `task_m100_59_stage3_focused_2.log` |
| 4 | package media type 교정 후 동일 target 재포맷 | **0 / BUILD SUCCESSFUL, 21s** | 해당 없음 | `task_m100_59_stage3_format_after_fix.log` |
| 5 | focused 3 | **0 / BUILD SUCCESSFUL, 26s** | **19 / 0 / 0 / 0** | `task_m100_59_stage3_focused_3.log` |
| 6 | 전체 | **1 / BUILD FAILED, 1m 36s** | **127 / 6 / 0 / 0** | `task_m100_59_stage3_whole.log` |

focused 1에서 운영·테스트 소스 `compileJava`/`compileTestJava`는 실제 실행 및 성공했다. 컴파일 오류는 없었다. 최종 focused의 test task도 실제 실행되었으며 UP-TO-DATE/SKIPPED가 아니다. 전체 실행도 test task가 실제 실행되었다.

### 신규 fixture 교정 이력

실패 식별자: `com.nowone.ncf.parser.hwpx.HwpxCanonicalIrMetadataTest.oneBasedSourceParagraphsIncludeSkippedEmptyParagraphsAndResetPerSectionInBothPaths()`.

1. focused 1: `DocumentParseException` → `XMLFileReader.endElement()` NPE. 신규 container의 기본 namespace 표현은 hwpxlib 1.0.9의 `ocf:rootfiles`/`ocf:rootfile` qualified-name 처리와 맞지 않았다.
2. `HwpxCanonicalIrMetadataTest.java`의 신규 ZIP fixture에 `ocf:` container/rootfiles/rootfile 및 `odf:` manifest/file-entry 표현을 적용했다. production 코드는 수정하지 않았다.
3. focused 2: container 처리를 통과한 뒤 `HWPXReader.packagedFiles()`에서 `ContentHPFFile.manifest()` null NPE. 신규 rootfile media type `application/oebps-package+xml` 때문에 HWPX package 선택이 되지 않았다.
4. 신규 rootfile의 media type을 **`application/hwpml-package+xml`**로 교정했다. 기존 기대 indices/order/ID/parent/content assertion은 그대로 두었다.
5. focused 3 및 전체 실행에서 HWPX 테스트가 모두 통과했다. 두 NPE는 Gradle XML에서 **failure**로 기록되므로 errors로 재분류하지 않는다.

로컬 캐시 dependency를 `javap`로 진단했다. 최초 호출의 존재하지 않는 `ElementNames` class 조회는 exit 1, 이후 실제 reader class 조회는 성공했다. `jar tf | rg ...` 진단은 이 환경의 `rg` 명령 부재로 실패하여 Python ZIP entry 목록 진단으로 대체했다. 이는 Gradle 테스트 실패나 production 수정으로 집계하지 않는다. 외부 연구·dependency 변경은 없었다.

### XML 집계·경로·덮어쓰기 주의

- `python -X utf8 -c ...`로 `TEST-*.xml`을 ElementTree로 읽어 suite 개수, tests/failures/errors/skipped, testcase 실패명·stack을 집계했다. **각 집계 exit 0**.
- 최초/중간/final focused 집계 로그: `build/task_m100_59_stage3_focused_1_xml.log`, `_focused_2_xml.log`, `_focused_3_xml.log`.
- 최초 전체 집계 로그: `build/task_m100_59_stage3_whole_xml.log`.
- 최초 최종 focused suite timestamp: `2026-10-01T14:40:52.906Z`~`14:40:59.425Z`.
- 최초 전체 suite timestamp: `2026-10-01T14:41:44.797Z`~`14:43:11.380Z`.
- 현재 XML: `now-ncf/now-ncf-parser-default/build/test-results/test/`의 **§8 최신 전체 실행 27개 XML**. 최초/focused XML은 후속 실행으로 덮어써졌으며, 이전 결과는 위 실행·집계 로그와 본 보고서로 구분한다.
- 현재 HTML: `now-ncf/now-ncf-parser-default/build/reports/tests/test/index.html`.
- 일부 터미널/Tee 한국어 출력은 깨져 보인다. 정확한 기존 실패 이름과 셀 값은 전용 Read 도구로 UTF-8 XML 원문을 확인했다. 콘솔 표시 문제로 실패명을 바꾸거나 테스트를 재실행하지 않았다.
- native-access/deprecation 경고와 deprecated POI API 컴파일 note는 비차단이며 별도 수정하지 않았다.

## 5. 11개 포맷 테스트의 직접 기대값·metadata·위치

모든 클래스 접두어는 `com.nowone.ncf.parser.`다. 최신 전체 실행에서 아래 23개가 모두 통과했다. 최초 focused 19개와 B1/N1 HTML+PPTX focused 7개도 각각 통과했다. fixture는 신규 동적 메모리 문서/문자열이며, 기존 golden corpus를 새 기대값으로 바꾸지 않았다.

| 클래스 | tests | 정확한 key·인덱스/좌표 의미 | 직접 기대값 및 경로 비교 |
|---|---:|---|---|
| `docx.DocxCanonicalIrMetadataTest` | 1 | `docx.bodyIndex`: 표를 포함한 **0-based body element** 순번. 이미지에는 소속 문단/표의 순번. Location은 기존 section 1-based 유지 | `[0,1,1,2,2,3]`, 기존 `docx-p-*`/`docx-table-*` ID, 표 이미지의 직접 table parent, Heading 속성·Cell·After table·order `0..5` 확인. sync/native metadata·ID·parent·location 동등 |
| `hwpx.HwpxCanonicalIrMetadataTest` | 1 | `hwpx.sectionIndex`, `hwpx.paragraphIndex`: 기존 parser의 **1-based section/section별 최상위 문단** 순번. XML id나 section 파일명 suffix가 아님 | `(1,1),(1,3),(1,3),(1,3),(2,1)`. 빈 문단 순번 유지, 표 전후 text·표가 같은 source paragraph 공유, Cell 별도 Block 없음. `hwpx-s*-p*-b*` ID·Location section·order `0..4` 및 전체 record sync/native 동등. style `1`을 Heading으로 추측하지 않음 |
| `pptx.PptxCanonicalIrMetadataTest` | 2 | `pptx.shapeId`: 실제 source shape ID. `pptx.placeholderType`: POI enum 이름 문자열; native XML의 확실한 대응만 보존. Location slide는 기존 1-based | 두 slide의 shape IDs `[2,3,4,5,2,3]`, 실제 `TITLE`/`CENTERED_TITLE`, table/image metadata, slide `[1,1,1,1,2,2]`, global order `0..5`, title parent reset 및 Cell payload 확인. 명시적 `ftr` fixture는 shapeId=2/placeholderType=`FOOTER`, Location slide 1, PARAGRAPH/root/order 0 직접 검증. 기존 sync/native ID 이름 차이는 유지 |
| `xlsx.XlsxCanonicalIrMetadataTest` | 2 | `xlsx.sheetIndex`: **0-based workbook sheet**. `xlsx.range`: 불변 Map의 `rowStart,rowEnd,columnStart,columnEnd`, **0-based inclusive nonblank formatted data bounds**. sync는 sheet 범위, native는 해당 row 범위 | First의 B3/D5 → `(rows 2..4, columns 1..3)`, Second의 C2 → `(1..1,2..2)`. 빈 row/셀/padding/drawing anchor 제외, 빈 sheet range 생략. native Location rowNo는 기존 **1-based** `[3,5,9,2]` 유지. row range 합집합과 sync sheet range 비교. 이미지 이후 기존 `xlsx-sheet-3` ID를 rename하지 않고 sheetIndex는 1 유지 |
| `ppt.PptCanonicalIrMetadataTest` | 1 | `ppt.shapeId`: HSLF의 실제 ID. Location slide 1-based 유지 | 두 slide의 fixture source ID, `ppt-s*-sh*` ID, 본문·global order 및 NONE adapter의 전체 record 동등 확인. 실제 placeholder를 확보하지 못한 경로에서는 생략 |
| `xls.XlsCanonicalIrMetadataTest` | 1 | `xls.sheetIndex`, `xls.range`: XLSX와 같은 **0-based sheet 및 inclusive nonblank formatted bounds**. BIFF native는 row 범위 | First B3/D5, Second C2의 sheet/row bounds 직접 기대값, `xls-sheet-*`와 기존 `First:row:3` 등 native ID, root parent null, row payload·global order 확인 |
| `pdf.PdfCanonicalIrMetadataTest` | 3 | `pdf.fontSize`, `pdf.bold`: source TextLine 관찰 순서의 불변 List. `pdf.boundingBox`: text는 `x,y,width,height`, table/image는 `left,top,right,bottom` Map의 List. Location page 기존 1-based | synthetic page 3의 `[18]`, `[10,11]` font size 및 bold/bounds, 구조 복사 후 동일 metadata·ID/parent/content 확인. table `(40,150,200,250)`, image `(10,20,130,100)` bounds와 payload/order 확인. 실제 PDF page 1의 x=40, y=50/90, font 18/10·bold true/false 및 sync/native 전체 record 동등 |
| `html.HtmlCanonicalIrMetadataTest` | 5 | `html.tagName`: ParserDelegator가 제공한 명시적 tag 이름. `html.domPath`: 확정 가능한 같은 tag 형제의 **1-based** 순번 경로. implied container 제외. unknown ancestry 콜백 이후 새 metadata는 문서 끝까지 domPath 생략. Location null 유지 | 빈 p도 순번에 포함해 `/html[1]/body[1]/p[2]`, nested list·continuation의 source path, table cell image path 및 전방 table parent 확인. `/ul[1]/li[1]` fragment에 implied html/body를 추가하지 않음. B1의 section Inside/이미지/Outside, nested section/article, wbr/unmatched closing에 tagName-only Map 직접 기대값 적용. unknown 전 `/html[1]/body[1]/div[1]/p[1]` 보존, 기존 payload/ID/root/order/location 검증 |
| `txt.TxtCanonicalIrMetadataTest` | 2 | `txt.startLine`, `txt.endLine`: **1-based inclusive 물리 line**, 빈 line도 순번에 포함. Location null | CRLF/CR/LF 혼합 입력의 `(2..3),(6..6)` 및 본문/order/root parent 확인. 공백 처리의 기존 sync/native payload 차이는 유지하면서 metadata만 동등 확인 |
| `json.JsonCanonicalIrMetadataTest` | 2 | `json.recordIndex`: **0-based** 실제 top-level/JSONL record. JSONL의 `json.lineNumber`: **1-based** 물리 line. 일반 JSON에는 line을 추측하지 않음. Location null | JSONL records 0/1/2와 lines 2/4/6, nested array·comma 문자열이 있는 일반 JSON의 record indices 0/1/2 확인. CODE·json language·본문/order 일치. 기존 경로별 ID/style 차이는 그대로 검증 |
| `markdown.MarkdownCanonicalIrMetadataTest` | 3 | `markdown.startLine`, `markdown.endLine`: **1-based inclusive 원본 line**, fence/table delimiter/break syntax 포함 | `(2..2),(3..4),(6..6),(7..7),(8..10),(12..14),(16..16),(17..17)` 직접 기대값, 기존 Heading/Table/Code attrs·ID/parent/global order 확인. 닫히지 않은 code/header-only table EOF `(1..2)` 및 trailing newline이 source line을 추가하지 않음. 기존 EOF payload 차이는 별도 assertion |
| **합계** | **23** | JSON-safe 불변 scalar/List/Map snapshot, null·POI/XML 객체·TextAttrs 중복 속성 없음 | **최신 전체에서 신규 failures/errors/skipped 0** |

PDF text bounds는 기존 PDFBox direction-adjusted 관찰 좌표이고 table/image bounds는 기존 region 좌표다. 새 좌표 변환이나 원본 모든 glyph/font attribute 추출을 추가하지 않았다. line별 값이 없는 semantic fallback은 빈 metadata를 유지한다.

### 정확한 신규 testcase 이름

- DOCX: `bodyIndexIncludesTablesAndIsSharedByTheirImagesInBothPaths()`.
- HWPX: `oneBasedSourceParagraphsIncludeSkippedEmptyParagraphsAndResetPerSectionInBothPaths()`.
- PPTX: `sourceShapeIdsAndTitlePlaceholdersSurviveBothPathsAcrossSlides()`, `explicitlyObservedFooterPlaceholderHasTheSameDirectMetadataInBothPaths()`.
- XLSX: `realDataBoundsExcludePaddingAndEmptyRowsAndMatchStreamingRowBoundsAcrossSheets()`, `sheetIndexDoesNotFollowGlobalOrderOrRenameExistingSheetIdsAfterAnImage()`.
- PPT: `actualShapeIdsSurviveTheNoneStreamingAdapterWithoutGuessingPlaceholders()`.
- XLS: `biffRowBoundsAndWorkbookSheetBoundsUseTheSameZeroBasedDataCoordinates()`.
- PDF: `exactObservedLineValuesSurviveLayoutMappingAndStructureAsImmutableSnapshots()`, `tableAndImageBoundsComeFromTheirExistingRegionsWithoutChangingPayloadOrOrder()`, `actualPdfSyncAndNativeStreamingAgreeOnObservedFontsAndBounds()`.
- HTML: `snapshotsActualSourceTagsAndSiblingPathsThroughStructureInBothPaths()`, `omitsParserInsertedContainersFromSourcePathAndKeepsTableListAnchors()`, `unknownContainerOmitsUnprovenPathsForChildrenAndFollowingSiblingsInBothPaths()`, `nestedUnknownClosersDoNotRestorePathsOrCorruptKnownPrecedingSiblings()`, `unknownVoidOrUnmatchedClosingCallbacksConservativelyOmitRemainingPaths()`.
- TXT: `preservesPhysicalLinesIncludingSkippedBlankLinesInBothPaths()`, `recordsRawLineRangeWithoutChangingExistingWhitespacePolicies()`.
- JSON: `jsonlRecordsKeepZeroBasedRecordAndOneBasedPhysicalLineInBothPaths()`, `ordinaryJsonArrayTracksOnlyActualTopLevelRecordIndex()`.
- Markdown: `tracksSourceRangesIncludingSyntaxLinesInBothPaths()`, `rangesStopAtEofForUnclosedCodeAndHeaderOnlyTable()`, `trailingNewlineDoesNotInventAnExtraSourceLineForUnclosedCode()`.

## 6. 기존 6개 실패의 현재 재현·기준선 비교

최초 및 B1/N1 수정 후 최신 전체 실행의 기존 suite는 모두 **16개 / tests 108 / failures 6 / errors 0 / skipped 0**이다. 아래 method는 현재 XML stack 및 기존 source method 이름으로 식별했다. 기준선 §5.1과 실패 이름·위치·원인이 동일하다.

| 현재 실패 식별자 | 현재 원인 / 위치 | 기준선 대조 |
|---|---|---|
| `com.nowone.ncf.parser.docx.DocxDocumentParserTest.parsesMixedDocumentPreservingOrder()` | 기대 셀 `[표1-1,표1-2]`, 실제 `[표2-1,표2-2]`, `:157` | 기존 표 셀 기대값 불일치 동일 |
| `com.nowone.ncf.parser.docx.DocxDocumentParserTest.parsesRealFixtureDocx()` | 기대 Block size 9, 실제 10, `:391` | 기존 실제 fixture Block 수 불일치 동일. 파일 부재가 아님 |
| `com.nowone.ncf.parser.docx.DocxDocumentParserTest.parsesMetadata()` | 기대 `2026-01-02T03:04:05Z`, 실제 `1767323045000L`, `:77` | 기존 문서 metadata의 Instant/epoch-millis 표현 불일치 동일. 신규 Block metadata와 구별 |
| `com.nowone.ncf.parser.golden.PdfGoldenCorpusTest.aiSecurityGuidebookPreservesSemanticBlocks()` | page 9 HEADING `AI시스템 구성요소 및 정의` 기대 Block 없음, `:94` 및 `GoldenDocumentAssert:68` | 기존 semantic 기대값 누락 동일 |
| `com.nowone.ncf.parser.golden.PdfGoldenCorpusTest.aiSecurityGuidebookPassesSemanticQualityGate()` | precision `0.8333333333333334 < 1.0`, TP=5/FP=1/FN=1, `:104` | 기존 Quality Gate 결과 동일 |
| `com.nowone.ncf.parser.pdf.PdfTextNormalizerTest.restoresBrokenTocLeader()` | 기대 `제3절 ... 상용 AI서비스 활용 56`, 실제 U+FFFD leader 포함, `:14` | 기존 정규화 실패 동일 |

현재 실패 XML:

- `TEST-com.nowone.ncf.parser.docx.DocxDocumentParserTest.xml`: 26개 / 실패 3.
- `TEST-com.nowone.ncf.parser.golden.PdfGoldenCorpusTest.xml`: 7개 / 실패 2.
- `TEST-com.nowone.ncf.parser.pdf.PdfTextNormalizerTest.xml`: 5개 / 실패 1.

**기존 실패 증감 0, 최종 신규 실패 0**이다. 이 비교는 현재 재실행 증거이며 역사적 #58 기록만으로 대체하지 않았다. 전체 실행의 exit 1을 성공으로 바꾸지 않는다.

## 7. 지원 경계·경로 차이·인계

- DOCX body index는 현재 직접 문단/표 body 경로에서 동등성을 검증했다. content-control 등 특수 wrapper 입력 전체를 새 엔진으로 해석하거나 기존 sync/native 출력 차이를 해소하지 않았다.
- HWPX 좌표는 실제 parser 순번이다. section 파일명 숫자나 XML paragraph id로 재정의하지 않았다. native section filename 정렬과 library section list의 비표준 순서 차이, 복잡한 XML control 전체는 이번 fixture 검증 범위 밖이다.
- PPTX sync는 기존 `pptx-s*-sh*`, native는 기존 `pptx-s*-text/table/image-*` ID를 유지한다. ID 문자열 일치와 source shapeId/metadata 일치를 혼동하지 않는다. native placeholder는 확실한 `TITLE`, `CENTERED_TITLE`, `BODY`, `SUBTITLE`, `FOOTER` 대응만 보존하며 미지원 값·master/layout 상속값을 추측하지 않는다.
- PPT는 NONE adapter이다. fixture에서 실제 shapeId metadata가 그대로 전달됨을 확인했다. 안전하게 확보하지 못한 실제 placeholder는 생략한다.
- XLS/XLSX sync는 sheet 단위 TableBlock, native는 row 단위 TableBlock이다. metadata range는 각각의 출력 블록 범위이며, 전체 record/Block 수/ID 동등성을 주장하지 않는다. XLSX는 native row range 합집합과 sync sheet range의 동일 원본 bounds를 직접 비교했다.
- XLS/XLSX range는 nonblank formatted 값의 bounds이며 빈 셀·padding·drawing anchor가 아니다. formula/cache·특수 BIFF record 및 worksheet 외 종류의 입력 차이를 별도 기능으로 보정하지 않았다.
- XLSX native media scan에는 sheet 관계가 없으므로 이미지 sheetIndex/range를 추측하지 않는다. XLS native 이미지에는 기존 workbook 순회에서 확보한 sheetIndex만 보존한다.
- `doc.paragraphIndex`는 HWPF Range의 0-based 문단 순번이고 Table은 시작 문단 순번이다. DOC 이미지에 문단 좌표를 추측하지 않는다. DOC 직접 fixture 테스트는 추가하지 않았다.
- HWP는 기존 HWP→HWPX 변환 경로에서 변환된 HWPX parser 좌표를 받는다. 원본 HWP 좌표 대응을 보장하지 않는다. HWP 직접 fixture 테스트는 미실행이다. DOC/HWP NONE adapter의 pass-through는 기존 source 경로 검토이며 직접 fixture 증거로 표시하지 않는다.
- HTML path는 parser 콜백의 확정 가능한 명시적 source tag와 같은-tag sibling 순번이다. raw source offset/XPath 엔진/브라우저 DOM 전체 재현이 아니다. implied tag를 원본 tag로 기록하지 않는다. B1 교정은 첫 unknown tag 콜백 이후 container/void 여부·닫힘 구조를 추정하지 않고 문서 끝까지 새 metadata의 domPath를 생략한다. tagName은 유지하며 unknown 이전 확정된 snapshot은 변경하지 않는다.
- TXT 공백 trimming, JSONL ID/style, Markdown trailing-newline EOF payload의 기존 sync/native 차이는 유지한다. metadata 동등성 테스트 때문에 payload 정책을 바꾸지 않았다.
- Tika 직접 fixture 및 저장 JSON/codec/청커/processing 통합은 이 검증 담당자의 실행 범위 밖이다. 기존 `LegacyStreamingLevelTest` 3개는 전체 실행에서 통과했으나 이는 해당 포맷 본문/metadata 직접 fixture를 대체하지 않는다.
- **B1/N1 수정 후 신규 포맷 테스트·컴파일 blocker는 없다.** 전체 green 판정은 기존 6건 때문에 불가하다. 수정의 최종 gate 및 단계 4~5 통합 판정은 parent에게 인계한다.
- Git stage/commit/push/merge/close 및 graphify 조회/갱신을 실행하지 않았다. 본 lane의 허용 문서 변경은 이 보고서 하나다.

## 8. 독립 oracle B1/N1 후속 수정·최신 검증

### 승인된 변경 4개 Java 파일

- `html/HtmlParserCallback.java`: **B1 blocking** 교정. ParserDelegator의 unknown open/closing `ENDTAG` simple callback은 container/void ancestry를 확정하지 못하므로 source path reliability를 false로 고정한다. unknown은 open/close 모두 sibling counter를 늘리지 않고 source stack을 임의 push/pop하지 않는다. 이후 확정되지 않은 ancestry 또는 sibling 경로를 만들지 않도록 `html.domPath`를 생략하고 `html.tagName`만 반환한다. unknown이 닫혀도 reliability를 복구하지 않는다. 기존 onStart/onSimple/onEnd callback과 payload/order/type/parent 정책은 유지한다.
- `html/HtmlCanonicalIrMetadataTest.java`: B1 direct runtime 테스트 3개 추가. sync/native가 같은 가짜 path를 만들 가능성을 막기 위해 단순 equality뿐 아니라 **tagName-only Map / path 부재를 직접 기대값**으로 검증한다. section 안의 Inside·이미지, 닫힌 뒤 Outside, nested 동일 이름 section/article, unknown void `wbr`, unmatched unknown closing을 검증한다. unknown 이전의 실제 p[1] 경로와 기존 본문·resourceId·ID·root parent·global order·Location도 확인한다.
- `pptx/PptxShapeMetadata.java`: **N1**의 명시적으로 관찰된 XML `ftr`를 기존 POI 이름 `FOOTER`로 대응한다. 추가 master/layout lookup이나 상속 추론은 없다.
- `pptx/PptxCanonicalIrMetadataTest.java`: 명시적 `Placeholder.FOOTER` fixture와 직접 metadata 기대값 `{pptx.shapeId=2,pptx.placeholderType=FOOTER}`를 sync/native 양쪽에 검증한다. PARAGRAPH·본문·order 0·root parent·slide 1·기존 경로별 ID 규칙도 확인한다.

후속 수정은 위 4개 Java와 본 보고서에 한정했다. 다른 source/기존 fixture/Git/graph 파일 변경은 하지 않았다. B1의 선택은 unknown 지원 엔진을 새로 만드는 대신 **보수적 생략**이다. 따라서 정상적으로 닫힌 section 뒤 Outside의 path도 생략하는 정보량 제한을 명시적으로 수용한다.

### 정확한 후속 실행 명령

```powershell
.\gradlew.bat :now-ncf:now-ncf-parser-default:spotlessJavaApply "-PspotlessIdeHook=D:\now_works\now-msa\now-ncf\now-ncf-parser-default\src\main\java\com\nowone\ncf\parser\html\HtmlParserCallback.java,D:\now_works\now-msa\now-ncf\now-ncf-parser-default\src\test\java\com\nowone\ncf\parser\html\HtmlCanonicalIrMetadataTest.java,D:\now_works\now-msa\now-ncf\now-ncf-parser-default\src\main\java\com\nowone\ncf\parser\pptx\PptxShapeMetadata.java,D:\now_works\now-msa\now-ncf\now-ncf-parser-default\src\test\java\com\nowone\ncf\parser\pptx\PptxCanonicalIrMetadataTest.java" --console=plain

.\gradlew.bat :now-ncf:now-ncf-parser-default:test --tests 'com.nowone.ncf.parser.html.HtmlCanonicalIrMetadataTest' --tests 'com.nowone.ncf.parser.pptx.PptxCanonicalIrMetadataTest' --console=plain

.\gradlew.bat :now-ncf:now-ncf-parser-default:test --console=plain
```

위 명령은 실제 실행 명령이다. §4와 같은 Tee/exit 캡처 방식으로 아래 별도 로그를 남겼다.

| 실행 | exit / 상태 | XML tests / failures / errors / skipped | 로그 (`build/` 하위) |
|---|---|---|---|
| 후속 변경 4개 한정 Spotless/Palantir | **0 / BUILD SUCCESSFUL, 4s** | 해당 없음 | `task_m100_59_stage3_review_format.log` |
| HTML+PPTX focused | **0 / BUILD SUCCESSFUL, 21s** | **7 / 0 / 0 / 0** | `task_m100_59_stage3_review_focused.log` |
| 최신 전체 parser-default | **1 / BUILD FAILED, 1m 57s** | **131 / 6 / 0 / 0** | `task_m100_59_stage3_review_whole.log` |

- formatter는 IDE hook의 `spotlessJava`가 변경 4개에 `IS DIRTY` 출력 후 실제 포맷을 적용했다. 후행 `spotlessJavaApply SKIPPED`를 formatter 미실행으로 혼동하지 않는다.
- focused의 운영·테스트 소스 compileJava/compileTestJava 및 test task는 실제 실행·성공했다. 후속 검증에서 컴파일/신규 테스트 실패는 없다.
- focused XML 2개: HTML **5/0**, PPTX **2/0**, timestamp `2026-10-01T14:56:10.092Z`~`14:56:10.327Z`.
- 최신 전체 XML 27개: **신규 11개 클래스 23/0**, **기존 16개 suite 108/6**. errors/skipped 모두 0, 통과 합계 125개. timestamp `2026-10-01T14:57:12.313Z`~`14:58:57.737Z`.
- 집계는 각각 `python -X utf8 -c ...` / **exit 0**, 로그 `build/task_m100_59_stage3_review_focused_xml.log`, `build/task_m100_59_stage3_review_whole_xml.log`.
- 전체의 최신 실패는 §6과 동일한 6개 식별자·원인이다. 기존 golden/fixture 기대값을 수정하지 않았다. 신규 실패 0이며 전체 실행의 exit 1을 숨기지 않는다.
- 현재 XML/HTML 경로는 §4의 동일 경로이고 후속 전체 결과로 덮어써졌다. 최초 HWPX fixture 실패 및 이전 19/127개 결과는 이력으로 보존했다.
- **B1/N1의 구현·직접 runtime 검증을 완료하여 parent 최종 gate에 인계한다.** 저장 JSON·청커·processing 등 최종 통합 성공은 이 보고서에서 선언하지 않는다.
