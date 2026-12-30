# 단계 완료 보고서 - DOCX 파일 파싱 기능 Stage 2

## 1. 기본 정보

| 항목 | 내용 |
|---|---|
| 이슈 번호 | #53 |
| 마일스톤 | m100 |
| 작업 브랜치 | local/task53 |
| 단계 | Stage 2 - 지원 형식 판별, 자원 관리, 메타데이터 및 문단 변환 구현 |
| 상태 | 승인 대기 |

## 2. 작업 내용

### 2.1 `DocxDocumentParser` 구현

`now-flm/now-flm-parser-default/src/main/java/com/nowone/flm/parser/docx/DocxDocumentParser.java`를 추가했다.

- `DocumentParser` 구현, `getOrder()` = `DEFAULT_ORDER`(100)
- 상수: `DOCX_EXTENSION = "docx"`, `DOCX_MIME_TYPE = "application/vnd.openxmlformats-officedocument.wordprocessingml.document"`

**지원 판별(`supports`)**:
- `fileName`이 null이 아니고 소문자 변환 후 `.docx`로 끝나면 `true`
- 또는 `contentType`이 null이 아니고 DOCX MIME과 일치하면 `true`(MIME 파라미터 `; charset=...` 허용)
- 그 외(null 필드, 다른 확장자/MIME, null 컨텍스트)는 예외 없이 `false`

**자원 관리(`parse`)**:
- try-with-resources로 `context.resource().openStream()`을 해제하고, 열린 스트림에서 최대 25 MiB+1 바이트까지만 읽어 유한 버퍼로 만든 뒤 `XWPFDocument(ByteArrayInputStream)`으로 파싱한다(선언 크기 불신, 입력 하드 리밋 독립 강제)
- `context` 또는 `resource`가 null이면 `DocumentParseException`
- `IOException`은 "Failed to read DOCX", 기타 `RuntimeException`(POI 파싱 실패 계열)은 "Failed to parse DOCX"로 감싸 `DocumentParseException`으로 변환(이미 `DocumentParseException`이면 재포장 방지)
- POI 기본 ZIP bomb·XXE 보호 설정은 변경·해제하지 않음

**메타데이터 변환**:
- `POIXMLProperties.CoreProperties`에서 title/subject/creator/description/language/created/modified를 읽어 `ParseDTO.Metadata`로 변환
- 언어는 `getUnderlyingProperties().getLanguageProperty()`(Optional)로, 시각은 `Date → Instant`로 변환(값 없으면 null)
- Custom Properties는 5.5.1 API에 맞춰 XMLBeans `CTProperties#getPropertyList()`를 순회하여 이름→문자열 값 맵 구성(lpwstr/lpstr/bstr/i4/i8/r8/bool/date/filetime/decimal 우선 순위)

**문단 변환**:
- `XWPFDocument#getBodyElements()` 단일 순회에서 `XWPFParagraph`를 `BlockDTO.TextBlock`으로 변환
- `type` = 문단 스타일 ID 기준: `Title` → TITLE, `Heading` 접두어 → HEADING, 그 외 → PARAGRAPH
- `order` = 문단·표가 공유하는 body 요소 인덱스(0부터 1씩 증가)
- 표(`XWPFTable`)도 동일 순회에서 `BlockDTO.TableBlock`으로 변환하도록 구현(전용 테스트는 Stage 3)

### 2.2 테스트 기반 구성

| 파일 | 내용 |
|---|---|
| `DocxFixtureFactory.java` | XWPFDocument로 DOCX 바이트를 프로그래밍 방식 생성(바이너리 fixture 대체): 문단 문서, 메타데이터 문서, 빈 문서, 혼합 문서, 페이지 수 캐시 문서, 손상 바이트, 잘린 ZIP |
| `ByteArrayDocumentResource.java` | 닫힘 여부를 추적하는 인메모리 `DocumentResource` |
| `DocxDocumentParserSupportTest.java` | 지원 판별 9개 테스트 |
| `DocxDocumentParserTest.java` | 메타데이터·문단·빈 문서·자원 처리 6개 테스트(Stage 2 범위) |

## 3. 변경 파일

| 파일 | 변경 내용 |
|---|---|
| `now-flm/now-flm-parser-default/src/main/java/com/nowone/flm/parser/docx/DocxDocumentParser.java` | 신규 파서 구현체 |
| `now-flm/now-flm-parser-default/src/test/java/com/nowone/flm/parser/docx/DocxFixtureFactory.java` | 신규 fixture 헬퍼 |
| `now-flm/now-flm-parser-default/src/test/java/com/nowone/flm/parser/docx/ByteArrayDocumentResource.java` | 신규 테스트 자원 헬퍼 |
| `now-flm/now-flm-parser-default/src/test/java/com/nowone/flm/parser/docx/DocxDocumentParserSupportTest.java` | 신규 지원 판별 테스트 |
| `now-flm/now-flm-parser-default/src/test/java/com/nowone/flm/parser/docx/DocxDocumentParserTest.java` | 신규 파싱 테스트 |
| `aiworks/working/task_m100_53_stage2.md` | 본 단계 완료 보고서 |

## 4. 검증 결과

### 4.1 모듈 테스트

```bash
./gradlew :now-flm:now-flm-parser-default:test
```

결과: **성공**

- `DocxDocumentParserSupportTest`: 9개 테스트 통과(failures=0, errors=0)
  - `.docx`/`.DOCX`/`Report.Docx` 확장자, DOCX MIME, MIME 파라미터, 확장자/MIME 상호 보완 → `true`
  - `.txt`, `application/pdf`, null 필드, null 컨텍스트 → `false`(예외 없음)
- `DocxDocumentParserTest`: 6개 테스트 통과(failures=0, errors=0)
  - 문단 문서 → TITLE/HEADING/PARAGRAPH 블록 및 order·텍스트 검증
  - Core(제목·주제·작성자·설명·언어·생성·수정 시각) 및 Custom(dept=플랫폼팀) 메타데이터 검증
  - 빈 문서 → 빈 blocks/properties, 0 통계, pageCount null
  - 파싱 성공 후 입력 스트림 닫힘 검증
  - null resource → `DocumentParseException`
  - `openStream` 실패 → `DocumentParseException`(cause: IOException)

### 4.2 공통 계약 미변경 확인

`now-flm/now-flm-parser` 소스는 이번 단계에서 수정하지 않았다. 공통 계약 모듈 빌드는 Stage 1에서 통과 상태이며 Stage 4에서 최종 재검증한다.

## 5. 차단 수정 반영: 보안 하드 리밋

오케스트레이터 승인 차단 수정으로 파서-로컬 하드 리밋 6종이 추가되었고, 단위 테스트로 검증했다(Stage 3 및 후속 차단 수정 반영).

- 입력(압축) 25 MiB — `DocumentResource.size()`는 조기 거부에만 사용하며, 열린 스트림에서 최대 25 MiB+1 바이트까지만 읽어 독립적으로 강제한다(선언 크기를 신뢰하지 않음).
- ZIP 누적 해제 크기 100 MiB, ZIP 엔트리 10,000개 — XWPF 생성 전 같은 `byte[]`에 대해 `ZipInputStream` 프리플라이트로 강제(고정 버퍼, 내용 미보류, 엔트리 close, 오버플로 안전 카운터). ZIP 로컬 헤더 서명은 선두 스캔 범위(scan window) 4096바이트 안에서 탐색하고, 4바이트 서명이 온전히 들어가는 최대 로컬 헤더 시작 오프셋은 4092바이트다. 발견된 오프셋부터 프리플라이트한다(최종 차단 수정). 비-ZIP OLE2 CFB(암호화 DOCX)는 통과시켜 원인 보존
- 누적 출력 문자 5,000,000자(문단·표 셀·메타데이터/속성 문자열 포함)
- 블록 20,000개(문단+표), 표 셀 100,000개
- 리밋 초과는 데이터 보류 전 원인 없는 `DocumentParseException`으로 거부하고, 카운터는 오버플로 안전 `long`(`Math.addExact`) 사용
- 암호화 DOCX/OLE2 패키지는 비밀번호 없이 파싱 시 POI 원인(`OLE2NotOfficeXmlFileException`)과 함께 거부됨(테스트 검증)
- 파서 내부에는 벽시계 타임아웃이 없음. 절대적 시간 제한은 호출 계층(프로세스 외부)에서 적용해야 함

## 6. 참고 사항

- POI 5.5.1에서 `CustomProperties#getProperties()` 리스트 API가 제거된 대신 XMLBeans `CTProperties#getPropertyList()`를 사용했다(Stage 1에서 확인한 사항).
- IDE(Eclipse/LSP)에서는 Gradle 클래스패스 컨테이너가 새 POI 의존성을 아직 반영하지 않아 `org.apache.poi` import 미해석이 표시될 수 있으나, Gradle 컴파일·테스트는 정상이다. IDE에서 Gradle refresh 시 해소된다.

## 7. 승인 요청

Stage 2 구현 및 대상 검증을 완료했다. 다음 단계 진행에 대한 승인을 요청한다.

---

**작성일**: 2026-08-28

**작성자**: AI Agent

**상태**: 승인 대기
