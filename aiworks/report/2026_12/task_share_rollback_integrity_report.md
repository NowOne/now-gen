# 롤백 전 체크섬 및 최신 버전 검증

2026-12-14 · `fix/share-rollback-integrity` · 기준 `local/devel` @ `21215fd74`

## 적용 범위

사용자가 요청한 [원본 이력 검증](../../../docs/reference/event-history.md#롤백-지원-대상)을 보강했다. DB 스키마와 GraphQL 계약을 유지했다.

- 저장 시 사용하는 `ShareHistoryChecksum.calculate`로 원본을 검증한다. 체크섬이 없거나 다르면 `HASH_CODE_NOT_EQUAL`로 거부한다. 버전은 기존 체크섬의 입력에 포함되지 않아 별도로 검사한다.
- 대상 유형과 OID가 같은 모든 이력에서 원본이 유일한 최고 버전이어야 한다. 버전이 없거나 1 미만이거나 이미 롤백된 경우도 `INVALID_STATUS`로 거부한다. 거부 시 요청 순번 부여, 이력 추가, 이벤트 발행을 생략한다.
- 내부 저장소의 `existsRollback`을 `hasRollbackConflict`로 교체했다. 원본 행을 잠근 뒤 일반 저장과 같은 대상별 채번 잠금을 얻고 재롤백과 버전 충돌을 한 번에 조회한다. 기존 `MAX+1` 채번 횟수는 그대로 유지한다.
- 동시 저장 검증은 단일 JVM과 앞선 트랜잭션의 커밋을 읽을 수 있는 격리 수준을 전제로 한다. 다른 서버의 쓰기, 기록되지 않은 업무 데이터 변경, 커밋 후 비동기 복원 시점의 상태는 보장 범위 밖이다.

## 검증 결과

- 구현 전 서비스 테스트 8건과 관리자 H2 테스트 4건에서 실패를 재현했다. 체크섬 누락·불일치, 잘못된 버전, 최고 버전 중복, 선행 저장 트랜잭션이 커밋된 뒤의 최신 여부 등을 검증했다.
- 구현 후 `now-share` 114건, 공통 9건, HR 5건, 관리자 40건이 통과했다. 총 168건으로 실패·오류·건너뜀은 없다. 관리자 테스트는 H2에 이력을 저장하고 HR 저장소의 호출을 검증한다.
- 아래 모듈의 Spotless 검사와 변경한 관리자 테스트 파일의 포맷 대조를 통과했다. 기존 관리자 리소스 중복 문제로 `processResources`와 웹 UI `minifyJS`를 제외했다.
- `scripts/test_docs_contracts.py` 8건 통과. `scripts/check-docs.py`에서 `docs/manual/docs-as-code.md` 194행의 삭제된 `.github/workflows/docs.yml` 링크 오류 1건이 남았다.

```powershell
.\gradlew.bat --offline --console=plain :now-share:now-share-service-default:test :now-share:now-share-cmm:spotlessCheck :now-share:now-share-service-default:spotlessCheck :now-share:now-share-persistence-jpa:test :now-share:now-share-inter-default:test :now-share:now-share-graphql-service-default:test :now-hr:now-hr-service-default:test --tests '*HrUserEventListenerTest' :now-inter:common-impl:test --tests '*DefaultEventHistoryServiceTest' :now-mvc-server:now-admin-mvc-server:test --tests '*RegisteredEventListener*Test' -x :now-cm:now-cm-webui:minifyJS -x :now-mvc-server:now-admin-mvc-server:processResources :now-share:now-share-service:spotlessCheck :now-share:now-share-persistence:spotlessCheck :now-share:now-share-persistence-jpa:spotlessCheck :now-share:now-share-graphql-service:spotlessCheck :now-inter:common:spotlessCheck :now-inter:common-impl:spotlessCheck --continue
```
