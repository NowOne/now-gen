# [#247](https://github.com/NowOne/now-msa/issues/247) 동일 연락처 재요청 시 업무 사용자 중복 저장 및 이벤트 발행 방지

같은 연락처 원문을 포함한 휴직 요청을 두 번 보내도 사용자 저장과 커밋 후 변경 이벤트는 각각 한 번만 발생한다. [#243](https://github.com/NowOne/now-msa/issues/243)에서 발견한 DEF-01의 재현·대조 사례 7건과 보완 사례 2건을 통과했다. 작업지시자가 수정 결과를 최종 승인했다.

2026-12-14 · NowOne · V1.0.0 · Light MEDIUM · `local/task247` · 기준 `ff75e547c` · 구현 `2ebd88bea`

## 1. 변경 범위

[업무 기준 §4.2](../../../docs/reference/now-hr/membership.md#42-userstatus)에 따라 같은 상태와 같은 정보의 재시도는 추가 저장과 이벤트 발행을 생략한다. 기존에는 잠금 조회로 얻은 마스킹 값과 연락처 원문이 달라 매번 변경으로 판단했다.

```text
사용자 행 잠금 → 변경되지 않은 연락처 제외 → 실제 프로필·상태 변경 확인
                                       ├─ 없음 → 기존 결과 반환
                                       └─ 있음 → 부분 저장 및 변경 이벤트 발행
```

[사용자 서비스](../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrUserService.java)는 연락처 입력이 있을 때만 [HR 저장소](../../../now-hr/now-hr-persistence/src/main/java/com/nowone/hr/persistence/HrUserRepository.java)의 `omitUnchangedContacts`를 호출한다. [JPA 어댑터](../../../now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/HrUserJPAdapterRepository.java)는 같은 트랜잭션에서 잠근 사용자 행의 검색용 해시와 저장 규칙대로 정규화한 입력의 해시를 비교한다.

```java
if (input == null || input.equals(display)) {
    return null;
}
return storedHash != null && storedHash.equals(hashData(normalize.apply(input))) ? null : input;
```

필드가 null이면 부분 수정에서 제외한다. 표시값과 일치하는 입력은 그대로 둔다. 다른 입력은 정규화한 값으로 구분하므로 `work@example.com`에서 `walk@example.com`으로 바꾸면 두 표시값이 모두 `w**k@example.com`이어도 변경을 저장한다. 해시가 없는 기존 행은 표시값과 다른 입력을 변경으로 취급한다. 저장된 연락처를 복호화하지 않으며 해시를 응답이나 이벤트에 추가하지 않았다.

## 2. 재현과 검증 결과

[HrUserLifecycleIntegrationTest](../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/HrUserLifecycleIntegrationTest.java)에서 Spring 프록시로 두 요청을 각각 커밋하고 저장 호출과 커밋 후 이벤트를 확인했다.

| 입력 | 수정 전 | 수정 후 |
| --- | --- | --- |
| 업무·개인 이메일, 휴대전화·자택 전화 원문을 각각 재전송 | 4건 모두 저장 2회, 이벤트 2회 | 각각 저장 1회, 이벤트 1회 |
| 이메일 대소문자·공백과 전화 구분 기호만 변경 | 저장 2회, 이벤트 2회 | 저장 1회, 이벤트 1회 |
| 상태만 반복 또는 표시된 마스킹 값 재전송 | 각각 1회 | 각각 1회 유지 |
| 표시값이 같은 다른 원문으로 수정 | 각각 2회 | 각각 2회, 실제 변경 보존 |
| 같은 메일과 함께 이름 수정 | 추가 확인 사례 | 이름과 이벤트 갱신, 기존 메일 암호문 유지 |

최초 `retryWorkEmail`에서 저장과 이벤트가 모두 기대 1회, 실제 2회로 실패했다. 같은 필터로 8건 중 5건 실패를 확인한 뒤 수정했다. 수정 후 8건 통과, Spotless 줄바꿈 수정과 이름 변경 사례 추가 후 9건 모두 통과했다.

```sh
./gradlew --offline --console=plain :now-hr:now-hr-service-default:test --rerun --tests '*HrUserLifecycleIntegrationTest.retry*'
```

| 실행 범위 | 결과 |
| --- | --- |
| [#243 누적 4단계 명령과 Spotless 5개 모듈](../../plans/2026_12/task_m100_243_impl.md#3-테스트-구성과-실행-순서) | 기존 157건과 신규 9건, 총 166건 통과. 형식 검사 통과 |
| [관리자 SNS 가입 격리 검사](../../plans/2026_12/task_m100_243.md#4-변경-전-검증과-완료-판정) | 5건 통과 |
| [비교용 회귀](../../plans/2026_12/task_m100_243.md#4-변경-전-검증과-완료-판정) | 종료 1. 280건 중 266건 통과, 14건 기존 실패, 건너뜀·누락·신규 실패 없음 |
| `git diff --check`, `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .` | 모두 종료 0. 그래프에 새 메서드가 포함됐다. 일부 SQL·Gradle 등은 분석 경고가 있었다. |

변경 전과 운영 코드가 동일한 #243 사후 검증의 JUnit XML 271건을 기준으로 비교했다. [기존 실패 14건](../../working/2026_12/task_m100_243_stage4.md#잔존-실패)은 사용자 메타 9건, 그룹 리스너 4건, 그룹 메타 1건이며 식별자·예외·전체 메시지·스택 추적이 일치했다. JPA 단독 테스트는 NO-SOURCE로 서비스 H2 테스트에서 확인했다. 운영 DB와 실제 암호화 키는 사용하지 않았다.

## 3. 독립 재검증 및 승인

[원 이슈 #243](https://github.com/NowOne/now-msa/issues/243)에서 발견한 DEF-01의 최초 재현 파일을 수정 커밋의 격리 사본에 그대로 추가해 재실행했다. 두 파일의 SHA-256은 `a13dac623faa7105763083ed506d9457bd6e9d3464d6dd80b4e69038a1de7ed8`로 일치한다. 처음 실패했던 네 연락처와 세 대조군 모두 통과했다. 이 7건은 정식 테스트와 내용이 겹쳐 위 166건에 합산하지 않았다.

```sh
./gradlew --offline --console=plain :now-hr:now-hr-service-default:test --rerun --tests '*HrUserContactRetryVerificationTest'
```

**FINAL 1회차 PASS** · 구현에 참여하지 않은 검증자 `/root/verify_247`가 2026-12-14 18:01~18:03:25 KST에 macOS, JDK 25.0.2, Gradle 9.1.0, 격리 H2와 Spring 트랜잭션 프록시에서 확인했다. 검증 전후 작업 파일과 인덱스에 차이가 없었고 미추적 변경도 없었다.

- 작업 위치 · `/Users/nowone/.codex/worktrees/task247/now-msa`
- 기준 및 검증 규칙 · `ff75e547ceca23ea8e7529ec0c0ed9b7f0c17282`
- 검증 커밋 · `2ebd88beaf641919ee85e546636af3d2fc197a2c`
- 검증 트리 · `517ab0850b9ba630cd88e14520a18439c59dd34c`

검증자가 앞의 필수·SNS·비교 회귀 명령을 각각 `--dry-run`으로 확인한 뒤 직접 실행해 같은 결과를 얻었다. 형식 검사 5개와 비교 회귀 중 GraphQL 서비스 12건은 Gradle의 기존 통과 결과를 재사용했다. 승인한 7건의 대조 조건과 2개 보완 사례, 기존 단언 유지, 잠금 후 정규화·해시 비교, 개인정보 노출 여부를 검토했다. 새 차단 결함은 없었다. 전체 서버 기동과 #244 외부 이벤트 전달·복구는 검증 범위에서 제외했다.

작업지시자가 #244 전 선조치를 요청했다. 공개 서비스와 GraphQL 계약, DB 구조, 암호화 정책은 유지했다. 2026-12-14 18:05 KST에 대화에서 “`local/devel` 병합과 #247 종료” 지시를 확인했다. 구현 `2ebd88bea`와 결과보고서 `15cacf3a9`에 대한 최종 승인 및 로컬 통합과 [#247](https://github.com/NowOne/now-msa/issues/247) 종료 승인으로 기록한다.
