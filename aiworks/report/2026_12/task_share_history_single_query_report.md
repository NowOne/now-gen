# 이력 저장 시 버전 중복 조회 제거

2026-12-14 · 기준 `local/devel` @ `2faf33f3c` · `refactor/share-history-single-query`

## 변경 범위

일반 이벤트와 롤백 이력은 저장 전에 다음 버전을 조회했다. 저장 시 JPA 어댑터가 대상별 잠금을 잡고 버전을 다시 계산하므로 첫 조회 결과는 사용되지 않았다. 사용자가 요청한 중복 조회 제거를 위해 같은 저장 경로로 연결되는 호출부 8곳을 정리했다.

| 호출부 | 처리 |
| --- | --- |
| 공통 이벤트 서비스 1곳 | 버전을 지정하지 않고 요청 식별자, 순번과 이벤트 내용을 전달한다. |
| AM 1곳, HR 5곳 | 엔티티 해시, 그룹, 그룹 메타, 사용자 메타, 대표 부서 변경, 미래 예약 무효화 이력도 저장 전에 버전을 조회하지 않는다. |
| 롤백 1곳 | `toBuilder()`가 원본 버전을 복사하므로 `targetVersion(null)`로 비운다. 원본 이력은 유지한다. |

[이력 채번 규칙](../../../docs/reference/event-history.md#24-단일-jvm에서-동시-저장할-때)에 따라 JPA가 잠금 안에서 행당 한 번 조회한다. 별도 예상값 조회 API, 체크섬 입력, 요청 순번, DB 스키마와 잠금의 단일 JVM 범위는 유지했다.

## 검증

- 수정 전 `ShareHistoryRollbackIntegrationTest`에서 롤백 3건에 버전 조회 SQL이 6번 실행됐다. 수정 후 H2에서 원본 3건과 롤백 3건이 각각 3번씩 실행됐으며 대상마다 저장된 버전은 1과 2였다. 요청 키와 체크섬도 재조회해 검증했다.
- `DefaultEventHistoryServiceTest`와 `DefaultShareHistoryServiceTest`에서 사전 조회 호출을 검출했다. AM·HR의 6개 경로도 수정 전에는 버전이 지정된 채 넘어왔다. 수정 후 대상 식별자는 보존되고 사전 조회는 발생하지 않는다.
- `ShareHistoryConcurrentVersionTest`에서 동시 저장, 대상 OID가 없는 경우, 트랜잭션 취소, 커밋 실패와 잠금 해제를 검증했다.

```powershell
.\gradlew.bat --offline --console=plain :now-share:now-share-service-default:test :now-share:now-share-cmm:spotlessCheck :now-share:now-share-service-default:spotlessCheck :now-share:now-share-persistence-jpa:test :now-share:now-share-inter-default:test :now-share:now-share-graphql-service-default:test :now-inter:common-impl:test --tests '*DefaultEventHistoryServiceTest' :now-am:now-am-service-default:test --tests '*AmEntityHashEventListenerTest' :now-hr:now-hr-service-default:test --tests '*HrGroupUserEventListenerTest' --tests '*EventListenerTest.recordsHistoryWithoutLookingUpVersion' :now-am:now-am-service-default:spotlessCheck :now-hr:now-hr-service-default:spotlessCheck :now-inter:common-impl:spotlessCheck :now-share:now-share-persistence-jpa:spotlessCheck :now-mvc-server:now-admin-mvc-server:test --tests '*RegisteredEventListener*Test' -x :now-cm:now-cm-webui:minifyJS -x :now-mvc-server:now-admin-mvc-server:processResources --continue
```

위 범위에서 Gradle XML 기준 125건이 통과했다. now-share 97건, 공통 9건, AM 1건, HR 5건, 관리자 서버 리스너 13건이며 실패·오류·건너뜀은 없었다. Spotless 검사와 문서 계약 테스트 8건도 통과했다. Graphify 코드 그래프를 갱신했다.

## 기존 검증 제한

- HR 범위를 `*HrGroup*EventListenerTest`와 `*HrUserMetaEventListenerTest`로 넓힌 실행에서는 25건 중 13건이 실패했다. 운영 코드 수정 전에도 동일한 13개 메서드가 실패했다. 기존 테스트의 회사 OID 없는 캐시 제거, 경로 갱신 기대값, Mockito 인자 처리 등은 이력 채번 범위에서 변경하지 않았다.
- 관리자 서버의 기존 A2UI 카탈로그 리소스 중복 때문에 리소스 패키징과 JS 압축을 제외하고 Spring·H2 리스너 테스트를 수행했다. 운영 DB와 멀티 인스턴스 환경은 검증하지 않았다.
- `scripts/check-docs.py`의 문서 185개 검사에서 기존 `docs/manual/docs-as-code.md` 194행의 삭제된 `.github/workflows/docs.yml` 링크 오류 1건이 남아 있다. 이번에 변경한 문서의 오류는 없었다.

작업 브랜치에서 검증을 완료했다. `local/devel` 통합은 별도 승인 대기 중이다.
