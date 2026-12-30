# #192 이력 필드 민감도 분류와 마스킹 제안

코드·스키마 변경을 포함하지 않는 제안이다. 민감도는 노출 시 예상 영향을 뜻한다. **높음**은 개인 추적·비정형 민감값·원문, **중간**은 내부 식별자·연결 가능 메타데이터, **낮음**은 단독으로 식별력이 작은 코드·순번이다. 낮음도 공개를 뜻하지 않는다.

## 엔티티 27개 컬럼

표의 `E`는 [ShareHistoryEntity.java](../../../now-share/now-share-persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/entity/ShareHistoryEntity.java)이고, nullable은 `@Column` 기준(미지정 시 `true`)이다. 의미는 [share.dbml:369–398](../../../docs/db/dbml/share.dbml#L369-L398)과 대조했다. 이는 운영 DB 실측이 아니다.

| 카테고리 | 컬럼 | nullable | 민감도·이유 | 근거 |
|---|---|---|---|---|
| 이력 식별 | `oid` | 아니오 | 중간 — 단건 이력 연결 | E:45 |
| 요청 추적 | `session_id` | 아니오 | 높음 — 세션 단위 행위 연결 | E:50 |
| 요청 추적 | `request_id` | 아니오 | 중간 — 요청 단위 상관관계 | E:55 |
| 요청 추적 | `request_seq` | 예 | 낮음 — 요청 안의 순서 | E:58 |
| 요청 추적 | `client_oid` | 예 | 중간 — 클라이언트 식별 | E:62 |
| 이벤트 | `event_time` | 예 | 중간 — 행위 시각으로 다른 기록과 결합 가능 | E:65 |
| 행위자 | `actor_user_oid` | 예 | 높음 — 사용자 연결 | E:69 |
| 접속 정보 | `actor_client_ip` | 예 | 높음 — 네트워크·접속 주체 추적 | E:73 |
| 접속 정보 | `actor_user_agent` | 예 | 높음 — 환경 지문·비정형 문자열 | E:77 |
| 이벤트 | `action_type` | 아니오 | 낮음 — 행위 분류 코드 | E:82 |
| 대상 | `target_type` | 아니오 | 낮음 — 업무 대상 분류 코드 | E:87 |
| 대상 | `target_oid` | 예 | 중간 — 대상 식별, 사용자 대상이면 높음 | E:91 |
| 대상 | `target_key1` | 예 | 높음 — 도메인에 따라 내용이 달라지는 문자열 | E:95 |
| 대상 | `target_key2` | 예 | 높음 — 도메인에 따라 내용이 달라지는 문자열 | E:99 |
| 대상 | `target_version` | 예 | 낮음 — 대상 내 버전 순번 | E:102 |
| 설명 | `hist_summary` | 예 | 높음 — 문자열에 민감값이 섞일 가능성 | E:106 |
| 설명 | `hist_reason` | 예 | 높음 — 사유에 민감값이 섞일 가능성 | E:110 |
| 스냅샷 | `hist_before` | 예 | 높음 — 변경 전 원문 | E:113 |
| 스냅샷 | `hist_after` | 예 | 높음 — 변경 후 원문 | E:117 |
| 출처 | `hist_system` | 예 | 중간 — 내부 시스템 분류 | E:122 |
| 무결성 | `hist_checksum` | 아니오 | 중간 — 원문 파생값, 마스킹 대용 아님 | E:127 |
| 이력 관계 | `rollback_oid` | 예 | 중간 — 원본 이력 연결 | E:131 |
| 확장 | `first_str` | 예 | 높음 — 값의 범위가 정해지지 않은 문자열 | E:135 |
| 확장 | `second_str` | 예 | 높음 — 값의 범위가 정해지지 않은 문자열 | E:139 |
| 확장 | `third_str` | 예 | 높음 — 값의 범위가 정해지지 않은 문자열 | E:143 |
| 등록 감사 | `insert_user` | 예 | 높음 — 등록 사용자 연결 | E:147 |
| 등록 감사 | `insert_time` | 예 | 중간 — 등록 시각으로 다른 기록과 결합 가능 | E:151 |

## 스냅샷에 들어갈 수 있는 데이터

공통 경로는 `DefaultEventHistoryService.java:49–55,82–83`에서 `beforeDTO`/대상 DTO를 각각 `JsonUtil.objectToString`으로 직렬화한다. `ShareHistoryJPAdapterRepository.java:131–132,169–170`은 문자열을 저장·복원하고 JSON 구조나 필드를 검증하지 않는다. 아래는 저장소에서 확인한 경로의 예이며, 실제 운영 입력이나 모든 DTO 필드의 출력 보장은 아니다.

| 근거 있는 유형 | 생성 경로와 DTO 근거 |
|---|---|
| 공유 설정 ID·그룹·제목·설정값·설명 | `ShareConfigEventListener.java:56` → 공통 경로, `ShareConfig.java:95–106` |
| 공유 그룹 분류·이름·ID·비고·확장 문자열·부모/경로 | `ShareGroupEventListener.java:63` → 공통 경로, `ShareGroup.java:97–112`, `CmmTree.java:26–37` |
| 인사 사용자·조직 메타데이터의 대상 식별자 및 메타 유형·이름·값 | `HrUserMetaEventListener.java:78–82,115–116`, `HrUserMeta.java:95–104`; `HrGroupMetaEventListener.java:118–122,155–156`, `HrGroupMeta.java:95–106` |
| 인사 조직 이름·담당자 식별자·비고·동기화 정보·확장 문자열 | `HrGroupEventListener.java:91–95,119–120`, `HrGroup.java:99–120` |
| 대표부서 식별자 및 선택적 소스 유형 | `HrGroupUserEventListener.java:59–60,98–114`에서 `groupOid`, `sourceType`으로 별도 JSON 생성 |
| 접근관리 대상 분류·제목·권한 해시 식별자 | `AmEntityHashEventListener.java:82–86,110–111`, `AmEntityHash.java:95–102` |
| 상속되는 공통 OID·감사 필드 | `CmmDTO.java:30–56`에 선언. 실제 값과 직렬화 포함 여부는 DTO·상태에 의존 |

설정값이나 메타값에 비밀 또는 개인정보가 저장될 가능성은 **추정**이다. 확인한 코드는 문자열을 운반할 수 있음을 보여 줄 뿐, 실제 비밀번호·토큰·개인정보의 기록 사례를 입증하지 않는다.

## 원문 로그 확인

- 저장소 전체에서 `histBefore|histAfter|hist_before|hist_after` 및 getter/setter를 검색해 생산·저장·조회·롤백 경로를 추적했다. 별도로 `git grep -n -i -E '(log\.(trace|debug|info|warn|error)|console\.log|println).*(histBefore|histAfter|shareHistory|historyDTO)|(jdbc\.bind|BasicBinder|p6spy|log4jdbc|show-sql)' -- '*.java' '*.js' '*.xml' '*.yml' '*.yaml' '*.properties' '*.gradle'` 결과는 `build.gradle:183`의 `log4jdbcVersion` 상수뿐이었다.
- **확인한 저장소 경로에서 원문을 직접 출력하는 로그 호출은 발견하지 못했다.** `DefaultEventHistoryService.java:38` 및 `HrUserMetaEventListener.java:64`, `HrGroupEventListener.java:77`, `HrGroupMetaEventListener.java:104`, `AmEntityHashEventListener.java:68`의 이력 생략 경고는 이벤트 유형만 출력한다. `AbstractShareEventHistoryInterService.java:28–29`의 원문 참조는 체크섬 입력이다.
- 로그가 아니어도 `now-mvc-server/now-admin-mvc-server/src/main/resources/graphqlall/share/share.history.graphqls:24–25,54–55` 및 `share.history.gql.query.js:26–27`는 원문 필드를 노출할 수 있는 계약이다. 운영 SQL 바인딩·예외 수집·외부 요청/응답 로깅, 동적/간접 출력과 실제 권한은 이번 정적 확인이 보장하지 않는다.

## 단계적 제안과 호환성

1. **조회·내보내기·진단부터 최소화**: 목록 및 기본 응답에서 `hist_before`/`hist_after`와 확장 원문을 제외하고, 감사상 필요한 상세 원문은 권한·목적이 확인된 조회로 분리한다. `session_id`, `actor_user_oid`, `insert_user`, 사용자 대상의 `target_oid`는 외부·일반 화면에서 용도별 가명화, `actor_client_ip`는 정책에 따라 네트워크 접두 또는 제외, `actor_user_agent`는 제품군 수준 요약을 제안한다. 이 방법은 저장 키를 바꾸지 않으므로 DDL은 필요 없지만 기존 GraphQL/관리 UI의 값·검색·내보내기 계약 조정이 필요하다.
2. **신규 원문 저장 최소화는 별도 승인**: 대상 유형별 허용 목록을 두고 `configValue`·`metaValue`와 자유문·확장 필드는 기본 제외한다. `target_key1/2`, `hist_summary/reason`, `first_str/second_str/third_str`에는 승인된 코드나 템플릿만 허용하는 방향을 검토한다. 고정 안내값을 쓸 때는 실제 값과 혼동되지 않아야 한다. 필수 감사 식별자·버전·유니크 키를 일괄 삭제하거나 치환하지 않는다.
3. **저장 포맷 변경 전 검증**: 같은 문자열 컬럼에 저장해도 이전/이후 행 혼재, JSON 키 제거, 무결성 체크섬(`AbstractShareEventHistoryInterService.java:23–35`), 원문 스왑(`DefaultShareHistoryService.java:72–81`), `HrUser.DTO` 복원(`DefaultRollbackEventInterService.java:26–29`)에 영향이 있다. 복구 필드 계약과 구버전 판독·체크섬 버전 전략을 먼저 정한다. 새 정책은 기존 행을 정리하지 않으므로 보존·폐기나 재처리는 별도 승인 사항이다.

## 직렬화 비용 참고

아래는 [Stage 3 측정](../../working/2026_12/task_m100_192_stage3.md)의 XML 출력 원문(3줄씩 1·2·3회)이다. 예제 `ShareConfig.DTO` 하나의 **지표성 측정**이며 절대 성능 기준이 아니다. 마스킹 적용 전후 비교나 실제 부하 측정도 아니다.

```text
cost event-builder warmup=10000 iterations=10000 ns/op=57.52 bytes/op=43.95
cost event-constructor warmup=10000 iterations=10000 ns/op=76.13 bytes/op=32.00
cost dto-json warmup=10000 iterations=10000 ns/op=8555.18 bytes/op=2176.26

cost event-builder warmup=10000 iterations=10000 ns/op=95.09 bytes/op=42.92
cost event-constructor warmup=10000 iterations=10000 ns/op=65.84 bytes/op=32.00
cost dto-json warmup=10000 iterations=10000 ns/op=18736.96 bytes/op=2176.26

cost event-builder warmup=10000 iterations=10000 ns/op=94.72 bytes/op=62.94
cost event-constructor warmup=10000 iterations=10000 ns/op=83.96 bytes/op=32.00
cost dto-json warmup=10000 iterations=10000 ns/op=18066.84 bytes/op=2176.02
```
