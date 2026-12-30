# [#257](https://github.com/NowOne/now-msa/issues/257) 독립 검증

## 검증 1회차 · FINAL

### 1. 대상과 독립성

구현에 참여하지 않은 하위 에이전트 `/root/final257`가 2026-12-15 18:54:23~18:55:44 KST에 두 단계의 전체 변경을 검증했다. macOS 27.2.1 arm64, JDK 25.0.2, Gradle 9.1.0에서 수행했다.

- GitHub NowOne/now-msa · 마일스톤 4 · [통합계획 v1](../../plans/2026_12/task_m4_257.md)과 2단계 추가 승인 · Standard MEDIUM INTERACTIVE
- `local/task257` · `/Users/nowone/.codex/worktrees/task257/now-msa`
- 규칙 및 최초 기준 `5385e3c87f438f59823c2cf972487458c158ccb2`
- 검증 HEAD `bd17b3e063a5eb611f6bdd6a67f7f0f984627cd9`
- 후보 트리 `7b8137b2ea2770e9185d8c54ed0a9dadbb4a5e2b`
- 시작·종료 시 HEAD, 인덱스, 작업 파일과 누적 56개 파일의 변경 범위가 일치했다. `git diff --check` 통과. 주관자도 동일 후보를 확인했다.

### 2. 수락 조건과 설계 검토

| ID | 조건 | 근거 및 확인 결과 | 판정 |
| --- | --- | --- | --- |
| REQ-01 | 선언·실행 범위 분리 | [측정 목록](../../report/2026_12/task_m4_257/manifest.json)과 AM 11개 모듈의 119개 선언, A 6+1클래스, B 13클래스 구분 | PASS |
| REQ-02 | 이번 명령과 XML 근거 일치 | [수집기](../../../scripts/quality/collect_am.py)와 [회귀 검사](../../../scripts/quality/test_collect_am.py), 실행별 해시·시각·합계·누락·실패·비활성 대조 | PASS |
| REQ-03 | 같은 조건의 재측정과 차이 확인 | A 57건 전부 통과, B는 기존 사례와 원인까지 동일하며 FAIL 보존. 도메인 소스·테스트 및 빌드 설정 변경 없음 | PASS |

### 3. 검사와 회귀 비교

| 검사 | 종료 코드 | 회차별 결과 |
| --- | --- | --- |
| `python3 -B -m unittest discover -s scripts/quality -p 'test_*.py' -v` | 0 | 36건 통과 |
| [매뉴얼 A](../../../docs/manual/gradle.md#am-merge-check) 두 회차 | 각 0 | AM 54건, 관리자 3건 통과, 실패·누락·건너뜀 0 |
| 서비스 B 두 회차 | 각 1 | 45건 통과, 2건 실패, 1건 건너뜀, 누락 0 |
| `python3 -B scripts/quality/collect_am.py` | 1 | A·B 두 회차 완료, B의 실제 실패 반영 |
| `python3 -B scripts/quality/metrics.py <1회차> <2회차>` | A 0, B 3 | A READY · 0.0%p, B HOLD · INCOMPLETE |

### 4. 결함과 재검증

관리자 서버 검사 차단을 보고한 후 작업지시자가 중복 카탈로그 사본 제거와 재측정을 승인했다. 원본과 Gradle 설정은 유지하고 추가 서비스 실패는 #50·#51에 분리 보존하는 범위다. 삭제 사본·문서 원본·빌드 출력의 SHA-256이 일치한다.

제거 전 `60ed96204`, 제거 후 `2a296382d`, 검증 `bd17b3e06`에서 각각 두 차례 실행한 B의 사례와 실패 원인을 대조했다. AmPermHashEventListenerTest의 UnnecessaryStubbingException, AmResourceEventListenerTest의 WantedButNotInvoked 및 edit_shouldNormalizeTimeFields 비활성이 동일했다. 새 회귀는 없으며 B의 실패 판정은 유지한다.

### 5. 추가 검사와 한계

재실행 전에 이전 XML 78개를 확인하고 독립 실행에서 40개를 추가 확인했다. 총 118개의 XML과 JSON 근거를 대조했다. 검증자의 별도 로컬 자료는 `aiworks/.scratch/am-9bf278de196449cea3617c69e82c7bb2`에 있다. 소스 생성과 업무 수정은 제외했다.

### 6. 회차 판정

**FINAL 1회차 PASS** · 필수 검사 실패와 차단 결함이 없다. 승인된 추가 서비스 비교 범위의 기존 실패는 [측정 결과](../../report/2026_12/task_m4_257/comparisons.json)에 그대로 남는다. 최종 승인과 통합은 작업지시자가 결정한다.
