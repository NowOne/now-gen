# #163 구현계획 v1 — 빈 치환 맵의 처리 일관화

2026-12-04 · `m100` · `local/task163` · [수행계획 v1](task_m100_163.md). 수행계획 및 Stage 1~3 Batch 범위는 승인됐다. 구현계획·소스 변경·단계 커밋은 별도 승인 대기다.

## Stage 1 — 기준선과 소비자 확인

`ProjectGenerateService` 및 `AbstractSourceGenerator`에서 `StringVarUtil.replace`로 넘기는 맵과 호출 전제를 읽기 전용으로 추적한다. 원문 반환이 명시 계약이거나 빈 맵에 대한 변이 의존이 확인되면 중단한다. Gradle `--dry-run`으로 생성·외부 연동 작업이 없음을 확인한 뒤 오프라인 모듈 기준선과 XML 테스트 건수를 기록한다.

## Stage 2 — 공개 치환 계약을 회귀 테스트하고 최소 수정

- `StringVarUtilTest`에서 기본 `${…}`와 사용자 지정 구분자에서 같은 사례를 검증한다. null 맵, 빈 맵, 무관 키가 있는 맵에 대해 기본값 적용, 기본값 없는 미정의 토큰의 엄격 예외 및 비엄격 유지, 원문 템플릿과 null 템플릿, 등록 값 치환을 확인한다. 이스케이프 사례는 기존 Commons Text 규칙을 유지하는지 대조한다.
- 기존 코드에서 빈 맵이 조기 반환하는 동작을 예상 단언 실패로 확인한다. 두 핵심 오버로드에서 맵 부족을 이유로 원문을 반환하지 않고 null 맵만 `Map.of()`로 정규화한다. null 템플릿 조기 반환 및 기존 구분자·엄격 모드 구성은 유지한다. 시스템·환경 변수 등의 별도 조회 소스를 추가하지 않는다.
- `StringVarUtil.java`와 `StringVarUtilTest.java`만 변경한다. 선택 테스트와 Spotless가 통과하면 단계 커밋한다. 파일 줄바꿈을 유지하고, 필요 시 포맷은 해당 두 파일만 대상으로 한다.

## Stage 3 — 모듈 전체 검증 및 보고

모듈 전체 테스트·포맷·패키징을 확인하고 HTML 없이 Graphify를 갱신한다. 테스트 결과·동작 변화·외부 소비자 및 생성 산출물 검증 한계를 보고한다. Graphify 출력은 커밋하지 않는다.

## 검증 명령과 중단 기준

```powershell
.\gradlew.bat --offline --console=plain :now-cm:now-cm-data:build --dry-run
.\gradlew.bat --offline --console=plain :now-cm:now-cm-data:build
.\gradlew.bat --offline --console=plain :now-cm:now-cm-data:test --tests com.nowone.cm.data.template.StringVarUtilTest
.\gradlew.bat --offline --console=plain :now-cm:now-cm-data:spotlessCheck
.\gradlew.bat --offline --console=plain :now-cm:now-cm-data:build --rerun-tasks
$env:GRAPHIFY_VIZ_NODE_LIMIT='0'; graphify update .
git diff --check
```

단계 완료 검증은 종료 0, 대상 테스트 실실행, XML 실패·오류·건너뜀 0 및 파일 범위 일치를 요구한다. 미완료 단계는 커밋하지 않는다. 생성기·GenTest·외부 서비스는 실행하지 않는다. 통합·push·Issue 종료는 별도 승인이다.
