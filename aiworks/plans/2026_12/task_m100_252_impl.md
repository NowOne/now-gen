# [#252](https://github.com/NowOne/now-msa/issues/252) 그룹 일반 수정의 부모 검증과 경로 보존 · 구현계획 v1

[수행계획 v1](task_m100_252.md)의 1~3단계와 §4의 14파일, §5의 검증 명령을 그대로 적용한다. 이 작업은 Batch 모드로 진행됩니다 — Stage 1~3 자동 승인. 정상 부모 이동은 유지하고, 저장된 그룹 유형을 바꾸는 요청은 거부한다. 정렬 순서는 전용 명령에서만 바꾼다.

## 1. 변경 범위와 검증 경계

| 경계 | 확인할 동작 | 한계 |
|---|---|---|
| [DefaultHrGroupService.edit](../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupService.java#L85)와 [단위 검사](../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrGroupServiceTest.java) | 오류 구분, 저장 인수, 하위 갱신과 발행 순서·횟수, 상태 보호 | 대역으로 실제 DB 반영을 판단하지 않는다. |
| [부분 수정 통합 검사](../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/HrGroupPartialEditIntegrationTest.java)와 [테스트별 UUID H2](../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/HrGroupUserIntegrationSupport.java#L60) | 실제 JPA 어댑터와 트랜잭션을 이용한 거부·커밋·롤백 후 재조회 | 운영 DB별 방언과 경합, HTTP 요청 및 비동기 전달은 제외한다. |
| [서비스 계약 설명](../../../now-hr/now-hr-service/src/main/java/com/nowone/hr/service/HrGroupService.java)과 [소속 규칙 §2.2](../../../docs/reference/now-hr/membership.md#L45) | 일반 수정과 전용 이동의 차이, 필드별 호환성, 거부 시 부수 효과 | 관리자 UI와 SDL의 필드는 유지한다. |

일반 수정에서 상태 변경은 #251과 같이 요청 전체를 거부한다. 화면에서 넘어오는 정렬 기본값은 버리고 나머지 허용 필드를 반영한다. 유형이 바뀌면 이름 등 동반 입력도 저장하지 않는다. 수정 범위는 HR 내부로 한정한다.

## 2. 저장 전 처리 순서

```text
[edit] → [기존 유형 검사와 저장 그룹 조회] → [상태·유형 변경 거부]
    ├─ 부모 생략·동일 → [기존 경로·깊이·순서 유지]
    └─ 새 부모 지정 → [부모 검증] → [부모 기준 경로·깊이 계산, 기존 순서 유지]
                 ↓
[저장] → [실제 이동이면 하위 경로 1회 갱신] → [EDIT 1회]
```

1. 알 수 없는 유형에 대한 기존 입력 검증을 먼저 수행한다. 저장 대상을 찾지 못하면 기존 DATA_NOT_FOUND 오류를 유지한다. 상태가 다르면 기존 itemStatus 오류, 명시한 유형이 저장값과 다르면 groupType에 대한 TYPE_MISMATCH로 거부한다. 유형 생략은 허용한다.
2. 부모 생략은 기존 부모 유지다. 빈 문자열로 루트 이동을 시도해도 일반 수정에서 부모를 해제하지 않는다. 명시한 부모가 실제로 다를 때만 새 부모를 조회한다. 저장된 대상과 새 부모를 [validateTreeMove](../../../now-cm/now-cm-service/src/main/java/com/nowone/cm/service/abst/AbstractTreeService.java#L153)에 전달한다. 일반 수정에는 앞 형제가 없으므로 preOid·preDTO는 null이다. 자기 자신·자손은 INVALID_STATUS, 미존재 부모는 DATA_NOT_FOUND로 거부한다.
3. 부모 유형은 요청 DTO의 값과 무관하게 저장된 두 그룹으로 비교한다. 기존 placeUnderParent의 유형 검사를 공유해 불일치 시 TYPE_MISMATCH로 거부한다. 기존 공통 트리·전용 명령은 수정하지 않는다. 같은 부모를 검증과 경로 계산에 재사용하고 공통 genFullPath와 부모 깊이 + 1로 서버가 값을 정한다.
4. 수정용 DTO는 기존 toBuilder로 구성한다. 부모가 그대로면 저장된 경로·깊이를 유지하고 이동해도 순서는 저장값을 유지한다. #250의 이름만 수정하는 경로와 부분 수정에서 생략된 일반 필드는 그대로 둔다. 저장 전 오류는 쓰기와 발행보다 먼저 발생해야 한다.
5. 현재 트랜잭션에서 저장한 그룹의 부모가 변경됐다면 이동한 그룹 OID와 새 깊이에서 이전 깊이를 뺀 차이를 updateChildrenPath에 전달한다. 차이가 0이어도 한 번 호출하고 EDIT 한 건을 발행한다. 일반 수정에서 전용 명령을 다시 호출하거나 PATH_CHANGE를 중복 발행하지 않는다.

## 3. 단계별 구현과 검사

### 1단계 · 순환과 유형 변경 거부

- **R 수정 전**　단위 검사 rejectsInvalidEditParent에서 B의 부모로 B·C·V를 각각 지정한다. 저장 대역은 기존 코드가 요청을 처리할 수 있게 구성해 예외 미발생을 검출한다. H2의 rejectsGroupTypeChange에서는 부모를 그대로 두고 B의 DEPT를 VG로 바꾼다. 기대한 CmException이 발생하지 않은 사례만 RED로 인정한다. 실제 재귀 SQL에 순환 데이터를 전달하지 않는다.
- **최소 수정**　§2의 대상·유형·부모 검사를 적용한다. #251의 상태 검사와 정상 수정 경로를 보존한다. 오래된 경로·순서 입력을 다루는 변경은 2단계에서 진행한다.
- **R 수정 후**　오류 유형을 대조하고 저장, 하위 갱신, 이벤트 발행이 모두 0회인지 검사한다. H2에서 A → B → C와 루트 부서 D·가상그룹 V를 준비한다. 거부 검사를 적용한 뒤 자기·자손·다른 유형의 부모를 각각 지정하고 실패 후 별도 트랜잭션으로 기존 유형과 트리를 확인한다. 없는 부모와 입력 유형 생략도 구분한다. R·A·I·B와 변경 범위를 검토한다.

### 2단계 · 서버가 결정하는 경로·깊이·정렬

- **S 수정 전**　preservesStoredTreeFields와 ignoresStaleTreeFields에서 부모 생략과 동일 부모 A를 각각 사용한다. B에 새 이름과 오래된 /D/B, 잘못된 깊이와 순서 0을 전달한다. 기존 B의 /A/B·깊이 1·순서 7과 다른 구조 값이 반영돼 실패하는지 확인한다.
- **최소 수정과 S 재실행**　기존 구조를 보존하고 이동할 때만 서버에서 경로와 깊이를 계산한다. 재조회된 이름과 구조, C의 부모 B·/A/B/C·깊이 2·순서 3을 확인한다. 부모가 그대로라면 하위 경로 갱신은 없고 EDIT 한 건만 발행한다. 전용 명령의 루트 이동·같은 부모 정렬, 기존 이름 수정·상태 거부와 함께 S·A·I·B로 검사한다.

### 3단계 · 하위 경로 커밋·롤백과 호출자 안내

- **같은 깊이 이동**　B를 A에서 D로 옮긴다. 입력 경로·깊이·정렬과 무관하게 B는 /D/B, C는 /D/B/C가 돼야 한다. 각각 깊이 1·2와 순서 7·3을 유지한다. 단위 검사에서 저장 → updateChildrenPath("B", 0) 1회 → EDIT 1회를 확인하고 기존 깊이 차이 +1 사례도 유지한다.
- **실제 쿼리**　현재 [테스트 준비](../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/HrGroupUserIntegrationSupport.java)는 하위 경로 SQL에 빈 값을 전달한다. 이동 검사에서만 [관리자 H2 리소스](../../../now-mvc-server/now-admin-mvc-server/src/main/resources/dbquery/db.query.h2.xml#L29)의 query.cmm.tree.children.path.update를 Properties.loadFromXML로 읽어 실제 HR 어댑터에 제공한다. 경로는 체크아웃 기준으로 찾으며 개인 경로를 코드에 넣지 않는다. 쿼리를 복제하거나 테스트용 SQL로 대체하지 않는다. 리소스·키가 없으면 실패로 보고한다.
- **트랜잭션**　새 트랜잭션에서 B와 C를 다시 조회한다. 별도 롤백 검사에서는 이동 직후 테스트의 영속성 컨텍스트를 flush·clear하고 두 경로를 먼저 확인한다. 의도한 예외로 롤백한 뒤 새 트랜잭션에서 /A/B와 /A/B/C 및 두 행의 부모·깊이·순서를 대조한다. 실제 SQL이나 방언 수정이 필요하면 중단하고 범위 변경을 보고한다.
- **문서와 회귀**　서비스 설명과 소속 규칙에 필드별 처리와 전용 명령을 명시한다. A·I·B, 문서 링크와 전체 변경을 대조한다. 이미 보호되는 동작을 재현하기 위해 코드를 되돌리지 않는다.

## 4. 실행 통제와 최종 검증

[수행계획 §5](task_m100_252.md#5-검증과-중단-기준)의 명령을 적용한다. 기준 36개 XML·324건은 서비스 282, 연동 14, GraphQL 서비스 12, 컨트롤러 15, 공통 1건이다. 기존 실패는 없다. 각 단계의 XML에서 기존 식별자와 출현 횟수, 추가 사례와 오류 원인을 대조한다. 모든 신규 검사에는 확인할 제약과 기대 결과를 한국어 Javadoc으로 작성한다.

매 단계에서 git diff --check, 허용 경로와 예산, 테스트 단언, 이전 정상 동작을 대조하고 운영 코드 변경 후 Graphify를 갱신한다. 해당 단계의 결과와 함께 단계별로 커밋한다. 마지막 단계 이후 구현하지 않은 검증자가 최초 기준 `fd44cd118`부터 전체 변경, 데이터 계약 영향과 실패 복구를 검토하고 R·S·A·I·B를 독립 재실행한다. 검증 기록은 `aiworks/working/2026_12/task_m100_252_verify.md` 한 파일에 남긴다.

예정된 RED 이외의 실패, 범위·업무 결정 변경, 예산 초과, 독립 검증 FAIL·BLOCKED 등은 [Batch 중단 조건](../../agents/hyper-waterfall/batch-mode.md#batch-stop)을 따른다. 별도 복구 승인 시 단계 커밋을 역순으로 되돌린다. 스키마 변경은 없으며 기존 잘못된 데이터의 복원은 포함하지 않는다.
