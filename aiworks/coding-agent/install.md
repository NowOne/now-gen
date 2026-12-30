# 이전 에이전트 환경 설치 기록

> 현재 설치 방법은 [AI 개발 환경 설치와 확인](../../docs/now-gen/tools.md)에서 관리한다. 아래 내용은 과거 환경 교체 기록이다. 새 환경을 준비할 때 기존 OpenCode를 제거할 필요는 없다.

> 이 문서는 **특정 에이전트 런타임의 설치 절차**만 다룬다. 저장소 작업 규칙(`AGENTS.md`)과 Hyper-Waterfall·Batch 모드는 **어떤 에이전트를 쓰든 동일하게 적용**되므로, 런타임을 바꿔도 규칙을 수정할 필요가 없다. 런타임별 명령 정의(예: `/todaytodo`)는 각 에이전트의 명령 정의 위치에 두고, 모드 판정은 수행계획서 front matter 와 Workflow State 파일로 한다.

## opencode

- 기존 opencode 제거: opencode uninstall
- opencode v2 macos: brew install anomalyco/tap/opencode-v2

## 추가 설치 
### graphify opencode에 설치
  - graphify 설치 
  - graphify install --platform opencode

- matt pocock skill 

### oh my opencode slim 설치 
- 설치: Install and configure oh-my-opencode-slim: https://raw.githubusercontent.com/alvinunreal/oh-my-opencode-slim/refs/heads/master/README.md
