# #272 생성기 임시 경로 검증

JUnit이 기본 위치에 만든 디렉터리의 실제 경로를 생성기 시험에 전달한다. 생성 코드나 출력 경로 안전 검사에는 변경이 없다.

| 환경 | 변경 전 | 변경 후 |
| --- | --- | --- |
| Windows, Temurin 25.0.1, Gradle | 18 통과 | 18 통과, Spotless 통과 |
| WSL Ubuntu 22.04, Oracle JDK 25.0.5.1, 링크가 포함된 임시 경로 | 16 통과, 미리보기 2건 실패 | 18 통과 |
| 같은 Linux 환경의 기본 /tmp | 해당 없음 | 18 통과 |

변경 전 실패는 previewsEveryDomainWithoutWriting과 validatesTargets가 OutputPlan.checkParent에서 링크 상위 경로를 거부한 결과다. 변경 후 미리보기 무기록, 기존 파일 충돌 시 쓰기 금지, 상위 경로 이탈 거부 단언도 통과했다. Linux에서는 Gradle이 사용한 클래스와 의존성으로 동일한 JUnit 시험을 실행했다. 출력은 JUnit 임시 영역에 한정했다.

- Windows 명령은 `gradlew.bat --offline :now-misc:now-cm-gen:test --rerun :now-misc:now-cm-gen:spotlessCheck`이다.
- Linux 원문은 이 작업 트리의 `aiworks/.scratch/workflow/evidence/task_github_272/`에 있다.
- 도메인 실행기의 판정은 NOT_APPLICABLE이다. 생성기 모듈 자체의 시험과 포맷을 확인했다.
- macOS 기본 임시 경로와 원격 CI 실행은 확인 대기다.
