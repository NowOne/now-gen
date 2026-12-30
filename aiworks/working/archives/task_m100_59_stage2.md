# #59 단계 2 완료보고 — 코어 모델 metadata 및 복사 호환성

## 1. 범위·승인·결과

| 항목 | 내용 |
|---|---|
| 이슈 / 마일스톤 | #59 / m100 |
| 브랜치 / 기준 HEAD | `local/task59` / `d4c1e08ff9a83794bd795068f0097e78c2e470d2` |
| 작성일 | 2026-10-01 |
| 근거 | `aiworks/plans/task_m100_59_impl.md` §2, §3 및 단계 2 |
| 승인 | 사용자 단계 2 구현 지시 및 소스 수정 일괄 승인 |
| 쓰기 범위 | `now-ncf/now-ncf-cmm/**`의 main/test, 본 보고서 |
| 상태 | **코어 구현 및 담당 검증 완료**. 통합 회귀·최종 delta 판정은 부모 작업자 담당 |

기존 cmm 기준선 11개/실패 0개에서 **78개/실패 0개/오류 0개/skip 0개**로 검증했다. 새 테스트 67개와 기존 테스트 11개가 모두 실행되었다. 지정 소비 모듈 6개의 운영 소스 컴파일도 성공했다. 이 단계 결과를 전체 파이프라인 회귀 성공으로 확대하지 않는다.

## 2. 변경 파일과 계약

| 파일 | 변경 |
|---|---|
| `now-ncf/now-ncf-cmm/src/main/java/com/nowone/ncf/dto/BlockDTO.java` | Block default `metadata()` 및 7종 record의 마지막 `Map<String,Object> metadata` component 추가. 이전 canonical 생성자 overload 및 기존 편의/Table 변환 생성자 유지. ID/직접 부모/order/metadata Javadoc 명확화 |
| `now-ncf/now-ncf-cmm/src/main/java/com/nowone/ncf/dto/Blocks.java` | 내장 7종 구조 복사에 metadata 전달. custom SPI 호출 전 외곽 snapshot으로 반환 metadata 및 원본 metadata 변경 검사 |
| `now-ncf/now-ncf-cmm/src/main/java/com/nowone/ncf/dto/BlockStructureCopyable.java` | metadata·사용자 payload 보존 책임 및 외곽 검사/중첩 검사 한계 문서화 |
| `now-ncf/now-ncf-cmm/src/test/java/com/nowone/ncf/dto/BlockMetadataTest.java` | 신규 계약 테스트 67개 |
| `aiworks/working/task_m100_59_stage2.md` | 본 구현·검증·한계 보고 |

### 모델·생성자

- 기존 사용자 Block은 구현을 추가하지 않아도 default `metadata() == Map.of()`를 사용한다.
- `TextBlock`, `TableBlock`, `SheetBlock`, `ImageBlock`, `VideoBlock`, `AudioBlock`, `BreakBlock` 모두 compact constructor에서 `metadata == null ? Map.of() : Map.copyOf(metadata)`를 적용한다.
- 이전 canonical 7개와 기존 편의·Table 변환 18개, 합계 **25개 이전 생성자 시그니처**를 유지했다. 이전 생성자는 빈 metadata를 전달한다.
- 기존 Text type 검증·TextAttrs 기본값, Table/Sheet rows/cells 방어 복사, 이미지/미디어/Table/Sheet type 정규화, Break type 검증을 유지했다. enum·TextAttrs·Location은 변경하지 않았다.
- 소스 호환은 생성자 테스트와 소비 모듈 재컴파일로 확인했다. 바이너리 호환 검증을 수행했다고 주장하지 않는다.

### 복사 SPI

- 내장 7종은 ID/parent만 교체하고 metadata·본문·행/셀·attributes·저장 참조·미디어 속성·location·type·order를 보존한다.
- custom SPI는 기존 class/order/type/location, 요청 ID/parent, 원본 구조 불변 검사에 더해 metadata 보존을 검사한다.
- SPI 호출 전에 `Map.copyOf(block.metadata())`로 원본 외곽 snapshot을 만든다. 반환 Map이 올바르더라도 원본 Map을 제자리 변경하면 거부한다.
- metadata 유실·변경·원본 외곽 변경은 구현 클래스와 metadata 보존 계약이 포함된 `IllegalArgumentException`으로 진단한다.
- 불투명 custom Block은 구조 변경이 없으면 원본을 그대로 반환하는 기존 호환 경로를 유지한다. 기존 default metadata의 custom 복사 구현도 정상 동작한다.

### ID·order·metadata 책임

- blockId는 **현재 Document/파싱 결과 내부 ID**이며 cross-document/cross-version identity가 아니다.
- parentBlockId는 같은 문서의 **직접 부모**이며 root/불확실은 null, 정상 전방 참조를 허용한다. Flat 목록을 부모 선행으로 재정렬하지 않는다.
- order는 문서 전체 비음수·유일·strictly increasing 계약이다. 코어는 `5,9,20` 같은 nonzero/sparse 입력을 허용하고, 공식 Parser/FLM의 0부터 연속 생성·저장과 구별한다.
- 단계 2는 order 검증기 구현이 아니라 모델 Javadoc 및 구조 복사 비재번호화 증거를 제공한다. 실제 Validator/session 입력 검사는 후속 structure/chunk 담당 범위다.
- Parser는 JSON-safe 스칼라·Map·List로 된 **불변 중첩 snapshot**을 만들고 null key/value와 확보하지 못한 속성을 생략한다. TextAttrs의 styleName/headingLevel/listLevel/codeLanguage를 metadata에 중복 저장하지 않는다.
- `Map.copyOf`는 외곽 방어 복사뿐이다. 중첩 Map/List의 deep freeze, 임의 객체 직렬화, 신규 framework/type/dependency는 추가하지 않았다.

## 3. 테스트 증거

| 테스트 | 실제 개수 | 확인한 계약 |
|---|---:|---|
| `preservesJsonSafeImmutableNestedMetadataAsLastComponent` | 7 | 각 record의 마지막 component 이름/type, JSON-safe 중첩 값 및 기존 identity/type/location |
| `normalizesNullMetadataToEmpty` | 7 | 7종 null metadata → 빈 Map |
| `snapshotsInputMapAndRejectsTopLevelMutation` | 7 | 입력 Map 추가/삭제/치환과 분리, 반환 Map put/remove/clear 거부 |
| `rejectsNullMetadataKeysAndValues` | 7 | 외곽 null key/value 거부 |
| `structureCopyPreservesEveryPayloadComponentAndMetadata` | 7 | 7종 record의 ID/parent 이외 **모든 component** 동등성, 원본 identity/metadata 불변. nonempty rows/cells/storeRef/미디어 payload 포함 |
| `retainsEveryLegacyCanonicalConvenienceAndTableConversionConstructor` | 25 | 이전 canonical·편의·Table 변환 생성자 모두 직접 호출, 빈 metadata 및 기존 Table/Sheet 값 유지 |
| `preservesExistingTextAttributeDefaultsAndTypeValidation` | 1 | null TextAttrs 기본값 및 부적절한 Text/Break type 거부 |
| `structureCopyDoesNotRenumberNonzeroSparseOrder` | 1 | 7종 order `5,9,20,21,40,50,99` 유지 |
| `customSpiPreservesMetadataAndCustomPayload` | 1 | 정상 custom SPI nonempty metadata 및 payload 보존 |
| `rejectsCustomSpiMetadataLossChangeAndOriginalMapMutation` | 3 | 반환 metadata 유실/변경, 정상 반환값으로 원본 Map 제자리 변경을 숨기는 구현 거부 |
| `opaqueCustomBlockRemainsCompatibleWithDefaultEmptyMetadata` | 1 | 기존 opaque default metadata·무변경 원본 반환·구조 변경 거부 |
| **신규 BlockMetadataTest 합계** | **67** | failures/errors/skipped 모두 0 |
| **기존 BlocksTest** | **11** | 전부 통과. 기존 default metadata custom SPI/JSON 추가 payload 및 구조 위반 거부 포함 |
| **전체 cmm 합계** | **78** | **failures 0 / errors 0 / skipped 0** |

XML 및 HTML 경로:

- `now-ncf/now-ncf-cmm/build/test-results/test/TEST-com.nowone.ncf.dto.BlockMetadataTest.xml` — tests 67, timestamp `2026-10-01T14:01:40.440Z`.
- `now-ncf/now-ncf-cmm/build/test-results/test/TEST-com.nowone.ncf.dto.BlocksTest.xml` — tests 11, timestamp `2026-10-01T14:01:40.854Z`.
- `now-ncf/now-ncf-cmm/build/reports/tests/test/index.html`.

## 4. 실제 실행 명령·상태

작업 디렉터리는 `D:\now_works\now-msa`, 환경은 기준선과 동일한 JDK 25.0.3 / Gradle 9.1.0 / Windows PowerShell 7.4.20이다. 아래 명령은 실제 실행했으며 각 Gradle 호출 직후 `$LASTEXITCODE`를 캡처했다.

### 변경 4개 파일 한정 formatter

```powershell
.\gradlew.bat :now-ncf:now-ncf-cmm:spotlessJavaApply "-PspotlessIdeHook=D:\now_works\now-msa\now-ncf\now-ncf-cmm\src\main\java\com\nowone\ncf\dto\BlockDTO.java,D:\now_works\now-msa\now-ncf\now-ncf-cmm\src\main\java\com\nowone\ncf\dto\Blocks.java,D:\now_works\now-msa\now-ncf\now-ncf-cmm\src\main\java\com\nowone\ncf\dto\BlockStructureCopyable.java,D:\now_works\now-msa\now-ncf\now-ncf-cmm\src\test\java\com\nowone\ncf\dto\BlockMetadataTest.java" --console=plain
```

- **exit 0 / BUILD SUCCESSFUL in 17s**.
- repo Spotless/Palantir 규칙을 위 4개 파일에만 적용했다. IDE hook 실행의 `spotlessJava`가 4개 `IS DIRTY` 출력과 함께 해당 파일을 포맷했고, 후행 `spotlessJavaApply` 표시는 `SKIPPED`였다. 실제 변경 파일의 포맷 적용을 확인했다. 전체 소스 자동 포맷은 하지 않았다.

### 코어 테스트

```powershell
.\gradlew.bat :now-ncf:now-ncf-cmm:test --console=plain
```

- **exit 0 / BUILD SUCCESSFUL in 12s**. test task는 실제 실행되었으며 NO-SOURCE/SKIPPED/UP-TO-DATE가 아니다.
- 5 actionable tasks: 3 executed / 2 up-to-date.

### 소비 모듈 운영 소스 컴파일

```powershell
.\gradlew.bat :now-ncf:now-ncf-parser:compileJava :now-ncf:now-ncf-parser-default:compileJava :now-ncf:now-ncf-chunker:compileJava :now-ncf:now-ncf-chunker-default:compileJava :now-ncf:now-ncf-processing:compileJava :now-flm:now-flm-service-default:compileJava --console=plain
```

- **exit 0 / BUILD SUCCESSFUL in 31s**.
- 지정된 6개 소비 모듈 compileJava 모두 실제 실행 및 성공. 27 actionable tasks: 6 executed / 21 up-to-date.
- 소비 모듈 전체 테스트는 이 lane에서 실행하지 않았다. #58 기준선 실패 8건의 변경 여부는 부모 통합 검증에서 비교한다.

추가 읽기 전용 진단: `python -X utf8 -c ...`로 위 2개 XML의 suite attributes를 집계하여 **exit 0** 및 합계 78/0/0/0을 확보했다. `git diff --stat`, `git status --short`도 **exit 0**이다. Gradle native access/deprecation 경고는 비차단이며 수정하지 않았다.

## 5. 범위 준수·제약·인계

- `build.gradle`, enum, TextAttrs, Location, 새로운 의존성은 변경하지 않았다. 기존 `BlocksTest.java`도 수정하지 않았다.
- 다른 lane의 docs/manual 4개 파일 변경과 단계 1/계획/분석 문서가 관찰되었다. 해당 변경을 편집하거나 되돌리지 않았다.
- Git stage/commit/push/merge/close 및 graphify update는 실행하지 않았다. graph 갱신은 부모 최종 lane 담당이다.
- 임의 custom payload 깊은 비교는 추가하지 않았다. metadata 중첩 값 변경의 재귀 탐지/rollback도 보장하지 않는다. SPI가 원본을 위반하여 변경한 뒤 거부되더라도 그 원본 변경을 되돌리는 기능은 없다.
- 포맷 namespace/key/인덱스, JSON 렌더러/저장 코덱, 실제 order Validator 및 청커 session 변경은 후속 lane 책임이다. 코어가 임의 포맷 속성을 생성하거나 Chunk metadata로 복제하지 않는다.
- **이 담당 범위의 잔여 실패·환경 blocker는 없다.** 전체 테스트 통합·저장 JSON·포맷 동등성 검증은 미실행이며 부모 담당자에게 인계한다.
