# #59 단계 5 Canonical IR 저장·청킹 파이프라인 검증

## 1. 승인·범위·판정

- 작성일: 2026-10-02. 작업 위치: `D:\now_works\now-msa`. 전달된 브랜치: `local/task59`이며 Git 조회·조작과 graphify는 지시대로 실행하지 않았다.
- 단계 4 상위 gate 및 [완료보고](../working/archives/task_m100_59_stage4.md) 이후, 사용자 일괄 승인 범위에서 단계 5의 bounded integration 테스트를 추가했다.
- **지정 파이프라인 범위 완료**: PDF·DOCX·HWPX·HTML·PPTX·XLSX·TXT 필수 7포맷과 JSON/JSONL 추가 2포맷. standard 9개 + native streaming 8개 = **17개 context**를 실제 실행했다.
- 최종 focused **17/17 통과**, FLM 모듈 전체 **54/54 통과**(기존 codec 37 + pipeline 17). 두 결과 모두 failures/errors/skipped 0, BUILD SUCCESSFUL, exit 0이다. focused 17개는 전체 54개에 포함되므로 중복 합산하지 않는다.
- 실제 production 결함은 관찰되지 않았다. production codec/parser/chunker/저장 서비스는 수정하지 않았다. 별도 fixture helper 시스템도 만들지 않았다.
- 전체 affected build·기존 실패 분류·최종 #59 수락 gate는 상위 담당자의 책임이다. 이 문서는 그 작업을 대신하지 않는다.

참조 계약: `aiworks/plans/task_m100_59_impl.md` 단계 5 및 단계 4의 writer/codec 계약, [codec 실행 증거](task_m100_59_codec.md), `docs/manual/architecture.md`, Parser/Chunker 매뉴얼, `docs/db/dbml/flm.dbml`의 JSON 배치 저장 정의. 매뉴얼·계획서·오늘 할일 등 다른 lane 소유 문서는 수정하지 않았다.

## 2. 변경 파일 및 의존성 제한

| 파일 | 변경 |
|---|---|
| `now-flm/now-flm-service-default/src/test/java/com/nowone/flm/service/ncf/FlmCanonicalIrPipelineIntegrationTest.java` | 메모리 fixture, 실제 parser/native publisher 호출, 직접 기대값 및 저장/복원/청킹 검증을 한 테스트 클래스에 추가 |
| `now-flm/now-flm-service-default/build.gradle` | 기존 NCF project의 `runtimeElements`를 `testImplementation`으로 한 줄 연결 |
| `aiworks/tech/task_m100_59_pipeline.md` | 이번 실행 증거 및 한계 기록 |

추가한 의존성은 다음뿐이다.

```groovy
testImplementation project(path: ':now-ncf:now-ncf-parser-default', configuration: 'runtimeElements')
```

processing의 기존 `api` 전이 의존성으로 parser/chunker 타입은 이미 보였다. 그러나 parser-default의 POI/PDFBox는 `implementation`이므로 fixture 작성에 필요한 타입이 FLM `testCompileClasspath`에 노출되지 않아 최초 `compileTestJava`가 실패했다. 위 test-only project 연결로 parser-default가 이미 사용하는 구현 라이브러리를 재사용했다. 새로운 외부 dependency 좌표·버전, production runtime/API 의존성 또는 역방향 core 의존성을 추가하지 않았다.

## 3. 실행 파이프라인과 직접 계약

1. 매 context에서 입력 bytes를 메모리로 생성하고 재개방 가능한 `ContentResource` 및 `ParseDTO.Context`에 전달한다.
2. 실제 `Pdf/Docx/Hwpx/Html/Pptx/Xlsx/Txt/JsonDocumentParser.parse()`를 호출한다. native는 해당 실제 `StreamingDocumentParser.parseStream()`을 호출하며 ordinary JSON에는 없는 native 경로를 만들지 않는다.
3. native는 `Runnable::run`, `request(1)` 방식으로 event를 수집한다. errors가 비어 있고 `DocumentStarted`, `DocumentCompleted`, `onComplete`가 각각 1회인지 확인한다. event의 metadata/statistics와 실제 Block으로 Document를 조립한다.
4. 공식 parser의 order가 0부터 연속이고 ID가 nonblank·유일한지 검사한다. 기존 `BlockHierarchyValidator.accept()/finish()`로 부모 존재·순환·깊이 계약을 확인하고, parent가 같은 Document ID를 가리키는지 직접 확인한다. 새 ID·parent·order를 생성하거나 normalization하지 않는다.
5. 실제 FLM writer와 같은 **Gson `JsonUtil.objectToString(List<Block>)`**를 사용한다. 최대 2 Block씩 JSON 배열로 나눠 배치 순서대로 **Jackson 3 `FlmBlockJsonCodec.readBlocks()`**에 전달한다. 복원 도중 부모 추론이나 재정렬은 없다. `source.info()`도 실제 Gson writer로 저장하고 `codec.readDocument()`로 복원한다.
6. 원본·복원 양쪽에 동일한 포맷 직접 기대값을 적용한다. record class/type/order/ID/parent/Location을 별도 비교하고 전체 payload 직렬화 필드를 재귀 비교한다. 원본 Block metadata Map과 decoded Map도 직접 비교한다. Map key 집합·List 순서·문자·boolean·null 및 Number의 JSON 의미를 비교하며 concrete Number class는 요구하지 않는다.
7. 원본/복원 Document에 각각 `DefaultDocumentChunker`와 `ParentChildDocumentChunker`를 실행한다. Default 옵션은 target=40/max=60/overlap=4, parent 옵션은 120/160/0, child 옵션은 Default와 동일하며 splitOnHeading=true, splitOnParentChange 기본 true다.
8. 각 청커의 원본/복원 **전체 `ChunkDTO.Info` record**를 비교하므로 content/tokenCount/blockOrders/blockIds/blockRefs/start/endLocation/index/type/parentIndex/역할 metadata가 모두 검증된다. 같은 경로의 equality만 믿지 않고 필수 원문 문자열, 양수 tokenCount, 모든 content source의 provenance, ref ID/order, Text offset 범위 및 substring, 구조형 0/0, 시작·끝 ref 위치 및 실제 PARENT로 연결되는 CHILD parentIndex도 직접 확인한다.

HTML fixture에서 이미지 Block은 Table보다 먼저 나온다. 최대 2 Block 배치로 나눠도 forward table parent 및 heading parent를 그대로 유지한다. 배치 분할은 테스트의 작은 고정 경계이며 실제 저장 서비스의 크기 제한·DB 정책을 변경하지 않는다.

## 4. fixture와 직접 기대값

기존 포맷 metadata 테스트의 공개 API 사용 및 최소 fixture 구조를 참조했으며, 다른 모듈의 test helper에 의존하거나 거대한 helper 체계를 복사하지 않았다. 모든 원본 파일은 메모리에서 생성되며 fixture 경로/DB/네트워크에 의존하지 않는다.

| 포맷 | 생성 방식 | 주요 직접 기대값 |
|---|---|---|
| PDF | 기존 PDFBox로 LETTER 1page 생성. Helvetica Bold 18pt와 Helvetica 10pt 텍스트 | `Security`, `A sufficiently long body sentence.`. `pdf.fontSize=[18]/[10]`, `pdf.bold=[true]/[false]`, bounds x=40/y=50·90 및 양수 width/height, Location page=1, `pdf-page-1-text-0` heading과 body parent |
| DOCX | 기존 POI XWPF로 Heading1, 문단 PNG, 1×1 Table의 Cell+PNG, 마지막 문단 | Heading/Paragraph image/Cell/After table. ID `docx-p-0`, `docx-p-1`, `docx-p-1-img-0`, `docx-table-2`, `docx-table-2-img-0`, `docx-p-3`. bodyIndex 0/1/1/2/2/3(0-based), headingLevel=1, Table image parent는 Table ID |
| HWPX | 기존 `HwpxCanonicalIrMetadataTest` container schema에 따라 JDK ZIP으로 2section 생성 | Alpha/Before/Cell/After/Beta. 빈 문단 포함 paragraphIndex 1/3/3/3/1, sectionIndex 1/1/1/1/2(모두 1-based), 정확한 `hwpx-s*-p*-b*` ID, section Location 및 styleName=`1` |
| HTML | h1, 빈 p, class=body p+b, Table 내부 이미지, 외부 이미지, hr, 후속 p | Top/Body bold/Before After/After break. 실제 `html.tagName`와 sibling 포함 `html.domPath`, `p[2]`·`p[3]`, inside/outside resourceId, Table forward parent, SECTION_BREAK 이후 parent=null, Location=null |
| PPTX | 기존 POI XSLF로 2slide, TITLE/CENTERED_TITLE placeholder, body, Table, PNG | First title/body, Cell, Second title/body. shapeId 2/3/4/5/2/3, placeholderType TITLE/CENTERED_TITLE, slide Location 1/1/1/1/2/2, 각 body의 title parent |
| XLSX | 기존 POI XSSF로 First sheet B3/D5 및 Second sheet C2 | 실제 cells B3/D5/C2. sheetIndex 0/1(0-based). standard 첫 range rowStart=2/rowEnd=4/columnStart=1/columnEnd=3, native 각각 row=2·4/column=1·3; Second range row=1/column=2. native Location.rowNo=3/5/2(1-based), 모든 parent=null |
| TXT | CRLF/CR 및 빈 행을 포함한 메모리 bytes | First\nSecond/Last, startLine/endLine 2..3 및 6..6(1-based physical), EMPTY attrs, null Location/parent |
| JSON | top-level 배열 `[{"id":1},[2,3],true]` | 세 원문 record, recordIndex 0/1/2, CODE, codeLanguage=json, styleName=json-record, null Location/parent |
| JSONL | 빈 행 포함 JSONL bytes | 같은 세 원문 record, recordIndex 0/1/2 및 lineNumber 2/4/6(1-based physical). standard style=json-record/native style=jsonl-record, codeLanguage=json |

PDF float·TXT long·JSONL long·XLSX 중첩 range가 저장 JSON을 거치면서 Number concrete class가 달라질 수 있으므로 `BigDecimal(Number.toString()).compareTo()`를 사용한다. 임의 precision 전 범위를 보장하는 테스트는 아니다.

## 5. 실제 context별 metrics

각 context는 성공한 전체 검증 뒤 `PIPELINE format=... path=... blocks=... batches=... default=... parent=... child=...`를 출력한다. 다음은 최종 전체 실행 XML의 `system-out` 값이다.

| 포맷 | 경로 | Blocks | JSON batches | Default chunks | Parent chunks | Child chunks |
|---|---|---:|---:|---:|---:|---:|
| PDF | standard / native 각각 | 2 | 1 | 1 | 1 | 1 |
| DOCX | standard / native 각각 | 6 | 3 | 2 | 1 | 2 |
| HWPX | standard / native 각각 | 5 | 3 | 1 | 1 | 1 |
| HTML | standard / native 각각 | 7 | 4 | 4 | 1 | 4 |
| PPTX | standard / native 각각 | 6 | 3 | 2 | 1 | 2 |
| XLSX | standard | 2 | 1 | 1 | 1 | 1 |
| XLSX | native | 3 | 2 | 1 | 1 | 1 |
| TXT | standard / native 각각 | 2 | 1 | 1 | 1 | 1 |
| JSON | standard | 3 | 2 | 1 | 1 | 1 |
| JSONL | standard / native 각각 | 3 | 2 | 1 | 1 | 1 |
| **17 context 합계** | | **70** | **39** | **27** | **17** | **27** |

Blocks/배치/청크 합계는 같은 원본을 두 parsing 경로에서 처리한 실행 metrics이며 고유 원본 수가 아니다. 각 context의 원본/복원은 다시 두 청커에서 비교되지만 표에는 복원 결과 수만 한 번 기록했다.

## 6. 실제 실행 명령과 결과

실행 전 `Test-Path -LiteralPath "D:\now_works\now-msa\now-flm\now-flm-service-default"`는 True였다. 각 터미널 timeout은 240,000ms였으며 timeout은 없었다.

| 순서 | 실제 명령 | 결과 |
|---|---|---|
| 1 | `.\gradlew.bat :now-flm:now-flm-service-default:test --tests '*FlmCanonicalIrPipelineIntegrationTest' --console=plain` | **exit 1 / BUILD FAILED / 38s**. `compileTestJava`에서 POI/PDFBox package 미노출 등 37개 compiler diagnostic. 테스트 미실행 |
| 2 | 위와 동일한 focused 명령, test-only project 의존성 연결 후 | **exit 0 / BUILD SUCCESSFUL / 29s**, compileTestJava 실제 실행, **17/17 통과**. XML timestamp `2026-10-01T21:46:11.664Z` |
| 3 | `.\gradlew.bat :now-flm:now-flm-service-default:spotlessJavaApply --init-script "C:\Users\nowone\AppData\Local\Temp\opencode\task59-pipeline-format.gradle" --console=plain` | **exit 0 / BUILD SUCCESSFUL / 4s**, 새 integration Java 한 파일만 형식 적용 |
| 4 | `.\gradlew.bat :now-flm:now-flm-service-default:spotlessJavaCheck --init-script "C:\Users\nowone\AppData\Local\Temp\opencode\task59-pipeline-format.gradle" :now-flm:now-flm-service-default:test --rerun --tests '*FlmCanonicalIrPipelineIntegrationTest' --console=plain` | **exit 0 / BUILD SUCCESSFUL / 22s**. 형식 check/compileTestJava/test 실제 실행, 최종 focused **17/17 통과**. timestamp `2026-10-01T21:47:38.861Z` |
| 5 | `.\gradlew.bat :now-flm:now-flm-service-default:test --rerun --console=plain` | **exit 0 / BUILD SUCCESSFUL / 20s**. 필터 없는 test 실제 실행, XML 2suite **54/54 통과** |

형식 제한용 임시 init script는 저장소 밖 승인된 temp 위치에 만들고 사용 후 삭제했다. `gradle.projectsEvaluated`에서 FLM 프로젝트 `spotless.java.target`을 신규 `FlmCanonicalIrPipelineIntegrationTest.java` 하나로 제한했다. 다른 Java·build.gradle·문서에는 formatter를 적용하지 않았다. 위 init-script 명령은 실행 이력이며 해당 임시 파일이 현재 남아 있다고 주장하지 않는다.

최종 전체 XML을 직접 읽고 디렉터리의 suite 목록도 확인했다.

| 최종 suite | tests | failures | errors | skipped | timestamp (UTC) |
|---|---:|---:|---:|---:|---|
| `FlmBlockJsonCodecTest` | 37 | 0 | 0 | 0 | `2026-10-01T21:48:21.859Z` |
| `FlmCanonicalIrPipelineIntegrationTest` | 17 | 0 | 0 | 0 | `2026-10-01T21:48:23.024Z` |
| **합계** | **54** | **0** | **0** | **0** | |

- XML: `now-flm/now-flm-service-default/build/test-results/test/TEST-com.nowone.flm.service.ncf.FlmCanonicalIrPipelineIntegrationTest.xml` 및 같은 디렉터리 codec XML.
- HTML: `now-flm/now-flm-service-default/build/reports/tests/test/index.html`.
- 별도 콘솔 로그 파일은 생성하지 않았다. 명령·exit·task 상태는 실제 terminal 출력과 이 문서, 테스트/metrics는 XML에 기록했다. 후속 실행으로 XML/HTML은 덮어써질 수 있다.

## 7. 실패 분류·granularity·검증 한계

- 최초 실패는 신규 fixture의 test compile classpath 문제다. NCF parser/chunker production 또는 동시 lane 중간 편집의 transient compile 실패가 아니다. 테스트를 약화하거나 새 외부 의존성을 추가하지 않고 허용된 기존 project test 의존성으로 해결했다.
- 작성 중 package-private MIME 상수 접근은 IDE diagnostic으로 확인하여 테스트의 실제 MIME literal로 고쳤다. production 접근성을 변경하지 않았다. 이 diagnostic을 Gradle/JUnit 실패 수에 더하지 않는다.
- 실행된 17개 pipeline context에서는 runtime/assertion 실패가 없었다. 기존 codec 37건도 전체 실행에서 유지되었다.
- **XLSX**: standard는 sheet 단위 Table 2개, native는 데이터 row 단위 Table 3개다. 각각 직접 range/cell/ID/Location 기대값 및 자체 저장→복원→청크 동등성을 검증했다. 서로 다른 granularity의 Block/청크를 강제로 동일하다고 주장하지 않는다.
- **PPTX**: fixture의 Block 수는 같지만 standard ID는 `pptx-s1-sh2`, native ID는 `pptx-s1-text-0` 형태다. source shape metadata와 내용은 직접 확인하되 전체 sync/native record equality를 요구하지 않는다. native 문단/shape granularity 일반 동등성을 보장하지 않는다.
- JSONL도 기존 경로별 ID/style 차이를 유지한다. 일반 JSON native는 없으므로 제외했으며 성공한 native 테스트로 표시하지 않는다. 다른 동일 granularity 포맷도 각 경로의 직접 기대값과 자체 round-trip을 확인하는 것이 이 테스트의 주된 계약이다.
- native parser publisher를 실제 실행했지만 수집된 Block Document는 **동기 Default/ParentChild 청커**에 전달한다. native 청커와의 동등성은 단계 4 담당 증거이며, 이 테스트를 streaming-to-streaming 저장 sink 또는 bounded-memory end-to-end 증거로 확대하지 않는다.
- 이 테스트는 작은 메모리 fixture의 parser→실제 writer 함수→codec→실제 청커 통합이다. DB/JPA/CLOB·실제 저장 서비스/배치 publisher 기동·processing/rechunk 서비스 orchestration·오류/취소/negative order·대용량 및 전체 실제 corpus 품질을 새로 검증하지 않았다. 관련 기존 계약과 기준선 실패는 별도 담당 범위다.
- DOCX/PPTX/HTML의 실제 image record 및 Table cells를 포함하지만 PDF fixture는 text만, XLSX fixture는 cells만 포함한다. 모든 포맷의 media/table 엔진 전 범위를 검증했다고 주장하지 않는다.
- JDK native-access 및 Gradle 10 deprecation 경고, fixture deprecated API compile note는 비차단이었다. 별도 무관 진단/수정은 하지 않았다.
- production·runtime·DB/schema/SPI 변경 없이 지정 테스트 범위 완료. **남은 상위 범위는 affected builds/기준선 delta 및 최종 수락 판정**이다.
