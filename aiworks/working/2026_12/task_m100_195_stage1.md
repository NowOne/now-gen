# Stage 1 완료보고서 — 엄격 스터빙 복구 (#195)

- Issue / 마일스톤 / 브랜치: [github:NowOne/now-msa#195](https://github.com/NowOne/now-msa/issues/195) / `m100` / `local/task195`.
- 수행계획 v1 Stage 1~3 Batch 승인 및 별도 구현계획 v1·소스 수정·검증·Stage 커밋 승인 확보. 인코딩 비교 오류 중단 후 사용자 “승인”으로 **소스 추가 변경 없는 UTF-8 재검증·기존 Stage 재개**를 승인받았다.
- 선택 Skill: Hyper-Waterfall·Skill Router(게이트·HIGH·Stage 1), Diagnosing Bugs·Verification Planning(실패 원인/증거), Java Coding Standards(테스트 변경 규칙).

## 1. 변경 및 의미 보존

- 허용된 `GqlSchemaMappingAspectTest.java` 한 파일에서 미사용 getCompOid 스터빙 7개·COMP_OID 상수를 제거하고 한국어 설명을 추가했다.
- 기존 8개 테스트·assertion·verify·100회 반복·fixture·strictness는 유지했다. 운영 코드·build.gradle·의존성·인가 정책 변경 없음.
- `spotlessJava`는 build 출력만 준비했으며 허용 파일의 줄바꿈만 그 출력에 맞췄다. 전역 Apply 없음.

## 2. 검증·중단·재개

| 실행·검토 | 종료·결과 | 근거 |
| --- | --- | --- |
| `.\gradlew.bat --offline --console=plain :now-cm:now-cm-graphql-controller:spotlessJava` | 0, 포맷 준비 | `.scratch/workflow/task195-stage1-format-prepare.log` |
| `.\gradlew.bat --offline --console=plain :now-cm:now-cm-graphql-controller:test --tests "com.nowone.cm.graphql.controller.GqlSchemaMappingAspectTest" :now-cm:now-cm-graphql-controller:spotlessJavaCheck` | 0, 실제 compileTestJava/test, **8/8**, failures/errors/skipped 0 | `.scratch/workflow/task195-stage1-test-format.log`, `task195-stage1-xml/` |
| 최초 소스 범위 비교 | 1, 한글 출력 디코딩 차이 | [중단 보고](../../report/2026_12/task_m100_195_report.md) |
| 사용자 재개 승인 후 UTF-8 명시 정확 diff 비교·XML 대조·`git diff --check` | 0, 승인한 7개 구문 제거·상수→설명 외 변경 없음 | Git 실제 diff·동일 XML·재개 실행 결과 |

재개 시 소스를 추가 수정하지 않아 이미 성공한 8/8·포맷 증거를 재사용했다. 전체 모듈 21건·build는 Stage 2이며 이 결과로 대체하지 않는다. Graphify는 Stage 3에서 수행한다.

## 3. 완료 게이트

본 보고서·테스트·계획·todo·중단 이력을 Stage 1 로컬 커밋에 포함한다. 성공 검증·범위·보고·커밋을 모두 확인한 뒤 `사전 일괄 승인(수행계획 v1 §6 승인)`으로 Stage 1을 승인하고 Stage 2로 진행한다. 최종 승인·merge/push·Issue close는 미승인이다.
