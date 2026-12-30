# 최종 결과 보고서 - DOCX 파일 파싱 기능

## 1. 기본 정보

| 항목 | 내용 |
|---|---|
| 이슈 번호 | #53 |
| 이슈 제목 | DOCX 파일을 파싱하는 기능 |
| 마일스톤 | m100 |
| 작업 브랜치 | local/task53 |
| 대상 도메인 | now-flm |
| 대상 모듈 | now-flm-parser-default |
| 상태 | 승인 대기 |

## 2. 작업 요약

`now-flm-parser-default`에 `DocumentParser` 구현체(`DocxDocumentParser`)를 추가하여 DOCX 파일의 메타데이터, 문단, 표 및 구조 기반 통계를 공통 `ParseDTO.Result`로 변환한다. Apache POI XWPF(최신 안정 릴리스 5.5.1)를 사용하며, 공통 계약(`now-flm-parser`)은 변경하지 않는다.

## 3. 주요 변경 내용

### 3.1 의존성

`now-flm/now-flm-parser-default/build.gradle`

- 루트 기본값(`poiVersion` 5.2.5)을 최신 안정 릴리스 **5.5.1**로 모듈 `ext`에서 오버라이드
- `implementation "org.apache.poi:poi-ooxml:${poiVersion}"` 추가(외부 모듈에 POI 노출 방지)
- XMLBeans 등 전이 의존성 미고정, POI 아티팩트는 5.5.1로 정렬(`poi`, `poi-ooxml-lite` 전이)

### 3.2 파서 구현체

`now-flm/now-flm-parser-default/src/main/java/com/nowone/flm/parser/docx/DocxDocumentParser.java`

- `DocumentParser` 구현, `getOrder()` = `DEFAULT_ORDER`(100)
- **지원 판별**: `.docx` 확장자(대소문자 무시) 또는 DOCX MIME 타입(`application/vnd.openxmlformats-officedocument.wordprocessingml.document`, MIME 파라미터 허용)으로 `supports()` 판별. null 필드·다른 형식은 예외 없이 `false`
- **순서 보존**: `XWPFDocument#getBodyElements()` 단일 순회로 문단·표를 공유 인덱스 순서로 `DocumentBlock` 변환
- **블록 매핑**: 문단은 스타일 ID 기준 `BlockDTO.TextBlock`(Title→TITLE, Heading*→HEADING, 그 외→PARAGRAPH), 표는 `BlockDTO.TableBlock`(행×셀 문자열, name=null)
- **메타데이터**: Core Properties(title/subject/creator/description/language/created/modified→Instant)와 Custom Properties(이름→문자열 맵)를 `ParseDTO.Metadata`로 변환
- **통계**: `ParseDTO.Statistics` — paragraphCount·tableCount·wordCount·characterCount 계산, pageCount는 확장 속성 Pages 캐시값만 전달(없거나 0이면 null), imageCount·sheetCount는 null(범위 제외)
- **보안 하드 리밋(차단 수정 반영, 6종)**: 입력(압축) 25 MiB, ZIP 누적 해제 크기 100 MiB, ZIP 엔트리 10,000개, 누적 출력 문자 5,000,000자, 블록 20,000개, 표 셀 100,000개. `DocumentResource.size()`는 조기 거부에만 사용하고, 열린 스트림에서 최대 25 MiB+1 바이트까지만 읽어 선언 크기와 무관하게 독립적으로 강제한다. ZIP 해제·엔트리 리밋은 XWPF 생성 전 같은 `byte[]`에 대해 `ZipInputStream` 프리플라이트로 강제한다(고정 버퍼, 내용 미보류, 엔트리 close, 오버플로 안전 카운터). ZIP 로컬 헤더 서명은 선두 스캔 범위(scan window) 4096바이트 안에서 탐색하고, 4바이트 서명이 온전히 들어가는 최대 로컬 헤더 시작 오프셋은 4092바이트다. 발견된 오프셋부터 프리플라이트한다(최종 차단 수정 — POI/Commons Compress가 ZIP으로 수용하는 선두 잡음 대응). OLE2 CFB 매직(암호화 DOCX) 등 서명 없는 비-ZIP은 프리플라이트를 통과시켜 XWPF의 원인 예외를 보존한다. 카운터는 오버플로 안전 `long`(`Math.addExact`)이며 리밋 초과는 데이터 보류 전 원인 없는 `DocumentParseException`으로 거부한다.
- **자원·오류**: try-with-resources로 스트림·문서 해제, `IOException`·POI 런타임 예외를 `DocumentParseException`으로 일관 변환, POI 기본 ZIP bomb·XXE 보호 설정 유지. 암호화 DOCX/OLE2 패키지는 비밀번호 없이 POI 원인(`OLE2NotOfficeXmlFileException`)과 함께 거부된다(테스트 검증).
- **시간 제한 한계**: 파서 내부에는 벽시계(wall-clock) 타임아웃이 없다. 크기·개수·엔트리 리밋으로 리소스 고갈은 방지하지만 POI 파싱 소요 시간 자체는 제한하지 않으므로, 절대적 시간 제한이 필요하면 호출 계층(프로세스 외부)에서 적용해야 한다.

### 3.3 테스트

`now-flm/now-flm-parser-default/src/test/java/com/nowone/flm/parser/docx/`

- `DocxFixtureFactory` — XWPFDocument로 DOCX 바이트 생성(바이너리 fixture 대체): 문단/메타데이터/혼합/빈/페이지 수 캐시/손상/잘린 ZIP, 리밋 초과 문서(문자·블록·셀·입력), ZIP 프리플라이트 fixture(해제 100MiB+, 엔트리 10,001, 손상 ZIP, 선두 스캔 범위(4096바이트) 안 최대 로컬 헤더 시작 오프셋 4092바이트까지 잡음이 앞에 붙은 해제·엔트리 초과 ZIP), 암호화 DOCX/OLE2. 문자·블록·셀 fixture는 비압축성(유일) 콘텐츠로 POI ZIP bomb 보호가 아닌 우리 리밋이 원인임을 보장
- `ByteArrayDocumentResource` — 닫힘 여부 추적 자원, 선언 크기 위장 지원
- `DocxDocumentParserSupportTest` — 형식 판별 9개
- `DocxDocumentParserTest` — 파싱·표·통계·예외·자원·보안 리밋 6종·암호화 입력·선두 잡음 ZIP 회귀·실제 파일 fixture(docs/test.docx) 26개

## 4. 산출물

| 구분 | 경로 |
|---|---|
| 수행 계획서 | `aiworks/plans/task_m100_53.md` |
| 구현 계획서 | `aiworks/plans/task_m100_53_impl.md` |
| 단계 보고서 | `aiworks/working/task_m100_53_stage1.md` ~ `stage4.md` |
| 최종 보고서 | `aiworks/report/task_m100_53_report.md` |
| 오늘 할일 | `aiworks/todos/todo_20260828.md` |
| 소스 | `now-flm/now-flm-parser-default/src/main/java/com/nowone/flm/parser/docx/DocxDocumentParser.java` |
| 테스트 | `now-flm/now-flm-parser-default/src/test/java/com/nowone/flm/parser/docx/` |

## 5. 검증 결과

### 5.1 지정된 Gradle 검증

```bash
./gradlew :now-flm:now-flm-parser:build
./gradlew :now-flm:now-flm-parser-default:test
./gradlew :now-flm:now-flm-parser-default:build
```

결과: **모두 성공**

- `:now-flm:now-flm-parser:build` → `BUILD SUCCESSFUL`(공통 계약 미변경 회귀 확인)
- `:now-flm:now-flm-parser-default:test` → 35개 테스트, failures=0, errors=0(신규 실행 `--rerun-tasks` 포함, 실제 파일 docs/test.docx fixture 테스트 포함)
  - 형식 판별 9개, 파싱·표·통계·예외·자원·실제 파일 fixture 15개, 보안 하드 리밋 6종·암호화 입력·선두 잡음 ZIP 회귀 11개
- `:now-flm:now-flm-parser-default:build` → `BUILD SUCCESSFUL`

### 5.2 모듈 경계 확인

```bash
./gradlew :now-flm:now-flm-parser-default:dependencies --configuration runtimeClasspath
./gradlew :now-flm:now-flm-parser:dependencies --configuration runtimeClasspath
```

결과: **성공**

- `now-flm-parser-default`만 POI 직접 의존(`poi-ooxml:5.5.1`, 전이 `poi:5.5.1`, `poi-ooxml-lite:5.5.1`, `xmlbeans:5.3.0`)
- `now-flm-parser` runtimeClasspath에 POI 없음

### 5.3 graphify 갱신

```bash
graphify update .
```

결과: **성공**(부분 경고)

- 16,547 nodes, 28,416 edges, 1,684 communities 재구축
- `graphify-out/graph.json`, `GRAPH_REPORT.md` 갱신(파일 타임스탬프 확인)
- 콘솔 tip 메시지 출력 시 cp949 인코딩 `UnicodeEncodeError` 발생했으나 그래프 갱신 완료에 영향 없음

## 6. 기술 결정 사항

| 결정 | 내용 |
|---|---|
| POI 5.5.1 사용 | 루트 기본값(5.2.5) 대신 최신 안정 릴리스 5.5.1을 모듈 `ext`에서 오버라이드. 프로젝트의 `${poiVersion}` 관례 유지, POI 아티팩트 버전 정렬 |
| Custom Properties 열거 | POI 5.5.1에서 `CustomProperties#getProperties()`가 제거됨 → XMLBeans `CTProperties#getPropertyList()` 순회 및 타입별 값 추출(lpwstr/lpstr/bstr/i4/i8/r8/bool/date/filetime/decimal 우선순위) |
| 블록 타입 매핑 | 문단 스타일 ID 기반(Title/Heading*/기타). 문서 순서·내용 보존을 우선하여 모든 문단을 블록으로 포함 |
| 페이지 수 | 레이아웃 미계산. 확장 속성 캐시값만 전달, 없거나 0이면 null |
| 빈 문단/셀 | 블록 순서 보존을 위해 문단은 모두 포함, 표 셀은 null-safe 처리 |
| 입력 리밋 독립 강제 | `DocumentResource.size()`는 조기 거부에만 사용. 열린 스트림에서 최대 25 MiB+1 바이트까지만 읽고, 초과 시 유한 버퍼 상태에서 거부(선언 크기 불신) |
| ZIP 프리플라이트 | XWPF 생성 전 같은 `byte[]`를 `ZipInputStream`으로 스캔하여 해제 100 MiB·엔트리 10,000 강제. 고정 버퍼·내용 미보류·엔트리 close·오버플로 안전 카운터. ZIP 로컬 헤더 서명은 선두 스캔 범위(scan window) 4096바이트 안에서 탐색하고(4바이트 서명이 온전히 들어가는 최대 로컬 헤더 시작 오프셋 4092바이트) 발견된 오프셋부터 프리플라이트(최종 차단 수정 — POI/Commons Compress 허용 범위 대응). OLE2 CFB 매직(암호화 OLE2) 등 서명 없는 비-ZIP은 통과시켜 XWPF 원인 보존, 손상 ZIP은 거부 |
| 출력·개수 리밋 | 누적 문자 5,000,000자, 블록 20,000개(문단·표 분기에서 추가 직전 검사), 표 셀 100,000개를 오버플로 안전 `long` 카운터(`Math.addExact`)로 보류 전 거부 |
| 암호화 입력 | 표준 암호화(ECMA-376)로 생성한 실제 DOCX/OLE2 패키지를 비밀번호 없이 파싱 → `OLE2NotOfficeXmlFileException` 원인과 함께 거부(테스트 검증) |
| 벽시계 타임아웃 | 파서 내부에 두지 않음. 크기·개수 리밋으로 리소스 고갈은 방지하나, 절대적 시간 제한은 호출 계층(프로세스 외부) 적용 필요 |
| Spring 배선 미포함 | `DocxDocumentParser`는 일반 클래스. `DocumentParserResolver` 등록은 parser-default 사용처(스프링 컨텍스트)에서 별도 구성 대상으로 남김 |

## 7. 영향 범위

| 영역 | 영향 |
|---|---|
| now-flm-parser(공통 계약) | 소스 변경 없음. 빌드 회귀 확인만 수행 |
| now-flm-parser-default | POI 의존성 추가, 파서 구현체 및 테스트 추가 |
| graphify-out | 코드 그래프 갱신(gitignore 대상, 로컬) |

## 8. 남은 리스크 및 후속 후보

| 항목 | 내용 |
|---|---|
| 복잡 OOXML | 중첩 표, 셀 병합, 콘텐츠 컨트롤, 이미지·시트 블록은 제외. 지원 범위는 일반 문단·표로 한정 |
| 페이지 수 정확도 | 저장된 캐시값만 전달. 렌더링 기반 실제 페이지 수는 별도 요구사항 |
| 절대적 시간 제한 | 파서 내부 벽시계 타임아웃이 없다. POI 파싱 소요 시간 자체는 제한되지 않으며, 필요 시 호출 계층(프로세스 외부)에서 타임아웃 적용 |
| ZIP 폭탄 변형 | 해제 100 MiB·엔트리 10,000 리밋으로 일반 ZIP 폭탄은 차단. 선두 스캔 범위(4096바이트) 안 최대 로컬 헤더 시작 오프셋 4092바이트까지 잡음이 앞에 붙은 ZIP도 동일하게 차단(회귀 테스트 검증). 극단적 다중 레이어나 POI 고유 압축 특성은 별도 검토 대상 |
| 스프링 등록 | 파서 빈 배선, `DocumentTextRenderer`/`DocumentChunker` 구현과 결합은 후속 작업 |
| IDE 클래스패스 | Eclipse/LSP에서 Gradle refresh 전까지 POI import 미해석 표시 가능. Gradle 빌드는 정상 |
| 문서 청킹·저장 | 청킹/임베딩/AI/검색 색인/DB 저장/FLM 상태 전이는 이번 범위 제외(수행 계획서와 동일) |

## 9. 최종 결론

#53 작업 범위인 DOCX 파싱 기능을 완료했다. Apache POI XWPF 5.5.1을 `now-flm-parser-default`에 한정하여 도입하고, 형식 판별·문단·표·메타데이터·구조 통계 변환과 자원·예외 처리를 공통 계약만으로 구현했다. 지정된 Gradle 빌드·테스트 3종과 의존성 트리 확인, graphify 갱신을 모두 통과했다.

---

**작성일**: 2026-08-28

**작성자**: AI Agent

**상태**: 승인 대기
