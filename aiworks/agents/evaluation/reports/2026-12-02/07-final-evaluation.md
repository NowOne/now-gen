# Stage 07. 종합 평가 및 개선 계획 (부분 종합)

| 항목 | 내용 |
|---|---|
| 평가 회차 | 2026-12-02 |
| 평가 단계 | 07 (종합 평가) |
| 평가 유형 | **부분 종합** — 공통 단계(01·02·04·05·06) 완료, **개별 프로젝트 상세(03) 미수행**. 미평가 프로젝트를 명시적으로 구분한다(EVAL-00 §10.8, EVAL-07 §8 제한 종합 종료 원칙) |
| 평가 일시 | 2026-12-02 |
| 기준 브랜치 | `local/devel` |
| 기준 커밋 | `ef23da5e5ee357f74dd2afdd50b27d3b98798499` (전 단계와 동일 — 소스는 `7aa7e4eb`과 동일) |
| 작업 트리 상태 | 평가 결과 파일 외 변경 없음. 평가 범위 밖 외부 미커밋 변경 보존 중(`aiworks/agents/evaluation/project-eval.md`, `docs/evaluation/`) |
| 입력 자료 | 본 회차 Stage 01·02·04·05·06 보고서 5부 + 회차 README. 재조사 없음, 제한적 재검증만 수행(§7.14) |
| 주요 발견 | **총 51건 (P1 19건 / P2 30건 / P3 2건), 상태 전부 OPEN** |

---

## 1. 전체 종합 결론 (§7.1)

| 평가 항목 | 판정 | 핵심 근거 |
|---|---|---|
| 전체 프로젝트 품질 | **보완 필요** | 구조·계약·계층 분리는 실제로 성립(A3/L3/N3, 순환 0건)하나 51건 발견·P1 19건이 누적. cms는 "우수" 수준 기준 사례 |
| 운영 준비도 | **운영 전 개선 필요** | prod 프로필 부재+`ddl-auto: create` 기본값(F-04-011/F-05-007), CI·배포 문서·마이그레이션·관측 전무(F-01-003/F-05-006), 헬스체크 미구현 |
| AI 기준 코드 적합성 | **조건부 적합** | J2/O1 — 코드 규칙 준수율은 높으나(var 0건·파생 쿼리 0건) 진입 문서 경로 붕괴(F-06-002)·템플릿 R4 결함(F-06-001)·게이트 충돌 명령(F-06-004) |
| 공통 기반 신뢰성 | **양호(조건부)** | now-cm 역방향 의존 0건·확장 부담 최소(§Stage02) vs 허브 결합(F-02-001)·죽은 자산(F-02-002)·템플릿 결함 확산(F-06-001 R4) |
| 보안 및 테넌트 격리 | **개선 전 사용 제한** | C2 — 단일 SHA-512(F-04-001)·`permitAll` 위임(F-04-003)·fail-open 인가(F-04-002) 확정. 테넌트 격리는 현 단일 스키마에서 유효하나 활성화 전제 3경로 결함(F-04-004, High 잠재) |
| 데이터 무결성 | **양호(도메인 편차 큼)** | cms 비관적 잠금·제약 정합(4 수준) vs hr 제약 이중 공백(F-04-013)·login 확정 버그(F-04-015)·감사 공백(F-04-014) |
| 테스트 신뢰성 | **낮음(회귀 안전망 미작동)** | D2 — @Test 57.8%가 단언 없는 생성 실행(F-05-001), 인증·테넌트 테스트 0건(F-05-002), 은폐 테스트(F-05-003), CI 부재 |
| 개발 환경 재현성 | **보완 필요** | M2 — JDK 25 자동 프로비저닝·설치 문서 부재(F-05-011), 절대경로 테스트 3건(F-05-010), 클론 후 검증 절차 문서 없음 |
| 자동 검증 체계 | **사실상 부재** | O1 — 15개 위반 유형 자동 검출 0/부분 3/불가 12(F-06-005), hook·CI·정적분석·ArchUnit 전무, 문서:기술 ≈ 95:5 |

**유지해야 할 핵심 강점**: ① 계약/구현 6모듈 체인의 실제 DIP(-service는 -persistence를, -persistence는 JPA를 모름), ② 순환 의존 0건·now-cm 역방향 0건, ③ SearchParam 기반 동적 조회 표준(파생 쿼리 0건), ④ cms의 무결성·테스트 기준 사례(비관적 잠금·DBML 정합·계약 테스트), ⑤ 코딩 규칙 준수(var 0건·palantir 전 모듈), ⑥ 인수인계 보고서 품질(구현/검증/NOT_RUN/미해결 구분), ⑦ 외부 인프라 불필요 테스트 환경(96%).

**우선 해결할 위험**: §7.12 1단계 7건(todaygit 게이트 충돌 → PBKDF2 배선 → HTTP 인가 기본 반전 → 시크릿 회전 → prod 프로필·fail-fast → 템플릿 네이밍 → 진입 문서 경로).

**결론에 영향을 주는 미확인 사항**: 빌드 실행 미승인(toolchain·루트 `build` 성공·`security-impl` bootJar 미실증), 배포 구성 외부 오버라이드 여부(F-04-011 실효), 다중 스키마 활성화 일정(F-04-004 발현 조건), 개별 프로젝트 상세(03 미수행 — corp/ct/share 상세·B/G/K 영역).

**전체 평가의 유효 범위**: 기준 커밋 `ef23da5e`, 정적 분석만(빌드·테스트·공격 검증 미실행), 공통 기반+대표 2~4개 도메인 심층(hr/cms 상세, am/login 부분), 검증 한계는 각 보고서 명시. "평가 완료는 결함이 없음을 의미하지 않는다."

## 2. 평가 범위 (§7.2)

| 구분 | 내용 |
|---|---|
| 기준 커밋·브랜치 | `ef23da5e` / `local/devel` (소스 = `7aa7e4eb`와 동일) |
| 평가 완료 (공통·전체 수준) | 전체 저장소 구조(01), 아키텍처·공통 기반(02), 공통 보안 경계(04), 공통 테스트·빌드·운영(05), 공통 AI 기준(06) |
| 심층 평가 (대표) | `now-cms`(호출 흐름+무결성+테스트 전 분야 — 사실상 03 대체 수준), `now-hr`(호출 흐름+무결성 결함), `now-am`(인가·캐시), `now-login`(접속 상태), `now-cm` 주요 8개, `now-inter` 6개, 서버 |
| 부분 평가 | `now-share`(계약·캐시 일부), `now-corp`/`now-ct`(구조·제약 선언만 — 상세 미조사) |
| 미평가 (03~06 개별 상세) | corp/ct 도메인 상세 구현 품질, 각 도메인 webmvc·graphql 레이어 상세, now-cm 미심층 모듈 22개(action·validator·event·sns·client·token·crypto-bc 등의 개별 B/G/K) |
| 실행 검증 범위 | **없음** — 작업지시자 결정(정적 평가만). 읽기 전용 git 명령 상태 확인만 수행 |
| 미확인 영역 | §7.14 실행 기록 참조 (빌드·런타임·배포 구성 3종) |

## 3. 전체 영역별 평가 (§7.3)

| 영역 | 점수 | 근거 | 발견 ID | 검증 한계 |
|---|---|---|---|---|
| A. 아키텍처 | 3 | 순환 0·DIP 성립·모듈러 모놀리식 명시 | F-02-001~003 | 런타임 빈 충돌 미실행 확인 |
| B. 코드 품질 | 3 | var·파생쿼리 0건(전수), javadoc 70.9%, 네이밍 위반 23.8% | F-06-001, F-02-006 | **03 미수행 — 공통+대표 도메인 근거** |
| C. 보안 | 2 | 프레임워크 동작·SQL/XXE 표면 0 vs 인증 KDF·인가 위임·fail-open High 3건 | F-04-001~012, F-05-009 | 실행 재현 미수행, 배포 구성 미확인 |
| D. 테스트 | 2 | cms 기준 사례 vs 57.8% 단언 없음·횡단 0건·은폐 | F-05-001~003 | 커버리지 미측정 |
| E. 성능 | 2 | N+1 구조적 억제·배치 vs 인덱스 공백·측정 0건 | F-05-004~005, F-04-012 | 측정 전제(계측) 미충족 |
| F. 문서 일치 | 2 | 구조 문서 정비 vs 진입 경로 10/11 붕괴·2원화 | F-06-002, F-01-002 | 진입 문서 유효성은 전수 확인 |
| G. 유지보수성 | 2 | 계약 표준·생성 체계 vs 죽은 자산·허브·SSOT 드리프트 | F-02-001~002, F-05-013, F-06-003 | 개별 모듈 G 상세는 03 |
| H. 데이터 무결성 | 3 | cms 잠금·제약 정합 vs hr·login 결함·감사 공백 | F-04-013~016 | 운영 DB 제약 상태 미확인 |
| I. 빌드·운영 | 1 | CI·배포·마이그레이션·관측 전무, 배포 기본값 데이터 소실 등급 | F-01-003, F-05-006~008, F-04-011 | 빌드 미실행 |
| J. AI 기준 적합성 | 2 | 준수율 높음·cms 권장 vs 진입 붕괴·템플릿 R4 | F-06-001~003 | 문맥 효율은 줄 수만 측정 |
| K. 변경 안전성 | 1 | 안전망 미작동(D)·자동 검증 0(O)·재생성 거버넌스 약함 | F-05-001~003, F-06-005, F-02-009 | 개별 변경 실험 미수행 |
| L. 공통 프레임워크 | 3 | 확장 부담 1메서드·계약 일관 vs 조립 수작업·전환 미완 | F-02-004~006, F-04-005 | 서버 재사용 사례 부재 |
| M. AI 개발 환경 | 2 | 절차 문서 결정성·외부 불필요 테스트 vs 온보딩·절대경로·hook 부재 | F-05-010~013 | 런타임 동작 미확인 |
| N. 기술 지속 가능성 | 3 | 최신 스택·Deprecated 0 vs 버전 관리 방식·계약 버전 관리 부재 | F-02-007~008 | milestone 저장소 해석 미실증 |
| O. AI 작업 통제 | 1 | 문서 최상급 vs 기술 강제 사실상 부재·게이트 충돌 명령 | F-06-004~007 | 감지 메커니즘 실효 실행 확인 불가 |

## 4. 세부 프로젝트 비교 (§7.4) — 실제 Gradle 122개 전체

표기: 품질 = 우수/양호/보완 필요/부적합/판단 보류 · 운영 = 운영 가능/조건부/개선 필요/판단 보류/해당 없음(라이브러리). 공통 전이 위험(허브·템플릿·permitAll·죽은 자산)은 §7.8 참조.

| 프로젝트 | 유형 | 자체 품질 | 운영 준비도 | 의존 위험 | AI 적합성 |
|---|---|---|---|---|---|
| now-cm-cmm | 공통 순수 기반 | 양호 | 해당 없음 | — | 권장(중첩 모델 홀더 주의) |
| now-cm-action | 공통 계약 | 양호(구조) | 해당 없음 | — | 조건부 |
| now-cm-validator | 공통 규칙 | 양호 | 해당 없음 | — | 권장 |
| now-cm-passwd | 공통 암호 | 양호(PBKDF2 구현 보유·**미배선**) | 해당 없음 | F-04-001 원인 협력 | 권장(구현) |
| now-cm-crypto | 공통 암호화 | 보완 필요(정적 키·회전 부재) | 해당 없음 | F-04-007 | 조건부 |
| now-cm-crypto-bc | 구현체 | 양호(구조) | 해당 없음 | F-04-007 전이 | 조건부 |
| now-cm-crypto-jasypt | 구현체 | 보완 필요(미사용·ENC 0건) | 해당 없음 | — | 참고 제외 |
| now-cm-cache | 공통 캐시 | 보완 필요(키 오타 5곳·설정 누락) | 해당 없음 | F-05-005 | 조건부 |
| now-cm-security-cert-bc | 유틸 | 판단 보류(구조만 확인) | 해당 없음 | — | 판단 보류 |
| now-cm-web-http-client | 유틸 | 양호(deprecated 의도적 보존) | 해당 없음 | — | 조건부(trust-all 기본 false) |
| now-cm-token | 상수 | 양호(상수 1클래스 — 성격상 최소) | 해당 없음 | — | 해당 없음 |
| now-cm-token-jwt | 공통 계약 | 양호(구조) | 해당 없음 | — | 권장 |
| now-cm-client | 외부 API 클라 | 보완 필요(절대경로 테스트·실서버 의존) | 해당 없음 | F-05-010 | 참고 제외(테스트) |
| now-cm-sns | SNS 인증 | 양호(redirect 설정 기반) | 해당 없음 | F-05-009(secret은 서버) | 권장 |
| now-cm-data | 검색 모델 | 양호 | 해당 없음 | — | 권장(SearchParam) |
| now-cm-data-jpa | JPA 템플릿 | 양호(@Transactional 이중 경계 주석적 관찰) | 해당 없음 | — | 권장 |
| now-cm-event(-spring) | 이벤트 계약 | 양호(무보상 리스너는 사용처 문제) | 해당 없음 | F-04-016 전이 | 권장 |
| now-cm-graphql | GraphQL 인터셉터 | 양호(기본 비활성·구조 정돈) | 해당 없음 | F-04-007 키 | 조건부 |
| now-cm-graphql-service | 계약 템플릿 | 양호(통과층 — 구조상 의도) | 해당 없음 | — | 조건부 |
| now-cm-graphql-controller | 컨트롤러 베이스 | 보완 필요(fail-open·자원 제한·배치 컨텍스트) | 해당 없음 | F-04-002/012, F-04-004② | 조건부 |
| now-cm-restclient-service | REST 어댑터 추상 | 보완 필요(死藏·소비자 0) | 해당 없음 | F-02-002 | 참고 제외 |
| now-cm-repository | 저장소 계약 | 양호(성숙) | 해당 없음 | — | 권장 |
| now-cm-service | 서비스 계약 | 우수(확장 부담 1메서드) | 해당 없음 | F-06-004와 무관 | 권장 |
| now-cm-multi-tenant | 테넌트 인프라 | 보완 필요(전환 3경로 — 활성화 전제) | 해당 없음 | F-04-004 | 조건부(단일 스키마 전제) |
| now-cm-http-service | HTTP 계약 | 양호 | 해당 없음 | — | 조건부 |
| now-cm-web | 웹 추상 | 양호 | 해당 없음 | F-04-007 연계 | 조건부 |
| now-cm-webmvc | MVC 어댑터 | 양호(컨텍스트 필터·advice 구조) | 해당 없음 | — | 조건부 |
| now-cm-webmvc-upload | 업로드/다운로드 | 보완 필요(검증 부재·스텁) | 해당 없음 | F-04-009 | 참고 제외(실배선 전) |
| now-cm-webmvc-boot | 구성 추상 묶음 | 양호(자동구성 아님 — 설계 선택) | 해당 없음 | F-04-008 전이 | 조건부 |
| now-cm-gen | 소스 생성기 | 보완 필요(무가드·절대경로·템플릿 네이밍) | 개발 도구 | F-02-009, F-05-001, F-06-001 | 참고 제외(수정 후) |
| now-cm-webui | WebUI webjar | 양호(빌드 구성 정리 필요) | 해당 없음 | F-02-002(죽은 참조) | 조건부 |
| now-inter:common | 공통 계약 허브 | 보완 필요(5도메인 api 재수출·DTO 직접 참조) | 해당 없음 | F-02-001 | 조건부 |
| now-inter:common-impl | 허브 구현 | 보완 필요(도메인 전용 구현 포함 — AGENTS 안티패턴) | 해당 없음 | F-02-001 | 참고 제외 |
| now-inter:web-common | 빈 모듈 | 판단 보류(소스 0) | 해당 없음 | F-02-002 | 해당 없음 |
| now-inter:web-common-impl | 공통 웹 구현 | 양호(로그인 표준) vs 메뉴 XSS 경로 | 해당 없음 | F-04-010 | 조건부 |
| now-inter:web-admin-impl | 관리자 웹 구현 | 보완 필요(전환 액션 소속 무검증) | 해당 없음 | F-04-004① | 참고 제외(해소 전) |
| now-inter:security-impl | 보안 추상 | 보완 필요(permitAll 위임·세션 스냅샷·오픈 리다이렉트) | 해당 없음 | F-04-003/005/006 | 참고 제외(해소 전) |
| now-am-cmm / -service / -persistence / -inter / -graphql-service | am 계약(5) | 양호(DIP·SearchParam 준수) | 해당 없음 | 허브·permitAll 전이 | 권장(계약) |
| now-am-service-default | am 구현 | 양호(캐시 무효화 결함·네이밍) | 해당 없음 | F-04-005, F-06-001 | 조건부 |
| now-am-inter-default | am inter 구현 | 보완 필요(fail-open·캐시 키 불일치) | 해당 없음 | F-04-002, F-04-005 | 참고 제외 |
| now-am-persistence-jpa | am 영속 | 보완 필요(무인덱스·무테스트) | 해당 없음 | F-05-004 | 조건부(인덱스 후) |
| now-am-graphql-service-default / -controller | am GraphQL(2) | 양호(미사용 주입 1건 존재) | 해당 없음 | F-02-002 | 조건부 |
| now-am-webmvc | 빈 모듈 | 해당 없음(자리) | 해당 없음 | F-02-002 | 해당 없음 |
| now-cms-cmm / -service / -persistence / -inter / -graphql-service | cms 계약(5) | 양호~우수(javadoc 100%·DBML 정합) | 해당 없음 | GLOSSARY 2원화 | **권장** |
| now-cms-service-default | cms 구현 | **우수**(가드·트랜잭션·감사 기록) | 해당 없음 | F-04-012(isAll) | **권장(기준 사례)** |
| now-cms-persistence-jpa | cms 영속 | **우수**(비관적 잠금·제약 정합·soft delete) | 해당 없음 | full_path 무인덱스 | **권장(기준 사례)** |
| now-cms-graphql-service-default / -controller | cms GraphQL(2) | **우수**(계약 테스트·실행 3건) | 해당 없음 | — | **권장(기준 사례)** |
| now-cms-inter(-default) | cms inter(2) | 판단 보류(소비자 0) | 해당 없음 | F-02-002 | 참고 제외 |
| now-cms-webmvc | 빈 모듈 | 해당 없음 | 해당 없음 | F-02-002 | 해당 없음 |
| now-hr-cmm / -service / -persistence / -inter / -graphql-service | hr 계약(5) | 양호(DIP) vs ADR-0004 상태 불일치·compOid 잔존 | 해당 없음 | F-02-006, F-06-003 | 조건부 |
| now-hr-service-default | hr 구현 | 양호(기간 검증·이벤트) vs edit 무잠금·약단언 | 해당 없음 | F-04-013 연계, F-05-003 | 조건부 |
| now-hr-persistence-jpa | hr 영속 | 보완 필요(unique 이중 공백·무인덱스·무테스트) | 해당 없음 | F-04-013, F-05-004 | 참고 제외(정합 후) |
| now-hr-inter-default | hr inter 구현 | 양호(캐시 키 허용 범위 준수) | 해당 없음 | F-04-016 전이 | 권장 |
| now-hr-graphql-service(-default/-controller) | hr GraphQL(3) | 양호(DataLoader 사용) vs 컨텍스트 유설 경로 | 해당 없음 | F-04-004②, F-02-003 | 조건부 |
| now-hr-webmvc | 빈 모듈 | 해당 없음 | 해당 없음 | F-02-002 | 해당 없음 |
| now-login-cmm / -service / -persistence / -inter | login 계약(4) | 양호(compOid 허용 예외 도메인) | 해당 없음 | — | 조건부 |
| now-login-service-default | login 구현 | 보완 필요(버그 2건·ADR-0007 미구현) | 해당 없음 | F-04-015 | 참고 제외(수정 후) |
| now-login-inter(-default) | login inter(2) | 양호(구현)·ADR 문서-코드 불일치 | 해당 없음 | F-04-015 연계 | 조건부 |
| now-login-persistence-jpa(-entity) | login 영속(2) | 보완 필요(무인덱스·무테스트) | 해당 없음 | F-05-004 | 조건부 |
| now-login-persistence-jpa-entity-schema | 스키마 엔티티 | 판단 보류(고아 — 소비자 0) | 해당 없음 | F-02-008 | 참고 제외 |
| now-login-graphql-service(-default/-controller) | login GraphQL(3) | 양호 vs 구 스키마 사본 14 | 해당 없음 | F-02-003 | 조건부 |
| now-login-webmvc | 빈 모듈 | 해당 없음 | 해당 없음 | F-02-002 | 해당 없음 |
| now-share-cmm / -service / -persistence / -inter | share 계약(4) | 양호 vs inter javadoc 0% 계층 | 해당 없음 | F-06-003 | 조건부 |
| now-share-service-default | share 구현 | 양호(표본 확인) | 해당 없음 | — | 조건부 |
| now-share-persistence-jpa | share 영속 | 판단 보류(무테스트·미상세) | 해당 없음 | F-05-002 | 판단 보류 |
| now-share-graphql-service(-default/-controller) | share GraphQL(3) | 양호 vs 구 스키마 사본 16 | 해당 없음 | F-02-003 | 조건부 |
| now-share-inter-default / -webmvc | share inter·빈(2) | 판단 보류 / 해당 없음 | 해당 없음 | F-02-002 | 판단 보류 |
| now-corp-cmm / -service / -persistence / -inter / -graphql-service | corp 계약(5) | 양호(구조·DIP 전수) | 해당 없음 | 허브 전이 | 조건부 |
| now-corp-service-default / -persistence-jpa(-entity) | corp 구현(3) | 판단 보류(**상세 미평가**) | 해당 없음 | F-05-002 | 판단 보류 |
| now-corp-inter(-default) | corp inter(2) | 판단 보류(상세 미평가) | 해당 없음 | — | 판단 보류 |
| now-corp-graphql-service(-default/-controller) | corp GraphQL(3) | 양호 vs 구 스키마 사본 16 | 해당 없음 | F-02-003 | 조건부 |
| now-corp-persistence-jpa-entity-schema | 스키마 엔티티 | 판단 보류(고아) | 해당 없음 | F-02-008 | 참고 제외 |
| now-corp-webmvc | 빈 모듈 | 해당 없음 | 해당 없음 | F-02-002 | 해당 없음 |
| now-ct-* (13) | ct 전체 | 계약류 양호(구조 전수) / 구현류 **판단 보류(상세 미평가)** / -entity-schema 고아 / -webmvc 빈 | 해당 없음 | F-02-003, F-02-008, F-05-004(인덱스 0) | 계약 조건부·구현 판단 보류 |
| now-mvc-server:now-admin-mvc-server | 실행 서버 | 보완 필요(조립 수작업·프로필·보안 구성) | **운영 전 개선 필요** | F-04-003/011, F-05-007/009 | 조건부(조립·설정 참조) |

(이상 122개 — 122 전수 대응: now-cm 32 + now-inter 6 + am 11 + cms 11 + corp 13 + ct 13 + hr 11 + login 13 + share 11 + 서버 1)

## 5. 프로젝트별 평가 매트릭스 (§7.5)

표기: 숫자=점수(0~4), `H`=HOLD(개별 상세 미평가 — 03 수행 시 확정), `–`=N/A. 도메인 전이 위험은 §7.8 참조.

| 프로젝트 | A | B | C | D | E | F | G | H | I | J | K | L | M | N | O |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| now-cm-cmm | 3 | 3 | – | 3 | – | 3 | 3 | – | – | 3 | H | 4 | – | 4 | – |
| now-cm-action | H | H | – | H | – | H | H | – | – | 3 | H | 4 | – | H | – |
| now-cm-validator | H | 3 | – | H | – | H | H | – | – | 3 | H | 4 | – | H | – |
| now-cm-passwd | H | 3 | 3 | H | – | H | H | – | – | 3 | H | 3 | – | H | – |
| now-cm-crypto | H | H | 2 | H | – | H | H | – | – | 2 | H | 3 | – | H | – |
| now-cm-crypto-bc | H | H | H | H | – | H | H | – | – | H | H | 3 | – | H | – |
| now-cm-crypto-jasypt | H | H | 2 | H | – | H | H | – | – | 1 | H | 2 | – | H | – |
| now-cm-cache | H | 3 | – | 3 | 2 | H | H | – | – | H | H | 3 | – | H | – |
| now-cm-security-cert-bc | H | H | H | H | – | H | H | – | – | H | H | 3 | – | H | – |
| now-cm-web-http-client | H | 3 | 3 | H | – | H | H | – | – | H | H | 3 | – | H | – |
| now-cm-token | – | – | – | – | – | – | – | – | – | – | – | 3 | – | – | – |
| now-cm-token-jwt | H | H | H | H | – | H | H | – | – | H | H | 3 | – | H | – |
| now-cm-client | H | H | H | 1 | – | H | H | – | – | H | H | 3 | 2 | H | – |
| now-cm-sns | H | H | 3 | H | – | H | H | – | – | H | H | 3 | – | H | – |
| now-cm-data | 3 | 3 | – | 3 | – | H | H | – | – | 3 | H | 4 | – | H | – |
| now-cm-data-jpa | 3 | 3 | – | H | – | H | H | 3 | – | 3 | H | 4 | – | H | – |
| now-cm-event | H | H | – | H | – | H | H | 3 | – | 3 | H | 4 | – | H | – |
| now-cm-event-spring | H | H | – | H | – | H | H | H | – | H | H | 4 | – | H | – |
| now-cm-graphql | H | H | 3 | H | – | H | H | – | – | H | H | 3 | – | H | – |
| now-cm-graphql-service | H | H | – | H | – | H | H | – | – | H | H | 3 | – | H | – |
| now-cm-graphql-controller | 3 | H | 2 | H | H | H | H | – | – | 3 | H | 3 | – | H | – |
| now-cm-restclient-service | 2 | H | H | H | – | H | 2 | – | – | 2 | H | 2 | – | H | – |
| now-cm-repository | 3 | H | – | H | – | H | H | – | – | 3 | H | 4 | – | H | – |
| now-cm-service | 4 | H | – | H | – | H | H | – | – | 4 | H | 4 | – | H | – |
| now-cm-multi-tenant | 3 | H | 2 | H | – | H | H | H | – | 2 | H | 2 | – | H | – |
| now-cm-http-service | H | H | – | H | – | H | H | – | – | H | H | 3 | – | H | – |
| now-cm-web | H | H | H | H | – | H | H | – | – | H | H | 3 | – | H | – |
| now-cm-webmvc | H | H | 3 | H | – | H | H | – | – | H | H | 3 | – | H | – |
| now-cm-webmvc-upload | H | H | 2 | H | – | H | H | – | – | 1 | H | 3 | – | H | – |
| now-cm-webmvc-boot | 3 | H | H | H | – | H | H | – | – | 3 | H | 3 | – | H | – |
| now-cm-gen | 2 | H | – | H | – | 2 | 2 | – | – | 2 | 2 | 3 | 2 | 2 | – |
| now-cm-webui | 3 | H | H | H | – | H | 3 | – | – | 3 | H | 3 | – | 2 | – |
| now-inter:common | 2 | H | – | H | – | H | 2 | – | – | 2 | H | 2 | – | 3 | – |
| now-inter:common-impl | 2 | 2 | – | H | – | H | 2 | – | – | 1 | H | 2 | – | H | – |
| now-inter:web-common | 2 | – | – | – | – | – | – | – | – | – | – | 2 | – | – | – |
| now-inter:web-common-impl | 3 | 3 | 2 | H | – | H | H | – | – | 3 | H | 3 | – | H | – |
| now-inter:web-admin-impl | H | 3 | 2 | H | – | H | H | – | – | 1 | H | H | – | H | – |
| now-inter:security-impl | 3 | 2 | 2 | H | – | H | H | – | – | 1 | H | 2 | – | H | – |
| now-am-cmm | 3 | 2 | – | H | – | H | H | – | – | 2 | H | 3 | – | H | – |
| now-am-service | 3 | H | – | H | – | H | H | – | – | 3 | H | 3 | – | H | – |
| now-am-service-default | 3 | 2 | – | 2 | – | H | H | – | – | 3 | H | 3 | – | H | – |
| now-am-inter | 3 | 2 | – | H | – | H | H | – | – | 2 | H | 3 | – | H | – |
| now-am-inter-default | 3 | 2 | 2 | 2 | – | H | H | – | – | 1 | H | 3 | – | H | – |
| now-am-persistence | 3 | H | – | H | – | H | H | – | – | 3 | H | 3 | – | H | – |
| now-am-persistence-jpa | 3 | 3 | – | H | 2 | H | H | H | – | 2 | H | 3 | – | H | – |
| now-am-graphql-service | H | H | – | H | – | H | H | – | – | H | H | 3 | – | H | – |
| now-am-graphql-service-default | H | 2 | – | H | – | H | H | – | – | 2 | H | 3 | – | H | – |
| now-am-graphql-service-default-controller | 3 | H | 3 | H | – | H | H | – | – | 3 | H | 3 | – | H | – |
| now-am-webmvc | – | – | – | – | – | – | – | – | – | – | – | – | – | – | – |
| now-cms-cmm | 3 | 3 | – | 3 | – | 2 | 3 | – | – | 4 | H | 3 | – | 3 | – |
| now-cms-service | 3 | H | – | H | – | H | H | – | – | 3 | H | 3 | – | H | – |
| now-cms-service-default | 3 | 3 | 3 | 4 | 2 | H | 3 | 4 | – | 4 | 3 | 3 | – | 3 | – |
| now-cms-inter | H | H | – | H | – | H | H | – | – | H | H | 2 | – | H | – |
| now-cms-inter-default | H | H | – | H | – | H | H | – | – | H | H | 2 | – | H | – |
| now-cms-persistence | 3 | H | – | H | – | H | H | – | – | 3 | H | 3 | – | H | – |
| now-cms-persistence-jpa | 3 | 3 | – | 4 | 2 | H | H | 4 | – | 4 | 3 | 3 | – | H | – |
| now-cms-graphql-service | H | H | – | H | – | H | H | – | – | H | H | 3 | – | H | – |
| now-cms-graphql-service-default | H | H | – | H | – | H | H | – | – | H | H | 3 | – | H | – |
| now-cms-graphql-service-default-controller | 3 | 3 | 3 | 4 | – | H | H | – | – | 4 | H | 3 | – | H | – |
| now-cms-webmvc | – | – | – | – | – | – | – | – | – | – | – | – | – | – | – |
| now-hr-cmm | 3 | 2 | – | H | – | 2 | H | – | – | 2 | H | 3 | – | H | – |
| now-hr-service | 3 | H | – | H | – | H | H | – | – | 3 | H | 3 | – | H | – |
| now-hr-service-default | 3 | 3 | – | 2 | – | H | H | 2 | – | 3 | H | 3 | – | H | – |
| now-hr-inter | 3 | 2 | – | H | – | H | H | – | – | 2 | H | 3 | – | H | – |
| now-hr-inter-default | 3 | 3 | – | H | – | H | H | – | – | 3 | H | 3 | – | H | – |
| now-hr-persistence | 3 | H | – | H | – | H | H | – | – | 3 | H | 3 | – | H | – |
| now-hr-persistence-jpa | 3 | 2 | – | H | 2 | H | H | 2 | – | 1 | H | 3 | – | H | – |
| now-hr-graphql-service | H | H | – | H | – | 2 | H | – | – | 2 | H | 3 | – | H | – |
| now-hr-graphql-service-default | H | H | – | H | – | H | H | – | – | H | H | 3 | – | H | – |
| now-hr-graphql-service-default-controller | 3 | H | 3 | H | – | H | H | – | – | 3 | H | 3 | – | H | – |
| now-hr-webmvc | – | – | – | – | – | – | – | – | – | – | – | – | – | – | – |
| now-login-cmm | 3 | 2 | – | H | – | H | H | – | – | 2 | H | 3 | – | H | – |
| now-login-service | 3 | H | – | H | – | H | H | – | – | 3 | H | 3 | – | H | – |
| now-login-service-default | H | 2 | – | H | – | 2 | H | 2 | – | 1 | H | 3 | – | H | – |
| now-login-inter | 3 | H | – | H | – | H | H | – | – | 3 | H | 3 | – | H | – |
| now-login-inter-default | H | 2 | – | H | – | 2 | H | H | – | 2 | H | 3 | – | H | – |
| now-login-persistence | 3 | H | – | H | – | H | H | – | – | 3 | H | 3 | – | H | – |
| now-login-persistence-jpa | 3 | H | – | H | 2 | H | H | 2 | – | 2 | H | 3 | – | H | – |
| now-login-persistence-jpa-entity | 3 | H | – | H | – | H | H | – | – | 3 | H | 3 | – | H | – |
| now-login-persistence-jpa-entity-schema | H | H | – | H | – | 2 | H | – | – | 1 | H | 2 | – | H | – |
| now-login-graphql-service | H | H | – | H | – | 2 | H | – | – | 2 | H | 3 | – | H | – |
| now-login-graphql-service-default | H | H | – | H | – | H | H | – | – | 2 | H | 3 | – | H | – |
| now-login-graphql-service-default-controller | 3 | H | 3 | H | – | H | H | – | – | 3 | H | 3 | – | H | – |
| now-login-webmvc | – | – | – | – | – | – | – | – | – | – | – | – | – | – | – |
| now-share-cmm | 3 | 3 | – | H | – | H | H | – | – | 3 | H | 3 | – | H | – |
| now-share-service | 3 | H | – | H | – | H | H | – | – | 3 | H | 3 | – | H | – |
| now-share-service-default | 3 | 3 | – | H | – | H | H | – | – | 3 | H | 3 | – | H | – |
| now-share-inter | 3 | 2 | – | H | – | H | H | – | – | 2 | H | 3 | – | H | – |
| now-share-inter-default | H | H | – | H | – | H | H | – | – | H | H | H | – | H | – |
| now-share-persistence | 3 | H | – | H | – | H | H | – | – | 3 | H | 3 | – | H | – |
| now-share-persistence-jpa | 3 | H | – | H | – | H | H | – | – | H | H | 3 | – | H | – |
| now-share-graphql-service | H | H | – | H | – | 2 | H | – | – | 2 | H | 3 | – | H | – |
| now-share-graphql-service-default | H | H | – | H | – | H | H | – | – | H | H | 3 | – | H | – |
| now-share-graphql-service-default-controller | 3 | H | 3 | H | – | H | H | – | – | 3 | H | 3 | – | H | – |
| now-share-webmvc | – | – | – | – | – | – | – | – | – | – | – | – | – | – | – |
| now-corp-cmm | 3 | H | – | H | – | H | H | – | – | 3 | H | 3 | – | H | – |
| now-corp-service | 3 | H | – | H | – | H | H | – | – | 3 | H | 3 | – | H | – |
| now-corp-service-default | H | H | – | H | H | H | H | H | – | H | H | H | – | H | – |
| now-corp-inter | H | H | – | H | – | H | H | – | – | H | H | 3 | – | H | – |
| now-corp-inter-default | H | H | – | H | – | H | H | – | – | H | H | H | – | H | – |
| now-corp-persistence | 3 | H | – | H | – | H | H | – | – | 3 | H | 3 | – | H | – |
| now-corp-persistence-jpa | H | H | – | H | H | H | H | H | – | H | H | 3 | – | H | – |
| now-corp-persistence-jpa-entity | 3 | H | – | H | – | H | H | – | – | 3 | H | 3 | – | H | – |
| now-corp-persistence-jpa-entity-schema | H | H | – | H | – | 2 | H | – | – | 1 | H | 2 | – | H | – |
| now-corp-graphql-service | H | H | – | H | – | 2 | H | – | – | 2 | H | 3 | – | H | – |
| now-corp-graphql-service-default | H | H | – | H | – | H | H | – | – | H | H | 3 | – | H | – |
| now-corp-graphql-service-default-controller | 3 | H | 3 | H | – | H | H | – | – | 3 | H | 3 | – | H | – |
| now-corp-webmvc | – | – | – | – | – | – | – | – | – | – | – | – | – | – | – |
| now-ct-cmm | 3 | H | – | H | – | H | H | – | – | 3 | H | 3 | – | H | – |
| now-ct-service | 3 | H | – | H | – | H | H | – | – | 3 | H | 3 | – | H | – |
| now-ct-service-default | H | H | – | H | H | H | H | H | – | H | H | H | – | H | – |
| now-ct-inter | H | H | – | H | – | H | H | – | – | H | H | 3 | – | H | – |
| now-ct-inter-default | H | H | – | H | – | H | H | – | – | H | H | H | – | H | – |
| now-ct-persistence | 3 | H | – | H | – | H | H | – | – | 3 | H | 3 | – | H | – |
| now-ct-persistence-jpa | H | H | – | H | H | H | H | H | – | H | H | 3 | – | H | – |
| now-ct-persistence-jpa-entity | 3 | H | – | H | – | H | H | – | – | 3 | H | 3 | – | H | – |
| now-ct-persistence-jpa-entity-schema | H | H | – | H | – | 2 | H | – | – | 1 | H | 2 | – | H | – |
| now-ct-graphql-service | H | H | – | H | – | 2 | H | – | – | 2 | H | 3 | – | H | – |
| now-ct-graphql-service-default | H | H | – | H | – | H | H | – | – | H | H | 3 | – | H | – |
| now-ct-graphql-service-default-controller | 3 | H | 3 | H | – | H | H | – | – | 3 | H | 3 | – | H | – |
| now-ct-webmvc | – | – | – | – | – | – | – | – | – | – | – | – | – | – | – |
| now-admin-mvc-server | 3 | 3 | 2 | 2 | 2 | 2 | 3 | 3 | 1 | 2 | 1 | 2 | 2 | 2 | H |

## 6. 논리적 도메인 통합 평가 (§7.7)

| 도메인 | 구성 프로젝트 | 계약 일관성 | 구현 호환성 | 통합 위험 | AI 적합성 |
|---|---|---|---|---|---|
| 공통 기반 now-cm | 32 | 높음(계약·템플릿 표준, 역방향 0) | 높음(소비 2+ 도메인 검증) | 템플릿 R4 확산(F-06-001), 죽은 자산 | 조건부 적합 |
| 공통 inter | 6 | 중(허브 재수출 — 계약 자체는 명확) | 중(전 도메인 -cmm/-inter 결합) | **높음**(F-02-001 허브, F-06-005 전이) | 조건부 적합 |
| am | 11 | 높음 | 높음 | 중(fail-open·캐시·무인덱스) | 조건부 적합(인가 수정 후 권장) |
| cms | 11 | **매우 높음** | **매우 높음**(잠금·제약·테스트) | 낮음–중(isAll·full_path 인덱스) | **적합(기준 사례)** |
| corp | 13 | 높음(구조) | 미확인(상세 미평가) | 중(고아 스키마·사본·무테스트) | 판단 보류(03 대기) |
| ct | 13 | 높음(구조) | 미확인 | 중(동일) | 판단 보류(03 대기) |
| hr | 11 | 높음 | 중(제약·동시성 결함) | 중–높음(F-04-013 이중 공백) | 조건부 적합(정합 후) |
| login | 13 | 높음 | 중(버그 2건·ADR 미구현) | 중(무테스트·무인덱스) | 조건부 적합(수정 후) |
| share | 11 | 높음 | 중(inter javadoc·무테스트) | 낮음–중 | 조건부 적합 |
| 실행 서버 | 1 | 높음(조립 규칙성) | 중(수작업 집중) | **높음**(프로필·보안·배포 기본값) | 조건부 적합 |

## 7. 위험 전파 (§7.8) — 결론에 영향을 주는 상위 전파

| 발견 ID | 원인 프로젝트 | 영향 프로젝트 | 전달 경로 | 실제 영향 | 복제 위험도 |
|---|---|---|---|---|---|
| F-06-001 | now-cm-gen 템플릿 | 신규 도메인 생성물 전체·기존 214 파라미터 | GenTest 생성 → 산출물 → AI 학습 | 규칙 6 위반이 표준화 | **R4** |
| F-06-004 | todaygit 명령 | 명령 실행 AI 세션 전체 | 명령 정의 → 승인 없이 squash·merge | 승인 게이트 우회 | R3 |
| F-02-001 | now-inter:common(-impl) | api 의존 전 도메인·신규 도메인 | 컴파일 클래스패스·확장 경로 | 결합 응집·확장 비용 | R3 |
| F-04-001 | CryptoConfig(passwd 협력) | 로그인 사용자 전체·신규 서버 | 기준 조립 코드 복제 | 자격증명 보호 수준 | R3 |
| F-04-003 | security-impl·서버 | /api·/cm·/page 전 경로 | permitAll 위임 구조 복제 | 무인가 노출면 | R3 |
| F-04-004 | 전환 액션·DataLoader·JpaConfig | 테넌트 격리 전체(활성화 시) | 세션 덮어쓰기·컨텍스트 유실 | 교차 테넌트 노출(잠재 High) | R2 |
| F-05-001/002 | 루트 test·스위트 | 신뢰하는 모든 변경자 | 잘못된 "통과" 신호 | 회귀 무경고·결함 은폐 | R3 |
| F-05-009+007+F-01-001 | SnsConfig·yml·gradle.properties | 저장소 접근자·생성 템플릿(자격증명 참조 전파) | 커밋 이력 | 회전 없이 무효화 불가 | R3 |
| F-05-007+04-011 | application.yml | 배포 전체 | 배포 기본값 | 데이터 소실 등급(잠재) | R2 |
| F-06-002 | GLOSSARY-MAP·AGENTS §2 | 신규 착수 AI 전체 | 진입 경로 10/11 붕괴 | 문서 신뢰 상실·코드 추측 유도 | R3 |
| F-06-005 | 저장소 전체 | 모든 규칙의 실효 | 자동 검출 0/15 | 규율이 강제되지 않음 | R3 |

## 8. 주요 발견 통합 목록 (§7.9) — 51건 전체

| 발견 ID | 프로젝트 | 제목 | 심각도 | 확인 상태 | 복제 | 우선순위 |
|---|---|---|---|---|---|---|
| F-01-001 | gradle.properties | Nexus 평문 자격증명 | Medium(잠재) | 정적 | R0 | P1 |
| F-01-002 | 프로젝트 문서 | 문서-구성 불일치(now-ai·모듈표·GLOSSARY 경로 + Stage02·06 추가 사례) | Medium | 정적 | R3 | P1 |
| F-01-003 | 저장소 전체 | CI·빌드·배포 문서 부재 | Medium(검증 공백) | 정적 | R0 | P2 |
| F-01-004 | flm/sync | 스키마만 존재·구현 부재 | Low | 정적 | R2 | P3 |
| F-02-001 | now-inter:common(-impl) | 허브 결합·안티패턴 부분 위반 | Medium | 정적 | R3 | P2 |
| F-02-002 | 다수 | 죽은 의존·죽은 자산(빈 webmvc 8·미사용 계약 등) | Low~Medium | 정적 | R2 | P2 |
| F-02-003 | login/share/corp/ct graphql-service | 구 스키마 사본 54개 발산 | Medium | 정적 | R3 | P2 |
| F-02-004 | 서버 | 조립 수작업·${bean.*} 약속 미구현 | Medium | 정적 | R3 | P2 |
| F-02-005 | JpaConfig·yml | 테넌트 전환 미완(서술 정정: 세션 기록 활성) | Medium(잠재) | 정적 | R2 | P2 |
| F-02-006 | am/hr/share/cms DTO | compOid 드리프트(혐의 해소·잔존) | Medium(잠재) | 정적 | R3 | P1 |
| F-02-007 | 루트 build.gradle | 버전 관리 구조 리스크(유령 ≥7·BOM 혼용) | Medium | 정적 | R2 | P2 |
| F-02-008 | 계약·스키마 | 버전 관리 부재·baseline 폐기·고아 3쌍 | Medium | 정적 | R2 | P2 |
| F-02-009 | now-cm-gen | GenTest 안전장치 부재·매뉴얼 불일치 | Medium | 정적 | R3 | P2 |
| F-04-001 | CryptoConfig·passwd | 단일 SHA-512·PBKDF2 미배선 | **High** | 정적 | R3 | P1 |
| F-04-002 | now-am·graphql-controller | GraphQL 인가 fail-open·Aspect 사각 | Medium | 정적 | R3 | P2 |
| F-04-003 | security-impl·서버 | anyRequest().permitAll()·통제 사문화 | **High** | 정적 | R3 | P1 |
| F-04-004 | 전환 액션·DataLoader·JpaConfig | 테넌트 격리 3경로 결함(활성화 전제) | **High(잠재)** | 정적 | R2 | P1 |
| F-04-005 | security-impl·now-am | 권한·계정 상태 갱신 결함(세션·캐시 키) | Medium | 정적 | R2 | P2 |
| F-04-006 | security-impl | 로그아웃 오픈 리다이렉트 | Medium | 정적 | R2 | P2 |
| F-04-007 | yml·crypto | 정적 키 커밋·회전 부재 | Medium(잠재) | 정적 | R3 | P1 |
| F-04-008 | webmvc-boot·graphql | 오류 메시지 원문 노출·마스킹 부재(log4j2 정정) | Medium | 정적 | R3 | P2 |
| F-04-009 | webmvc-upload | 업로드 검증 부재·inline 서빙(스텁) | Medium(잠재) | 정적 | R2 | P2 |
| F-04-010 | web-common-impl·webui | 메뉴 저장형 XSS 경로·DOMPurify 우회 흔적 | Medium(잠재) | 정적 | R2 | P2 |
| F-04-011 | application.yml·SecurityConfig | 운영 프로필 부재·개방형 기본값 | **High(잠재)** | 정적+미확인 | R2 | P1 |
| F-04-012 | graphql-controller·data-jpa | GraphQL·검색 자원 제한 부족 | Medium | 정적 | R3 | P2 |
| F-04-013 | now-hr 엔티티 | DB unique·DBML 정합 이중 공백 | Medium | 정적 | R3 | P1 |
| F-04-014 | now-hr·공통 컨트롤러 | 물리 삭제·감사 사용자 미기록 | Medium | 정적 | R3 | P2 |
| F-04-015 | now-login | 카운트 비원자·expire 무가드·listValid 반전·ADR-0007 미구현 | Medium | 정적 | R2 | P1 |
| F-04-016 | now-hr 이벤트 | AFTER_COMMIT 감사 유실 허용 | Medium | 정적 | R3 | P2 |
| F-04-017 | 루트 빌드 구성 | 공급망 잔여(mavenLocal 우선·검증 부재·템플릿 전파) | Medium | 정적 | R2 | P2 |
| F-04-018 | JpaConfig | 기동 커넥션 누수 | Low | 정적 | R2 | P3 |
| F-05-001 | 루트 test | 실행 통제 부재(GenTest 1,542 포함) | Medium | 정적 | R3 | P1 |
| F-05-002 | 테스트 스위트 | 핵심 축 검증 공백(인증·테넌트 0건) | **High(검증 공백)** | 정적 | R3 | P1 |
| F-05-003 | am·hr 테스트 | 결함 은폐(키 복제·빈 본문·약단언) | Medium | 정적 | R3 | P1 |
| F-05-004 | am/login/ct/hr 엔티티 | 인덱스 공백(vs cms 31) | Medium(정적 위험) | 정적 | R3 | P2 |
| F-05-005 | cache·Async·스케줄러 | 다중 인스턴스 전제 부재·키 오타 5곳 | Medium | 정적 | R2 | P2 |
| F-05-006 | 서버 | 관측·헬스체크 부재(alive 매핑 없음) | Medium | 정적 | R2 | P2 |
| F-05-007 | yml·저장소 | 마이그레이션 부재·배포 기본값 데이터 소실 | **High(잠재)** | 정적 | R2 | P1 |
| F-05-008 | security-impl | bootJar 재현성 미검증 | Low~Medium | 미검증 | R1 | P2 |
| F-05-009 | SnsConfig | Google OAuth secret 커밋 | **High(잠재)** | 정적 | R3 | P1 |
| F-05-010 | client·gen 테스트 | 절대경로 3건·OS 편중 문서 | Medium | 정적 | R2 | P2 |
| F-05-011 | 루트 빌드 | 온보딩 재현성 부재(JDK 25 미문서화) | Medium | 정적 | R2 | P2 |
| F-05-012 | Git 운영·issue-tracker | Worktree 잔여·upstream·hook 부재·이슈 소스 3중 | Medium | 정적 | R2 | P2 |
| F-05-013 | .opencode·coding-agent | 지침 SSOT 드리프트(2벌·허위 모듈) | Medium | 정적 | R3 | P2 |
| F-06-001 | now-cm-gen 템플릿 | 생성자 네이밍 위반 — 생성물 확산 | Medium | 정적 | **R4** | P1 |
| F-06-002 | GLOSSARY-MAP·AGENTS §2 | AI 진입 경로 붕괴(10/11)·specs 미안내 | **High** | 정적 | R3 | P1 |
| F-06-003 | cache·persistence 가이드·-inter | 기준 모호성(캐시 3패턴·변환 괴리·javadoc 70.9%) | Medium | 정적 | R3 | P2 |
| F-06-004 | todaygit 명령 | 승인 게이트 정면 충돌(squash·무승인 merge) | **High** | 정적 | R3 | P1 |
| F-06-005 | 저장소 전체 | 자동 검증 전무(15종 자동 0) | **High(검증 공백)** | 정적 | R3 | P1 |
| F-06-006 | state·docs 4종 | 상태-승인 모순 6건·명명 위반 39건·tier 필드 부재 | Medium | 정적 | R2 | P2 |
| F-06-007 | batch-mode.md | 강제 중단 감지 메커니즘 부재 | Medium | 정적 | R2 | P2 |

**동일 원인 통합(작업 단위)**: 시크릿 3계열(F-01-001+F-04-007+F-05-009 → 회전·외부화 1건), prod 프로필(F-04-011+F-05-007 → 1건), GenTest 통제(F-02-009+F-05-001 → 1건), 문서 일치(F-01-002+F-06-002 → 1건). 상세 근거는 각 보고서 참조.

## 9. AI 권장 구현 목록 (§7.10)

| 프로젝트 | 실제 경로 | 참고할 패턴 | 적용 조건 |
|---|---|---|---|
| now-cms 전체 체인 | `now-cms-service-default`·`-persistence-jpa`·`-graphql-service-default-controller` | 가드·비관적 잠금·제약 정합·계약 테스트·감사 기록 | 신규 도메인 일반 기준 |
| now-cm-service | `AbstractCmService.java:33` | 최소 구현 부담·@Transactional 경계 | 계약 구현 표준 |
| now-cm-data-jpa | `AbstractJPAAdapter`·SearchParam | Criteria 파라미터화·청크 배치 | 파생 쿼리 금지와 세트 |
| now-hr 이벤트 | `HrGroupEventListener.java:41-48` | AFTER_COMMIT+@Async | 감사 이력 보강(F-04-016) 전 조건부 |
| 보고서 형식 | `aiworks/report/2026_11/task_m100_94_report.md`·`task_m100_135_report.md` | 구현/검증/NOT_RUN/미해결 구분 | 모든 작업 보고서 |
| 승인 기록 | `.scratch/workflow/state/task_github_129.md` | 승인 문장 인용+시각 | 모든 Batch 작업 |
| now-inter:security-impl(구조만) | `AbstractSecurityConfig` lambda DSL | SecurityFilterChain 구성 방식 | 취약점 수정(F-04-003 등) 이후 통째 참조는 제한 |

## 10. AI 참고 제한 목록 (§7.11)

| 프로젝트 | 실제 경로 | 제한 사유 | 제한 해제 조건 |
|---|---|---|---|
| now-cm-gen 템플릿 | `service_default.txt:30,36` 등 | 규칙 6 위반 생성(R4) | F-06-001 완료 |
| 서버 인코더 배선 | `CryptoConfig.java:91-95` | 단일 SHA-512 | F-04-001 완료 |
| HTTP 보안 구성 | `AbstractSecurityConfig:530,548` | permitAll 위임 | F-04-003 완료 |
| 회사 전환 액션 | `DefaultChangeCompanyRestHttpAction.java:50-77` | 소속 무검증 | F-04-004 완료 |
| 오류 응답 | `AbstractGlobalRestExceptionHandler:29-42` | e.getMessage 노출 | F-04-008 완료 |
| 메뉴 렌더링 | `AdminLTEPathNodeService.java:57-69` | 무이스케이프 | F-04-010 완료 |
| login 서비스 | `DefaultLoginInUserService.java:108-110` 등 | 필터 반전·무가드 | F-04-015 완료 |
| am 캐시 무효화 | `DefaultAmCacheInvalidationService.java:67-87` | 키 불일치 | F-04-005 완료 |
| now-inter:common-impl | `HrUserSolidCache` 등 | 도메인 구현 포함 | F-02-001 완료 |
| todaygit 명령 | `.opencode/commands/todaygit.md` | 게이트 충돌 | F-06-004 완료 |
| 구 스키마 사본 | login/share/corp/ct `resources/graphql/` | 발산·사일런트 실패 | F-02-003 완료 |
| docs/specs/now-cms GLOSSARY | `:10,23,64` | comp_oid 서술 충돌 | F-06-002 완료 |

## 11. 개선 계획 (§7.12)

### 기준 코드 사용 전 해결 (P1 — 순서대로)

| # | 프로젝트 | 개선 항목 | 발견 ID | 완료 검증 |
|---|---|---|---|---|
| 1 | .opencode/commands | todaygit 정정(단계별 commit만·승인 전제 명시) | F-06-004 | 명령 원문 게이트 정합 |
| 2 | CryptoConfig | PBKDF2 배선+재해시 마이그레이션 | F-04-001 | 저장 포맷 전환 확인 |
| 3 | security-impl·서버 | anyRequest 정책 반전·/cm requireAccess·사문화 필터 정리 | F-04-003 | 미등록 경로 401/403 |
| 4 | SnsConfig·yml·gradle.properties | 시크릿 3계열 회전·외부화 | F-05-009, F-04-007, F-01-001 | 저장소 시크릿 0건+회전 |
| 5 | 서버 yml | prod 프로필·ddl-auto validate·fail-fast | F-04-011, F-05-007 | prod 기동 시 스키마 보존 |
| 6 | now-cm-gen 템플릿 | 생성자 네이밍 수정(신규 도메인부터) | F-06-001 | 신규 생성물 위반 0건 |
| 7 | GLOSSARY-MAP·AGENTS §2 | 진입 경로 정정·specs 편입·cms 2원화 해소 | F-06-002, F-01-002 | 경로 전수 유효 |

### 기준 코드 신뢰성 강화

| # | 프로젝트 | 개선 항목 | 발견 ID | 완료 검증 |
|---|---|---|---|---|
| 8 | 저장소 전체 | 경량 게이트(pre-commit 파일명 린트·GenTest 차단 + CI 최소 + ArchUnit) | F-06-005, F-05-001 | 고의 위반 샘플 차단 |
| 9 | 테스트 스위트 | 은폐 테스트 수정+F-04 시나리오 테스트(인증 실패·테넌트 전환) | F-05-002, F-05-003 | 빠진 시나리오 상위 3종 존재 |
| 10 | now-am | fail-open 정책 반전 검토·캐시 키 단일화·세션 상태 반영 | F-04-002, F-04-005 | 권한 회수 즉시 반영 |
| 11 | 전환 액션·DataLoader·JpaConfig | 테넌트 3경로 보강(다중 스키마 활성화의 선행 조건)·커넥션 누수 | F-04-004, F-04-018 | 미소속 전환 거부·배치 스키마 일치 |
| 12 | now-hr | DBML-엔티티 unique·인덱스 정합(GenTest 승인 절차)·edit 잠금 | F-04-013, F-05-004 | hr 제약 전수 일치 |
| 13 | now-login | listValid 반전·expire 가드·트랜잭션 경계·ADR 상태 명시 | F-04-015 | 중복 expire 시 count 불변 |
| 14 | now-inter·도메인 | 허브 api 축소·죽은 의존·스키마 사본 54개 제거(존치 의도는 작업지시자) | F-02-001~003 | 빌드 변화 없음+사본 0건 |
| 15 | 비예외 도메인 DTO | compOid 드리프트 정리 또는 업무 조건 문서화 | F-02-006 | 비예외 도메인 compOid 0건(또는 예외 목록) |

### 장기 개선

| # | 프로젝트 | 개선 항목 | 발견 ID | 완료 검증 |
|---|---|---|---|---|
| 16 | 루트 빌드 | Version Catalog/BOM 일원화·유령 버전·mavenLocal·wrapper 체크섬·의존성 검증 | F-02-007, F-04-017 | ext-사용 1:1·검증 메타데이터 |
| 17 | 계약·스키마 | GraphQL @deprecated 정책·baseline 갱신·고아 모듈 정리 | F-02-008 | 스키마 변경 이력 규칙 |
| 18 | 서버 | actuator+micrometer·readiness 헬스체크·log4j2 롤오버 상한 | F-05-006 | 헬스 200·지표 노출 |
| 19 | cache·Async | 키 오타 정정·설정 외부화·ShedLock(다중 인스턴스 시) | F-05-005 | TTL 오버라이드 가능 |
| 20 | 문서·스킬 | 캐시/DTO 변환 가이드·module_rules 현행화·인수인계 형식 표준화 | F-06-003, F-05-013 | 중복 지침 0건 |
| 21 | Git 운영 | wt 잔여물·upstream·명명 위반 39건·상태 스키마 린트·tier 필드 | F-05-012, F-06-006 | 문서-실제 일치 검사 통과 |
| 22 | 온보딩 | JDK 25 설치·최소 검증 절차 문서·Gradle 성능 설정 | F-05-010, F-05-011 | 클린 환경 셋업 성공 |
| 23 | now-cm-gen | GenTest 태그·절대경로 제거·매뉴얼 §84 정정 | F-02-009 | 가드 후 전체 test 무부작용(샌드박스) |

## 12. 재평가 계획 (§7.13)

| 발견 ID | 대상 | 개선 완료 조건 | 필요한 검증 | 재평가 단계 |
|---|---|---|---|---|
| F-04-001/003/006/008/009 | 보안 경계 | 각 최소 개선안 | 부트 기동+인가 시나리오 실행 | 04(shared 재평가) |
| F-04-004 | 테넌트 | 3경로 보강 | 스키마 전환 실행(승인 시) | 04 → 활성화 전 소비 도메인 04 |
| F-04-013 | now-hr | 제약·인덱스 재생성 | hr 모듈 테스트·EXPLAIN | 03(hr)+04 |
| F-05-001/002/003 | 테스트 스위트 | 가드+시나리오 테스트 | 샌드박스 전체 test·실패 주입 | 05 |
| F-06-001 | 템플릿·신규 도메인 | 네이밍 수정+생성 | 신규 생성물 검사 | 03(신규 도메인)+06 |
| F-06-002 | 진입 문서 | 경로 정정 | 경로 전수 검사 스크립트 | 06 |
| F-06-004/005 | 통제·게이트 | 명령 정정+게이트 도입 | 고의 위반 차단 | 06 |
| 공통 기반 변경 시 | now-cm·now-inter 소비 도메인 | — | 영향 소비자 식별 후 | 해당 도메인 03~04 재평가 |

**미수행 영역의 후속 평가**: 개별 프로젝트 03~06(권장 순서: now-cm/now-inter/서버 → login/hr → cms(완료 상태 재확인) → share/am → corp/ct). corp/ct는 상세 미평가로 본 종합에서 "판단 보류"를 유지한다.

## 13. 실행 기록 및 남은 확인 (§7.14)

- **실제 실행한 검증**: 전 단계 정적 분석(전수·상세·표본 수준은 각 보고서 명시) + 오케스트레이터 직접 재검증 26건(각 단계 종료 시) + 본 단계 제한 재검증(settings.gradle include 122개 전수 확인, 발견 통계 재집계 — P1 20→19 정정).
- **미실행 검증**: 빌드·테스트 일체(작업지시자 결정: 정적 평가만 — 승인 제한), GenTest, 부트 기동, 스키마 전환, 공격 검증.
- **실행 실패 원인**: 없음(실행 자체 미수행 — 원인 분류 '승인 제한').
- **추가 승인 필요 사항**: ① 무부작용 빌드 1회(`projects`·루트 `build` 성공·`security-impl` bootJar — F-05-008 해소), ② hr 제약 재생성을 위한 승인된 GenTest 1회, ③ 개별 도메인 03 평가 착수, ④ 개선 계획 1~7건의 구현 승인(별도 작업).
- **미확인 프로젝트**: corp/ct 상세 구현, share·am 잔여 모듈 상세, now-cm 미심층 22개 모듈의 B/G/K.
- **미확인 보안 경계**: am_resource 시드 등록률(F-04-002 영향폭), 레거시 로그인 라우팅(B-4), is_admin 파라미터 신뢰(B-5), 배포 구성 오버라이드(F-04-011 실효).
- **작업 트리 상태**: 평가 결과 파일만 생성·갱신. 외부 미커밋 변경(`project-eval.md`, `docs/evaluation/`)은 보존 — 작업지시자 확인 요청 유지.

## 14. 최종 판정 요약

두 개의 핵심 질문에 대한 결론:

1. **현재 프로젝트는 안정적으로 개발·검증·운영할 수 있는가?** — **개발은 안정적(구조·계약·계층 실증), 검증·운영은 미흡.** 검증은 CI·안전망 부재로 신뢰 불가(D2/F-05-001~003), 운영은 prod 프로필·마이그레이션·관측 부재로 준비 안됨(I1/F-04-011·F-05-006~007). "운영 전 개선 필요."
2. **AI가 문서와 구현을 참고해 좋은 설계·안전한 구현을 일관되게 재현할 수 있는가?** — **조건부 적합.** 코드 표준 준수는 우수(var·파생쿼리 0건, cms 기준 사례)하나 ① 진입 문서가 실제 지식으로 연결되지 않고(F-06-002), ② 생성 템플릿이 규칙 위반을 확산하며(F-06-001, R4), ③ 승인 게이트를 문서로만 지키는 구조(F-06-004/005)에서 "일관된 재현"은 규칙을 지키는 에이전트에 한해서다.

**종합 판정 제한 사항 적용(EVAL-07 §3)**: 중대한 인증·인가 결함(F-04-001/003)·핵심 보안 경계 검증 근거 부족(F-05-002)·생성 템플릿 반복 결함(F-06-001 R4)은 다른 영역의 강점(DIP·cms·준수율)으로 상쇄하지 않는다. 개선 계획 1~7(§11 1단계) 완료 후 04·06 재평가로 판정 상향이 가능하다.
