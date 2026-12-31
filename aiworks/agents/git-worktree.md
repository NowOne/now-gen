# 브랜치와 Git Worktree 운영 규칙

## 브랜치

| 브랜치 | 용도 |
| --- | --- |
| `main` | 릴리즈 및 태그(예: `v0.5.0`) |
| `devel` | 개발 통합·원격 push 대상 |
| `local/devel` | 로컬 개발 통합 |
| `local/task{N}` | 선택된 GitHub/GitLab Issue 번호 기반 개별 작업 |
| `local/task-{주제}` | 번호 없는 내부 작업 |

```text
local/task{N} ── 작업별 커밋 ──┐
local/task{N+1} ─ 작업별 커밋 ─┤
                              └→ local/devel → devel → origin/devel
                                                   └→ main PR → review → merge → tag
```

- `local/task*` 및 `local/devel`은 원격 push하지 않는다. `devel`만 원격 push한다.
- 작업별 커밋 이력을 유지한다. **Squash는 승인된 통합 시점에만 수행**하며 변경 이력을 잃지 않도록 한다.
- 통합 전 `git status`로 미커밋 변경을 확인한다.

<a id="first-setup"></a>

## 새 컴퓨터에서 처음 시작할 때

`main`은 릴리즈용이다. 새로 복제할 때는 `devel`을 선택하고, 로컬 통합 브랜치는 원격 추적 없이 만든다.

```bash
git clone --branch devel https://github.com/NowOne/now-gen.git
cd now-gen
git switch --no-track -c local/devel origin/devel
git status -sb
```

이미 복제했다면 `git status -sb`, `git worktree list`, `git fetch origin devel`로 기존 작업과 원격 기준을 확인한다. `local/devel`이 없을 때만 `git branch --no-track local/devel origin/devel`로 만든다. 기존 브랜치와 미커밋 변경은 유지한다. 개별 작업을 시작하기 전에 `local/devel`의 `AGENTS.md`와 `docs/requirements/`에 있는 해당 PRD를 확인한다.

<a id="local-integration" name="local-integration"></a>

## 로컬 통합 판단

| 요청 또는 대상 | 확인할 근거와 행동 |
| --- | --- |
| 커밋만 | 대상 브랜치에서 요청받은 변경만 커밋하고 종료한다. |
| 공식 Issue | `local/task{N}`의 번호와 플랫폼·프로젝트를 공식 원본 및 기록과 대조한다. |
| 내부 작업 | `local/task-{주제}`의 주제와 변경 내역을 원래 요청과 대조한다. |
| 불일치 | 작업 대상이나 검증한 커밋이 다르면 통합을 보류하고 변경 내역을 확인한다. |

통합을 요청받으면 실제 Worktree·브랜치·HEAD와 검증한 커밋을 대조한다. 원본 저장소에서 확인한 전체 SHA를 `local/devel`에 통합하고 통합 검증을 실행한다. 원격 반영·Issue 종료·정리는 각각 요청받은 범위에서 수행한다.

## Git Worktree 운영 원칙
- Git Worktree는 개별 작업의 작업 공간을 격리하기 위한 목적으로만 사용한다.
- `main`, `devel`, `local/devel` 브랜치는 기존 원본 저장소에서 관리한다.
- 개별 작업 브랜치만 Git Worktree를 사용한다. 공식 Issue는 `local/task{issue}`, 번호 없는 내부 작업은 `local/task-{주제}`와 `../wt/task-{주제}/now-gen`로 구분한다.
- 작업 브랜치는 `local/devel`을 기준으로 생성한다.
- 개별 작업을 시작하기 위해 원본 저장소의 브랜치를 전환하지 않는다.
- 통합 후 Graphify 갱신이 필요하면 한 번 수행한다. 승인·통합·종료 기록은 가능한 한 한 커밋에 합치고 Git과 Issue에 있는 사실은 링크로 참조한다. 별도 권한과 실제 완료 확인은 유지한다.
- 작업 중 원본 저장소 및 다른 Worktree의 작업 파일을 변경하지 않는다.
- 통합 검증 및 정리 승인 후 해당 Worktree와 작업 브랜치를 삭제한다.
- 작업 실패 또는 승인 대기 상태에서는 Worktree와 작업 브랜치를 유지한다.

## Git Worktree 경로

원본 저장소를 기준으로 `local/task{issue}`는 `../wt/task{issue}/now-gen`에 생성한다. 예를 들어 Issue #125의 작업 경로는 `../wt/task125/now-gen`다.

- 모든 상대 경로는 원본 저장소 루트를 기준으로 한다.
- 모든 Worktree의 프로젝트 루트 디렉터리 이름은 `now-gen`로 유지한다.
- Gradle 멀티모듈 전체를 하나의 Worktree에서 관리한다.
- 개별 Gradle 모듈 단위로 Worktree를 생성하지 않는다.
- `main`, `devel`, `local/devel` 전용 Worktree는 생성하지 않는다.
- 같은 플랫폼의 여러 프로젝트를 다루면 브랜치명과 Worktree 경로에 프로젝트 식별자를 포함한다. 서로 다른 플랫폼에서 같은 Issue 번호를 사용하면 플랫폼도 구분한다. 재개할 때는 `git worktree list`에서 실제 브랜치와 Worktree를 확인한다.
