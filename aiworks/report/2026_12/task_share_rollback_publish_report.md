# 롤백 이벤트 발행 실패 처리

2026-12-14 · `fix/share-rollback-publish` · 기준 `local/devel` @ `e90dafcb9`

## 처리 기준

[이력 이벤트 처리 문서](../../../docs/reference/event-history.md#롤백-지원-대상)와 [NFR-103, NFR-209](../../../docs/specs/now-share/SRS.md)에 발행 중 예외와 커밋 후 실패의 차이를 명시했다.

- `DefaultShareHistoryService.rollback`에서 발행 작업이 런타임 예외를 던지면 원본 및 새 이력 OID와 예외 유형을 `ERROR`로 한 번 기록하고 같은 예외를 전파한다. 새 로그에 사유, 사용자 데이터, 예외 메시지와 스택을 포함하지 않는다. 입력 검증 및 저장 실패는 발행 실패로 기록하지 않는다.
- 기존 트랜잭션과 예외 계약을 유지했다. 발행 중 예외로 트랜잭션을 취소하면 이미 등록한 커밋 후 콜백은 실행되지 않는다. 같은 원본으로 재요청할 수 있다.
- 커밋 후 별도 트랜잭션에서 사용자 수정이 실패하면 이력이 남는다. 중복 발행은 거부된다. 자동 재시도와 운영 알림 설정은 변경하지 않았다.

## 검증

- 수정 전 로그 검증에서 오류 로그를 1건 기대했지만 실제 0건이었다. 커밋 전 발행 예외 후 재시도와 커밋 후 복원 실패를 재현한 두 테스트는 기존 동작에서 통과했다.
- 수정 후 `now-share` 115건, 공통 9건, HR 5건, 관리자 42건으로 총 171건 통과. 실패, 오류, 건너뜀은 없다. 관리자 테스트는 Spring과 H2에서 실제 이력 트랜잭션을 사용하고, HR 저장소 대역과 동기 실행기로 콜백을 검증한다.
- Spotless 및 `git diff --check` 통과. 기존 관리자 리소스 중복 문제로 `processResources`와 웹 UI `minifyJS`는 제외했다.
- 문서 계약 테스트 8건 통과. 전체 링크 검사에는 기존 `docs/manual/docs-as-code.md` 194행의 삭제된 `.github/workflows/docs.yml` 참조 오류 1건이 남았다.

```powershell
.\gradlew.bat --offline --console=plain :now-share:now-share-service-default:test :now-share:now-share-cmm:spotlessCheck :now-share:now-share-service-default:spotlessCheck :now-share:now-share-persistence-jpa:test :now-share:now-share-inter-default:test :now-share:now-share-graphql-service-default:test :now-hr:now-hr-service-default:test --tests '*HrUserEventListenerTest' :now-inter:common-impl:test --tests '*DefaultEventHistoryServiceTest' :now-mvc-server:now-admin-mvc-server:test --tests '*RegisteredEventListener*Test' -x :now-cm:now-cm-webui:minifyJS -x :now-mvc-server:now-admin-mvc-server:processResources :now-share:now-share-service:spotlessCheck :now-share:now-share-persistence:spotlessCheck :now-share:now-share-persistence-jpa:spotlessCheck :now-share:now-share-graphql-service:spotlessCheck :now-inter:common:spotlessCheck :now-inter:common-impl:spotlessCheck --continue
```
