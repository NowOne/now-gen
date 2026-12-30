# Stage1 완료보고서 — 기본 검색 계약 (#197)

- Issue / 마일스톤 / 브랜치: github:NowOne/now-msa#197 / `m100` / `local/task197`.
- 승인 근거: 수행계획 D1·D2에 사용자 “승인”, 별도 구현계획에 **“구현계획 v1을 batch 모드로 승인”**. Stage1~3·허용 파일·검증/포맷·로컬 커밋 범위다.
- 상태: Stage1 구현·검증·실제 산출물 검토 완료. 보고·커밋 후 사전 일괄 승인으로 Stage2에 진입한다.
- 적용 Skill: Hyper-Waterfall·Skill Router·Verification Planning·Java Coding Standards.

## 1. 변경·영향

승인4파일만 수정했다.

- AbstractBaseQueryGqlController: null/기본값뿐인 검색을 새 Param으로 바꿔 needPage=true로 설정한다. 기존 기본 page0·size10·isAllfalse 및 SearchParam의 offset/limit 계산을 사용한다.
- 비어 있지 않은 입력과 필수 compOid 경로·count 위임은 유지한다. 입력의 페이징 값을 변경하지 않는다.
- 신규 AbstractBaseQueryGqlControllerTest: 실제 Spring annotation 매핑·인자 바인딩으로 기본 입력/정상 검색/응답·필수 조건을 검증한다.
- SearchParamArgumentBinderTest: 전체 생략/null과 빈 객체의 차이를 추가 검증한다.
- controller build.gradle: 승인된 BOM 관리 testRuntimeOnly spring-web 한 줄만 추가했다.

## 2. 검증·실제 근거

```powershell
.\gradlew.bat --offline --console=plain :now-cm:now-cm-graphql-controller:spotlessJava
.\gradlew.bat --offline --console=plain :now-cm:now-cm-graphql-controller:test
.\gradlew.bat --offline --console=plain :now-cm:now-cm-graphql-controller:spotlessJavaCheck
```

- 명령과 사전 dry-run 모두 종료0, GenTest·소스 생성 task 없음. 포맷 출력은 허용3Java에만 반영했다.
- 최초35/35 이후 부모가 테스트 SDL에만 추가돼 있던 isOr를 발견했다. 실제 common.graphqls에 맞춰 테스트 필드/리터럴을 제거하고 같은 담당이 재검증했다. 운영 코드의 추가 변경은 없다.
- 최종 XML **35/35**: 기존24+신규11, 실패·오류·건너뜀0. 신규 컨트롤러10·바인더3·helper11·Aspect11.
- 최종 test 종료0(18 tasks 중2 executed), spotlessJavaCheck 종료0(2 executed).
- 증거 `.scratch/workflow/task197-stage1-review-test.log`, `task197-stage1-review-spotlessJavaCheck.log`, `task197-stage1-review-xml/`. 이전 로그/XML도 보존했다.
- 부모는 생산 diff·두 테스트·의존성1줄·실제 XML 집계를 대조하고 허용4파일·git diff --check 종료0을 확인했다. `task197-stage1-parent-check.log`의 잘못 입력한 포맷 로그 경로는 후속으로 실제 spotlessJavaCheck 로그를 직접 열어 대조했다.

## 3. 한계·다음 단계

- `isAll=true` 보존은 **이미 바인딩된 Param 변환**에서 검증했다. SDL isAll과 JavaBean all의 기존 바인딩 이름 차이는 해결하지 않았다. GraphQL의 해당 플래그 종단 간 지원을 보장하지 않으며, 기존 바인더/생산 DTO 변경은 범위 밖이다.
- 새 테스트 SDL은 반환값을 최소화한 격리 계약이다. 실제 운영 DB의 행 한도·관리자 전체 조립·HTTP·인가를 검증한 것은 아니다.
- Graphify·전체 build는 최종 Stage3에서 수행한다. GenTest·운영 DB/DDL·외부 요청은 없다.
- 이번 커밋의 성공 조건 확인 후 `사전 일괄 승인(수행계획 v1 §6·구현계획 v1 Batch 승인)`으로 Stage1을 자동 승인한다.
- 다음은 HR 컨트롤러 내부 상태 복합 key 및 실제 요청 테스트3파일뿐이다. helper 공개 API·인가·SDL·운영 설정을 수정하지 않는다. 최종·통합·Issue 종료는 미승인이다.
