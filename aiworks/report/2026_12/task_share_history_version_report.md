# 이력 버전 동시 채번과 회귀 검증

2026-12-13 · now-share · 평가 F-04-020·F-05-015 · 기준 `local/devel` @ `9808a4d4e`

같은 JVM에서 동일한 이력 대상에 쓰는 요청이 같은 버전을 저장하지 않도록 JPA INSERT 직전에 버전을 확정한다. 스키마를 유지하고 단일 JVM에서만 충돌을 막아 달라는 사용자의 선택을 적용했다. 통합은 별도 승인 대기 중이다.

## 원인과 변경

- 기존에는 독립 트랜잭션이 모두 같은 `MAX+1`을 읽은 뒤 그 값을 그대로 저장할 수 있었다. 수정 전 H2에서 네 요청의 예상값을 1로 맞추자 일반 OID는 유일 키 위반, null OID는 버전 `[1, 1, 1, 1]`이 재현됐다. 최댓값이 7인 체인에서도 입력값 1을 그대로 사용했다.
- `getNextTargetVersion`은 미리보기로 유지한다. 일반 이력·롤백 모두 `ShareHistoryJPAdapterRepository.insert`에서 테넌트 ID, 대상 유형, OID별로 잠근 후 현재 최댓값을 다시 조회한다. 입력 버전은 덮어쓰고 저장한 버전을 결과 DTO에 담는다.
- `ShareHistoryVersionLock`은 Hibernate 트랜잭션이 끝난 뒤에만 점유 기록을 제거하고 대기자를 깨운다. 같은 트랜잭션의 반복 저장은 앞선 행을 flush한 뒤 다음 번호를 읽는다. 다른 제약 위반을 버전 충돌로 오인해 재시도하지 않는다.
- 다른 대상의 저장은 독립적으로 진행한다. 중단된 외부 트랜잭션과 같은 대상의 독립 트랜잭션이 같은 스레드에서 대기하려 하면 즉시 실패한다. 여러 대상의 잠금 순서가 엇갈릴 때 등 대기 시간은 10초로 제한했다.

## 검증

[동시 채번 회귀 테스트](../../../now-share/now-share-persistence-jpa/src/test/java/com/nowone/share/persistence/jpa/ShareHistoryConcurrentVersionTest.java)의 일반·null OID 시나리오에서 독립 트랜잭션 4건이 모두 커밋됐고, 반환 버전과 재조회 버전 모두 `[1, 2, 3, 4]`였다. 기존 최대 7에서 8·9로 증가, 트랜잭션 취소, 별도 체인, Spring의 트랜잭션 중단·재개, 중복 PK로 인한 커밋 실패 후 해제도 검증했다.

```powershell
.\gradlew.bat --offline --console=plain :now-share:now-share-persistence-jpa:test --rerun :now-share:now-share-service-default:test --rerun :now-share:now-share-inter-default:test --rerun :now-share:now-share-graphql-service-default:test --rerun :now-share:now-share-persistence-jpa:spotlessCheck :now-share:now-share-service:spotlessCheck :now-share:now-share-inter:spotlessCheck :now-share:now-share-persistence:spotlessCheck :now-inter:common-impl:test --rerun --tests "*DefaultEventHistoryServiceTest" :now-mvc-server:now-admin-mvc-server:test --rerun --tests "*RegisteredEventListenerHistoryTest" -x :now-cm:now-cm-webui:minifyJS --continue -x :now-mvc-server:now-admin-mvc-server:processResources
```

- Gradle XML 기준으로 now-share 93건(JPA 37, 연계 24, 서비스 18, GraphQL 14), 공통 이벤트 9건, 관리 서버 리스너 이력 3건이 통과했다. 총 105건으로 실패·오류·건너뜀은 없다. 수정 모듈 4개의 Spotless 검사도 통과했다.
- 원래의 관리자 서버 `processResources`는 동일한 A2UI 카탈로그가 두 경로에서 복사되어 실패했다. 두 JSON의 SHA-256은 일치했다. 이력 리스너 테스트는 직접 구성한 격리 H2와 Spring 컨텍스트를 사용하므로 해당 리소스 태스크를 제외했다. 전체 서버 패키징은 미검증이다.
- 문서 계약 테스트 8건이 통과했다. 전체 문서 검사에서는 원본과 작업 브랜치 모두 [매뉴얼](../../../docs/manual/docs-as-code.md#L194)의 삭제된 `.github/workflows/docs.yml` 링크 1건이 실패했다. 이력 문서에서는 오류가 없었다.

## 적용 한계

[이력 저장 계약](../../../docs/reference/event-history.md#24-단일-jvm에서-동시-저장할-때)은 격리 H2의 READ_COMMITTED에서 확인했다. 선행 커밋이 다음 조회에 보이는 환경을 전제로 한다. 여러 JVM, 스냅샷을 고정하는 격리 수준, 어댑터를 우회하는 직접 저장은 보장하지 않는다. DBML·운영 스키마와 기존 데이터는 변경하지 않았다. 해당 커밋을 되돌리면 이전 채번 경로로 복귀하며 이력 데이터 복구 작업은 필요하지 않다.
