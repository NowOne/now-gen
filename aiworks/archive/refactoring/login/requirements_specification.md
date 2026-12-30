# now-login 프로젝트 요구사항 명세서

## 1. 기능 개요

### 1.1 핵심 목적
now-login 프로젝트는 **사용자 인증 및 로그인 세션 관리**를 위한 핵심 도메인 서비스이다.  
사용자의 로그인 계정 정보, 현재 로그인 세션, 로그인 이력, 자동 로그인 키를 체계적으로 관리하며, GraphQL API를 통해 외부 서비스와 통신한다.

### 1.2 주요 사용 시나리오
- **사용자 계정 관리**: 관리자가 사용자의 로그인 계정을 생성/수정/삭제하고, 비밀번호를 초기화하거나 잠금 상태를 관리
- **로그인 세션 관리**: 사용자가 로그인할 때 세션을 생성하고, 만료 시간을 관리하며 중복 로그인을 제어
- **로그인 이력 추적**: 모든 로그인 시도(성공/실패)를 기록하여 보안 감사 및 분석에 활용
- **자동 로그인**: SNS 연동 등을 통해 자동 로그인 키를 관리하고 사용자 계정과 매핑

### 1.3 관련 도메인 및 업무 흐름
- **now-hr**: 사용자 기본 정보(HR 도메인)와 연계되어 로그인 계정을 생성
- **now-ct**: 클라이언트(접속 환경) 정보와 연계
- **now-cm**: 공통 모듈의 인코더, 암호화, 예외 처리, 검색 파라미터 등을 활용
- **now-inter**: 다른 도메인 서비스와의 내/외부 통신(Inter Service)

---

## 2. 입력 및 출력

### 2.1 공통 입력 규격

| 파라미터 | 타입 | 필수 여부 | 설명 |
|---------|------|---------|------|
| searchParam | SearchParam | 선택 | 검색 조건 (columnList, sortList, paging) |
| offset | Int | 선택 | 페이징 오프셋 |
| limit | Int | 선택 | 페이지당 건수 |
| page | Int | 선택 | 페이지 번호 |
| size | Int | 선택 | 페이지 크기 |

### 2.2 LoginUserInfo (로그인 사용자 정보)

#### 입력 값

| 파라미터명 | 타입 | 필수 여부 | 허용 값/제약 조건 | 설명 |
|-----------|------|---------|----------------|------|
| oid | String | 선택 (자동 생성) | 최대 50자 | 고유 식별자 |
| compOid | String | 필수 | 최대 50자 | 회사 OID |
| userId | String | 필수 | 최대 50자 | 사용자 로그인 ID |
| password | String | 필수 | 최대 250자 | 암호화된 비밀번호 |
| passwordSalt | String | 선택 | 최대 100자 | 비밀번호 Salt |
| userEmail | String | 필수 | 최대 200자 | 사용자 이메일 |
| loginStatus | String | 선택 (기본: INIT) | INIT, CHANGE_PW, ACTIVE, REJECT, SLEEPER, LEAVE, OUT, DISPATCH | 로그인 상태 |
| loginEncValue | String | 선택 | 최대 250자 | 로그인 암호화 값 |
| twoFactorYn | String | 필수 (기본: N) | Y/N | 2FA 사용 여부 |
| lockedYn | String | 필수 (기본: N) | Y/N | 계정 잠금 여부 |
| lockedTime | Long | 선택 | 타임스탬프 | 잠금 시간 |
| passFailCount | Int | 선택 (기본: 0) | 0 이상 | 비밀번호 실패 횟수 |
| passFailTime | Long | 선택 (기본: 0) | 타임스탬프 | 마지막 실패 시간 |
| passChangedTime | Long | 선택 | 타임스탬프 | 비밀번호 변경 시간 |
| lastLoginTime | Long | 선택 (기본: 0) | 타임스탬프 | 마지막 로그인 시간 |
| preLoginTime | Long | 선택 (기본: 0) | 타임스탬프 | 이전 로그인 시간 |
| loggedCount | Int | 선택 (기본: 0) | 0 이상 | 현재 로그인 세션 수 |
| loginStartTime | Long | 선택 (기본: 0) | 타임스탬프 | 로그인 가능 시작 시간 |
| loginEndTime | Long | 선택 (기본: 0) | 타임스탬프 | 로그인 가능 종료 시간 |

#### 출력 값

| 반환 타입 | 설명 |
|----------|------|
| LoginUserInfo | 단일 사용자 정보 |
| [LoginUserInfo] | 사용자 목록 |
| LoginUserInfoResult | 페이지 처리된 목록 (list, totalCount, size, page) |
| Long | 카운트 |
| String | OID 반환 |

### 2.3 LoginInUser (로그인 세션)

#### 입력 값

| 파라미터명 | 타입 | 필수 여부 | 허용 값/제약 조건 | 설명 |
|-----------|------|---------|----------------|------|
| oid | String | 선택 (자동 생성) | 최대 50자 | 고유 식별자 |
| compOid | String | 필수 | 최대 50자 | 회사 OID |
| userOid | String | 필수 | 최대 50자 | 사용자 OID |
| clientOid | String | 필수 | 최대 50자 | 클라이언트 OID |
| loginIp | String | 선택 | 최대 60자 | 로그인 IP |
| authMethod | String | 선택 | 최대 20자 | 인증 방법 |
| loginDevice | String | 선택 | 최대 20자 | 로그인 디바이스 |
| onceId | String | 선택 | 최대 100자 | 일회용 ID |
| sessionId | String | 선택 | 최대 100자 | 세션 ID |
| deviceId | String | 선택 | 최대 100자 | 디바이스 ID |
| bwsEncValue | String | 선택 | 최대 250자 | 브라우저 암호화 값 |
| loginParam | String | 선택 | 최대 1000자 | 로그인 파라미터 |
| expiredYn | String | 선택 | Y/N | 만료 여부 |
| expiredTime | Long | 선택 | 타임스탬프 | 만료 시간 |
| expiredCause | String | 선택 | 최대 250자 | 만료 사유 |
| startTime | Long | 선택 | 타임스탬프 | 세션 시작 시간 |
| nextAge | Int | 선택 | 0 이상 | 다음 검증 주기 |
| nextExpiredTime | Long | 선택 | 타임스탬프 | 다음 만료 검증 시간 |
| maxExpiredTime | Long | 선택 | 타임스탬프 | 최대 만료 시간 |
| lastConnTime | Long | 선택 | 타임스탬프 | 마지막 연결 시간 |

#### 출력 값

| 반환 타입 | 설명 |
|----------|------|
| LoginInUser | 단일 세션 정보 |
| [LoginInUser] | 세션 목록 |
| LoginInUserResult | 페이지 처리된 목록 |
| String | OID 반환 |

### 2.4 LoginHistory (로그인 이력)

#### 입력 값

| 파라미터명 | 타입 | 필수 여부 | 허용 값/제약 조건 | 설명 |
|-----------|------|---------|----------------|------|
| oid | String | 선택 (자동 생성) | 최대 50자 | 고유 식별자 |
| compOid | String | 필수 | 최대 50자 | 회사 OID |
| userOid | String | 선택 | 최대 50자 | 사용자 OID |
| userId | String | 필수 | 최대 100자 | 사용자 ID |
| userName | String | 선택 | 최대 250자 | 사용자 이름 |
| clientOid | String | 선택 | 최대 50자 | 클라이언트 OID |
| clientId | String | 선택 | 최대 250자 | 클라이언트 ID |
| loginIp | String | 필수 | 최대 50자 | 로그인 IP |
| sessionId | String | 선택 | 최대 250자 | 세션 ID |
| successYn | Boolean | 선택 (기본: true) | true/false | 성공 여부 |
| userType | String | 필수 | 최대 50자 | 사용자 유형 |
| authType | String | 필수 | 최대 50자 | 인증 유형 |
| message | String | 선택 | 최대 2000자 | 메시지 |

#### 출력 값

| 반환 타입 | 설명 |
|----------|------|
| LoginHistory | 단일 이력 |
| [LoginHistory] | 이력 목록 |
| LoginHistoryResult | 페이지 처리된 목록 |

### 2.5 LoginAlk (자동 로그인 키)

#### 입력 값

| 파라미터명 | 타입 | 필수 여부 | 허용 값/제약 조건 | 설명 |
|-----------|------|---------|----------------|------|
| oid | String | 선택 (자동 생성) | 최대 50자 | 고유 식별자 |
| compOid | String | 필수 | 최대 50자 | 회사 OID |
| alkType | String | 필수 | 최대 20자 | ALK 유형 |
| alkSite | String | 필수 | 최대 20자 | ALK 사이트 |
| alkId | String | 필수 | 최대 250자 | ALK ID |
| alkNote | String | 선택 | 최대 250자 | ALK 설명 |
| userOid | String | 필수 | 최대 50자 | 사용자 OID |
| userId | String | 선택 | 최대 50자 | 사용자 ID |

#### 출력 값

| 반환 타입 | 설명 |
|----------|------|
| LoginAlk | 단일 ALK 정보 |
| [LoginAlk] | ALK 목록 |
| LoginAlkResult | 페이지 처리된 목록 |

---

## 3. 비즈니스 로직 및 규칙

### 3.1 LoginUserInfo (로그인 사용자 정보) 비즈니스 로직

#### 주요 처리 흐름
1. **사용자 등록 (add)**
   - OID가 없으면 자동 생성
   - 비밀번호가 없으면 랜덤 문자열(UUID)로 기본 비밀번호 생성
   - 비밀번호는 `PasswordEncoder`로 암호화 (Salt: "tofhdnsqlqjs")
   - 기본값 설정: lockedYn="N", loginStatus="INIT", loginStartTime=0, loginEndTime=0, lockedTime=0, passFailTime=0, lastLoginTime=0, preLoginTime=0, loggedCount=0, passFailCount=0
   - OID가 비어있으면 `CmException(USER_NOT_FOUND)` 발생

2. **사용자 조회 (get/getByLoginId)**
   - OID로 단일 조회
   - loginId(userId 또는 userEmail)로 조회 (OR 조건)

3. **사용자 수정 (edit)**
   - 필드별 null 체크 후 부분 업데이트
   - updateTime 자동 갱신

4. **잠금/잠금해제 (lock/unlock)**
   - lock: lockedYn="Y"로 설정 (※ 현재 코드상 "N"으로 되어 있음 - 버그 의심)
   - unlock: lockedYn="N", passFailCount=0 초기화

5. **비밀번호 변경 (changePassword/initPassword)**
   - changePassword: 직접 비밀번호 변경
   - initPassword: 관리자에 의한 비밀번호 초기화 (WebPKI 복호화 지원)
   - passChangedTime에 현재 시간 기록
   - 메모리에서 비밀번호 배열 안전하게 삭제 (ClrUtil.clear)

6. **비밀번호 변경 지연 (delayChangePassword)**
   - 지연 일수를 밀리초로 변환하여 passChangedTime에 추가
   - 기존 값이 더 크면 변경하지 않음

7. **로그인 카운트 증감 (plusLoggedCount)**
   - 현재 로그인 세션 수를 count만큼 증감
   - 음수면 감소, 0 미만이면 0으로 고정

#### 데이터 변환 규칙
- Y/N 필드: "Y"이면 true, 그 외 false
- 상태(LoginStatus): INIT → CHANGE_PW → ACTIVE 등 상태 전환
- 시간: Unix Timestamp (밀리초)

#### 예외 처리
- `CmException(USER_NOT_FOUND)`: OID가 비어있을 때
- `CmException(DATA_NOT_FOUND)`: 수정/삭제 대상이 없을 때

### 3.2 LoginInUser (로그인 세션) 비즈니스 로직

#### 주요 처리 흐름
1. **세션 등록 (add)**
   - OID 자동 생성
   - 사용자의 loggedCount 증가

2. **세션 만료 (expire)**
   - expiredYn="Y", useYn="N" 설정
   - expiredTime, lastConnTime에 현재 시간 기록
   - 사용자의 loggedCount 감소

3. **다음 만료 시간 변경 (changeNextExpiredTime)**
   - nextExpiredTime과 lastConnTime, updateTime 갱신

4. **유효 세션 조회 (listValid)**
   - userOid와 maxExpiredTime > 현재시간으로 필터링
   - loginDevice가 지정되면 동일 디바이스만 필터링
   - nextExpiredTime > 현재시간이고 expiredYn != "Y"인 세션만 유효

#### 데이터 변환 규칙
- Y/N 필드: "Y"이면 true, 그 외 false
- 시간 비교: Unix Timestamp 기준

### 3.3 LoginHistory (로그인 이력) 비즈니스 로직

#### 주요 처리 흐름
1. **이력 등록 (add)**
   - OID가 없으면 자동 생성
   - 로그인 시도 결과(successYn) 기록
   - userType, authType 등 인증 정보 기록

#### 데이터 변환 규칙
- successYn: "Y" → true, 기본값 "Y"

### 3.4 LoginAlk (자동 로그인 키) 비즈니스 로직

#### 주요 처리 흐름
1. **ALK 등록 (add)**
   - OID 자동 생성
   - 동일 (alkType, alkSite, alkId) 조합이 이미 존재하면 업데이트
   - 유니크 제약조건: uk_now_login_alk_type_site_id

2. **ALK 조회 (getByAlk)**
   - alkType, alkSite, alkId로 단일 조회

#### 데이터 변환 규칙
- 수정 시 alkType, alkSite, alkId는 변경 불가 (고유키 보호)

### 3.5 외부 의존성

| 의존 대상 | 용도 |
|----------|------|
| PasswordEncoderFactory | 비밀번호 암호화/복호화 |
| LoggedInfoInterService | 현재 로그인 사용자 정보 조회 |
| ConfigInterService | 환경 설정 조회 |
| PasswordInterService | 비밀번호 정책/초기화 |
| CryptoUtilInterService | WebPKI 암호화/복호화 |

---

## 4. 요구사항 목록

| 요구사항 ID | 대분류 | 중분류 | 소분류 | 내용 | 중요도 | 상태 | 출처 | 비고 |
|------------|--------|--------|--------|------|--------|------|------|------|
| FR-LOGIN-001 | FR | USER_INFO | 사용자 등록 | 로그인 사용자 계정을 등록한다. OID 자동 생성, 비밀번호 암호화, 기본값 설정 | 상 | 확정 | 소스분석 | |
| FR-LOGIN-002 | FR | USER_INFO | 사용자 조회 | OID 또는 loginId(userId/userEmail)로 사용자 정보를 조회한다. | 상 | 확정 | 소스분석 | |
| FR-LOGIN-003 | FR | USER_INFO | 사용자 수정 | 사용자 정보를 부분 업데이트한다. null 필드는 변경하지 않음 | 상 | 확정 | 소스분석 | |
| FR-LOGIN-004 | FR | USER_INFO | 사용자 삭제 | 사용자 계정을 삭제한다. | 상 | 확정 | 소스분석 | |
| FR-LOGIN-005 | FR | USER_INFO | 계정 잠금 | 사용자 계정을 잠금 처리한다. | 중 | 확정 | 소스분석 | lockedYn 버그 의심 |
| FR-LOGIN-006 | FR | USER_INFO | 계정 잠금해제 | 사용자 계정 잠금을 해제하고 비밀번호 실패횟수를 초기화한다. | 중 | 확정 | 소스분석 | |
| FR-LOGIN-007 | FR | USER_INFO | 비밀번호 변경 | 사용자 비밀번호를 변경하고 변경 시간을 기록한다. | 상 | 확정 | 소스분석 | |
| FR-LOGIN-008 | FR | USER_INFO | 비밀번호 초기화 | 관리자가 사용자 비밀번호를 초기화한다. WebPKI 복호화 지원 | 중 | 확정 | 소스분석 | |
| FR-LOGIN-009 | FR | USER_INFO | 비밀번호 변경 지연 | 비밀번호 변경 시간을 지연시킨다. 기존 값보다 작을 때만 적용 | 중 | 확정 | 소스분석 | |
| FR-LOGIN-010 | FR | USER_INFO | 로그인 카운트 관리 | 사용자의 현재 로그인 세션 수를 증감한다. 음수 불가 | 중 | 확정 | 소스분석 | |
| FR-LOGIN-011 | FR | USER_INFO | 사용자 상태 관리 | INIT, ACTIVE, CHANGE_PW, SLEEPER, LEAVE, OUT, DISPATCH, REJECT 상태 관리 | 상 | 확정 | 소스분석 | LoginEnum.Status |
| FR-LOGIN-012 | FR | IN_USER | 세션 등록 | 사용자 로그인 세션을 등록하고 로그인 카운트를 증가시킨다. | 상 | 확정 | 소스분석 | |
| FR-LOGIN-013 | FR | IN_USER | 세션 만료 | 로그인 세션을 만료 처리하고 로그인 카운트를 감소시킨다. | 상 | 확정 | 소스분석 | |
| FR-LOGIN-014 | FR | IN_USER | 세션 조회 | 사용자의 유효한 로그인 세션 목록을 조회한다. | 상 | 확정 | 소스분석 | |
| FR-LOGIN-015 | FR | IN_USER | 세션 만료시간 변경 | 다음 세션 만료 검증 시간을 변경한다. | 중 | 확정 | 소스분석 | |
| FR-LOGIN-016 | FR | IN_USER | 중복 로그인 관리 | 동일 사용자의 디바이스별/전체 중복 로그인 세션을 관리한다. | 중 | 확정 | 소스분석 | |
| FR-LOGIN-017 | FR | HISTORY | 로그인 이력 등록 | 로그인 시도 이력을 기록한다. 성공/실패 여부 포함 | 상 | 확정 | 소스분석 | |
| FR-LOGIN-018 | FR | HISTORY | 로그인 이력 조회 | 로그인 이력을 조회/검색한다. | 상 | 확정 | 소스분석 | |
| FR-LOGIN-019 | FR | ALK | 자동 로그인 키 등록 | 자동 로그인 키를 등록한다. 중복 시 업데이트 | 중 | 확정 | 소스분석 | |
| FR-LOGIN-020 | FR | ALK | 자동 로그인 키 조회 | alkType, alkSite, alkId로 자동 로그인 키를 조회한다. | 중 | 확정 | 소스분석 | |
| FR-LOGIN-021 | FR | ALK | 자동 로그인 키 삭제 | 자동 로그인 키를 삭제한다. | 중 | 확정 | 소스분석 | |
| FR-LOGIN-022 | FR | ALK | SNS 연동 로그인 | ALK를 통해 사용자 정보를 조회하고 로그인한다. | 중 | 확정 | 소스분석 | |
| FR-LOGIN-023 | NFR | SECURITY | 비밀번호 암호화 | 비밀번호는 PasswordEncoder로 암호화하여 저장한다. | 상 | 확정 | 소스분석 | Salt 고정값 사용 |
| FR-LOGIN-024 | NFR | SECURITY | 메모리 보안 | 비밀번호 처리 후 메모리에서 즉시 삭제한다. | 상 | 확정 | 소스분석 | ClrUtil.clear |
| FR-LOGIN-025 | NFR | API | GraphQL API | 모든 기능은 GraphQL API로 제공한다. | 상 | 확정 | 소스분석 | |
| FR-LOGIN-026 | NFR | ARCHITECTURE | 계층 구조 | Controller → GraphQL Service → Service → Persistence → JPA 계층 구조 | 상 | 확정 | 소스분석 | |
| FR-LOGIN-027 | NFR | SEARCH | 동적 검색 | SearchParam을 통한 컬럼별 동적 검색 및 정렬 지원 | 중 | 확정 | 소스분석 | |
| FR-LOGIN-028 | NFR | EVENT | 이벤트 발행 | 데이터 변경 시 ADD/EDIT/REMOVE 이벤트 발행 | 중 | 확정 | 소스분석 | AbstractEvent |

---

## 5. 프로젝트 구조

```
now-login/
├── now-login-cmm                    # 공통 DTO, Constant, Event
├── now-login-persistence            # Repository 인터페이스
├── now-login-persistence-jpa        # JPA 구현체 (Entity, Adapter)
├── now-login-persistence-rest       # RestClient 구현체
├── now-login-persistence-rest-controller  # REST API Controller
├── now-login-service                # Service 인터페이스
├── now-login-service-default        # Service 구현체
├── now-login-inter                  # Inter Service 인터페이스 (외부 통신)
├── now-login-inter-default          # Inter Service 구현체
├── now-login-graphql-service        # GraphQL Service 인터페이스
├── now-login-graphql-service-default    # GraphQL Service 구현체
├── now-login-graphql-service-default-controller  # GraphQL Controller
└── now-login-webmvc-server          # Spring Boot 서버
```

## 6. 데이터베이스 테이블

| 테이블명 | 설명 |
|---------|------|
| now_login_user_info | 로그인 사용자 기본 정보 |
| now_login_in_user | 현재 로그인 세션 정보 |
| now_login_history | 로그인 이력 |
| now_login_alk | 자동 로그인 키 |

## 7. GraphQL 스키마

### Query
- `loginUserInfo: LoginUserInfoQuery` - 사용자 정보 조회
- `loginInUser: LoginInUserQuery` - 로그인 세션 조회
- `loginHistory: LoginHistoryQuery` - 로그인 이력 조회
- `loginAlk: LoginAlkQuery` - 자동 로그인 키 조회

### Mutation
- `loginUserInfo: LoginUserInfoMutation` - 사용자 정보 변경
- `loginInUser: LoginInUserMutation` - 로그인 세션 변경
- `loginHistory: LoginHistoryMutation` - 로그인 이력 변경
- `loginAlk: LoginAlkMutation` - 자동 로그인 키 변경

### 공통 필드
- `get(oid: String!)` - 단일 조회
- `list(searchParam: SearchParam)` - 목록 조회
- `listWithPage(searchParam: SearchParam)` - 페이징 목록 조회
- `count(searchParam: SearchParam)` - 카운트
- `countAll` - 전체 카운트
- `add(input: XxxInput)` - 등록
- `edit(input: XxxInput)` - 수정
- `remove(oid: String!)` - 삭제

---

*작성일: 2025-06-25*  
*작성자: AI Assistant*  
*대상 프로젝트: now-login*
