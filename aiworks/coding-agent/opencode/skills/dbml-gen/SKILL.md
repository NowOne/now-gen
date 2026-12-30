---
name: dbml-gen
description: 저장소 DBML을 직접 읽는 Gradle 명령으로 프로젝트와 소스의 출력 경로를 검토하고 요청한 신규 파일을 생성한다.
---

# DBML 프로젝트와 소스 생성

[소스 생성 규칙](../../../../../docs/now-gen/patterns.md)과 [실행 절차](references/execution-workflow.md)를 따른다. Java 입력 클래스를 수동으로 만들지 않는다. 생성은 Gradle 태스크가 수행한다.

- `dbml-gen table=now_hr_group_user mode=analyze`로 경로와 충돌을 확인한다. 기본 동작은 읽기 전용이다.
- `dbml-gen domain=hr mode=project`로 프로젝트 구성을 미리 본다. `withSources=true`로 소스를 포함한다.
- `mode=execute`와 실제 파일 생성 지시가 모두 있는 경우에만 승인된 대상에 쓴다. 프로젝트 생성은 `target=project`를 지정한다. 기존 엔티티의 업무 변경은 직접 구현한다.
- `mode=sync`는 [DBML 기준선 차이](references/sync-procedure.md)만 보고한다. 구버전 `mode=generate` 요청은 미리보기로 안내한다.

[입력 매핑](references/dbml-mapping.md) · [명령 예시](references/example.md)
