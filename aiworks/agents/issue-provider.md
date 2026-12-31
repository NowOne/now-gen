# GitHub / GitLab Issue Provider 운영 규칙

## 선택과 식별

- 요청에 이슈 URL이나 프로젝트가 있으면 그 대상을 우선한다. “GitHub #2”처럼 번호만 주어지면 `git remote get-url origin`에서 GitHub 저장소를 확인한다. 포크 등으로 대상이 모호하면 저장소만 확인한다.
- 착수·재개 시 공식 이슈의 URL, 상태, 본문, 관련 댓글과 선행 이슈를 조회한다. 예를 들어 `gh issue view 2 --repo NowOne/now-gen --json url,state,title,body,comments,blockedBy`로 확인한다. 조회할 수 없으면 로컬 초안으로 추정하지 말고 확인하지 못한 범위를 알린다.
- [PRD와 이슈](issue-tracker.md)를 연결할 때 플랫폼·프로젝트·이슈 번호를 함께 사용한다. GitHub는 `owner/repo`, GitLab은 `group[/subgroup]/project`로 식별한다.
- 자동으로 양쪽에 Issue를 복제하거나 상태를 동기화하지 않는다. 사용자가 명시적으로 요청한 범위에서만 수행한다.
- 플랫폼을 전환할 때는 별도 변경 승인을 받고 이전 근거를 남긴다. 기존 승인과 상태는 Issue 번호만으로 이전하지 않는다.

## 조회 및 작업 명령 (CLI가 설치·인증된 경우)
| 작업 | GitHub | GitLab |
|---|---|---|
| Issue 조회 | `gh issue view 125 --repo OWNER/REPO` | `glab issue view 125 --repo GROUP/PROJECT` |
| Issue 생성 | `gh issue create --repo OWNER/REPO` | `glab issue create --repo GROUP/PROJECT` |
| Issue 종료 | `gh issue close 125 --repo OWNER/REPO --comment "$summary"` | 요약을 게시한 뒤 `glab issue close 125 --repo GROUP/PROJECT` |
| PR/MR 생성 | `gh pr create --base main --head devel` | `glab mr create --source-branch devel --target-branch main` |
| PR/MR 병합 | `gh pr merge <number>` | `glab mr merge <iid>` |

명령은 예시이며 저장소/버전/권한에 맞는 실제 CLI 옵션을 `--help`로 확인한다. 읽기 명령과 쓰기 명령을 구분하고, Issue 생성·수정·코멘트·종료, PR/MR 생성·승인·병합, push와 태그는 해당 권한과 작업지시자의 명시적 승인 범위에서 실행한다.

<a id="close-summary"></a>
## 종료 요약 코멘트

종료 요청에는 해당 이슈의 요약 코멘트 한 건이 포함된다. **분량 제한 없이 종료 판단에 필요한 핵심 내용을 빠짐없이 기록한다.** 이슈 본문과 검증 근거를 대조하고, 해당하는 항목만 간결하게 쓴다.

- **결과와 종료 사유** — 해결한 문제와 사용자가 할 수 있게 된 일을 먼저 쓴다. 중복이나 계획 변경으로 종료하면 그 이유와 관련 이슈를 남긴다.
- **주요 변경과 영향** — 달라진 화면·동작·권한·API와 적용에 필요한 설정이나 호환성 주의점을 적는다.
- **검증 결과** — 수락 조건별로 어떤 환경에서 무엇을 확인했고 결과가 어땠는지 쓴다. 실패·미실행·모의 시험은 구분하고 영향도 밝힌다.
- **반영 상태와 근거** — 로컬 통합, 원격 반영, 배포 중 실제로 끝난 단계를 명시한다. 이슈 독자가 열 수 있는 커밋·PR/MR·결과보고서가 있으면 연결한다.
- **남은 사항** — 알려진 제약, 필요한 후속 조치와 관련 이슈를 적는다.

GitHub에서는 요약을 `summary`에 담아 위 명령으로 종료한다. 종료 후 상태와 코멘트를 확인한다. 재시도할 때는 이미 반영된 작업을 반복하지 않는다.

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
git clone https://github.com/{contributor}/now-gen.git
cd now-gen
git checkout -b feature/my-task
# 구현 및 커밋 후
git push origin feature/my-task
gh pr create --repo NowOne/now-gen --base devel --head {contributor}:feature/my-task --title "제목"
```

## 승인 증거
- `source`에 플랫폼과 원본 참조를 함께 기록한다(예: `github:OWNER/REPO#125`, `gitlab:GROUP/PROJECT#125`).
- PR/MR·Issue 링크와 승인 댓글은 선택한 플랫폼의 원본에서 확인한다.
