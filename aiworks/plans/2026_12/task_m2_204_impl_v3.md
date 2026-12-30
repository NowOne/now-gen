# 구현계획서 v3 — GitHub #204: `callByType` 양방향 계약 재검증

## 1. 재개 조건

- [수행계획서 v2](task_m2_204_v2.md) 및 이 문서의 명시 승인 뒤에만 진행한다. `local/task204`의 기준 `d12e60367`, 이슈 `m2`, 기존 Stage 1 미커밋 변경, 승인 범위와 검증 도구를 대조한다.
- [구현계획서 v1](task_m2_204_impl.md)과 [v2](task_m2_204_impl_v2.md)의 내용 중 **Stage 1 요청 수신 바인딩**에만 아래 조치를 추가한다. 이전 두 실패는 [중단 보고서](../../report/2026_12/task_m2_204_report.md)에 보존한다.

## 2. Stage 1 변경

1. `DataParam.java`의 기존 `(String type, Map<String,Object> map)` 생성자에 JDK `java.beans.ConstructorProperties`로 기존 JSON 속성인 `type`, `dataMap`을 명시한다. 생성자 시그니처, `GeneralDTO`의 맵 복사, 서버 컨트롤러 계약, 클라이언트가 보내는 JSON을 바꾸지 않는다. 별도 Jackson 의존성이나 전역 매퍼 설정을 추가하지 않는다.
2. `AbstractRestClient`의 v2 응답 국소 변환, v1 요청 봉투와 누락 입력 처리는 유지한다. 요청 바인딩 변경이 실패할 경우 클라이언트가 `map`과 `dataMap`을 함께 보내거나 테스트 전용 매퍼로 보정하지 않는다. 지원되는 바인딩 경로가 확인되지 않으면 Batch를 중단하고 다른 설계를 요청한다.
3. 기존 `AbstractRestClientContractTest`의 검증을 약화시키지 않는다. 동일 요청에 대해 실제 JSON `data.dataMap` 값을 독립적으로 확인하고, 같은 매퍼에서 바인딩한 `DataParam`, 저장소에 넘긴 `DataParam`, 최종 `GeneralDTO`를 각각 확인한다. 합성 문자열·숫자·리스트가 보존되고 누락 응답의 기존 오류와 무위임 조건이 통과해야 한다.

## 3. 승인 후 검증

Worktree에서 아래 명령만 사용해 Stage 1에 영향을 받는 경계를 다시 검증한다. 승인 시 정해진 전체 회귀 기준선은 그대로 유지한다.

```powershell
.\gradlew.bat --offline --console=plain :now-cm:now-cm-restclient-service:test --tests com.nowone.cm.restclient.AbstractRestClientContractTest --tests com.nowone.cm.restclient.AbstractTreeRestRepositoryTest
.\gradlew.bat --offline --console=plain :now-cm:now-cm-data:test --tests com.nowone.cm.data.search.SearchInputTest --tests com.nowone.cm.data.search.SearchParamTest
.\gradlew.bat --offline --console=plain :now-cm:now-cm-restclient-service:spotlessCheck :now-cm:now-cm-data:spotlessCheck
git diff --check
```

종료 0, 기존 회귀 및 신규 실패·오류 0, 허용 파일 일치를 확인해야 Stage 1을 커밋한다. 검증 결과는 JUnit XML·로그에 근거해 기록한다. 통과 후에만 Stage 2로 진입한다. 실제 배포 프로필·인가·외부 HTTP·공유 DB는 검증 범위에 넣지 않는다.

## 4. 승인 요청

수행계획서 v2의 `DataParam.java` 범위 추가, 구현계획서 v3의 수정·검증, Stage 1~4의 Batch 재개 및 해당 로컬 커밋에 대한 승인을 요청한다. 통합·push 및 Issue 종료는 포함하지 않는다.
