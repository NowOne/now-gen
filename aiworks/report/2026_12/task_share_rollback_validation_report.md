# 롤백 전 원본 이력 검증

2026-12-14 · `fix/share-rollback-validation` · 기준 `local/devel` @ `53c45f6a7`

## 처리 기준

기본 사용자 복원 리스너는 `HrUserRepository.edit`로 기존 행을 수정한다. 따라서 [롤백 지원 대상](../../../docs/reference/event-history.md#롤백-지원-대상)을 `HrUser` 수정 이력으로 한정했다. 등록 취소와 삭제 복구는 별도 연산이 필요하다. 사유 입력은 기존 GraphQL 계약대로 선택 사항이다.

- 이력 OID가 비어 있거나 존재하지 않는 경우, 수정 이력이 아닌 경우, 원본을 가리키는 롤백 이력이 이미 있는 경우, 대상 OID가 비어 있는 경우를 거부한다.
- 이력 저장 트랜잭션이 원본 행을 잠근 뒤 기존 `rollback_oid` 인덱스로 `ROLLBACK` 이력을 확인한다. 앞선 요청이 취소되면 재요청할 수 있다. 스키마 변경은 없다.
- `DefaultRollbackEventInterService.prepare`는 사용자 복원 가능 여부를 확인하고 변경 전 JSON에서 읽은 사용자 OID와 원본의 대상 OID를 대조한다. 검증을 마치면 요청 순번을 부여하고 이력을 저장한 뒤 준비한 이벤트를 발행한다. HR 리스너는 커밋 후 실행한다.
- 기존 `publish` 진입점을 유지했다. 별도 발행 구현을 사용하는 경우 해당 도메인의 사전 검증은 `prepare`를 재정의해야 한다. 신규 저장소 구현은 `lockByOid`와 `existsRollback`을 제공해야 한다.

## 검증

수정 전 `RegisteredEventListenerRollbackTest` 21건 중 18건이 실패했다. 미지원 대상과 손상된 원본, 중복 요청이 통과하거나 원본 부재 시 기대한 업무 오류가 발생하지 않았다. 수정 후 21건과 트랜잭션 취소 후 재시도 1건이 모두 통과했다. 같은 원본에 대한 두 동시 요청은 한 건만 저장·발행됐고, 다른 한 건은 `INVALID_STATUS`로 거부됐다. 서비스 단위 테스트에서 검증 실패 시 저장 시도와 요청 순번 소모가 없음을 확인했다.

```powershell
.\gradlew.bat --offline --console=plain :now-share:now-share-service-default:test :now-share:now-share-cmm:spotlessCheck :now-share:now-share-service-default:spotlessCheck :now-share:now-share-persistence-jpa:test :now-share:now-share-inter-default:test :now-share:now-share-graphql-service-default:test :now-hr:now-hr-service-default:test --tests '*HrUserEventListenerTest' :now-inter:common-impl:test --tests '*DefaultEventHistoryServiceTest' :now-mvc-server:now-admin-mvc-server:test --tests '*RegisteredEventListener*Test' -x :now-cm:now-cm-webui:minifyJS -x :now-mvc-server:now-admin-mvc-server:processResources :now-share:now-share-service:spotlessCheck :now-share:now-share-persistence:spotlessCheck :now-share:now-share-persistence-jpa:spotlessCheck :now-share:now-share-graphql-service:spotlessCheck :now-inter:common:spotlessCheck :now-inter:common-impl:spotlessCheck --continue
```

Gradle XML 기준 155건 통과(공유 106, 공통 이력 9, 사용자 리스너 5, 관리자 리스너 35). 실패·오류·건너뜀 없음. 변경 모듈의 Spotless 검사와 관리자 롤백 테스트의 포맷 일치를 확인했다. Graphify 코드 그래프를 갱신했다. 문서 계약 8건이 통과했고 전체 문서 검사에서 기존 `docs/manual/docs-as-code.md` 194행의 삭제된 `.github/workflows/docs.yml` 참조 오류 1건이 남았다.

## 적용 한계

H2에서 Spring 트랜잭션과 JPA를 사용했다. 사용자 수정은 동기 실행기와 HR 저장소 대역으로 확인했다. 운영 DB의 격리 수준별 잠금 동작과 실제 사용자 데이터 변경은 검증하지 않았다. 기존 A2UI 카탈로그 중복으로 관리자 서버의 리소스 패키징과 JS 압축을 제외했다. 체크섬·최신 버전·현재 상태 일치 여부 및 비동기 복원 실패 처리 정책은 이번 범위에 포함하지 않았다. `local/devel` 통합은 별도 승인 대기 중이다.
