# #272 독립 검증 보고서

## 검증 1회차 · FINAL

- 검증자 Codex 독립 세션 `verify272`. 구현에 참여하지 않았다.
- 기준 `0140a8585922e23aaaef28ac3b974f8b32f50ad3`, 승인 계획 [task_m5_272.md](../../plans/2026_12/task_m5_272.md).
- 검증 HEAD daae30941021897f0566bb90409f120da048c6b4 · 트리 4eef5bd0187162461b004d81a528ae0c4b8606eb
- 판정 BLOCKED

Windows Gradle은 `--rerun-tasks :now-misc:now-cm-gen:test :now-misc:now-cm-gen:spotlessCheck`에서 태스크 10개를 실제 실행했다. JUnit 18건 통과, 실패·오류·생략 0건이다. WSL Ubuntu 22.04의 기본 /tmp 및 새 심볼릭 링크 경로에서 독립 실행한 JUnit도 각각 18건 통과했다. WSL 요약 출력 이후 PowerShell 래퍼 줄 끝 처리로 종료 코드 127이 반환됐다. 두 JUnit 실행 결과는 요약에서 각각 확인했다.

차이 검사는 기존 경로 보호와 단언이 유지됨을 확인했다. diff --check 통과, 실행 전후 HEAD와 트리 일치, 검증 종료 시 작업 트리 깨끗함.

[1차 수락 조건](../../../docs/prd/now-msa/ISSUE-MAP.md#v110)은 macOS 기본 임시 경로와 원격 CI의 실제 실행을 요구한다. 이번의 로컬 검증은 Windows와 Linux까지 완료했다. macOS 및 원격 CI 실행이 있어야 FINAL 판정을 갱신할 수 있다.

## 검증 2회차 · FINAL

- 검증자 Codex 독립 세션 `verify272_scope`. 구현에 참여하지 않았다.
- 기준 `0140a8585922e23aaaef28ac3b974f8b32f50ad3`. 작업지시자가 이번 1차 Batch에서 macOS 기본 임시 경로와 원격 CI 실행을 제외했다.
- 검증 HEAD daae30941021897f0566bb90409f120da048c6b4 · 트리 4eef5bd0187162461b004d81a528ae0c4b8606eb
- 판정 PASS

Windows Gradle에서 생성기 테스트 태스크를 실제 재실행했다. JUnit 18건 통과, 실패·오류·생략 0건, 종료 코드 0이다. `--rerun-tasks :now-misc:now-cm-gen:spotlessJavaCheck`도 실제 실행되어 통과했다. 저장된 Linux Gradle XML 두 건을 독립적으로 대조했다. 기본 경로와 심볼릭 링크 경로 모두 18건 통과, 실패·오류·생략 0건이다.

기준 커밋 대비 소스 변경은 JUnit 임시 디렉터리의 실제 경로를 사용하는 시험 설정 한 곳이다. 생성기의 출력 보호와 기존 단언은 유지됐다. 검증 전후 HEAD, 트리, 인덱스가 일치했고 기존 문서 작업 상태를 보존했다. 1회차 보류 사유였던 두 항목은 수정된 Batch 범위에서 제외됐다.
