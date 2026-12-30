# #203 최종 결과보고서 — 트리 편집 무결성 및 HR 비활성화 검증

**결과: 승인된 Batch Stage 1~3 검증 완료, 최종 승인 대기.** 선택 테스트 38개(격리 H2 통합 3개 포함), 대상 세 모듈 Spotless 및 Graphify 검증을 통과했다. Stage 2에서 두 차례 중단했으나 각각 사용자 승인 범위 안에서 해결하고 재검증했다.

## 작업 식별 및 진행 상태

- [GitHub NowOne/now-msa #203](https://github.com/NowOne/now-msa/issues/203) · `m2` (V1.0.0) · `local/task203`.
- 승인: 수행계획 v1의 Stage 1~3 Batch 승인, 구현계획 v1·소스 및 테스트 설정 변경·단계 로컬 커밋 승인.
- 자동 완료 승인: Stage 1·2·3. 직접 완료 승인: 없음. Stage 2의 두 직접 승인은 **중단 해제와 한정된 수정·재검증**에만 해당한다.

| Stage | 커밋 | 검증 결과 |
| --- | --- | --- |
| [1 — 공통·HR](../../working/2026_12/task_m2_203_stage1.md) | `4f882571f` | 대상·하위 대표 부서가 있으면 비활성화 전 업무 예외가 발생하며 쓰기·이벤트 없음. 기존 활성화와 무변경 동작 유지. 공통 7개, HR 21개 통과(기존 12개 실패 해소). |
| [2 — Share 일반 편집](../../working/2026_12/task_m2_203_stage2.md) | `b283ee1aa` | 부모·경로·깊이·순서를 보존. 부모가 다른 명령은 별도 이동을 사용하도록 쓰기 전에 거절. 기존 이동·`EDIT` 이벤트 경계 유지. 단위 7개 및 Spotless 통과. |
| [3 — 격리 H2](../../working/2026_12/task_m2_203_stage3.md) | `a4f7c3e97` | 일반 편집 재조회, 이동 후 두 단계 자손과 형제 정렬, 이벤트 실패 후 대상·자손·형제의 롤백을 실제 JPA 트랜잭션에서 확인. Share 단위 및 통합 10개와 최종 공통·HR 증거 포함 38개 통과. |

최종 Gradle 명령과 XML 근거는 Stage 3 보고서에 기록했다. 공통·HR은 입력이 바뀌지 않아 유효한 실행 증거를 재사용했다. Share 10개는 최종 상태에서 실행했다. Graphify는 종료 0이며 HTML을 만들지 않았다. 생성 산출물은 커밋하지 않았다.

## Stage 2 중단 이력

```powershell
.\gradlew.bat --offline --console=plain :now-share:now-share-service-default:test --tests com.nowone.share.service.impl.DefaultShareGroupServiceTest :now-share:now-share-service-default:spotlessCheck
```

- `--dry-run`은 종료 0. 최초 실제 실행은 종료 1이며 Share 선택 테스트 7개 중 1개 통과, 6개 실패, 건너뜀 0이다. 최초 실행에서 Spotless 검사는 테스트 실패로 실행되지 않았다.
- XML: `now-share/now-share-service-default/build/test-results/test/TEST-com.nowone.share.service.impl.DefaultShareGroupServiceTest.xml`.
- 두 실패는 `CmTreeRepository.updateChildrenPath(ID, int)` 검사에 사용한 일반 `any()`의 `null` 결과가 `Integer.intValue()`로 언박싱될 때 발생한 `NullPointerException`이다. 나머지 네 실패는 XML의 스택이 같은 검사 줄을 가리키는 미완료 Mockito 검증·잘못된 매처 상태다. 테스트 검증 코드 문제를 확인했으며, 이 결과만으로 Share 저장 동작의 통과나 실패를 판정하지 않는다.
- 사용자 승인으로 해당 매처만 `anyInt()`로 수정한 뒤 같은 명령을 재실행했다. 테스트 XML에서 7개 모두 통과(실패·오류·건너뜀 0)를 확인했다. 명령 전체는 Spotless 줄바꿈 검사 실패로 종료 1이다. Spotless diff에는 코드 내용 변경 없이 LF·CRLF 차이만 표시됐고, 파일의 줄바꿈을 확인한 결과 CRLF 187개와 LF 단독 3개였다.
- 다시 승인받아 해당 테스트 파일 한 개에만 Spotless를 적용했다. 동일 Gradle 명령은 종료 0이었으며, 이전 성공한 테스트 결과는 코드 내용이 같아 재사용됐다. 두 보류 모두 해결된 뒤에 Stage 2를 커밋했다.

## 한계 및 후속 승인

- H2 테스트에는 H2 전용 하위 경로 갱신 SQL을 사용했다. 운영 DB 방언·잠금 경합, HR 실DB 저장, 전체 권한 배선은 검증하지 않았다. SVC-03~09 중 이번 변경의 회귀 테스트를 제외한 후속 항목은 범위 밖이다.
- 소스 생성, 운영 DDL, 운영·공유 DB 접근, 전체 저장소 테스트, 통합·push, Issue 종료와 워크트리 정리는 수행하지 않았다. 최종 결과와 통합·push·Issue 종료는 각각 별도 승인 대상이다.
