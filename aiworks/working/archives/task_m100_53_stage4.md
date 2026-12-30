# 단계 완료 보고서 - DOCX 파일 파싱 기능 Stage 4

## 1. 기본 정보

| 항목 | 내용 |
|---|---|
| 이슈 번호 | #53 |
| 마일스톤 | m100 |
| 작업 브랜치 | local/task53 |
| 단계 | Stage 4 - 모듈 테스트·빌드 검증 및 문서·작업 상태 갱신 |
| 상태 | 승인 대기 |

## 2. 작업 내용

### 2.1 지정된 Gradle 검증 실행

수행 계획서 §6의 3개 명령과 의존성 트리 모듈 경계 확인을 실행했다. 결과는 §4에 기록한다.

### 2.2 graphify 갱신

`graphify update .`를 실행하여 코드 그래프를 갱신했다.

### 2.3 문서·작업 상태 갱신

- 단계 완료 보고서: `aiworks/working/task_m100_53_stage4.md`
- 최종 결과 보고서: `aiworks/report/task_m100_53_report.md`
- 오늘 할일: `aiworks/todos/todo_20260828.md`의 이슈 #53 상태를 '완료'로 갱신

### 2.4 커밋 정리

AGENTS.md 게이트 규칙에 따라 단계별 소스와 `_stage{N}.md` 커밋, 최종 보고서·할일 커밋은 작업지시자 승인 후 타스크 브랜치(`local/task53`)에서 수행한다. 이번 실행에서는 커밋·스테이징을 수행하지 않았다.

## 3. 변경 파일

| 파일 | 변경 내용 |
|---|---|
| `now-flm/now-flm-parser-default/build.gradle` | POI 5.5.1 의존성 및 버전 오버라이드 |
| `now-flm/now-flm-parser-default/src/main/java/com/nowone/flm/parser/docx/DocxDocumentParser.java` | DOCX 파서 구현체 |
| `now-flm/now-flm-parser-default/src/test/java/com/nowone/flm/parser/docx/DocxFixtureFactory.java` | fixture 헬퍼 |
| `now-flm/now-flm-parser-default/src/test/java/com/nowone/flm/parser/docx/ByteArrayDocumentResource.java` | 자원 해제 검증용 테스트 자원 |
| `now-flm/now-flm-parser-default/src/test/java/com/nowone/flm/parser/docx/DocxDocumentParserSupportTest.java` | 형식 판별 테스트(9개) |
| `now-flm/now-flm-parser-default/src/test/java/com/nowone/flm/parser/docx/DocxDocumentParserTest.java` | 파싱 테스트(26개, 실제 파일 docs/test.docx fixture 포함) |
| `aiworks/plans/task_m100_53_impl.md` | POI 버전 5.5.1 갱신 |
| `aiworks/working/task_m100_53_stage1.md` | Stage 1 완료 보고서 |
| `aiworks/working/task_m100_53_stage2.md` | Stage 2 완료 보고서 |
| `aiworks/working/task_m100_53_stage3.md` | Stage 3 완료 보고서 |
| `aiworks/working/task_m100_53_stage4.md` | 본 단계 완료 보고서 |
| `aiworks/report/task_m100_53_report.md` | 최종 결과 보고서 |
| `aiworks/todos/todo_20260828.md` | 이슈 #53 상태 갱신 |

## 4. 검증 결과

### 4.1 공통 계약 모듈 빌드

```bash
./gradlew :now-flm:now-flm-parser:build
```

결과: **성공** (`BUILD SUCCESSFUL`)

### 4.2 파서 기본 모듈 테스트

```bash
./gradlew :now-flm:now-flm-parser-default:test
./gradlew :now-flm:now-flm-parser-default:test --rerun-tasks   # 최종 신규 실행
```

결과: **성공**

- `DocxDocumentParserSupportTest`: 9개 테스트, failures=0, errors=0
- `DocxDocumentParserTest`: 26개 테스트, failures=0, errors=0(보안 하드 리밋 6종·암호화 입력·선두 잡음 ZIP 테스트 11개, 실제 파일 docs/test.docx fixture 테스트 포함)
- **합계 35개 테스트 모두 통과**

### 4.3 파서 기본 모듈 빌드

```bash
./gradlew :now-flm:now-flm-parser-default:build
```

결과: **성공** (`BUILD SUCCESSFUL`)

### 4.4 모듈 경계 확인

```bash
./gradlew :now-flm:now-flm-parser-default:dependencies --configuration runtimeClasspath
./gradlew :now-flm:now-flm-parser:dependencies --configuration runtimeClasspath
```

결과: **성공**

- `now-flm-parser-default` runtimeClasspath:
  - `org.apache.poi:poi-ooxml:5.5.1`
  - `org.apache.poi:poi:5.5.1`(전이), `org.apache.poi:poi-ooxml-lite:5.5.1`(전이) → POI 아티팩트 5.5.1로 정렬
  - `org.apache.xmlbeans:xmlbeans:5.3.0`(전이, 미고정), `commons-compress:1.28.0`, `curvesapi:1.08`
- `now-flm-parser` runtimeClasspath: **POI 아티팩트 없음** → POI가 `now-flm-parser-default`에만 존재

### 4.5 graphify 갱신

```bash
graphify update .
```

결과: **성공**(부분 경고)

- AST 추출 2,350개 파일, 그래프 재구축(16,547 nodes, 28,416 edges, 1,684 communities)
- `graphify-out/graph.json`, `graphify-out/GRAPH_REPORT.md` 갱신 완료
- `graph.html`은 노드 수 제한(5,000) 초과로 skip
- 콘솔 종료 시 cp949 인코딩으로 tip 메시지의 `—`(em dash) 출력 중 `UnicodeEncodeError` 발생했으나, 그래프 갱신 자체는 완료(파일 타임스탬프로 확인)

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

실제 파일 fixture 테스트(1개 추가): 모듈 `now-flm/now-flm-parser-default/docs/test.docx`(KAIST '단일서비스인증 V3.0 신청서(신규)' Word 문서)를 모듈 상대 경로 `docs/test.docx`로 직접 읽어 `DocxDocumentParser`로 파싱한다. 파싱 성공, 블록 9개(문단 8 + 표 1, 표 27행, 첫 행에 'URL'·'.kaist.ac.kr'), 메타데이터(author 'Chanwoo Kim', created 2013-10-28T08:09:00Z, modified 2018-04-19T05:57:00Z), 통계(문단 8, 표 1, 페이지 캐시 3, word/char 양수)를 검증한다. fixture는 생성·변경하지 않고 기존 파일을 읽기만 한다.

## 6. 남은 리스크 및 후속 후보

| 항목 | 내용 |
|---|---|
| IDE 클래스패스 | Eclipse/LSP가 Gradle refresh 전까지 POI import 미해석을 표시할 수 있음. Gradle 빌드·테스트는 정상 |
| 커밋·병합 | 커밋·스테이징은 미수행. 승인 후 타스크 브랜치에서 단계별 커밋과 merge 전 `git status` 확인 필요 |
| Spring 등록 | `DocxDocumentParser`는 일반 클래스로 구현. `DocumentParserResolver`에 등록하는 스프링 배선은 parser-default 라이브러리 사용처에서 별도 구성 대상 |
| 복잡 OOXML | 중첩 표, 셀 병합, 콘텐츠 컨트롤 등은 제외 범위로 명시 |
| 절대적 시간 제한 | 파서 내부 벽시계 타임아웃 없음. 필요 시 호출 계층(프로세스 외부)에서 적용 |

## 7. 승인 요청

Stage 4 검증과 문서·작업 상태 갱신을 완료했다. 이슈 #53 타스크 완료 및 커밋 진행에 대한 승인을 요청한다.

---

**작성일**: 2026-08-28

**작성자**: AI Agent

**상태**: 승인 대기
