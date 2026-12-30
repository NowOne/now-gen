# Stage 2 검증 보고서 — 공통 이벤트 이력 저장 경계

- GitHub: [NowOne/now-msa #183](https://github.com/NowOne/now-msa/issues/183) · 마일스톤: `m100` · 브랜치: `local/task183` · 기준 커밋: `cceac5a98`
- Stage 1·2 구현 승인 범위 중 Stage 2다. Java 및 JUnit 코드는 `java-coding-standards`를 따르며, 단계별 커밋은 오케스트레이터가 수행한다.

## 결정 및 변경 파일

- `now-inter/common-impl/src/main/java/com/nowone/common/service/impl/DefaultEventHistoryService.java`
  - D1·D3 (`:45`): `ctxOrSystem()`으로 현재 요청을 가져오거나 새 합성 컨텍스트를 생성해, 컨텍스트가 없는 경우에도 이력 저장 호출을 계속한다.
  - D2 (`:64`): `ctx.nextRequestSeq()`로 순번을 발급하며 하드코딩을 제거했다.
  - D4 (`:27–39,62–65`): `targetType`이 null 또는 blank면 경고를 남기고 대상 버전 조회와 저장을 건너뛴다. nullable인 `targetOid`는 계속 허용하며, 더 엄격한 `hasValidTarget()`은 선택적 검사로 문서화만 했다.
  - 기존 DTO JSON 직렬화, `ADD`의 `histBefore` 제외, 대상 버전 조회와 이력 필드 매핑은 유지했다(`:42–90`).
- `now-inter/common-impl/src/test/java/com/nowone/common/service/impl/DefaultEventHistoryServiceTest.java:32–143` — Mockito로 `addEvent` 인자를 캡처하고 요청/합성 식별자, 순번, 잘못된 대상 유형, nullable 대상 OID, `EDIT`/`ADD` 직렬화 규칙을 검증한다.
- `aiworks/working/2026_12/task_m100_183_stage2.md` — 본 보고서.

## 로깅과 검증

`compileClasspath`에 `org.slf4j:slf4j-api:2.0.18`이 있음을 확인했다. 저장소 관례대로 `org.slf4j.Logger`와 `LoggerFactory`를 사용했으며, Commons Logging으로 우회하거나 `build.gradle`을 변경하지 않았다.

| 명령 | 종료 코드 | 결과 |
| --- | ---: | --- |
| `.\gradlew.bat :now-inter:common-impl:dependencies --configuration compileClasspath --console=plain` | 0 | JUnit 해당 없음. SLF4J API `2.0.18` 확인 |
| `.\gradlew.bat :now-inter:common-impl:test --console=plain` | 0 | JUnit 실행 9, 성공 9, 실패 0, 오류 0, 건너뜀 0 |
| `.\gradlew.bat :now-inter:common-impl:spotlessJavaCheck --console=plain` (최초) | 1 | JUnit 해당 없음. Stage 2 변경 Java 파일 2개의 포맷 위반 |
| `.\gradlew.bat :now-inter:common-impl:spotlessApply --console=plain` | 0 | JUnit 해당 없음. 위반이 확인된 모듈에만 적용 |
| `.\gradlew.bat :now-inter:common-impl:spotlessJavaCheck --console=plain` (재검사) | 0 | JUnit 해당 없음. 포맷 검사 통과 |

건수는 `now-inter/common-impl/build/test-results/test/TEST-com.nowone.common.service.impl.DefaultEventHistoryServiceTest.xml` 기준이다. 테스트 태스크는 `NO-SOURCE`가 아니었고, 대상 유형 누락 검증의 파라미터 3건을 포함해 실행됐다.

## 한계 및 다음 단계 진입 조건

- 단위 테스트는 저장 인터페이스 호출 계약을 확인한다. 실제 DB 저장, Spring 트랜잭션의 `AFTER_COMMIT` 통합 동작, 배포 환경 로깅 설정은 검증하지 않았다.
- 전체 스위트, GenTest, 관리자 서버 테스트, 운영 DDL/DB 작업은 승인 범위 밖이다. 허용 목록 밖 파일을 변경하는 Graphify 갱신도 실행하지 않았다.
- 오케스트레이터가 Stage 1·2 결과와 허용 파일 범위를 확인하고 단계별 커밋을 남긴 뒤, Stage 3 승인 범위를 확인한다. Stage 3 대상은 `now-am` 리스너 1개와 `now-hr` 리스너 3개이며 현재 단계에서 변경하지 않았다.
