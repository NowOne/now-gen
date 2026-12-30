# now-share 프로젝트 요구사항 명세서

## 1. 기능 개요

### 1.1 핵심 목적
now-share 프로젝트는 **모든 프로젝트에 공유되는 공통 서비스**를 제공하는 핵심 도메인이다.  
시스템 설정 관리, 코드/그룹 관리, 캐싱, 인증 코드, IP 필터링, 서버 키 관리, 이력/감사 추적 등의 공통 인프라 기능을 담당하며, GraphQL API를 통해 외부 서비스와 통신한다.

### 1.2 주요 사용 시나리오
- **시스템 설정 관리**: 애플리케이션 설정값(config)을 그룹별로 등록/수정/조회
- **공통 코드 관리**: 업무 코드(codeType/code)를 계층적으로 관리하여 공통 코드 체계 제공
- **그룹(조직) 관리**: 트리 구조의 그룹(조직/부서)을 생성/수정/이동/삭제
- **DB 캐싱**: 데이터베이스 기반의 키-값 캐시를 제공하여 성능 최적화
- **Solid 캐싱**: 영속 캐시를 통한 데이터 관리
- **인증 코드 관리**: 사용자/클이언트별 인증 코드 생성 및 만료 관리
- **IP 필터링**: 엔티티(회사/사용자)별 IP 접근 제어(허용/차단) 관리
- **서버 키 관리**: 비대칭 키(공개키/개인키) 생성/활성화/폐기 관리
- **이력/감사 추적**: 데이터 변경 이력 기록 및 롤백 기능 제공

### 1.3 관련 도메인 및 업무 흐름
- **now-cm**: 공통 모듈의 이벤트 발행, 암호화, 검색 파라미터 등을 활용
- **now-login**: 로그인 세션/인증과 연계하여 인증 코드 검증
- **now-hr**: 사용자/조직 정보와 연계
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

### 2.2 ShareConfig (시스템 설정)

#### 입력 값

| 파라미터명 | 타입 | 필수 여부 | 허용 값/제약 조건 | 설명 |
|-----------|------|---------|----------------|------|
| oid | String | 선택 (자동 생성) | 최대 50자 | 고유 식별자 |
| configId | String | 필수 | - | 설정 ID |
| configGroup | String | 필수 | - | 설정 그룹 |
| configTitle | String | 필수 | - | 설정 제목 |
| configValue | String | 필수 | - | 설정 값 |
| useYn | String | 선택 (기본: Y) | Y/N | 사용 여부 |

#### 출력 값

| 반환 타입 | 설명 |
|----------|------|
| ShareConfig | 단일 설정 정보 |
| [ShareConfig] | 설정 목록 |
| ShareConfigResult | 페이지 처리된 목록 |
| Long | 카운트 |

### 2.3 ShareGroup (그룹/조직)

#### 입력 값

| 파라미터명 | 타입 | 필수 여부 | 허용 값/제약 조건 | 설명 |
|-----------|------|---------|----------------|------|
| oid | String | 선택 (자동 생성) | 최대 50자 | 고유 식별자 |
| parentOid | String | 선택 | - | 상위 그룹 OID |
| groupType | String | 필수 | - | 그룹 유형 |
| groupName | String | 필수 | - | 그룹 이름 |
| groupId | String | 필수 | - | 그룹 ID |
| groupNote | String | 선택 | - | 그룹 설명 |
| fullPath | String | 자동 생성 | - | 전체 경로 |
| sortOrder | Long | 자동 생성 | 0 이상 | 정렬 순서 |
| useYn | String | 선택 (기본: Y) | Y/N | 사용 여부 |

#### 출력 값

| 반환 타입 | 설명 |
|----------|------|
| ShareGroup | 단일 그룹 정보 |
| [ShareGroup] | 그룹 목록 |
| ShareGroupResult | 페이지 처리된 목록 |

### 2.4 ShareCode (공통 코드)

#### 입력 값

| 파라미터명 | 타입 | 필수 여부 | 허용 값/제약 조건 | 설명 |
|-----------|------|---------|----------------|------|
| oid | String | 선택 (자동 생성) | 최대 50자 | 고유 식별자 |
| codeType | String | 필수 | - | 코드 유형 |
| code | String | 필수 | - | 코드 값 |
| codeName | String | 필수 | - | 코드 이름 |
| codeNote | String | 선택 | - | 코드 설명 |
| sortOrder | Long | 자동 생성 | 1 이상 | 정렬 순서 |
| useYn | String | 선택 (기본: Y) | Y/N | 사용 여부 |

#### 출력 값

| 반환 타입 | 설명 |
|----------|------|
| ShareCode | 단일 코드 정보 |
| [ShareCode] | 코드 목록 |
| ShareCodeResult | 페이지 처리된 목록 |

### 2.5 ShareAuthCode (인증 코드)

#### 입력 값

| 파라미터명 | 타입 | 필수 여부 | 허용 값/제약 조건 | 설명 |
|-----------|------|---------|----------------|------|
| oid | String | 선택 (자동 생성) | 최대 50자 | 고유 식별자 |
| userOid | String | 필수 | 최대 50자 | 사용자 OID |
| userId | String | 필수 | 최대 100자 | 사용자 ID |
| clientOid | String | 필수 | 최대 50자 | 클라이언트 OID |
| clientId | String | 필수 | 최대 250자 | 클라이언트 ID |
| sid | String | 필수 | 최대 100자 | 세션 ID |
| queryString | String | 선택 | 최대 1000자 | 쿼리 문자열 |
| customInfo | String | 선택 | 최대 2000자 | 추가 정보 |
| expired | String | 선택 | Y/N | 만료 여부 |
| maxExpiredTime | Long | 선택 | 타임스탬프 | 최대 만료 시간 |
| expiredTime | Long | 선택 | 타임스탬프 | 만료 시간 |

#### 출력 값

| 반환 타입 | 설명 |
|----------|------|
| ShareAuthCode | 단일 인증 코드 |
| [ShareAuthCode] | 인증 코드 목록 |
| ShareAuthCodeResult | 페이지 처리된 목록 |

### 2.6 ShareDbCache (DB 캐시)

#### 입력 값

| 파라미터명 | 타입 | 필수 여부 | 허용 값/제약 조건 | 설명 |
|-----------|------|---------|----------------|------|
| groupId | String | 선택 | - | 캐시 그룹 ID |
| cacheName | String | 선택 | - | 캐시 이름 |
| cacheValue | String | 선택 | - | 캐시 값 |
| insertTime | Long | 선택 | 타임스탬프 | 등록 시간 |
| updateTime | Long | 선택 | 타임스탬프 | 수정 시간 |

#### 출력 값

| 반환 타입 | 설명 |
|----------|------|
| ShareDbCache | 단일 캐시 정보 |
| [ShareDbCache] | 캐시 목록 |
| ShareDbCacheResult | 페이지 처리된 목록 |

### 2.7 ShareSolidCache (Solid 캐시)

#### 입력 값

| 파라미터명 | 타입 | 필수 여부 | 허용 값/제약 조건 | 설명 |
|-----------|------|---------|----------------|------|
| cacheId | Long | 선택 (자동 생성) | - | 캐시 ID |
| keyHash | String | 필수 | - | 키 해시 |
| cacheKey | String | 필수 | - | 캐시 키 |
| cacheGroup | String | 필수 | - | 캐시 그룹 |
| cacheValue | String | 선택 | - | 캐시 값 |
| byteSize | Long | 선택 | - | 바이트 크기 |
| expiresAt | Long | 선택 | 타임스탬프 | 만료 시간 |
| ttlMillis | Long | 선택 | 밀리초 | TTL |

#### 출력 값

| 반환 타입 | 설명 |
|----------|------|
| ShareSolidCache | 단일 캐시 정보 |
| [ShareSolidCache] | 캐시 목록 |
| ShareSolidCacheResult | 페이지 처리된 목록 |

### 2.8 ShareIpFilter (IP 필터)

#### 입력 값

| 파라미터명 | 타입 | 필수 여부 | 허용 값/제약 조건 | 설명 |
|-----------|------|---------|----------------|------|
| oid | String | 선택 (자동 생성) | 최대 50자 | 고유 식별자 |
| entityOid | String | 필수 | 최대 50자 | 대상 엔티티 OID |
| entityType | String | 필수 | 최대 50자 | 대상 엔티티 유형 |
| ipTitle | String | 선택 | 최대 250자 | IP 제목 |
| ipValue | String | 필수 | 최대 50자 | IP 값 |
| ipType | String | 필수 | 최대 20자 | IP 유형 |
| accessType | String | 필수 | 최대 20자 | 접근 유형 (ALLOW/DENY) |
| useYn | String | 선택 (기본: Y) | Y/N | 사용 여부 |

#### 출력 값

| 반환 타입 | 설명 |
|----------|------|
| ShareIpFilter | 단일 IP 필터 정보 |
| [ShareIpFilter] | IP 필터 목록 |
| ShareIpFilterResult | 페이지 처리된 목록 |

### 2.9 ShareServerKey (서버 키)

#### 입력 값

| 파라미터명 | 타입 | 필수 여부 | 허용 값/제약 조건 | 설명 |
|-----------|------|---------|----------------|------|
| oid | String | 선택 (자동 생성) | 최대 50자 | 고유 식별자 |
| keyType | String | 필수 | SIGN/ENCRYPT | 키 유형 |
| publicKey | String | 자동 생성 | 최대 2000자 | 공개키 |
| privateKey | String | 자동 생성 | 최대 2000자 | 개인키 |
| keyVersion | Integer | 자동 생성 | 1 이상 | 키 버전 |
| expired | String | 선택 | Y/N | 폐기 여부 |
| expiredTime | Long | 선택 | 타임스탬프 | 폐기 시간 |
| useYn | String | 선택 (기본: N) | Y/N | 사용 여부 |

#### 출력 값

| 반환 타입 | 설명 |
|----------|------|
| ShareServerKey | 단일 서버 키 정보 |
| [ShareServerKey] | 서버 키 목록 |
| ShareServerKeyResult | 페이지 처리된 목록 |
| KeyPair | Java KeyPair 객체 |

### 2.10 ShareHistory (이력/감사)

#### 입력 값

| 파라미터명 | 타입 | 필수 여부 | 허용 값/제약 조건 | 설명 |
|-----------|------|---------|----------------|------|
| oid | String | 선택 (자동 생성) | 최대 50자 | 고유 식별자 |
| sessionId | String | 선택 | 최대 250자 | 세션 ID |
| requestId | String | 선택 | 최대 250자 | 요청 ID |
| requestSeq | Integer | 선택 | 0 이상 | 요청 순서 |
| clientOid | String | 선택 | 최대 50자 | 클라이언트 OID |
| eventTime | Long | 선택 | 타임스탬프 | 이벤트 시간 |
| actorUserOid | String | 선택 | 최대 50자 | 수행자 OID |
| actorClientIp | String | 선택 | 최대 50자 | 수행자 IP |
| actorUserAgent | String | 선택 | 최대 500자 | 수행자 User-Agent |
| actionType | String | 필수 | 최대 50자 | 액션 유형 |
| targetType | String | 필수 | 최대 50자 | 대상 유형 |
| targetOid | String | 필수 | 최대 50자 | 대상 OID |
| targetKey1 | String | 선택 | 최대 250자 | 대상 키1 |
| targetKey2 | String | 선택 | 최대 250자 | 대상 키2 |
| targetVersion | Integer | 선택 | 0 이상 | 대상 버전 |
| histSummary | String | 선택 | 최대 500자 | 이력 요약 |
| histReason | String | 선택 | 최대 1000자 | 이력 사유 |
| histBefore | String | 선택 | 최대 4000자 | 변경 전 데이터 |
| histAfter | String | 선택 | 최대 4000자 | 변경 후 데이터 |
| histSystem | String | 선택 | 최대 100자 | 시스템 정보 |
| histChecksum | String | 선택 | 최대 250자 | 체크섬 |
| rollbackOid | String | 선택 | 최대 50자 | 롤백 대상 OID |

#### 출력 값

| 반환 타입 | 설명 |
|----------|------|
| ShareHistory | 단일 이력 정보 |
| [ShareHistory] | 이력 목록 |
| ShareHistoryResult | 페이지 처리된 목록 |
| Integer | 다음 버전 번호 |

---

## 3. 비즈니스 로직 및 규칙

### 3.1 ShareConfig (시스템 설정) 비즈니스 로직

#### 주요 처리 흐름
1. **설정 등록 (add)**
   - OID가 없으면 자동 생성
   - 설정 ID, 그룹, 제목, 값 저장

2. **설정 수정 (edit)**
   - 기존 설정 값 업데이트
   - 이벤트 발행 (EDIT)

3. **설정 삭제 (remove)**
   - 물리 삭제 또는 논리 삭제
   - 이벤트 발행 (REMOVE)

### 3.2 ShareGroup (그룹/조직) 비즈니스 로직

#### 주요 처리 흐름
1. **그룹 등록 (add)**
   - OID 자동 생성
   - parentOid가 없으면 ROOT로 설정
   - fullPath 자동 생성: 상위 fullPath + 구분자 + OID
   - sortOrder 자동 생성: 같은 부모의 마지막 자식 + 1
   - 이벤트 발행 (ADD)

2. **그룹 수정 (edit)**
   - 기본 정보 수정
   - 이벤트 발행 (EDIT)

3. **그룹 삭제 (remove)**
   - useYn = "N"으로 논리 삭제
   - 이벤트 발행 (REMOVE)

4. **부모/순서 변경 (changeParentOrder)**
   - parentOid 변경 시 fullPath 재계산
   - preOid 기준으로 sortOrder 재조정
   - 자식들의 sortOrder 일괄 수정 (plusChildSortOrder)
   - 부모 변경 시 PATH_CHANGE 이벤트 발행

5. **사용여부 변경 (changeUseYn)**
   - useYn = "N"으로 변경 시: 자신과 모든 자식을 "N"으로 변경
   - useYn = "Y"로 변경 시: 부모 중 "N"이 있으면 변경 불가
   - 변경 시 PATH_CHANGE 이벤트 발행

#### 데이터 변환 규칙
- ROOT 판단: parentOid가 null 또는 빈 문자열
- fullPath: `/` 구분자로 연결된 경로
- sortOrder: 0부터 시작, 같은 부모 내에서 순차 증가

### 3.3 ShareCode (공통 코드) 비즈니스 로직

#### 주요 처리 흐름
1. **코드 등록 (add)**
   - OID 자동 생성
   - sortOrder가 없거나 1 미만이면 자동 생성
   - 같은 codeType의 마지막 코드 + 1

2. **코드 조회/수정/삭제**
   - 기본 CRUD 제공

### 3.4 ShareAuthCode (인증 코드) 비즈니스 로직

#### 주요 처리 흐름
1. **인증 코드 등록 (add)**
   - OID 자동 생성
   - 사용자/클라이언트별 인증 코드 저장

2. **인증 코드 조회/수정**
   - 기본 CRUD 제공
   - 만료 시간 관리

### 3.5 ShareDbCache / ShareSolidCache (캐시) 비즈니스 로직

#### 주요 처리 흐름
1. **캐시 등록 (add)**
   - cacheId가 없으면 자동 생성 (getNewCacheId)
   - expiresAt이 0이면 null로 설정 (무제한)
   - insertTime에 현재 시간 기록

2. **캐시 조회/수정/삭제**
   - 기본 CRUD 제공
   - TTL 기반 만료 관리

### 3.6 ShareIpFilter (IP 필터) 비즈니스 로직

#### 주요 처리 흐름
1. **IP 필터 등록 (add)**
   - OID 자동 생성
   - 엔티티(회사/사용자)별 IP 접근 규칙 저장
   - accessType: ALLOW(허용) / DENY(차단)

2. **IP 필터 조회/수정/삭제**
   - 기본 CRUD 제공

### 3.7 ShareServerKey (서버 키) 비즈니스 로직

#### 주요 처리 흐름
1. **키 생성 (add)**
   - 비대칭 키페어 자동 생성 (CryptoService)
   - 개인키/공개키 문자열 인코딩 (KeyPairCryptor)
   - keyVersion 자동 증가 (같은 keyType 내에서 최대값 + 1)
   - useYn = "N"으로 생성 (활성화 별도 필요)

2. **키 활성화 (enable)**
   - 동일 keyType의 기존 키는 모두 비활성화
   - 지정 키만 useYn = "Y"로 활성화
   - 이미 사용 중이거나 폐기된 키는 활성화 불가

3. **키 폐기 (expire)**
   - 사용 중인 키는 폐기 불가 (먼저 비활성화 필요)
   - expired = "Y", expiredTime 기록

4. **키 변환 (toKeyPair)**
   - 저장된 문자열 키를 Java KeyPair 객체로 변환

#### 예외 처리
- `CmException(DATA_NOT_FOUND)`: 키가 존재하지 않을 때
- `CmException(SERVER_KEY_NOT_EXPIRE_USING_KEY)`: 사용 중인 키 폐기 시도

### 3.8 ShareHistory (이력/감사) 비즈니스 로직

#### 주요 처리 흐름
1. **이력 등록 (add)**
   - OID 자동 생성
   - 데이터 변경 시 자동 또는 수동 기록

2. **버전 조회 (getNextTargetVersion)**
   - targetType + targetOid별 다음 버전 번호 조회

3. **롤백 (rollback)**
   - 지정 이력의 before/after를 반대로 저장
   - actionType = "ROLLBACK"
   - rollbackOid에 원본 이력 OID 기록
   - RollbackEventInterService를 통해 롤백 이벤트 발행

### 3.9 외부 의존성

| 의존 대상 | 용도 |
|----------|------|
| CryptoService | 비대칭 키페어 생성 |
| KeyPairCryptor | 키 문자열 인코딩/디코딩 |
| EventPublisher | 도메인 이벤트 발행 (ShareGroup) |
| RollbackEventInterService | 롤백 이벤트 발행 |

---

## 4. 요구사항 목록

| 요구사항 ID | 대분류 | 중분류 | 소분류 | 내용 | 중요도 | 상태 | 출처 | 비고 |
|------------|--------|--------|--------|------|--------|------|------|------|
| FR-SHARE-001 | FR | CONFIG | 설정 등록 | 시스템 설정값을 등록한다. OID 자동 생성 | 상 | 확정 | 소스분석 | |
| FR-SHARE-002 | FR | CONFIG | 설정 조회 | 설정을 OID 또는 검색 조건으로 조회한다. | 상 | 확정 | 소스분석 | |
| FR-SHARE-003 | FR | CONFIG | 설정 수정 | 설정값을 수정한다. 이벤트 발행 | 상 | 확정 | 소스분석 | |
| FR-SHARE-004 | FR | CONFIG | 설정 삭제 | 설정을 삭제한다. 이벤트 발행 | 상 | 확정 | 소스분석 | |
| FR-SHARE-005 | FR | GROUP | 그룹 등록 | 트리 구조의 그룹을 등록한다. fullPath/sortOrder 자동 생성 | 상 | 확정 | 소스분석 | |
| FR-SHARE-006 | FR | GROUP | 그룹 조회 | 그룹을 조회한다. 트리 구조 지원 | 상 | 확정 | 소스분석 | |
| FR-SHARE-007 | FR | GROUP | 그룹 수정 | 그룹 정보를 수정한다. 이벤트 발행 | 상 | 확정 | 소스분석 | |
| FR-SHARE-008 | FR | GROUP | 그룹 삭제 | 그룹을 논리 삭제(useYn=N)한다. 이벤트 발행 | 상 | 확정 | 소스분석 | |
| FR-SHARE-009 | FR | GROUP | 부모/순서 변경 | 그룹의 부모와 정렬 순서를 변경한다. 자식 sortOrder 일괄 수정 | 중 | 확정 | 소스분석 | |
| FR-SHARE-010 | FR | GROUP | 사용여부 변경 | 그룹 사용여부를 변경한다. 하위 그룹 일괄 적용 | 중 | 확정 | 소스분석 | |
| FR-SHARE-011 | FR | CODE | 코드 등록 | 공통 코드를 등록한다. sortOrder 자동 생성 | 상 | 확정 | 소스분석 | |
| FR-SHARE-012 | FR | CODE | 코드 조회 | 코드를 조회/검색한다. | 상 | 확정 | 소스분석 | |
| FR-SHARE-013 | FR | CODE | 코드 수정 | 코드 정보를 수정한다. | 상 | 확정 | 소스분석 | |
| FR-SHARE-014 | FR | CODE | 코드 삭제 | 코드를 삭제한다. | 상 | 확정 | 소스분석 | |
| FR-SHARE-015 | FR | AUTHCODE | 인증코드 등록 | 사용자/클라이언트별 인증 코드를 등록한다. | 중 | 확정 | 소스분석 | |
| FR-SHARE-016 | FR | AUTHCODE | 인증코드 조회 | 인증 코드를 조회한다. | 중 | 확정 | 소스분석 | |
| FR-SHARE-017 | FR | AUTHCODE | 인증코드 수정 | 인증 코드를 수정한다. | 중 | 확정 | 소스분석 | |
| FR-SHARE-018 | FR | DBCACHE | DB캐시 등록 | DB 기반 캐시를 등록한다. cacheId 자동 생성 | 상 | 확정 | 소스분석 | |
| FR-SHARE-019 | FR | DBCACHE | DB캐시 조회 | DB 캐시를 조회한다. | 상 | 확정 | 소스분석 | |
| FR-SHARE-020 | FR | SOLIDCACHE | Solid캐시 등록 | 영속 캐시를 등록한다. cacheId 자동 생성 | 상 | 확정 | 소스분석 | |
| FR-SHARE-021 | FR | SOLIDCACHE | Solid캐시 조회 | 영속 캐시를 조회한다. | 상 | 확정 | 소스분석 | |
| FR-SHARE-022 | FR | IPFILTER | IP필터 등록 | 엔티티별 IP 접근 규칙을 등록한다. | 중 | 확정 | 소스분석 | |
| FR-SHARE-023 | FR | IPFILTER | IP필터 조회 | IP 필터 규칙을 조회한다. | 중 | 확정 | 소스분석 | |
| FR-SHARE-024 | FR | SERVERKEY | 서버키 생성 | 비대칭 키페어를 생성하여 저장한다. keyVersion 자동 증가 | 상 | 확정 | 소스분석 | |
| FR-SHARE-025 | FR | SERVERKEY | 서버키 활성화 | 동일 타입의 기존 키를 비활성화하고 지정 키를 활성화한다. | 상 | 확정 | 소스분석 | |
| FR-SHARE-026 | FR | SERVERKEY | 서버키 폐기 | 키를 폐기한다. 사용 중인 키는 폐기 불가 | 상 | 확정 | 소스분석 | |
| FR-SHARE-027 | FR | SERVERKEY | 서버키 변환 | 저장된 문자열 키를 KeyPair 객체로 변환한다. | 중 | 확정 | 소스분석 | |
| FR-SHARE-028 | FR | HISTORY | 이력 등록 | 데이터 변경 이력을 등록한다. | 상 | 확정 | 소스분석 | |
| FR-SHARE-029 | FR | HISTORY | 이력 조회 | 이력을 조회/검색한다. | 상 | 확정 | 소스분석 | |
| FR-SHARE-030 | FR | HISTORY | 버전 조회 | 대상별 다음 버전 번호를 조회한다. | 중 | 확정 | 소스분석 | |
| FR-SHARE-031 | FR | HISTORY | 롤백 | 지정 이력을 롤백한다. before/after 반대 저장 | 중 | 확정 | 소스분석 | |
| FR-SHARE-032 | NFR | API | GraphQL API | 모든 기능은 GraphQL API로 제공한다. | 상 | 확정 | 소스분석 | |
| FR-SHARE-033 | NFR | ARCHITECTURE | 계층 구조 | Controller → GraphQL Service → Service → Persistence 계층 | 상 | 확정 | 소스분석 | |
| FR-SHARE-034 | NFR | EVENT | 이벤트 발행 | 데이터 변경 시 ADD/EDIT/REMOVE/PATH_CHANGE 이벤트 발행 | 중 | 확정 | 소스분석 | |
| FR-SHARE-035 | NFR | SECURITY | 키 관리 | 비대칭 키는 자동 생성되며 안전하게 관리된다. | 상 | 확정 | 소스분석 | |
| FR-SHARE-036 | NFR | CACHE | 캐시 만료 | TTL 기반 캐시 만료 관리를 지원한다. | 중 | 확정 | 소스분석 | |

---

## 5. 프로젝트 구조

```
now-share/
├── now-share-cmm                    # 공통 DTO, Constant
├── now-share-persistence            # Repository 인터페이스
├── now-share-persistence-jpa        # JPA 구현체
├── now-share-persistence-rest       # RestClient 구현체
├── now-share-persistence-rest-controller  # REST API Controller
├── now-share-service                # Service 인터페이스
├── now-share-service-default        # Service 구현체
├── now-share-inter                  # Inter Service 인터페이스
├── now-share-inter-default          # Inter Service 구현체
├── now-share-graphql-service        # GraphQL Service 인터페이스
├── now-share-graphql-service-default    # GraphQL Service 구현체
├── now-share-graphql-service-default-controller  # GraphQL Controller
└── now-share-webmvc-server          # Spring Boot 서버
```

## 6. 데이터베이스 테이블

| 테이블명 | 설명 |
|---------|------|
| now_share_config | 시스템 설정 정보 |
| now_share_group | 그룹/조직 정보 (트리 구조) |
| now_share_code | 공통 코드 정보 |
| now_share_auth_code | 인증 코드 정보 |
| now_share_db_cache | DB 캐시 |
| now_share_solid_cache | Solid 캐시 |
| now_share_ip_filter | IP 필터 규칙 |
| now_share_server_key | 서버 비대칭 키 |
| now_share_history | 이력/감사 로그 |

## 7. GraphQL 스키마

### Query (공통 패턴)
- `get{Entity}(oid: String!)` - 단일 조회
- `list{Entity}(searchParam: SearchParam)` - 목록 조회
- `listWithPage{Entity}(searchParam: SearchParam)` - 페이징 목록
- `count{Entity}(searchParam: SearchParam)` - 카운트
- `countAll{Entity}` - 전체 카운트

### Mutation (공통 패턴)
- `add{Entity}(input: XxxInput)` - 등록
- `edit{Entity}(input: XxxInput)` - 수정
- `remove{Entity}(oid: String!)` - 삭제

### 엔티티별 추가 Mutation
- **ShareGroup**: `changeParentOrder`, `changeUseYn`
- **ShareServerKey**: `enable`, `expire`
- **ShareHistory**: `rollback`

---

*작성일: 2025-06-25*  
*작성자: AI Assistant*  
*대상 프로젝트: now-share*
