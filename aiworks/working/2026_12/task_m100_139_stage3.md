# #139 Stage 3 완료보고서 — 통합 검증·Graphify·최종 결과

- Issue: [GitHub #139](https://github.com/NowOne/now-msa/issues/139) (상위 #137) · 마일스톤 `m100`(`V1.0.0`)
- 브랜치: `local/task139` · Worktree `../wt/task139/now-msa` · 기준 `a8882e94faf0397abcdeca7e939aae8f45ec86ad`
- 상태: `FINAL_REPORT_DRAFTED` · Batch 모드 · 사전 일괄 승인(수행계획서 v1 §3)
- 선택된 Skill: `hyper-waterfall`, `skill-router`, `graphify`

## 1. 변경 범위 전체

| 종류 | 파일 | 커밋 |
|---|---|---|
| 빌드 | `now-cm/now-cm-cmm/build.gradle` | `385e46c6b` |
| 테스트 | `now-cm/now-cm-data/src/test/java/com/nowone/cm/data/CmmPublicApiDependencyTest.java` (신규) | `533724f1e` |
| 보고 | `aiworks/working/2026_12/task_m100_139_stage1.md` | `385e46c6b` |
| 보고 | `aiworks/working/2026_12/task_m100_139_stage2.md` | `533724f1e` |
| 보고 | `aiworks/working/2026_12/task_m100_139_stage3.md` (본 문서) | Stage 3 커밋 |

Java 소스, 공개 시그니처, 의존성 버전, `now-cm-data`의 `build.gradle`은 변경하지 않았다.

## 2. 통합 검증 결과

| 검증 | 결과 | 근거 |
|---|---|---|
| `./gradlew :now-cm:now-cm-cmm:build --offline --console=plain --no-daemon` | PASS | 종료 코드 0, `BUILD SUCCESSFUL in 7s`. JUnit 51건·실패 0 |
| `./gradlew :now-cm:now-cm-data:build --offline --console=plain --no-daemon` | FAIL(기준선 실패만) | 종료 코드 1. JUnit 43건·실패 1건. 실패는 기준선과 동일 |
| `./gradlew :now-cm:now-cm-crypto-bc:build --offline --console=plain --no-daemon` | FAIL(기준선 실패만) | 종료 코드 1. JUnit 27건·실패 16건. 실패는 기준선과 동일 |
| 회귀 기준선 대조 | PASS | 3개 모듈 모두 신규 실패 0건, 기준선에서 사라진 실패 0건. 실패 테스트 ID 집합이 기준선과 완전히 일치 |
| 추가 소비 모듈 컴파일 | PASS | `:now-cm:now-cm-client:compileJava`, `:now-cm:now-cm-graphql:compileJava`, `:now-cm:now-cm-passwd:compileJava`, `:now-cm:now-cm-token-jwt:compileJava` 동시 실행, 종료 코드 0, `BUILD SUCCESSFUL in 9s` |
| 게시 POM scope | PASS | `gson`·`uuid-creator` `compile`, 나머지 3개 `runtime` |
| 결함 재현 대조 | PASS | Stage 1 소스 원복 시 소비자 테스트가 컴파일 오류 12건으로 실패, 복원 후 4건 통과 |
| 허용 파일 대조 | PASS | `git status --porcelain`에서 소스 변경 1개와 착수 전 문서 3개만 확인. `build/` 산출물 미표시 |
| Graphify 갱신 | PASS | `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .` 종료 코드 0. `graphify-out/graph.json`·`GRAPH_REPORT.md` 갱신(38537 노드), HTML 미생성 |
| 금지 동작 | NOT_RUN | `:now-cm:now-cm-gen:test`, `spotlessApply`, 저장소 전체 `build`, `git push`·`merge`, Issue 조작, 운영 DDL·운영 DB 접근 |

`graphify-out/`은 `.gitignore` 대상이므로 커밋 대상이 아니다.

## 3. 해결된 문제

`now-cm-cmm`의 공개 API가 Gson과 uuid-creator 타입을 노출하면서 해당 의존성을 `implementation`으로 선언해, 소비자가 의존성을 중복 선언하지 않으면 해당 타입을 컴파일할 수 없던 불일치를 해소했다.

- `gson`·`uuid-creator`를 `api`로 전환해 `now-cm-cmm`의 소비자가 컴파일·실행 클래스패스 양쪽에서 해당 타입을 받는다.
- 게시 POM에서 두 의존성이 `compile` scope로 기록되어 외부 소비자에게도 동일하게 공개된다.
- `now-cm-data`가 직접 선언 없이 공개 타입을 사용하는 회귀 테스트로 계약을 고정했다.

## 4. 남은 위험과 미검증 항목

- **기준선 실패 17건이 잔존한다.** `now-cm-data` 1건(`DefaultMapDataServiceTest`의 `UnsupportedOperationException`)과 `now-cm-crypto-bc` 16건(BouncyCastle `pad block corrupted`, `InvalidKeySpecException` 등)이다. 모두 본 작업 착수 이전부터 존재하며 변경으로 추가되거나 사라지지 않았다. 두 모듈의 빌드 명령은 이 때문에 종료 코드 1을 반환한다. 원인과 수정은 별도 작업 대상이다.
- **클래스패스 확대**: `api` 전환으로 `now-cm-cmm`의 모든 소비자의 컴파일 클래스패스에 `gson`·`uuid-creator`가 추가된다. 확인한 소비 모듈 4개는 컴파일에 문제가 없으나, 저장소 전체 빌드는 부작용과 기준선 실패가 있어 실행하지 않았다.
- **미사용 의존성**: `now-cm-cmm`의 `java-uuid-generator`·`commons-codec`은 이 모듈 소스에서 사용되지 않는다. 제거 시 게시 산출물의 런타임 클래스패스가 바뀌므로 이번 범위 밖이다.
- **소비자 정리 미실시**: `now-am-inter-default` 등 6개 모듈의 불필요해진 `gson` 직접 선언은 범위 밖이다.
- **수치 변환 정책**: `GsonMapDeserializer`가 정수를 `Long`으로 반환하는 계약은 그대로다. #139 범위가 아니며 별도 이슈 대상이다.
- **미검증**: 외부 publish 소비자의 실제 컴파일·실행, 전체 저장소 빌드, 운영 배포 환경의 클래스패스 충돌 여부.

## 5. 승인 상태와 다음 단계

- Stage 1~3은 사전 일괄 승인(수행계획서 v1 §3, Batch `approved_stages: 1-3`)으로 처리했다.
- 최종 결과보고서 승인을 요청한다. 승인 후 `local/devel` 통합, `devel` push, GitHub #139 종료는 각각 별도 승인 대상이다.
