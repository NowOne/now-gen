# #202 최종 결과보고서 v1 — 저장소 계약 정합성 및 검증 보완

- [GitHub NowOne/now-msa#202](https://github.com/NowOne/now-msa/issues/202) · `m2`(V1.0.0) · `local/task202` · 기준 `2f7a327d3`.
- 승인된 [수행계획 v1](../../plans/2026_12/task_m2_202.md) 및 [구현계획 v1](../../plans/2026_12/task_m2_202_impl.md)에 따라 Stage 1~4를 완료하고 로컬 커밋했다. 검증 실패에서 자동 전이하지 않았으며, 명시적 보정 승인과 같은 검증 성공을 확인한 뒤 재개했다. **최종 결과 승인·통합·Issue 종료는 대기**다.

## 1. 수락 조건과 결과

| 평가 항목 | 완료 내용 | 단계 커밋 |
| --- | --- | --- |
| EV-01 조회 상한 | JPA 플래그·offset/limit·page/size 동작을 정확히 문서화하고 테스트했다. CMS의 `.limit` 단독 호출은 기록했으며 동작 변경은 이번 범위에 없다. | [`2c12a6ed2` · Stage 1](../../working/2026_12/task_m2_202_stage1.md) |
| EV-02/04 트리 락 | REST 미지원 락은 HTTP나 후속 변경 없이 실패한다. 격리 H2의 실제 JPA 락 경합과 해제 후 갱신 및 트리 불변식을 확인했다. | [`d8ce84cab` · Stage 2](../../working/2026_12/task_m2_202_stage2.md) |
| EV-03/04 만료 캐시 | 삭제 순서 미보장, 상한, 실제 삭제 건수와 미만료·영구 보존을 두 캐시에서 검증했다. SQL·인덱스는 변경하지 않았다. | [`8040db4d7` · Stage 3](../../working/2026_12/task_m2_202_stage3.md) |
| EV-05/06 호환 의미 | 기본 `callByType` 빈 DTO와 JPA `addAll`의 null/빈 리스트 처리 동작을 유지하고 계약·테스트를 정리했다. | [`3d9478ece` · Stage 4](../../working/2026_12/task_m2_202_stage4.md) |

## 2. 검증

- Worktree 기준선: 대상 컴파일 및 지정 회귀·Spotless 검증 종료 0. Stage 1~4 최종 검증은 모두 종료 0. 실행 명령·로그·JUnit 결과 위치는 단계 보고서에 기록했다.
- 중복 없이 유지한 테스트 증거 **42건 통과**: Stage 4의 공통 기본 계약·JPA 회귀 22건, Stage 2 락 계약 3건, Stage 3 캐시 계약 17건. 모두 실패·오류·건너뜀 0. Stage 4의 트리·캐시 변경은 주석뿐이므로 Stage 2·3 테스트 증거를 재사용했다.
- 네 모듈 `spotlessCheck` 종료 0. 태스크 그래프에서 GenTest·게시·`spotlessApply`가 없음을 확인했다. 공개 시그니처·빌드 설정·의존성·스키마에는 변경이 없다.
- `GRAPHIFY_VIZ_NODE_LIMIT=0`으로 `graphify update .` 실행, 종료 0. Worktree의 로컬 `graph.json`·`GRAPH_REPORT.md` 갱신, HTML 없음. 그래프 추출기는 SQL 의존성 누락(17개 파일) 및 일부 파일의 파싱 경고를 보고했다. 그래프 경고는 Gradle 검증 결과와 별개이며, 산출물은 커밋하지 않았다.

## 3. 한계 및 최종 승인

- REST 운영 배선·운영 DB 락이나 캐시 실행 계획은 검증하지 않았다. 캐시 선택 순서나 HTTP 배포를 새로 보장하지 않는다. CMS 호출부의 상한 적용은 후속 작업 대상이다.
- Stage 1~4는 수행계획 v1 기준으로 각각 자동 승인했다. 초기 기준선 재실행과 세 차례 포맷 보정은 직접 승인 범위를 해당 검증에만 사용했다. 최종 결과·통합·Issue 종료는 자동 승인하지 않는다.
- 복구 단위는 단계 커밋이다. 되돌리기·통합·푸시·Issue 상태 변경은 수행하지 않았다.

## 4. 중단 및 재개 이력

> **재개 결과:** 승인된 share JPA 테스트의 줄바꿈 두 곳만 맞춘 뒤 동일 명령이 종료 0이었다. 테스트 3건 및 네 모듈 Spotless가 통과했다(`now-msa-task202-stage2-retry2.log`). 아래 중단 내용은 이력으로 보존한다.

**현재 중단 사유 및 필요한 결정:** 승인된 REST 줄바꿈 보정 후 같은 명령을 다시 실행했다. REST·격리 JPA 테스트 3건과 REST 포맷은 통과했으나, 첫 실행 때 도달하지 못한 share JPA의 `spotlessJavaCheck`가 `ShareGroupLockContractTest.java:64,137` 부근의 표현식 줄바꿈 두 곳을 지적했다. 전체 명령 종료 1. 해당 JPA 테스트의 두 곳만 포맷을 맞추고 동일 명령을 다시 실행할지 작업지시자 승인이 필요하다. Stage 2 파일은 미커밋 상태로 보존하며 통과한 Stage 1 커밋 `2c12a6ed2`는 유지한다.

## Stage 2 실행 근거

- 명령: `.\gradlew.bat --offline --no-daemon --console=plain :now-cm:now-cm-restclient-service:test --tests com.nowone.cm.restclient.AbstractTreeRestRepositoryTest --rerun :now-share:now-share-persistence-jpa:test --tests com.nowone.share.persistence.jpa.ShareGroupLockContractTest --rerun :now-cm:now-cm-repository:spotlessCheck :now-cm:now-cm-data-jpa:spotlessCheck :now-cm:now-cm-restclient-service:spotlessCheck :now-share:now-share-persistence-jpa:spotlessCheck`.
- 같은 명령의 `--dry-run`은 종료 0. 지정한 두 모듈 테스트만 포함했다(`now-msa-task202-stage2-dry.log`).
- 실제 명령 종료 1(53초), 로그 `now-msa-task202-stage2.log`. JUnit XML은 각 REST·share JPA 모듈의 `build/test-results/test`에서 위 2·1건의 통과를 확인했다. share JPA Spotless는 앞선 실패로 결과를 확보하지 못했다. Graphify 미실행.
- 첫 중단은 `AbstractTreeRestRepositoryTest.java:123`의 빌더 체인 포맷 오류였다. 작업지시자 승인에 따라 해당 줄바꿈만 수정했다. 재실행 종료 1(1분 53초), 로그 `now-msa-task202-stage2-retry.log`: REST·share JPA 테스트 2·1건 통과, REST Spotless 통과, share JPA Spotless 실패. 실패는 JPA 테스트의 줄바꿈 두 곳이며 운영 동작이나 테스트 결과 오류는 확인되지 않았다.
- Hyper-Waterfall 상태 `STAGE_IMPLEMENTING / BLOCKED`, 현재 단계 2. Stage 1만 사전 승인 조건 충족. Stage 2·3·4는 자동 승인되지 않았으며 Stage 3에 진입하지 않았다.

## 이전 Stage 1 중단 및 복구 이력

> **재개 결과:** 작업지시자 승인 후 Stage 1 Java 파일 두 곳의 줄바꿈만 CRLF로 통일했다. 동일 명령 재검증에서 JPA 테스트 21건 및 네 모듈 Spotless가 모두 통과했다(종료 0, `now-msa-task202-stage1-retry.log`). 아래 기록은 이전 중단 당시 상태다.

**현재 중단 사유:** Stage 1 대상 JPA 테스트는 21건 통과(중첩 스위트 포함, 실패·오류·건너뜀 0)했지만 `:now-cm:now-cm-repository:spotlessJavaCheck` 실패로 통합 검증 명령이 종료 코드 1을 반환했다. Spotless 출력에 `CmRepository.java`의 LF ↔ CRLF 차이만 나타났으며, `git ls-files --eol`에서 현재 Stage 1 Java 파일 두 개 모두 작업 트리 줄바꿈이 혼합(`w/mixed`)된 것으로 확인했다. Batch 규칙에 따라 `STAGE_IMPLEMENTING / BLOCKED`에서 정지했으며 수정·재실행은 하지 않았다.

**필요한 결정:** 이미 변경한 두 Stage 1 Java 파일의 줄바꿈만 이 Worktree의 기존 CRLF 형식으로 맞춘 뒤, 동일한 Stage 1 검증을 다시 실행할지 승인받는다. 포맷러 전체 적용, Git 설정 변경, 범위 밖 변경은 제안 범위가 아니다. Stage 1 변경은 미커밋이며 완료 또는 자동 승인된 Stage는 없다.

## 현재 Stage 1 검증 증거

- 명령: `.\gradlew.bat --offline --no-daemon --console=plain :now-cm:now-cm-data-jpa:test --tests com.nowone.cm.data.jpa.persistence.abst.JpaPageContractTest --tests com.nowone.cm.data.jpa.persistence.abst.JpaPageOffsetContractTest --tests com.nowone.cm.data.jpa.persistence.abst.AbstractJPAAdapterAddAllTest --rerun :now-cm:now-cm-repository:spotlessCheck :now-cm:now-cm-data-jpa:spotlessCheck :now-cm:now-cm-restclient-service:spotlessCheck :now-share:now-share-persistence-jpa:spotlessCheck`
- 결과: 종료 1, 43초, `now-msa-task202-stage1.log`의 Spotless diff 참조. 첫 Spotless 실패 이후 같은 호출의 나머지 모듈 Spotless 결과는 미확정.
- JUnit XML: `now-cm/now-cm-data-jpa/build/test-results/test`의 `JpaPageContractTest` 4건, `JpaPageOffsetContractTest` 5건 및 중첩 2건, `AbstractJPAAdapterAddAllTest` 7건 및 중첩 3건. `git diff --check HEAD` 종료 0. Graphify 갱신은 미완료 Stage에서 중단해 미실행.

## 이전 기준선 중단 및 복구 이력

> **2026-12-06 재개 기록:** 작업지시자가 승인한 분리 재실행에서 컴파일(종료 0), 회귀 30건(종료 0), 포맷 검사(종료 0)가 모두 통과해 아래 보류를 해제했다. 초기 중단 증거는 보존한다. 최종 상태는 이후 완료 또는 중단 보고에 반영한다.

**중단 사유 및 필요한 결정:** Gradle 사전 점검과 기준선 검증을 같은 셸 호출에 실행했다. 태스크 그래프 점검은 3분 35초에 종료 코드 0으로 끝났으나, 실제 Gradle 실행이 시작된 뒤 셸 호출의 240초 제한을 넘겨 도구가 종료했다(셸 종료 코드 143, SIGTERM). Gradle 실제 실행의 종료 코드는 확보하지 못했다. 승인된 Batch 중단 규칙에 따라 Stage 1 진입 전 멈췄다. 재개하려면 동일 검증 범위에서 명령을 분리하고 기준선 실행 제한을 늘리는 재실행 승인이 필요하다.

## 1. 작업 및 승인

- [GitHub NowOne/now-msa#202](https://github.com/NowOne/now-msa/issues/202) · `m2`(`V1.0.0`) · `local/task202` · HEAD `2f7a327d3`.
- [수행계획 v1](../../plans/2026_12/task_m2_202.md) Stage 1~4 Batch 승인 및 [구현계획 v1](../../plans/2026_12/task_m2_202_impl.md)·소스 수정·단계별 로컬 커밋 승인 확인.
- 상태: `IMPL_PLAN_APPROVED`, `stage=0`, `hold=BLOCKED`. 자동 승인·완료 Stage 없음. 이 문서는 중단 기록이며 최종 결과 승인 요청이 아니다.
- 검증 경로는 앞 단계에서 `verification-planning`으로 설계했다. 실행 준비에서 `java-coding-standards`를 확인했으나 Java 파일은 변경하지 않았다.

## 2. 실행과 증거

Worktree에서 아래 태스크 인자 목록을 사용했다. 두 명령은 한 셸 호출(제한 240초)에서 순차 실행됐다.

```powershell
$g = @('--offline','--no-daemon','--console=plain')
$tasks = @(
    ':now-cm:now-cm-repository:compileJava',
    ':now-cm:now-cm-restclient-service:compileJava',
    ':now-cm:now-cm-data-jpa:compileTestJava',
    ':now-share:now-share-persistence-jpa:compileTestJava',
    ':now-cm:now-cm-data-jpa:test',
    '--tests','com.nowone.cm.data.jpa.persistence.abst.JpaPageContractTest',
    '--tests','com.nowone.cm.data.jpa.persistence.abst.JpaPageOffsetContractTest',
    '--tests','com.nowone.cm.data.jpa.persistence.abst.AbstractJPAAdapterAddAllTest','--rerun',
    ':now-share:now-share-persistence-jpa:test',
    '--tests','com.nowone.share.persistence.jpa.ShareCacheTtlContractTest',
    '--tests','com.nowone.share.persistence.jpa.ShareCacheKeyContractTest','--rerun',
    ':now-cm:now-cm-repository:spotlessCheck',
    ':now-cm:now-cm-data-jpa:spotlessCheck',
    ':now-cm:now-cm-restclient-service:spotlessCheck',
    ':now-share:now-share-persistence-jpa:spotlessCheck'
)
.\gradlew.bat @g @tasks --dry-run
.\gradlew.bat @g @tasks
```

| 검증 | 결과 | 증거 |
| --- | --- | --- |
| 태스크 그래프 | 통과(Gradle 종료 0, 3분 35초) | `now-msa-task202-baseline-dry.log`: 지정한 두 테스트 태스크만 계획. GenTest·게시·자동 포맷 적용 없음. |
| 실제 기준선 | 미확정(셸 종료 143, Gradle 종료 코드 없음) | `now-msa-task202-baseline.log`: Gradle 단일 실행 데몬 시작 안내까지만 기록. 태스크·JUnit 결과 없음. |
| 소스·Git·Graphify | Stage 미착수 | Java 및 설정 변경 없음, Stage 커밋 없음. 소스를 변경하지 않아 Graphify 갱신 미실행. |

로그는 세션의 OpenCode 임시 디렉터리에 있다. 환경의 실행 제한으로 검증이 끝나지 않았으며, 컴파일 오류나 테스트 실패가 확인된 것은 아니다. 이전 평가의 통과 결과는 이 브랜치의 기준선을 대신하지 않는다.

## 3. 재개 제안

기존에 확인한 태스크 그래프와 승인 범위를 유지한다. 컴파일, 두 모듈의 필터 테스트, 포맷 검증을 독립 실행으로 나누고 각 호출 제한을 15분으로 설정하되, 승인된 Batch 전체 예산 120분은 확대하지 않는다. 실행 종료 코드와 필터별 JUnit XML을 확보한다. 전부 통과한 뒤에만 `hold`를 해제하고 Stage 1에 진입한다. 재실행에서도 실패·시간 초과가 발생하면 소스 수정 없이 다시 중단한다.
