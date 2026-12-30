# GitHub / GitLab Issue Provider 운영 규칙

## 선택과 식별

번호 없는 내부 작업은 [내부 식별 기준](workflow-state-manager.md#internal)을 사용한다. 플랫폼과 Issue가 정해진 요청은 아래 절차를 적용한다.

- 착수·재개 시 작업에 지정된 `provider`(`github` 또는 `gitlab`), `project`, 공식 `issue` 번호를 함께 확인한다. 저장소의 `origin` URL은 참고 정보로 사용한다. 플랫폼이 불명확하면 작업지시자에게 확인한다.
- 상태 파일을 사용하는 작업은 Workflow State에 세 식별자를 기록한다. Light는 [Light 위험도별 기록](workflow.md#light-result)에 따라 기록한다.
- 작업 식별의 기준은 선택한 플랫폼·프로젝트의 공식 Issue다. `aiworks/scratch/`의 로컬 Issue·PRD는 초안·분석·진행 기록에 사용한다. 내용이 충돌하면 공식 Issue를 확인하고 수정은 승인 범위에서 수행한다.
- GitHub 프로젝트 식별자는 `owner/repo`, GitLab은 `group[/subgroup]/project`이다.
- 자동으로 양쪽에 Issue를 복제하거나 상태를 동기화하지 않는다. 사용자가 명시적으로 요청할 때만 별도 계획과 승인 후 수행한다.
- 상태 파일명은 [상태 파일 식별 규칙](workflow-state-manager.md)을 따른다. 플랫폼을 전환할 때는 별도 변경 승인을 받고 이전 근거를 남긴다. 기존 승인과 상태는 Issue 번호만으로 이전하지 않는다.

## 조회 및 작업 명령 (CLI가 설치·인증된 경우)
| 작업 | GitHub | GitLab |
|---|---|---|
| Issue 조회 | `gh issue view 125 --repo OWNER/REPO` | `glab issue view 125 --repo GROUP/PROJECT` |
| Issue 생성 | `gh issue create --repo OWNER/REPO` | `glab issue create --repo GROUP/PROJECT` |
| Issue 종료 | `gh issue close 125 --repo OWNER/REPO` | `glab issue close 125 --repo GROUP/PROJECT` |
| PR/MR 생성 | `gh pr create --base main --head devel` | `glab mr create --source-branch devel --target-branch main` |
| PR/MR 병합 | `gh pr merge <number>` | `glab mr merge <iid>` |

명령은 예시이며 저장소/버전/권한에 맞는 실제 CLI 옵션을 `--help`로 확인한다. 읽기 명령과 쓰기 명령을 구분하고, Issue 생성·수정·코멘트·종료, PR/MR 생성·승인·병합, push와 태그는 해당 권한과 작업지시자의 명시적 승인 범위에서 실행한다. 승인 증거는 [상태 머신의 기록 기준](state-machine.md#approval-evidence)으로 확인한다.

## Git 정책
- 로컬 통합 순서와 push 대상은 [브랜치와 Git Worktree 운영 규칙](git-worktree.md)을 따른다.
- GitHub의 Pull Request(PR)와 GitLab의 Merge Request(MR)는 같은 통합 검토 단계다. 내부 릴리즈는 `devel`에서 `main`을 대상으로 제출한다.
- GitLab 그룹/프로젝트 권한, 보호 브랜치, 승인 규칙을 확인한다. GitHub의 보호 브랜치/리뷰 정책도 동일하게 확인한다.
- 외부 기여자는 자신의 Fork에서 기능 브랜치를 push하고 원본의 `devel`을 대상으로 PR/MR을 제출한다. 외부 기여 검토 이력은 `aiworks/pr/`에 기록한다.

## 메인테이너의 릴리즈 예시

로컬 통합과 원격 작업에 대한 승인을 확인한 뒤 아래 GitHub 예시에서 해당 단계의 명령을 사용한다. GitLab에서는 위 표의 MR 생성·병합 명령을 사용한다.

```bash
git checkout devel
git merge local/devel --no-ff -m "Merge local/devel: 제목"
git push origin devel

gh pr create --base main --head devel --title "Release: 제목"
# 리뷰 승인 권한과 정책 확인 후 진행
# gh pr review --approve  # 본인 PR 자기 승인 금지 등 GitHub 정책 준수
gh pr merge --merge --delete-branch=false
```

## 외부 기여자의 Fork 예시

아래 GitHub 예시에서 `{contributor}`를 Fork 소유자로 바꾼다. GitLab에서도 자신의 Fork에 기능 브랜치를 올리고 원본 프로젝트의 `devel`을 대상으로 MR을 제출한다.

```bash
git clone https://github.com/{contributor}/now-msa.git
cd now-msa
git checkout -b feature/my-task
# 구현 및 커밋 후
git push origin feature/my-task
gh pr create --repo NowOne/now-msa --base devel --head {contributor}:feature/my-task --title "제목"
```

## 승인 증거
- `source`에 플랫폼과 원본 참조를 함께 기록한다(예: `github:OWNER/REPO#125`, `gitlab:GROUP/PROJECT#125`).
- PR/MR·Issue 링크와 승인 댓글은 선택한 플랫폼의 원본에서 확인한다.
