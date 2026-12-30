# #218 최종 결과보고서 v1 — 서명 타입 매핑과 RSA-PSS 제공자 호환 개선

- 공식 Issue: [GitHub NowOne/now-msa #218](https://github.com/NowOne/now-msa/issues/218). 마일스톤 `V1.0.0 (m100)`, 작업 브랜치 `local/task218`, 기준 `4d686144a`. Full / HIGH / Batch.
- [수행계획서 v1](../../plans/2026_12/task_m100_218.md) §4·§5에 대한 작업지시자 메시지 `수행계획서 v1과 Stage 1~3을 Batch 모드로 승인`과 [구현계획서 v1](../../plans/2026_12/task_m100_218_impl.md) 범위에 대한 메시지 `승인`에 따라 구현·소스 수정·지정 검증과 단계별 로컬 커밋을 수행했다. 세 단계와 **최종 결과 및 지정 문서 4개의 로컬 커밋**은 승인되었다.

## 1. 단계별 결과

| 단계 | 로컬 커밋 및 보고서 | 결과 |
|---|---|---|
| Stage 1 | `4e1a415ed` · [단계 보고서](../../working/2026_12/task_m100_218_stage1.md) | `RS256/384/512`, `PS256/384/512`만 정확한 RSA SHA-2 프로필에 매핑했다. JDK·BC에서 PSS의 해시·MGF1·솔트·트레일러를 명시했다. 25건 통과. |
| Stage 2 | `0425d2584` · [단계 보고서](../../working/2026_12/task_m100_218_stage2.md) | JWT 보호 헤더 `alg`와 호출자가 명시한 신뢰된 기대 타입을 대조한다. 라이선스 기존 3분할 형식과 PS256 계약을 유지했다. 33건 통과. 기존 JWT 테스트 컴파일 실패는 재발하지 않았다. |
| Stage 3 | `228768679` · [단계 보고서](../../working/2026_12/task_m100_218_stage3.md) | 새 XML 7개에서 33건 통과, 실패·오류·건너뜀 각 0. 대상 6개 모듈 `compileJava` 종료 0(인접 3개 실제 실행, 대상 3개 `UP-TO-DATE`). 결합 변경 범위와 배포·롤백 제약을 검토했다. |

단계별 수치는 각각의 실행 결과이며, 반복한 회귀 테스트를 합산하지 않았다.

## 2. 기준선과 검증 근거

- 변경 전 코어·BC 선별 테스트 6건이 통과했다. 유일한 기준선 실패는 `./gradlew --offline --console=plain --no-build-cache :now-cm:now-cm-token-jwt:compileTestJava --rerun` (dry-run 0, 실행 1)이다. 기존 테스트가 직접 참조한 BC 모듈은 `testRuntimeClasspath`에만 있고 `testCompileClasspath`에는 없었다. 이는 **기존 기준선 FAIL**이며 PASS나 단계 검증 근거로 계산하지 않았다. 기준선 전체 명령·classpath별 진단은 WSM에, 단계별 명령과 결과는 각 단계 보고서에 기록했다.
- 최종 회귀의 정확한 4개 Gradle 명령은 [Stage 3 보고서의 검증 절](../../working/2026_12/task_m100_218_stage3.md#검증-결과)에 있다. 각 명령의 dry-run 및 본 실행은 모두 종료 0이다. 새 XML 기준 코어 17, BC 10, JWT 6건이 통과했다. JDK 25.0.2 워커에서 초기화 후 `SunRsaSign`과 BC 1.80을 확인했다.
- Stage 3 증거: `/private/var/folders/2_/cyts3lsd4lqbfljwvzt13z6r0000gn/T/opencode/task218-stage3.XSyb9F/`의 `commands.log`, `graphs.log`, `core`·`bc`·`jwt`·`compile` 각각의 `.dry.log`와 `.log`, `TEST-*.xml` 7개.
- Stage 1·2의 `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .`는 각 종료 0이다. Git 무시 경로의 로컬 출력만 갱신했고 HTML은 생성하지 않았다. 문서 전용인 Stage 3에서는 다시 실행하지 않았다.

## 3. 배포 및 롤백 한계

- 전체 테스트 스위트를 실행하지 않았고, 실제 발급물·운영 키·운영 인벤토리·배포는 검증하지 않았다. 배포 전 서명자·검증자·제공자·기존 타입·키 버전 식별자·만료·재발급 담당자를 확인해야 한다.
- JWT 검증에는 기대 서명 타입을 명시해야 한다. 기존 JWT·라이선스는 실제 서명이 지원 RSA SHA-2 프로필과 정확히 일치하는 경우에만 읽는다. SHA-1이나 잘못 표기된 알고리즘에 대한 예외는 없다. 미지원 자산과 기대 타입이 설정되지 않은 클라이언트는 배포 전에 이관·설정 또는 재발급이 필요할 수 있다.
- 장애가 발생하면 배포를 중단하고 호환성·발급 현황을 확인한다. 코드 롤백은 별도 승인 대상이며, 운영에서 결함 있는 기본 매핑을 다시 활성화하거나 미지원 타입 예외를 추가하지 않는다.

## 4. 최종 승인 기록

작업지시자 답변 `승인`을 `2026-12-07T17:05:51+09:00`에 확인했다. 승인 대상은 **최종 결과보고서 v1의 결과와 아래 정확히 네 파일의 로컬 문서 커밋만**이다. 승인 당시 보고서 SHA-256은 `6d2c76b9b5e91a55391ba11037ac8c98cd35a925a10da7d678a33098360e1ddb`, HEAD는 `228768679775be01823e8ba30e9785cb7d0f42b8`였다.

1. `aiworks/plans/2026_12/task_m100_218.md`
2. `aiworks/plans/2026_12/task_m100_218_impl.md`
3. `aiworks/report/2026_12/task_m100_218_report.md`
4. `aiworks/todos/2026_12/todo_20261207.md`

이 문서 커밋에는 `local/devel` 통합, merge, push 및 Issue 종료가 포함되지 않는다. 모두 별도 승인 대상이다.
