---
mode: INTERACTIVE
---

# 공통 ArchUnit 검사 프로젝트 분리 결과

[작업 계획](PLAN.md) · [검사 코드](../../../now-misc/now-quality/src/test/java/quality/DomainArchitectureTest.java) · [Gradle 설정](../../../gradle/quality.gradle) · [실행 안내](../../../docs/manual/gradle.md#도메인별-품질-검사)

`now-cm`의 외부 소스셋을 제거하고 공통 경계 검사를 `:now-misc:now-quality`의 표준 테스트 경로로 옮겼다. 이제 Spotless가 프로젝트 안의 Java 파일을 처리한다. 검사 대상과 JPA 의존성 규칙을 유지했고 관리자 서버의 실행 의존성은 그대로다.

| 조건 | 결과 |
|---|---|
| AC1 | `:now-cm:spotlessJava`의 프로젝트 외부 경로 오류를 재현했다. 이동 후 원래 명령과 두 프로젝트의 spotlessCheck, 전체 spotlessCheck가 통과했다. |
| AC2 | 기본 now-am 1개, 새 모듈 test로 now-hr 1개, now-am과 now-hr 2개, all 11개가 통과했다. |
| AC3 | [결과 수집](../../../scripts/quality/observe.py)과 [판정](../../../scripts/quality/waterfall.py)이 새 프로젝트의 XML을 사용한다. 이전 모듈과 누락된 결과를 거부한다. [변경 경로 선택](../../../scripts/quality/domains.py)은 공통 검사 변경 시 전체를 선택한다. |

## 범위와 검증 근거

2026-12-25 작업 브랜치 `local/task-now-quality`, 기준 `be672bfaa2e672d3106cbc8068ccb67a6acb30ce`, Standard · MEDIUM, all. 기존 도메인 전용 검사를 유지했다. 직접 사용하던 `:now-cm:qualityArchitecture` 경로는 `:now-misc:now-quality:qualityArchitecture`로 변경됐다. 루트에서 사용하던 `qualityArchitecture` 명령은 그대로다.

```powershell
python -B scripts/worktree.py gradle --offline --max-workers=3 --console=plain :now-cm:spotlessJava :now-cm:spotlessCheck :now-misc:now-quality:spotlessCheck :now-misc:now-quality:test -Pdomain=now-hr
python -B scripts/worktree.py gradle --offline --max-workers=3 --console=plain qualityArchitecture
python -B scripts/worktree.py gradle --offline --max-workers=3 --console=plain qualityArchitecture '-Pdomain=now-am,now-hr'
python -B scripts/worktree.py gradle --offline --max-workers=3 --console=plain qualityArchitecture -Pdomain=all
python -B scripts/worktree.py gradle --offline --max-workers=3 --console=plain spotlessCheck --continue
python -B scripts/check_workflow.py --base be672bfaa2e672d3106cbc8068ccb67a6acb30ce
```

- 최초 실패는 `build/red-spotless.log`에 남겼다. 첫 기준선 `17-40-13_all`에서 [관리자 컨트롤러](../../../now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/controller/a2ui/A2uiPageController.java)의 별도 서식 오류를 확인했다. `9542707c0`은 공백을 제외한 원문이 동일하다. 이 커밋에서 기준선 583건을 다시 수집했다.
- 회귀 시험은 변경 전 실패 4건과 오류 1건을 재현했다. 오프라인 캐시에서 문서 검사 의존성을 복원한 뒤 필수 검사인 문서 236개, 품질 도구 127건, 보고서 58건이 통과했다. 원본은 `build/red-quality.log`, `build/workflow-final.log`다.
- 별도로 실행한 `python -B scripts/test_hyper_waterfall.py` 중 2건은 최초 커밋에도 없는 `now-ui/now-js/AGENTS.md`를 참조해 실패했다. 변경 경로별 필수 검사 목록에는 포함되지 않는다. 원본은 `build/workflow-policy.log`다.
- 품질 검사 기록은 `aiworks/quiality/2026-12-25/hyper-waterfall/17-45-02_all`에 있다. `python -B scripts/worktree.py waterfall`로 baseline, stage, final에 `--base 9542707c0888235a28c5a780881ce4eb7655ad0c --domain all --risk MEDIUM --offline`을 적용했다. MEDIUM의 최종 검사는 단계 결과와 커밋 트리를 대조한다.
- 소스 생성과 배포는 실행하지 않았다. 프로덕션 변경은 공백과 import 순서뿐이며 구조 변경이 없어 통합 전 Graphify 갱신은 생략했다. 복구할 때는 검사 프로젝트 이동과 결과 수집 변경을 함께 되돌린다.

## 검증 1회차 · FINAL

- 검증 HEAD cd19ecb68a3167e34d579a4883f6d6192c08d612 · 트리 52b51ced504579f4660ef300d0c82e90a5b69e76
- 판정 FAIL

구현에 참여하지 않은 `/root/verify`가 최초 분기점부터 확인했다. Python 15건을 직접 실행하고 경계 검사 11건과 이전 모듈 거부를 확인했다. 전체 검사에서 [파일 이벤트 리스너](../../../now-flm/now-flm-service-default/src/main/java/com/nowone/flm/service/event/FlmFileItemEventListener.java)의 기존 서식 오류를 발견했다. `build/spotless-root-all.log`에서 실패한 파일의 import 순서와 공백을 정리했다. 정렬한 import 목록과 공백을 뺀 본문이 동일하며 `build/spotless-complete.log`의 루트 Spotless 검사는 통과했다.

## 검증 2회차 · FINAL

- 검증 HEAD 7e80993f2ac8e9197d6eff2536798d056f413a10 · 트리 d2b59b2a2933aed2083ec58ca4e4eb845326d7c0
- 판정 PASS

2026-12-25 17:55:37~17:55:54 KST에 구현에 참여하지 않은 `/root/verify`가 최초 분기점부터 18개 파일을 대조했다. 검증 전후 HEAD, 트리, 인덱스와 작업 파일이 일치했다. `git diff --check`를 통과했고 두 업무 파일에서 import 목록과 공백 제외 본문 일치를 확인했다.

검증자는 Python 15건을 다시 직접 실행하고 이전 모듈로 바꾼 결과가 BLOCKED로 거부됨을 확인했다. 단일·복수·전체 XML 및 단계 기록을 대조했다. `17-55-06_stage`의 기본 583건, 공통 경계 11건, AM 전용 3건이 통과했다. `17-55-21_final`에서 같은 트리의 누적 판정을 확인했다. 1회차 서식 결함은 해소됐다.

## 최종 승인과 로컬 통합

2026-12-25 작업지시자가 결과보고서 커밋 `2f89ae99fef8696467900195ace3ea4f372013de`을 최종 승인하고 `local/devel` 통합을 요청했다. 독립 검증 이후 이 보고서만 추가됐음을 대조하고 `local/devel`을 `be672bfaa`에서 `2f89ae99f`로 충돌 없이 fast-forward했다.

통합된 저장소에서 원래 실패한 `:now-cm:spotlessJava` 및 전체 Spotless 검사가 통과했다. 새 프로젝트의 JUnit XML에 기록된 11개 도메인이 등록 목록과 일치하며 실패·오류·건너뜀이 모두 0건이다.

```powershell
python -B scripts/worktree.py gradle --offline --max-workers=3 --console=plain :now-cm:spotlessJava spotlessCheck --continue
python -B scripts/worktree.py gradle --offline --max-workers=3 --console=plain qualityArchitecture -Pdomain=all
```

로컬 Graphify 코드 그래프를 갱신했다. Graphify는 `gradle/quality.gradle`과 `now-misc/now-quality/build.gradle` 구문 분석에 경고를 냈고 `settings.gradle`에서도 심볼을 추출하지 못했다. 실제 Gradle 검사에서는 새 모듈과 태스크 실행을 확인했다. 원격 전송과 작업 브랜치·Worktree 정리는 수행하지 않았다.
