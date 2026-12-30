# #200 Stage 3 — 연결 지원 정책 및 정착 검증

- `github:NowOne/now-msa#200`, `V1.0.0`/`m100`, `local/task200`. Stage 1 `f4d173031`, Stage 2 `7507cb642`.
- MT-02: 관리자 서버 [JpaConfig](../../../now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/spring/config/JpaConfig.java#L39-L51)는 provider/resolver만 조립한다. `git grep -n -i -E 'after.statement|connection.handling.mode|jtatransactionmanager|hibernate.transaction.coordinator_class' -- '*.java' '*.yml' '*.yaml' '*.properties'` 종료 1(명시적 설정·사용 근거 없음; 운영 환경 설정은 미확인).
- Hibernate 7.4.1.Final 로컬 sources JAR의 `MultiTenantConnectionProvider.supportsAggressiveRelease()`는 `AFTER_STATEMENT`에 동일 underlying connection 재획득을 요구한다. `LogicalConnectionManagedImpl.determineConnectionHandlingMode()`는 해당 모드에서 provider가 지원하지 않으면 트랜잭션 후 반환으로 낮추며, `JdbcResourceLocalTransactionCoordinatorBuilderImpl.getDefaultConnectionHandlingMode()`도 트랜잭션 후 반환이다. 이 모듈의 범용 `DataSource`에서는 재획득 보장을 선언하지 않는다. 실제 운영 처리 모드·지원 범위 실측 결과는 아니다.
- MT-04: 실행하지 않는 오래된 DB별 예제를 제거하고, 반환 예외와 물리 연결 폐기의 한계를 주석/매뉴얼에 정확히 남겼다. 호스트 설정은 수정하지 않았다.

| 검증 명령 | 종료 및 근거 |
| --- | --- |
| `./gradlew.bat :now-cm:now-cm-multi-tenant:spotlessJavaApply -PspotlessIdeHook=<Stage 3 Java 두 파일> --offline --console=plain` | 0, `stage3-format.log` |
| `./gradlew.bat :now-cm:now-cm-multi-tenant:build :now-cm:now-cm-multi-tenant:spotlessCheck --offline --console=plain` | 0, `stage3-verify.log` |
| `$env:GRAPHIFY_VIZ_NODE_LIMIT='0'; graphify update .` | 0, `stage3-graphify.log`, 노드 42,015/관계 100,015/커뮤니티 2,218, `graph.html` 미생성 |
| `git diff --check` | 0 |

최종 JUnit XML **20/20**(resolver 5, provider 14, 통합 1; 실패·오류·건너뜀 0). 원본은 `now-cm/now-cm-multi-tenant/build/test-results/test/`, 사본은 `.scratch/workflow/task200-evidence/stage3-junit/`에 있다. Graphify의 SQL 파서 부재·일부 구문/심벌 경고는 그래프 추출 한계이며 운영 검증의 증거가 아니다.

- 독립 리뷰: Standards 수정 요구 0건. Spec은 초기 중단 보고서를 기준으로 보류했으나 최종 보고서·실행 로그·JUnit XML을 같은 리뷰어가 재대조한 뒤 남은 수락 조건 누락 0건으로 정정했다.
