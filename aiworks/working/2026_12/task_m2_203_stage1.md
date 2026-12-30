# #203 Stage 1 — HR 부서 비활성화 검증 복원

- 공식 이슈: [NowOne/now-msa #203](https://github.com/NowOne/now-msa/issues/203) · `m2` (V1.0.0) · `local/task203`
- 승인 범위: 수행계획 v1의 Batch Stage 1~3 및 구현계획 v1. 본 보고서는 Stage 1만 다룬다.
- 적용 기준: Java 코딩 표준, 검증 계획과 TDD의 행동 기준 회귀 테스트. 검증 경로는 사용자 승인 범위와 대조했다.

## 변경 및 영향

- `AbstractTreeService`에 변경 전 검증을 받는 보호된 오버로드를 추가하고 기존 3인자 오버로드는 그대로 위임한다. 사전 검증에서 거절하면 하위 상태 갱신·저장·후처리를 실행하지 않는다.
- `DefaultHrGroupService`는 비활성화 전에 기존 대표 부서 검증기를 호출한다. 활성화, 변경 불필요 및 기존 Share 호출의 동작은 유지한다.
- HR 테스트의 기본형 Mockito 매처와 정상 저장 반환 대역을 보정했다. 현재 대표 부서 및 하위 대표 부서의 업무 예외와 쓰기·이벤트 부재를 검증했다. 공통 테스트는 순서, 실패, 이전 호출 규약을 확인한다. 생산 Java 2개, 테스트 Java 3개와 승인된 문서만 포함한다.

## 검증 증거

사전 점검은 아래 명령에 `--dry-run`을 붙여 종료 0. 생성 테스트 및 운영 연동을 수행하는 태스크가 없었다.

```powershell
.\gradlew.bat --offline --console=plain :now-cm:now-cm-service:test --tests com.nowone.cm.service.abst.AbstractTreeServiceTest :now-hr:now-hr-service-default:test --tests com.nowone.hr.service.impl.DefaultHrGroupServiceTest --tests com.nowone.hr.service.impl.DefaultHrGroupLifecyclePolicyTest :now-cm:now-cm-service:spotlessCheck :now-hr:now-hr-service-default:spotlessCheck
```

실제 실행 종료 0 (`BUILD SUCCESSFUL`, 33개 태스크 실행). 모듈별 `build/test-results/test/TEST-*.xml`의 선택 클래스 결과:

| 클래스 | 통과 | 실패/오류/건너뜀 |
| --- | ---: | --- |
| `AbstractTreeServiceTest` | 7 | 0/0/0 |
| `DefaultHrGroupServiceTest` | 13 | 0/0/0 |
| `DefaultHrGroupLifecyclePolicyTest` | 8 | 0/0/0 |

HR 평가 기준선은 19개 중 12개 실패였다. 기존 케이스를 제외하지 않고 HR 21개(추가 2개)가 모두 통과했다. CM·HR Spotless 및 `git diff --check`도 통과했다.

- Graphify: `$env:GRAPHIFY_VIZ_NODE_LIMIT='0'; graphify update .` 종료 0. 그래프 42,184 노드, HTML 없음. 일부 Gradle/SQL 파일의 구문 추출 경고는 있었으며 그래프 산출물은 커밋하지 않는다.
- 미검증: HR 실제 DB 저장과 Share 저장·이동·롤백은 이 단계의 검증 범위가 아니다. 생성 테스트, 운영·공유 DB, 전체 저장소 테스트는 실행하지 않았다.
