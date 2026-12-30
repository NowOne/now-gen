# Stage 06 · 공통 AI 기준 코드 적합성

2026-12-12 (KST) · shared · COMPLETED · `local/devel@e26e1cea5cb3deafe58508c3d45ec4f566e34ecb`

[구조 조사](../01-project-discovery.md) · [아키텍처 평가](../02-architecture-foundation.md) · [now-cm의 같은 단계](../projects/now-cm/06-ai-reference.md) · [회차 진행표](../README.md)

**조건부 적합.** 공통 계약의 구현과 테스트를 함께 찾을 수 있다. 새 기능에서 인증 정책, 회사 선택, 원격 영속성까지 결정하려면 대상 서버의 조립과 도메인 계약을 추가로 읽어야 한다. J는 기준 코드 적합성, O는 AI 작업 통제이며 점수 범위는 0–4다. 완료 상태는 이번 기준 코드 평가의 범위를 가리킨다.

## 모듈별 참고 범위

| 대상 | J / O | 판정 및 대표 구현 | 적용 조건 |
|---|---|---|---|
| now-cm 32개 | 개별 보고서 참조 | DTO·저장소 추상화·resolver/provider 및 모듈별 테스트를 책임별로 선별 | 생성 템플릿의 주입 이름 F-06-001과 기본 인코더 F-04-001은 개선 후 사용한다. |
| now-inter:common | 3 / 2 | 조건부 권장. UserInfoInterService의 공개 계약과 api 의존 | 타입 변경 시 소비자 컴파일과 직렬화 계약을 확인한다. |
| now-inter:common-impl | 3 / 3 | 권장. DefaultEventHistoryService와 같은 이름의 테스트에서 요청 정보와 변경 전후 이력을 조립하는 방법을 확인 | 커밋 시점과 영속 이력까지 다루는 작업은 관리 서버의 RegisteredEventListenerHistoryTest도 확인한다. |
| now-inter:web-common | 2 / 2 | 의존성 조립의 참고 사례. 신규 구현의 복사 대상에서 제외 | 실제 소스 소유 모듈은 build.gradle에서 추적한다. |
| now-inter:web-common-impl | 3 / 3 | 권장. PersistHttpParamService와 테스트에서 캐시 TTL 단위 변환과 위임을 함께 확인 | 저장소의 삭제·만료·동시성 의미는 소비 도메인의 계약에서 확인한다. |
| now-inter:security-impl | 2 / 2 | 조건부 권장. AbstractSecurityConfig와 소비 서버 SecurityConfig를 함께 검토 | 보호 기능의 실제 역할·소유권 확인이 필요하다. F-04-003 |
| now-inter:web-admin-impl | 2 / 2 | 개선 후 사용. DefaultChangeCompanyRestHttpAction은 회사 조회와 세션 변경의 예다. | 사용자 소속 검증 근거가 있어야 다른 회사 전환 기능의 기준으로 사용할 수 있다. |
| 관리 서버의 조립 표본 | 3 / 2 | 조건부 권장. BeanConfig와 등록 리스너 테스트에서 도메인 연결 및 트랜잭션 동작을 추적 | 운영 프로필, 실제 DB와 HTTP 인가까지 보장하려면 해당 환경의 검증이 필요하다. |

구현별 위치는 [공통 프로젝트 품질](03-project-quality.md), 실제 실행 클래스와 건수는 [공통 테스트](05-test-operation.md), now-cm 32개 모듈별 구현·테스트 경로는 [now-cm AI 기준](../projects/now-cm/06-ai-reference.md)에 기록했다.

## 변경 시나리오

| 작업 | 진입점과 변경 경로 | 검증 및 빠뜨리기 쉬운 부분 |
|---|---|---|
| 신규 엔티티·기능 | GLOSSARY-MAP → 도메인 계약 → docs/manual/source-generation-workflow.md → docs/db/dbml의 대상 모델 → 최초 생성 입력과 템플릿 → 도메인 서비스·영속성 → 서버 BeanConfig·graphqlall | 템플릿 주입 이름, 서버 의존성 및 실행 SDL, DB 초기화 경로를 대조한다. 최초 생성 이후에는 수동 유지 기준을 따른다. 생성 태그 제외와 SourceGenerationPathTest가 덮어쓰기 전체를 보장하지는 않는다. 이번 평가에서 GenTest·생성은 미실행이다. |
| 기존 데이터 필드·업무 규칙 | CMS라면 now-cms/GLOSSARY.md 및 docs/db/dbml/cms.dbml → 도메인 DTO·엔티티·서비스 → now-cms-persistence의 CmsContentRepository → 실행 서버 스키마와 노출 DTO | 저장소 계약에 영향을 주면 CmsContentAdapterRepositoryTest, 노출 필드에 영향을 주면 CmsGraphqlSchemaTest 및 소비 요청을 대조한다. 공통 이력 페이로드와 기존 클라이언트 호환을 함께 본다. |
| JPA 구현을 REST로 교체 | docs/manual/persistence-jpa-guide.md → now-cms-persistence의 CmsContentRepository → now-cms-persistence-jpa의 CmsContentJPAdapterRepository → 관리 서버의 실제 주입점·build.gradle | JPA용 잠금·롤백 계약이 원격에서도 성립하는지 연산별 대조한다. CMS용 대체 REST 구현 및 교체 실행 근거는 미확보다. 계약 테스트, 원격 실패 후 재시도, 호출자 호환을 통과해야 교체 가능으로 판정한다. |

## 규칙과 검증 수단

| 검출 대상 | 근거 및 강제 수준 |
|---|---|
| 도메인 내부 직접 참조, Persistence 계약 우회, 공통 기능 중복 | 타입·Gradle 의존성 경계로 일부 제한한다. 가시성이 허용된 우회와 의미가 같은 중복은 코드 리뷰 대상이다. |
| 인증·인가 누락, 보안 설정 약화, 테넌트 컨텍스트 누락 | 역할 목록·비동기 컨텍스트·두 스키마 전환 표본으로 일부 회귀를 검출한다. 전체 HTTP 접근 정책의 누락을 검출하는 필수 검사는 미확인이다. |
| DBML–Entity 차이, GraphQL 스키마 차이, JPA–REST 계약 차이 | CMS 스키마 표본과 타입 검사는 일부 변경을 발견한다. DB 제약·두 어댑터의 실패 의미·구버전 호환은 별도 대조가 필요하다. |
| 생성 코드 덮어쓰기, 테스트 삭제·단언 약화 | 일반 테스트에서 생성 태그를 제외하고 경로를 검사한다. 승인된 생성 실행의 전체 쓰기 집합, 삭제된 단언의 품질은 diff와 사람 리뷰에 의존한다. |
| 예외 은폐, 검증 실패 무시 | 롤백·비정상 흐름의 명시적 단언이 있는 범위만 검출 가능하다. 모든 예외·실패 처리 및 검증 우회에 대한 자동 차단 근거는 부족하다. |
| 승인되지 않은 의존성 변경, 관련 문서 미갱신 | 승인 기록 및 diff 대조가 필요하다. Spotless·컴파일·소비자 계약 검사 스크립트가 존재한다. 외부 CI와 필수 merge 조건은 미확인이다(F-06-005 PARTIAL). |

## 기존 발견의 재평가 및 인수인계

- **F-06-002 · RESOLVED (기존 지도 경로).** 루트 GLOSSARY-MAP.md의 Markdown 링크 39회, 고유 상대경로 38개가 모두 실제 파일 또는 디렉터리에 도달했다. CMS의 도메인 계약과 용어·약어 문서를 구분하고 docs/specs의 도메인 자료로 연결한다. 하위 now-inter/AGENTS.md는 여전히 web-admin-impl을 구조 표에서 누락한다. 이는 별도의 모듈 설명 문제(F-01-002)로 남는다. [도메인 지도](../../../../../../GLOSSARY-MAP.md)
- **F-06-004 · RESOLVED (명령 문서 충돌).** .opencode/commands/todaygit.md가 todaygit 스킬을 참조하고, 스킬은 squash 시점 승인 및 task 브랜치의 로컬 통합 승인을 확인하도록 규정한다. 문서 충돌 해소에 대한 판정이다. 승인의 기술적 강제 여부는 F-06-005에서 계속 추적한다. [todaygit 명령](../../../../../../.opencode/commands/todaygit.md) · [승인 절차](../../../../../../.agents/skills/todaygit/SKILL.md)
- **F-06-001 · OPEN, R4 / P1.** 서비스 템플릿의 공통 저장소 인자명이 생성물에 확산될 수 있다. 기존 source-generation-workflow.md와 템플릿을 함께 검토하고, 소스를 쓰지 않는 출력 대조로 규칙 일치를 확인한다. [now-cm 템플릿 근거](../projects/now-cm/06-ai-reference.md)
- **인수인계.** 기준 커밋, 각 단계의 표본과 테스트 명령, 미실행 생성, 보류한 회사 인가와 운영 DB 판단을 함께 전달한다. 재개 시 루트 규칙 → 도메인 지도 → 대상 모듈 규칙·실제 클래스 → 해당 테스트 순서로 확인한다. now-inter/AGENTS.md의 구조 표를 실제 여섯 모듈과 맞추면 조립 전용 모듈에서 구현을 찾는 혼선을 줄일 수 있다. 상태 문서 전수 감사와 배치 중단 자동화(F-06-006·007)는 이번 회차에서 다시 검증하지 않았다. [이전 공통 AI 평가](../../2026-12-02/shared/06-ai-reference.md)
