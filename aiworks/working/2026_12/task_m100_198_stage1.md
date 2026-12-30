# Stage1 완료보고서 — 배치 상한·병합 계약 (#198)

- Issue / 마일스톤 / 브랜치: github:NowOne/now-msa#198 / `m100` / `local/task198`.
- 승인 근거: 사용자 “수행계획 v1을 batch 모드로 승인” 및 **“구현계획 v1을 batch 모드로 승인”**. Stage1~3 사전 일괄 승인 범위다.
- Skill: Hyper-Waterfall·Skill Router·Verification Planning·Java Coding Standards.
- 작성 담당 회수 후 부모가 실제 생산 코드·테스트·diff·XML·로그를 대조했다.

## 변경 범위

승인된 helper와 기존 helper 테스트2Java만 수정했다.

- 부모5,000 초과는 조회 전 Mono.error로 DATA_VALIDATE_ERROR를 반환한다.
- 각 list는 isAll=false·needPage=true·offset0·limit50,001을 전달한다. 반환 합계50,000 초과는 그룹화 전에 실패하며 부분 맵을 반환하지 않는다.
- 동시 chunk2·prefetch1, 기존500개 청크 유지. 자식 카운터는 Mono.defer 안에서 구독마다 새로 만든다.
- 부모 목록·상태·요청 컨텍스트 캡처 시점 및 worker ScopedValue 재바인딩·공개 API·GraphQLContext 읽기 전용 계약을 유지했다.
- mergeResults의 미사용 private 인자와 소비 마커 주석을 정리했다.

## 검증 근거

```powershell
.\gradlew.bat --offline --console=plain :now-cm:now-cm-graphql-controller:test :now-cm:now-cm-graphql-controller:spotlessJavaCheck --dry-run
.\gradlew.bat --offline --console=plain :now-cm:now-cm-graphql-controller:spotlessJava
.\gradlew.bat --offline --console=plain :now-cm:now-cm-graphql-controller:test
.\gradlew.bat --offline --console=plain :now-cm:now-cm-graphql-controller:spotlessJavaCheck
```

- 모두 종료0, GenTest·minify·소스 생성 없음. 포맷 출력은 허용2Java에만 반영했다.
- 실제 XML **40/40**, 기존35+신규5, 실패·오류·건너뜀0. helper16/16, 나머지24/24.
- 테스트는 부모5,001 조회0·자식50,000 전량·단일청크50,001·합계30,000+20,001 초과·재구독 예산 초기화를 추가하고 기존11건을 유지했다.
- 기존1,200부모 테스트의 fake도 부모 조건/limit을 반영하게 보강하고3청크 및 부모별 결과를 확인했다.
- task198-stage1-test.log 종료0(18 tasks 중3 executed), spotlessJavaCheck.log 종료0(2 executed). XML task198-stage1-xml/, 부모 actual diff/XML/범위 확인은 task198-stage1-parent-check.log.
- git diff --check 종료0. 로그는 `.scratch/workflow/` 아래 보관한다.

## 경계·다음 단계

- 이번은 반환 건수·요청 플래그 검증이다. SQL 물리 읽기량·heap/응답 바이트·전역 GraphQL 요청 한도를 보장하지 않는다.
- HR 회귀·대량 비용 계측·관련 build·Graphify는 후속 단계다. 실제 DB/HTTP/운영 부하·GenTest는 미실행이다.
- 보고·2Java·승인 계획·todo를 로컬 커밋한 뒤 성공 조건을 대조해 `사전 일괄 승인(수행계획 v1 §6·구현계획 v1 Batch 승인)`으로 승인한다.
- 다음은 신규 비용 테스트1Java만 추가한다. 최종·통합·push·Issue 종료·Worktree 삭제는 별도 승인이다.
