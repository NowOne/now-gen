# 단계 완료 보고서 - Streaming 계약 및 동기 처리 동등성 Stage 1

## 1. 기본 정보

| 항목 | 내용 |
|---|---|
| 이슈 번호 | #56 |
| 마일스톤 | m100 |
| 작업 브랜치 | local/task56 |
| 대상 모듈 | now-cm-parser, now-cm-parser-default |
| 단계 | Stage 1 - StreamingLevel NONE 정정 및 레벨 테스트 |
| 상태 | 완료 |

## 2. 작업 내용

- `StreamingDocumentParser` SPI 기본값을 `StreamingLevel.FULL` → `StreamingLevel.NONE`으로 변경했다(구현체가 레벨을 선언하지 않으면 안전한 NONE).
- `StandardStreamingDocumentParser.getStreamingLevel()`을 `FULL` → `NONE`으로 정정했다(전체 `ParseDTO.Document`를 먼저 생성하는 호환 adapter).
- `Doc/Hwp/PptStreamingDocumentParser`의 레벨을 `PARTIAL` → `NONE`으로 정정했다(모두 `StandardStreamingDocumentParser`에 위임).
- `StreamingLevel` javadoc을 재정의했다: 기준은 내부 포맷 모델이 아니라 **중간 표준 모델(`ParseDTO.Document`/`DocumentBlock`)의 materialization과 `ParseEvent` emission 방식**이며, auxiliary format model을 적재해도 전체 Document를 만들지 않고 block 이벤트를 증분 발행하면 FULL이 될 수 있다.
- 레벨 현황을 확인했다: `TikaStreamingDocumentParser`는 이미 NONE, Xlsx/Xls/Txt/Pdf/Jsonl/Markdown/Hwpx/Docx/Html/Pptx 등 실제 증분 파서는 `FULL` 유지(이번 범위에서 변경 없음).

## 3. 관련 파일

| 파일 | 내용 |
|---|---|
| `now-cm/now-cm-parser/.../parse/streaming/StreamingDocumentParser.java` | SPI 기본값 `FULL` → `NONE` |
| `now-cm/now-cm-parser/.../parse/streaming/StreamingLevel.java` | javadoc 기준 재정의 |
| `now-cm/now-cm-parser/.../parse/streaming/impl/StandardStreamingDocumentParser.java` | `FULL` → `NONE` |
| `now-cm/now-cm-parser-default/.../doc/DocStreamingDocumentParser.java` | `PARTIAL` → `NONE` |
| `now-cm/now-cm-parser-default/.../hwp/HwpStreamingDocumentParser.java` | `PARTIAL` → `NONE` |
| `now-cm/now-cm-parser-default/.../ppt/PptStreamingDocumentParser.java` | `PARTIAL` → `NONE` |
| `now-cm/now-cm-parser/src/test/java/com/nowone/cm/parser/parse/streaming/StreamingLevelTest.java` | Standard adapter·SPI 기본값 NONE 검증 2개 |
| `now-cm/now-cm-parser-default/src/test/java/com/nowone/cm/parser/streaming/LegacyStreamingLevelTest.java` | Doc/Hwp/Ppt wrapper NONE 검증 3개 |

## 4. 검증 결과

```bash
./gradlew :now-cm:now-cm-parser:test
```

결과: **성공**

- `StreamingLevelTest` 2건(Standard adapter NONE, SPI 기본값 NONE) 통과.
- `LegacyStreamingLevelTest` 3건(Doc/Hwp/Ppt wrapper NONE)은 parser-default 대상 테스트 클래스 단위로 통과.
- 실제 증분 파서의 `FULL` 레벨은 변경되지 않았다.

## 5. 승인 기록

본 작업은 사용자 사전 일괄 승인(사용자 지시 "모두승인. 마지막까지 완료")에 따라 진행되었다. Stage 1의 StreamingLevel NONE 정정 결과를 기록한다.

## 6. 다음 단계

Stage 2: BackpressurePublisher Flow 계약 보강(single dispatcher ordering/terminal/cancel).

---

**작성일**: 2026-09-11

**작성자**: AI Agent

**상태**: 완료