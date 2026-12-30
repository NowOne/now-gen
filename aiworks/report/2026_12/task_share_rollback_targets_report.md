# 롤백 지원 대상과 명세 정리

2026-12-14 · `docs/share-rollback-targets` · 기준 `local/devel` @ `054c5da65`

## 확인 결과

설정과 코드를 복원할 수 있다고 읽히던 명세를 [기본 구현의 지원 대상](../../../docs/reference/event-history.md#롤백-지원-대상)에 맞췄다. `ShareConfig`·`ShareCode` 복원은 설계 후보로 유지했다. 현재 기본 구현은 `HrUser`만 복원 이벤트를 발행한다. 이력 응답은 원본 이력이며 업무 데이터가 복원됐다는 증거로 쓸 수 없다.

- 요구사항, 설계서, 모듈 안내, 이력 참조, DBML 설명 및 인터페이스 Javadoc을 정리했다.
- 미지원 대상 거부, 사전 무결성 검증과 발행 실패 정책은 변경하지 않았다. 새 복원 대상도 추가하지 않았다.
- 운영 Java 파일 3개의 Javadoc을 제외한 코드와 DBML의 설명을 제외한 구조가 기준 커밋과 동일함을 확인했다. 문서·주석·테스트만 변경해 Graphify 운영 코드 그래프 갱신은 생략했다.

## 검증

[등록 리스너 롤백 테스트](../../../now-mvc-server/now-admin-mvc-server/src/test/java/com/nowone/web/mvc/spring/event/RegisteredEventListenerRollbackTest.java) 6건을 추가했다. 실제 이력 서비스와 JPA, H2, Spring 이벤트 발행, 사용자 리스너를 연결했다. 실행 순서를 재현하기 위해 비동기 실행기를 동기 실행기로 대체했고 HR 저장소와 캐시는 대역을 사용했다.

- `HrUser` 수정 이력은 커밋 전 원본 이력 OID로 이벤트를 발행하고 커밋 후에만 이전 사용자 정보로 저장소 수정을 한 번 요청했다. 트랜잭션이 취소되면 원본 이력만 남고 HR 저장소 호출은 없었다.
- `ShareConfig`, `ShareCode`, `ShareGroup`, 미등록 유형은 롤백 이력이 저장됐지만 복원 이벤트가 발행되지 않았다.

```powershell
.\gradlew.bat --offline --console=plain :now-share:now-share-service-default:test :now-share:now-share-cmm:spotlessCheck :now-share:now-share-service-default:spotlessCheck :now-share:now-share-persistence-jpa:test :now-share:now-share-inter-default:test :now-share:now-share-graphql-service-default:test :now-hr:now-hr-service-default:test --tests '*HrUserEventListenerTest' :now-inter:common-impl:test --tests '*DefaultEventHistoryServiceTest' :now-mvc-server:now-admin-mvc-server:test --tests '*RegisteredEventListener*Test' -x :now-cm:now-cm-webui:minifyJS -x :now-mvc-server:now-admin-mvc-server:processResources --continue
```

Gradle 결과 XML 기준 130건 통과(공유 97, 공통 이력 9, 사용자 리스너 5, 관리자 리스너 19). 실패·오류·건너뜀 없음. 변경 Java 4개 파일의 Spotless 검사와 문서 계약 테스트 8건도 통과했다.

기존 관리자 서버 A2UI 리소스 중복으로 리소스 패키징 및 JS 압축을 제외했다. 운영 DB와 실제 사용자 변경은 검증 범위 밖이다. 문서 185개 링크 검사에서 `docs/manual/docs-as-code.md` 194행의 삭제된 `.github/workflows/docs.yml` 링크 오류 1건이 남았다. 변경한 문서에는 오류가 없었다. `local/devel` 통합은 별도 승인 대기 중이다.
