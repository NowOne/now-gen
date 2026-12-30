# [#250](https://github.com/NowOne/now-msa/issues/250) 자식 부서 부분 수정 독립 검증 보고서

## 검증 1회차 · FINAL

**PASS**. 구현에 참여하지 않은 검증자가 네 가지 수락 조건과 HR 회귀 316건을 확인했다. 차단 결함이 없어 결과 기록을 대조한 후 최종 승인을 요청할 수 있다.

### 1. 대상과 독립성

- GitHub NowOne/now-msa #250 · [통합계획 v1](../../plans/2026_12/task_m100_250.md) §2~4 · Standard MEDIUM · Batch 1~2단계 전체. 공식 원문과 승인은 작업 상태 §0~3에서 확인했다.
- 구현 미참여 검증자 `/root/verify250` · 2026-12-15 13:22:42~13:24:30 KST · Darwin arm64, OpenJDK 25.0.2, Gradle 9.1.0 오프라인.
- `local/task250` · `/Users/nowone/.codex/worktrees/task250/now-msa`
- 기준과 규칙 `1880afc9826f2827b0f2145a3eb3b0276e07f35c` · HEAD `03b11ebe18cd7a476bad605d6d02dd0f5fa9f669` · 후보 트리 `3fbd955b229235a2310ade8d098e30144fd48b95`
- 검증 전후 브랜치·HEAD·트리가 일치했다. `git status --short --untracked-files=all` 출력이 없었고 `git diff --cached --quiet <후보 트리>`와 `git diff --quiet`가 각각 종료 0이었다. 기준에서 후보까지 diff SHA-256은 전후 모두 `54cbbbce02884ee96f84a75d3b20457d7ef5f8f9bcc5b6dad1ed4f90e2026992`이었다.

### 2. 수락 조건과 설계 검토

| ID | 검사와 근거 | 결과 |
|---|---|---|
| REQ-01 | [서비스](../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupService.java#L85-L96)와 [단위 검사](../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrGroupServiceTest.java#L180-L214), [통합 검사](../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/HrGroupPartialEditIntegrationTest.java#L51-L66)를 확인했다. OID와 이름만 입력했을 때 B의 이름은 전략으로 바뀌고 부모 A, /A/B, 깊이 1, 순번 7을 유지했다. C의 부모 B, /A/B/C, 깊이 2, 순번 3도 그대로다. | PASS |
| REQ-02 | 단위 검사에서 하위 갱신 0회와 단일 EDIT의 전후 객체를 확인했다. 통합 검사에서 이벤트의 이름·구조와 재조회 결과가 일치했다. PATH_CHANGE 발행은 없었다. | PASS |
| REQ-03 | editKeepsParent, editMovesDepartment, moveToRoot, reorderWithinParent, moveToDeeperParent와 동일 깊이 이동 검사를 재실행했다. [공통 트리](../../../now-cm/now-cm-service/src/main/java/com/nowone/cm/service/abst/AbstractTreeService.java#L236-L256)와 HR 서비스에서 검증 순서 및 미존재 대상의 DATA_NOT_FOUND 처리 유지를 확인했다. | PASS |
| REQ-04 | R 실행 로그, 실제 HR 어댑터와 테스트별 UUID H2 구성, 별도 트랜잭션 재조회, [롤백 검사](../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/HrGroupPartialEditIntegrationTest.java#L68-L84)를 확인했다. flush·clear 후 새 이름을 확인하고 예외로 롤백한 뒤 기존 이름과 B·C 구조를 재조회했다. | PASS |

검증 범위는 승인된 7파일과 2커밋이다. 283행 추가, 1행 삭제이며 기존 단언을 삭제하거나 완화하지 않았다. 공통 트리, JPA 어댑터, 쿼리·스키마, 트랜잭션 정책, 캐시 키와 공개 계약 변경이 없다. 실제 어댑터의 null 필드 보존, ADR 0005와 부서 계층 규칙에 부합한다.

### 3. 검사와 회귀 비교

각 명령을 --dry-run으로 확인한 뒤 직접 실행했다. 사전 실행 3건 모두 종료 0이었고 생성기·번들·자동 포맷 적용은 없었다.

```sh
./gradlew --offline --console=plain :now-hr:now-hr-service-default:test --rerun --tests '*DefaultHrGroupServiceTest' --tests '*HrGroupEventListenerTest' --tests '*HrGroupCacheInvalidationTest'
./gradlew --offline --console=plain :now-hr:now-hr-service-default:test --rerun --tests '*HrGroupPartialEditIntegrationTest'
./gradlew --offline --console=plain --continue :now-hr:now-hr-service:compileJava :now-hr:now-hr-service:spotlessCheck :now-hr:now-hr-persistence:compileJava :now-hr:now-hr-persistence:spotlessCheck :now-hr:now-hr-service-default:compileJava :now-hr:now-hr-service-default:spotlessCheck :now-hr:now-hr-persistence-jpa:compileJava :now-hr:now-hr-persistence-jpa:spotlessCheck :now-hr:now-hr-service-default:test --rerun :now-hr:now-hr-persistence-jpa:test --rerun :now-hr:now-hr-inter-default:test --rerun :now-hr:now-hr-graphql-service-default:test --rerun :now-hr:now-hr-graphql-service-default-controller:test --rerun :now-hr:now-hr-cmm:test --rerun
```

| 구분 | 종료 코드 | 통과 | 실패·오류·건너뜀·누락 | 근거 |
|---|---:|---:|---|---|
| git diff --check | 0 | 해당 없음 | 해당 없음 | 기준에서 후보까지 이상 없음 |
| A | 0 | 37 | 모두 0 | 서비스 21, 리스너 12, 캐시 4 |
| I | 0 | 2 | 모두 0 | 커밋 후 재조회와 롤백 |
| B | 0 | 316 | 모두 0 | 서비스 274, 연동 14, GraphQL 서비스 12, 컨트롤러 15, 공통 1 |

B의 4개 모듈 컴파일·Spotless는 UP-TO-DATE였다. JPA 자체 테스트는 기존과 같은 NO-SOURCE였고 나머지 5개 모듈 테스트는 재실행했다. A와 I는 B에 중복 합산하지 않았다.

`/private/tmp/now250.X1InlVuM/xml/` 기준선 35개 XML의 313건과 이번 36개 XML의 316건을 클래스명과 메서드명, 출현 횟수별로 대조했다. 기존 313건 모두 유지됐으며 editWithoutParentPreservesTree, commitsNameOnly, rollsBackAfterFlush가 추가됐다. 양쪽 모두 실패·오류·건너뜀 요소가 없었다.

### 4. 결함과 재검증

차단 결함과 신규 회귀 0건이다. 이전 회차는 없다. 검증자는 partialRed.log에서 editWithoutParentPreservesTree 한 건의 AssertionFailedError와 당시 204행을 직접 확인했다. 기대 /A/B, 실제 /B는 구현자가 최초 실행 직후 확인한 XML 인용과 기존 경로 계산 코드로 대조했다. 해당 XML은 후속 실행으로 덮어써 직접 재열람하지 못했다. 수정 후 저장 호출문을 두 줄로 나눠 현재 경로 단언은 205행이다. partialGreen.log 성공과 A·B의 동일 검사 통과를 확인했다.

### 5. 추가 테스트와 미검증 항목

별도 독립 테스트 파일을 추가하지 않았다. 실제 비동기 전파, 운영 DB 방언·잠금, 동시성, 스키마 전환·회사별 라우팅, 기존 데이터 보정은 범위 밖이다. Graphify 갱신 로그와 조회에서 48,880개 노드를 확인했다. SQL 파서 미설치로 12건이 제외되고 일부 파일 추출 경고가 있어 실제 변경 코드를 직접 읽었다.

### 6. 회차 판정

**PASS**. 모든 필수 검사와 수락 조건을 충족했다. 작업 주관자가 결과 기록만 추가됐는지 대조한 후 최종 승인을 요청한다. 코드·테스트·설정 또는 수락 기준 변경 시 재검증한다.
