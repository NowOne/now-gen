# 구현 계획서 - DOCX 파일 파싱 기능

## 1. 기본 정보

| 항목 | 내용 |
|---|---|
| 이슈 번호 | #53 |
| 이슈 제목 | DOCX 파일을 파싱하는 기능 |
| 대상 도메인 | now-flm |
| 대상 모듈 | now-flm-parser-default |
| 마일스톤 | V1.0.0 (m100) |
| 작업 브랜치 | local/task53 |
| 우선순위 | P1 |
| 참조 계획서 | `aiworks/plans/task_m100_53.md` (승인 완료) |

## 2. 목표

`now-flm-parser-default`에 `DocumentParser` 구현체(`DocxDocumentParser`)를 추가하여 DOCX 파일의 메타데이터, 문단, 표 및 구조 기반 통계를 공통 `ParseDTO.Result`로 변환한다. `now-flm-parser` 공통 계약(인터페이스·DTO·예외)은 변경하지 않으며, Apache POI 의존성은 `now-flm-parser-default`에만 한정한다.

## 3. 참조 문서

| 문서 | 경로 | 내용 |
|---|---|---|
| 수행 계획서 | `aiworks/plans/task_m100_53.md` | 전체 작업 계획 및 수락 기준 |
| 아키텍처 가이드 | `docs/manual/architecture.md` | Interface-First 원칙, 계층 경계 |
| 공통 파서 계약 | `now-flm/now-flm-parser/src/main/java/com/nowone/flm/parser/` | `DocumentParser`, `DocumentBlock`, `BlockType`, `ParseDTO`, `DocumentResource`, 예외 체계 |
| 루트 빌드 설정 | `build.gradle` | `poiVersion` ext 속성(루트 기본값 5.2.5, `now-flm-parser-default`에서 최신 안정 버전 5.5.1로 오버라이드), JUnit Platform/테스트 의존성 공통 설정 |

## 4. 설계 요약 및 제약

- **의존성**: `now-flm-parser-default/build.gradle`에 `poi-ooxml`만 선언한다. 버전은 Apache POI 최신 안정 릴리스 **5.5.1**(2025-11-30 공개, 루트 기본값 5.2.5 대체)을 사용하도록 모듈 `ext`에서 `poiVersion`을 오버라이드한다. XMLBeans 등 전이 의존성은 임의 고정하지 않으며, POI 아티팩트는 전부 5.5.1로 정렬된다(`poi`, `poi-ooxml-lite`는 `poi-ooxml`의 동일 버전 전이 의존성). `now-flm-parser`와 다른 모듈에는 POI를 노출하지 않는다.
- **순서 보존**: `XWPFDocument#getBodyElements()`를 단일 순회하며 `XWPFParagraph`와 `XWPFTable`을 공유 인덱스로 `DocumentBlock`에 변환한다. `getParagraphs()`/`getTables()` 분리 순회는 사용하지 않는다.
- **지원 판별**: 파일명 확장자(`.docx`, 대소문자 무시) 또는 MIME 타입(`application/vnd.openxmlformats-officedocument.wordprocessingml.document`)으로 판별한다. `null` 필드·미지원 형식은 예외 없이 `false`를 반환한다.
- **메타데이터**: Core Properties(제목, 주제, 작성자, 설명, 언어, 생성·수정 시각)와 Custom Properties를 `ParseDTO.Metadata`로 변환한다. 값이 없으면 `null`/빈 맵으로 유지한다.
- **페이지 수 미계산**: 레이아웃을 계산하지 않는다. 저장된 확장 속성(Extended Properties)의 Pages 캐시값만 전달하며, 값이 없거나 0이면 `null`(미확정)로 처리한다.
- **보안**: 업로드 파일을 신뢰하지 않는다. Apache POI의 기본 ZIP bomb·XXE 보호 설정을 변경하거나 해제하지 않는다.
- **보안 하드 리밋(차단 수정 반영)**: 파서-로컬 하드 리밋 6종을 적용한다.
  - 입력(압축) 25 MiB — `DocumentResource.size()`는 조기 거부에만 사용하고, 열린 스트림에서 최대 25 MiB+1 바이트까지만 읽어 독립적으로 강제한다(선언 크기를 신뢰하지 않음).
  - ZIP 누적 해제 크기 100 MiB, ZIP 엔트리 10,000개 — XWPF 생성 전 같은 `byte[]`에 대해 `ZipInputStream` 프리플라이트로 강제한다(고정 버퍼, 내용 미보류, 엔트리 close, 오버플로 안전 카운터). ZIP 로컬 헤더 서명은 선두 스캔 범위(scan window) 4096바이트 안에서 탐색하고, 4바이트 서명이 온전히 들어가는 최대 로컬 헤더 시작 오프셋은 4092바이트다. 발견된 오프셋부터 프리플라이트한다(POI/Commons Compress가 ZIP으로 수용하는 선두 잡음 대응). 서명이 없는 OLE2 CFB(예: 암호화 DOCX) 등 비-ZIP은 XWPF로 통과시켜 원인 예외를 보존한다.
  - 누적 출력 문자 5,000,000자(문단·표 셀·메타데이터/속성 문자열 포함).
  - 블록 20,000개(문단+표), 표 셀 100,000개 — 블록 검사는 문단·표 분기에서 추가 직전에 수행한다.
  - 모든 카운터는 `long`(overflow-safe, `Math.addExact`)이며 리밋 초과는 데이터를 보류(retain)하기 전에 원인 없는 `DocumentParseException`으로 거부한다.
  - 암호화된 DOCX/OLE2 패키지는 비밀번호 없이 파싱 시 POI 원인(예: `OLE2NotOfficeXmlFileException`)과 함께 `DocumentParseException`으로 거부된다(테스트 검증 완료).
  - 파서 내부에는 벽시계(wall-clock) 타임아웃이 없다. 크기·개수·엔트리 리밋으로 리소스 고갈은 방지하지만, POI 파싱 소요 시간 자체를 제한하지 않으므로 절대적 시간 제한이 필요하면 호출 계층(프로세스 외부)에서 타임아웃을 적용해야 한다.
  - ZIP 선두 잡음 대응(최종 차단 수정): ZIP 로컬 헤더 서명을 선두 스캔 범위(scan window) 4096바이트 안에서 탐색해(4바이트 서명이 온전히 들어가는 최대 로컬 헤더 시작 오프셋 4092바이트) 발견된 오프셋부터 프리플라이트한다. POI/Commons Compress가 ZIP으로 수용하는 잡음(예: SFX 스텁)이 앞에 붙은 입력도 동일하게 차단하고, OLE2 CFB 매직으로 시작하는 암호화 DOCX는 ZIP으로 오인하지 않고 XWPF로 통과시켜 원인 예외를 보존한다.
- **자원·오류**: 입력 `InputStream`과 `XWPFDocument`를 try-with-resources로 관리하고, `IOException`·`POIXMLException`(손상·암호화 OLE2 포함)을 기존 `DocumentParseException`으로 일관되게 변환한다.
- **DTO 적합성**: `BlockDTO.TextBlock`(PARAGRAPH/HEADING/TITLE)과 `BlockDTO.TableBlock`(rows)을 사용한다. 이미지/시트 추출, 표 캡션·중첩 표, 콘텐츠 컨트롤은 이번 범위에서 제외한다. 공통 계약 변경이 필요한 경우 별도 승인 대상으로 분리한다.
- **통계**: paragraphCount·tableCount·wordCount·characterCount만 직접 계산하고, pageCount는 캐시값, imageCount·sheetCount는 `null`로 둔다.
- **블록 타입 매핑**: 문단 스타일 ID가 `Title`이면 TITLE, `Heading`으로 시작하면 HEADING, 그 외는 PARAGRAPH로 매핑한다(fixture에서 스타일을 지정하여 결정적 검증).

## 5. 단계별 계획

### 단계 1: 계약 모델 확인 및 POI 의존성·테스트 기반 구성

**목표**: 기존 block DTO·예외 모델이 DOCX 문단·표 표현에 적합한지 확인하고, `now-flm-parser-default`에 POI 의존성과 테스트 기반을 구성하여 컴파일 가능한 상태를 만든다.

**작업 내용**:

1. 계약 모델 적합성 확인(소스 수정 없음)
   - `now-flm/now-flm-parser/src/main/java/com/nowone/flm/parser/dto/BlockDTO.java`의 `TextBlock`·`TableBlock`이 DOCX 문단(텍스트)·표(행×열 문자열) 표현에 적합한지 확인
   - `DocumentParser`, `ParseDTO`, `DocumentResource`, `DocumentParseException` 계약 확인
   - 적합성 결론을 단계 보고서에 기록(불가피한 계약 변경이 필요한 경우 별도 승인 대상으로 분리)

2. POI 의존성 추가
   - `now-flm/now-flm-parser-default/build.gradle`의 `dependencies` 블록에 추가:
     ```
     implementation "org.apache.poi:poi-ooxml:${poiVersion}"
     ```
   - `api`로 선언하지 않고 `implementation`으로 선언하여 외부 모듈에 POI 타입이 노출되지 않도록 함

3. 테스트 기반 구성
   - 테스트 소스 경로 생성:
     - `now-flm/now-flm-parser-default/src/test/java/com/nowone/flm/parser/docx/DocxFixtureFactory.java` — 테스트에서 XWPFDocument를 프로그래밍 방식으로 생성하여 DOCX 바이트를 만드는 헬퍼(바이너리 fixture 파일 대신 결정적·리포지토리 친화적 방식)
     - `now-flm/now-flm-parser-default/src/test/java/com/nowone/flm/parser/docx/DocxDocumentParserTest.java`, `DocxDocumentParserSupportTest.java` — 빈 골격 클래스(단계 2에서 구현)
   - 루트 `build.gradle`의 공통 `testImplementation`(JUnit Jupiter, Mockito, AssertJ)과 `useJUnitPlatform()`이 자동 적용되므로 모듈 단위 추가 의존성은 불필요함을 확인

**산출물**:
- `now-flm/now-flm-parser-default/build.gradle` 수정
- `now-flm/now-flm-parser-default/src/test/java/com/nowone/flm/parser/docx/DocxFixtureFactory.java` 추가(골격)
- `now-flm/now-flm-parser-default/src/test/java/com/nowone/flm/parser/docx/DocxDocumentParserTest.java`, `DocxDocumentParserSupportTest.java` 추가(골격)

**수용 기준(검증)**:
- `./gradlew :now-flm:now-flm-parser-default:compileJava` 및 `:now-flm:now-flm-parser-default:compileTestJava` 통과
- `./gradlew :now-flm:now-flm-parser:build` 통과(공통 계약 미변경 확인)
- 의존성 트리에서 `poi-ooxml:5.5.1`(전이 `poi:5.5.1`, `poi-ooxml-lite:5.5.1`, XMLBeans) 확인, `now-flm-parser`에는 POI가 없음을 확인

**단계 완료 보고서**:
- `aiworks/working/task_m100_53_stage1.md` 작성 후 작업지시자 승인 요청

---

### 단계 2: 지원 형식 판별, 자원 관리, 메타데이터 및 문단 변환 구현

**목표**: `DocxDocumentParser`의 형식 판별·자원 관리·메타데이터·문단 변환을 구현하고 기본 DOCX fixture로 검증한다.

**작업 내용**:

1. 파서 본체 구현
   - `now-flm/now-flm-parser-default/src/main/java/com/nowone/flm/parser/docx/DocxDocumentParser.java` 추가
   - `com.nowone.flm.parser.DocumentParser` 구현, `getOrder()`은 `DEFAULT_ORDER`(100) 반환
   - 상수 정의: `DOCX_EXTENSION = "docx"`, `DOCX_MIME = "application/vnd.openxmlformats-officedocument.wordprocessingml.document"`

2. `supports(ParseDTO.Context)` 구현
   - `fileName`이 `null`이 아니고 소문자 변환 후 `.docx`로 끝나면 `true`
   - 또는 `contentType`이 `null`이 아니고 DOCX MIME과 일치하면 `true`
   - 그 외(다른 확장자·MIME, `null` 필드)는 예외 없이 `false`

3. `parse(ParseDTO.Context)` 구현(문단·메타데이터 범위)
   - 자원 관리: `try (InputStream in = context.resource().openStream(); XWPFDocument document = new XWPFDocument(in))`
   - 메타데이터 변환: `document.getProperties().getCoreProperties()`에서 title/subject/creator/description/language/created/modified를 읽어 `ParseDTO.Metadata`로 변환. 생성·수정 시각은 `Instant`로 변환하고 값이 없으면 `null` 유지
   - Custom Properties: `getCustomProperties().getProperties()`를 순회하여 이름→문자열 값 `Map<String, String>` 구성(없으면 빈 맵)
   - 문단 변환: `document.getBodyElements()`를 순회하여 `XWPFParagraph`인 경우 `BlockDTO.TextBlock` 생성
     - `text` = 문단 텍스트(`paragraph.getText()`)
     - `type` = 스타일 ID(`paragraph.getStyle()`) 기준 매핑: `Title` → TITLE, `Heading` 접두어 → HEADING, 그 외 → PARAGRAPH
     - `order` = body 요소 공유 인덱스(0부터 1씩 증가)
   - 빈 문서: `blocks`는 빈 리스트, `properties`는 빈 맵으로 반환(예외 아님)

4. 지원 판별·문단·메타데이터 단위 테스트 구현
   - `DocxDocumentParserSupportTest.java`: `.docx`/`.DOCX`/DOCX MIME → `true`, `.txt`/다른 MIME/`null` fileName/contentType → `false`(예외 없음)
   - `DocxDocumentParserTest.java`:
     - `DocxFixtureFactory`로 메타데이터(제목·주제·작성자·설명·언어·생성·수정 시각·custom property)와 문단 2개를 설정한 DOCX 생성
     - 메타데이터 필드·properties 맵 검증
     - 블록 타입(PARAGRAPH)·순서·텍스트 내용 검증
     - 스타일 지정(`Title`, `Heading1`) 시 TITLE·HEADING 매핑 검증
     - 빈 문서 → 빈 `blocks`/빈 `properties`
     - 자원 해제: `openStream()`이 닫힘을 확인하는 스파이 `DocumentResource`로 검증

**산출물**:
- `now-flm/now-flm-parser-default/src/main/java/com/nowone/flm/parser/docx/DocxDocumentParser.java` 추가
- `now-flm/now-flm-parser-default/src/test/java/com/nowone/flm/parser/docx/DocxDocumentParserSupportTest.java` 구현
- `now-flm/now-flm-parser-default/src/test/java/com/nowone/flm/parser/docx/DocxDocumentParserTest.java` 구현(문단·메타데이터 범위)
- `now-flm/now-flm-parser-default/src/test/java/com/nowone/flm/parser/docx/DocxFixtureFactory.java` 구현

**수용 기준(검증)**:
- `./gradlew :now-flm:now-flm-parser-default:test` 실행 시 지원 판별·메타데이터·문단 테스트가 통과한다.
- 공통 계약(`now-flm-parser`) 소스가 변경되지 않는다.
- 기본 fixture의 메타데이터·문단 검증이 통과한다.

**단계 완료 보고서**:
- `aiworks/working/task_m100_53_stage2.md` 작성 후 작업지시자 승인 요청

---

### 단계 3: 표 변환, 통계 계산, 예외 처리 구현

**목표**: body 요소 순서를 보존한 표 변환과 구조 통계, 비정상 입력에 대한 예외·자원 처리를 구현하고 혼합 문서·빈 문서·손상 입력 검증을 통과시킨다.

**작업 내용**:

1. 표 변환 구현(`DocxDocumentParser.parse`)
   - `document.getBodyElements()` 순회에서 `XWPFTable`인 경우 `BlockDTO.TableBlock` 생성
     - `rows` = `List<List<String>>` — 행(`getRows()`)별로 셀 텍스트(`cell.getText()`)를 수집
     - `name` = `null`(표 캡션 추출은 범위 제외)
     - `order` = 문단과 공유하는 body 요소 인덱스 → 문단·표가 교차하는 원본 순서 보존
   - 단일 순회 구조로 문단과 표의 상호 순서를 그대로 유지

2. 통계 계산 구현
   - `ParseDTO.Statistics` 구성
     - `paragraphCount` = 변환된 문단 블록 수, `tableCount` = 변환된 표 블록 수
     - `wordCount` = 전체 블록 텍스트(문단+표 셀)를 공백 기준 분할한 토큰 수
     - `characterCount` = 전체 블록 텍스트의 문자 수
     - `pageCount` = 확장 속성 Pages 캐시값(`document.getProperties().getExtendedProperties()`에서 Pages 읽기) — 값이 없거나 0이면 `null`
     - `imageCount` = `null`, `sheetCount` = `null`(이번 범위에서 계산하지 않음)

3. 예외·자원 처리 구현
   - `try-with-resources`로 `InputStream`과 `XWPFDocument`를 함께 해제(손상·예외 발생 시에도 누수 없음)
   - `IOException`·`POIXMLException`(손상 ZIP, OLE2 암호화 등) 및 기타 파싱 실패를 `DocumentParseException(message, cause)`로 변환
   - `resource`가 `null`이거나 `openStream()`이 실패하는 경우도 `DocumentParseException`으로 처리
   - POI 기본 ZIP bomb·XXE 보호 설정은 변경·해제하지 않음

4. 혼합·빈·비정상 입력 테스트 구현
   - 혼합 문서: 문단→표→문단→표 순서의 fixture에서 블록 `type`·`order`·내용이 원본 순서대로인지 검증
   - 통계: paragraphCount·tableCount·wordCount·characterCount 수치 검증, 확장 속성 Pages가 없거나 0일 때 `pageCount`가 `null`인지 검증
   - 빈 문서: `blocks`·`properties`가 `null`이 아닌 빈 컬렉션, 통계는 0인지 검증
   - 손상 입력: 임의 바이트·잘린 ZIP을 DOCX로 주입하여 `DocumentParseException` 발생 및 스파이 리소스가 닫혔는지 검증

**산출물**:
- `now-flm/now-flm-parser-default/src/main/java/com/nowone/flm/parser/docx/DocxDocumentParser.java` 수정(표·통계·예외 처리)
- `now-flm/now-flm-parser-default/src/test/java/com/nowone/flm/parser/docx/DocxDocumentParserTest.java` 확장(혼합·빈·비정상 입력)
- `now-flm/now-flm-parser-default/src/test/java/com/nowone/flm/parser/docx/DocxFixtureFactory.java` 확장(혼합 문서·확장 속성 설정 지원)

**수용 기준(검증)**:
- `./gradlew :now-flm:now-flm-parser-default:test` 실행 시 혼합 문서·빈 문서·비정상 입력 테스트가 통과한다.
- 문단·표가 교차하는 fixture에서 블록의 `type`·`order`·내용이 원본 순서와 일치한다.
- 페이지 수는 저장된 캐시값만 전달되며 실제 계산값이 아니다.
- 손상·암호화·읽기 실패 입력에서 자원 누수 없이 `DocumentParseException`으로 일관되게 전달된다.

**단계 완료 보고서**:
- `aiworks/working/task_m100_53_stage3.md` 작성 후 작업지시자 승인 요청

---

### 단계 4: 모듈 테스트·빌드 검증 및 문서·작업 상태 갱신

**목표**: 지정된 Gradle 검증을 모두 실행하고 단계 보고서·최종 보고서·오늘 할일을 갱신하여 타스크를 마무리한다.

**작업 내용**:

1. 지정된 Gradle 검증 실행
   - `./gradlew :now-flm:now-flm-parser:build`
   - `./gradlew :now-flm:now-flm-parser-default:test`
   - `./gradlew :now-flm:now-flm-parser-default:build`
   - 모듈 경계 확인: `./gradlew :now-flm:now-flm-parser-default:dependencies --configuration runtimeClasspath`로 POI가 `now-flm-parser-default`에만 존재하는지 확인

2. graphify 갱신
   - `graphify update .`

3. 문서·작업 상태 갱신
   - 단계 완료 보고서: `aiworks/working/task_m100_53_stage4.md`
   - 최종 결과 보고서: `aiworks/report/task_m100_53_report.md`
   - 오늘 할일: `aiworks/todos/todo_20260828.md`의 이슈 #53 상태 갱신

4. 커밋 정리
   - 타스크 브랜치(`local/task53`)에서 단계별 소스 커밋과 함께 `_stage{N}.md`를 커밋하고, 최종 보고서·할일 갱신도 커밋
   - merge 전 `git status`로 미커밋 파일이 없는지 확인

**산출물**:
- Gradle 검증 실행 결과
- `aiworks/working/task_m100_53_stage4.md`
- `aiworks/report/task_m100_53_report.md`
- `aiworks/todos/todo_20260828.md` 갱신

**수용 기준(검증)**:
- 위 3개 Gradle 명령이 모두 통과한다.
- `now-flm-parser-default`만 Apache POI에 직접 의존한다.
- 수행 계획서 `aiworks/plans/task_m100_53.md`의 수락 기준(형식 판별, 구조 보존, 메타데이터, 통계, 빈 문서, 비정상 입력)이 모두 테스트로 검증되었음을 최종 보고서에 기록한다.

**단계 완료 보고서**:
- `aiworks/working/task_m100_53_stage4.md` 작성 후 작업지시자 승인 요청

## 6. 통합 검증 계획

| 검증 항목 | 검증 방법 |
|---|---|
| 모듈 경계 | `now-flm-parser-default`만 Apache POI에 직접 의존하는지 의존성 선언·트리 확인 |
| 형식 판별 | 확장자·MIME·대소문자·미지원 형식·`null` 필드 단위 테스트 |
| 구조 보존 | 문단·표가 교차하는 fixture에서 블록 `type`·`order`·내용 검증 |
| 메타데이터·통계 | fixture의 핵심 속성과 문단·표·문자·단어 수, 페이지 수 캐시값 정책 검증 |
| 안정성 | 빈 문서·손상 입력에서 예외 종류 및 자원 해제 검증 |

```bash
./gradlew :now-flm:now-flm-parser:build
./gradlew :now-flm:now-flm-parser-default:test
./gradlew :now-flm:now-flm-parser-default:build
```

## 7. 게이트 규칙(AGENTS.md 준수)

- 각 단계 완료 후 단계 완료 보고서(`aiworks/working/task_m100_53_stage{N}.md`)를 작성하고 작업지시자 승인을 받기 전까지 다음 단계를 진행하지 않는다.
- 각 단계의 소스 커밋과 함께 해당 단계 완료 보고서를 타스크 브랜치에서 커밋한다.
- 최종 결과 보고서(`aiworks/report/task_m100_53_report.md`)와 오늘 할일(`aiworks/todos/todo_20260828.md`) 갱신도 타스크 브랜치에서 커밋하며, merge 전 반드시 `git status`로 미커밋 파일이 없음을 확인한다.

## 8. 제외 범위

- HWP, HWPX, XLS/XLSX, PDF 및 Apache Tika fallback 구현
- 이미지·시트 블록 추출, 표 캡션·중첩 표, 콘텐츠 컨트롤 등 복잡 OOXML 처리
- 문서 렌더링 기반의 실제 페이지 수 계산(저장된 캐시값만 전달)
- 문서 청킹, 임베딩, AI 요약, 검색 색인 생성, 파싱 결과 DB 저장·FLM 파일 상태 전이
- `now-flm-parser` 공통 계약(인터페이스·DTO·예외) 변경

## 9. 리스크

| 리스크 | 영향 | 대응 |
|---|---|---|
| 현재 block DTO가 DOCX 표 구조를 충분히 표현하지 못함 | 표 정보 유실 | 단계 1에서 DTO 적합성 우선 검토, 불가피한 계약 변경은 별도 승인 대상으로 분리 |
| POI 전이 의존성과 Spring Boot BOM 충돌 | 빌드·런타임 오류 | `poiVersion`(5.5.1) 사용, XMLBeans 미고정, 단계 1에서 의존성 트리 확인 |
| 문서·표 텍스트의 스타일·셀 병합 변형 | 블록 매핑 불일치 | fixture 기반 지원 범위 명시, 복잡 형식은 단계 보고서에 기록 |
| 손상·암호화·대용량 입력 | 자원 고갈·파싱 실패 | POI 기본 보안 제한 유지, try-with-resources 및 `DocumentParseException` 변환 |
| 페이지 수 캐시값 부재 | 통계 오해석 | 캐시값만 전달하고 0·없음은 `null`(미확정) 처리 |
| ZIP 폭탄(과도한 해제/엔트리) | 해제 메모리 고갈 | ZIP 프리플라이트(해제 100 MiB, 엔트리 10,000)로 XWPF 생성 전 차단. 선두 스캔 범위(4096바이트) 안 최대 로컬 헤더 시작 오프셋 4092바이트까지 잡음(leading junk)이 앞에 붙은 ZIP도 동일하게 차단. 비-ZIP 암호화 OLE2는 통과시켜 원인 보존 |
| 절대적 시간 제한 부재 | POI 파싱 소요 시간 자체는 제한되지 않음 | 크기·개수·엔트리 하드 리밋으로 리소스 고갈은 방지. 벽시계 타임아웃은 호출 계층(프로세스 외부)에서 적용 필요 |

---

**작성일**: 2026-08-28
**작성자**: AI Agent
**상태**: 승인 대기
