# #162 구현계획 v1 — EntityInfo 목록 스냅샷

`m100` · `local/task162` · [수행계획 v1](task_m100_162.md). 수행계획 v1 및 Stage 1~3 Batch 범위는 승인됐다. 구현계획·소스 변경·단계 커밋은 별도 승인 대기다.

## Stage 1 — 호환성 및 기준선

- `EntityInfo` 생성 지점과 `getFieldList()` 소비자를 조사해 반환 목록에서 `add/remove/set/sort`를 하거나 별칭을 넘겨 변경하는 사용을 확인한다. 생성기 경로는 읽기 전용이다. 실제 변이 의존이 발견되면 정책을 임의로 바꾸지 않고 중단한다.
- Gradle dry-run으로 생성·외부 연동 작업이 없는지 확인하고 오프라인 모듈 빌드를 실행한다. 종료 코드와 기존 테스트 건수를 기록한다.

## Stage 2 — 일관성 회귀와 최소 수정

- `EntityInfoTest`에서 생성자와 `getFieldList`·`getFieldInfo`·`isCompositeKey`를 검증한다. 가변 입력에서 두 번째 키를 추가하거나 기존 원소를 제거해도 원래 필드 순서·이름/컬럼 인덱스·복합키 판정이 유지되어야 한다. 두 키를 가진 초기 목록과 빈 목록, null 입력, 반환 목록의 구조 변경 거부도 확인한다.
- `EntityInfo`는 null을 그대로 유지하고, 비-null이면 `List.copyOf`로 생성 시점의 읽기 전용 목록을 만든다. 인덱스와 복합키 판정은 저장한 목록만 순회한다. 반환 계약을 Javadoc에 명시한다. 목록에 null 원소가 있으면 기존 순회에서도 실패했으므로 허용하지 않는다. `FieldInfo` 객체 자체는 복제하지 않으며 기존 인덱스·공개 시그니처 정책은 유지한다.
- 기존 코드에서 입력 목록 변경이 결과에 반영되는 단언 실패를 먼저 확인하고, 최소 수정 뒤 선택 테스트와 포맷을 통과시킨다. 미해결 생산 코드나 의존성 변경이 필요하면 중단한다.

## Stage 3 — 최종 검증

모듈 전체 빌드에서 기존 및 신규 테스트·포맷·패키징을 확인하고, Graphify를 HTML 없이 갱신한다. 저장소 밖 소비자의 반환 목록 변이 의존과 실제 생성 산출물은 미검증으로 보고한다. 산출물은 수행계획 §5 파일만 커밋하고 Graphify 출력은 제외한다.

## 명령과 중단 기준

```powershell
.\gradlew.bat --offline --console=plain :now-cm:now-cm-data:build --dry-run
.\gradlew.bat --offline --console=plain :now-cm:now-cm-data:build
.\gradlew.bat --offline --console=plain :now-cm:now-cm-data:test --tests com.nowone.cm.data.info.EntityInfoTest
.\gradlew.bat --offline --console=plain :now-cm:now-cm-data:spotlessCheck
.\gradlew.bat --offline --console=plain :now-cm:now-cm-data:build --rerun-tasks
$env:GRAPHIFY_VIZ_NODE_LIMIT='0'; graphify update .
git diff --check
```

단계 완료 검증은 종료 0, XML의 대상 테스트 실실행 및 실패·오류·건너뜀 0, 허용 파일 목록 일치를 요구한다. 확인된 기준선을 사용하며 완료 검증이 실패하면 미완료 단계는 커밋하지 않는다. 생성기·GenTest·외부 서비스는 실행하지 않는다.
