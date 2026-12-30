# 단계 완료 보고서 - Block 부모 계층 무결성 및 부모 기반 Chunk 생성 안정화 Stage 2

## 1. 기본 정보

| 항목 | 내용 |
|---|---|
| 이슈 / 마일스톤 표기 | #58 / m100 |
| 브랜치 | local/task58 |
| 단계 | 2 — 정상 완료 검증과 커스텀 Block 호환성 |
| 대상 모듈 | now-ncf-cmm, now-ncf-parser |
| 작성일 | 2026-09-30 |
| 단계 1 커밋 | 05b2487c4 — Block 계층 검증과 공통 상태 계산 구현 |
| 상태 | 단계 2 구현·검증·그래프 갱신 및 결과 승인 완료. 2026-09-30 단계 2 커밋·단계 3 진행 승인. |

## 2. 승인 및 진행 범위

- 수행·구현계획서와 단계 1 결과는 승인 완료 상태다.
- 2026-09-30 작업지시자 승인에 따라 단계 1 소스·테스트·보고서 및 작업 문서를 `05b2487c4`로 커밋했다.
- 단계 1 커밋 후 `git status`가 깨끗한 것을 확인하고 승인된 단계 2를 시작했다.
- 이번 단계는 정상 종료·실패·취소의 계층 검증 계약과 사용자 Block 호환성만 구현했다.
- 단계 3 포맷별 HTML 생성 수정, 단계 4 DOCX/Markdown 생성 수정, 단계 5 Chunk NPE·본문 검증은 진행하지 않았다.
- 단계 결과 보고 시 단계 2는 미커밋 상태였다. 이후 작업지시자가 단계 2 소스·테스트·보고서 및 관련 작업 문서 커밋을 승인했다. merge·push·GitHub 이슈 수정·종료는 수행하지 않았다.

## 3. 구현 내용

### 3.1 Standard의 정상 완료 검증

`BlockHierarchyProcessor`에서 `finally`의 무조건적인 `finish()` 호출을 제거했다. 모든 Block 수신이 정상 종료한 경우에만 최종 관계 검증을 수행한다.

이전에는 앞선 Block에 미해결 부모가 있고 다음 수신에서 중복 order가 발생하면, 최초 중복 오류가 finally의 없는 부모 오류로 대체됐다. 이제 최초 accept 오류를 보존한다.

`AbstractDocumentParser`의 기존 예외 래핑·source close 코드는 변경하지 않았다. 공개 parse 경로 테스트로 다음을 확인했다.

- 최초 중복 order 오류가 `DocumentParseException.cause`로 유지된다.
- 성공과 오류 모두 source가 닫힌다.
- 전방 부모 참조가 최종 검증된 후에만 Standard 결과가 반환된다.

### 3.2 Streaming의 완료·실패·취소

`AbstractStreamingDocumentParser.HierarchyEmitter`의 완료 처리 순서를 변경했다.

1. DocumentCompleted를 받으면 관계를 검증한다.
2. 검증 성공 후 DocumentCompleted를 downstream에 전달한다.
3. producer가 완료 이벤트 없이 정상 반환하면 종료 전에 관계를 검증한다.
4. 완료 이벤트와 정상 반환이 함께 발생해도 hierarchy finish는 한 번만 호출한다.
5. producer 실패·accept 실패·interruption에서는 불완전 관계를 finish 검증하지 않는다.
6. 취소 상태에서는 추가 이벤트·수신 처리·최종 관계 검증을 생략한다.
7. 성공 완료 뒤 Block·중복 완료·새 시작 이벤트는 계약 오류로 거부한다.

Default resolver의 성공한 finish는 반복 호출에 안전하며, 성공 종료 뒤 accept는 거부한다. Session 인터페이스에도 정상 종료에서만 finish를 호출하는 계약을 명시했다. 별도 abort API는 추가하지 않았다.

기존 Publisher의 demand/cancel/terminal 직렬화 구현은 수정하지 않았으며 관련 13개 회귀 테스트가 유지된다.

### 3.3 커스텀 Block의 원본 보존

내장 record 또는 구조 복사 SPI에 참여하지 않는 기존 사용자 Block은 원본 객체를 그대로 반환한다. 자동 ID 생성·부모 fallback·record 변환·범용 wrapper를 강제하지 않는다.

- ID/parent가 없는 불투명 객체는 독립 항목으로 허용하고 order 유일성을 검증한다.
- ID 없는 객체는 다른 Block의 이름 있는 참조 대상이 될 수 없다.
- 자신의 ID 없이 부모만 있는 객체는 거부한다.
- ID/parent가 명시된 사용자 객체는 내장 Block과 같은 중복·부모 존재·순환·깊이 검증을 받는다.
- HEADING/TITLE/LIST 타입을 반환하는 사용자 객체를 TextBlock이라고 가정해 캐스팅하지 않는다.
- 원본 보존 경로는 사용자 객체의 미해석 계층 정보를 공통 상태에 임의로 등록하지 않는다.

`Blocks.withStructure()`도 구조 변경을 요청하지 않은 불투명 객체는 그대로 반환한다. 복사 기능이 없는 객체에 ID/parent 변경을 명시적으로 요청하면 진단 가능한 오류를 발생시킨다.

### 3.4 선택적 구조 복사 SPI

`BlockStructureCopyable`을 추가했다. 기존 `BlockDTO.Block`과 내장 record 필드·생성자는 변경하지 않았다.

```java
public interface BlockStructureCopyable extends BlockDTO.Block {
    BlockDTO.Block withStructure(String blockId, String parentBlockId);
}
```

참여하는 구현은 같은 구현 타입·본문·추가 필드·order·type·location을 보존하고 원본을 변경하지 않아야 한다.

`Blocks`는 복사 결과에서 다음을 방어적으로 확인한다.

- null 결과 여부
- 구현 클래스, order, type, location의 보존
- 요청한 blockId/parentBlockId 반영
- 원본 객체의 ID·parent·order·type·location 변경 여부

다른 구현 타입으로 바꿔 사용자 필드를 버리는 복사와 잘못된 구조 값은 거부한다. 임의 사용자 payload의 모든 필드를 자동 비교하는 기능은 만들지 않았다. 추가 payload 보존은 SPI 구현 계약과 해당 구현의 테스트로 확보해야 한다.

원본을 잘못 변경한 SPI를 검출하더라도 임의 사용자 객체의 변경을 되돌리지는 않는다. 불변 복사 구현이 계약이며, 불량 구현의 side effect rollback을 보장하지 않는다.

## 4. 관련 파일

| 파일 | 변경 |
|---|---|
| `now-ncf/now-ncf-cmm/src/main/java/com/nowone/ncf/dto/BlockStructureCopyable.java` | 선택적 구조 복사 SPI 신규 |
| `now-ncf/now-ncf-cmm/src/main/java/com/nowone/ncf/dto/Blocks.java` | 복사 참여 판별·원본 보존·복사 결과 검증 |
| `now-ncf/now-ncf-cmm/src/test/java/com/nowone/ncf/dto/BlocksTest.java` | 복사 계약·JSON 형태·내장 payload 보존 테스트 신규 |
| `now-ncf/now-ncf-parser/src/main/java/com/nowone/ncf/parser/structure/BlockHierarchyProcessor.java` | 정상 수신 후 종료 검증 |
| `now-ncf/now-ncf-parser/src/main/java/com/nowone/ncf/parser/structure/BlockHierarchyResolver.java` | Session 정상 종료 계약 문서화 |
| `now-ncf/now-ncf-parser/src/main/java/com/nowone/ncf/parser/structure/BlockHierarchyValidator.java` | 불투명 사용자 객체의 ID/order 처리 |
| `now-ncf/now-ncf-parser/src/main/java/com/nowone/ncf/parser/structure/impl/DefaultBlockHierarchyResolver.java` | 원본 보존·선택적 복사 및 종료 상태 |
| `now-ncf/now-ncf-parser/src/main/java/com/nowone/ncf/parser/streaming/AbstractStreamingDocumentParser.java` | 완료 이벤트 이전 검증·취소·최초 오류 보존 |
| `now-ncf/now-ncf-parser/src/test/java/com/nowone/ncf/parser/structure/BlockHierarchyCompletionTest.java` | Standard processor·session 종료 테스트 신규 |
| `now-ncf/now-ncf-parser/src/test/java/com/nowone/ncf/parser/structure/StandardParserHierarchyCompletionTest.java` | 공개 Standard parse와 source close 검증 신규 |
| `now-ncf/now-ncf-parser/src/test/java/com/nowone/ncf/parser/structure/StreamingHierarchyCompletionTest.java` | 실제 Publisher를 통한 완료·오류·취소 검증 신규 |
| `now-ncf/now-ncf-parser/src/test/java/com/nowone/ncf/parser/structure/CustomBlockHierarchyTest.java` | 사용자 Block 보존·계층·복사 참여 검증 신규 |

## 5. 검증 결과

### 5.1 실패 재현 → 수정 확인

최초 accept 오류 대체, 미검증 DocumentCompleted 전달, 취소 후 관계 검증, 완료 뒤 추가 이벤트 수용, 종료 후 accept 수용, 커스텀 객체의 record 강제 변환, 구조 복사 위반을 테스트로 순차 재현한 뒤 수정했다.

커스텀 구현의 성공 사례와 invalid copy, 원본 mutation, native payload/JSON 회귀는 공개 복사·Resolver 계약으로 검증했다.

### 5.2 최종 테스트

```bash
./gradlew :now-ncf:now-ncf-cmm:test :now-ncf:now-ncf-parser:test --console=plain
```

결과: **BUILD SUCCESSFUL. 총 103개 통과, 실패·오류·skip 없음.**

| 테스트 | 실행 | 실패 |
|---|---:|---:|
| cmm BlocksTest | 11 | 0 |
| parser BlockHierarchyCompletionTest | 4 | 0 |
| parser StandardParserHierarchyCompletionTest | 2 | 0 |
| parser StreamingHierarchyCompletionTest | 14 | 0 |
| parser CustomBlockHierarchyTest | 11 | 0 |
| 단계 1 BlockHierarchyValidatorTest | 27 | 0 |
| 단계 1 DefaultBlockHierarchyResolverTest | 19 | 0 |
| 기존 BackpressurePublisherTest | 13 | 0 |
| 기존 StreamingLevelTest | 2 | 0 |
| 합계 | 103 | 0 |

모듈별 결과는 cmm 11개, parser 92개다. 단계 1의 61개 대비 42개 검증 사례를 추가했다. parameterized test의 각 입력을 별도 사례로 집계했다.

직접 확인한 증거:

- DocumentCompleted 관찰 시점에 finish 검증이 이미 1회 수행됐음.
- 없는 부모는 완료 이벤트 유무와 무관하게 성공 종료를 막음.
- 정상·빈 문서·반복 구독에서 session 격리와 정확히 한 번 완료를 유지함.
- 최초 parser/accept 오류 및 InterruptedException을 보존함. interruption 테스트는 호출 스레드의 interrupt 상태를 확인한 후 원래 상태로 복원함.
- 수신 중 취소와 실행 전 취소에서 성공/오류 terminal을 새로 보내지 않음.
- 사용자 Block의 원본 객체, 추가 필드, 위치, 명시적 관계를 보존함.
- 7종 잘못된 복사 결과와 원본 구조 mutation을 거부함.
- 프로젝트의 `JsonUtil`로 사용자 record JSON의 필드 집합·추가 데이터·round trip을 확인하고, native 7종은 ID/parent 이외의 JSON payload가 동일함을 확인함.

### 5.3 빌드·소비 모듈 컴파일

```bash
./gradlew :now-ncf:now-ncf-cmm:build :now-ncf:now-ncf-parser:build :now-ncf:now-ncf-parser-default:compileJava :now-ncf:now-ncf-chunker-default:compileJava :now-ncf:now-ncf-processing:compileJava --console=plain
```

결과: **BUILD SUCCESSFUL.** cmm/parser 빌드와 parser-default·chunker-default·processing 소비 모듈 컴파일을 확인했다. 본 단계의 코드·테스트 이후 소스 변경은 없으며 통과 근거를 재사용했다.

parser-default·chunker-default 전체 테스트는 아직 재실행하지 않았다. 선행 6건·20건 실패를 해결했다고 주장하지 않는다. Gradle/JDK의 native-access·deprecated 경고는 표시됐지만 빌드 실패는 없으며 설정을 임의로 변경하지 않았다.

### 5.4 그래프 및 정적 확인

- `git diff --check`: 통과.
- `graphify update .`: 최종 소스·테스트 반영 완료. 3,194개 파일을 처리하여 48,796개 노드·92,713개 관계·4,330개 커뮤니티의 `graph.json`과 `GRAPH_REPORT.md`를 갱신했다.
- graphify의 기존 필수 label 누락 등 225건 추출 경고가 남아 있다. 전체 노드 수가 HTML 시각화 한도 5,000개를 초과하여 `graph.html` 생성은 생략됐다. 그래프 품질 경고 정정은 이번 이슈 범위가 아니다.
- 결과 보고 시 단계 2 커밋, merge·push·이슈 종료는 수행하지 않았다. 이후 단계 2 커밋과 단계 3 진행만 승인받았으며 merge·push·이슈 종료 승인은 포함하지 않는다.

## 6. 한계 및 다음 단계

1. Streaming은 문서 전체를 버퍼링하지 않는다. 전방 참조 검증 전에 방출된 Block/Chunk를 회수하거나 DB rollback하는 기능은 제공하지 않는다.
2. 이미 검증된 DocumentCompleted 이후 producer가 별도 오류를 발생시키는 경우 그 오류는 기존 Publisher 계약으로 전달된다. 포맷 구현이 완료 뒤 추가 작업·이벤트를 만들지 않는 계약을 지켜야 한다.
3. 사용자 타입의 기본 Chunker 해석 또는 FLM의 사용자 타입 역직렬화 지원을 새로 만들지는 않았다. 이번 결과는 Parser 후처리·구조 복사·JSON 원본 형태 보존의 호환성이다.
4. 포맷별 빈 Heading·직접 포함 생성은 아직 수정하지 않았다. 다음 단계 3에서 HTML의 실제 동기/Streaming 결과를 검증한다.
5. 단계 2의 완료는 이슈 전체 완료나 전체 Parse → Block → Chunk의 회귀 통과를 의미하지 않는다.

## 7. 승인 요청

- 2026-09-30 작업지시자가 단계 2 결과와 소스·테스트·보고서 및 관련 작업 문서 커밋을 승인했다.
- 단계 2를 커밋한 뒤 승인된 단계 3: **HTML 계층 생성 안정화**를 진행한다.
- 단계 3 이후의 구현·커밋·이슈 종료에는 별도 승인이 필요하다.
