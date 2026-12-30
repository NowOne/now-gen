---
provider: github
project: NowOne/now-msa
issue: 257
milestone: m4
branch: local/task257
base_commit: 5385e3c87f438f59823c2cf972487458c158ccb2
version: 1
mode: INTERACTIVE
tier: Standard
task_types: [NEW_FEATURE, TEST, DOCUMENTATION]
risk: MEDIUM
---

# [#257](https://github.com/NowOne/now-msa/issues/257) AM과 관리자 서버의 초기 품질 기준선 · 통합계획 v1

같은 후보에서 두 번 실행해 **소스의 선언 수, 매뉴얼의 AM·관리자 검사, 추가 서비스 검사**를 구분해 남긴다. 예를 들어 관리자 XML 한 개가 빠지면 AM 검사가 모두 통과해도 매뉴얼 검증을 통과로 기록할 수 없다. 현재는 착수와 계획 작성까지만 승인됐다.

## 범위와 근거

[마일스톤 4](https://github.com/NowOne/now-msa/milestone/4) · [오늘 할 일](../../todos/2026_12/todo_20261215.md) · [#256 최종 결과](../../report/2026_12/task_m4_256_report.md) · [판정 규칙 v1](../../../docs/manual/quality/quality-metrics.md)

[기존 판정 도구](../../../scripts/quality/metrics.py)는 JSON 내부 식별값을 대조한다. 이번에 실행한 프로세스와 실제 XML의 관계는 수집할 때 확인해야 한다. 두 프로젝트를 함께 실행하고 비교 근거를 검증하므로 Standard · MEDIUM으로 진행한다. 운영 동작과 보안 정책은 유지한다.

- Python 표준 라이브러리로 `scripts/quality/collect_am.py`와 `scripts/quality/test_collect_am.py`를 추가한다. 기존 JSON v1과 판정 코드는 유지한다. 재현 절차는 [기존 안내서](../../../docs/manual/quality/quality-metrics.md)에 보충한다.
- `aiworks/report/2026_12/task_m4_257/`에 회차별 v1 입력과 정제한 근거를, 같은 상위 폴더의 `task_m4_257_report.md`에 결과와 한계를 기록한다. 원시 XML과 로그는 Git에 넣지 않는다. 관리 기록은 계획·할 일·로컬 상태 및 `aiworks/working/2026_12/task_m4_257_verify.md`로 한정한다.
- [#50 권한 산정](https://github.com/NowOne/now-msa/issues/50)·[#51 보안과 캐시](https://github.com/NowOne/now-msa/issues/51)의 업무 코드와 테스트 수정, [#258 Gradle 태스크](https://github.com/NowOne/now-msa/issues/258), 빌드 설정·의존성·CI·외부 DB·GenTest·소스 생성은 제외한다.

## 1단계 · 수집과 판정 검증

**후보와 대상 고정 → 명령별 실행 → 새 XML과 종료 코드 대조 → 검사별 근거 저장 → v1 판정**

| 구분 | 고정할 대상과 집계 단위 |
| --- | --- |
| AM 선언 | [settings.gradle](../../../settings.gradle)의 `:now-am:` 하위 11개 모듈별로 추적 중인 `src/test/java`를 조사한다. 선언이 없는 모듈도 표시한다. JUnit 테스트 메서드 선언을 애너테이션 종류별로 세고 주석·문자열·설정·도우미를 제외한다. 비활성 선언을 표시하고 실행·통과율 분모에서 선언 수를 제외한다. |
| 매뉴얼 A | [AM 인가 검증](../../../docs/manual/gradle.md#am-merge-check)의 두 태스크를 한 명령으로 실행한다. AM은 DefaultAmAccessCheckerTest와 DefaultAmModelInterService 접두어의 CacheInvalidation, Integration, MenuCalculation, PermCalculation, RoleCalculation 각 Test까지 6개다. 관리자는 AmAuthorizationWiringTest 한 개다. 모듈별 수치를 분리한다. |
| 추가 B | [서비스 구현 모듈](../../../now-am/now-am-service-default/src/test/java/com/nowone/am/service/)의 event 패키지 7개와 impl 패키지 6개 Test 클래스를 별도 명령으로 실행한다. 두 패키지의 Fixture는 제외한다. GraphQL 컨트롤러는 AM 선언 조사에만 포함한다. |

실행 전에 추적 파일과 필터를 대조해 전체 클래스명 목록을 확정한다. 발견된 XML에서 기대 목록을 만들지 않는다. 선언 형태나 클래스 구성이 예상과 다르면 차이를 확인한 후 목록을 확정한다.

1. 관리자 결과가 빠졌는데 통과로 보이는 상황을 합성 자료로 만들고 HOLD를 기대하는 테스트가 의도대로 실패하는지 확인한다. 이후 조건별로 실패 확인, 최소 구현, 같은 테스트와 전체 회귀 검사를 반복한다.
2. 전용 Worktree에서 대상 모듈의 기존 XML을 실행 전 목록화하고 별도 비추적 경로에 보존해 새 결과와 격리한다. 실행별 고유 ID, 명령과 종료 코드, 시간대 포함 시작·종료 시각, 대상 경로와 XML 해시를 연결한다. 기존 파일을 덮어쓰거나 시각만 보고 새 근거로 인정하지 않는다.
3. XML 클래스·사례와 suite 집계를 교차 확인한다. 누락·이전 결과·예상 밖 클래스·중복·손상·빈 검사·비활성 사례를 구분한다. 유효하지 않은 근거는 합산에서 제외하고 확인한 실패·오류는 클래스, 사례, 유형별로 보존한다. 로그 원문·예외 본문·식별 정보·비밀값은 제외한다.
4. A와 B는 별도 v1 입력으로 저장해 각각 두 회차를 비교한다. A의 종료 코드는 두 모듈이 공유하는 명령의 값이다. 실패한 클래스와 사례는 XML로만 특정한다. 종료 0과 XML 실패가 충돌하거나 비정상 종료에 XML이 없어도 FAIL을 유지한다. 실패 없이 근거가 불완전하면 HOLD다. 건너뜀을 뺀 실행 수가 0이면 통과율은 null이다. 수집 상세와 v1 요약을 대조해 불완전한 결과의 비교를 차단한다.

## 2단계 · 같은 후보에서 두 번 측정

1단계 자체 검증과 작업 브랜치 커밋 후 측정용 HEAD 전체 SHA와 트리 SHA, 깨끗한 작업 상태, OS·JDK 25 세부 버전, [Wrapper 9.1.0](../../../gradle/wrapper/gradle-wrapper.properties)과 실행 JVM, 필터·클래스 목록과 옵션을 고정한다. 측정 후보와 최종 보고가 포함된 검증 커밋을 구분한다.

- `./gradlew --version`으로 확인한 뒤 아래 두 명령에 각각 `--dry-run`을 추가해 [생성 제외 기준](../../../docs/manual/source-generation-workflow.md#71-검증과-생성의-분리)을 점검한다. 캐시가 부족하거나 생성·외부 접속이 필요하면 보류한다.
- 아래는 수집기가 호출할 명령이다. 같은 순서로 A와 B를 두 번 실행한다. 매 실행 전후 `git rev-parse HEAD HEAD^{tree}`, `git status --short -uall`을 확인한다. 결과는 두 회차가 끝날 때까지 `aiworks/.scratch/`에 보관한다.

```bash
./gradlew --offline --console=plain --continue \
  :now-am:now-am-inter-default:test --rerun \
    --tests 'com.nowone.am.inter.impl.DefaultAmAccessCheckerTest' \
    --tests 'com.nowone.am.inter.impl.DefaultAmModelInterService*Test' \
  :now-mvc-server:now-admin-mvc-server:test --rerun \
    --tests 'com.nowone.web.mvc.spring.config.AmAuthorizationWiringTest' \
  -x :now-cm:now-cm-webui:minifyJS

./gradlew --offline --console=plain --continue \
  :now-am:now-am-service-default:test --rerun \
    --tests 'com.nowone.am.service.event.*Test' \
    --tests 'com.nowone.am.service.impl.*Test' \
  -x :now-cm:now-cm-webui:minifyJS
```

- `python3 -B scripts/quality/metrics.py <1회차.json> <2회차.json>`을 A·B 각각에 적용한다. ID가 다르고 후보·환경·검사 목록이 같으며 두 실행이 완전할 때만 비교한다. 모듈별 실행·통과·실패·오류·건너뜀 수, 실패 사례 집합과 소요 시간의 차이를 기록한다. 변동이 없으면 그대로 적고 원인 미확인은 추측과 구분한다.
- 실측 실패는 그대로 공개한다. 수집 오류와 업무 실패를 분리하고 검증 실패 시 해당 단계에서 보류한다. 승인 없이 도메인 결함을 수정하거나 실패한 검사를 제외하지 않는다.

## 검증과 승인

- 두 단계의 필수 회귀는 `python3 -B -m unittest discover -s scripts/quality -p 'test_*.py' -v`다. #256의 기존 19건과 신규 경계 사례를 모두 확인한다. 합성 사례의 예상 판정과 실측 근거를 구별한다.
- 각 단계에서 변경 리뷰, 문서 링크, `git diff --check`, `git status --short -uall`과 최초 기준 대비 누적 차이를 확인한다. 업무 소스와 구조가 유지되면 Graphify 갱신을 생략한다.
- 통합계획과 구현·측정을 함께 승인받으면 단계별 자체 검증·기록·커밋 후 정상 범위에서 다음 단계로 진행한다. 범위·위험 변경 시 재승인을 받는다. 마지막 커밋 후 구현에 참여하지 않은 하위 에이전트가 최초 기준부터 전체 변경을 verify로 독립 검증한다. 필수 회귀, 위 실행 절차와 재측정 근거, 후보 일치, 개별 실패 보존을 확인한다.
- FINAL PASS 후 결과와 별도 최종 승인을 요청한다. 로컬 병합·푸시·#257 종료·Worktree 정리는 포함하지 않는다.
