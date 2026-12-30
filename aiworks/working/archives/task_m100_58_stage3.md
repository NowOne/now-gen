# 단계 완료 보고서 - Block 부모 계층 무결성 및 부모 기반 Chunk 생성 안정화 Stage 3

## 1. 기본 정보

| 항목 | 내용 |
|---|---|
| 이슈 / 마일스톤 표기 | #58 / m100 |
| 작업 브랜치 | local/task58 |
| 단계 | 3 — HTML 계층 생성 안정화 |
| 대상 모듈 | now-ncf-parser-default의 HTML Parser |
| 작성일 | 2026-09-30 |
| 단계 2 커밋 | d911ffa2a — 정상 완료 검증과 사용자 Block 호환성 구현 |
| 상태 | HTML 구현·검증·결과 승인 완료. 2026-09-30 단계 3 커밋·단계 4 진행 승인. 전체 모듈 빌드는 기존 무관 실패 6건으로 실패. |

## 2. 승인 및 범위

- 작업지시자 승인에 따라 단계 2 소스·테스트·보고서와 관련 작업 문서를 `d911ffa2a`로 커밋했다.
- 커밋 후 작업 트리가 깨끗한 것을 확인하고 승인된 단계 3을 진행했다.
- HTML Standard/Streaming 계층 생성·원본 Block 보존·오류 전달만 수정했다.
- DOM 엔진 교체, 새 의존성, JSON 필드 추가, JPA·DB 저장 방식 변경은 수행하지 않았다.
- DOCX/Markdown 등 다른 포맷과 Chunk 구현은 수정하지 않았다.
- 단계 결과 보고 시 단계 3은 미커밋 상태였으며, 이후 작업지시자가 단계 3 커밋을 승인했다. merge·push·GitHub 이슈 수정·종료는 수행하지 않았다.

## 3. 구현 내용

### 3.1 생성 확정 시점의 Heading 상태 갱신

Heading 시작 태그에서 상태를 갱신하지 않고, 실제 비공백 TextBlock을 생성할 때 공통 Section 정책을 적용한다.

- 빈 Heading은 이전과 같이 Block으로 생성하지 않는다.
- 빈 Heading의 예약 ID를 다른 Block의 부모로 사용하지 않는다.
- 비어 있는 상위 level Heading이 기존 유효한 하위 Heading 상태를 지우지 않는다.
- `HtmlBlockHierarchy`가 `BlockHierarchyState`를 사용하므로 Standard/Streaming이 동일한 Heading·SECTION_BREAK 정책을 적용한다.

HTML의 title 태그는 기존처럼 문서 메타데이터이며 별도 TITLE Block을 새로 만들지 않는다.

### 3.2 실제 목록 범위와 직접 부모

HTML 태그의 list container/item 범위를 별도로 추적한다. 목록 진입·중첩·종료에서 pending text를 먼저 확정한 뒤 범위를 전환한다.

- 상위 항목의 실제 Block ID를 하위 항목의 부모로 사용한다.
- 형제 항목, 별도 목록, 비어 있는 상위 항목 때문에 이전 목록을 부모로 재사용하지 않는다.
- 중첩 목록 뒤 상위 항목의 연속 본문은 상위 항목을 부모로 갖는다.
- 기존 Paragraph/Text/List 타입과 본문 상대 순서를 유지한다.
- 첫 실제 내용이 Paragraph 또는 Table이면 해당 Block을 항목의 표현 앵커로 사용한다. 내용 없는 항목을 가짜 Block으로 만들지 않는다.
- BULLET/NUMBERED 및 listLevel을 보존한다.
- 텍스트 없는 항목도 level=64부터 진입 시 거부한다. 생성된 Block 그래프의 최대 깊이 검증은 별도로 수행한다.

Table의 전방 부모를 가진 이미지는 그 Table의 상위 목록 앵커가 될 수 없도록 했다. 이를 지키지 않으면 이미지 → Table → 이미지 순환이 발생하는 조합을 실제 테스트로 확인하고 수정했다.

### 3.3 HTML에서 확정한 Root의 보존

별도 목록의 빈 상위 항목을 처리할 때 공통 fallback이 과거 목록의 Block을 부모로 다시 추론하는 문제를 재현했다.

HTML은 자체 태그 범위에서 부모 관계와 Root를 확정하므로, 기존 resolver 주입 지점에 `HtmlBlockHierarchyResolver`를 연결했다.

- HTML이 확정한 null 부모를 미계산 값으로 다시 해석하지 않는다.
- ID/order 중복·부모 존재·전방 참조·순환·최대 깊이는 기존 `BlockHierarchyValidator`로 동일하게 검증한다.
- 정상 finish는 반복 호출에 안전하며 종료 후 Block 입력은 거부한다.
- 내장 Block의 생성자·JSON 구조 또는 다른 포맷의 Default resolver 동작은 변경하지 않았다.

### 3.4 Table 이미지의 전방 참조

Table 시작 시 `html-table-{번호}` ID를 예약하고 내부 이미지에 직접 부모로 전달한다. Table Block은 기존 종료 시점에 생성하므로 이미지 → Table의 Flat 방출 순서는 유지한다.

- 이미지 안팎의 셀 텍스트와 Row/Cell/Header 정보는 유지한다.
- Table 밖 이미지는 기존 Section 또는 실제 목록 부모로 연결한다.
- 이미지가 방출된 Table은 rows가 비어 있어도 Table Block 생성 대상으로 삼아 예약 부모를 고아로 남기지 않는다.
- 이미지-only 셀은 원래 빈 문자열 셀을 유지하며 IMAGE와 TABLE을 모두 생성한다.
- 빈 Table·빈 항목·빈 Heading만으로 가짜 콘텐츠 Block을 만들지 않는다.

예약은 Table 시작 시 수행하므로 빈 Table이 있는 입력에서 이후 합성 ID 번호가 달라질 수 있다. ID 형식과 문서 내 유일성·참조 정합성은 유지하며, 새 파싱 결과를 일관되게 재생성하는 정책을 따른다.

### 3.5 처리 불가 구조와 callback 오류

중첩 Table을 기존 단일 TableState에 덮어써 원본 내용을 잃는 대신, 명확한 `DocumentParseException`으로 거부한다. TableRow/Cell을 별도 Block으로 확장하거나 원문을 임의로 평탄화하지 않았다.

`ParserDelegator`에서 callback 오류가 무음으로 사라질 가능성을 차단하기 위해 `HtmlParserCallback`을 공유한다.

- 최초 RuntimeException을 보존한다.
- 오류 후 추가 callback 처리를 하지 않는다.
- 성공 결과/DocumentCompleted를 만들기 전에 보존한 오류를 다시 전달한다.
- 기존 Streaming interruption 변환 경로를 유지한다.

이로써 중첩 Table 및 깊이/level 제한 초과가 부분 결과의 성공 완료로 바뀌지 않는다. 일반 HTML 구문 복구를 새로운 strict DOM 검증으로 바꾸지는 않았다.

## 4. 관련 파일

| 파일 | 변경 |
|---|---|
| `now-ncf/now-ncf-parser-default/src/main/java/com/nowone/ncf/parser/html/HtmlBlockHierarchy.java` | 공통 Section 정책·실제 목록 범위·앵커 관리 신규 |
| `now-ncf/now-ncf-parser-default/src/main/java/com/nowone/ncf/parser/html/HtmlBlockHierarchyResolver.java` | 확정된 HTML 구조의 검증 전용 resolver 신규 |
| `now-ncf/now-ncf-parser-default/src/main/java/com/nowone/ncf/parser/html/HtmlParserCallback.java` | 최초 callback 오류 보존 신규 |
| `now-ncf/now-ncf-parser-default/src/main/java/com/nowone/ncf/parser/html/HtmlDocumentParser.java` | 검증 전용 resolver 주입 |
| `now-ncf/now-ncf-parser-default/src/main/java/com/nowone/ncf/parser/html/HtmlParserEngine.java` | 실제 생성 시 계층 적용·목록 범위·Table ID 예약 |
| `now-ncf/now-ncf-parser-default/src/main/java/com/nowone/ncf/parser/html/HtmlStreamingDocumentParser.java` | 동기와 동일한 계층·오류 정책 적용 |
| `now-ncf/now-ncf-parser-default/src/test/java/com/nowone/ncf/parser/html/HtmlHierarchyStreamingTest.java` | 공개 Parser·실제 Flow를 통한 관계/내용/실패/동등성 검증 신규 |

공통 `HeadingBlockHierarchy`의 다른 포맷 연결은 이번 단계에서 변경하지 않았다. HTML은 이미 승인된 core `BlockHierarchyState`를 직접 재사용한다.

## 5. 검증 결과

### 5.1 지정 HTML 테스트

```bash
./gradlew :now-ncf:now-ncf-parser-default:test --tests '*HtmlDocumentParserTest' --tests '*HtmlHierarchyStreamingTest' --console=plain
```

결과: **BUILD SUCCESSFUL. 39개 테스트 통과, 실패·오류·skip 없음.**

| 테스트 | 실행 | 실패 |
|---|---:|---:|
| 기존 HtmlDocumentParserTest | 4 | 0 |
| 신규 HtmlHierarchyStreamingTest | 35 | 0 |
| 합계 | 39 | 0 |

직접 기대값과 동기/Streaming 비교를 함께 수행했다. parameterized test의 각 입력을 별도 사례로 집계했다.

주요 증거:

- 빈 Heading의 고아 참조 제거와 이전 유효 Heading 보존.
- 중첩·형제·별도·빈 상위 목록, 혼합 BULLET/NUMBERED, 상위 연속 본문 보존.
- Paragraph/Table이 항목의 실제 첫 내용인 경우의 정확한 앵커와 참조.
- IMAGE가 TABLE보다 앞서 방출돼도 부모 존재·순환 검증 통과.
- 이미지-only Table의 이미지·빈 셀·Table 보존.
- 63·64단계 목록 허용, 65단계 목록 거부, 텍스트 없는 과도한 목록도 거부.
- `<hr>` 이후 이전 Section 부모를 재사용하지 않음.
- 지원하지 않는 중첩 Table의 명시적 실패와 성공 완료 이벤트 차단.
- 대표 5개 입력에서 타입·ID·parent·본문·attributes·Row·이미지 메타·위치를 포함한 전체 Block record 목록이 동기/Streaming에서 일치.
- Streaming은 request(1)로 각 이벤트를 처리하며, 정상 완료·오류 terminal 단일성과 실패 시 DocumentCompleted 미전달을 확인.

### 5.2 전체 parser-default 빌드

```bash
./gradlew :now-ncf:now-ncf-parser-default:build --console=plain
```

결과: **BUILD FAILED. 전체 105개 중 99개 통과, 기존 실패 6개, 오류·skip 없음.** jar·sourcesJar·assemble은 완료됐지만 test 실패로 전체 build는 통과하지 않았다.

| 실패 테스트 | 선행 기준선 비교 |
|---|---|
| DocxDocumentParserTest — 문단·표 교차 문서의 body 순서 | 기존과 동일한 표 셀 기대값 불일치 (`:175`) |
| DocxDocumentParserTest — 실제 docs/test.docx 파싱 | 기존과 동일한 Block 수 기대값 불일치 (`:434`) |
| DocxDocumentParserTest — Core/Custom 메타데이터 | 기존과 동일한 Instant/epoch-millis 기대값 불일치 (`:85`) |
| PdfGoldenCorpusTest — 9페이지 의미 Block | 기존과 동일한 Heading 기대값 누락 (`:113`) |
| PdfGoldenCorpusTest — Heading/List Quality Gate | 기존과 동일한 품질 기준 미달 (`:127`) |
| PdfTextNormalizerTest — restoresBrokenTocLeader | 기존과 동일한 목차 점선 정규화 기대값 불일치 (`:14`) |

선행 parser-default 70개 중 6개 실패에 신규 HTML 35개가 추가됐으며, 실패 이름·원인은 기존 6건과 같고 새로운 실패는 없었다. 이 단계에서 무관한 DOCX/PDF 소스·테스트를 수정하지 않았다.

### 5.3 기존 core 근거

cmm/parser 소스·테스트는 단계 2 이후 수정하지 않았다. 해당 단계의 103개 통과·빌드·소비 모듈 컴파일 근거를 재사용한다. 이를 이번 HTML 지정 명령에서 142개가 한꺼번에 실행됐다고 설명하지 않는다.

### 5.4 정적 확인 및 그래프

- `git diff --check`: 통과.
- `graphify update .`: 최종 HTML 소스·테스트 반영 완료. 3,199개 파일을 처리하여 48,886개 노드·92,979개 관계·4,352개 커뮤니티의 `graph.json`과 `GRAPH_REPORT.md`를 갱신했다.
- graphify의 기존 필수 label 누락 등 225건 추출 경고가 남아 있다. 전체 노드 수가 HTML 시각화 한도 5,000개를 초과하여 `graph.html` 생성은 생략됐다. 그래프 품질 경고 정정은 이번 이슈 범위가 아니다.
- 결과 보고 시 단계 3 커밋·merge·push·이슈 종료는 수행하지 않았다. 이후 단계 3 커밋과 단계 4 진행만 승인받았다.

## 6. 확인된 한계

1. **중첩 Table:** 현재 Row/Cell 모델에서 정확한 포함 관계·내용을 보장할 수 없어 명시적으로 거부한다. 지원 완료로 기록하지 않는다.
2. **비정상 `<table><img>`:** 기존 JDK ParserDelegator가 셀 밖 이미지를 callback으로 제공하지 않는 입력을 확인했다. 최초 이미지-only 테스트 fixture는 이 비정상 구조여서 기대값을 만족할 수 없었으며, 정상 `<table><tr><td><img>…` 입력으로 교정하여 검증했다. malformed HTML 전체의 무음 유실을 해결했다고 주장하지 않으며 Parser 엔진 교체는 제외 범위다.
3. **빈 목록 항목:** 실제 내용이 없는 항목의 가짜 ID를 만들지 않는다. 생성된 가장 가까운 실제 항목/Section으로 연결하는 현재 모델의 표현 한계를 유지한다.
4. **Streaming:** 완료 검증 전 이미 방출된 prefix를 회수하거나 DB rollback하지 않는다. callback 오류 후 성공 완료를 차단하는 계약을 제공한다.
5. **검증 범위:** 이번 결과는 HTML Parse/Block 단계다. 아직 Chunk 이미지 NPE와 전체 Parse → Block → Chunk 이슈 완료를 검증한 것은 아니다.

## 7. 다음 단계 및 승인 요청

- 2026-09-30 작업지시자가 단계 3 결과와 소스·테스트·보고서 및 관련 작업 문서 커밋을 승인했다.
- 단계 3을 커밋한 뒤 승인된 단계 4: **DOCX·Markdown 포함 관계와 포맷 회귀**를 진행한다.
- 단계 4 이후의 구현·커밋·이슈 종료에는 별도 승인이 필요하다.
