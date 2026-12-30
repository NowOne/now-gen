# 단계 완료 보고서 - DOCX 파일 파싱 기능 Stage 3

## 1. 기본 정보

| 항목 | 내용 |
|---|---|
| 이슈 번호 | #53 |
| 마일스톤 | m100 |
| 작업 브랜치 | local/task53 |
| 단계 | Stage 3 - 표 변환, 통계 계산, 예외 처리 구현 |
| 상태 | 승인 대기 |

## 2. 작업 내용

### 2.1 표 변환(Stage 2에 구현, Stage 3에서 전용 테스트로 검증)

`DocxDocumentParser.toBlocks()`는 `XWPFDocument#getBodyElements()`를 단일 순회하며 `XWPFTable`을 `BlockDTO.TableBlock`으로 변환한다.

- `rows` = 행(`getRows()`)별 셀 텍스트(`cell.getText()`) 수집한 `List<List<String>>`
- `name` = `null`(표 캡션 추출은 범위 제외)
- `order` = 문단과 공유하는 body 요소 인덱스 → 문단·표가 교차하는 원본 순서 보존

### 2.2 통계 계산

`ParseDTO.Statistics` 구성:

- `paragraphCount` = 변환된 문단 블록 수
- `tableCount` = 변환된 표 블록 수
- `wordCount` = 문단·표 셀 전체 텍스트를 공백 기준 분할한 토큰 수
- `characterCount` = 문단·표 셀 전체 텍스트의 문자 수
- `pageCount` = 확장 속성(`ExtendedProperties#getPages()`) 캐시값만 전달, 값이 없거나 0이면 `null`(미확정)
- `imageCount` = `null`, `sheetCount` = `null`(이번 범위에서 계산하지 않음)

### 2.3 예외·자원 처리

- try-with-resources로 `InputStream`과 `XWPFDocument`를 함께 해제(실패 경로 포함)
- `IOException`·`RuntimeException` 계열(POIXMLException, EncryptedDocumentException, NotOfficeXmlFileException 등)을 `DocumentParseException`으로 변환
- `context`/`resource` null 검증
- POI 기본 ZIP bomb·XXE 보호 설정은 변경·해제하지 않음

### 2.4 Stage 3 테스트 추가

`DocxDocumentParserTest`에 8개 테스트를 추가했다.

| 테스트 | 검증 내용 |
|---|---|
| 혼합 문서 순서 보존 | 문단→표→문단→표(4블록)의 type·order·내용이 원본 순서와 일치 |
| 문단 문서 통계 | paragraphCount=3, tableCount=0, wordCount=8, characterCount=28, image/sheet null, pageCount null |
| 혼합 문서 통계 | paragraphCount=2, tableCount=2, wordCount=8, characterCount=24(표 셀 텍스트 포함) |
| 페이지 수 캐시값 | 확장 속성 Pages=5 저장 시 pageCount=5 |
| 페이지 수 없음/0 | 캐시값 없음 및 0이면 pageCount null |
| 손상 바이트 | 임의 바이트 DOCX → `DocumentParseException` |
| 잘린 ZIP | 정상 문서 절반을 자른 입력 → `DocumentParseException` |
| 실패 시 자원 해제 | 파싱 실패 후에도 입력 스트림 닫힘 검증 |

## 3. 변경 파일

| 파일 | 변경 내용 |
|---|---|
| `now-flm/now-flm-parser-default/src/test/java/com/nowone/flm/parser/docx/DocxDocumentParserTest.java` | Stage 3 테스트 8개 추가(총 14개, 차단 수정 반영 후 보안 테스트 9개 포함 총 23개, 최종 차단 수정 후 선두 잡음 ZIP 회귀 테스트 2개 추가로 총 25개) |
| `aiworks/working/task_m100_53_stage3.md` | 본 단계 완료 보고서 |

> 참고: 표 변환·통계·예외 처리 코드는 파서의 응집성을 위해 Stage 2에 함께 구현했으며, 본 단계에서 전용 테스트로 검증했다.

## 4. 검증 결과

### 4.1 모듈 테스트

```bash
./gradlew :now-flm:now-flm-parser-default:test
```

결과: **성공**

- `DocxDocumentParserSupportTest`: 9개 테스트 통과(failures=0, errors=0)
- `DocxDocumentParserTest`: 25개 테스트 통과(failures=0, errors=0) — 원래 14개 + 보안 하드 리밋·암호화 입력 11개(차단 수정 반영, 선두 잡음 ZIP 회귀 테스트 2개 포함)
- 전체 34개 테스트 모두 통과

## 5. 차단 수정 반영: 보안 하드 리밋

오케스트레이터 승인 차단 수정으로 파서-로컬 하드 리밋 6종이 추가되었고, 보안 테스트 11개로 검증했다.

- 입력(압축) 25 MiB — `DocumentResource.size()`는 조기 거부에만 사용하며, 열린 스트림에서 최대 25 MiB+1 바이트까지만 읽어 독립적으로 강제한다(선언 크기를 신뢰하지 않음).
- ZIP 누적 해제 크기 100 MiB, ZIP 엔트리 10,000개 — XWPF 생성 전 같은 `byte[]`에 대해 `ZipInputStream` 프리플라이트로 강제(고정 버퍼, 내용 미보류, 엔트리 close, 오버플로 안전 카운터). ZIP 로컬 헤더 서명은 선두 스캔 범위(scan window) 4096바이트 안에서 탐색하고, 4바이트 서명이 온전히 들어가는 최대 로컬 헤더 시작 오프셋은 4092바이트다. 발견된 오프셋부터 프리플라이트한다(최종 차단 수정). 비-ZIP OLE2 CFB(암호화 DOCX)는 통과시켜 원인 보존
- 누적 출력 문자 5,000,000자(문단·표 셀·메타데이터/속성 문자열 포함)
- 블록 20,000개(문단+표), 표 셀 100,000개 — 블록 검사는 문단·표 분기에서 추가 직전 수행
- 리밋 초과는 데이터 보류 전 원인 없는 `DocumentParseException`으로 거부하고, 카운터는 오버플로 안전 `long`(`Math.addExact`) 사용
- 암호화 DOCX/OLE2 패키지는 비밀번호 없이 파싱 시 POI 원인(`OLE2NotOfficeXmlFileException`)과 함께 거부됨(테스트 검증)
- 파서 내부에는 벽시계 타임아웃이 없음. 절대적 시간 제한은 호출 계층(프로세스 외부)에서 적용해야 함

추가 테스트(11개): 선언 크기 조기 거부, 실제 크기 독립 거부(선언 위장), 출력 문자 리밋, 블록 리밋, 셀 리밋, ZIP 해제 크기 리밋, ZIP 엔트리 리밋, 손상 ZIP 거부, 암호화 DOCX/OLE2 비밀번호 없이 거부, 선두 잡음 ZIP 해제 크기 리밋, 선두 잡음 ZIP 엔트리 리밋. 각각 `DocumentParseException`·결과 없음을 검증했으며, 메시지로 정확한 가드 범주를 확인했다. 선두 스캔 범위(4096바이트) 안 최대 로컬 헤더 시작 오프셋 4092바이트까지 잡음이 앞에 붙은 ZIP도 동일한 캡 메시지·원인 없음으로 거부되는지 검증했다. 선언 크기 조기 거부는 스트림을 열지 않음(닫힘 false 유지)을, 나머지는 스트림 닫힘을 검증했다.

## 6. 남은 리스크 및 후속 작업

| 항목 | 내용 |
|---|---|
| 복잡 OOXML | 중첩 표, 콘텐츠 컨트롤, 셀 병합 등은 이번 범위에서 제외. fixture 기반 지원 범위로 한정 |
| 페이지 수 | 저장된 캐시값만 전달하므로 문서에 값이 없으면 null(미확정). 렌더링 기반 계산은 제외 |
| 다음 단계 | Stage 4: 지정된 Gradle 빌드·테스트 3종, 의존성 트리 모듈 경계 확인, graphify 갱신, 최종 보고서·오늘 할일 갱신 |

## 7. 승인 요청

Stage 3 구현 및 대상 검증을 완료했다. 다음 단계 진행에 대한 승인을 요청한다.

---

**작성일**: 2026-08-28

**작성자**: AI Agent

**상태**: 승인 대기
