# 구현계획서 v2 — GitHub #204: Stage 1 재개

## 1. 변경 사유 및 재개 범위

- [공식 이슈 #204](https://github.com/NowOne/now-msa/issues/204) · `m2` (V1.0.0) · `HIGH` · `local/task204` · 기준 `d12e603678d10470818a8e49a21a48ace1f2a1a3`.
- [구현계획서 v1](task_m2_204_impl.md)의 Stage 1 응답 매핑만 이 문서로 대체한다. Stage 1 요청 래핑과 누락 입력 처리, Stage 2~4, [수행계획서 v1](task_m2_204.md)의 Stage 범위·예산·금지 동작은 그대로 둔다.
- 기존 구현의 요청 봉투·저장소 위임·응답 직렬화를 거친 뒤 Jackson 3.1.5가 `GeneralDTO`를 생성하지 못해 정상 왕복이 실패했다. 누락 입력 테스트 2건은 통과했다. 근거는 [중단 보고서](../../report/2026_12/task_m2_204_report.md)와 `stage1-green.log`, 해당 JUnit XML이다.
- 계획 변경 검토를 승인받았다. **이 구현계획서 v2 및 소스 변경은 아직 미승인**이며, 현재 보류를 유지한다.

## 2. 바꿀 구현과 유지할 계약

1. `callByType` 성공 응답의 기존 `CmmDTO.Response` 봉투 및 내부 `dataMap` 구조를 그대로 받는 비공개 전송 타입을 `AbstractRestClient` 내부에 둔다. 제네릭 응답 타입 참조를 해당 전송 타입으로 지정하고 공통 `executeRequest`를 사용한다.
2. 클라이언트 내부에서 바인딩된 `dataMap`을 기존 `GeneralDTO` 생성자에 넘긴다. 외부의 `callByType(DataParam): GeneralDTO`, 서버 응답, HTTP 상태·오류 봉투, 전역 Jackson 설정 및 공통 `GeneralDTO`는 변경하지 않는다. 성공 `data=null`은 기존 공통 호출과 같이 `null`을 유지하고 오류를 빈 결과로 바꾸지 않는다.
3. 기존 `protected generalDTOResponsePTR` 선언은 삭제하거나 타입을 바꾸지 않는다. 저장소 내부에서 직접 참조하는 사용처는 해당 호출 경로뿐이다. 변경 후 기본 `callByType`의 전송 타입은 국소 타입을 사용하므로, 이 필드를 재지정하는 외부 확장 사용처가 확인되면 호환성을 추정하지 않고 중단한다.
4. 테스트를 약화시키지 않는다. 현재 미커밋 변경을 대조한 뒤, 기존 정상 왕복·누락 테스트를 유지한다. 필요하면 같은 계약 클래스에 실제 응답 키·값과 `null` 의미 또는 오류 전달을 고정하는 단언만 보강한다. 생산 코드 변경은 `now-cm/now-cm-restclient-service/src/main/java/com/nowone/cm/restclient/AbstractRestClient.java`에 한정한다. 테스트 변경이 필요하면 현행 `AbstractRestClientContractTest.java`만 허용한다. 공통 모듈·운영 설정·의존성 추가 변경은 금지한다.

## 3. 검증 및 전이

- **재개 전:** Worktree, 기준 커밋, 공식 이슈, 기존 Stage 1 미커밋 범위와 v2 승인을 대조한다. 기존 REST 2건·데이터 12건·서비스 7건 기준선은 기준 커밋과 환경이 같은 경우 재사용한다.
- **Stage 1:** `.\gradlew.bat --offline --console=plain :now-cm:now-cm-restclient-service:test --tests com.nowone.cm.restclient.AbstractRestClientContractTest`로 실패했던 정상 왕복이 통과하고, 실제 저장소가 받은 타입·값과 클라이언트 반환 데이터가 일치하며, 누락 시 저장소를 호출하지 않는지 확인한다. `.\gradlew.bat --offline --console=plain :now-cm:now-cm-restclient-service:spotlessCheck`와 `git diff --check`, 허용 파일 목록을 검사한다.
- 종료 0과 JUnit 신규 실패·오류 0을 확인한 경우에만 Stage 1 완료 보고·로컬 커밋·자동 승인 후 기존 계획의 Stage 2로 전이한다. 또 실패하면 커밋하지 않고 `hold=BLOCKED`를 유지한다. 최종 승인·통합·push·이슈 종료는 별도 승인이다.
- **문서 범위 보완:** 이 v2 파일만 추가 허용을 요청한다. 그 외 허용 파일은 수행계획서 v1 §5와 같고, `GeneralDTO.java`는 추가하지 않는다.

## 4. 승인 요청

구현계획서 v2, Stage 1의 `AbstractRestClient` 국소 응답 매핑 및 해당 계약 테스트 수정·재검증, 문서 범위 추가, 통과 후 Stage 1~4 Batch 재개와 해당 로컬 커밋을 승인 대상으로 한다.
