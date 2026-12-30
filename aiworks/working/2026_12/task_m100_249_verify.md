# [#249](https://github.com/NowOne/now-msa/issues/249) 독립 검증 보고서

## 검증 1회차 · FINAL

구현에 참여하지 않은 검증자 `/root/verify249`의 판정은 **PASS**다. 기존 실패 14건이 모두 해소됐고 HR 313건과 관리자 53건이 통과했다. 작업 주관자는 검증 이후 결과 기록만 변경됐는지 대조하고 최종 승인을 요청한다.

### 1. 대상과 독립성

- GitHub NowOne/now-msa #249 · Batch 전 확인 원문과 상태 파일 §0~3 · [수행계획](../../plans/2026_12/task_m100_249.md) 및 [구현계획](../../plans/2026_12/task_m100_249_impl.md) v1 · Full HIGH · 1~4단계 전체. 이전 회차 없음.
- 2026-12-15 13:00:51~13:04:17 KST · Darwin arm64 · OpenJDK 25.0.2 · Gradle 9.1.0 오프라인 · 격리 H2 단일 스키마.
- `local/task249` · `/Users/nowone/.codex/worktrees/task249/now-msa`
- 기준과 규칙 `371b1e682b3ab9975e864dffd3f02e7b23cc7644` · HEAD `530d6e71e549a4d04bced49e8b218a71ee8c5745` · 후보 트리 `b53abf489efc328061e8448ae7bfbe041bd41818`
- 전후 HEAD와 트리가 같고 `git status --short --untracked-files=all` 출력이 없었다. 인덱스와 작업 파일이 일치했다. `git diff --check` 종료 0. 기준에서 후보까지 diff SHA-256은 전후 모두 `a66469fb07900bce9d3a2f0f9474052334a80a0f974252073f6bed47be56b70e`이다. 허용 35파일 중 30파일, 4커밋이며 범위 이탈은 없었다.

### 2. 수락 조건과 설계 검토

| 요구사항 | 코드·테스트 대조와 결과 | 판정 |
|---|---|---|
| 부서 검증 8건 | DefaultHrUserMetaServiceTest가 BeforeEach에서 실제 검증기를 구성한다. 두 상수 사용, 미존재·VG·비활성 거부 시 오류 키와 저장·발행 부재, 정상 등록을 확인했다. | PASS |
| 메타 삭제 2건 | 두 메타 서비스는 기존 행의 OID·상태·처리자만 전달하고 두 HR 어댑터는 DTO·OID 직접 삭제를 거부한다. HrMetaRemovalIntegrationTest와 서비스 검사에서 H2 행 보존, REMOVE 전후 값, 미존재·비활성·저장 실패 시 발행 부재를 확인했다. | PASS |
| 입사와 캐시 소비자 | DefaultHrUserStatusService와 HrUserLifecycleIntegrationTest에서 처리자, 활성 예정 부서만 비활성화, 재시도, flush 후 강제 실패와 사용자·대표·메타 복원을 확인했다. 두 연동 서비스가 캐시를 채울 때 DISABLED를 제외한다. 이력·GraphQL 필터와 Share REMOVE의 histAfter=null을 유지한다. | PASS |
| 회사별 캐시 3건 | HrGroupEventListenerTest와 HrGroupCacheInvalidationTest에서 발행 회사 A의 해당 유형만 한 번 지우고 B·전역·회사 누락·롤백 시 삭제하지 않는다. 루트·자식 등록은 서비스에서 깊이 0·2와 하위 갱신 0회를 확인했다. | PASS |
| 부서 이동 1건 | DefaultHrGroupServiceTest.verifyMove에서 일반 수정 +1, 전용 이동 0·+2·−2의 저장 → 이동 OID 기준 1회 갱신 → 발행 순서를 확인했다. 동일 부모 정렬은 갱신과 이동 이벤트가 없다. 커밋 후 중복 갱신이 없다. 공통 트리·HR 어댑터·공통 및 H2 SQL을 소속 문서와 ADR 0005에 대조했다. | PASS |

테스트 삭제·비활성화·단언 약화가 없었다. 기존 물리 삭제 기대와 객체 동일성 검사는 승인된 보존·처리자 기준에 따라 실제 저장 필드와 이벤트 전후 값으로 바뀌었다. 문서 9개의 내부 링크·앵커 94건이 유효했다. 공개 스키마·공통 코드·쿼리·의존성 변경이 없다. 승인 후 단계 역순으로 복구할 때 2단계 취소로 물리 삭제 경로가 다시 열릴 수 있다.

### 3. 검사와 회귀 비교

수행계획 v1 §6의 B·C·F를 각각 `--dry-run`으로 확인하고 다음 명령을 실행했다. 사전 실행은 모두 종료 0이었다. 생성기·번들·자동 포맷 적용은 없었다.

```sh
./gradlew --offline --console=plain --continue :now-hr:now-hr-service:compileJava :now-hr:now-hr-service:spotlessCheck :now-hr:now-hr-persistence:compileJava :now-hr:now-hr-persistence:spotlessCheck :now-hr:now-hr-service-default:compileJava :now-hr:now-hr-service-default:spotlessCheck :now-hr:now-hr-persistence-jpa:compileJava :now-hr:now-hr-persistence-jpa:spotlessCheck :now-hr:now-hr-service-default:test --rerun :now-hr:now-hr-persistence-jpa:test --rerun :now-hr:now-hr-inter-default:test --rerun :now-hr:now-hr-graphql-service-default:test --rerun :now-hr:now-hr-graphql-service-default-controller:test --rerun :now-hr:now-hr-cmm:test --rerun
./gradlew --offline --console=plain :now-mvc-server:now-admin-mvc-server:test --rerun --tests '*RegisteredEventListener*Test' --tests '*SnsSignupTransactionTest' -x :now-cm:now-cm-webui:minifyJS -x :now-mvc-server:now-admin-mvc-server:processResources
./gradlew --offline --console=plain :now-hr:now-hr-inter-default:spotlessCheck
```

| 구분 | 종료 코드 | 통과 | 실패 | 건너뜀·누락 |
|---|---:|---:|---:|---:|
| B HR 전체, 4모듈 컴파일·Spotless | 0 | 313 | 0 | 0 |
| C 관리자 등록 리스너·SNS 가입 | 0 | 53 | 0 | 0 |
| F 연동 Spotless | 0 | 해당 없음 | 0 | 0 |

B는 서비스 271, 연동 14, GraphQL 서비스 12, 컨트롤러 15, 공통 1건이다. JPA 자체 테스트는 NO-SOURCE이며 서비스 통합 테스트에서 실제 어댑터를 확인했다. 컴파일과 Spotless는 UP-TO-DATE였고 테스트는 --rerun으로 재실행했다.

변경 전 `/private/tmp/now249.4DqUqQzh/xml/`의 고유 식별자 297건과 재실행 313건을 대조했다. 기존 통과 282건과 공통 1건을 유지했다. AssertionFailedError 9건은 부서 예외 미발생 6건, 삭제 null 2건, 미기록 부모 필드 1건이었다. UnnecessaryStubbingException 2건은 부서 키 불일치, WantedButNotInvoked 3건은 전역 키 기대였다. [3단계](task_m100_249_stage3.md)와 [4단계](task_m100_249_stage4.md)의 이름 변경 4건을 일대일 대응했다. 기존 실패 14건과 신규 16건이 모두 통과했다. 허용된 잔여 실패는 없다.

### 4. 결함과 재검증

차단 결함과 새 회귀는 없다. 아래 기존 위험은 코드 대조로 확인했으며 실행 재현하지 않았다.

| 항목 | 심각도·차단 여부 | 위치와 조건 | 기대값과 관찰 | 이전 대비 |
|---|---|---|---|---|
| 부모 생략 부분 수정 | 별도 검토 · 비차단 | 자식 부서의 일반 edit에서 parentOid 생략. [공통 트리](../../../now-cm/now-cm-service/src/main/java/com/nowone/cm/service/abst/AbstractTreeService.java#L244-L252)와 [HR 어댑터](../../../now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/HrGroupJPAdapterRepository.java#L111-L118) | 부모 변경 요청이 없으면 기존 경로 유지가 기대된다. processEdit는 루트 경로·깊이를 계산하지만 updateToEntity는 null 부모를 반영하지 않아 기존 부모와 루트 경로가 함께 남을 수 있다. | 기준 커밋과 동일. 명시적 부모 변경·전용 이동과 구분해 별도 검토 권고 |

### 5. 추가 테스트와 미검증 항목

독립 테스트 파일을 추가하지 않았다. XML 식별자, 문서 링크, 허용 파일, SQL 바인딩과 대상 제외 조건을 대조했다. DB별 하위 행 갱신 결과, 운영 DB 잠금, 스키마 전환과 라우팅, 실제 비동기 실행기와 서버 간 전파, 기존 캐시 일괄 폐기와 자동 보정 배치는 검증하지 않았다.

### 6. 회차 판정

**PASS**. 승인 범위의 조건을 충족하고 필수 명령이 모두 종료 0이었다. 주관자는 검증 이후 허용된 기록만 추가됐는지 확인한다. 코드·테스트·설계·검사 기준이 바뀌면 전체 FINAL 검증을 다시 실시한다.
