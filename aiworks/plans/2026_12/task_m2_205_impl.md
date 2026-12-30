# 구현계획서 v1 — #205 비밀번호 검증 진단정보 보호 및 회귀 테스트

- [GitHub #205](https://github.com/NowOne/now-msa/issues/205) / `m2`(`V1.0.0`) / `local/task205` / 기준 `d12e60367`
- 위험도 `HIGH` (`SECURITY`, `BUG_FIX`, `TEST`), 현재 `IMPL_PLAN_DRAFTED`
- [수행계획서 v1](task_m2_205.md)에 대한 `승인`을 기록했다. 승인 문장에 Batch 또는 Stage 1~3 일괄 승인이 명시되지 않아 런타임 모드는 **Interactive**다. 수행계획서 원본의 Batch 제안 블록은 승인 대상 문서 보존을 위해 변경하지 않으며, Workflow State의 `workflow.mode` 및 `approvals.batch_approval`에 따라 자동 전이를 허용하지 않는다.

## 1. 계약과 변경 경계

수행계획서 §3과 §5를 적용한다. `ValidParam` 객체와 빌더는 각 타입 이름만 남는 고정 진단 표현을 쓴다. 빌더 팩토리, 생성자 및 검증에 쓰이는 값 접근 방식은 변경하지 않는다. 반복 오류의 인자는 `[필드 메시지 식별자, 임계값]`만 유지하며 해당 오류 키와 오류 분류를 유지한다. 운영에서 사용하는 두 모듈의 다섯 메시지 번들은 `{0}`을 필드 식별자, `{1}`을 임계값으로 사용한다. 다른 키와 소스 생성 템플릿은 그대로 둔다.

숫자·정규식 정책값 자체가 잘못되었을 때에는 민감할 수 있는 입력을 포함하지 않는 `IllegalArgumentException`으로 통일한다. 원래 파서 예외가 정책값을 다시 노출할 수 있어 원문이나 이를 포함한 원인을 그대로 붙이지 않는다. 기존 `null` 가드와 올바른 설정에서 규칙 위반 시 내보내는 `CmException`은 유지한다. 정수 오버플로는 구성 오류로 처리하고, 임계값 허용 범위와 기존 무검사 분기는 수행계획서 §3을 따른다. `ValidTarget.get`에서 메타데이터가 없으면 누락 키와 동일하게 `null`을 반환한다. 공개 필드와 메서드 시그니처는 유지한다.

## 2. 단계와 검증 소유자

| 단계 | 수정 범위와 작업 | 사용자가 승인할 증거 |
|---|---|---|
| 1 | `ValidParam`, `RepeatCountValidator`, 수행계획서 §5의 운영 메시지 번들 5개, `ValidParamDiagnosticsTest`만 수정한다. DTO·빌더 진단 출력 및 반복 오류에서 원문을 빼고 식별자·임계값만 남긴다. | 대상 `build`, 두 메시지 모듈 `processResources`. 합성 값만 쓰는 진단 계약 테스트의 실행 건수·0 실패 및 운영 키 5개의 `{0}`, `{1}` 정합 확인. |
| 2 | `AbstractValidator`, 수행계획서 §5의 개별 규칙(`RepeatCountValidator` 포함), `ValidTarget`, `ValidatorContractTest`, `DtoValidationContractTest`를 수정한다. 정책 숫자 해석은 공통화하고 정규식 구문 오류는 규칙 내부에서 구분한다. | 대상 `build`; 배열 길이, 문자 개수·반복의 정상·경계, 적법한 정규식의 일치·불일치, 구성 오류 분류, DTO 조회와 조합 순서·실패 중단을 단언한다. |
| 3 | `DefaultPasswordInterServiceValidationTest`를 추가하고 대표 `initPassword(..., true)` 경계에서 실제 정책 검증기를 사용한다. 설정·사용자 조회·인코딩/저장은 테스트 대역으로 격리한다. 운영 소비자 소스는 변경하지 않는다. | 대상 `build`, `common-impl:test`와 `spotlessCheck`, 두 메시지 모듈 `processResources`. 정상 경로의 저장 요청과 검증 실패 경로의 저장·인코딩 미호출을 확인하고 정산된 변경 파일·테스트 결과를 기록한다. |

단계 수행자는 담당 파일 및 해당 단계 체크만 실행한다. 오케스트레이터가 전체 파일 범위, 실행 로그 및 XML, 새 실패 건수, 사용자 승인 이력을 확인한 뒤 각 단계 보고서와 다음 승인 요청을 작성한다. 각 단계는 검증을 완료한 후 승인된 로컬 커밋과 보고서로 묶고, 다음 단계는 별도 승인 전 시작하지 않는다.

## 3. 명령, 기준선 및 중단 조건

저장소 루트에서 `.\gradlew.bat --offline --no-daemon --console=plain`과 다음의 한정된 태스크를 사용한다.

- `:now-cm:now-cm-validator:build`
- `:now-cm:now-cm-web:processResources`, `:now-cm:now-cm-webmvc-boot:processResources`
- `:now-inter:common-impl:test`, `:now-inter:common-impl:spotlessCheck`

신규 변경 전 동일 태스크를 `--dry-run`으로 검사하며, 생성 테스트·출판·서버 기동·소스 변경 태스크가 없을 때만 기준선을 산출한다. 실행 결과는 종료 코드 및 XML의 `tests/failures/errors/skipped`로 기록한다. 이전 평가의 검증기 빌드는 `0`, 테스트는 `NO-SOURCE`였다. 검증 결과나 허용 범위에 이견이 있으면 실패 원인부터 확인하며 기준을 낮추거나 범위 밖 파일을 수정하지 않는다.

운영 DB·서버·GenTest·Gradle 설정 변경은 범위 밖이다. Graphify는 소스 변경 후 HTML을 비활성화해 시도하고, 실패하면 명령·이유를 기록한다. 새 로그·테스트 XML·그래프는 커밋하지 않는다. 단계 롤백은 해당 검증 완료 커밋 단위로 계획하고, 실제 되돌리기·통합·push·Issue 종료는 별도 승인 대상으로 유지한다.

## 4. 다음 승인

현재 요청 범위는 **구현계획서 v1과 Stage 1의 소스·리소스·테스트 변경 및 단계 보고서와 로컬 커밋**이다. Stage 2~3과 통합은 이 승인에 포함되지 않는다.
