---
provider: github
project: NowOne/now-msa
issue: 237
milestone: m2
milestone_title: V1.0.0
version: 2
mode: BATCH
batch:
  approved_stages: 1-5
  scope: 'aiworks/plans/2026_12/task_m2_237_impl.md §3'
  budget:
    max_files: 70
    max_commits: 6
  forbidden: '운영 DDL·데이터 변경·push·merge·Issue 변경·버전 변경·범위 밖 포맷'
risk: HIGH
status: TASK_PLAN_APPROVED
---

# #237 수행계획 v2 — 승인된 범위 확대 보완

## 1. 기준과 승인 이력

- 기준 수행계획: [v1](task_m2_237.md). 목표·수락 조건·비범위·단계 개요는 아래 변경사항을 제외하고 그대로 적용한다. v1은 승인 이력 보존을 위해 수정하지 않는다.
- GitHub: https://github.com/NowOne/now-msa/issues/237 / V1.0.0(#2, m2).
- 브랜치·Worktree·기준 커밋: v1과 동일하다.
- 사용자 승인: v1 및 기존 로그인 후 소셜 연결 유지·이메일 일치만으로 자동 연결하지 않는 안.
- 추가 사용자 승인: `now-login`의 기존 연결 소유자 불변·충돌 거부를 위한 최소 범위 확대. DB 스키마·기존 식별키는 유지한다.
- 사용자 `모든 승인. 마지막까지 진행해.`를 본 보완본·구현계획 및 Stage 1~5 수정·검증·보고·로컬 커밋의 명시적 일괄 승인으로 기록한다. **Batch 모드 — Stage 1~5 사전 일괄 승인**이며 최종 결과 승인·통합·원격 작업·Issue 종료는 별도다. 예산은 허용 목록에서 도출한 파일 70개/로컬 커밋 6개 이내이며 시간 제한은 설정하지 않는다.

## 2. 확대 근거와 최소 변경

`now-login/now-login-service-default/src/main/java/com/nowone/login/service/impl/DefaultLoginAlkService.java:43-56`의 기존 `add()`는 동일 연결 키의 행이 있으면 입력 DTO로 `edit()`한다. SNS 소비자의 사전 존재 조회와 등록 사이에 경쟁이 발생하면 기존 연결 소유자가 바뀔 위험이 있다. Oracle 조사 후 오케스트레이터가 원문을 교차 확인했다. 실제 공격·경쟁 실행 재현은 아직 하지 않았다.

기존 범용 upsert 의미는 유지하면서 SNS 전용 create-only 경로를 추가한다.

1. `LoginUserInterService.registerAlkIfAbsent` → `LoginAlkService.addIfAbsent`.
2. 동일 키·동일 소유자는 변경 없이 기존 행 반환. 다른 소유자는 충돌로 거부.
3. 미존재는 기존 upsert를 우회해 insert만 수행한다. unique 경합 예외를 같은 트랜잭션에서 잡아 성공 처리하지 않는다.
4. 소비자는 안전한 신규 경로만 사용하고 기존 소유자와 현재 로그인 사용자를 대조한다.
5. 기존 교체 구현체의 신규 메서드 기본 동작은 명시적 미지원 오류다. 기존 upsert로 fallback하지 않는다.

수정 범위는 `now-login-inter`, `now-login-inter-default`, `now-login-service`, `now-login-service-default`의 해당 계약·위임·구현 및 직접 관련 테스트까지 확대한다. 관련 JPA는 검증 대상으로만 사용하며 스키마·키 변경은 허용하지 않는다.

## 3. 보완 수락 조건과 지원 한계

- 다른 소유자의 동일 소셜 연결을 덮어쓰지 않는 순차·경쟁 테스트 및 신규 경로 위임 테스트.
- 같은 소유자의 순차 중복은 멱등. 같은 소유자의 동시 insert 경쟁까지 모두 성공시키는 자동 재시도는 추가하지 않는다.
- 로컬 JPA 조립에서 HR·로그인·연결 쓰기 실패 시 롤백을 격리 테스트한다. 원격 저장소에 동일 보장이 있다고 주장하지 않는다.
- state 단회 소비의 기본 지원은 **단일 JVM·동일 로컬 세션**이다. Persist/분산 저장소의 단회 소비를 세션 잠금만으로 보장하지 않는다. 미지원 조립은 조용히 대체하지 않고 명시적으로 거부한다.
- Microsoft tenant-independent issuer는 단순 정규식으로 허용하지 않는다. 서명·메타데이터 issuer·tid·키 issuer를 결합 검증한다. 기존 키가 issuer/tenant를 포함하지 않으므로 이번 버전에서는 검증 대상을 하나의 구체적 tenant에 제한한다. 무제한 다중 tenant/키 마이그레이션은 별도 범위다.
- Apple 콜백의 애플리케이션 처리·CSRF 예외는 테스트하되, 실서비스 HTTPS·SameSite 쿠키·실계정 검증은 별도 외부 수락 조건으로 남긴다.
- LinkedIn 레거시 `id`를 OIDC `sub`로 임의 치환하지 않는다. Facebook 레거시 버전을 근거 없이 상향하지 않는다. 기존 계약 fixture 통과와 현재 앱 권한·서비스 수명은 구분해 보고한다.

## 4. 영향·검증·승인 요청

- 영향: v1의 라이브러리·소비자 외 위 now-login 네 모듈 추가. 정확한 파일은 [구현계획 v1](task_m2_237_impl.md)에 한정한다.
- 설계·검증 Skill: `codebase-design`, `verification-planning`, `java-coding-standards` 실제 로드. Java 구현 시 명시적 타입·인터페이스/테스트 설명·Palantir 규칙 적용.
- 추가 확인: 아키텍처 매뉴얼 나머지, WebUI 매뉴얼 전체, HR 사용자 DBML 유일 제약, Skill Router 참조 규칙. GLOSSARY 부재는 v1과 같다.
- 환경 확인: JDK 25.0.3, Gradle 9.1.0. 계획된 일부 compile/test/spotless 태스크의 offline dry-run 종료 코드 0, 생성 모듈 미포함. **실제 컴파일·테스트 통과 증거는 아니다.**
- 현재 문서만 변경했다. 빌드·테스트·Graphify 갱신·소스 수정·커밋·원격 변경은 미실행이다. 버전 조회와 태스크 dry-run만 수행했다.
- 현재 승인: v2·구현계획 v1 및 **Stage 1~5 소스 수정·검증·단계 보고·로컬 단계 커밋**. 검증 통과·범위 준수·단계 커밋 후에만 다음 단계로 자동 진행한다. 검증 실패·새 설계 결정·범위 초과 등 강제 중단 조건은 유지한다. 최종 승인·통합은 별도다.
