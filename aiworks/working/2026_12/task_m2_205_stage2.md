# #205 Stage 2 — 검증 규칙 인자와 선택 메타데이터 계약

- [GitHub NowOne/now-msa #205](https://github.com/NowOne/now-msa/issues/205) / `m2` (V1.0.0) / `local/task205`
- [구현계획서 v1](../../plans/2026_12/task_m2_205_impl.md) / HIGH · Interactive / Stage 1 기준 `409d2af99`
- 승인 범위: 작업지시자가 승인한 Stage 2의 소스·테스트·단계 보고서와 로컬 커밋. 비밀번호 소비 경계(Stage 3)와 통합은 미승인.
- 적용: Hyper-Waterfall(단계·승인), Skill Router(위험·검증), java-coding-standards(Java 구현), verification-planning(검증 범위와 성공 조건).

## 변경 결과

- `now-cm/now-cm-validator/src/main/java/com/nowone/cm/validate/abst/AbstractValidator.java` 및 허용 규칙: 숫자 형식/오버플로와 잘못된 임계값을 구성 오류로 구분한다. 적용 가능한 규칙의 기존 비활성화 조건, null 오류, 유효한 설정의 입력 위반 코드, 문자·길이 단위는 변경하지 않는다.
- 같은 경로의 `validate/impl/PatternValidator.java`: 잘못된 정규식 구문을 원문이 없는 구성 오류로 전달한다. 정규식 재사용 캐시, 일치 요구 및 정상 정책의 불일치 오류 코드는 유지한다.
- `now-cm/now-cm-validator/src/main/java/com/nowone/cm/dto/validator/ValidTarget.java`: 선택 맵이 없거나 키가 없으면 조회 결과를 `null`로 통일한다. 생성자와 공개 필드, 값이 있을 때의 타입 지정 조회를 보존한다. `CmCompositeValidator`는 변경하지 않았다.
- 신규 `ValidatorContractTest` 및 `DtoValidationContractTest`는 규칙과 DTO 계약을 검증한다. Stage 1의 진단 노출 방지 회귀 테스트도 같은 모듈 `test`에 포함한다.

## 검증 결과

- 최초 `.\gradlew.bat --offline --no-daemon --console=plain :now-cm:now-cm-validator:build` 종료 1. Java 운영 소스 컴파일은 통과했으나, `ValidatorContractTest.java`의 빌더 체인 두 곳에서 Palantir 포맷 차이가 발견됐다(`stage2.log`). 동일 파일에서 포맷만 보정하고 같은 명령으로 재검증한다.
- 동일 명령 재실행 종료 0. 모듈 빌드와 Spotless가 통과했다(`stage2-final.log`). XML 기준 `ValidatorContractTest` 11건, `DtoValidationContractTest` 4건, `ValidParamDiagnosticsTest` 4건으로 총 **19건**, 실패·오류·건너뜀 0건이다. 임시 로그 디렉터리는 `task205-2348f86d-a298-4426-88c1-23e557e4b31e`다.
- `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .` 종료 0(`stage2-graphify.log`). 부분 추출 경고는 남아 있으며 HTML은 생성하지 않았다. 그래프는 Stage 커밋에 포함하지 않는다.
- 이번 단계의 승인 범위는 검증기와 단계 문서로 한정했다. 비밀번호 서비스 경계·DB·서버에 대한 실행 검증은 이번 단계에 포함되지 않았다.

## 다음 승인

Stage 2 결과 및 Stage 3의 비밀번호 소비 경계 테스트·최종 허용 범위 검증과 단계별 로컬 커밋에 대한 명시적 승인을 요청한다. 통합·push·Issue 종료는 수행하지 않는다.
