# Stage 2 완료보고서 — 전체 모듈 회귀·build (#195)

- Issue / 마일스톤 / 브랜치: [github:NowOne/now-msa#195](https://github.com/NowOne/now-msa/issues/195) / `m100` / `local/task195`.
- Stage 1 `252cda941`의 성공·보고·커밋을 확인하고 `사전 일괄 승인(수행계획 v1 §6 승인)` 범위의 Stage 2로 진입했다. 소스 추가 변경 없음.
- Hyper-Waterfall·Skill Router·Verification Planning을 적용해 필터 테스트 결과와 전체 모듈 증거를 구분했다.

## 1. 정확한 실행·결과

```powershell
.\gradlew.bat --offline --console=plain :now-cm:now-cm-graphql-controller:build :now-cm:now-cm-graphql-controller:dependencyInsight --dependency slf4j-api --configuration testRuntimeClasspath
```

- 종료 **0**, 23 tasks(4 executed·19 UP-TO-DATE). 필터 없는 대상 모듈 `test`가 실제 실행됐으며 jar·sourcesJar·dependencyInsight도 실제 실행됐다.
- 포맷 검사는 Stage 1 이후 소스가 같아 UP-TO-DATE로 유효 결과를 재사용했다. 새 검사 실행으로 부풀리지 않는다.
- 로그: `.scratch/workflow/task195-stage2-build-dependency.log`.
- SLF4J API는 `2.0.18 → 2.0.20`(selected by rule), `now-cm-graphql → testRuntimeClasspath`로 공급된다. 의존성 추가·버전 수정 없이 현재 계약을 확인했다.

## 2. XML 직접 집계

| testsuite | tests | failures | errors | skipped |
| --- | ---: | ---: | ---: | ---: |
| GqlBatchLoadHelperTest | 11 | 0 | 0 | 0 |
| GqlSchemaMappingAspectTest | 8 | 0 | 0 | 0 |
| SearchParamArgumentBinderTest | 2 | 0 | 0 | 0 |
| 합계 | **21** | **0** | **0** | **0** |

원본은 대상 모듈 `build/test-results/test/TEST-*.xml`, 보관은 `.scratch/workflow/task195-stage2-xml/`. 과거 기준선이나 Stage 1 반복 실행을 중복 합산하지 않았다. 검증 후 Git 작업 트리는 깨끗했다.

## 3. 한계·다음 게이트

- Gradle 10 호환·JVM 네이티브 접근·클래스 공유 경고는 남지만 실패 원인이 아니다.
- 실제 GraphQL 프록시·필드 보안 정책·DB·HTTP·부하·GenTest·전체 루트 스위트는 미실행. #196의 완료를 주장하지 않는다.
- 본 보고를 Stage 2 로컬 커밋으로 남기고 성공·범위·보고·커밋을 대조한 뒤 자동 승인한다. Stage 3은 독립 리뷰·Graphify·최종 보고이며 소스 추가 수정 계획은 없다.
