# Stage 4 검증 보고서 — 최종 모듈 검증 및 소비 감사 정합

- **Issue / 마일스톤:** [NowOne/now-msa #183](https://github.com/NowOne/now-msa/issues/183) / `m100`.
- **일자 / 브랜치 / 검증 기준:** 2026-12-05 / `local/task183` / Stage 3 `1e4289a5d`.
- **결과:** 지정 명령 9개 모두 종료 코드 0. JUnit 결과 152건 중 29건은 이번 실제 실행, 123건은 기존 결과 재사용이다. 실패·오류·건너뜀 0건.

## 1. 검증 결과

JUnit 표기는 전체 / 성공 / 실패 / 오류 / 건너뜀이며, 각 모듈의 `build/test-results/test/TEST-*.xml`을 합산했다.

| 명령 | 종료 코드 | Gradle 대상 태스크 | JUnit |
| --- | ---: | --- | --- |
| `.\gradlew.bat :now-cm:now-cm-cmm:test --console=plain` | 0 | `UP-TO-DATE` (재실행 없음) | 114 / 114 / 0 / 0 / 0 (XML 19개) |
| `.\gradlew.bat :now-inter:common-impl:test --console=plain` | 0 | `UP-TO-DATE` (재실행 없음) | 9 / 9 / 0 / 0 / 0 (XML 1개) |
| `.\gradlew.bat :now-cm:now-cm-event:test --console=plain` | 0 | 실행 | 29 / 29 / 0 / 0 / 0 (XML 3개) |
| `.\gradlew.bat :now-am:now-am-service-default:compileJava --console=plain` | 0 | `UP-TO-DATE` | 해당 없음 |
| `.\gradlew.bat :now-hr:now-hr-service-default:compileJava --console=plain` | 0 | `UP-TO-DATE` | 해당 없음 |
| `.\gradlew.bat :now-cm:now-cm-cmm:spotlessJavaCheck --console=plain` | 0 | `UP-TO-DATE` | 해당 없음 |
| `.\gradlew.bat :now-inter:common-impl:spotlessJavaCheck --console=plain` | 0 | `UP-TO-DATE` | 해당 없음 |
| `.\gradlew.bat :now-am:now-am-service-default:spotlessJavaCheck --console=plain` | 0 | `UP-TO-DATE` | 해당 없음 |
| `.\gradlew.bat :now-hr:now-hr-service-default:spotlessJavaCheck --console=plain` | 0 | `UP-TO-DATE` | 해당 없음 |

최초 호출은 실행 도구의 1초 제한으로 중단됐다(도구 종료 143; Gradle 결과 없음). 위 표는 제한을 늘려 9개 명령을 모두 끝까지 실행한 결과다. 수행계획의 사전 `--dry-run`은 Stage 4에서 별도로 수행하지 않았다. 실제 출력에 금지 태스크는 없었다. Gradle의 향후 호환성 및 Java native-access 경고가 있었으나 명령 실패는 없었다.

## 2. 문서 정정 및 스냅샷 확인

- [#176 소비 모듈 정적 감사](task_m100_176_consumer_audit.md): [#182 종결 코멘트](https://github.com/NowOne/now-msa/issues/182#issuecomment-7425852368)(2026-12-04 UTC / 2026-12-05 KST)에 따라 AM 1개, HR 1개, CMS 13개, CT 3개를 **의도적 미등록(작업지시자 결정: 리스너는 필요에 따라 등록)**으로 정정했다. 결함 우선순위와 등록 보완 권고를 없애고 SHARE 역방향 불일치는 참고로만 남겼다. 발행·빈 등록 표의 파일:라인 근거와 나머지 분석은 보존했다. `BeanConfig`는 바꾸지 않았다.
- #183의 이력 컨텍스트 null 참조는 공통 서비스와 AM·HR 리스너 4개의 `ctxOrSystem()` 적용으로 구현상 해소됐다고 기록했다. 격리 Spring 컨텍스트 미구축 및 리스너 회귀 미실행은 별개다.
- [#177](https://github.com/NowOne/now-msa/issues/177)은 `params` 컨테이너를 격리할 뿐 `dto`·`beforeDTO` 및 맵의 가변 값은 깊게 복사하지 않는다. 이력은 소비 시점에 DTO를 직렬화하므로 발행과 소비 사이의 변경이 이력에 반영될 수 있다. `now-cm-event` 테스트 29건은 모듈 계약을 확인하며, 실제 비동기 이력 저장을 입증하지 않는다.

## 3. 미실행 및 범위

- **미충족:** 격리 Spring 컨텍스트(빈 목록·커밋 연동)는 미구축·미실행. 리스너 회귀, 실제 `AFTER_COMMIT` 호출/롤백, `@Async` 전파 및 실제 DB 저장, 운영 영향 빈도는 확인하지 않았다.
- 전체 스위트, GenTest, 관리자 서버 테스트, 운영/공유 DB 및 운영 DDL, Graphify 갱신, `spotlessApply`는 미실행이다. Stage 4에서는 Java 소스나 의존성을 변경하지 않았다. 커밋·병합·push·Issue 조작도 하지 않았다.
