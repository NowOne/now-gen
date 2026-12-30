# [#250](https://github.com/NowOne/now-msa/issues/250) 1단계 · 자식 부서 부분 수정 시 경로 보존

[그룹 서비스](../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupService.java)는 기존 그룹의 부모가 생략되면 부분 수정 요청을 그대로 저장한다. 수정 전 /A/B가 /B로 잘못 계산되는 현상을 재현했고 수정 후 HR 314건이 통과했다. 실제 저장소로 커밋과 롤백을 확인하는 2단계로 이어간다.

## 원인과 변경

기존 공통 processEdit는 입력 null과 원래 부모 A를 비교해 루트 이동으로 계산했다. HR 어댑터는 null 부모를 무시하므로 부모와 경로가 달라질 수 있었다. 기존 행이 있고 입력 부모가 null인 경우에만 공통 경로 계산을 생략했다. 미존재 대상의 오류 처리와 부모를 지정한 수정, 전용 이동은 그대로다. 공통 트리와 쿼리를 변경하지 않았다.

## 검증과 한계

- 통합계획 §3 R의 [editWithoutParentPreservesTree](../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrGroupServiceTest.java)는 OID와 새 이름만 입력하고 null 필드를 보존하는 저장 대역으로 검사한다. 변경 전 한 건만 실패했다. 기대 경로는 /A/B, 실제는 /B였다. 변경 후 같은 검사에서 부모 A, 경로 /A/B, 깊이 1, 순번 7, 새 이름과 EDIT 전후 값이 일치했다. 하위 갱신과 추가 이벤트는 없었다.
- §3 A에서 그룹 서비스 21건, 리스너 12건, 회사별 캐시 4건이 모두 통과했다. §3 B는 컴파일과 Spotless를 통과했고 서비스 272건 등 총 314건이 통과했다. 기준 XML 식별자 대조에서 실패·오류·누락·건너뜀이 없다. 각 명령은 --dry-run으로 범위를 먼저 확인했다.
- Graphify 갱신이 완료됐다. SQL 12건은 파서 미설치로 제외됐고 일부 파일 부분 추출 경고가 있었다. 실제 H2 행 보존과 롤백은 2단계의 별도 검증 대상이다.

## 기준선과 승인

변경 전 B 전체 313건이 통과했다. 서비스 271건, 연동 14건, GraphQL 서비스 12건, 컨트롤러 15건, HR 공통 1건이다. 기존 실패와 건너뜀이 없다. 선별 검사 결과를 B에 중복 합산하지 않았다.

2026-12-15 · V1.0.0 · local/task250 · Standard MEDIUM. [통합계획 v1](../../plans/2026_12/task_m100_250.md) §2~4의 1~2단계 Batch 승인에 따라 진행했다. Hyper-Waterfall과 Skill Router로 단계와 위험도를 확인했다. tdd로 공개 동작을 검사하고 java-coding-standards의 주석과 형식 기준을 적용했다. git diff --check와 허용 파일을 대조했다. 별도 단계 승인 없이 2단계로 진행한다.
