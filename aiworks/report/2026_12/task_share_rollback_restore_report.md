# 롤백 이력 커밋 후 사용자 복원 실패 추적

2026-12-14 · Light · MEDIUM · `fix/share-rollback-restore` · 기준 `local/devel` @ `7c5044203`

작업지시자의 요청에 따라 기존 이벤트의 원본 이력 OID로 HR 복원 실패를 찾을 수 있도록 했다. 로컬 병합은 승인 대기 중이다.

## 변경과 운영 확인

- [HrUserEventListener](../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/event/HrUserEventListener.java)가 사용자 수정과 캐시 제거의 런타임 예외를 각각 `USER_EDIT`와 `CACHE_INVALIDATION`으로 기록한 뒤 같은 예외를 전파한다. 본문이 완료된 경우에만 종료 콜백을 등록해 롤백과 결과 미확정을 구분한다.
- 추적 로그에는 원본 이력 OID와 단계, 예외 클래스 또는 종료 상태만 남긴다. 예외 메시지, 스택, 사용자 DTO와 복원 사유를 추가하지 않는다. 기존 비동기 예외 처리기의 출력은 별도로 관리된다.
- [운영 확인 절차](../../../docs/reference/event-history.md#커밋-후-사용자-복원-실패-추적)에 커밋된 롤백 이력과 요청 번호를 찾는 조회를 기록했다. 재시도, 스키마, 발행 계약, 요청 응답과 중복 요청 차단은 유지했다. 리스너 실행 전 실패나 프로세스 중단은 추적하지 못한다.

## 검증

수정 전 [HrUserRollbackFailureTest](../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/event/HrUserRollbackFailureTest.java)의 수정 실패, 두 캐시 실패, 원본 OID 누락과 비정상 종료 두 경우에 기대한 로그 1건이 모두 0건이었다. 정상 커밋은 통과했다. 수정 후 제어 문자가 포함된 OID도 추가 검증했다.

| 검증 범위 | 결과 |
| --- | --- |
| HR 리스너 | 신규 8건과 기존 5건 통과. HR 전체에 포함 |
| HR 서비스 전체 | 248건 중 234건 통과, 변경 전과 동일한 14건 실패 |
| now-share 전체 | 159건 통과 |
| 공통 이력과 관리자 이벤트 | 각각 9건, 48건 통과 |
| 문서와 코드 | 문서 188개·링크 2,835개 오류 없음. 변경한 Java 2개 Spotless 및 공백 검사 통과 |

전체 464건 중 450건 통과, 오류와 건너뜀은 없었다. 기준 브랜치와 작업 브랜치의 기존 240건을 테스트 이름과 실패 유형으로 대조했다. `HrGroupEventListenerTest` 4건, `DefaultHrGroupMetaServiceTest` 1건, `DefaultHrUserMetaServiceTest` 9건에서 같은 실패가 발생했다. HR 전체 Spotless도 기존 소속 관련 테스트 5개에서 동일하게 실패했다. 해당 파일은 변경하지 않았다.

관리자 통합 테스트는 H2와 동기 실행기, HR 저장소 대역을 사용한다. `keepsCommittedHistoryWhenUserRestoreFails`에서 커밋 이력 유지와 재요청 거부를 확인하고, 테스트 출력에서 `historyOid=original stage=USER_EDIT`를 확인했다. HR 트랜잭션 종료 상태는 Spring 동기화 콜백으로 모의했다. 운영 DB와 실제 비동기 장애는 검증하지 않았다.

```powershell
.\gradlew.bat --offline --console=plain :now-hr:now-hr-service-default:test --tests '*HrUserRollbackFailureTest' --tests '*HrUserEventListenerTest' --rerun
.\gradlew.bat --offline --console=plain :now-share:now-share-inter-default:test --rerun :now-share:now-share-persistence-jpa:test --rerun :now-share:now-share-service-default:test --rerun :now-share:now-share-graphql-service-default:test --rerun :now-share:now-share-graphql-service-default-controller:test --rerun :now-hr:now-hr-service-default:test --rerun :now-hr:now-hr-service-default:spotlessCheck :now-inter:common-impl:test --tests '*DefaultEventHistoryServiceTest' --rerun :now-mvc-server:now-admin-mvc-server:test --tests '*RegisteredEventListener*Test' --rerun -x :now-cm:now-cm-webui:minifyJS -x :now-mvc-server:now-admin-mvc-server:processResources --continue
# 기준 브랜치에서 비교한 명령
.\gradlew.bat --offline --console=plain :now-hr:now-hr-service-default:test --rerun :now-hr:now-hr-service-default:spotlessCheck --continue
$env:PYTHONPATH='D:/nowworks/now-msa/build/docs-tools'
python -B scripts/check-docs.py
git diff --cached --check
```

변경 파일의 포맷은 작업 트리의 임시 Gradle 초기화 스크립트로 검사 대상을 두 파일로 지정하고 입력 파일명을 대조했다. Graphify 코드 그래프 갱신을 완료했다.
