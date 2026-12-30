# now-share 분석 보고서 모음 (Index, v3)

> 이 폴더는 `now-share` 모듈에 대한 정적 코드 분석 결과를 정리한 문서 모음이다.
> - **v2** (2026-10-09): oracle(`ora-2`) + explorer(`exp-3`) 통합, **40개 발견**
> - **v3** (2026-10-12): 코드 리딩 기반 **보완 정밀 분석**, **15개 신규 발견** 추가 (총 55개)
> 분석 일자: 2026-10-09 ~ 2026-10-12 / 분석 대상 환경: Spring Boot 4.1.0 + JDK 25 LTS

## 문서 목록

| # | 문서 | 경로 | 내용 |
|---|------|------|------|
| 1 | 메인 분석 보고서 (v2) | [`analysis-now-share.md`](analysis-now-share.md) | **40개 발견 상세 (Before & After)**: §3.1-3.16 (F-01~F-16), §3.17-3.28 (N-01~N-12), §3.29-3.39 (#1~#13), §3.C Spring Boot 정오표. §4 우선순위 매트릭스, §5 절대 손대면 안 되는 영역, §6 1단계 액션 플랜 |
| 2 | 우선순위 매트릭스 & 액션 플랜 | [`priority-matrix-action-plan.md`](priority-matrix-action-plan.md) | 40개 발견의 P0/P1/P2/P3 분류, 우선순위별 작업 분할 가이드, 안전성 가드 v2 (강한 불변조건 / 계약 변경 관리 / 일반 내부 정리) |
| 3 | 보완 정밀 분석 보고서 (v3) | [`analysis-now-share-v3-supplement.md`](analysis-now-share-v3-supplement.md) | **신규 15개 발견 (NEW-01~NEW-15) + 3건 보완 (3.1~3.3)**: 코드 리딩 기반, 실제 코드 1:1 매핑 Before/After. 4가지 기준(코드악취/성능/ModernJava/예외처리)별 매트릭스 포함 |
| 4 | Spring Boot 4.0 + JDK 25 참고 | [`spring-boot4-jdk25-reference.md`](spring-boot4-jdk25-reference.md) | 리팩토링 시 참고할 JDK 25·Spring Boot 4.0·Spring Framework 7.0 신기능·Deprecated 항목 (정오표 적용됨) |

## 빠른 요약 (Top 발견, v3 통합)

| # | 발견 | 심각도 | 문서 |
|---|------|--------|------|
| **N-01** | History `edit/remove` 경로, append-only 정책 충돌 | **Critical 후보** | [상세 §3.17](analysis-now-share.md#317-critical-후보-n-01-history-editremove-경로--append-only-정책-충돌) |
| **N-03** | GraphQL `privateKey`·이력 payload 노출, 객체별 권한 미확인 | **High** | [상세 §3.19](analysis-now-share.md#319-high-후보-n-03-graphql-privatekey이력-payload-노출-객체별-권한-미확인) |
| **N-04** | 서버 키 REST 경로 서비스 상태 전이 우회 | **High** | [상세 §3.20](analysis-now-share.md#320-high-n-04-서버-키-rest-경로--서비스-상태-전이-우회) |
| **N-02** | 롤백 이력 `requestId/requestSeq/histChecksum` 재사용 | **High** | [상세 §3.18](analysis-now-share.md#318-high-n-02-롤백-이력--기존-requestidrequestseqhistchecksum-재사용) |
| #5 | SHA-256 `getBytes()` 기본 charset → 환경별 checksum 비결정적 | **High** | [상세 §3.33](analysis-now-share.md#333-high-5-sha-256-getbytes-기본-charset--환경별-checksum-비결정적) |
| #6 | `Collectors.toMap` merge 함수 누락 → 중복 키 시 전면 실패 | **High** | [상세 §3.34](analysis-now-share.md#334-high-6-collectorstomap-merge-함수-누락--중복-키-시-전면-실패) |
| #7 | 캐시 무효화 (`@CacheEvict`) 전면 부재 | **High** | [상세 §3.35](analysis-now-share.md#335-high-7-캐시-무효화-cacheevict-전면-부재) |
| #9 | `@Async` 이벤트 리스너 빈 미등록 | **High** | [상세 §3.36](analysis-now-share.md#336-high-9-async-이벤트-리스너-빈-미등록) |
| N-08=#10 | `MAX+1` read-modify-write, 동시 롤백 버전 중복 | **High** | [상세 §3.24](analysis-now-share.md#324-high-n-08-10-max1-read-modify-write--동시-롤백-버전-중복) |

### v3 신규 (코드 리딩 보완)

| # | 발견 | 심각도 | 문서 |
|---|------|--------|------|
| **NEW-02** | `DefaultShareEventHistoryService.add` actor 정보·requestSeq=1 하드코딩 | **High** | [상세 §2.2](analysis-now-share-v3-supplement.md#22-high-new-02-defaultshareeventhistoryserviceadd---actor-정보-누락-requestseq-하드코딩) |
| **NEW-03** | `DefaultShareHistoryService.rollback` self-invocation, @Transactional 무효화 | **High** | [상세 §2.3](analysis-now-share-v3-supplement.md#23-high-new-03-defaultsharehistoryservicerollback---self-invocation으로-transactional-무효화) |
| **NEW-04** | `DefaultShareCodeService.add` getLastChild N+1, race condition | **High** | [상세 §2.4](analysis-now-share-v3-supplement.md#24-high-new-04-defaultsharecodeserviceadd---getlastchild의-n1-쿼리--race-condition) |
| **NEW-05** | `ShareHistoryEntity` AbstractEntity 미상속, 인덱스 부재 | **High** | [상세 §2.5](analysis-now-share-v3-supplement.md#25-high-new-05-sharehistoryentity---inserttime만-직접-선언-다른-필드는-abstractentity-미상속) |
| **3.2** | `ShareGroupEventListener` @Component 부재 - 빈 미등록 | **High** | [상세 §3.2](analysis-now-share-v3-supplement.md#32-sharegroupeventlistener-빈-등록-누락-확인-이전-분석-9-보완) |
| **3.3** | `getConfig()` 단일 전역 캐시 키 - 회사 간 격리 실패 | **High** | [상세 §3.3](analysis-now-share-v3-supplement.md#33-defaultsharemodelinterservicegetconfig---compoid-미사용-캐시-키) |

## 절대 손대면 안 되는 영역 (강한 불변조건 v2)

- **롤백 정책** (`ShareConfig`/`ShareCode`만 허용, 최신 버전만, `ROLLBACK` 재롤백 금지)
- **이력 무결성 SHA-256** (체크섬 알고리즘·���드 순서·인코딩 의미 변경 금지, 단 버전별 검증 호환성 설계 후 변경 가능)
- **트랜잭션 원자성** (대상 복원 + 새 이력 기록 원자성, 후속 처리는 커밋 후 실행)

## 작업 진행 절차 (AGENTS.md)

본 보고서의 발견 ID(F-01~F-16, N-01~N-12, #1~#13)를 **이슈 단위로 분할**하여 다음 절차로 진행합니다.

```
이슈 등록 (GitHub Issue) → local/task{N} 브랜치
    ↓
수행 계획서 (aiworks/plans/task_m{N}_{issue}.md) → 작업지시자 승인
    ↓
구현 계획서 (3~6 단계) → 승인
    ↓
단계별 구현 + 단계별 완료 보고서 (aiworks/working/task_m{N}_{issue}_stage{N}.md) → 승인
    ↓
최종 보고서 (aiworks/report/task_m{N}_{issue}_report.md) → 승인
    ↓
aiworks/feedback/ 피드백 → aiworks/todos/todo_{yyyymmdd}.md 상태 갱신
```

## 정정 사항 (ora-2 검토 반영)

| 기존 분석 | 정정 후 |
|-----------|--------|
| "캐시 키 오타로 캐시가 작동 안 함" | **오타��� 맞지만 무효화 불일치 여부가 핵심**. 단순 교체는 장애 해결 보장 안 함 |
| "로그 누락" (DefaultShareSolidCacheInterService) | 5개 catch 모두 `log.error` 존재. 핵심은 **실패를 miss/무응답으로 처리하는 정책** |
| "getFirst로 ���체 row fetch" | 실제 SQL은 `AbstractJPAAdapter.first()` 사용 — **실행 계획 확인 필요** |
| "DateUtil.currentTimeMillis() vs System 차이" | **시간 단위 다른 결함은 확인되지 않음** |
| "주석 처리된 매직 스트링/InterruptedException/System.out은 런타임 결함" | 모두 **주석 블록 내부** — 정리 시 함께 종료, 런타임 영향 없음 |
| "TODO/FIXME 부재 = 추적 부재" | **이슈·계획 문서로 판단**. 결함 근거 아님 |
| `null/0` sentinel 모두 장애 은폐 | **일부는 정상 초기값** (예: `getMaxVersionByKeyType`의 `return 0`은 첫 키 버전 1 생성용). 장애 은폐 부분만 F-01로 통합 |
| `@Setter` GraphQL 노출 위험 | **`Input.@Setter`는 `architecture.md`의 의도된 바인딩 ��준**. 검증·서버-소유 필드 통제 결함으로 재해석 |
| `synchronized` → `ReentrantLock` 일괄 교체 | JEP 491 (JDK 24)로 pinning 문제 개선. **일괄 교체는 부적절** |
| ScopedValue 자동 상속 | 임의 thread에 자동 상속되지 않음. structured concurrency 상속 조건 구분 필요 |

## 발견 ID 표기 규약

- `F-01 ~ F-16`: 1차 분석 16개
- `N-01 ~ N-12`: oracle 재검토 12개
- `#1 ~ #13`: explorer 재검토 13개
- **N-08 = #10** (동일 항목, 통합 표기)

## 재검증 권장 (사전 조건)

본 분석은 정적 분��이며, 다음 검증이 리팩토링 **선행 조건**으로 권장됩니다.

1. **소비 도메인 회귀 테스트**: DTO·Inter/SPI 시그니처 변경 시 `now-am`, `now-cms`, `now-login`, `now-hr` 등 소비 도메인의 ���파일·GraphQL 스키마·JSON 직렬화 회귀 검증
2. **캐시 무효화 경로 추적**: `SHRE_CONFIG_MAP` 등 매직 키가 변경 후 어떤 노드에서 언제 무효화되는지 운영 시나리오 검증
3. **롤백 정책 일치 검증**: `DefaultShareHistoryService`의 실제 검증 로직과 `GLOSSARY.md` 정책의 일치 여부 검증
4. **다중 노드·혼합 버전 테스트**: 캐시 키 변경·캐시 정책 변경 시 구버전·신버전 노드 혼합 시 일관성 검증
5. **DBML ↔ DDL ↔ DB metadata 3자 비교**: 유니크 제약·인덱스·nullability 일치 검증
6. **회사별 격리 테스트**: `compOid`가 다른 동일 `configId`에 대해 혼합 노출 없음 검증

---

> 메인 분석 작성 근거: `exp-1` (구조/모듈/의존성), `exp-2` (코드 패턴/Before 발췌), `exp-3` (성능/동시성/메모리 추가 grep), `lib-1` (Spring Boot 4.0 모범 사례), `ora-1` (1차 우선순위/안전성 가드), `ora-2` (재검토 — 누락 발견 12개, Before/After 정확성 검증).
