---
type: Guide
title: "now-msa 개발 지식 베이스"
description: "now-msa의 프로젝트 비전과 개발 시작 경로, 요구 조회 및 검증 원칙을 안내한다."
tags: [now-msa, 개발, 시작]
---
# now-msa 개발 지식 베이스

[OKF 지식 색인](../index.md)

## 프로젝트 비전

now-msa는 전사 신규 솔루션을 위한 표준 프레임워크다. **파생 솔루션은 공통 코어를 수정하지 않고 필요한 업무 모듈을 조립하고 확장한다.** 사용자 1,000명 규모의 단일 서버에서 1억 명 이상의 분산 환경까지 같은 아키텍처로 성장하고, 하나의 Spring Boot 코드베이스를 온프레미스와 클라우드에 배포하는 것이 목표다.

[다섯 가지 공식 설계 기준](../design/architecture.md#design-principles)은 공통 기능의 재사용, 규모에 따른 확장, 인터페이스를 통한 구현 교체, 개방·폐쇄 원칙에 따른 솔루션 확장, OpenJDK와 GraalVM Native Image 간 이식성이다. [현재 실행 구조](../design/architecture.md#current-assembly)와 [검증 결과](../review/analysis.md)는 설계 목표와 구분해 확인한다.

## 개발 시작하기

**[전체 소스 구조와 수정 위치](../design/architecture.md#source-layout)** · 폴더와 Gradle ID의 관계, 의존 규칙, 작업별 테스트 명령을 확인한다.

[인증과 자료실 앱 직접 실행](../../solutions/README.md) · [업무 모듈 5개 역할과 기존 프로젝트 이전](../design/architecture.md#solution-assembly) · [구성별 빌드 선택](../manual/now-gen.html#components)

[프롬프트로 관리자 화면 개발](../design/web.md) · `pnpm --dir ui/runtime screen ask "부서 사용자 목록을 20명씩 보여 줘"`로 대상과 가능한 설정을 찾는다.

**AI 시작점** · `now_gen` · [요청과 결과 중심의 개발 방식](workflow.md#entry) · [300배 효율 목표](../review/analysis.md#efficiency) · [개발자 차트](../manual/now-gen.html) · [전체 목차](contents.md)

[파일별 로직과 실행 범위](../review/review.md) · [중복 52묶음](../review/duplicates.md) · `python -B -X utf8 docs/tools/review.py DefaultCmsContentService`

[Java 모듈별 검토 지도](../review/java-modules.md) · [리팩토링 결과와 호환성](../review/java-review.md) · `python -B -X utf8 docs/tools/java.py 'AbstractJPAAdapter#editExisting' --source`로 메서드 하나만 읽는다.

[솔루션 조립과 의존성 검사](../design/architecture.md#solution-assembly) · `./gradlew checkAffected -PchangedModules=now-cm-restclient-service`로 변경한 모듈과 이를 쓰는 모듈을 함께 검사한다. 공통 빌드 변경에는 전체 빌드를 실행한다.

[제품 요구와 도메인 조건](../requirements/README.md) · `python -B docs/tools/req.py REQ-037`로 요구 한 건, 기대 결과와 테스트 연결만 본다. 명시적인 미연결은 검증할 항목이다.

1. `git status -sb`로 현재 상태를 확인한다. 기존 요구 ID가 있으면 연결하고 **입력 → 응답 / 저장 / 부수효과 / 금지 결과**를 구현 전에 정한다. 업무 규칙이 확정되지 않은 부분은 분리한다.
2. 키 하나로 아래 네 가지 중 필요한 한 건만 조회한다. 업무명만 알면 [업무 지도](../design/map.md)를 본다. 출력이 없으면 `python -B docs/tools/locate.py 검색어` 또는 `git grep -n -F`로 실제 선언과 호출자를 확인한다.
3. [변경 경로](../design/patterns.md)에서 필요한 절만 사용한다. 실패를 재현하고 가장 가까운 기존 구현에서 차이만 고친다. [검증](../review/checks.md)으로 같은 입력과 영향 경로를 대조한다. 미실행과 실패는 완료에서 뺀다.

```powershell
python -X utf8 -B docs/tools/atlas.py HrGroupUser
python -X utf8 -B docs/tools/atlas.py now_hr_group_user
python -X utf8 -B docs/tools/atlas.py hr-group-user
python -X utf8 -B docs/tools/atlas.py now-hr-application
```

구조가 달라졌으면 `atlas.py`를 인자 없이 실행해 새 코드와 색인을 대조한다. [빌드 입력과 문서 정리](../design/transition.md) · [누락 검사와 갱신](maintenance.md)
