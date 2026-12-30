# 2026-12-12 now-msa 평가 진행 현황

## 1. 기본 정보

| 항목 | 내용 |
|---|---|
| 회차 · 평가 지시서 버전 | 2026-12-12 · v3.1 |
| 목적 | 프로젝트 품질 및 AI 기준 코드베이스 적합성 |
| 시작일 · 최종 갱신일 | 2026-12-12 · 2026-12-15 (KST) |
| 저장소 · 기준 브랜치 | `D:/nowworks/now-msa` · `local/devel` |
| 기준 커밋 | `e26e1cea5cb3deafe58508c3d45ec4f566e34ecb` |
| 작업 트리 | 회차 시작 시 clean · shared 시작 시 기존 보고서 8개 미추적 · 종료 전 HTTP 클라이언트 빌드 파일의 별도 수정 확인 |
| 전체 평가 상태 | PARTIAL · 01·02 완료, now-cm·shared·now-share 03~06 평가, now-hr·now-am 03·06 완료 및 04·05 부분 평가, 07은 shared·now-share·now-hr·now-am 반영 대기(STALE) |

[평가 가이드](../../README.md)와 [공통 평가 규칙](../../00-evaluation-common.md)을 적용했다. 전체 구조 조사에 이어 now-cm 32개 모듈의 품질·보안·테스트·AI 적합성을 평가하고 전체 범위의 부분 종합을 작성했다. 이후 shared 03~06에서 now-inter 6개와 공통 계약을 소비하는 관리 서버의 표본을 추가했다. `settings.gradle`에 포함되지 않은 생성기 샘플은 프로젝트 집계에서 제외했다.

## 2. 공통 평가 진행 현황

| 단계 | 내용 | 상태 | 결과 또는 예정 경로 |
|---|---|---|---|
| 01 | 프로젝트 구조 조사 | COMPLETED | [구조 조사 보고서](01-project-discovery.md) |
| 02 | 아키텍처·공통 기반 | COMPLETED | [아키텍처·공통 기반 보고서](02-architecture-foundation.md) |
| 03 | 공통 기반 프로젝트 품질 | COMPLETED | [프로젝트 품질](shared/03-project-quality.md) |
| 04 | 공통 보안·무결성 | PARTIAL | [보안·무결성](shared/04-security-integrity.md) |
| 05 | 공통 테스트·빌드·운영 | PARTIAL | [테스트·운영](shared/05-test-operation.md) |
| 06 | 공통 AI 기준 적합성 | COMPLETED | [AI 기준](shared/06-ai-reference.md) |
| 07 | 종합 평가 | STALE (이전 PARTIAL) | [07 종합](07-final-evaluation.md) |

### now-cm 단계별 보고서

| 단계 | 상태 | 보고서 |
|---|---|---|
| 03 | COMPLETED | [03 품질](projects/now-cm/03-project-quality.md) |
| 04 | PARTIAL | [04 보안·무결성](projects/now-cm/04-security-integrity.md) |
| 05 | PARTIAL | [05 테스트·운영](projects/now-cm/05-test-operation.md) |
| 06 | COMPLETED | [06 AI 기준](projects/now-cm/06-ai-reference.md) |

### now-share 단계별 보고서

2026-12-12 회차의 후속 요청으로 `devel` @ `57d7d73f95dd87821e52a8641106a2cd871cb295`에서 검토했다. 시작 시 clean. 기존 기준 대비 now-share 변경은 README에 한정됐다. 관리 서버와 문서의 현재 근거는 각 단계에서 별도로 확인했다.

| 단계 | 상태 | 보고서 |
| --- | --- | --- |
| 03 | COMPLETED | [03 프로젝트 품질](projects/now-share/03-project-quality.md) |
| 04 | PARTIAL | [04 보안·무결성](projects/now-share/04-security-integrity.md) |
| 05 | PARTIAL | [05 테스트·운영](projects/now-share/05-test-operation.md) |
| 06 | COMPLETED | [06 AI 기준 적합성](projects/now-share/06-ai-reference.md) |

### now-hr 단계별 보고서

**최신 [#253 병합 후 재평가](#hr253)** · 신규 그룹 등록의 유형 검증과 생성기의 등록자 제외가 반영됐다. HR 회귀 344건 통과. 기존 혼합 계층과 생성 결과 검증이 남았다. 11개 모듈은 범위를 정해 조건부로 참고할 수 있다.

**이전 [#251·#252 및 JPA 변경 후 재평가](#hr252)** · 일반 수정 2건 해결. 신규 등록 시 혼합 계층과 어댑터 재생성 위험을 확인했다. #252 검증은 339건 통과했고 이후 JPA 수정본은 정적으로 검토했다.

**이전 [#249·#250 통합 후 재평가](#hr250)** · HR 316건 통과, 기존 실패 14건 해소. 그룹 일반 수정에서 상태와 트리 제약 2건을 새로 확인했다. 03·06 완료, 04·05 부분 평가다.

2026-12-15 [HR-07 갱신](#hr07)에서 11개 모듈과 23개 발견을 다시 판정했다. 03·06 완료, 04·05 부분 평가를 유지한다.

2026-12-14 KST, `local/devel`의 `39daa878e`에서 clean으로 시작했다. 회차 원본은 유지한다. `settings.gradle:80–90`의 HR 11개 경로는 동일하며 01의 전체 개수는 회차 시작 시점 기준이다.

| 단계 | 상태 | 보고서 |
|---|---|---|
| 03 | COMPLETED | [03 프로젝트 품질](projects/now-hr/03-project-quality.md) |
| 04 | PARTIAL | [04 보안·무결성](projects/now-hr/04-security-integrity.md) |
| 05 | PARTIAL | [05 테스트·운영](projects/now-hr/05-test-operation.md) |
| 06 | COMPLETED | [06 AI 기준 적합성](projects/now-hr/06-ai-reference.md) |

### now-am 단계별 보고서

[두 번째 평가 요약과 후속 검증](#am-review2) · **신규 7건**, 기존 AM 6건 유지. 보고서 상단은 재평가, 하단은 최초 평가 기록이다.

최초 평가 · 2026-12-15 KST · devel @ `1603995d83e5cbd9ee8a683b0defe3094e053468` · 착수 시 clean. 회차 원본과 11개 모듈 경로를 유지하고 변경된 AM 소스와 관련 공통 구현을 다시 확인했다.

| 단계 | 상태 | 보고서 |
|---|---|---|
| 03 | COMPLETED | [프로젝트 품질](projects/now-am/03-project-quality.md) |
| 04 | PARTIAL | [보안·데이터 무결성](projects/now-am/04-security-integrity.md) |
| 05 | PARTIAL | [테스트·성능·빌드·운영](projects/now-am/05-test-operation.md) |
| 06 | COMPLETED | [AI 기준 코드 적합성](projects/now-am/06-ai-reference.md) |

## 3. 프로젝트 목록

실제 Gradle 경로별 분류와 프로젝트별 보고서 예정 위치를 기록한다. 업무 도메인은 하나의 도메인 보고서 안에서 구성 프로젝트별 결과를 구분할 수 있다.

| Gradle 경로 | 유형 | 논리적 도메인·그룹 | 보고서 예정 위치 |
|---|---|---|---|
| `:` | 빌드 루트 | 전체 | `02-architecture-foundation.md` |
| `:now-am` | 구조적 상위 | now-am | `02-architecture-foundation.md` |
| `:now-cm` | 구조적 상위 | now-cm | `02-architecture-foundation.md` |
| `:now-cms` | 구조적 상위 | now-cms | `02-architecture-foundation.md` |
| `:now-corp` | 구조적 상위 | now-corp | `02-architecture-foundation.md` |
| `:now-ct` | 구조적 상위 | now-ct | `02-architecture-foundation.md` |
| `:now-hr` | 구조적 상위 | now-hr | `02-architecture-foundation.md` |
| `:now-inter` | 구조적 상위 | now-inter | `02-architecture-foundation.md` |
| `:now-login` | 구조적 상위 | now-login | `02-architecture-foundation.md` |
| `:now-mvc-server` | 구조적 상위 | now-mvc-server | `02-architecture-foundation.md` |
| `:now-share` | 구조적 상위 | now-share | `02-architecture-foundation.md` |
| `:now-am:now-am-cmm` | 도메인 계약 | now-am | `projects/now-am/` |
| `:now-am:now-am-graphql-service` | 도메인 계약 | now-am | `projects/now-am/` |
| `:now-am:now-am-graphql-service-default` | 도메인 업무 구현 | now-am | `projects/now-am/` |
| `:now-am:now-am-graphql-service-default-controller` | API 진입점 | now-am | `projects/now-am/` |
| `:now-am:now-am-inter` | 도메인 계약 | now-am | `projects/now-am/` |
| `:now-am:now-am-inter-default` | 도메인 업무 구현 | now-am | `projects/now-am/` |
| `:now-am:now-am-persistence` | 도메인 계약 | now-am | `projects/now-am/` |
| `:now-am:now-am-persistence-jpa` | Persistence 구현 | now-am | `projects/now-am/` |
| `:now-am:now-am-service` | 도메인 계약 | now-am | `projects/now-am/` |
| `:now-am:now-am-service-default` | 도메인 업무 구현 | now-am | `projects/now-am/` |
| `:now-am:now-am-webmvc` | WebMVC 조립 | now-am | `projects/now-am/` |
| `:now-cm:now-cm-action` | 공통 기반 | now-cm | `projects/now-cm/` |
| `:now-cm:now-cm-cache` | 공통 기반 | now-cm | `projects/now-cm/` |
| `:now-cm:now-cm-client` | 공통 기반 | now-cm | `projects/now-cm/` |
| `:now-cm:now-cm-cmm` | 공통 유틸리티 | now-cm | `projects/now-cm/` |
| `:now-cm:now-cm-crypto` | 공통 기반 | now-cm | `projects/now-cm/` |
| `:now-cm:now-cm-crypto-bc` | 공통 기반 | now-cm | `projects/now-cm/` |
| `:now-cm:now-cm-crypto-jasypt` | 공통 기반 | now-cm | `projects/now-cm/` |
| `:now-cm:now-cm-data` | 공통 기반 | now-cm | `projects/now-cm/` |
| `:now-cm:now-cm-data-jpa` | 공통 기반 | now-cm | `projects/now-cm/` |
| `:now-cm:now-cm-event` | 공통 기반 | now-cm | `projects/now-cm/` |
| `:now-cm:now-cm-event-spring` | 공통 기반 | now-cm | `projects/now-cm/` |
| `:now-cm:now-cm-gen` | 소스 생성기 | now-cm | `projects/now-cm/` |
| `:now-cm:now-cm-graphql` | 공통 기반 | now-cm | `projects/now-cm/` |
| `:now-cm:now-cm-graphql-controller` | 공통 기반 | now-cm | `projects/now-cm/` |
| `:now-cm:now-cm-graphql-service` | 공통 기반 | now-cm | `projects/now-cm/` |
| `:now-cm:now-cm-http-service` | 공통 기반 | now-cm | `projects/now-cm/` |
| `:now-cm:now-cm-multi-tenant` | 공통 기반 | now-cm | `projects/now-cm/` |
| `:now-cm:now-cm-passwd` | 인증 및 인가 | now-cm | `projects/now-cm/` |
| `:now-cm:now-cm-repository` | 공통 기반 | now-cm | `projects/now-cm/` |
| `:now-cm:now-cm-restclient-service` | REST 및 외부 연동 | now-cm | `projects/now-cm/` |
| `:now-cm:now-cm-security-cert-bc` | 인증 및 인가 | now-cm | `projects/now-cm/` |
| `:now-cm:now-cm-service` | 공통 기반 | now-cm | `projects/now-cm/` |
| `:now-cm:now-cm-sns` | REST 및 외부 연동 | now-cm | `projects/now-cm/` |
| `:now-cm:now-cm-token` | 공통 기반 | now-cm | `projects/now-cm/` |
| `:now-cm:now-cm-token-jwt` | 인증 및 인가 | now-cm | `projects/now-cm/` |
| `:now-cm:now-cm-validator` | 공통 유틸리티 | now-cm | `projects/now-cm/` |
| `:now-cm:now-cm-web` | 공통 기반 | now-cm | `projects/now-cm/` |
| `:now-cm:now-cm-web-http-client` | 공통 기반 | now-cm | `projects/now-cm/` |
| `:now-cm:now-cm-webmvc` | 공통 기반 | now-cm | `projects/now-cm/` |
| `:now-cm:now-cm-webmvc-boot` | 공통 기반 | now-cm | `projects/now-cm/` |
| `:now-cm:now-cm-webmvc-upload` | 공통 기반 | now-cm | `projects/now-cm/` |
| `:now-cm:now-cm-webui` | WebUI | now-cm | `projects/now-cm/` |
| `:now-cms:now-cms-cmm` | 도메인 계약 | now-cms | `projects/now-cms/` |
| `:now-cms:now-cms-graphql-service` | 도메인 계약 | now-cms | `projects/now-cms/` |
| `:now-cms:now-cms-graphql-service-default` | 도메인 업무 구현 | now-cms | `projects/now-cms/` |
| `:now-cms:now-cms-graphql-service-default-controller` | API 진입점 | now-cms | `projects/now-cms/` |
| `:now-cms:now-cms-inter` | 도메인 계약 | now-cms | `projects/now-cms/` |
| `:now-cms:now-cms-inter-default` | 도메인 업무 구현 | now-cms | `projects/now-cms/` |
| `:now-cms:now-cms-persistence` | 도메인 계약 | now-cms | `projects/now-cms/` |
| `:now-cms:now-cms-persistence-jpa` | Persistence 구현 | now-cms | `projects/now-cms/` |
| `:now-cms:now-cms-service` | 도메인 계약 | now-cms | `projects/now-cms/` |
| `:now-cms:now-cms-service-default` | 도메인 업무 구현 | now-cms | `projects/now-cms/` |
| `:now-cms:now-cms-webmvc` | WebMVC 조립 | now-cms | `projects/now-cms/` |
| `:now-corp:now-corp-cmm` | 도메인 계약 | now-corp | `projects/now-corp/` |
| `:now-corp:now-corp-graphql-service` | 도메인 계약 | now-corp | `projects/now-corp/` |
| `:now-corp:now-corp-graphql-service-default` | 도메인 업무 구현 | now-corp | `projects/now-corp/` |
| `:now-corp:now-corp-graphql-service-default-controller` | API 진입점 | now-corp | `projects/now-corp/` |
| `:now-corp:now-corp-inter` | 도메인 계약 | now-corp | `projects/now-corp/` |
| `:now-corp:now-corp-inter-default` | 도메인 업무 구현 | now-corp | `projects/now-corp/` |
| `:now-corp:now-corp-persistence` | 도메인 계약 | now-corp | `projects/now-corp/` |
| `:now-corp:now-corp-persistence-jpa` | Persistence 구현 | now-corp | `projects/now-corp/` |
| `:now-corp:now-corp-persistence-jpa-entity` | Persistence 구현 | now-corp | `projects/now-corp/` |
| `:now-corp:now-corp-persistence-jpa-entity-schema` | Persistence 구현 | now-corp | `projects/now-corp/` |
| `:now-corp:now-corp-service` | 도메인 계약 | now-corp | `projects/now-corp/` |
| `:now-corp:now-corp-service-default` | 도메인 업무 구현 | now-corp | `projects/now-corp/` |
| `:now-corp:now-corp-webmvc` | WebMVC 조립 | now-corp | `projects/now-corp/` |
| `:now-ct:now-ct-cmm` | 도메인 계약 | now-ct | `projects/now-ct/` |
| `:now-ct:now-ct-graphql-service` | 도메인 계약 | now-ct | `projects/now-ct/` |
| `:now-ct:now-ct-graphql-service-default` | 도메인 업무 구현 | now-ct | `projects/now-ct/` |
| `:now-ct:now-ct-graphql-service-default-controller` | API 진입점 | now-ct | `projects/now-ct/` |
| `:now-ct:now-ct-inter` | 도메인 계약 | now-ct | `projects/now-ct/` |
| `:now-ct:now-ct-inter-default` | 도메인 업무 구현 | now-ct | `projects/now-ct/` |
| `:now-ct:now-ct-persistence` | 도메인 계약 | now-ct | `projects/now-ct/` |
| `:now-ct:now-ct-persistence-jpa` | Persistence 구현 | now-ct | `projects/now-ct/` |
| `:now-ct:now-ct-persistence-jpa-entity` | Persistence 구현 | now-ct | `projects/now-ct/` |
| `:now-ct:now-ct-persistence-jpa-entity-schema` | Persistence 구현 | now-ct | `projects/now-ct/` |
| `:now-ct:now-ct-service` | 도메인 계약 | now-ct | `projects/now-ct/` |
| `:now-ct:now-ct-service-default` | 도메인 업무 구현 | now-ct | `projects/now-ct/` |
| `:now-ct:now-ct-webmvc` | WebMVC 조립 | now-ct | `projects/now-ct/` |
| `:now-hr:now-hr-cmm` | 도메인 계약 | now-hr | `projects/now-hr/` |
| `:now-hr:now-hr-graphql-service` | 도메인 계약 | now-hr | `projects/now-hr/` |
| `:now-hr:now-hr-graphql-service-default` | 도메인 업무 구현 | now-hr | `projects/now-hr/` |
| `:now-hr:now-hr-graphql-service-default-controller` | API 진입점 | now-hr | `projects/now-hr/` |
| `:now-hr:now-hr-inter` | 도메인 계약 | now-hr | `projects/now-hr/` |
| `:now-hr:now-hr-inter-default` | 도메인 업무 구현 | now-hr | `projects/now-hr/` |
| `:now-hr:now-hr-persistence` | 도메인 계약 | now-hr | `projects/now-hr/` |
| `:now-hr:now-hr-persistence-jpa` | Persistence 구현 | now-hr | `projects/now-hr/` |
| `:now-hr:now-hr-service` | 도메인 계약 | now-hr | `projects/now-hr/` |
| `:now-hr:now-hr-service-default` | 도메인 업무 구현 | now-hr | `projects/now-hr/` |
| `:now-hr:now-hr-webmvc` | WebMVC 조립 | now-hr | `projects/now-hr/` |
| `:now-inter:common` | 공통 계약 | now-inter | `projects/now-inter/` |
| `:now-inter:common-impl` | 공통 구현 | now-inter | `projects/now-inter/` |
| `:now-inter:security-impl` | 인증·인가 | now-inter | `projects/now-inter/` |
| `:now-inter:web-admin-impl` | 관리 화면 | now-inter | `projects/now-inter/` |
| `:now-inter:web-common` | 웹 계약 | now-inter | `projects/now-inter/` |
| `:now-inter:web-common-impl` | 웹 구현 | now-inter | `projects/now-inter/` |
| `:now-login:now-login-cmm` | 도메인 계약 | now-login | `projects/now-login/` |
| `:now-login:now-login-graphql-service` | 도메인 계약 | now-login | `projects/now-login/` |
| `:now-login:now-login-graphql-service-default` | 도메인 업무 구현 | now-login | `projects/now-login/` |
| `:now-login:now-login-graphql-service-default-controller` | API 진입점 | now-login | `projects/now-login/` |
| `:now-login:now-login-inter` | 도메인 계약 | now-login | `projects/now-login/` |
| `:now-login:now-login-inter-default` | 도메인 업무 구현 | now-login | `projects/now-login/` |
| `:now-login:now-login-persistence` | 도메인 계약 | now-login | `projects/now-login/` |
| `:now-login:now-login-persistence-jpa` | Persistence 구현 | now-login | `projects/now-login/` |
| `:now-login:now-login-persistence-jpa-entity` | Persistence 구현 | now-login | `projects/now-login/` |
| `:now-login:now-login-persistence-jpa-entity-schema` | Persistence 구현 | now-login | `projects/now-login/` |
| `:now-login:now-login-service` | 도메인 계약 | now-login | `projects/now-login/` |
| `:now-login:now-login-service-default` | 도메인 업무 구현 | now-login | `projects/now-login/` |
| `:now-login:now-login-webmvc` | WebMVC 조립 | now-login | `projects/now-login/` |
| `:now-mvc-server:now-admin-mvc-server` | 실행 서버 | now-mvc-server | `projects/now-mvc-server/` |
| `:now-share:now-share-cmm` | 도메인 계약 | now-share | `projects/now-share/` |
| `:now-share:now-share-graphql-service` | 도메인 계약 | now-share | `projects/now-share/` |
| `:now-share:now-share-graphql-service-default` | 도메인 업무 구현 | now-share | `projects/now-share/` |
| `:now-share:now-share-graphql-service-default-controller` | API 진입점 | now-share | `projects/now-share/` |
| `:now-share:now-share-inter` | 도메인 계약 | now-share | `projects/now-share/` |
| `:now-share:now-share-inter-default` | 도메인 업무 구현 | now-share | `projects/now-share/` |
| `:now-share:now-share-persistence` | 도메인 계약 | now-share | `projects/now-share/` |
| `:now-share:now-share-persistence-jpa` | Persistence 구현 | now-share | `projects/now-share/` |
| `:now-share:now-share-service` | 도메인 계약 | now-share | `projects/now-share/` |
| `:now-share:now-share-service-default` | 도메인 업무 구현 | now-share | `projects/now-share/` |
| `:now-share:now-share-webmvc` | WebMVC 조립 | now-share | `projects/now-share/` |

## 4. 프로젝트별 평가 진행 현황

구조적 상위 프로젝트와 루트의 조립·의존성은 Stage 02에서 검토한다. 명시적 모듈의 개별 평가 상태는 다음과 같다.

| Gradle 프로젝트 | 03 품질 | 04 보안 | 05 테스트·운영 | 06 AI 적합성 | 종합 상태 |
|---|---|---|---|---|---|
| `:` | N/A | N/A | N/A | N/A | N/A |
| `:now-am` | N/A | N/A | N/A | N/A | N/A |
| `:now-cm` | N/A | N/A | N/A | N/A | N/A |
| `:now-cms` | N/A | N/A | N/A | N/A | N/A |
| `:now-corp` | N/A | N/A | N/A | N/A | N/A |
| `:now-ct` | N/A | N/A | N/A | N/A | N/A |
| `:now-hr` | N/A | N/A | N/A | N/A | N/A |
| `:now-inter` | N/A | N/A | N/A | N/A | N/A |
| `:now-login` | N/A | N/A | N/A | N/A | N/A |
| `:now-mvc-server` | N/A | N/A | N/A | N/A | N/A |
| `:now-share` | N/A | N/A | N/A | N/A | N/A |
| `:now-am:now-am-cmm` | COMPLETED | PARTIAL | PARTIAL | COMPLETED | PARTIAL |
| `:now-am:now-am-graphql-service` | COMPLETED | PARTIAL | PARTIAL | COMPLETED | PARTIAL |
| `:now-am:now-am-graphql-service-default` | COMPLETED | PARTIAL | PARTIAL | COMPLETED | PARTIAL |
| `:now-am:now-am-graphql-service-default-controller` | COMPLETED | PARTIAL | PARTIAL | COMPLETED | PARTIAL |
| `:now-am:now-am-inter` | COMPLETED | PARTIAL | PARTIAL | COMPLETED | PARTIAL |
| `:now-am:now-am-inter-default` | COMPLETED | PARTIAL | PARTIAL | COMPLETED | PARTIAL |
| `:now-am:now-am-persistence` | COMPLETED | PARTIAL | PARTIAL | COMPLETED | PARTIAL |
| `:now-am:now-am-persistence-jpa` | COMPLETED | PARTIAL | PARTIAL | COMPLETED | PARTIAL |
| `:now-am:now-am-service` | COMPLETED | PARTIAL | PARTIAL | COMPLETED | PARTIAL |
| `:now-am:now-am-service-default` | COMPLETED | PARTIAL | PARTIAL | COMPLETED | PARTIAL |
| `:now-am:now-am-webmvc` | COMPLETED | PARTIAL | PARTIAL | COMPLETED | PARTIAL |
| `:now-cm:now-cm-action` | COMPLETED | N/A | PARTIAL | COMPLETED | PARTIAL |
| `:now-cm:now-cm-cache` | COMPLETED | PARTIAL | PARTIAL | COMPLETED | PARTIAL |
| `:now-cm:now-cm-client` | COMPLETED | PARTIAL | PARTIAL | COMPLETED | PARTIAL |
| `:now-cm:now-cm-cmm` | COMPLETED | N/A | PARTIAL | COMPLETED | PARTIAL |
| `:now-cm:now-cm-crypto` | COMPLETED | PARTIAL | PARTIAL | COMPLETED | PARTIAL |
| `:now-cm:now-cm-crypto-bc` | COMPLETED | PARTIAL | PARTIAL | COMPLETED | PARTIAL |
| `:now-cm:now-cm-crypto-jasypt` | COMPLETED | PARTIAL | PARTIAL | COMPLETED | PARTIAL |
| `:now-cm:now-cm-data` | COMPLETED | COMPLETED | PARTIAL | COMPLETED | PARTIAL |
| `:now-cm:now-cm-data-jpa` | COMPLETED | PARTIAL | PARTIAL | COMPLETED | PARTIAL |
| `:now-cm:now-cm-event` | COMPLETED | PARTIAL | PARTIAL | COMPLETED | PARTIAL |
| `:now-cm:now-cm-event-spring` | COMPLETED | PARTIAL | PARTIAL | COMPLETED | PARTIAL |
| `:now-cm:now-cm-gen` | COMPLETED | N/A | PARTIAL | COMPLETED | PARTIAL |
| `:now-cm:now-cm-graphql` | COMPLETED | PARTIAL | PARTIAL | COMPLETED | PARTIAL |
| `:now-cm:now-cm-graphql-controller` | COMPLETED | PARTIAL | PARTIAL | COMPLETED | PARTIAL |
| `:now-cm:now-cm-graphql-service` | COMPLETED | N/A | PARTIAL | COMPLETED | PARTIAL |
| `:now-cm:now-cm-http-service` | COMPLETED | N/A | PARTIAL | COMPLETED | PARTIAL |
| `:now-cm:now-cm-multi-tenant` | COMPLETED | PARTIAL | PARTIAL | COMPLETED | PARTIAL |
| `:now-cm:now-cm-passwd` | COMPLETED | COMPLETED | PARTIAL | COMPLETED | PARTIAL |
| `:now-cm:now-cm-repository` | COMPLETED | N/A | PARTIAL | COMPLETED | PARTIAL |
| `:now-cm:now-cm-restclient-service` | COMPLETED | COMPLETED | PARTIAL | COMPLETED | PARTIAL |
| `:now-cm:now-cm-security-cert-bc` | COMPLETED | PARTIAL | PARTIAL | COMPLETED | PARTIAL |
| `:now-cm:now-cm-service` | COMPLETED | PARTIAL | PARTIAL | COMPLETED | PARTIAL |
| `:now-cm:now-cm-sns` | COMPLETED | PARTIAL | PARTIAL | COMPLETED | PARTIAL |
| `:now-cm:now-cm-token` | COMPLETED | N/A | PARTIAL | COMPLETED | PARTIAL |
| `:now-cm:now-cm-token-jwt` | COMPLETED | PARTIAL | PARTIAL | COMPLETED | PARTIAL |
| `:now-cm:now-cm-validator` | COMPLETED | N/A | PARTIAL | COMPLETED | PARTIAL |
| `:now-cm:now-cm-web` | COMPLETED | PARTIAL | PARTIAL | COMPLETED | PARTIAL |
| `:now-cm:now-cm-web-http-client` | COMPLETED | PARTIAL | PARTIAL | COMPLETED | PARTIAL |
| `:now-cm:now-cm-webmvc` | COMPLETED | PARTIAL | PARTIAL | COMPLETED | PARTIAL |
| `:now-cm:now-cm-webmvc-boot` | COMPLETED | PARTIAL | PARTIAL | COMPLETED | PARTIAL |
| `:now-cm:now-cm-webmvc-upload` | COMPLETED | PARTIAL | PARTIAL | COMPLETED | PARTIAL |
| `:now-cm:now-cm-webui` | COMPLETED | PARTIAL | PARTIAL | COMPLETED | PARTIAL |
| `:now-cms:now-cms-cmm` | PENDING | PENDING | PENDING | PENDING | PENDING |
| `:now-cms:now-cms-graphql-service` | PENDING | PENDING | PENDING | PENDING | PENDING |
| `:now-cms:now-cms-graphql-service-default` | PENDING | PENDING | PENDING | PENDING | PENDING |
| `:now-cms:now-cms-graphql-service-default-controller` | PENDING | PENDING | PENDING | PENDING | PENDING |
| `:now-cms:now-cms-inter` | PENDING | PENDING | PENDING | PENDING | PENDING |
| `:now-cms:now-cms-inter-default` | PENDING | PENDING | PENDING | PENDING | PENDING |
| `:now-cms:now-cms-persistence` | PENDING | PENDING | PENDING | PENDING | PENDING |
| `:now-cms:now-cms-persistence-jpa` | PENDING | PENDING | PENDING | PENDING | PENDING |
| `:now-cms:now-cms-service` | PENDING | PENDING | PENDING | PENDING | PENDING |
| `:now-cms:now-cms-service-default` | PENDING | PENDING | PENDING | PENDING | PENDING |
| `:now-cms:now-cms-webmvc` | PENDING | PENDING | PENDING | PENDING | PENDING |
| `:now-corp:now-corp-cmm` | PENDING | PENDING | PENDING | PENDING | PENDING |
| `:now-corp:now-corp-graphql-service` | PENDING | PENDING | PENDING | PENDING | PENDING |
| `:now-corp:now-corp-graphql-service-default` | PENDING | PENDING | PENDING | PENDING | PENDING |
| `:now-corp:now-corp-graphql-service-default-controller` | PENDING | PENDING | PENDING | PENDING | PENDING |
| `:now-corp:now-corp-inter` | PENDING | PENDING | PENDING | PENDING | PENDING |
| `:now-corp:now-corp-inter-default` | PENDING | PENDING | PENDING | PENDING | PENDING |
| `:now-corp:now-corp-persistence` | PENDING | PENDING | PENDING | PENDING | PENDING |
| `:now-corp:now-corp-persistence-jpa` | PENDING | PENDING | PENDING | PENDING | PENDING |
| `:now-corp:now-corp-persistence-jpa-entity` | PENDING | PENDING | PENDING | PENDING | PENDING |
| `:now-corp:now-corp-persistence-jpa-entity-schema` | PENDING | PENDING | PENDING | PENDING | PENDING |
| `:now-corp:now-corp-service` | PENDING | PENDING | PENDING | PENDING | PENDING |
| `:now-corp:now-corp-service-default` | PENDING | PENDING | PENDING | PENDING | PENDING |
| `:now-corp:now-corp-webmvc` | PENDING | PENDING | PENDING | PENDING | PENDING |
| `:now-ct:now-ct-cmm` | PENDING | PENDING | PENDING | PENDING | PENDING |
| `:now-ct:now-ct-graphql-service` | PENDING | PENDING | PENDING | PENDING | PENDING |
| `:now-ct:now-ct-graphql-service-default` | PENDING | PENDING | PENDING | PENDING | PENDING |
| `:now-ct:now-ct-graphql-service-default-controller` | PENDING | PENDING | PENDING | PENDING | PENDING |
| `:now-ct:now-ct-inter` | PENDING | PENDING | PENDING | PENDING | PENDING |
| `:now-ct:now-ct-inter-default` | PENDING | PENDING | PENDING | PENDING | PENDING |
| `:now-ct:now-ct-persistence` | PENDING | PENDING | PENDING | PENDING | PENDING |
| `:now-ct:now-ct-persistence-jpa` | PENDING | PENDING | PENDING | PENDING | PENDING |
| `:now-ct:now-ct-persistence-jpa-entity` | PENDING | PENDING | PENDING | PENDING | PENDING |
| `:now-ct:now-ct-persistence-jpa-entity-schema` | PENDING | PENDING | PENDING | PENDING | PENDING |
| `:now-ct:now-ct-service` | PENDING | PENDING | PENDING | PENDING | PENDING |
| `:now-ct:now-ct-service-default` | PENDING | PENDING | PENDING | PENDING | PENDING |
| `:now-ct:now-ct-webmvc` | PENDING | PENDING | PENDING | PENDING | PENDING |
| `:now-hr:now-hr-cmm` | COMPLETED | PARTIAL | PARTIAL | COMPLETED | PARTIAL |
| `:now-hr:now-hr-graphql-service` | COMPLETED | PARTIAL | PARTIAL | COMPLETED | PARTIAL |
| `:now-hr:now-hr-graphql-service-default` | COMPLETED | PARTIAL | PARTIAL | COMPLETED | PARTIAL |
| `:now-hr:now-hr-graphql-service-default-controller` | COMPLETED | PARTIAL | PARTIAL | COMPLETED | PARTIAL |
| `:now-hr:now-hr-inter` | COMPLETED | PARTIAL | PARTIAL | COMPLETED | PARTIAL |
| `:now-hr:now-hr-inter-default` | COMPLETED | PARTIAL | PARTIAL | COMPLETED | PARTIAL |
| `:now-hr:now-hr-persistence` | COMPLETED | PARTIAL | PARTIAL | COMPLETED | PARTIAL |
| `:now-hr:now-hr-persistence-jpa` | COMPLETED | PARTIAL | PARTIAL | COMPLETED | PARTIAL |
| `:now-hr:now-hr-service` | COMPLETED | PARTIAL | PARTIAL | COMPLETED | PARTIAL |
| `:now-hr:now-hr-service-default` | COMPLETED | PARTIAL | PARTIAL | COMPLETED | PARTIAL |
| `:now-hr:now-hr-webmvc` | COMPLETED | PARTIAL | PARTIAL | COMPLETED | PARTIAL |
| `:now-inter:common` | COMPLETED | PENDING | PENDING | PENDING | PARTIAL |
| `:now-inter:common-impl` | COMPLETED | PENDING | PENDING | PENDING | PARTIAL |
| `:now-inter:security-impl` | COMPLETED | PENDING | PENDING | PENDING | PARTIAL |
| `:now-inter:web-admin-impl` | COMPLETED | PENDING | PENDING | PENDING | PARTIAL |
| `:now-inter:web-common` | COMPLETED | PENDING | PENDING | PENDING | PARTIAL |
| `:now-inter:web-common-impl` | COMPLETED | PENDING | PENDING | PENDING | PARTIAL |
| `:now-login:now-login-cmm` | PENDING | PENDING | PENDING | PENDING | PENDING |
| `:now-login:now-login-graphql-service` | PENDING | PENDING | PENDING | PENDING | PENDING |
| `:now-login:now-login-graphql-service-default` | PENDING | PENDING | PENDING | PENDING | PENDING |
| `:now-login:now-login-graphql-service-default-controller` | PENDING | PENDING | PENDING | PENDING | PENDING |
| `:now-login:now-login-inter` | PENDING | PENDING | PENDING | PENDING | PENDING |
| `:now-login:now-login-inter-default` | PENDING | PENDING | PENDING | PENDING | PENDING |
| `:now-login:now-login-persistence` | PENDING | PENDING | PENDING | PENDING | PENDING |
| `:now-login:now-login-persistence-jpa` | PENDING | PENDING | PENDING | PENDING | PENDING |
| `:now-login:now-login-persistence-jpa-entity` | PENDING | PENDING | PENDING | PENDING | PENDING |
| `:now-login:now-login-persistence-jpa-entity-schema` | PENDING | PENDING | PENDING | PENDING | PENDING |
| `:now-login:now-login-service` | PENDING | PENDING | PENDING | PENDING | PENDING |
| `:now-login:now-login-service-default` | PENDING | PENDING | PENDING | PENDING | PENDING |
| `:now-login:now-login-webmvc` | PENDING | PENDING | PENDING | PENDING | PENDING |
| `:now-mvc-server:now-admin-mvc-server` | PENDING | PENDING | PENDING | PENDING | PENDING |
| `:now-share:now-share-cmm` | COMPLETED | PARTIAL | PARTIAL | COMPLETED | PARTIAL |
| `:now-share:now-share-graphql-service` | COMPLETED | PARTIAL | PARTIAL | COMPLETED | PARTIAL |
| `:now-share:now-share-graphql-service-default` | COMPLETED | PARTIAL | PARTIAL | COMPLETED | PARTIAL |
| `:now-share:now-share-graphql-service-default-controller` | COMPLETED | PARTIAL | PARTIAL | COMPLETED | PARTIAL |
| `:now-share:now-share-inter` | COMPLETED | PARTIAL | PARTIAL | COMPLETED | PARTIAL |
| `:now-share:now-share-inter-default` | COMPLETED | PARTIAL | PARTIAL | COMPLETED | PARTIAL |
| `:now-share:now-share-persistence` | COMPLETED | PARTIAL | PARTIAL | COMPLETED | PARTIAL |
| `:now-share:now-share-persistence-jpa` | COMPLETED | PARTIAL | PARTIAL | COMPLETED | PARTIAL |
| `:now-share:now-share-service` | COMPLETED | PARTIAL | PARTIAL | COMPLETED | PARTIAL |
| `:now-share:now-share-service-default` | COMPLETED | PARTIAL | PARTIAL | COMPLETED | PARTIAL |
| `:now-share:now-share-webmvc` | COMPLETED | PARTIAL | PARTIAL | COMPLETED | PARTIAL |

now-inter의 03 개별 평가는 [공통 프로젝트 품질](shared/03-project-quality.md)에 수록했다. 공통 경계 검토와 개별 프로젝트의 04~06 심층 평가 상태는 별도로 집계한다.

## 5. 주요 발견과 ID 관리

| 발견 ID | 원인 | 제목 | 심각도 | 복제 위험 | 우선순위 | 해결 상태 | 보고서 |
|---|---|---|---|---|---|---|---|
| F-01-001 | 루트 빌드 | 게시 자격증명 속성의 저장 위치 | Medium (잠재) | R0 | P1 | PARTIAL | [구조 조사 보고서](01-project-discovery.md) |
| F-01-002 | 모듈 구조 문서 | 필수 모듈 설명과 실제 조립 방식의 차이 | Medium | R3 | P1 | PARTIAL | [구조 조사 보고서](01-project-discovery.md) |
| F-01-003 | 저장소 운영 | 빌드 절차는 문서화됐고 CI·배포 증거는 부족 | Medium (검증 공백) | R0 | P2 | PARTIAL | [구조 조사 보고서](01-project-discovery.md) |
| F-01-004 | FLM·Sync 설계 | DBML·GraphQL 스키마와 구현 범위 | Low (검증 공백) | R2 | P3 | RECHECK | [구조 조사 보고서](01-project-discovery.md) |
| F-02-001 | now-inter/common·common-impl | 공개 계약의 전이 의존 범위 | Medium | R3 | P2 | PARTIAL | [아키텍처·공통 기반 보고서](02-architecture-foundation.md) |
| F-02-002 | 도메인 webmvc·web-common·REST 기반 | 구현이 없는 조립 모듈과 소비 근거 | Low | R2 | P2 | PARTIAL | [아키텍처·공통 기반 보고서](02-architecture-foundation.md) |
| F-02-003 | Corp·CT·Login·Share GraphQL 서비스 | 실행 SDL과 모듈 사본의 내용 차이 | Medium | R3 | P2 | OPEN | [아키텍처·공통 기반 보고서](02-architecture-foundation.md) |
| F-02-004 | 관리 서버·HR 서비스 계약 | Bean 이름 설정으로 교체할 수 있는 범위 | Medium | R3 | P2 | OPEN | [아키텍처·공통 기반 보고서](02-architecture-foundation.md) |
| F-02-005 | 관리 서버 JpaConfig·프로필 | 테넌트 선택 경로와 Hibernate 설정의 불일치 | Medium (잠재) | R2 | P2 | PARTIAL | [아키텍처·공통 기반 보고서](02-architecture-foundation.md) |
| F-02-006 | CMS 및 비예외 도메인 모델 | compOid의 전달과 DB 조건을 구분할 필요 | Medium (잠재) | R3 | P2 | RECHECK | [아키텍처·공통 기반 보고서](02-architecture-foundation.md) |
| F-02-007 | 루트 및 소비 모듈의 Gradle 설정 | 플랫폼 BOM과 개별 버전 지정의 병행 | Medium | R2 | P2 | OPEN | [아키텍처·공통 기반 보고서](02-architecture-foundation.md) |
| F-02-008 | 서버 GraphQL 및 스키마 엔티티 모듈 | 공개 계약의 하위 호환성 검증 범위 | Medium | R2 | P2 | PARTIAL | [아키텍처·공통 기반 보고서](02-architecture-foundation.md) |
| F-02-009 | now-cm-gen | 생성 테스트의 Gradle 격리 및 경로 검증 | Medium (잔여 검증) | R3 | P2 | PARTIAL | [아키텍처·공통 기반 보고서](02-architecture-foundation.md) |
| F-03-002 | now-cm-data | 일괄 교체와 단건 추가의 중복 키 정책 차이 (기존 DATA-01) | Medium | R2 | P2 | OPEN | [03 품질](projects/now-cm/03-project-quality.md) |
| F-04-001 | now-cm-passwd·관리 서버 | 비밀번호 신규 저장에 레거시 인코더가 기본 선택됨 | High | R3 | P1 | OPEN | [04 보안·무결성](projects/now-cm/04-security-integrity.md) |
| F-04-003 | 공통 보안·관리 서버 | 최종 HTTP 접근 정책의 요청 단위 검증 필요 | High (잠재) | R3 | P1 | RECHECK | [보안·무결성](shared/04-security-integrity.md) |
| F-04-018 | 관리 서버 JpaConfig | 기본 스키마 조회용 연결의 명시적 반납 누락 | Low | R2 | P3 | OPEN | [보안·무결성](shared/04-security-integrity.md) |
| F-05-002 | now-cm·소비 서버 | 풀 수준의 두 스키마 전환 확인, 사용자·회사 인가 통합 검증 필요 | High (검증 공백) | R3 | P1 | PARTIAL | [05 테스트·운영](projects/now-cm/05-test-operation.md) |
| F-05-014 | now-cm-web-http-client | 테스트 컴파일 클래스패스에 SLF4J API 누락 (기준 커밋 OPEN, 미커밋 수정에서 15건 통과) | Medium | R2 | P1 | OPEN | [05 테스트·운영](projects/now-cm/05-test-operation.md) |
| F-06-001 | now-cm-gen | 생성 템플릿의 주입 이름이 Java 규칙과 다름 | Medium | R4 | P1 | OPEN | [06 AI 기준](projects/now-cm/06-ai-reference.md) |
| F-06-002 | 루트 도메인 지도 | 도메인 자료와 용어집 링크 정상화 | 기존 발견 | — | — | RESOLVED | [AI 기준](shared/06-ai-reference.md) |
| F-06-004 | todaygit 명령 문서 | 통합 승인 규칙과 명령 문서 충돌 해소 | 기존 발견 | — | — | RESOLVED | [AI 기준](shared/06-ai-reference.md) |
| F-06-005 | 공통 검증 체계 | 모듈 테스트는 있으나 merge 시 필수 검증 근거 부족 | High (검증 공백) | R3 | P1 | PARTIAL | [06 AI 기준](projects/now-cm/06-ai-reference.md) |
| F-03-003 | now-share-inter-default | 기본 TTL의 공유 캐시 쓰기가 저장 전에 종료 | Medium | R3 | P1 | OPEN | [03 프로젝트 품질](projects/now-share/03-project-quality.md) |
| F-03-004 | now-share-service-default | 그룹 목록 무효화 설명과 실제 처리 불일치 | Low | R2 | P2 | OPEN | [03 프로젝트 품질](projects/now-share/03-project-quality.md) |
| F-04-019 | now-share-service-default | 롤백 이력에 원본 체크섬과 요청 식별자 복사 | High | R2 | P1 | OPEN | [04 보안·무결성](projects/now-share/04-security-integrity.md) |
| F-04-020 | now-share-persistence-jpa | 동일 대상의 버전 조회와 이력 저장 사이 경쟁 | Medium (잠재) | R2 | P1 | RECHECK | [04 보안·무결성](projects/now-share/04-security-integrity.md) |
| F-05-015 | now-share-persistence-jpa | 동시 채번 테스트가 허용할 성공·충돌 결과를 단언하지 않음 | Medium (검증 공백) | R2 | P1 | OPEN | [05 테스트·운영](projects/now-share/05-test-operation.md) |
| F-03-005 | now-hr-service-default | 가입 시각 지정·종료 생략 시 소속 등록 실패 | Medium | R2 | P1 | RESOLVED | [03 프로젝트 품질](projects/now-hr/03-project-quality.md#hr07) |
| F-03-006 | now-hr-graphql-service-default-controller | 사용자 하위 목록에서 상태별 조회 조건 혼용 | Medium | R3 | P1 | RESOLVED | [03 프로젝트 품질](projects/now-hr/03-project-quality.md#hr07) |
| F-04-013 | now-hr-persistence-jpa | DBML과 엔티티 유일 키 차이 | Medium | R3 | P1 | PARTIAL | [04 보안·무결성](projects/now-hr/04-security-integrity.md#hr253) |
| F-04-014 | now-hr·now-am·공통 변경 처리 | HR 등록자 보존 확인, 그룹 처리자 출처와 AM 등록자 재대입 검증 필요 | Medium | R3 | P2 | PARTIAL | [04 보안·무결성](projects/now-hr/04-security-integrity.md#hr253) · [AM](projects/now-am/04-security-integrity.md) |
| F-04-016 | now-hr-service-default | 커밋 후 이력 실패 복구 미확인 | Medium | R3 | P2 | PARTIAL | [04 보안·무결성](projects/now-hr/04-security-integrity.md#hr250) |
| F-04-021 | now-hr-service-default | 대표 부서 수정 시 사용자·부서 자격 검사 누락 | High | R2 | P1 | RESOLVED | [04 보안·무결성](projects/now-hr/04-security-integrity.md#hr07) |
| F-04-022 | now-hr·관리 서버 | 소속 필수 이력과 의도적 미등록의 보장 범위 확인 필요 | Medium (잠재) | R2 | P2 | RESOLVED | [04 보안·무결성](projects/now-hr/04-security-integrity.md#hr07) |
| F-04-023 | now-hr-service-default | 그룹 일반 수정에서 대표 부서 상태 변경 제약 누락 | High | R2 | P1 | RESOLVED | [04 보안·무결성](projects/now-hr/04-security-integrity.md#hr252) |
| F-04-024 | 공통 트리·now-hr·now-am | 일반 수정의 부모 검증과 경로 일관성 보장 부족 | High | R3 | P1 | PARTIAL | [HR 해결](projects/now-hr/04-security-integrity.md#hr252) · [AM 미해결](projects/now-am/04-security-integrity.md#am-review2) |
| F-04-025 | now-hr-service-default | 그룹 신규 등록 시 부모·자식 유형 일치 검증 누락 | High | R2 | P1 | PARTIAL | [04 보안·무결성](projects/now-hr/04-security-integrity.md#hr253) |
| F-05-003 | now-hr·now-am | HR 기간 오류 단언 보완, AM 빈 테스트와 무효화 대역 보완 필요 | Medium | R3 | P1 | PARTIAL | [05 테스트·운영](projects/now-hr/05-test-operation.md#hr07) · [AM](projects/now-am/05-test-operation.md) |
| F-05-016 | now-hr-service-default·persistence-jpa | groupList 모의 테스트가 JPA 연관 경로 불일치를 검출하지 못함 | Medium | R2 | P1 | RESOLVED | [05 테스트·운영](projects/now-hr/05-test-operation.md#hr07) |
| F-06-008 | now-cm-gen HR 입력 | orgYn·syncYn의 null 허용 선언과 현행 모델 차이 | Low | R2 | P2 | RESOLVED | [06 AI 기준 적합성](projects/now-hr/06-ai-reference.md#hr07) |
| F-06-009 | now-cm-gen | JPA 어댑터 생성 시 등록자 수정 코드 재도입 | Medium | R4 | P1 | PARTIAL | [06 AI 기준 적합성](projects/now-hr/06-ai-reference.md#hr253) |
| F-03-007 | now-am 요구사항 | 역할 매핑의 기간·사용 여부와 현행 계약 차이 | Medium | R2 | P1 | OPEN | [프로젝트 품질](projects/now-am/03-project-quality.md) |
| F-03-008 | now-am-service-default | 역할 대상 기간 한쪽 수정 시 반대쪽 기본값 대입 | High (잠재) | R2 | P1 | RECHECK | [프로젝트 품질](projects/now-am/03-project-quality.md) |
| F-04-002 | AM·공통 Aspect | 일반 미등록 거절 및 GraphQL 전용 역할 검사 확인 | Medium | R3 | P2 | PARTIAL | [보안·데이터 무결성](projects/now-am/04-security-integrity.md) |
| F-04-005 | AM·세션 | 쓰기·삭제 키 일치, 세션 및 다중 노드 갱신 미확인 | Medium | R2 | P2 | PARTIAL | [보안·데이터 무결성](projects/now-am/04-security-integrity.md) |
| F-04-026 | now-am-persistence-jpa | 직접 부여 기간 등록 누락과 시작 시각 수정 누락 | High | R2 | P1 | OPEN | [보안·데이터 무결성](projects/now-am/04-security-integrity.md) |
| F-04-027 | now-am 서비스·JPA | 조건 소속 변경 시 양쪽 조건 수 재집계 누락 | High (잠재) | R2 | P1 | OPEN | [보안·데이터 무결성](projects/now-am/04-security-integrity.md) |
| F-04-028 | now-am-service-default | 권한 조건 등록·삭제 이벤트 이중 발행과 수정 발행 누락 | Medium | R3 | P1 | OPEN | [보안·데이터 무결성](projects/now-am/04-security-integrity.md) |
| F-05-004 | now-am-persistence-jpa 등 | 대상·기간 인덱스 선언 차이, 운영 DDL·계획 미확인 | Medium (잠재) | R3 | P2 | RECHECK | [테스트·성능·빌드·운영](projects/now-am/05-test-operation.md) |
| F-05-017 | now-am-inter-default·persistence-jpa | 계산 결과 대역이 직접 부여 저장·SQL 오류를 검출하지 못함 | Medium (검증 공백) | R3 | P1 | OPEN | [테스트·성능·빌드·운영](projects/now-am/05-test-operation.md) |
| F-03-009 | now-am-service-default | 퍼미션 구성 유지 시 별도 입력 코드가 저장됨 | Medium | R2 | P1 | OPEN | [AM 03 재평가](projects/now-am/03-project-quality.md#am-review2) |
| F-04-029 | now-am-service-default·persistence-jpa | 리소스 일반 수정과 전용 처리의 상태 전파 불일치 | High (잠재) | R3 | P1 | OPEN | [AM 04 재평가](projects/now-am/04-security-integrity.md#am-review2) |
| F-04-030 | now-am-service-default | 동일 퍼미션 조합 재저장 시 기존 연결 재등록 | Medium | R2 | P1 | OPEN | [AM 04 재평가](projects/now-am/04-security-integrity.md#am-review2) |
| F-04-031 | 공통 트리·AM JPA | 루트 부모 저장값과 순번 갱신 조건 차이 | Medium (잠재) | R3 | P1 | RECHECK | [AM 04 재평가](projects/now-am/04-security-integrity.md#am-review2) |
| F-04-032 | AM 서비스·공통 트리 | 메뉴 연결·동일 부모 재정렬 후 캐시 갱신 경로 미확인 | Medium | R2 | P2 | RECHECK | [AM 04 재평가](projects/now-am/04-security-integrity.md#am-review2) |
| F-05-018 | now-am-service-default | 리소스·퍼미션 해시 리스너의 테스트 전제와 구현 불일치 | Medium (검증 공백) | R2 | P1 | OPEN | [AM 05 재평가](projects/now-am/05-test-operation.md#am-review2) |
| F-06-010 | now-cm-gen AM 입력 | 리소스 생성 예제의 일반형 선택과 현행 트리형 계약 불일치 | Medium | R3 | P1 | OPEN | [AM 06 재평가](projects/now-am/06-ai-reference.md#am-review2) |

| Stage | 마지막 번호 | 이번 회차 발급 |
|---|---|---|
| 01 | 004 (기존 ID 재사용) | 0 |
| 02 | 009 (기존 ID 재사용) | 0 |
| 03 | 009 | 8 |
| 04 | 032 | 14 |
| 05 | 018 | 5 |
| 06 | 010 | 3 |
| 07 | — (기존 발견 종합) | 0 |

## 6. 범위 및 제한

| 대상 | 확인한 범위 | 남은 검증 |
|---|---|---|
| 전체 저장소 | 122개 명시적 모듈, 구조적 상위 10개와 루트, 직접 의존 356쌍 | 동적 클래스패스와 배포 환경 |
| 공통 기반·업무 | 공통 기반 32개, inter 6개, 업무 도메인 7개, 관리 서버 1개 | 실행 시 구현 선택·원격 어댑터 호환 및 스키마 격리 |
| WebUI·생성기 | 리소스, 생성 태그 제외, 전용 생성 태스크와 진입점 | 번들 결과와 실행 시 동작 |
| 검증 환경 | 로컬 JDK 25, Wrapper 설정, H2 프로필, 저장소 내 CI 설정 유무 | DB 격리, 외부 CI·배포 증거, CMS 스케줄러 활성화 |
| now-share | 11개 모듈, 운영 Java 115개, 테스트 Java 17개, 테스트 메서드 선언 64개 | 정적 검토만 실시. 실제 권한·DDL·동시성·성능·배포 미확인 |
| now-hr | 11개 모듈, 운영·테스트 Java 78·37개. [#253 HR 344건과 검증 범위](projects/now-hr/05-test-operation.md#hr253) | 기존 혼합 계층, 정렬 충돌, 생성 결과 검사, 실제 인가·운영 DB·성능 |
| now-am | 11개 모듈, 운영 Java 127개, 테스트 Java 23개, @Test 119개 | 정적 재평가. 과거 XML 20개 별도 확인. 현 커밋 실행, 저장 후 판정, 캐시 갱신, 운영 DDL·프로필과 부하 미확인 |

Stage 01·02는 정적 평가였다. Stage 05에서 Java 214건과 Node 102건이 통과했다. HTTP 클라이언트는 테스트 컴파일 실패, 생성은 미실행이다. shared에서 inter·관리 서버 테스트 43건이 추가 통과했다. 이후 HTTP 클라이언트 의존성이 바뀐 미커밋 작업 트리에서 해당 모듈 15건도 별도 통과했다. H2의 같은 물리 연결에서 A→B→A 데이터 선택과 기본 스키마 복귀를 확인했다. 사용자 소속 회사 인가는 미확인이다. [now-cm 실행 기록](projects/now-cm/05-test-operation.md) · [보안·무결성](shared/04-security-integrity.md) · [테스트·운영](shared/05-test-operation.md)

## 7. 후속 평가 작업

| 순서 | 대상 | 단계 | 선행 조건 | 상태 |
|---|---|---|---|---|
| 1 | 전체·공통 기반 | 02 | 현재 구조 보고서 | COMPLETED |
| 2 | 공통 보안·무결성 | 04 | Stage 01·02 | PARTIAL |
| 3 | 공통 테스트·운영 | 05 | Stage 01 | PARTIAL |
| 4 | 개별 도메인 | 03 | Stage 01·02 | PARTIAL |
| 5 | now-cm | 03~06 | Stage 01·02 | 요청한 순서로 평가 · 단계 상태는 위 표 참조 |
| 6 | now-share | 03~06 | Stage 01·02 및 공통 평가 | PARTIAL |
| 7 | now-hr | 03~06 | 기존 계층에 유형이 섞였는지 확인하고 이동 시 순번 충돌·생성 결과·처리자 출처 검증 | PARTIAL |
| 8 | now-am | 03~06 | 직접 부여 기간·조건 집계, 트리 일반 수정·상태 전파, 해시 재저장, 이벤트·캐시 및 생성 입력 검증 | PARTIAL |
| 9 | all | 07 | shared·now-share·now-hr·now-am 및 기준 커밋 차이 반영 | STALE |

## 8. 평가 이력

| 일자 | 대상 | 단계 | 주요 결과 | 기준 커밋 | 보고서 |
|---|---|---|---|---|---|
| 2026-12-12 | all | 01 | 구조 조사 완료, 이전 발견 4건 재검토 | `e26e1cea5` | [구조 조사 보고서](01-project-discovery.md) |
| 2026-12-12 | all | 02 | A·L·N 각 3/4, 이전 발견 9건 재평가, 신규 0건 | `e26e1cea5` | [아키텍처·공통 기반 보고서](02-architecture-foundation.md) |
| 2026-12-12 | now-cm | 03 | 32개 품질 표본 및 F-03-002 연결 | `e26e1cea5` | [03 품질](projects/now-cm/03-project-quality.md) |
| 2026-12-12 | now-cm | 04 | 기본 인코더·테넌트·데이터 경계 검토 | `e26e1cea5` | [04 보안·무결성](projects/now-cm/04-security-integrity.md) |
| 2026-12-12 | now-cm | 05 | Java 214 + Node 102 통과, F-05-014 확인 | `e26e1cea5` | [05 테스트·운영](projects/now-cm/05-test-operation.md) |
| 2026-12-12 | now-cm | 06 | 32개 기준 적합성 및 생성 템플릿 대조 | `e26e1cea5` | [06 AI 기준](projects/now-cm/06-ai-reference.md) |
| 2026-12-12 | all | 07 | 133개 경로 부분 종합, 운영 판단 보류 | `e26e1cea5` | [07 종합](07-final-evaluation.md) |
| 2026-12-12 | shared | 03 | 공통 기반 32개 기존 평가 및 inter 6개 품질 검토 | `e26e1cea5` | [프로젝트 품질](shared/03-project-quality.md) |
| 2026-12-12 | shared | 04 | H2 두 스키마 연결 재사용 확인, 회사 권한 보류 | `e26e1cea5` | [보안·무결성](shared/04-security-integrity.md) |
| 2026-12-12 | shared | 05 | 10개 테스트 클래스 43건 통과 | `e26e1cea5` | [테스트·운영](shared/05-test-operation.md) |
| 2026-12-12 | shared | 06 | 도메인 지도 링크와 todaygit 문서 충돌 해소 확인 | `e26e1cea5` | [AI 기준](shared/06-ai-reference.md) |
| 2026-12-13 | now-share | 03 | 11개 모듈 및 TTL·그룹 이벤트 검토 | `57d7d73f9` | [03 프로젝트 품질](projects/now-share/03-project-quality.md) |
| 2026-12-13 | now-share | 04 | 롤백 해시·요청 키 복사와 동시 채번 검토 | `57d7d73f9` | [04 보안·무결성](projects/now-share/04-security-integrity.md) |
| 2026-12-13 | now-share | 05 | 테스트 선언 64개 정적 확인. 실행 보류 | `57d7d73f9` | [05 테스트·운영](projects/now-share/05-test-operation.md) |
| 2026-12-13 | now-share | 06 | 참고 표본·생성 절차 검토. 개선 후 재평가 | `57d7d73f9` | [06 AI 기준 적합성](projects/now-share/06-ai-reference.md) |
| 2026-12-14 | now-hr | 03 | 소속 등록의 종료 시각 처리와 사용자 하위 목록의 상태 구분을 먼저 고쳐야 한다 | `39daa878e` | [03 프로젝트 품질](projects/now-hr/03-project-quality.md) |
| 2026-12-14 | now-hr | 04 | 대표 부서 수정에 등록과 같은 자격 검증이 적용되지 않는다 | `39daa878e` | [04 보안·무결성](projects/now-hr/04-security-integrity.md) |
| 2026-12-14 | now-hr | 05 | 테스트 선언 161개 집계. 그룹 유형 검색의 JPA 검증 공백 확인 | `39daa878e` | [05 테스트·운영](projects/now-hr/05-test-operation.md) |
| 2026-12-14 | now-hr | 06 | AI 기준 코드로는 개선 후 재평가가 필요하다 | `39daa878e` | [06 AI 기준 적합성](projects/now-hr/06-ai-reference.md) |
| 2026-12-15 | now-hr | 03~06 | #246 회귀·발견 23건·AI 참고 범위 갱신 | `9216693e7` | [HR-07](#hr07) |
| 2026-12-15 | now-hr | 03~06 | #249·#250 통합 후 회귀 316건과 일반 수정 제약 2건 확인 | `bb50ce953` | [#249·#250 재평가](#hr250) |
| 2026-12-15 | now-hr | 03~06 | F-04-023·024 해결, F-04-025·F-06-009 신규. #252 XML 339건 대조와 이후 JPA 정적 검토 | `e44f2d4b8` | [#251·#252 재평가](#hr252) |
| 2026-12-15 | now-hr | 03~06 | #253과 생성기 변경 후 F-04-025·F-06-009 부분 개선, 344건 통과 확인 | `6c62b28ed` | [최신 재평가](#hr253) |
| 2026-12-15 | now-am | 03 | 보완 필요. 역할 조회는 계층을 따라 추적할 수 있다. 역할 매핑 문서와 기간 일부를 수정하는 방식을 정비해야 한다. | `1603995d8` | [프로젝트 품질](projects/now-am/03-project-quality.md) |
| 2026-12-15 | now-am | 04 | 직접 부여 기간 매핑과 권한 조건 변경의 집계·이벤트 처리를 보완해야 한다. 운영 인가·데이터 영향은 판단 보류다. | `1603995d8` | [보안·데이터 무결성](projects/now-am/04-security-integrity.md) |
| 2026-12-15 | now-am | 05 | 테스트 선언 119개를 확인했다. 권한 계산 대역이 직접 부여의 저장·조회 결함을 검출하지 못한다. 실행 결과와 운영 준비도는 판단 보류다. | `1603995d8` | [테스트·성능·빌드·운영](projects/now-am/05-test-operation.md) |
| 2026-12-15 | now-am | 06 | 도메인 전체는 개선 후 재평가다. 8개 모듈은 조건부 적합하며 GraphQL 서비스 구현·업무 구현·JPA 구현 3개는 개선 후 재평가한다. | `1603995d8` | [AI 기준 코드 적합성](projects/now-am/06-ai-reference.md) |
| 2026-12-15 | now-am | 03 재평가 | 자체 품질은 보완 필요다. 퍼미션 수정에서 식별 코드가 구성 필드와 달라질 수 있다. | `1603995d8` | [AM 03 재평가](projects/now-am/03-project-quality.md#am-review2) |
| 2026-12-15 | now-am | 04 재평가 | 리소스 일반 수정의 트리·상태 처리와 해시 재저장에 보완이 필요하다. 실제 운영 영향은 미확인이다. | `1603995d8` | [AM 04 재평가](projects/now-am/04-security-integrity.md#am-review2) |
| 2026-12-15 | now-am | 05 재평가 | 리소스와 퍼미션 해시 리스너 테스트 2건이 현재 구현과 어긋난다. 현 커밋 실행 결과는 미확인이다. | `1603995d8` | [AM 05 재평가](projects/now-am/05-test-operation.md#am-review2) |
| 2026-12-15 | now-am | 06 재평가 | 8개 모듈은 조건부 적합, 3개는 개선 후 재평가다. 리소스 생성 예제는 트리형 선택을 바로잡기 전까지 참고에서 제외한다. | `1603995d8` | [AM 06 재평가](projects/now-am/06-ai-reference.md#am-review2) |

## 9. 재평가 관리

[이전 구조 조사](../2026-12-02/01-project-discovery.md)의 기준은 `7aa7e4eb`이다. 현재 기준에서 모듈 목록과 의존성을 다시 산출하고 변경된 문서·설정을 비교했다.

| 발견 | 이전 상태 | 현재 상태 | 2026-12-12 재확인 근거 |
|---|---|---|---|
| F-01-001 | OPEN | PARTIAL | 테스트 값으로 교체된 속성과 게시 설정의 참조 확인. 실제 사용 및 이전 값 폐기 여부 미확인 |
| F-01-002 | OPEN | PARTIAL | 용어집 경로 정정 확인. 필수 모듈 표와 실구성 차이 잔존 |
| F-01-003 | OPEN | PARTIAL | 빌드 매뉴얼 확인. 외부 CI·배포 경로 미확인 |
| F-01-004 | OPEN | RECHECK | FLM·Sync의 DBML 및 서버 스키마 확인. 기능 소유·제공 범위 미확인 |
| F-02-001 | OPEN | PARTIAL | 공개 계약의 전이 의존 범위 · [아키텍처·공통 기반 보고서](02-architecture-foundation.md) |
| F-02-002 | OPEN | PARTIAL | 구현이 없는 조립 모듈과 소비 근거 · [아키텍처·공통 기반 보고서](02-architecture-foundation.md) |
| F-02-003 | OPEN | OPEN | 실행 SDL과 모듈 사본의 내용 차이 · [아키텍처·공통 기반 보고서](02-architecture-foundation.md) |
| F-02-004 | OPEN | OPEN | Bean 이름 설정으로 교체할 수 있는 범위 · [아키텍처·공통 기반 보고서](02-architecture-foundation.md) |
| F-02-005 | OPEN | PARTIAL | 테넌트 선택 경로와 Hibernate 설정의 불일치 · [아키텍처·공통 기반 보고서](02-architecture-foundation.md) |
| F-02-006 | OPEN | RECHECK | compOid의 전달과 DB 조건을 구분할 필요 · [아키텍처·공통 기반 보고서](02-architecture-foundation.md) |
| F-02-007 | OPEN | OPEN | 플랫폼 BOM과 개별 버전 지정의 병행 · [아키텍처·공통 기반 보고서](02-architecture-foundation.md) |
| F-02-008 | OPEN | PARTIAL | 공개 계약의 하위 호환성 검증 범위 · [아키텍처·공통 기반 보고서](02-architecture-foundation.md) |
| F-02-009 | OPEN | PARTIAL | 생성 테스트의 Gradle 격리 및 경로 검증 · [아키텍처·공통 기반 보고서](02-architecture-foundation.md) |

### now-cm 발견 재검증

| ID | 기존 근거 | 현재 상태 | 재평가 근거 |
|---|---|---|---|
| F-03-002 | 기존 DATA-01 | OPEN | [03 품질](projects/now-cm/03-project-quality.md) |
| F-04-001 | 이전 공통 회차 | OPEN | [04 보안·무결성](projects/now-cm/04-security-integrity.md) |
| F-05-002 | 이전 공통 회차 | PARTIAL | [05 테스트·운영](projects/now-cm/05-test-operation.md) |
| F-05-014 | 이번 회차 신규 | OPEN | [05 테스트·운영](projects/now-cm/05-test-operation.md) |
| F-06-001 | 이전 공통 회차 | OPEN | [06 AI 기준](projects/now-cm/06-ai-reference.md) |
| F-06-005 | 이전 공통 회차 | PARTIAL | [06 AI 기준](projects/now-cm/06-ai-reference.md) |

### shared 발견 재검증

| 발견 | 현재 상태 | 추가 근거 |
|---|---|---|
| F-04-003 / F-04-018 | RECHECK / OPEN | [보안·무결성](shared/04-security-integrity.md) |
| F-05-002 | PARTIAL | [보안·무결성](shared/04-security-integrity.md) · [테스트·운영](shared/05-test-operation.md) |
| F-06-002 / F-06-004 | RESOLVED (문서) | [AI 기준](shared/06-ai-reference.md) |
| F-06-001 / F-06-005 | OPEN / PARTIAL | [AI 기준](shared/06-ai-reference.md) |

### now-share 발견 재검증

[이전 회차의 부분 평가](../2026-12-02/07-final-evaluation.md)에서 근거가 부족했던 JPA 모듈에 현재 테스트 파일 9개가 있다. 실행 결과와 운영 DB 보장은 아직 확인되지 않았다.

| 기존 발견 | 이번 판단 | 근거 |
|---|---|---|
| F-02-002·003 | 조립 의존 확인, 서버와 모듈 SDL 차이 유지 | [품질](projects/now-share/03-project-quality.md) |
| F-04-003·018, F-05-002 | 관리 서버에서 권한과 연결 관리의 기존 제한 유지 | [보안·무결성](projects/now-share/04-security-integrity.md) |
| F-06-001·005, F-02-009 | 주입 이름 차이 확인, 필수 검증·생성 격리 근거 추가 필요 | [AI 기준](projects/now-share/06-ai-reference.md) |

### now-hr 발견 재검증

다음 세 문단은 2026-12-14 최초 HR 검토 당시의 판정이다.

[2026-12-02 공통 04](../2026-12-02/shared/04-security-integrity.md)에서 F-04-013·014·016을 재사용했다. [현재 HR 04](projects/now-hr/04-security-integrity.md) 기준 유일 키와 삭제 경로는 OPEN, 요청 컨텍스트를 보완한 이력 실패 복구는 OPEN에서 PARTIAL로 변경했다. F-04-022는 의도적 미등록에 따른 기록 범위를 별도 확인한다.

[2026-12-02 공통 05](../2026-12-02/shared/05-test-operation.md)의 F-05-003은 [HR 05](projects/now-hr/05-test-operation.md)에서 HR 범위만 OPEN → PARTIAL로 재검증했다. 중복 기간은 구체 오류를 검사하며 다른 기간 검증 3건은 일반 예외를 허용한다.

06 신규 번호는 [공통 06](shared/06-ai-reference.md)이 이전 회차의 F-06-006·007을 참조하므로 혼선을 피해 F-06-008부터 사용했다. 이번 HR 신규 발급은 03 두 건, 04 두 건, 05 한 건, 06 한 건이다. 기존 ID 재사용은 발급 수에 포함하지 않았다.

<a id="hr07"></a>

### 2026-12-15 HR-07 재평가

회차 시작 `e26e1cea5` → HR 최초 검토 `39daa878e` → #245 통합 `037baeff7` → local/task246 `9216693e7bb4f5c65c50508bcda99a3d73d6e237` 순서다. 3단계 커밋 직후 작업 트리는 깨끗했다. 아래에는 최초 HR 검토에서 인용한 23건만 실었다. 공통 발견의 기존 판정과 다른 도메인의 결과는 유지한다. 신규 ID 발급은 없다.

| 변경 | 확인한 커밋 |
|---|---|
| #240 등록·수정, #241 제약·저장소, #242 조회 | `a1671f41f` · `b0fa9438f` · `ccfbd9686` · `d5853a927` |
| #243 전환, #247 재요청, #244 이력, #245 책임 분리 | `a2bfcf67c` · `5dc52cfa1` · `d0e9c8079` · `037baeff7` |
| #246 생성 입력·주석·도메인 문서 | `73f270404` · `49c17f066` · `9216693e7` |

| 발견 | 종전 | 재평가 | 근거와 남은 검증 |
|---|---|---|---|
| F-01-003 | PARTIAL | PARTIAL | 오프라인 실행 근거만 추가했다. CI와 배포 이력은 미확인이다. |
| F-02-001 | PARTIAL | PARTIAL | 공통 계약의 HR 타입 전이 노출은 소비자 빌드와 함께 확인한다. |
| F-02-002 | PARTIAL | PARTIAL | webmvc의 조립 역할은 확인했다. 전체 기동은 미실행이다. |
| F-02-004 | OPEN | PARTIAL | #245·246으로 HR의 근거 없는 설정 예시를 정리했다. 다른 계약의 대체 빈 기동은 보류한다. |
| F-02-005 | PARTIAL | PARTIAL | 관리자 프로필과 Hibernate의 스키마 전환은 검사하지 않았다. |
| F-02-006 | RECHECK | RECHECK | #242 회사별 캐시 키는 행 격리 근거가 아니다. 실제 조회 조건을 확인한다. |
| F-02-007 | OPEN | OPEN | BOM과 개별 버전 지정은 변경하지 않았다. |
| F-02-008 | PARTIAL | PARTIAL | 활성 SDL과 처리자·상태별 검사는 확인했다. 전체 소비자 호환은 남았다. |
| F-02-009 | PARTIAL | PARTIAL | 생성 태스크를 제외했다. 출력 경로와 격리 정책의 실효성은 별도 검사한다. |
| F-03-005 | OPEN | RESOLVED | #240·245 가입과 종료의 독립 정규화 및 잘못된 기간 저장 차단을 확인했다. |
| F-03-006 | OPEN | RESOLVED | #242 사용자 메타와 부서의 상태별 별칭 순서, 일괄 조회와 요청 격리를 확인했다. |
| F-04-003 | RECHECK | RECHECK | 서버 처리자 강제와 별개로 실제 HTTP 객체 권한을 검증해야 한다. |
| F-04-013 | OPEN | PARTIAL | #241 소속 기간 인덱스·잠금·H2 유일성 확인. 운영 DDL과 다른 테이블 제약이 남았다. |
| F-04-014 | OPEN | PARTIAL | #243·244 사용자 물리 삭제 거부와 변경 주체 검증. HR 전체 등록자 기록은 미확인이다. |
| F-04-016 | PARTIAL | PARTIAL | #244 소속은 같은 키로 최대 세 번 시도한다. 기존 리스너와 재시작 복구는 별도다. |
| F-04-021 | OPEN | RESOLVED | #240·241 부적격 대표 수정 거부와 무변경, 정상 교체를 검증했다. |
| F-04-022 | RECHECK | RESOLVED | #244 소속 리스너 등록, 커밋 후 두 종류 기록과 롤백 시 미기록을 확인했다. |
| F-05-002 | PARTIAL | PARTIAL | 격리 H2는 실제 회사·사용자 간 접근 거부를 입증하지 않는다. |
| F-05-003 | PARTIAL | PARTIAL | HR 기간의 구체 오류와 저장 차단은 해결했다. 공통 타 도메인은 기존 보류를 유지한다. |
| F-05-016 | OPEN | RESOLVED | #242 유형·사용자 구분과 그룹명·유형 정렬을 실제 JPA로 확인했다. |
| F-06-001 | OPEN | OPEN | 공통 생성 템플릿의 repository 주입 이름은 그대로다. HR 주석 수정과 분리한다. |
| F-06-005 | PARTIAL | PARTIAL | 로컬 검사를 실행했다. 필수 병합 차단 설정은 미확인이다. |
| F-06-008 | OPEN | RESOLVED | #246 생성 입력 두 열을 수정하고 출력 없이 모델 대조와 컴파일을 완료했다. |

[03](projects/now-hr/03-project-quality.md#hr07)과 [06](projects/now-hr/06-ai-reference.md#hr07)은 분류를 완료했다. [04](projects/now-hr/04-security-integrity.md#hr07)와 [05](projects/now-hr/05-test-operation.md#hr07)는 부분 평가다. 하위 11개 프로젝트의 진행 상태는 4절과 같다. 07에 전달할 우선 과제는 운영 DB 제약, 실제 인가 거절, 기존 실패 14건의 원인별 조치와 필수 검사 강제 여부다. 이번에 07을 다시 산출하지 않았다.

<a id="hr250"></a>

### 2026-12-15 now-hr #249·#250 통합 후 재평가

`local/devel` · #249 `1880afc98` → #250 `bb50ce953d26b51b150eaf26a6699cf642388cca`. 평가 시작 시 작업 트리는 깨끗했다. 01·02의 구성과 공통 위험을 재사용했다. 회차 원본에서 HR 11개 Gradle 경로는 그대로다. [HR-07](#hr07) 이후 HR Java 23개와 관련 문서가 달라졌다.

| 단계 | 판정 | 결과와 후속 전달 |
|---|---|---|
| [03 프로젝트 품질](projects/now-hr/03-project-quality.md#hr250) | COMPLETED | 사용자·그룹 메타를 보존하며 현재 정보에서 비활성 메타를 제외한다. 부서 이름만 바꿀 때 하위 구조를 유지한다. |
| [04 보안·무결성](projects/now-hr/04-security-integrity.md#hr250) | PARTIAL | F-04-023·024 신규. 그룹 일반 수정에서 상태 전환과 이동 제약을 정적으로 확인했다. 실행 재현은 남았다. |
| [05 테스트·운영](projects/now-hr/05-test-operation.md#hr250) | PARTIAL | 독립 검증 XML을 재대조했다. #249 이전 283/297 → 313/313 → #250 316/316. 관리자 53건은 #249 별도 결과다. |
| [06 AI 기준 적합성](projects/now-hr/06-ai-reference.md#hr250) | COMPLETED | 10개 조건부 적합. 서비스 구현은 그룹 일반 수정 보완 후 재평가한다. |

공통 참조를 포함한 기존 23건의 상태는 유지한다. F-04-014는 메타 보존까지 확인했고 그룹 감사는 남았다. 기존 실패 14건은 검사 사례 수로 발견 ID 개수와 구분한다. 신규 2건을 더한 25건 중 RESOLVED 6건, PARTIAL 13건, RECHECK 2건, OPEN 4건이다. OPEN 중 2건은 공통 F-02-007·F-06-001이다.

**07 전달**　대표 부서의 상태 변경과 부모·경로 검증을 먼저 보완한다. 정상 이동과 이름 수정 회귀를 유지한다. 운영 DB 제약과 실제 회사·객체 간 인가, 커밋 후 이력 장애 복구, CI 강제 여부는 별도 검증한다. 4절의 11개 모듈 단계 상태는 유지하며 기존 07은 갱신 대기다.

<a id="hr252"></a>

### 2026-12-15 now-hr #251·#252 통합 및 JPA 변경 후 재평가

2026-12-15 14시 56분 KST 착수 · `local/devel` · 작업 트리 clean. [이전 평가](#hr250) `bb50ce953` → #251 `fd44cd118` → #252 `131e4687a` → JPA 변경 `e44f2d4b8f4e293f55c68aea144977bc27329889`. 01·02의 HR 구성과 공통 평가를 재사용했다. 회차 시작 대비 11개 HR 경로가 유지됐다. Graphify 조회 후 변경된 서비스·계약·어댑터와 관련 호출부, 테스트, SQL 및 생성 경로를 원본과 대조했다. 소스 변경 없이 보고서만 갱신해 그래프 갱신은 생략했다.

| 단계 | 상태 | 최신 판정 |
|---|---|---|
| [03 프로젝트 품질](projects/now-hr/03-project-quality.md#hr252) | COMPLETED | 보완 필요. 그룹 일반 수정은 문서와 일치한다. 등록 시 부모 유형 검사는 빠져 있다. |
| [04 보안·무결성](projects/now-hr/04-security-integrity.md#hr252) | PARTIAL | F-04-023·024 OPEN → RESOLVED. F-04-025 신규. 등록자 보존은 개선됐고 처리자 출처와 실제 DDL은 미확인이다. |
| [05 테스트·운영](projects/now-hr/05-test-operation.md#hr252) | PARTIAL | 검증 XML 316 → 324 → 339건. 누락·실패 없음. 이후 JPA 변경은 실행 전이다. |
| [06 AI 기준 적합성](projects/now-hr/06-ai-reference.md#hr252) | COMPLETED | 10개 조건부 적합. service-default는 혼합 계층 보완 후 재평가한다. 공통 생성기의 F-06-009 신규. |

공통 참조 포함 기존 25건 중 2건을 해결하고 신규 2건을 추가했다. 총 27건 중 RESOLVED 8건, PARTIAL 13건, RECHECK 2건, OPEN 4건이다. OPEN은 F-02-007, F-04-025, F-06-001, F-06-009다. 기존 단계별 모듈 진행 상태는 유지한다.

**07 전달**　혼합 계층 등록 차단과 기존 데이터 보호, 생성기에서 등록자 대입 제외, 목적지 순번 충돌과 실제 제약을 우선 검증한다. 최신 HR 어댑터의 등록자 보존과 그룹 처리자 출처를 재조회로 확인한다. 운영 환경의 인가·회사 전환과 이력 장애 대응은 별도 검증한다. 이번에 07은 갱신하지 않았다.

<a id="hr253"></a>

### 2026-12-15 now-hr #253 병합 후 재평가

2026-12-15 15시 33분 KST 착수 · `local/devel` · [직전 평가](#hr252) `e44f2d4b8` → 생성기 `3ab165e72` → #253 구현 `925f9b767` → 승인 기록 `02228a818` → 병합 `6c62b28eddfd9b247e44dfc8d73ae2f961535fd7`. 착수 시 이 README와 HR 평가 보고서 4개에 미커밋 변경이 있었다. 해당 기록을 보존하고 이전 판정과 최신 판정을 구분했다.

[01](01-project-discovery.md)·[02](02-architecture-foundation.md)의 구성과 공통 평가를 재사용했다. 11개 Gradle 경로는 그대로다. Graphify 조회 후 변경된 HR 서비스·테스트, 공통 생성기와 잠금·템플릿 경로를 상세 검토했다. 기존 실행 로그와 XML을 대조했다. 새 빌드·테스트·생성·운영 DB 조회는 하지 않았다. 평가 문서만 변경해 그래프 갱신을 생략했다.

| 단계 | 상태 | 최신 판정 |
|---|---|---|
| [03 프로젝트 품질](projects/now-hr/03-project-quality.md#hr253) | COMPLETED | 자체 품질 양호. 등록·수정·이동이 유형 검사를 공유한다. |
| [04 보안·무결성](projects/now-hr/04-security-integrity.md#hr253) | PARTIAL | F-04-025 신규 등록은 해결. 기존 혼합 자료 유무와 비활성화 영향을 확인해야 한다. |
| [05 테스트·운영](projects/now-hr/05-test-operation.md#hr253) | PARTIAL | #252 339건 → #253 344건. 누락 없이 기존 2건을 4건으로 확장하고 오류 3건을 추가했다. 운영 준비도는 보류한다. |
| [06 AI 기준 적합성](projects/now-hr/06-ai-reference.md#hr253) | COMPLETED | 11개 조건부 적합. F-06-009 수정 필드 제외는 확인했고 생성 결과와 5개 어댑터의 실저장 대조가 남았다. |

**발견 현황**　F-04-025·F-06-009는 OPEN → PARTIAL이다. 이슈 수락 조건과 재평가 완료 기준의 차이는 04·06에 기록했다. 공통 참조 포함 총 27건 중 RESOLVED 8건, PARTIAL 15건, RECHECK 2건, OPEN 2건이다. OPEN은 공통 F-02-007과 F-06-001이다. 신규 발급은 없으며 4절의 단계별 진행 상태를 유지한다.

**07 전달**　기존 부서·가상그룹 간 부모 관계 점검, F-04-013의 운영 유일 키와 이동 충돌, F-06-009의 생성 결과 검사를 우선한다. F-04-014의 처리자 출처와 관리자 요청 경계도 추가 검증한다. 기존 07은 갱신 대기 상태다.

### 2026-12-15 now-am 최초 평가와 공통 발견 재검증

회차 원본 `e26e1cea5`에서 `devel@1603995d8`로 이동한 뒤의 상태를 비교했다. 11개 프로젝트의 정적 평가 결과는 4절에 반영했다. 신규 ID는 03 두 건, 04 세 건, 05 한 건으로 **총 6건**이다. 이 중 5건은 OPEN, F-03-008은 부분 수정 정책 확인이 필요한 RECHECK다. 06은 기존 발견만 참조한다.

| 결과 | 현재 판단과 후속 검증 |
|---|---|
| [03 품질](projects/now-am/03-project-quality.md) | F-03-007·008. 역할 매핑의 실제 기간 필드와 한쪽 시각만 수정할 때의 정책을 일치시킨다. |
| [04 보안·무결성](projects/now-am/04-security-integrity.md) | F-04-026~028. 직접 부여 기간, 조건 이동 시 양쪽 집계, 커밋 후 갱신을 검증한다. [이전 공통 04](../2026-12-02/shared/04-security-integrity.md)의 F-04-002·005는 PARTIAL이다. 미등록 일반 리소스 거절과 캐시 키 일치를 확인했다. F-04-014의 AM 등록자 보존과 F-04-016의 장애 복구는 미확인이다. |
| [05 테스트·운영](projects/now-am/05-test-operation.md) | F-05-017. 모의 목록과 실제 저장·계산 결과를 구분한다. [이전 공통 05](../2026-12-02/shared/05-test-operation.md)의 F-05-003은 PARTIAL, F-05-004는 운영 DDL·실행계획 확인 전 RECHECK다. |
| [06 AI 기준](projects/now-am/06-ai-reference.md) | F-06-001·005·009 재사용. 일반 조회와 거절 단언은 참고할 수 있다. 직접 부여 JPA·조건 변경·이벤트 발행은 회귀 검증 전 복제를 제한한다. |

**07 전달**　실제 서버의 역할·회사·객체 인가와 운영 DB는 판단을 보류한다. AM의 실행 통과 건수는 기록하지 않았다. 기존 07은 이전 범위를 보존하고 갱신 대기로 둔다. 평가 결과만 변경해 그래프 갱신을 생략했다.

<a id="am-review2"></a>

### 2026-12-15 now-am 두 번째 평가

같은 `devel@1603995d8`에서 11개 모듈의 계약과 실제 변경 경로를 처음부터 다시 대조했다. 착수 시 기존 README 수정본과 미추적 보고서 4개를 보존했다. 최초 평가의 6건을 유지하고 **7건을 새로 발급**했다. 신규 중 5건은 OPEN, 2건은 RECHECK다. 두 평가에서 AM에 발급한 13건은 OPEN 10건·RECHECK 3건이며 P1 12건·P2 1건이다. 다른 평가에서 발급해 참조한 ID는 제외했다.

| 단계 | 상태 | 추가 발견과 재평가 결론 |
|---|---|---|
| [03 프로젝트 품질](projects/now-am/03-project-quality.md#am-review2) | COMPLETED | F-03-009. 퍼미션 구성 유지 시 입력 코드가 저장될 수 있다. service-default의 K를 2에서 1로 조정했다. |
| [04 보안·무결성](projects/now-am/04-security-integrity.md#am-review2) | PARTIAL | F-04-029~032. 일반 수정의 상태 전파 차이와 동일 해시 재등록을 확인했다. 루트 순번과 캐시 반영은 추가 검증한다. |
| [05 테스트·운영](projects/now-am/05-test-operation.md#am-review2) | PARTIAL | F-05-018. 두 리스너 테스트의 전제가 구현과 다르다. service-default의 D를 2에서 1로 조정했다. 과거 XML의 실패 6건은 현 커밋의 실패 건수로 집계하지 않았다. |
| [06 AI 기준 코드](projects/now-am/06-ai-reference.md#am-review2) | COMPLETED | F-06-010. 트리 모델의 생성 예제가 일반형을 선택한다. 조건부 적합 8개, 개선 후 재평가 3개를 유지한다. |

**공통 발견 재사용**　F-04-024는 HR의 RESOLVED를 유지한다. AM에서는 부모를 생략한 일반 수정이 경로·깊이를 바꿀 수 있어 OPEN이다. 두 도메인에 걸친 공통 처리이므로 종합 상태는 PARTIAL, 복제 위험은 R3로 조정했다. 중복 발급하지 않았다.

**04·05 재검증 및 07 전달**　P1 중 직접 부여 기간 저장·조건 이동 후 양쪽 집계(F-04-026·027), 자식 이름만 수정한 뒤의 트리 보존과 부모 비활성화 전파(F-04-024·029)를 먼저 확인한다. 같은 해시를 다시 저장하는 경우와 리스너 테스트도 같은 커밋에서 검증한다. DB별 루트 표현과 P2 메뉴 캐시 지연은 실제 재조회가 필요하다. 빌드·테스트·생성은 실행하지 않았다. 이번 변경은 평가 문서뿐이므로 그래프 갱신을 생략했다. 07은 STALE을 유지한다.

## 10. 다음 작업

다음 권장 요청은 `$evaluate 2026-12-12 07 all`이다. [기존 부분 종합](07-final-evaluation.md)은 shared·now-share·now-hr·now-am 03~06 이전 결과다. 개별 도메인의 남은 심층 평가 범위는 4절에 기록했다.

## 11. 관리 원칙

후속 평가에서는 기존 발견 ID를 재사용하고, 기준 커밋이나 작업 트리가 달라지면 관련 근거와 진행 상태를 갱신한다.
