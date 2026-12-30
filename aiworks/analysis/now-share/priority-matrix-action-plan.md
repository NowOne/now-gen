# now-share 우선순위 매트릭스 & 액션 플랜 (v2)

> 본 문서는 [`analysis-now-share.md`](analysis-now-share.md)의 §3.A (oracle 추가 발견 N-01~N-12), §3.B (explorer 추가 발견 #1~#13), §4 (40개 발견 매트릭스), §5 (절대 손대면 안 되는 ��역), §6 (1단계 액션 플랜)을 작업용으로 풀어낸 문서이다.
>
> **재검토 반영**: `ora-2` + `exp-3` 결과를 통합하여 기존 16개(F-XX)에서 **총 40개 발견**으로 확장.
>
> 작성 근거: `ora-1`/`ora-2` 검토 + `exp-1`/`exp-2`/`exp-3` 데이터 + `lib-1` 라이브러리 조사.

---

## 1. 평가 기준

### 1.1 가중 위험도 계산식

```
가중 위험도 = I × P × W
비용 대비 지표 = 가중 위험도 ÷ C
```

| 항목 | 정의 | 범위 |
|------|------|------|
| **I (영향도)** | 결함 발생 시 손실 심각도 | 1: 가독성, 2: 성능 저하, 3: 기능 실패, 4: 데이터/보안 영향, 5: 시스템 전체 장애 |
| **P (발생 가능성)** | 실제 발생 확률 | 0: 비실행/근거 없음, 1: 매우 드묾, 2: 특정 조건, 3: 운영 중 가끔, 4: 빈번, 5: 항상 |
| **W (도메인 전파)** | 공통 라이브러리 영향 가중��� | 1: 단일 내부 구현, 2: 여러 소비 기능, 3: 공통 계약/횡단 기능 |
| **C (수정 비용)** | 구현 + 검증 + 배포 비용 | Trivial / Small / Medium / Large / XLarge |
| **비용 매핑** | C → 숫자 | Trivial=1, S=2, M=3, L=5, XL=8 |

### 1.2 상향 조건 (운영 검증 후 조정)

다음 사례가 운영 중 재현되면 관련 항목을 High/Critical로 **재평가**해야 한다:

- 캐시 evict 실패가 누적되어 **허용되지 않는 데이터가 노출**된 사례
- **필수 저장 실패를 성공으로 처리**한 사례 (silent failure)
- **회사 간 설정 혼합**이 재현된 사례 (`(comp_oid, config_group, config_id)` 충돌)
- GraphQL `privateKey`/이력 payload가 **다른 회�� OID에 노출**된 사례
- `Collectors.toMap` 중복 키로 **API 전체 실패**가 운영 중 재현된 사례
- 동시 롤백으로 **동일 `targetVersion`** 생성 사례

---

## 2. 40개 발견 매트릭스 (P0/P1/P2/P3)

> 비용 매핑: `Trivial=1, S=2, M=3, L=5, XL=8`. 비용 대비 = 가중 위험도 / 비용.
> F-11/12/13은 주석 코드이므로 런타임 결함에서 제외 (정리 시 종료).
> F-02는 ora-2 검토로 일부 정정됨 (일부 `null/0`은 정상 초기값, 장애 은폐 부분은 F-01로 통합).

### 2.1 P0 — 즉시 검증 (2주 이내)

| 순위 | ID | ��목 | I | P | W | 가중 위험도 | C | 비용 대비 | 핵심 조치 |
|------|----|------|--:|--:|--:|-----------:|--:|----------:|-----------|
| 1 | **N-01** | History `edit/remove` 경로, append-only 정책 충돌 | 5 | 2 | 3 | 30 | M | 10.0 | 권한·서비스 차단 여부 검증, 미차단 시 Critical |
| 2 | **N-03** | GraphQL `privateKey`·이력 payload 노출, 객체별 권한 미확인 | 5 | 2 | 3 | 30 | M | 10.0 | 필드·행·회사별 접근 제어 검증, 미인증·저권한 차단 |
| 3 | **N-04** | 서버 키 REST 경로 서비스 상태 전이 우회 | 4 | 3 | 3 | 36 | M | 12.0 | REST → 도메인 명령 API 노출 결정, JPA adapter에 상태 검사 추가 |
| 4 | **N-02** | 롤백 이력 `requestId/requestSeq/histChecksum` 재사용 | 4 | 3 | 3 | 36 | S | 18.0 | DB 유니크 제약 확인, 새 이력 식별자·체크섬 생성 책임 정의 |

### 2.2 P1 — 단기 (1개월 이내)

| 순위 | ID | 항목 | I | P | W | 가중 위험도 | C | 비용 대비 | 핵심 조치 |
|------|----|------|--:|--:|--:|-----------:|--:|----------:|-----------|
| 5 | **#5** | SHA-256 `getBytes()` 기본 charset → 환경별 checksum 비결정적 | 5 | 1 | 3 | 15 | S | 7.5 | `StandardCharsets.UTF_8` 명시 |
| 6 | **#6** | `Collectors.toMap` merge 함수 누락 → 중복 키 시 전면 실패 | 4 | 2 | 3 | 24 | S | 12.0 | merge 함수 + `LinkedHashMap` 명시 |
| 7 | **#7** | 캐시 무효화 (`@CacheEvict`) 전면 부재 | 4 | 4 | 3 | 48 | M | 16.0 | 이벤트 리스너에 `@CacheEvict` 또는 명시적 캐시 키 제거 |
| 8 | **#9** | `@Async` 이벤트 리스너 빈 미등록 | 4 | 3 | 3 | 36 | S | 18.0 | `@Component` 추가, `TaskExecutor`·예외 처리 명시 |
| 9 | **N-08=#10** | `MAX+1` read-modify-write, 동시 롤백 버전 중복 | 4 | 3 | 3 | 36 | M | 12.0 | `(target_type, target_oid, target_version)` 유니크 제약 또는 비관적 락·시퀀스 |
| 10 | **N-06** | 캐시 조회·삭제 조건 ≠ DB 유니크 키 (group 불일치) | 4 | 2 | 3 | 24 | M | 8.0 | 조회 식별을 `cacheGroup + keyHash`로 확장 |
| 11 | **N-07** | 합성 캐시 비동기 put/evict race, TTL 차이 | 4 | 2 | 3 | 24 | M | 8.0 | L1/L2 TTL·group 일치 확인, 비동기 put 원자성 검증 |
| 12 | **N-09** | DBML ↔ entity 제약·���덱스 선언 차이 | 3 | 3 | 3 | 27 | M | 9.0 | DBML→DDL→DB metadata 3자 비교, 유니크 부재는 High |
| 13 | **F-01** | 캐시 read/write/evict 실패 정책 부재 | 4 | 3 | 3 | 36 | M | 12.0 | read는 fail-soft 유지, write/evict는 호출자 알림 |
| 14 | **N-10** | now-share 회귀 테스트 기반 부재 | 4 | 4 | 2 | 32 | L | 6.4 | **선행 조건**: 도메인·계약 회귀 테스트 작성 |
| 15 | **N-11** | REST/GraphQL 오류 계약·입력 검증 경계 미검증 | 3 | 3 | 3 | 27 | M | 9.0 | envelope 일관성, `@Valid` 적용, payload 누출 점검 |

### 2.3 P2 — 중기 검토

| 순위 | ID | 항목 | I | P | W | 가중 위험도 | C | 비용 대비 | 핵심 조치 |
|------|----|------|--:|--:|--:|-----------:|--:|----------:|-----------|
| 16 | F-02 | `null`/`0` sentinel 반환 (일부 정정됨) | 2 | 3 | 3 | 18 | L | 3.6 | 정상 부재/실패 분기, 장애 은폐는 F-01�� 통합 |
| 17 | **#1** | RestClient 빈 qualifier 불일치 (6/9 repo) | 3 | 3 | 2 | 18 | S | 9.0 | 주석과 실제 qualifier 일치 확인 |
| 18 | F-06 | ���싱 비대칭 (`listIpFilter`, `listNames`) | 2 | 2 | 3 | 12 | M | 4.0 | 캐시 정책 일관성 조사 (#4 + N-07과 함께) |
| 19 | F-16 | Input 검증·서버 소�� 필드 통제 미확인 (Setter는 표준) | 2 | 2 | 2 | 8 | M | 2.7 | Bean Validation + 서버-소유 필드 통제 |
| 20 | F-03 | 캐시 키 오타 `"SHRE_CONFIG_MAP"` (무효화 검증 후 결정) | 1 | 1 | 2 | 2 | S | 1.0 | 무효화 경로 추적 후 변경 |
| 21 | F-09 | `getFirst` MAX 조회 (성능 가��, 동시성은 N-08) | 1 | 2 | 2 | 4 | S | 2.0 | SQL 실행 계획 확인 |
| 22 | **N-05** | REST 서버 키 수정자에 `keyType` 전달 (인자 의미 불일치) | 2 | 2 | 2 | 8 | S | 4.0 | 신뢰 가능한 사용자 식별값 전달, 감사 필드 회귀 테스트 |

### 2.4 P3 — 후속/저비용

| 순위 | ID | 항목 | I | P | W | 가�� 위험도 | C | 비용 대비 | 핵심 조치 |
|------|----|------|--:|--:|--:|-----------:|--:|----------:|-----------|
| 23 | **#8** | GraphQL `@BatchMapping` 부재 (N+1 위험) | 3 | 3 | 2 | 18 | M | 6.0 | DataLoader + `@BatchMapping` 적용 |
| 24 | **#4** | `listNames` 캐시 없이 수동 루프 | 2 | 4 | 1 | 8 | S | 4.0 | 캐시 적용 |
| 25 | **#3** | `getByGroup` 수동 for 루프 | 1 | 4 | 1 | 4 | S | 2.0 | Stream + Collector |
| 26 | **#2** | `new HashMap<>()` 용량 미지정 5회 | 1 | 4 | 1 | 4 | S | 2.0 | 초기 capacity 지정 |
| 27 | **#11** | 이벤트 타입 분기 if-else 5단 체인 | 1 | 4 | 1 | 4 | Trivial | 4.0 | switch expression |
| 28 | **#12** | L1 (Caffeine) 캐시 전면 주석 상태 | 1 | 1 | 1 | 1 | M | 0.5 | L1/L2 일관성 (N-07) 검증 후 활성화 |
| 29 | **#13** | `synchronized`/`volatile`/`ConcurrentHashMap` 0건 | 1 | 2 | 2 | 4 | - | - | 동시성 필요 지점에 `ReentrantLock`/`ConcurrentHashMap` |
| 30 | **N-12** | 로그 상관관계·민감 키·로그 폭주 | 2 | 2 | 2 | 8 | M | 2.7 | 공통 로깅·마스킹 정책 |
| 31 | F-07 | QueryDslConfig if-else 14단 | 1 | 2 | 1 | 2 | S | 1.0 | `Map<dbName, Supplier<Builder>>` |
| 32 | F-08 | `@Autowired`+`final` 중복 주입 | 1 | 2 | 2 | 4 | S | 2.0 | 생성자 주입 ���일화 |
| 33 | F-14 | 시간 조회 API 혼용 (동일 단위 확인됨) | 1 | 2 | 2 | 4 | S | 2.0 | 기존 DateUtil 사용, 테스트 필요 시 `java.time.Clock` |
| 34 | F-05 | JPA Adapter 매핑 중복 (파일럿 후 확대) | 2 | 4 | 2 | 16 | L | 3.2 | 1개 어댑터 파일럿 |
| 35 | F-04 | DTO 10종 boilerplate (코드 생성 검토) | 2 | 3 | 3 | 18 | XL | 2.3 | 기존 생성기 개선 검토, record/sealed 통합은 보류 |
| 36 | F-15 | Null Safety 어노테이션 부재 (조사 후) | 3 | 2 | 3 | 18 | L | 3.6 | package-info `@NullMarked` 점진 적용 |
| 37 | F-10 | `toDTO()` 명명 오류 | 1 | 2 | 3 | 6 | M | 2.0 | `toRequest()` 추가 + `@Deprecated` 위임 |
| 38 | F-11 | `InterruptedException` 무시 (주석 코드) | - | - | - | 0 | Trivial | - | 정리 시 종료 |
| 39 | F-12 | `System.out.println` 잔재 (주석 코드) | - | - | - | 0 | Trivial | - | 정리 시 종료 |
| 40 | F-13 | 매직 스트링·넘버 (주석 코드 일부) | - | - | - | 0 | Trivial | - | 정리 시 종료 |

---

## 3. 우선순위별 작업 분할 가이드

### 3.1 P0 — 즉시(2주) 검증 항목 상세

#### N-01 History `edit/remove` 경로, append-only 정책 충돌

| 구분 | 현재 상태 | 검증 절차 |
|------|-----------|-----------|
| GraphQL | `share.history.graphqls:83-84`에 `edit/remove` 정의, `ShareHistoryMutationGqlController`는 공통 CRUD 컨트롤러 상속 | 1) GraphQL Playground에서 history edit/remove 호출 2) 실제 변경 발생 여��� 확인 3) 권한·서비스 차단 로직 존재 여부 |
| REST | `ShareHistoryRestRepositoryController.java:69-77`에 수정·삭제 엔드포인트 | 동일 절차 |
| 위험 | 기존 이력 수정·삭제 가능 → append-only 정책 위반, 이력 무결성 붕괴 | 정책 위반 시 Critical |

#### N-03 GraphQL `privateKey`·이력 payload 노출, 객체별 권한 미확인

| 구분 | 현재 상태 | 검증 절차 |
|------|-----------|-----------|
| `privateKey` 노출 | `share.serverkey.graphqls:9` | 1) 미인증 호출 시도 2) 다른 회사 OID 접근 시도 3) actor/compOid 위조 시도 |
| 이력 payload 노출 | `share.history.graphqls` `histBefore/histAfter` | 1) GraphQL introspection으로 전체 스키마 확인 2) 다른 회사 OID의 이력 조회 시도 |
| 위험 | 무권한 노출 시 Critical, 보안 사고·규제 위반 가능 | 미인증/저권한/타회사 OID 차단 검증 |

#### N-04 서버 키 REST 경로 서비스 상태 전이 우회

| 구분 | 현재 상태 | 검증 절차 |
|------|-----------|-----------|
| REST controller | `ShareServerKeyRestRepositoryController.java:141, 157` → adapter `enable/expire` 직접 호출 | 1) 만료된 키 활성화 시도 2) 사용 중 키 폐기 시도 3) 비정상 상태 전이 차단 여부 |
| JPA adapter | `ShareServerKeyJPAdapterRepository.java:231-252, 257-275`에 상태 검사 없음 | REST 경로 차단 불가, 도메인 서비스로 노출 결정 |
| 위험 | 잘못된 상태 전이로 인증·암호화 무효화 | 도메인 서비스 경유 결정, JPA adapter에 상태 검사 추가 |

#### N-02 롤백 이력 `requestId/requestSeq/histChecksum` 재사용

| 구분 | 현재 상태 | 검증 절차 |
|------|-----------|-----------|
| DefaultShareHistoryService:78-88 | `originalDto.getRequestSeq()`, `originalDto.getHistChecksum()` 재사용 | 1) DBML에 `(comp_oid, request_id, request_seq)` 유니크 제약 존�� 여부 확인 2) 롤백 실행 후 unique 위반 여부 |
| 위험 | 제약이 있으면 원본과 충돌 (롤백 실패), 없으면 요청 식별 의미 중복 | 새 이력의 요청 식별자·체크섬 생성 책임 별도 정의 |

### 3.2 P1 — 단기(1개월) 항목 핵심 조치

| ID | 핵��� 조치 | 검증 |
|----|-----------|------|
| #5 | `StandardCharsets.UTF_8` 명시 | 같은 DTO가 다른 인코딩 서버에서 동일 checksum 생성 확인 |
| #6 | merge 함수 + `LinkedHashMap` 명시 | 중복 키 1건 존재 시 `IllegalStateException` 미발생 확인 |
| #7 | `@CacheEvict` 또는 명시적 캐시 키 제거 | ShareGroup 수정 후 즉시 무효화 확인 |
| #9 | `@Component` 추가, `TaskExecutor`·예외 처리 | 이벤트 발행 → 비동기 실행 → 캐시 무효화 동작 확인 |
| N-08=#10 | `(target_type, target_oid, target_version)` 유니크 제약 또는 비관적 락 | 동시 롤백 2건 중복 버전 없음 확인 |
| N-06 | 조회 식별을 `cacheGroup + keyHash`로 확장 | 다른 group에 같은 key 존재 시 단일 결과 확인 |
| N-07 | L1/L2 TTL·group 일치, 비��기 put 원자성 | evict 후 delayed put 재삽입 방지 확인 |
| N-09 | DBML→DDL→DB metadata 3자 비교 | 유니크·인덱스 선언 일치 확인 |
| F-01 | read는 fail-soft, write/evict는 호출자 알림 | 무효화 실패 시 알람·메트릭 동작 확인 |
| **N-10** | **회귀 테스트 기반 확보 (선행 조건)** | DTO 직렬화, GraphQL schema, 캐시 evict 회귀 테스트 |
| N-11 | envelope 일관성, `@Valid` 적용 | REST/GraphQL 오류 payload 일관성, 스택 트레이스 누출 없음 확인 |

### 3.3 P2/P3 — 중기/후속

P2 항목은 1개월 안에 시작, P3 항목은 관��� 변경 시 동반하거나 별도 정리.

---

## 4. 절대 손대면 안 되는 영역 (안전성 가드 v2)

> ora-2 검토 반영: **"절대 손대면 안 됨"** 대신 **"별도 승인·호환성 검증이 필요한 의미 변경"**으로 명명 변경. 강한 불변조건·계약 변경 관리 대상·일반 내부 정리 가능으로 구분.

### 4.1 강한 불변조건 (승인 없이 변경 금지)

#### 4.1.1 롤백 정책 (`now-share/GLOSSARY.md:24-54`)

- 초기 허용 대상: **`ShareConfig`, `ShareCode`만**
- 생성 시점 정책과 현재 실행 정책이 **���두 허용**해야 롤백 가능
- **최신 대상 버전만** 롤백 가능
- 현재 상태와 원본 `histAfter` 일치 검증 필수
- `ROLLBACK` 이력의 재롤백 금지
- 하드 삭제를 일반 롤백으로 복원하지 않음
- 소프트 삭제 복원 시 현재 도메인 키 충돌 검사 유지

#### 4.1.2 이력 무결성 (SHA-256 · 스냅샷)

- 기존 이력을 **덮어쓰거나 삭제하지 않고**, 롤백은 **새 이력 + 새 대상 버전**으로 기록
- 체크섬 입력 필드·순서·null 표현·문자 인코딩·JSON 정규화 방식 **임��� 변경 금지** (단, **버전별 검증 호환성 설계 후 변경 가능**)
- 현재 해시: `AbstractShareEventHistoryService.java:9-22`의 문자열 결합에 의존
- 기존 ���력 체크섬을 일괄 재계산해 검증 실패를 덮지 않음
- 체크섬은 운영용 변조 탐지 값, 보안 서명·부인 방지 수단으로 확대 해석 금지

#### 4.1.3 트랜잭션 · 후속 처리

- 대상 복원과 새 이력 기록의 원자성 보존
- 캐시 무효화·외부 발행 등 후속 처리는 **커밋 후 실행**
- 후속 처리 실패가 이미 커밋된 롤백을 되돌리게 해서는 안 됨 (재시도·보정)
- 이벤트 발행 코드 위치를 단순 이동하거나 예외 추가 시 이 경계 변경 금지

### 4.2 계약 변경 관리 대상 (별도 승인·호환성 검증 필요)

- DTO·Inter/SPI 시그니처, `null/0/Optional.empty()` 의미
- 부분 수정에서 `null`을 값 삭제로 바꾸는 행위
- 캐시 키 인코딩·해시·그룹·유니크 키 의미
- 서버 키 버전 의미
- 공통 REST/GraphQL 오류 응답 계약 (`CmmDTO.Response/processError` vs `ProblemDetail`)
- JPA Adapter 캐시/일반 CRUD 매핑 의미 (부분 수정의 `null=미변경` 등)

### 4.3 일반 내부 정리 가능 (별도 승인 불필요)

- 주석 처리된 데드코드 제거 (F-11/12/13 등)
- `// @Autowired` / `// @Resource` 주석 잔재 정리
- 같은 값·의미를 유지한 상수 추출
- 동일 의미의 분기 ��순화 (예: `if-else` → `Map`/switch expression)
- 매직 스트링·넘버 상수화

---

## 5. 검증 방법 (회��� 기준)

### 5.1 단위 테스트

- `ClockProvider` 또는 `java.time.Clock` 도입 (F-14 보류 결정 시)
- 캐시 무효화 시나리오: DB 단절, 직렬화 오류, 삭제 실패를 주입해 원본 데이터 조회·응답·트랜잭션 결과 확인
- 부분 수정 의미 보존: `null=미변경, 빈 문자열·0=실제 변경` 회귀 테스트
- SHA-256 charset 명시 후 동일 DTO의 checksum 일치 (다른 인코딩 서버 간)
- `Collectors.toMap` 중복 키 처리 정책 검증

### 5.2 통합 테스트

- 롤백 정책 시나리오: 금지 대상, 중간 이력, 변조 이력, 현재 상태 불일치, 연속·동시 롤백, 후속 처리 실패
- 다중 노드·혼합 버전 테��트: 캐시 키 변경 시 구버전·신버전 노드 혼합
- 회사 간 격리 테스트: `configId` 동일 + 회사 다른 케이스에서 혼합 없음 확인
- 동시 롤백 2건 → 동일 `targetVersion` 생성 없음 확인

### 5.3 운영 검증 (리팩토링 후)

- 메트릭/알람 등록: 캐시 오류율, 무효화 실패율, 대체(DB) 조회량
- 변경 후 무효화 즉시성: 설정·코드·IP 필터 변경 직후 신규 캐시 적용까지 시간 측정
- TTL 경계: 캐시 만료 직전·직후 ���작 일관성
- `@Async` 리스너 실행: `TaskExecutor` 포화·예외 발생 시 동작

---

## 6. 작업 진행 절차 (AGENTS.md)

### 6.1 단계

본 문서의 발견 ID(F-01~F-16, N-01~N-12, #1~#13)�� **이슈 단위로 분할**하여 다음 절차로 진행한다.

```
1. GitHub Issue 등록 (발견 ID + 제목)
2. local/task{N} 브랜치 생성
3. aiworks/plans/task_m{N}_{issue}.md (수행 계획서) 작성 → 작업지시자 승인
4. aiworks/plans/task_m{N}_{issue}_impl.md (구현 계획서, 3~6 단계) → 승인
5. 단계별 구현 + 단계별 완료 보고서 (aiworks/working/task_m{N}_{issue}_stage{N}.md) → 승인
6. 최종 보고서 (aiworks/report/task_m{N}_{issue}_report.md) → 승인
7. aiworks/feedback/ 피드백 → aiworks/todos/todo_{yyyymmdd}.md 상태 갱신
```

### 6.2 권장 작업 순서

```
1. 롤백 ��전성·이력 정책 검증 (N-01, N-02)
2. 객체별 권한·회사 격리 검증 (N-03, N-04)
3. 캐시 무효화·race·charset·Collectors 검증 (#5, #6, #7, #9, N-06, N-07, N-08)
4. DB 식별·제약·동시성 검�� (N-08=#10, N-09)
5. 회귀 기반 확보 (N-10 선행 조건)
6. 작은 내부 정리 (#1, #2, #3, #4, #8, #11, F-08, F-12, F-13)
7. 실측 성능 개선 (#8, F-09, F-06)
8. DTO·매핑 추상화 검토 (F-05 파일��, F-04 설계)
9. 매핑/매트릭스 안정화 후 매트릭스 자동화 (F-07, F-15, F-10, F-14, F-16)
```

### 6.3 작업 단위 분리 가이드

| 분리 단위 | 분리 가능 여부 | 비고 |
|-----------|----------------|------|
| F-01 캐시 실패 정책 | ✅ 분리 가능 | read/write/evict 단위로 분할 가능 |
| F-02 sentinel 정리 | ✅ 메서드별 분리 | `getConfig`, `getMaxVersionByKeyType`, `findValueByKey` 각각 이슈 |
| F-03 캐시 키 오타 | ⚠️ 검증 동반 | 무효화 경로 추적이 선행 조건 |
| F-04 DTO | ⚠️ 표준 변경 | 별도 설계 이슈, 자동화(annotation processor) 검토 |
| F-05 JPA 매핑 | ⚠️ 파일럿 후 확대 | 1개 어댑터에서 검증 후 |
| F-06 캐싱 비대칭 | ✅ 메서드별 분리 | `listIpFilter`, `listNames` 각각 |
| F-07 QueryDslConfig | ✅ 1건 | 1줄 수정 × N |
| F-08 중복 주입 | ✅ 어댑터별 분리 | 7개 어댑터 |
| F-09 MAX 조회 | ⚠️ 동시성 동반 | 유니크 제약 + 재시도 정책 |
| F-10 toDTO 명명 | ⚠️ 마이그���이션 | deprecate → 위임 → 제거 |
| F-11/12/13 | ✅ 통합 정리 1건 | 주석 코드 정리 |
| N-01~N-12 | ⚠️ 검증 후 등급 결정 | P0는 즉시 ���증, P1은 단기 작업 |
| #1~#13 | ✅ 항목별 분리 | ��부분 단일 파일 |

---

## 7. 가정 및 한계

### 7.1 가정

- **본 분석은 정적 분석**. 실행·���스트 없이 코드만으로 결함 후보를 식별한다.
- **`now-share/**/src/test` 파일은 본 탐색에서 확인되지 않음**. 다른 모듈의 통합 테스트 존재 여부는 확인되지 않았다.
- **운영 통계 없음**: I/P/W는 초기 추정치이���, 운영 데이터가 축적되면 재조정한다.
- **resolved dependency**: Boot 4.1.0 + Hibernate 7.4.1.Final (저장소 resolved 기준)

### 7.2 본 분석의 한계

- 실제 SQL��실행 계획은 확인되지 않음 (F-09 정정 사항)
- 캐시 키 오타의 **실제 무효화 영향**은 운영 추적 필요 (F-03 정정 사항)
- `AbstractJPAAdapter.first()`의 실제 쿼리는 별도 확��� 필요
- 롤백 정책 구현 일치 여부는 별도 검증 필요 (안전성 가드 §4.1.1)
- L1/L2 TTL 단위 일치 여부 (N-07) — `CmSolidCache` API 확인 필요
- DBML의 unique 제약 존재 여부 (N-02, N-09) — 실제 DB schema metadata 확인 필요

---

> 본 문서는 작업용 자료이며, 실제 이슈·계획서·보고서는 AGENTS.md 절차에 따라 별도 문서로 작성된다.
