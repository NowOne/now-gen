# #205 Stage 1 — 비밀번호 검증 진단정보 보호

- [GitHub NowOne/now-msa #205](https://github.com/NowOne/now-msa/issues/205) / `m2` (V1.0.0) / `local/task205`
- [수행계획서 v1](../../plans/2026_12/task_m2_205.md) · [구현계획서 v1](../../plans/2026_12/task_m2_205_impl.md) / HIGH · Interactive
- 승인 범위: 작업지시자가 승인한 Stage 1의 소스·리소스·테스트, 단계 보고서 및 로컬 커밋. Stage 2~3은 미승인.
- 적용: Hyper-Waterfall(단계·승인), Skill Router(HIGH 작업 분류), java-coding-standards(Java 변경), verification-planning(단계별 증거).

## 변경 결과

- `now-cm/now-cm-validator/src/main/java/com/nowone/cm/validate/dto/ValidParam.java`: DTO와 빌더의 진단 문자열을 각각 타입 이름으로 고정했다. 기존 생성자와 빌더 팩토리·`toBuilder()`·값 접근은 유지했다.
- `now-cm/now-cm-validator/src/main/java/com/nowone/cm/validate/impl/RepeatCountValidator.java`: 동일 문자 반복의 오류 코드와 판정 조건은 유지하고, 예외 인자는 필드 식별자와 임계값만 전달한다. 두 운영 모듈 `now-cm-web`, `now-cm-webmvc-boot`의 다섯 메시지 번들에서 같은 인자 순서를 사용한다.
- `now-cm/now-cm-validator/src/test/java/com/nowone/cm/validate/dto/ValidParamDiagnosticsTest.java`: 합성 값으로 DTO·빌더의 고정 문자열, 오류 코드 유지, 기본 및 지정 필드 식별자·임계값의 정확한 전달을 단언한다.
- 운영 자격증명·로그·DB에는 접근하지 않았다. 외부 소비자가 반복 오류의 기존 인자 개수나 위치에 의존했는지는 확인하지 않았다. 정책 인자 분류, `ValidTarget`, 비밀번호 소비 경계 테스트는 후속 단계 범위다.

## 검증 결과

| 확인 | 결과 |
|---|---|
| 변경 전 작업 그래프 | 종료 0; 계획된 태스크 119개, 생성 테스트·출판·서버 기동 없음 |
| 변경 전 회귀 기준선 | 최초 실행기 시간 제한으로 종료 143, 재실행 종료 0. 검증기 `test NO-SOURCE`, `common-impl` 기존 테스트 9건·실패 0·오류 0·건너뜀 0 |
| `.\gradlew.bat --offline --no-daemon --console=plain :now-cm:now-cm-validator:test --tests 'com.nowone.cm.validate.dto.ValidParamDiagnosticsTest'` | 담당자 집중 검증 종료 0; 4건·실패 0·오류 0·건너뜀 0. 임시 로그 `task205-stage1-validparam-test.log` |
| 메시지 번들 자리표시자 | 운영 번들 5개 모두 해당 키 1개 및 `{0},{1}` 확인 |
| 대상 빌드 최초 실행 | 종료 1. `spotlessJavaCheck`에서 Java 3개 파일의 줄바꿈/포맷 차이를 확인했다(`stage1.log`). 같은 승인 범위에서 포맷만 보정한다. |
| `.\gradlew.bat --offline --no-daemon --console=plain :now-cm:now-cm-validator:spotlessCheck` | 승인된 Java 파일 3개의 줄바꿈만 CRLF로 통일한 뒤 종료 0(`stage1-spotless-repair.log`). 로직 변경이나 범위 밖 자동 포맷은 하지 않았다. |
| Graphify 최초 실행 | `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .` 종료 0. 작업 워크트리에 그래프 JSON·텍스트 보고서를 생성하고 HTML은 만들지 않았다. SQL 파서 미설치 및 일부 파일의 부분 추출 경고가 있었다. 그래프 산출물은 커밋 범위 밖이다. |
| 단계 최종 빌드·리소스 검증 | `.\gradlew.bat --offline --no-daemon --console=plain :now-cm:now-cm-validator:build :now-cm:now-cm-web:processResources :now-cm:now-cm-webmvc-boot:processResources` 종료 0. Spotless 통과, 두 모듈 리소스 처리 성공, XML 4건·실패 0·오류 0·건너뜀 0(`stage1-final.log`). |
| Graphify 재확인 | 동일 명령 종료 0, 줄바꿈 보정 후 코드 그래프 연결 변화 없음, HTML 미생성(`stage1-final-graphify.log`). |

기준선 명령: `.\gradlew.bat --offline --no-daemon --console=plain :now-cm:now-cm-validator:build :now-inter:common-impl:test :now-inter:common-impl:spotlessCheck :now-cm:now-cm-web:processResources :now-cm:now-cm-webmvc-boot:processResources`. 작업 그래프 점검은 동일 명령에 `--dry-run`을 붙였다. 임시 로그 디렉터리 `task205-2348f86d-a298-4426-88c1-23e557e4b31e`, `dry-run.log`, `baseline.log`, `baseline-retry.log`.

## 다음 승인

Stage 1 결과와 Stage 2의 규칙 인자·`ValidTarget` 계약 변경, 관련 테스트 및 단계별 로컬 커밋에 대한 명시적 승인을 요청한다. 통합·push·Issue 종료는 수행하지 않는다.
