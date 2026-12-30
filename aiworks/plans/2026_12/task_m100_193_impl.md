# 구현계획서 v1 — 캐시 ID 계약 명확화 및 서비스 위임 회귀 테스트 (#193)

- 작성일: 2026-12-05.
- Issue: [github:NowOne/now-msa#193](https://github.com/NowOne/now-msa/issues/193), 담당자 `NowOne`.
- 마일스톤: GitHub `V1.0.0`(번호 2), 문서 식별자 `m100`.
- 브랜치·경로: `local/task193` / `D:/now_works/wt/task193/now-msa`.
- 기준 HEAD: `3f91df1f8c37ad052d34952c7612cf55db2714ae`.
- 상위 계약: [수행계획서 v1](task_m100_193.md) §3 D1~D5, §5 허용 파일, §6 Stage 1~4.
- 수행계획·Batch 승인: 2026-12-05 사용자 **“batch 모드 승인”**. Stage 사전 승인과 본 구현계획 승인은 구분한다.
- 현재 상태: 구현계획 초안, **구현계획·소스 수정·단계별 커밋 승인 대기**. 이번에는 문서·상태만 작성한다.

## 1. 설계 고정 사항

수행계획의 D1~D5를 변경하지 않는다.

1. 캐시 조회의 표준 UUID·대소문자·축약형은 JDK 25 `UUID.fromString` 기존 해석을 유지한다. trim·canonical 길이·버전 검사나 Base64/Base32 경로를 추가하지 않는다.
2. 캐시 조회의 null/empty/blank는 `NULL_ERROR`와 인자 `oid`, 나머지 UUID 파싱 실패는 `DATA_VALIDATE_ERROR`와 인자 `oid`인 `CmException`으로 정규화한다. 원래 입력을 메시지·인자에 넣지 않는다.
3. UUID 파싱의 `IllegalArgumentException`만 변환 경계 안에서 처리한다. `cmService.get` 호출은 catch 바깥에 둬 하위 예외 타입·인스턴스를 보존한다.
4. 기반 `edit`는 전달 DTO를 변환하지 않는다. 실제 Share 수정은 OID 우선·`toBuilder` 복사·cacheId-only 미지원이라는 기존 동작을 유지한다.
5. 기반 `remove(D dto)`와 하위 삭제의 cacheId 우선/OID 폴백/양쪽 부재 `NULL_ERROR(oid)`를 유지한다.
6. 두 기반 생성자에 `Objects.requireNonNull(cmService, "cmService")`를 적용한다. 생성자 인자는 타입 이름에 맞춰 `cmService`, 기존 `protected service` 필드는 하위 클래스 호환을 위해 유지한다.
7. 인터페이스의 8개 메서드에는 용도·인자·반환값·부재/오류 책임을 한국어 Javadoc으로 작성한다. 일반 인터페이스에 모든 ID가 UUID라는 잘못된 제약을 붙이지 않고 캐시 특화 설명은 캐시 기반 클래스에 둔다.

공개 메서드·제네릭·생성자 타입, 모듈 의존성 및 생성 템플릿은 변경하지 않는다. SearchParam·DTO·하위 결과의 독자 null 정책이나 deep-copy 정책을 추가하지 않는다.

## 2. 파일별 책임과 변경 한계

실제 허용 경로는 수행계획 §5의 8개 Java 파일 및 작업 문서·상태·그래프 목록을 그대로 사용한다. 아래 짧은 이름은 그 정확한 경로를 가리킨다.

| 파일 | 변경 내용 | 소유·검증 |
| --- | --- | --- |
| `GqlService.java` | 실제 `remove(D dto)`를 포함한 8개 공개 메서드 설명. ID 타입별 의미·부재/예외 위임 책임 구분 | 공통 구현 담당 / 리뷰 담당 |
| `AbstractGqlService.java` | 생성자 null 가드·주석. CRUD·검색 동작 변경 없음 | 공통 구현 담당 / 공통 테스트 |
| `AbstractSolidCacheGqlService.java` | 조회 오류의 국소 정규화, 생성자 가드·ID 책임 설명, 미사용 삭제 변환 주석 제거 | 공통 구현 담당 / 캐시 테스트 |
| `AbstractGqlServiceTest.java` | 대역으로 8개 위임, 반환 참조·값·부재·예외와 생성자 가드 검증 | 공통 테스트 담당 |
| `AbstractSolidCacheGqlServiceTest.java` | 16바이트 변환·조회 오류 차단·기타 위임과 생성자 가드 검증 | 공통 테스트 담당 |
| `DefaultShareSolidCacheGqlServiceTest.java` | 실제 Share 구현의 수정 우선순위·원본 보존·하위 호출 검증 | 소비 테스트 담당 |
| `DefaultShareDbCacheGqlServiceTest.java` | DB 캐시 실제 구현에 동일한 계약 검증 | 소비 테스트 담당 |
| `AbstractSolidCacheJPAAdapterContractTest.java` | 운영 DB 없는 실제 어댑터 삭제 ID 선택·오류 분기 검증 | 어댑터 테스트 담당 |

운영 소스는 공통 3개 파일만 수정한다. Share 운영 구현체·하위 JPA 운영 코드·DTO·UuidUtil·GraphQL Resolver·build.gradle은 읽기 전용이다. 보조 테스트 클래스는 승인된 테스트 파일 내부의 중첩 타입으로 두며 새 공용 fixture 파일은 만들지 않는다.

## 3. 테스트 구성

### 3.1 공통 서비스 위임

- Spring 컨텍스트 없이 추상 클래스를 최소 테스트 하위 타입으로 구체화한다. CmService는 Mockito 또는 메서드별 호출을 기록하는 대역으로 주입한다.
- `get`, `add`, `edit`, `remove`, `list`, `listWithPage`, `count`, `countAll` 각각 하위 호출 1회와 정확한 인자를 확인한다.
- DTO·SearchParam·목록·페이지는 동일 객체 전달/반환을 확인한다. 카운트는 알려진 Long 값으로 비교한다.
- 하위 null 반환을 임의 예외나 빈 목록으로 바꾸지 않는지, 합성 하위 예외를 같은 인스턴스로 전파하는지 확인한다.
- 생성자 null 가드는 두 클래스 각각 생성 시 실패하고 하위 호출이 없음을 확인한다. 유효 협력자 생성 경로는 기존 위임 테스트로 함께 검증한다.

### 3.2 캐시 조회

| 입력 | 기대 결과 |
| --- | --- |
| 표준 UUID·대문자 UUID·기존 축약 UUID | 독립적으로 만든 UUID 비트의 16바이트와 동일, get 1회 |
| null·빈 문자열·공백만인 문자열 | `CmException`, errorId=`NULL_ERROR`의 기존 값, msgArgs=`["oid"]`, get 0회 |
| 형식 오류·앞뒤 공백 포함 비어 있지 않은 UUID | `CmException`, errorId=`DATA_VALIDATE_ERROR`의 기존 값, msgArgs=`["oid"]`, get 0회 |
| 유효 UUID에 하위 get이 예외를 던짐 | 하위 예외의 같은 인스턴스 전파; 입력 오류로 오분류하지 않음 |

예상 바이트는 테스트에서 `ByteBuffer`와 고정 UUID 비트로 구성해 검증 대상 `UuidUtil.toBytes`로 기대값까지 계산하는 순환 검증을 피한다. 합성 입력만 사용한다. UUIDv7 이외 버전을 거부하지 않는 기존 동작도 고정 UUID 사례로 보존한다.

### 3.3 Share 수정 매핑

두 실제 구현 클래스를 직접 생성하고 각 도메인 CmService 대역에 전달된 DTO를 캡처한다.

- OID만 있음: 변환된 cacheId가 포함된 새 DTO로 edit 1회.
- cacheId만 있음: 현재 OID 변환 실패를 보존하며 edit 0회. 신규 지원이나 D2 오류 코드의 수정 경로 확장은 하지 않는다.
- OID와 cacheId가 같음/다름: 모두 OID 변환값 우선, 원본 DTO·기존 cacheId 필드는 변경하지 않음.
- cacheGroup/cacheKey/cacheValue 등 대표 비식별자 필드는 복사 결과에서 보존한다. 배열 깊은 복사를 새 계약으로 선언하지 않는다.
- 하위 반환 DTO·null·예외는 그대로 보존한다.

### 3.4 삭제 폴백

실제 `AbstractSolidCacheJPAAdapter.remove(D)`의 ID 선택 로직과 `AbstractJPAAdapter.remove(byte[])`를 그대로 사용하되 DB 경계를 테스트 하위 타입으로 격리한다. Spring·DB·트랜잭션 컨텍스트는 시작하지 않는다.

- 같은 테스트 파일 안에 최소 concrete Entity 및 어댑터 하위 타입을 둔다. Lombok 테스트 annotation processing에 의존하지 않는다.
- `protected E delete(byte[] id)`와 `protected D convertToDTO(E entity)`만 대역으로 재정의해 선택된 ID와 반환값을 관찰한다. `remove(D)` 또는 `remove(byte[])`를 대체하지 않는다.
- 근거: `AbstractSolidCacheJPAAdapter.java:184`는 `super.remove(cacheId)`로 부모를 직접 호출한다. 부모 `AbstractJPAAdapter.java:611–616`의 `this.delete(id)`·`convertToDTO(saved)`는 동적 호출이므로 위 두 경계만 격리할 수 있다. `remove(byte[])` 오버라이드로 가로채는 설계는 사용하지 않는다.
- 생성자 인자(EntityManager·ModelMapper·IdGenerator)는 기존 의존성의 대역/인스턴스로 제공한다. 고정 테이블 이름과 `[solid_cache_name]`을 포함한 합성 query template을 제공해 실제 생성자 검증을 통과시키며 query를 실행하지 않는다.

- cacheId와 다른 OID가 함께 있으면 cacheId 우선.
- cacheId가 null이면 유효 OID의 UUID 바이트로 삭제.
- 양쪽 ID 부재면 기존 `NULL_ERROR(oid)` 및 하위 삭제 0회.
- 잘못된 OID의 기존 변환 실패를 보존한다. 이 경로를 캐시 조회 D2로 정규화하지 않는다.
- 기반 GraphQL `remove`가 DTO 자체를 그대로 위임한다는 공통 테스트와 결합해 책임 경계를 설명한다.

하위 클래스나 대역만으로 실제 삭제 분기를 검증할 수 없거나 운영 코드 수정·새 의존성이 필요하면 그 Stage를 중단하고 재승인받는다. 가짜 삭제 구현을 검증하고 실제 어댑터를 검증했다고 보고하지 않는다.

## 4. Stage별 순서·검증·커밋

| Stage | 구현·문서 범위 | 필수 검증과 진입 조건 |
| --- | --- | --- |
| 1 | 기존 정상·축약 UUID 및 공통 위임 테스트를 승인된 두 공통 테스트 파일에 추가. 초기 기준선 0건/NO-SOURCE는 소스 상태와 실제 명령 결과를 구분해 기록 | 아래 A/B dry-run으로 생성·배포·외부 작업 부재 확인 후 공통 테스트의 현재 계약 부분만 실행, 공통 compileJava. 성공 보고서와 승인된 계획/todo를 같은 첫 Stage 커밋에 포함 |
| 2 | 3개 공통 운영 파일에 D2/D5 및 설명 반영, 공통 테스트 파일에 새 오류·null 가드·하위 예외 보존 사례 추가 | B 공통 테스트 전부, 공통 compileJava·spotlessJavaCheck. 실패 없이 통과한 경우 Stage 2 보고·커밋 |
| 3 | Share 실제 구현 테스트 2개·어댑터 삭제 폴백 테스트 1개 추가 | C/D 정확 필터·해당 compileTestJava 및 영향 compileJava, 템플릿 정적 대조. 성공 시 Stage 3 보고·커밋 |
| 4 | 코드·계약 리뷰, 필요한 범위 내 정정, 최종 상태의 E/F 검사·Graphify, 수락 조건별 최종 보고·todo·WSM 갱신 | 변경 후 관련 테스트만 재검증, 유효한 B/C/D 결과 재사용. 범위·로그·XML 대조 후 Stage 4 및 최종 보고 커밋, 최종 승인 대기 |

Stage별 파일 쓰기는 겹치지 않게 지정하며 같은 테스트 파일의 Stage 1/2는 순차 처리한다. 이 문서·보고서·todo·WSM의 소유자는 orchestrator다. 코드 작성 담당은 지정 파일의 정확한 diff와 명령·종료 코드·로그·XML을 제출하며, orchestrator가 실제 산출물을 대조한다.

각 Stage의 검증 실패·범위 이탈·미결 설계가 발생하면 즉시 중단한다. RED 테스트 실행은 강제 중단의 예외가 아니다. Stage 1에는 현재 동작에 맞는 통과 테스트만 작성하고 Stage 2에 새 계약 구현과 대응 테스트를 함께 작성한다. 미완료 Stage는 커밋하지 않는다.

## 5. 실행 명령과 증거

아래 명령은 **현재 모두 미실행**이다. 정확 필터·오프라인 실행으로 범위를 제한한다.

### A. 실행 그래프 확인

```powershell
./gradlew.bat --offline --console=plain :now-cm:now-cm-graphql-service:build --dry-run
./gradlew.bat --offline --console=plain :now-share:now-share-graphql-service-default:test :now-cm:now-cm-data-jpa:test :now-mvc-server:now-admin-mvc-server:compileJava --dry-run
```

dry-run에 생성·배포·서버 기동·UI 재생성 작업이 있으면 실제 명령을 실행하지 않는다. 허용되지 않은 전이 작업을 우회하거나 제외 인자를 임의 추가하지 않고 재승인받는다.

### B. 공통 계약

```powershell
./gradlew.bat --offline --console=plain :now-cm:now-cm-graphql-service:test --tests "com.nowone.cm.graphql.service.abst.AbstractGqlServiceTest" --tests "com.nowone.cm.graphql.service.abst.AbstractSolidCacheGqlServiceTest"
./gradlew.bat --offline --console=plain :now-cm:now-cm-graphql-service:compileJava :now-cm:now-cm-graphql-service:spotlessJavaCheck
```

### C. 실제 Share 소비 계약

```powershell
./gradlew.bat --offline --console=plain :now-share:now-share-graphql-service-default:test --tests "com.nowone.share.graphql.service.impl.DefaultShareSolidCacheGqlServiceTest" --tests "com.nowone.share.graphql.service.impl.DefaultShareDbCacheGqlServiceTest"
```

### D. 삭제 어댑터 계약

```powershell
./gradlew.bat --offline --console=plain :now-cm:now-cm-data-jpa:test --tests "com.nowone.cm.data.jpa.persistence.abst.AbstractSolidCacheJPAAdapterContractTest"
```

### E. 정착 상태 빌드·직접 소비 호환

```powershell
./gradlew.bat --offline --console=plain :now-cm:now-cm-graphql-service:build :now-share:now-share-graphql-service-default:compileJava :now-cm:now-cm-graphql-controller:compileJava :now-am:now-am-graphql-service:compileJava :now-cms:now-cms-graphql-service:compileJava :now-corp:now-corp-graphql-service:compileJava :now-ct:now-ct-graphql-service:compileJava :now-hr:now-hr-graphql-service:compileJava :now-login:now-login-graphql-service:compileJava :now-share:now-share-graphql-service:compileJava :now-mvc-server:now-admin-mvc-server:compileJava
./gradlew.bat --offline --console=plain :now-cm:now-cm-graphql-service:spotlessJavaCheck :now-share:now-share-graphql-service-default:spotlessJavaCheck :now-cm:now-cm-data-jpa:spotlessJavaCheck
```

소비 호환은 컴파일 증거다. 서버/DB 실행이나 전체 소비자 회귀 통과로 표현하지 않는다. E의 대상 한정 build가 공통 테스트를 다시 실행하면 그 XML을 최종 B 증거로 사용하고 불필요하게 B를 중복 실행하지 않는다. C/D는 관련 코드가 그대로인 경우 유효 결과를 재사용한다.

### F. 그래프·범위

```powershell
$env:GRAPHIFY_VIZ_NODE_LIMIT = "0"
graphify update .
git diff --check
git status --short
```

Worktree에 초기 그래프가 없다. 갱신 실패 또는 허용 목록 외 출력이 생기면 결과와 변경 파일을 보존·보고하고 자동 커밋하지 않는다. graph.html 생성·삭제 등 별도 쓰기가 필요하면 중단·재승인한다.

모든 실행 로그는 `.scratch/workflow/`의 #193 이름을 포함한 로그 또는 해당 모듈 build 출력에 보관한다. JUnit XML은 `build/test-results/test/TEST-*.xml`에서 tests/failures/errors/skipped를 실제 집계한다. `UP-TO-DATE`/`NO-SOURCE`를 새 테스트 실행으로 집계하지 않는다. 최초 새 테스트의 실제 실행은 해당 XML·태스크 출력으로 확인한다.

## 6. 코딩·포맷·리뷰

- Java Coding Standards를 Spring 프로젝트의 공통 기준으로 적용한다. 프로젝트의 명시적 타입·`var` 금지·상세 한국어 테스트 설명·인터페이스 주석·생성자 명명 규칙을 우선한다.
- 기존 DTO를 변경하지 않고 `toBuilder` 복사 계약을 관찰한다. 테스트용 fixture는 합성 UUID·바이트·문자열로만 구성한다.
- palantirJavaFormat 설정을 준수하고 허용 Java 파일에만 포맷을 맞춘다. 모듈 전체 `spotlessApply`·파일 이동/삭제·범위 밖 포맷은 하지 않는다.
- 리뷰는 D1~D5 일치, 입력 파싱 catch 범위, 하위 예외 보존, 기존 protected 필드/시그니처 유지, 얕은 복사의 과도한 보장 여부, 테스트가 실제 구현을 거치는지에 집중한다.
- 실제 GraphQL 요청의 오류 공개·HTTP 응답·인가와 실제 DB 삭제·트랜잭션·성능은 이번 테스트로 검증하지 않는다.

읽기 전용 explorer 조사 결과를 orchestrator가 실제 부모 `remove` 및 생성자 구현과 대조했다. 초기 `remove(byte[])` 가로채기 제안의 super dispatch 오류는 같은 조사 세션에서 정정받아 위 §3.4에 반영했다. 의존성의 정적 존재는 확인했지만 Gradle 해석·컴파일·테스트 실행 가능성은 아직 실측하지 않았다.

## 7. 승인·중단·복구

- 수행계획 v1의 SHA-256은 `358A65429061BE3641FBA03EF14198D031C03F33B42A670ABF5F9E4FA6D8D1A7`이며 승인 후 내용 변경은 없다.
- Stage 1~4 Batch 사전 일괄 승인은 확보했다. **본 구현계획 v1과 §2 범위의 소스·테스트 수정 및 단계별 커밋은 아직 미승인**이다.
- 최초 Stage 커밋에 계획·todo·Stage 1 결과를 포함하며 총 Stage 커밋은 4개를 기본으로 한다. 최대 6커밋·30파일·120분은 수행계획의 상한을 그대로 지킨다.
- 검증 실패·범위 이탈·미결 설계·예산 초과·파괴적 조작 필요·외부 시스템 연동 필요·사용자 변경 충돌의 7개 조건에 해당하면 즉시 `hold=BLOCKED`로 기록한다. 자동 수리·대안 적용·재시도하지 않는다.
- 복구는 마지막 성공 Stage 커밋 기준으로 설명하되 실제 revert·Worktree/브랜치 삭제는 별도 승인받는다.
- 최종 결과 승인·통합·push·Issue 종료는 별도 승인 대상으로 유지한다.

## 8. 현재 승인 요청

본 구현계획 v1에 따른 **8개 Java 파일 및 수행계획 §5 문서·상태·그래프 범위의 수정, 지정 검증 명령, Stage별 로컬 커밋**을 승인받는다. 승인 후에만 기존 사전 일괄 승인에 따라 Stage 1~4를 연속 실행한다.
