# 공통 트리 경로·깊이 계산 리팩토링

2026-12-12 · Light · MEDIUM · 로컬 작업 `refactor/tree-position` · 기준 `532715da5`

루트·자식 추가와 부모 변경에서 사용하는 경로 및 깊이 계산을 AbstractTreeService의 private 메서드로 모았다. 호출자는 기존 protected 메서드를 그대로 사용한다. 신규 특성 테스트 6건을 구현 변경 전후에 실행했고, 최종 공통 서비스 14건과 CMS 게시판·분류 40건이 통과했다.

| 동작 | 확인한 결과 |
|---|---|
| 루트 추가 | 발급된 OID로 /node 경로를 구성하고 부모는 null, 깊이와 첫 순서는 0이다. |
| 자식 추가 | 부모의 경로와 깊이를 이어받고 마지막 형제의 다음 순서를 사용한다. |
| 부모 변경 | 일반 수정은 입력 순서를 유지한다. 이동은 새 부모나 루트에 맞춰 경로를 계산하고 저장 뒤 자손의 깊이 차이를 전달한다. 루트 이동은 부모를 빈 문자열로 저장한다. |
| 같은 부모 내 재정렬 | 경로와 깊이를 유지하고 지정한 형제 다음 순서로 옮긴다. 자손 경로 갱신을 호출하지 않는다. |

## 검증

```powershell
.\gradlew.bat --offline :now-cm:now-cm-service:spotlessCheck :now-cm:now-cm-service:test --rerun :now-cms:now-cms-service-default:test --tests '*DefaultCmsBoardServiceTest' --tests '*DefaultCmsTaxonServiceTest' --rerun
```

최종 Gradle 실행에서 포맷 검사와 테스트가 성공했다. 공통 서비스의 저장소 호출은 모의 객체를 사용해 검증했다. 실제 DB의 잠금·동시성 검증은 이번 범위 밖이다.
