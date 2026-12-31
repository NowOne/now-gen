---
name: todaygit
description: now-msa에서 todaygit으로 관련 변경을 한 커밋으로 정리하거나 task 브랜치의 변경을 local/devel에 로컬 통합하도록 요청할 때 사용한다.
---

# 작업 변경 커밋 및 로컬 통합

1. 현재 브랜치와 변경 내역을 확인한다. 커밋을 요청받으면 승인 범위의 관련 변경만 커밋한다. 승인된 커밋의 통합만 요청받으면 해당 커밋을 그대로 대조한다. [단계별 커밋](../../../aiworks/agents/hyper-waterfall/git-worktree.md)은 유지하고 Squash는 승인된 통합 시점에만 수행한다.
2. [로컬 통합 판단](../../../aiworks/agents/hyper-waterfall/git-worktree.md#local-integration)에 따라 요청과 승인 대상, 실제 브랜치를 대조한다. 공식 Issue와 번호 없는 내부 작업에 같은 승인·검증 조건을 적용한다.
