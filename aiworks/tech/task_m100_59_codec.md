# #59 단계 4 저장 JSON 코덱 recovery 검증

## 1. 범위와 판정

- 작성일: 2026-10-02. 작업 위치: `D:\now_works\now-msa`.
- 전달받은 브랜치: `local/task59`. 사용자 일괄 승인 및 recovery 진행 지시에 따라 구현 계획서 단계 4의 codec 범위만 수행했다. Git 조회·조작과 graphify는 지시대로 실행하지 않았다.
- 시작 시 이전 lane의 partial `FlmBlockJsonCodecTest.java`가 존재했다. 이를 읽고 재사용했으며 삭제·교체하지 않았다.
- **codec 담당 범위 완료**: 실제 Gson writer → Jackson 3 codec 검증, legacy 호환, 7종 payload·구조·metadata 보존, nullable storeRef, 배치 간 전방 부모 참조를 검증했다.
- 최종 focused 및 FLM 모듈 전체 실행은 각각 **37개 통과, failures 0, errors 0, skipped 0 / BUILD SUCCESSFUL / exit 0**다. 두 실행은 같은 37개 테스트이며 서로 다른 74개 테스트로 합산하지 않는다.
- 테스트가 production codec 변경 필요성을 입증하지 않았으므로 `FlmBlockJsonCodec.java`는 수정하지 않았다. 모듈 `build.gradle`도 변경하지 않았다. 기존 공통 JUnit 의존성과 processing의 기존 parser-default/chunker-default 전이 의존성만으로 컴파일·실행했다.
- 전체 #59 완료 또는 단계 4 청커 담당 범위 완료를 선언하지 않는다. 최종 cross-format 파이프라인 검증은 상위 통합 담당자가 소유한다.

참조: `aiworks/plans/task_m100_59_impl.md` 단계 4, `aiworks/tech/task_m100_59_baseline.md`, `docs/manual/architecture.md`, `docs/architecture/webui.md`, Parser/Chunker 관련 매뉴얼, `docs/db/dbml/flm.dbml`의 Document/Block JSON 저장 정의. DBML의 문서 Note와 실제 배치 테이블 설명 사이의 기존 불일치는 이번 범위에서 수정하지 않았다.

## 2. 실제 저장·복원 경로 확인

| 접점 | 확인 내용 |
|---|---|
| `DefaultFlmDocumentParseService.toFlmBlockDTO()` | `List<BlockDTO.Block>`을 `JsonUtil.objectToString(blocks)`에 전달하여 `blockContent`에 저장. 첫/마지막 order 및 count·UTF-8 크기를 별도로 저장한다 |
| `DefaultFlmStreamingProcessingSink.toFlmBlockDTO()` | 동일한 실제 Gson writer로 배치 JSON 생성. 저장 크기·배치 분할 정책 유지 |
| `com.nowone.cm.util.json.JsonUtil` | `GsonBuilder.serializeNulls()`, `disableHtmlEscaping()` 및 기존 `LONG_OR_DOUBLE` 숫자 전략. `objectToString()`은 실제 Gson `toJson()`을 사용한다 |
| `FlmBlockJsonCodec.readBlocks()` | `tools.jackson.databind.ObjectMapper`로 배열을 읽고 기존 type 분기 및 record canonical constructor로 decode |
| `FlmBlockBatchPublisher` / `DefaultFlmDocumentRechunkService` | 저장 `batch.getBlockContent()`를 codec으로 읽는다. rechunk는 문서 전체 block order를 0부터 연속 검사한다 |

신규 JSON round-trip은 Jackson끼리 직렬화·역직렬화하는 테스트가 아니다. 실제 운영 writer와 동일한 `JsonUtil.objectToString(List<Block>)`의 문자열을 codec에 직접 전달한다. legacy 변형은 이 writer 결과에서 필드를 제거하거나 null로 변경한다. 저장 서비스/DB를 실제 기동하거나 batch publisher를 end-to-end 실행한 증거로 확대 해석하지 않는다.

## 3. 최종 테스트 구성

| 테스트 메서드 | 실제 실행 수 | 직접 확인 계약 |
|---|---:|---|
| `actualGsonWriterRoundTripsEveryRecord` | 7 | Text/Table/Sheet/Image/Video/Audio/Break의 class, type, order, ID, parent, Location, 전체 payload, metadata 및 외곽 Map 불변성 |
| `legacyMissingAndNullMetadataUseRecordNormalization` | 7 | parent 있는 legacy, parent·metadata 없는 legacy, 명시적 null parent·metadata. 빈 metadata와 payload 유지, 부모 추론 없음 |
| `missingTypeRetainsExistingPayloadInference` | 6 | Text/Table/Sheet/Image/Video/Audio의 기존 payload 기반 fallback과 metadata 유지 |
| `everyTextTypeAndItsAttributesSurviveGsonStorage` | 7 | TITLE/HEADING/PARAGRAPH/LIST/QUOTE/CODE/UNKNOWN, TextAttrs와 metadata |
| `bothBreakTypesSurviveGsonStorage` | 2 | PAGE_BREAK/SECTION_BREAK, 위치·부모·metadata |
| `nullableStoreRefsSurviveActualWriterAndMissingLegacyField` | 3 | Image/Video/Audio의 직접 Gson→codec null storeRef 및 legacy 필드 누락 |
| `mixedRecordBatchPreservesEveryPayloadAndContinuousOrder` | 1 | 한 실제 저장 JSON 배열에 혼합 7종, 0..6 순서·payload·metadata 및 반환 List 불변성 |
| `idsAndForwardParentsSurviveSeparateStoredBatchesWithoutReordering` | 1 | 첫 배치 child/sibling → 다음 배치 parent, 0..2 순서·ID·부모·payload·metadata 보존 |
| `legacyDecodeAndRechunkDoNotSynthesizeBlockParents` | 1 | legacy heading/body → Document → Default/ParentChild 동기 청킹. 본문·IDs/orders·start/endLocation·refs 존재 및 재저장 후 null Block parent 유지 |
| `nullableLocationAndAttributesRemainCompatible` | 1 | null Location, 누락 ID/parent/type, `TextAttrs.EMPTY`, 빈 metadata |
| `emptyInputAndExistingInvalidShapeBehaviorRemainCompatible` | 1 | null/blank/빈 배열, 배열 아닌 JSON 및 판별 불가능한 Block의 기존 거부 |
| **합계** | **37** | 실패·오류·skip 없음 |

회수한 partial에 혼합 7종 배치 테스트를 추가하고, type fallback·Text/Break 타입·nullable media·배치 간 전방 참조에도 원본 metadata를 직접 비교하도록 보강했다.

payload는 ID/parent/metadata를 제외한 전체 record 직렬화 필드를 재귀 비교하고 class/type/order/Location 및 ID/parent를 별도로 비교한다. metadata는 원본 Map과 decoded Map을 직접 비교한다. 중첩 Map/List, 문자열, boolean, 빈 Map, 정수, `9007199254740993L`, Float/Double 및 `BigDecimal("123.125")` fixture를 사용했다. 숫자는 `BigDecimal(Number.toString()).compareTo()`로 JSON 의미를 비교하며 concrete Number class 동일성을 요구하지 않는다.

## 4. 실제 명령·실행 이력

명령은 모두 저장소 루트에서 PowerShell로 실행했다. Gradle timeout은 각 240,000ms였고 시간 초과는 없었다. 실행 전 `Test-Path -LiteralPath "D:\now_works\now-msa\now-flm\now-flm-service-default"`는 True였다.

| 순서 | 실제 명령 | 결과 |
|---|---|---|
| 1 | `.\gradlew.bat :now-flm:now-flm-service-default:test --tests '*FlmBlockJsonCodecTest' --console=plain` | exit 0 / 3m 14s. 55 tasks 모두 UP-TO-DATE이므로 이번 테스트 실행 증거로 수락하지 않음 |
| 2 | `.\gradlew.bat :now-flm:now-flm-service-default:test --rerun --tests '*FlmBlockJsonCodecTest' --console=plain` | exit 0 / 33s. test 실제 실행, 회수한 partial **36/36 통과**. XML timestamp `2026-10-01T21:21:02.739Z` |
| 3 | `.\gradlew.bat :now-flm:now-flm-service-default:spotlessJavaApply '-PspotlessIdeHook=D:\now_works\now-msa\now-flm\now-flm-service-default\src\test\java\com\nowone\flm\service\ncf\FlmBlockJsonCodecTest.java' --console=plain` | exit 0 / 1m 13s. `IS DIRTY`, apply SKIPPED. 형식 적용 성공으로 기록하지 않음 |
| 4 | `.\gradlew.bat :now-flm:now-flm-service-default:spotlessJavaApply --init-script "now-flm/now-flm-service-default/src/test/codec-format.gradle" --console=plain` | exit 0 / 6s. 변경 테스트 한 파일만 Palantir formatter 적용 |
| 5 | `.\gradlew.bat :now-flm:now-flm-service-default:spotlessJavaCheck --init-script "now-flm/now-flm-service-default/src/test/codec-format.gradle" :now-flm:now-flm-service-default:compileTestJava --rerun :now-flm:now-flm-service-default:test --rerun --tests '*FlmBlockJsonCodecTest' --console=plain` | exit 0 / 19s. 형식 check UP-TO-DATE, **compileTestJava와 focused test 실제 실행, 37/37 통과**. XML timestamp `2026-10-01T21:27:35.544Z` |
| 6 | `.\gradlew.bat :now-flm:now-flm-service-default:compileJava --rerun :now-flm:now-flm-service-default:test --rerun --console=plain` | exit 0 / 21s. **production compileJava 및 필터 없는 모듈 전체 test 실제 실행, 37/37 통과**. XML timestamp `2026-10-01T21:28:32.884Z` |

형식 제한용 임시 init script는 허용된 `src/test/codec-format.gradle`에 만들었다가 명령 5 후 삭제했다. 최종 변경 파일에 남아 있지 않다. 내용은 다음과 같이 해당 모듈의 Java target을 변경 테스트 하나로 제한하는 설정뿐이었다.

```groovy
gradle.projectsEvaluated {
    def codecProject = gradle.rootProject.project(':now-flm:now-flm-service-default')
    codecProject.spotless.java {
        target 'src/test/java/com/nowone/flm/service/ncf/FlmBlockJsonCodecTest.java'
    }
}
```

최종 전체 실행의 XML 디렉터리에는 `TEST-com.nowone.flm.service.ncf.FlmBlockJsonCodecTest.xml` 한 suite만 존재했다. tests=37, failures=0, errors=0, skipped=0 및 새 timestamp를 직접 읽어 확인했다. 기존 XML 또는 최초 UP-TO-DATE를 신규 실행으로 보고하지 않는다.

- XML: `now-flm/now-flm-service-default/build/test-results/test/TEST-com.nowone.flm.service.ncf.FlmBlockJsonCodecTest.xml`
- HTML: `now-flm/now-flm-service-default/build/reports/tests/test/index.html`
- Gradle 문제 보고: `build/reports/problems/problems-report.html`
- 별도 콘솔 로그 파일은 생성하지 않았다. 실제 exit·명령·task 상태는 recovery 터미널 출력과 이 문서에 기록했다. XML/HTML은 후속 실행에 덮어써질 수 있다.

## 5. 초기 실패 이력·기준선·제한

- 사용자 인계에 따르면 이전 codec lane은 usage limit으로 terminal failed, `task_result` 텍스트 없음 / `task_status` unknown이었다. 이를 테스트 실패나 성공으로 해석하지 않는다. 이전 lane의 최초 컴파일/assertion 실패 내역은 복구 가능한 출력이 없어 **미확인**이며 이름·원인을 추정하지 않는다.
- 이번 recovery에서 컴파일 또는 테스트 실패는 관찰되지 않았다. 첫 명령은 UP-TO-DATE였고, 강제 재실행에서 partial 36건 및 보강 후 37건의 실제 성공을 확보했다. 동시 chunk lane 편집으로 인한 transient compile 실패도 이번 명령에서는 관찰되지 않았다.
- 별도 기준선은 295개 중 8개 실패 / BUILD FAILED이며 FLM은 `test NO-SOURCE`였다. 이번 FLM 37건은 실제 실행으로 기준선 공백을 메우는 증거다. 의존 NCF 모듈의 compile/jar가 수행되거나 UP-TO-DATE인 것은 그 모듈 테스트 성공을 의미하지 않는다.
- 전달된 core 78건 / parser 137건 성공 및 parser-default 131건 중 기존 6개 실패는 이 lane이 재실행한 결과가 아니다. 이번 FLM 성공으로 그 실패를 해결했다고 주장하지 않는다.
- type 없는 Break JSON에는 payload 판별 근거가 없으므로 기존 fallback을 확장하지 않았다. 지원되는 여섯 payload 종류만 type 누락 테스트를 수행했다.
- nullable refs/Location 및 legacy metadata null을 다루지만 arbitrary 객체 직렬화, 모든 BigDecimal 정밀도, metadata deep freeze, 바이너리 호환 또는 새 unknown-field 정책을 보장하지 않는다.
- codec 배치 혼합 fixture의 `parent-id`는 외부 부모 식별 문자열 보존을 검증하는 값이다. codec은 hierarchy validator가 아니므로 이 fixture를 유효 문서 구조 검증 증거로 사용하지 않는다. 별도 배치 전방 참조 fixture는 실제 후속 parent ID를 사용한다.
- 저장 배치 크기·CLOB·DB/JPA/schema/SPI·runtime 의존성·order normalization·hierarchy inference를 변경하지 않았다. DBML·매뉴얼도 변경하지 않았다.
- Git 상태/HEAD는 금지 지시로 새로 조회하지 않았다. 검증 대상은 전달된 `local/task59`의 작업 트리 및 동시 진행 lane 변경이 포함된 현재 클래스패스다.
- **남은 상위 범위**: 최소 7포맷의 Parse → 실제 저장 JSON → codec decode → Default/ParentChild Chunk 통합, 지원 Streaming 비교 및 단계 4/5 최종 통합 판정. codec 자체의 지정 검증에는 남은 blocker가 없다.
