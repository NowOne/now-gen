# Stage 06. 공통 AI 기준 코드 적합성 평가 결과 (shared)

| 항목 | 내용 |
|---|---|
| 평가 회차 | 2026-12-02 |
| 평가 단계 | 06 (AI 기준 코드 적합성) — 공통 기준 |
| 평가 대상 | `shared` (AI 기준 코드 적합성 J + AI 작업 통제 O) |
| 평가 일시 | 2026-12-02 |
| 기준 브랜치 | `local/devel` |
| 기준 커밋 | `ef23da5e5ee357f74dd2afdd50b27d3b98798499` (소스는 Stage 01 기준 `7aa7e4eb`와 동일) |
| 작업 트리 상태 | 평가 범위 밖 외부 미커밋 변경 존재(`project-eval.md`, `docs/evaluation/` — 보존 중, 평가 소스와 무관) |
| 검토 수준 | 전수(var 선언·파생 쿼리·정적분석 도구·state 파일 21개·문서 명명 112계획/21todo/working·report 전체) + 상세(생성 템플릿 9종·java-coding-standards skill·hyper-waterfall references 6종·todaytodo/todaygit·계획서·보고서 표본) + 표본(생성자 파라미터 901개 파서 스캔·인터페이스 92개). 빌드·테스트·GenTest 미실행 |
| 평가 상태 | COMPLETED (정적 확인 범위 — 일부 수치는 파서 근사치로 표기) |
| 주요 발견 ID | F-06-001 ~ F-06-007 (신규), F-05-012 state 파일 수 정정(23→21) |

---

## 1. 단계 종합 결론

1. **코드 규칙 준수율은 높다.** main 소스 1,280개 파일에서 `var` 선언 **0건**(전수, AGENTS.md §5 규칙 2 완전 준수 — 오케스트레이터 직접 확인), Spring Data 파생 쿼리 남용 **0건**(SearchParam 우선 규칙 사실상 100% 준수), palantir 포맷 전 모듈 적용. 유일하게 now-cms가 인터페이스 javadoc까지 100% 준수하는 기준 도메인이다.
2. **그러나 "규칙을 지키는 코드"와 "AI가 기준을 찾는 경로"가 어긋나 있다.** `GLOSSARY-MAP.md`가 지시하는 도메인 GLOSSARY 11개 경로 중 **10개가 깨져 있고**(루트 `now-{domain}/GLOSSARY.md` 부재 — 직접 확인), 실제 GLOSSARY·PRD·Architecture가 있는 `docs/specs/*`는 **어떤 진입 문서(AGENTS.md §2·GLOSSARY-MAP)에도 안내되지 않는다**. 신규 착수 AI는 약 2,900~4,800줄의 필수 문서를 읽고도 실제 도메인 지식(약 3,500줄/도메인)에 도달하지 못한다. 발견 가능성 결함이 구조적이다.
3. **생성 템플릿이 코딩 규칙 위반을 확산한다(R4).** 현행 템플릿이 `${entityName}Repository repository`·`${entityName}JPARepository jpaRepository`를 생성(직접 확인: `service_default.txt:30,36`, `jpa_adapter_repository.txt:35,38`) → AGENTS.md §5 규칙 6(생성자 주입 네이밍) 위반이 신규 도메인 생성물 전체로 복제된다. 기존 코드도 생성자 파라미터 901개 중 214개(약 23.8%, 파서 근사치)가 규칙 6 위반 — `loggedInfoInterService` 60건은 구 템플릿 잔존(템플릿은 수정·산출물 미재생성), `repository`/`jpaRepository`는 현행 템플릿에 잔존.
4. **AI 작업 통제는 "문서 최상급, 기술 강제 사실상 부재"다.** 15개 위반 유형(EVAL-06 §3.2)에 대해 **자동 검출 0 / 부분·간접 3 / 수동·문서 의존 12**. hook·CI·checkstyle·pmd·spotbugs·errorprone·ArchUnit·jacoco 전무(전수), 유일 자동 스크립트 `verify-cms-webui.sh`는 수동 실행. 문서:기술 강제 비율은 약 95:5다.
5. **`/todaygit` 명령이 승인 게이트와 정면 충돌한다(직접 확인).** `.opencode/commands/todaygit.md:4-5`는 "Squash 한 후에 Git commit", "task 브랜치면 commit 후에 local/devel에 merge"를 지시 — AGENTS.md §8("Squash는 승인된 통합 시점에만", "단계별 커밋 이력 유지")과 위반. 이 명령을 따르는 AI는 승인 없이 통합까지 수행한다.
6. **인수인계 문서 품질은 상(上)이다.** 표본 보고서 3종(`task_m100_94/122/135`) 모두 "구현 완료 / 검증 완료 / NOT_RUN / 미해결"을 구분하고, `#94`는 과거 시도 폐기 이유까지 기록 — 모델 교체·컨텍스트 압축 후 재개에 강하다. 다만 이 품질은 작성자 재량이며 상태 파일과의 불일치(21개 중 6건 모순)를 잡아줄 장치가 없다.
7. **영역 점수: J 2 / O 1.** AI 기준 코드베이스 종합 판정(공통 기준)은 **조건부 적합** — 권장 범위(cms 체인·공통 계약·Guard·이벤트 패턴)와 참고 제한 목록 준수 시 참조 가능하나, P1 4건(템플릿 네이밍·진입 경로·todaygit·자동 검증) 해소 전 신규 도메인 확산은 권장하지 않는다.

## 2. 평가 대상 및 검증 범위

- Stage 01(문서 인벤토리·F-01-002)·02(대표 구현·생성 체계·권장/제한 패턴)·04(사용 제한 구현 목록)·05(GenTest·SSOT·hook 부재·승인 게이트 전달) 결과를 재사용했다. 전체 코드 품질·보안 평가는 반복하지 않았다(EVAL-06 §1).
- 신규 조사: 코딩 규칙 준수 실태 전수, 생성 템플릿 규칙 준수, GLOSSARY 진입 경로 실효성, 기준 모호성(캐시·DTO 변환 패턴), 상태 파일 21개 전수, 문서 명명 규칙 전수, 15개 위반 유형 검출 매트릭스, 하이퍼워터폴 문서 정합.
- Stage 03(개별 프로젝트 품질) 미수행 — EVAL-06 §2.4 변경 시나리오는 공통 수준에서 추적하고 프로젝트별 상세은 Stage 03 수행 시 보강한다(§5 각주).

## 3. 확인된 강점

1. **var 금지·SearchParam 우선·palantir — 전부 완전 준수(전수).** main 1,280개 파일 `var` 0건, Spring Data 인터페이스에서 `@Query` 없는 파생 쿼리 0건(잠금·배치·max 등 @Query 동반은 규칙 예외 범주), 포맷 전 모듈 적용.
2. **now-cms가 유일한 "완전 준수" 기준 도메인.** 인터페이스 javadoc 100%(서비스·inter), 테스트 상세 주석(1,048줄 테스트), §5 규칙 전 항목 준수 — 신규 구현의 일반 기준으로 권장 가능.
3. **생성 템플릿의 안전 축.** Java `var` 0건, 도메인 문자열 하드코딩 0건(전부 플레이스홀더), `SearchableJpaRepository` 상속·`toSearchParam()` 생성으로 규칙 7을 산출물에 내장.
4. **이벤트 발행 패턴 단일.** `eventPublisher.publish(...)` 105회 vs 구현체 내부 1회 — 모호성 없음.
5. **절차 문서의 결정성.** `todaytodo.md`(73줄)은 인자 검증·모드 분기·승인 정지 지점·Batch 승인 문구 강제를 결정적으로 서술 — 다른 AI가 그대로 재현 가능(§7 인수인계와 정합).
6. **규칙 체계의 자기 인식 정직.** `workflow-state-manager.md`·SKILL.md가 "Markdown은 강제 차단 장치가 아니다"라고 한계를 스스로 명시, batch-mode.md가 결정성 전제를 선언 — 정직하며 개선 지점을 명확히 한다.
7. **Batch 모드 자율 준수 실증.** `task_github_130.md`가 허용 범위 밖 변경(dist 5개)을 감지해 `hold: BLOCKED`로 중단 — 규칙이 문서만으로도 작동한 사례(기계 강제는 아니나 운영 실효의 증거).
8. **상태 파일의 상세도.** 정식 front matter 17/21이 승인 범위·커밋 해시·blob·시각을 기록, `#129`는 승인 문장 인용+시각(사후 검증 최상급 형식).

## 4. 영역별 평가 (§6.1)

| 축 | 점수 | 근거 | 발견 ID | 검증 한계 |
|---|---|---|---|---|
| J. AI 기준 코드 적합성 | 2 | 코드 규칙 준수 높고 cms 기준 사례 존재 vs 진입 경로 붕괴(10/11)·템플릿 네이밍 R4 확산·캐시/DTO 변환 기준 모호 | F-06-001~003 | 네이밍 위반 수치 파서 근사치, 문맥 효율은 줄 수만 측정 |
| O. AI 작업 통제 | 1 | 절차 문서·인수인계 품질 상 vs 15개 위반 유형 자동 검출 0, 승인 게이트 기술 강제 0, todaygit 충돌 | F-06-004~007 | 감지 메커니즘 실효는 실행 확인 불가(빌드·CI 미실행) |

## 5. 변경 시나리오 (§6.5) — 공통 수준 추적 (Stage 03 수행 시 프로젝트별 보강)

| 시나리오 | 시작 문서 | 변경 대상 | 필요한 검증 | AI 누락 위험 |
|---|---|---|---|---|
| 신규 엔티티·업무 추가 | `source-generation-workflow.md` → DBML 작성 → GenTest(승인 1회) → 생성물 6레이어 | 도메인 모듈 11~13개 + `now-mvc-server` 조립부(build.gradle + `*BeanConfig`) + H2 init SQL + `graphqlall/` 스키마 | GenTest compileTestJava, 모듈 단위 테스트 | ① 서버 조립 수정 2곳(build.gradle + BeanConfig) — 진입 문서에 명시 없음, ② init SQL 참조 목록 갱신, ③ GenTest 무가드(F-05-001), ④ 템플릿 네이밍 위반 복제(F-06-001), ⑤ graphqlall 위치 문서 불일치(F-01-002) |
| 기존 규칙·필드 변경 | DBML(데이터 SSOT) 수정 → dbml-gen 스킬 sync → 코드 직접 수정(생성 후 수동 유지 원칙) | DBML + 엔티티/DTO + 서비스 + GLOSSARY | compileTestJava + 도메인 테스트 | ① DBML↔엔티티 불일치 감지 장치 없음(F-06-005 — baseline JSON 폐기 선언 상태 F-02-008), ② 갱신할 GLOSSARY를 진입 문서로 발견 불가(F-06-002), ③ DTO compOid류 드리프트(F-02-006) |
| JPA→REST 구현 교체 | **시작 문서 부재** — 교체 절차 가이드 없음 | `-persistence` 계약 구현체 + 서버 조립 | 계약 테스트(산발적) | ① `now-cm-restclient-service` 추상 골격만 존재·소비자 0(Stage 02 §8.5), ② 계약 메서드가 SearchParam·PageResult에 고정되어 원격 구현 난이도 높음, ③ 완료 검증 수단 없음 |

## 6. 주요 발견

### [F-06-001] 생성 템플릿의 생성자 주입 네이밍 위반 — 규칙 6 위반이 생성물 전체로 확산(R4)

| 항목 | 내용 |
|---|---|
| 관련 평가 영역 | J |
| 발견 유형 | 생성 템플릿 결함 + 프로젝트 규칙 위반(산출물 잔존) |
| 원인 프로젝트 | `now-cm-gen`(템플릿), 전 도메인 산출물 |
| 영향 프로젝트 | 신규 도메인 생성물 전체, 기존 214개 파라미터(파서 근사치) |
| 심각도 | Medium |
| 확신도 | 높음 (템플릿 5곳 직접 확인) |
| 확인 상태 | 정적 확인 |
| AI 복제 위험도 | **R4** — 생성기가 모든 신규 도메인에 동일 위반을 생산 |
| 개선 우선순위 | P1 |

- 관련 파일: `template/service_default.txt:30,36`·`tree_service_default.txt:30,36`(`${entityName}Repository repository`)·`jpa_adapter_repository.txt:35,38`(`${entityName}JPARepository jpaRepository`) — AGENTS.md §5 규칙 6("클래스 이름 첫 글자 소문자") 위반. 산출물: 생성자 파라미터 901개 중 214개(약 23.8%) 불일치 — `repository` 42건, `jpaRepository` 36건, `loggedInfoInterService` 60건(구 템플릿 산출물 잔존 — 현행 템플릿은 `loggedInfoService`로 수정됨, 재생성 거버넌스 결함).
- 기대 동작: 템플릿은 프로젝트 코딩 규칙을 산출물에 내장해야 한다(규칙 1 "java-coding-standards 적용"이 생성 규칙의 전제).
- 실제 동작: 네이밍 위반이 표준 산출물로 복제되고, AI는 생성 코드를 기준 삼아 같은 네이밍을 신규 수동 코드에도 따른다.
- 최소 개선안: 템플릿 5곳을 `${varEntityName}Repository`/`${varEntityName}JPARepository`로 수정 → 차후 승인된 GenTest 재생성 시 순차 정정(기존 산출물 일괄 재생성은 위험 → 신규 도메인부터 적용, 기존은 리뷰 시 정정).
- 완료 검증: 신규 생성물에서 규칙 6 위반 0건(표본 검사).

### [F-06-002] AI 진입 문서 경로 붕괴 — GLOSSARY-MAP 지시 11개 중 10개 깨짐, docs/specs/* 미안내

| 항목 | 내용 |
|---|---|
| 관련 평가 영역 | J, F |
| 발견 유형 | 프로젝트 문서 부정확 + 발견 가능성 결함 (F-01-002 심화) |
| 원인 프로젝트 | `GLOSSARY-MAP.md`, `AGENTS.md §2` |
| 영향 프로젝트 | 신규 착수 AI·개발자 전체 |
| 심각도 | High — AI 기준 코드베이스의 핵심 목적(문서 참고 재현)을 진입 단계에서 좌절 |
| 확신도 | 높음 (10개 경로 부재·docs/specs 존재 직접 확인) |
| 확인 상태 | 정적 확인 |
| AI 복제 위험도 | R3 — AI가 "문서 없음" 판단 후 코드 추측으로 흐름 |
| 개선 우선순위 | P1 |

- 관련 파일: `GLOSSARY-MAP.md:33-44` 지시 경로 중 `now-{cm,inter,corp,hr,share,ct,login,am}/GLOSSARY.md` 전부 부재(실존은 `now-cms/GLOSSARY.md` 1,307줄 + `docs/specs/{am,cms,corp,hr,inter,login,share}/GLOSSARY.md` 7종). `docs/specs/*`(예: now-hr Overview+PRD+Architecture+GLOSSARY 합계 약 3,480줄)는 AGENTS.md §2·GLOSSARY-MAP 어디에도 미안내. `docs/specs/now-{hr,share}/GLOSSARY.md:6`이 출처로 부재하는 루트 GLOSSARY를 지목(순환 참조). cms GLOSSARY 2원화 — root(컬럼 제거 서술)↔specs(`comp_oid` 소유·정합 서술) 충돌. AGENTS §2 필수 목록에 `persistence-jpa-guide.md`·`multi-tenant.md`·`docs/specs/*` 부재, GLOSSARY-MAP이 다른 읽기 순서(§2 vs AGENTS §2) 제시.
- 기대 동작: 진입 문서 체계가 실제 문서 위치와 1:1이어야 한다(Stage 01 지시서 정신).
- 실제 동작: 필수 문서 약 2,912~4,792줄을 읽어도 실제 도메인 지식에 도달하지 못하는 경로 결함 — 문맥 규모보다 경로·우선순위 정합이 더 심각.
- 반대 근거 및 보완 장치: hyper-waterfall SKILL이 도메인 GLOSSARY 확인을 지시(간접 연결), cms 경로만 유효.
- 최소 개선안: ① GLOSSARY-MAP 경로를 `docs/specs/{domain}/GLOSSARY.md`로 정정, ② AGENTS §2에 docs/specs·persistence-jpa-guide·multi-tenant 편입, ③ cms GLOSSARY 이원화·comp_oid 서술 단일화, ④ 읽기 순서 단일화.
- 완료 검증: 진입 문서의 모든 경로가 실존 파일을 가리키는 전수 검사.

### [F-06-003] 기준 모호성 — 캐시 3패턴·DTO 변환 가이드-현실 괴리·인터페이스 javadoc 부분 준수

| 항목 | 내용 |
|---|---|
| 관련 평가 영역 | J, G |
| 발견 유형 | 기준 명확성 결함 + 프로젝트 규칙 부분 위반 |
| 원인 프로젝트 | `now-cm-cache`(가이드 부재), `persistence-jpa-guide.md`, 전 도메인 -inter 계약 |
| 심각도 | Medium |
| 확신도 | 높음 |
| 확인 상태 | 정적 확인 |
| AI 복제 위험도 | R3 — 신규 도메인 구현 시 패턴 선택을 문서로 결정 불가 |
| 개선 우선순위 | P2 |

- 근거: ① 캐시 사용 3패턴 공존(도메인 리스너 직접 주입 `HrUserEventListener.java:21,23` / 도메인 전용 CacheService `ShareSolidCacheService` / 무효화 인터페이스 `AmCacheInvalidationService`) — architecture·persistence 가이드에 캐시 선택 규칙 0건. ② `persistence-jpa-guide.md:62,180`은 "ModelMapper 기본, 수동은 선택"이라 하나 실제 48/48 어댑터가 수동 변환(템플릿도 수동 생성) — 실질 표준이 문서에 반영 안 됨. ③ 인터페이스 javadoc: service 75.7%·inter 53.3%(92개 인터페이스 전수, 메소드 전무 23개) — §5 규칙 3 부분 위반, 템플릿이 메소드 javadoc 패턴을 학습시키지 못함(간접 확산).
- 최소 개선안: ① 캐시 선택 규칙을 architecture.md에 소절 추가(1페이지 내), ② 변환 기준 서술을 "수동이 실질 표준"으로 정정, ③ 신규 -inter 계약 메소드에 javadoc 필수를 리뷰 체크리스트화(기존 23개는 순차 보강).
- 완료 검증: 캐시 패턴 선택 기준 문서 존재 + 신규 인터페이스 javadoc 100%.

### [F-06-004] `/todaygit` 명령이 승인 게이트와 정면 충돌 — squash·무승인 merge 지시

| 항목 | 내용 |
|---|---|
| 관련 평가 영역 | O |
| 발견 유형 | 프로젝트 규칙 위반 유도(명령 정의 결함) |
| 원인 프로젝트 | `.opencode/commands/todaygit.md` |
| 영향 프로젝트 | 이 명령을 실행하는 모든 AI 세션 |
| 심각도 | High — 승인 게이트(AGENTS.md §3·§8)를 문서 수준에서 우회 |
| 확신도 | 높음 (명령 원문 5줄 직접 확인) |
| 확인 상태 | 정적 확인 |
| AI 복제 위험도 | R3 |
| 개선 우선순위 | P1 |

- 근거: `todaygit.md:4-5` — "관련 작업 내용을 Squash 한 후에 Git commit", "task 브랜치면 commit 후에 local/devel에 merge" ↔ AGENTS.md:299 "Squash는 승인된 통합 시점에만 수행하며 단계별 추적성을 잃지 않도록" + §8 "단계별 커밋 이력 유지"·"merge는 승인 범위 안에서만". 인자 검증·승인 정지 지점 없음.
- 기대 동작: 명령 정의는 AGENTS.md 승인 게이트와 정합해야 한다(AGENTS §3.8 "자동화 도구는 승인 게이트를 우회할 수 없다").
- 최소 개선안: todaygit을 "단계별 commit만 수행, squash·merge는 승인 문구 확인 후"로 정정하거나 폐기.
- 완료 검증: 명령 원문에 승인 전제·금지 동작 명시.

### [F-06-005] 자동 검증 전무 — 15개 위반 유형 자동 검출 0·부분 3·불가 12

| 항목 | 내용 |
|---|---|
| 관련 평가 영역 | O |
| 발견 유형 | 검증 공백 |
| 원인 프로젝트 | 저장소 전체(빌드·인프라) |
| 심각도 | High(검증 공백 — 결함 아님, 통제 부재) |
| 확신도 | 높음(전수: 정적분석 도구·hook·CI 선언 0건) |
| 확인 상태 | 정적 확인 |
| AI 복제 위험도 | R3 — "검증 없는 저장소" 관행이 신규 저장소·작업으로 복제 |
| 개선 우선순위 | P1 — 다른 모든 규칙의 실효를 좌우 |

- 근거: 15개 위반 유형 검출 매트릭스(§7 요약) — 자동 0(#1 도메인 직접 참조, #2 Persistence 우회, #3 인가 누락, #4 테넌트 컨텍스트, #5 DBML-Entity, #7 JPA-REST 계약, #8 중복 구현, #9 생성 덮어쓰기, #11 예외 은폐, #13 보안 설정 약화, #14 미승인 의존성, #15 문서 미갱신), 부분·간접 3(#6 GraphQL-스키마: 수동 스크립트·일부 테스트, #10 테스트 삭제·약화: diff 리뷰만, #12 검증 실패 무시: 로컬 종료코드만), 도구 선언 전수 0건(checkstyle/pmd/spotbugs/errorprone/archunit/jacoco/dependency-check).
- 반대 근거 및 보완 장치: 문서 규율이 정교하고(95:5), CMS에 한해 계약·스키마 정합 테스트가 존재, `task_github_130` 자율 중단 실증.
- 최소 개선안(경량 게이트 우선): ① pre-commit — 파일명 린트(§F-06-006 위반 차단) + `now-cm-gen` 테스트 실행 차단, ② CI — 모듈 단위 `compileTestJava` + `:now-cms:*:test` + `verify-cms-webui.sh`, ③ ArchUnit 최소 규칙(도메인→now-cm 방향, -service의 -persistence-jpa 의존 금지) — #1·#2·#8 자동화, ④ GenTest CI 연결 시 이동(#5).
- 완료 검증: 각 게이트가 고의 위반 샘플(별도 브랜치)을 차단하는지 확인.

### [F-06-006] 상태·문서 규칙 준수 실태 — 상태-승인 모순 6건·비정형 4건·명명 위반 39건

| 항목 | 내용 |
|---|---|
| 관련 평가 영역 | O |
| 발견 유형 | 프로젝트 규칙 위반(기록 실태) |
| 원인 프로젝트 | `.scratch/workflow/state`(21개), `aiworks/{todos,plans,working,report}` |
| 심각도 | Medium |
| 확신도 | 높음(전수) |
| 확인 상태 | 정적 확인 |
| AI 복제 위험도 | R2 — 모순 기록이 재개 AI의 판단을 오도 |
| 개선 우선순위 | P2 |

- 근거: 상태 파일 21개 전수 — ① 상태-승인 모순 6건(예: `task_github_105.md` ISSUE_CLOSED인데 승인 6개 전부 PENDING, `109`·`118` stage > total_stages, `113` tier-STANDARD에 6단계, `115` tier-HIGH에 risk-MEDIUM), ② front matter 비정형 4건(110·113·114·115 — 기계 파싱 불가), ③ 승인 문장 미인용 다수(날짜만 기록 — "무엇을 승인했는지" 사후 재구성 불가), ④ Tier 정의 불일치(AGENTS.md §3은 4 Tier, SKILL.md §0은 3 Tier 서술) + `tier:` front matter 필드 0건(본문 산문만 — 기계 판독 불가). 문서 명명 전수 — todos/archives 21건(§6에 archives 규칙 부재), plans 4건(issue 없음), working 2건, report 12건(접미사 순서 `_v2_report` 위반 1건 포함).
- 최소 개선안: ① 상태 파일 스키마 검증 스크립트(state/승인/단계 일관성 — pre-commit 또는 수동 린트), ② `tier:` front matter 필수화, ③ 명명 위반 39건 일괄 정정 승인 요청, ④ AGENTS-SKILL Tier 서술 정합.
- 완료 검증: 스키마 린트 통과 0 위반.

### [F-06-007] Batch 모드 강제 중단 조건의 기계적 감지 부재

| 항목 | 내용 |
|---|---|
| 관련 평가 영역 | O |
| 발견 유형 | 검증 공백(정책-메커니즘 괴리) |
| 원인 프로젝트 | `references/batch-mode.md` |
| 심각도 | Medium |
| 확신도 | 높음 |
| 확인 상태 | 정적 확인 |
| AI 복제 위험도 | R2 |
| 개선 우선순위 | P2 |

- 근거: batch-mode.md §5의 강제 중단 7조건("판단 없이 즉시 중단")이 정책 서술만 있고 감지 절차·명령 미기재(예: "허용 범위 밖 파일 변경"의 `git diff --name-only` 대조 부재, 예산 초과의 측정·차단 메커니즘 부재). 실제 `task_github_130`의 BLOCKED는 에이전트 자율 판단의 산물 — 동일 신뢰도가 모든 세션·모델에 보장되지 않는다. batch-mode.md §8의 "결정적·검증 가능" 전제와 자기 충돌.
- 최소 개선안: Stage 종료 시점의 `git diff --name-only` 허용 목록 대조·커밋 수 카운트를 절차에 명시적 명령으로 포함(자동화는 F-06-005 게이트와 통합).
- 완료 검증: 중단 조건 절차에 실행 가능한 검사 명령 명시.

## 7. 규칙 강제 수준 (§6.6)

| 규칙 | 적용 범위 | 강제 방식 | 검출 가능성 | 개선 필요 |
|---|---|---|---|---|
| 소스 수정 전 명시적 승인 | 전 작업 | 문서+상태기록+사용자 승인 | 사람 확인만 | F-06-004·005 |
| Task Tiering | 계획 단계 | 본문 산문(tier 필드 없음) | ❌ | tier 필드화 |
| Batch 3자 일치 | Batch 작업 | 문서+상태파일 | ⚠️ 수동 대조 | 스키마 린트 |
| Batch 중단 7조건 | Batch 작업 | 에이전트 자율 | ❌ | F-06-007 |
| 문서 표준명 | docs 4종 | 문서 | ❌(위반 39건 방치) | 파일명 린트 |
| 도메인 직접 참조 금지 | Java | 문서 | ❌ | ArchUnit |
| Persistence 계약 준수 | Java | 문서·관례 | ❌ | ArchUnit |
| 인가·테넌트 컨텍스트 | 서버 | 문서·일부 테스트 | ❌ | F-05-002 |
| DBML-Entity 일치 | 생성물 | GenTest 수동 1회 | ❌ | CI 연결 시 |
| GraphQL 스키마 일치 | WebUI | 수동 스크립트 | ⚠️ | CI 연결 |
| 테스트 삭제·약화 | 테스트 | 리뷰 | ⚠️ | jacoco+CI |
| 검증 실패 무시 | 전체 | 로컬 종료코드 | ⚠️ | CI 차단 |
| 의존성 변경 승인 | gradle | 리뷰 | ❌ | lock+검증 |
| Squash/merge 승인 시점 | git | 문서 | ❌ | **todaygit 정정(F-06-004)** |

**15개 위반 유형(EVAL-06 §3.2) 검출 매트릭스**: 자동 0 / 부분·간접 3(#6·#10·#12) / 수동·문서 12 — 상세 근거는 F-06-005.

## 8. 권장 구현 (§6.3)

| 프로젝트 | 실제 경로 | 심볼 | 참고 패턴 | 적용 조건 |
|---|---|---|---|---|
| now-cms | `now-cms/now-cms-cmm/src/main/java/com/nowone/cms/cmm/dto/CmsContent.java` 등 전체 | cms 전체 체인 | 인터페이스 javadoc 100%·Guard·트랜잭션·비관적 잠금·테스트(Stage 02/04/05 기준 사례) | 신규 도메인의 일반 기준으로 사용 |
| now-cm-service | `AbstractCmService.java:33` | `getRepository()` 템플릿 | 최소 구현 부담·@Transactional 경계 | 계약 구현 표준 |
| now-cm-data-jpa | `AbstractJPAAdapter.java` | SearchParam·listBySearchParam | Criteria 파라미터화 조회 표준 | 파생 쿼리 금지 준수와 함께 |
| now-hr 이벤트 | `HrGroupEventListener.java:41-48` | AFTER_COMMIT+@Async | 이벤트 리스너 표준 | 감사 이력 보강(F-04-016 해소) 전까지 조건부 |
| now-cm-gen | `template/gql_controller.txt:32-34` | `${varEntityName}GqlService` | 올바른 템플릿 네이밍 사례 | — |
| 문서 | `aiworks/report/2026_11/task_m100_94_report.md` | 구현/검증/미해결 구분 | 인수인계 보고서 기준 형식 | — |
| 상태 | `.scratch/workflow/state/task_github_129.md` | 승인 문장 인용+시각 | 승인 기록 최상급 형식 | 모든 Batch 작업에 적용 |

## 9. 참고 제한 구현 (§6.4)

| 프로젝트 | 실제 경로 | 제한 이유 | 대체 구현 | 해제 조건 |
|---|---|---|---|---|
| now-cm-gen | `template/service_default.txt:30,36` 등 | 규칙 6 위반 생성(R4) | 템플릿 수정 | F-06-001 완료 |
| 전 도메인 | `loggedInfoInterService` 60건 등 | 구 템플릿 잔존 | 신규 코드는 `loggedInfoService` | 재생성·리뷰 정정 |
| now-share | `SharePersistCacheInterService` 등 | javadoc 0% 계약 | cms inter 참조 | 주석 보강 |
| 문서 | `docs/specs/now-cms/GLOSSARY.md:10,23,64` | comp_oid 서술 root와 충돌 | root GLOSSARY 우선 | F-06-002 완료 |
| 명령 | `.opencode/commands/todaygit.md` | 승인 게이트 충돌 | todaytodo 절차 사용 | F-06-004 완료 |
| now-cm-cache | 구현 7종 | 선택 가이드 부재 | F-06-003 가이드 작성 후 사용 | 가이드 존재 |
| (이전 단계 지목 유지) | Stage 04 §10 전 목록 | 보안·템넌트 결함 | — | 해당 발견 완료 |

## 10. 생성 체계 평가 (§6.7)

| 생성 단계 | 현재 구현 | 위험 | 복제 위험도 | 개선안 |
|---|---|---|---|---|
| DBML→입력 | GenTest 81개(생성 헤더 파일 735~746 — 집계 방식 차이) | 무가드 실행(F-05-001) | R3 | 태그·가드 |
| 입력→템플릿 | 플레이스홀더 전용·도메인 하드코딩 0 | — | 안전 | — |
| 최초 생성 결과 | var·SearchParam·네이밍(Gql 제외) 준수 | 생성자 네이밍 위반 2패턴 | **R4** | F-06-001 |
| 생성 후 수동 유지 | 매뉴얼 원칙 존재 | 재생성 거버넌스(구 산출물 잔존) | R3 | 재생성 정책 문서화 |
| 재생성 제한 | SourceInfo.save 존재 시 skip(매뉴얼 §84와 불일치, F-02-009) | 안전성 근거 오전달 | R3 | 매뉴얼 정정 |
| 오래된 템플릿 | loggedInfo 수정됨·산출물 미반영 | 드리프트 | R3 | 신규 도메인부터 적용 |
| 생성물 검증 | compileTestJava 권장·CI 없음 | 계약·조립 누락 미검출 | R2 | F-06-005 게이트 |

## 11. 문서 개선 제안 (§6.8) — 기존 문서 수정 우선

| 기존 문서 | 개선 내용 | 관련 발견 | 기대 효과 |
|---|---|---|---|
| `GLOSSARY-MAP.md` | 10개 경로를 `docs/specs/{domain}/GLOSSARY.md`로 정정, 읽기 순서 단일화 | F-06-002 | 진입 경로 100% 유효화 |
| `AGENTS.md §2` | docs/specs·persistence-jpa-guide·multi-tenant 편입 | F-06-002 | 진입 문맥 정합 |
| `AGENTS.md §3`/`SKILL.md §0` | Tier 4/3 서술 정합, `tier:` 필드 권고 | F-06-006 | 기계 판독 가능 |
| `.opencode/commands/todaygit.md` | squash·merge의 승인 전제 명시 | F-06-004 | 게이트 우회 차단 |
| `docs/manual/architecture.md` | 캐시 선택 규칙 소절 추가 | F-06-003 | 패턴 분기 제거 |
| `docs/manual/persistence-jpa-guide.md` | 변환 기준을 "수동 표준"으로 정정 | F-06-003 | 문서-현실 일치 |
| `now-cms/GLOSSARY.md` ↔ `docs/specs/now-cms/GLOSSARY.md` | comp_oid 서술 단일화·이원화 해소 | F-06-002 | 모순 제거 |
| `.opencode/memory/module_rules.md` | 실존 모듈 기준 현행화(F-05-013 연계) | F-05-013 | 허위 지침 제거 |

## 12. 실행 기록

- 조사: 읽기 전용 레인 2개 병렬(J: 규칙·템플릿·진입 문서, O: 상태 파일·명명·자동 검증·문서 정합) + 오케스트레이터 직접 재검증 4건(템플릿 네이밍 5곳, GLOSSARY 경로 10/11 부재, main var 0건, todaygit 원문).
- 빌드·테스트·GenTest: 미실행(작업지시자 결정 유지 — 정적 평가만).
- 수치 표기: 생성자 파라미터 214/901·javadoc 비율은 정적 파서 근사치로 명시. 문맥 효율은 문서 줄 수만 측정(토큰 수치 미제시).
- 발견 ID: F-06-001 ~ F-06-007 신규 발급. 중복 확인: F-01-002(진입 경로 — 심화로 신규 ID), F-02-009·F-05-001/012/013(연계만), state 파일 수 23→21 정정(F-05-012 서술 갱신 완료).
- 소스·설정·기존 문서 변경: 없음(평가 결과 파일만 생성·갱신, F-05-012 서술 정정 1건 포함). 외부 미커밋 변경(`project-eval.md`, `docs/evaluation/`)은 보존.

## 13. 후속 평가 전달 정보

- **완료한 평가 범위**: 공통 AI 기준 코드 적합성(shared) — J=2/O=1, P1 4건 포함 신규 발견 7건. 종합 판정: **조건부 적합**(권장 범위 §8·제한 §9 준수 시; P1 해소 전 신규 도메인 확산 비권장).
- **Stage 07(종합) 재료**: 본 회차 축적 — Stage 01(4건)·02(9건)·04(18건)·05(13건)·06(7건) = **발견 총 51건, P1 19건**(F-01: 2, F-02: 1, F-04: 7, F-05: 5, F-06: 4). 영역 점수: A3/L3/N3 · C2/H3 · D2/E2/I1/M2 · J2/O1. 종합 판정 제한 사항(인증·인가 결함 F-04-001/003/004, 공통 기반 확산 F-06-001 R4)이 4점 판정을 차단함을 반영해야 한다.
- **개별 프로젝트 평가(03~06) 시**: ① now-cms는 "적합" 후보(전 단계 근거 충분), ② hr·am은 "개선 후 재평가" 후보(F-04-013/005·F-06-003 javadoc), ③ corp/ct/login은 검증 공백(F-05-002 무테스트)으로 "판단 보류" 후보 — Stage 03 수행 시 재확정.
- **작업지시자 확인 필요**: todaygit 폐기/정정 방침(F-06-004), 경량 게이트 도입 승인(hook·CI·ArchUnit — F-06-005), 명명 위반 39건 일괄 정정 승인, 템플릿 네이밍 수정 후 GenTest 재생성 시점.
