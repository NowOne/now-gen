# 단계 완료 보고서 - DOCX 파일 파싱 기능 Stage 1

## 1. 기본 정보

| 항목 | 내용 |
|---|---|
| 이슈 번호 | #53 |
| 마일스톤 | m100 |
| 작업 브랜치 | local/task53 |
| 단계 | Stage 1 - 계약 모델 확인 및 POI 의존성·테스트 기반 구성 |
| 상태 | 승인 대기 |

## 2. 작업 내용

### 2.1 계약 모델 적합성 확인(소스 수정 없음)

`now-flm/now-flm-parser` 공통 계약이 DOCX 문단·표 표현에 적합한지 확인했다.

| 계약 모델 | 확인 내용 | 결론 |
|---|---|---|
| `DocumentParser` | `supports(Context)`, `parse(Context)`, `getOrder()`(기본 100) 구조 | 적합. `DocxDocumentParser`가 그대로 구현 |
| `BlockDTO.TextBlock` | `order`, `type`(TITLE/HEADING/PARAGRAPH 한정), `text` | DOCX 문단 표현에 적합. 스타일 기반 타입 매핑과 정합 |
| `BlockDTO.TableBlock` | `order`, `name`, `rows(List<List<String>>)` | DOCX 표(행×셀 문자열) 표현에 적합. `name`은 null 허용 |
| `ParseDTO.Result/Metadata/Statistics` | blocks/metadata/statistics 필드 | 메타데이터·통계 필드가 요구사항과 정합 |
| `DocumentResource` | `openStream()`, `size()` | try-with-resources 대상으로 적합 |
| `DocumentParseException` | `(String)`, `(String, Throwable)` 생성자 | POI 예외를 감싸는 체계로 적합 |

**결론: 공통 계약 변경 불필요.** DOCX 파싱에 필요한 모든 필드를 기존 DTO로 표현할 수 있다.

### 2.2 POI 의존성 추가

`now-flm/now-flm-parser-default/build.gradle`에 Apache POI OOXML 의존성을 추가했다.

- 루트 `build.gradle`의 `poiVersion` 기본값(5.2.5)을 최신 안정 릴리스 **5.5.1**(2025-11-30 공개)로 모듈 `ext`에서 오버라이드했다.
- `implementation "org.apache.poi:poi-ooxml:${poiVersion}"`으로 선언했다.
  - `implementation` 사용으로 외부 모듈에 POI 타입이 노출되지 않는다.
  - `api`가 아니다(모듈 경계 유지).
- XMLBeans 등 전이 의존성은 임의 고정하지 않았다.
- `aiworks/plans/task_m100_53_impl.md`의 5.2.5 참조를 5.5.1로 갱신했다.

### 2.3 테스트 기반 구성 확인

루트 `build.gradle`의 공통 `testImplementation`(JUnit Jupiter, Mockito, AssertJ)과 `useJUnitPlatform()`이 `now-flm-parser-default`에 자동 적용되므로 모듈 단위 추가 테스트 의존성이 불필요함을 확인했다.

## 3. 변경 파일

| 파일 | 변경 내용 |
|---|---|
| `now-flm/now-flm-parser-default/build.gradle` | `poiVersion = '5.5.1'` 오버라이드 및 `poi-ooxml` `implementation` 의존성 추가 |
| `aiworks/plans/task_m100_53_impl.md` | POI 버전 참조 5.2.5 → 5.5.1 갱신(의존성 설계 문구 보강) |
| `aiworks/working/task_m100_53_stage1.md` | 본 단계 완료 보고서 |

## 4. 검증 결과

### 4.1 의존성 해석 확인

```bash
./gradlew :now-flm:now-flm-parser-default:dependencies --configuration compileClasspath
```

결과: **성공**

- `org.apache.poi:poi-ooxml:5.5.1`
  - `org.apache.poi:poi:5.5.1` (전이, 동일 버전 정렬)
  - `org.apache.poi:poi-ooxml-lite:5.5.1` (전이, 동일 버전 정렬)
  - `org.apache.xmlbeans:xmlbeans:5.3.0` (전이, 미고정)
  - `org.apache.commons:commons-compress:1.28.0`, `com.github.virtuald:curvesapi:1.08` (전이)

### 4.2 모듈 컴파일

```bash
./gradlew :now-flm:now-flm-parser-default:compileJava
./gradlew :now-flm:now-flm-parser-default:compileTestJava
```

결과: **성공**

- 두 태스크 모두 `BUILD SUCCESSFUL`

### 4.3 공통 계약 모듈 회귀 확인

```bash
./gradlew :now-flm:now-flm-parser:build
```

결과: **성공**

- `BUILD SUCCESSFUL`, 공통 계약 소스 미변경 상태 유지

### 4.4 모듈 경계 확인

```bash
./gradlew :now-flm:now-flm-parser:dependencies --configuration runtimeClasspath
```

결과: **성공**

- `now-flm-parser`의 runtimeClasspath에 POI 관련 아티팩트 없음 → POI가 `now-flm-parser-default`에만 존재함을 확인

## 5. 차단 수정 반영: 보안 하드 리밋

오케스트레이터 승인 차단 수정으로 파서-로컬 하드 리밋이 추가되었고, 각 리밋은 단위 테스트로 검증했다.

- 입력(압축) 25 MiB — `DocumentResource.size()`는 조기 거부에만 사용하며, 열린 스트림에서 최대 25 MiB+1 바이트까지만 읽어 독립적으로 강제한다(선언 크기를 신뢰하지 않음).
- ZIP 누적 해제 크기 100 MiB, ZIP 엔트리 10,000개 — XWPF 생성 전 같은 `byte[]`에 대해 `ZipInputStream` 프리플라이트로 강제(고정 버퍼, 내용 미보류, 엔트리 close, 오버플로 안전 카운터). ZIP 로컬 헤더 서명은 선두 스캔 범위(scan window) 4096바이트 안에서 탐색하고, 4바이트 서명이 온전히 들어가는 최대 로컬 헤더 시작 오프셋은 4092바이트다. 발견된 오프셋부터 프리플라이트한다(최종 차단 수정). 비-ZIP OLE2 CFB(암호화 DOCX)는 통과시켜 원인 보존
- 누적 출력 문자 5,000,000자(문단·표 셀·메타데이터/속성 문자열 포함)
- 블록 20,000개(문단+표), 표 셀 100,000개
- 리밋 초과는 데이터 보류 전 원인 없는 `DocumentParseException`으로 거부하고, 카운터는 오버플로 안전 `long`(`Math.addExact`) 사용
- 암호화 DOCX/OLE2 패키지는 비밀번호 없이 파싱 시 POI 원인(`OLE2NotOfficeXmlFileException`)과 함께 거부됨(테스트 검증)
- 파서 내부에는 벽시계 타임아웃이 없음. 절대적 시간 제한은 호출 계층(프로세스 외부)에서 적용해야 함

## 6. 남은 리스크 및 후속 작업

| 항목 | 내용 |
|---|---|
| POI 5.5.1 API 확인 | `POIXMLProperties`의 Core/Custom/Extended Properties가 5.5.1에서 중첩 클래스로 제공됨을 확인. 구현 시 해당 API 사용 |
| Custom Properties 열거 | 5.5.1 `CustomProperties`는 `getProperties()` 리스트 API가 없음 → XMLBeans `CTProperties#getPropertyList()` 순회로 대체 |
| 다음 단계 | Stage 2: `DocxDocumentParser` 구현(지원 판별·자원 관리·메타데이터·문단 변환) 및 단위 테스트 |

## 7. 승인 요청

Stage 1 구현 및 대상 검증을 완료했다. 다음 단계 진행에 대한 승인을 요청한다.

---

**작성일**: 2026-08-28

**작성자**: AI Agent

**상태**: 승인 대기
