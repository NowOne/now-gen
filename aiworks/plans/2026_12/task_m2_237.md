---
provider: github
project: NowOne/now-msa
issue: 237
milestone: m2
milestone_title: V1.0.0
version: 1
mode: INTERACTIVE
risk: HIGH
status: TASK_PLAN_DRAFTED
---

# #237 수행계획 v1 — SNS OAuth2/OIDC 가입·로그인 안정화

## 1. 작업 계약과 승인

- 공식 Issue: https://github.com/NowOne/now-msa/issues/237
- 작업 브랜치: `local/task237`, Worktree: `D:\now_works\wt\task237\now-msa`.
- 기준: `local/devel@250eec1f19e0c1a54ce87bcece156e79516d0403`.
- 마일스톤: V1.0.0(GitHub #2). 이 작업의 문서 식별자는 `m2`다. 기존 다른 작업의 `m100`은 변경하지 않는다.
- 분류: REFACTOR / BUG_FIX / SECURITY / TEST, HIGH / Full. Batch가 아닌 단계별 승인 방식이다.
- 사용자는 GitHub 등록 및 Worktree 생성·수행계획서 작성을 승인했다. 본 수행계획, 소스 수정, 구현계획, 단계 커밋·통합은 아직 승인되지 않았다.
- GitHub 조회 결과 Issue 담당자는 미지정이다. 구현 착수 전 작업지시자·담당자 확인이 필요하며 임의 지정하지 않는다.

## 2. 목적과 현재 근거

기존 구조를 유지하면서 인증 검증·공급자 프로필·통신·소비자 콜백을 안정화한다. 일반 회원가입을 신설하는 작업이 아니다.

기준 보고서: `aiworks/agents/evaluation/reports/projects/now-cm/now-cm-sns/2026-12-09.md`(FAIL, 53/100 잠정).

| 현행 | 근거 및 해석 |
|---|---|
| 실제 등록은 Google OIDC 1종 | `now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/spring/config/SnsConfig.java:45-47` — 제공 구현 전체의 운영 활성화를 의미하지 않는다 |
| 최초 소셜 인증 시 자동 가입 | `now-inter/web-common-impl/src/main/java/com/nowone/web/http/action/impl/DefaultSnsResultHttpAction.java:207-232` |
| 로그인 상태에서 미연결 계정이면 연결 | 같은 파일 `209-219` — 기존 흐름 사실이며, 연결 정책 변경 승인은 별도다 |
| 회원·로그인·연결 정보 생성 | `now-inter/common-impl/src/main/java/com/nowone/common/service/impl/DefaultSnsInterService.java:94-158` |
| 기존 연결 키 | `alkType="SNS"`, `alkSite=공급자 문자열`, `alkId=Base64URL(hash(subject))`; 신규 HR `userId=alkId` |
| 연결의 유일 제약 | `docs/db/dbml/login.dbml:68-71`의 `(alk_type, alk_site, alk_id)` unique |
| state 양쪽 누락이 비교를 통과 | 콜백 `196-201`의 `Objects.equals` 확인. 공격 재현을 뜻하지 않는다 |

소스와 DBML의 실제 키를 기준으로 검토하며 DBML 설명의 대문자 예시를 저장값으로 간주하지 않는다. 실제 운영 DB는 조회하지 않았다.

## 3. 확정 범위·비범위

### 범위

- Google·Kakao·Naver·Apple·Microsoft·Facebook·GitHub·LinkedIn의 기존 OAuth2/OIDC 구현 전체.
- 기존 최초 인증 자동 가입 및 기존 회원 로그인 연계 유지.
- OIDC 검증 단일화, OAuth 공급자별 프로필 해석, 초기화 순서, 유한한 HTTP 대기, JWKS 재사용.
- 결과 Map 소유권·예외 문맥·콜백 URI·민감 로그·공개 메서드 계약과 회귀 테스트.
- 소비자의 state/nonce/공급자 결합·단회 소비, Apple POST 콜백 연계.

### 비범위

- 모든 공급자에 OAuth2와 OIDC를 각각 신규 구현하거나 앱 설정 없이 일괄 활성화하는 작업.
- 일반 아이디·비밀번호 가입 신설, 인증 프레임워크 전면 교체.
- 식별키·기존 `LinkedIn` 표기 변경, 운영 DDL·마이그레이션·기존 저장 데이터 수정.
- 회원 도메인 소유권 전면 재배치, 무관한 공통 모듈 리팩토링·의존성 버전 변경.
- 실제 앱 등록·시크릿 교체·운영 배포 및 미승인 push·merge·Issue 종료.

## 4. 수락 조건

| 보고서 항목 | 검증 가능한 완료 조건 |
|---|---|
| SNS-001 | 비서명·비허용 알고리즘·불량 서명·issuer/audience/만료/nonce 오류 및 필수 검증 재료 누락을 거부한다. 사용자 정보는 검증된 claims에서만 만든다 |
| SNS-002·007 | OAuth JSON을 OIDC UserInfo로 선파싱하지 않는다. Naver `response.id`, Kakao `id` 등 공급자 ID를 추출한다. 선택 필드 누락은 허용하되 필수 ID 누락/변형은 명시적으로 실패한다 |
| SNS-003 | Microsoft 명시 tenant·common·완성된 issuer·사용자 정의 issuer 초기화/검증 정책을 테스트한다 |
| SNS-004 | Google OAuth 기본 생성 경로가 null 프로필 URL로 실패하지 않는다. 기존 공개 클래스 무단 삭제는 없다 |
| SNS-005·006 | discovery·토큰·프로필·JWKS 요청의 제한 시간을 검증하고 키 소스를 재사용한다. 반복 조회·새 kid·키 회전 테스트가 있다. 코드 교환 자동 재시도는 추가하지 않는다 |
| SNS-008·009 | 원본·getter·중첩 Map 변경과 null 정책, 끝 슬래시 유무에 따른 콜백 결합 계약을 테스트한다 |
| SNS-010·012·013 | SNS 오류 분류·cause 및 공개 계약 설명을 보존한다. 캡처 로그에 코드·토큰·state·nonce가 없고 과거 인증 응답 샘플을 정리한다 |
| SNS-011 | 외부 계정·시크릿 없는 fixture/로컬 HTTP 대역 테스트가 실제 실행되며 XML과 명령·종료 코드·로그가 남는다. NO-SOURCE는 통과로 세지 않는다 |
| EXT-001 | state 양쪽/한쪽 누락·불일치·재사용·공급자 변경·동시 콜백을 거부하고 원자적인 단회 소비를 검증한다 |
| EXT-002 | Apple POST가 동일 인증 처리에 도달한다. 라우팅·CSRF·SameSite 세션 쿠키 조건의 검증 범위를 구분한다 |
| 가입·로그인 | 신규 가입·기존 로그인·로그인 후 연결의 회귀 및 기존 키 호환성을 검증한다. 연결 충돌·생성 중 실패 시 데이터 무결성 검증의 한계를 명시한다 |
| 공급자 지원 | 모든 기존 공급자에 fixture 검증이 있다. 설정된 활성 공급자와 노출 목록을 대조하며 실계정 로그인 미검증을 숨기지 않는다 |

## 5. 영향 범위와 책임

- `now-cm/now-cm-sns`: 공개 계약·결과 모델·추상 클래스·기존 공급자 구현·테스트. 웹/DB 의존성을 새로 넣지 않는다.
- `now-inter/web-common-impl`: 인증 시작·콜백과 가입/로그인 위임. state 저장소 변경 필요 시 `now-cm-webmvc`의 최소 관련 경계만 구현계획에 명시한다.
- `now-inter/common-impl`: 기존 회원/로그인 InterService 연계와 충돌·실패 검증. JPA 직접 참조·서비스 TransactionTemplate을 추가하지 않는다.
- `now-mvc-server/now-admin-mvc-server`: 활성 공급자 설정·조립 확인.
- `now-cm-webui`·메시지 리소스: 활성 목록 불일치 수정이 필요할 때만 별도 파일 범위와 UI 검증을 구현계획에서 확정한다. 신규 화면은 만들지 않는다.
- `now-login`·`now-hr`·DBML: 영향 조사 대상이다. 수정이 필요해지면 범위·계획 재승인을 받는다.

## 6. 단계 개요

각 단계 안에서 관련 실패 재현 → 최소 수정 → 검증 통과까지 묶는다. 실패 테스트만 남긴 채 완료 승인·다음 단계 진입을 요청하지 않는다.

1. **OIDC 보안 경계:** 공통 테스트 기반과 거부 조건 테스트, 검증 단일화·공개 계약 보강.
2. **공급자 정합성:** OAuth JSON/ID/선택 필드, Google 기본 경로, Microsoft 초기화 및 해당 회귀 테스트.
3. **안정성·계약:** HTTP 제한 시간·JWKS 재사용·URI 결합·결과 Map·예외·민감 로그와 해당 테스트.
4. **소비자 연계:** state 단회 소비·공급자/nonce 결합·Apple POST·가입/로그인/연결 회귀 및 필요한 조립 정합화.
5. **통합 검증·리뷰:** 정착 상태에서 누락된 공급자/직접 소비자 계약 검증, 보고서 작성 및 최종 승인 요청.

이는 수행 순서 개요다. 정확한 허용 파일·설계·테스트 클래스·단계 커밋 범위는 수행계획 승인 후 별도 구현계획에서 승인받는다.

## 7. 검증 경로와 예산

우선 외부 없이 반복 가능한 fixture·생성 테스트용 키·로컬 HTTP 서버를 사용한다. Mockito만으로 파서/서명 검증을 대체하지 않는다. 실제 앱 검증은 후속 외부 수락 단계로 구분한다.

| 주장 | 책임자와 최소 증거 |
|---|---|
| 토큰·프로필 계약/통신 거부 조건 | 해당 구현 담당: 실제 Nimbus 파서·검증기 및 로컬 서버 기반 단위/경계 테스트 |
| state·콜백·가입 연계 | 소비자 담당: HTTP/세션 대역·동시성 테스트 및 서비스 호출/저장 경계 검증 |
| DB 제약·원자성 | 구현계획 담당: 현행 JPA/원격 경계 조사 후 격리 통합 테스트 설계. 대역만으로 실제 DB 롤백을 입증했다고 주장하지 않는다 |
| 정착 상태·승인 범위 | 오케스트레이터: 전체 변경 파일과 테스트 XML·로그·diff 직접 확인 |

실행 예정 명령(현재 미실행):

```powershell
.\gradlew.bat :now-cm:now-cm-sns:compileJava :now-cm:now-cm-sns:compileTestJava :now-cm:now-cm-sns:test :now-cm:now-cm-sns:spotlessCheck --dry-run --console=plain
.\gradlew.bat :now-cm:now-cm-sns:test :now-cm:now-cm-sns:spotlessCheck --console=plain
```

직접 소비자 `:now-inter:web-common-impl`·`:now-inter:common-impl`의 검증 명령은 태스크 부작용 확인 후 구현계획에 확정한다. 전체 build/test 및 GenTest 실행은 금지한다. 테스트 결과는 해당 모듈 `build/test-results/test/`와 HTML 보고서, 로그는 승인된 외부 임시 경로에 보존한다.

단계별 관련 검사만 수행하고 마지막에 정착 상태의 필수 검사 1회를 수행한다. 관련 소스·환경이 변하지 않은 증거만 재사용한다. 실패 시 로그를 먼저 확인하고 수정 후 해당 범위를 재검증한다.

소스 변경 후 Graphify를 HTML 없이 갱신한다. 이 Worktree에는 `graphify-out/graph.json`이 없으므로 원본 조사 결과와 직접 소스 확인을 사용했다. 대규모 신규 그래프 생성을 자동 실행하지 않으며 갱신 가능 여부·범위는 구현계획에서 확정한다.

## 8. 위험·미결 결정·복구

1. **계정 연결 정책:** 기존 로그인 사용자에게 미연결 소셜 계정을 연결하는 동작을 유지하고 이메일 일치만으로 새 자동 연결을 하지 않는 안을 제안한다. 아직 사용자 확답이 없어 정책 확정으로 기록하지 않는다.
2. **식별키 충돌:** 다른 공급자의 동일 subject가 HR `userId`를 충돌시킬 수 있고 이메일 유일 제약도 확인해야 한다. 기존 키를 임의 변경하지 않는다. 데이터/키 변경이 필요한 해결책은 별도 승인 대상이다.
3. **트랜잭션·동시성:** HR·로그인 저장이 로컬 JPA인지 원격인지에 따라 롤백 보장이 다르다. 단일 `@Transactional`만으로 도메인 간 원자성을 추정하지 않는다. 구현계획에서 실패 시나리오와 제약을 확정한다.
4. **공급자 최신 계약:** 공식 endpoint/scope/앱 권한·Microsoft common issuer 정책을 구현계획 단계에서 확인한다. 현재 실제 Google만 등록되어 있다는 사실과 전체 지원 목표를 구분한다.
5. **Apple 브라우저 조건:** POST 핸들러 테스트만으로 SameSite 쿠키 전달·실제 로그인을 입증할 수 없다. 브라우저 검증에는 별도 환경이 필요하다.
6. **복구:** 소스는 타스크 Worktree에 한정하고 통과한 단계별 커밋 단위로 추적한다. 실패·승인 대기 시 Worktree를 유지한다. 승인 없는 reset/clean·브랜치 삭제·데이터 수정은 하지 않는다. 되돌리기는 별도 승인된 revert 등으로 수행한다.

## 9. 문서·Skill·현재 검증

- 확인: 평가 보고서, 공식 Issue, 루트/now-cm 규칙, Hyper-Waterfall/상태 템플릿·관리 규칙, Skill Router 본문, source-generation-workflow, GLOSSARY-MAP, 아키텍처 핵심 절, login DBML 연결 제약 및 HR DBML 개요. 아키텍처 나머지와 HR 사용자 상세 제약·WebUI 매뉴얼은 해당 구현계획 전 추가 확인한다.
- `now-cm`·`now-inter`·`now-login`·`now-hr`·`now-mvc-server`의 GLOSSARY는 현재 존재하지 않는다. 관련 용어·경계는 소스/DBML로 확인하며 문서화 필요 사항으로 남긴다.
- 실제 로드/확인: `graphify`(원본 선행 조사), `hyper-waterfall`(승인 경계), `git`·`worktrees`(격리), `verification-planning`(증거 경로). Skill Router 본문을 읽어 현재는 검증 계획만 선택했다. Java 구현 시 `java-coding-standards`·필요한 TDD/리뷰 Skill을 별도 적용한다.
- Worktrees Skill의 내부 `.slim` 기본 경로는 프로젝트의 명시적 Worktree 규칙과 충돌하여 프로젝트 경로를 사용했다.
- 소스·설정 변경 0건. 빌드·테스트·Graphify 갱신·커밋 미실행(계획 작성 단계).

## 10. 현재 승인 요청

1. 본 수행계획 v1의 범위·수락 조건·단계 개요 승인.
2. 계정 연결은 §8.1의 기존 동작 유지안으로 확정할지 결정.
3. 수행계획 승인 후 별도 구현계획 작성. 구현계획 및 소스 변경 승인을 받기 전 구현하지 않는다.
