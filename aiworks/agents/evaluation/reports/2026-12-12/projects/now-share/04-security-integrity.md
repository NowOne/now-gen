# now-share · 04 보안·무결성

**데이터 무결성은 운영 전 개선 필요. 권한·테넌트 격리의 운영 판정은 보류한다. 신규 발견 2건은 이력 저장에 관한 사항이다.**

| 항목 | 내용 |
|---|---|
| 평가 회차 · 지시서 | [2026-12-12](../../README.md) · v3.1 · [04 단계](../../../../04-security-integrity.md) |
| 평가 시각 · 상태 | 2026-12-13 22:46 KST · PARTIAL |
| 평가 대상 | `:now-share:now-share-*` 11개. 상위 `:now-share`는 구조 집계에서만 취급 |
| 회차 기준 → 이번 검토 | `local/devel` @ `e26e1cea5` → `devel` @ `57d7d73f95dd87821e52a8641106a2cd871cb295` · 시작 시 clean |
| 범위 | [01 목록](../../01-project-discovery.md) · [02 구조](../../02-architecture-foundation.md) · [공통 04](../../shared/04-security-integrity.md) 연계. Gradle·소스·테스트 목록 전수 검색, 아래 경로 상세 표본 |
| 검증 수준 | 정적 검토. 두 커밋 사이 now-share 변경은 README에 한정. 조립 서버와 문서는 이번 커밋에서 다시 확인 |

## 영역별 평가

| 프로젝트 접미사 | C 보안 | H 무결성 | 근거와 연결 ID |
| --- | --- | --- | --- |
| cmm | 2 | 2 | 이력 입력과 DTO 간 요청·체크섬 변환. F-04-019 |
| inter | N/A | 2 | 저장 인자의 누락 의미가 불명확. F-03-003 |
| inter-default | 2 | 2 | 해시 산출과 캐시 예외 경로가 다름. F-03-003 |
| service | N/A | 2 | 롤백 이벤트 계약과 실제 복원 범위 구분. F-04-019 |
| service-default | HOLD | 2 | 그룹 구조 보존과 이력 복제 경로. F-04-019 |
| persistence | N/A | 2 | 버전 조회와 저장이 분리됨. F-04-020 |
| persistence-jpa | HOLD | 2 | 캐시 잠금과 이력 버전 경쟁은 별도. F-04-020 |
| graphql-service | 2 | 2 | 서버 SDL 사용 여부에 따라 입력 경계가 달라짐. F-02-003 |
| graphql-service-default | HOLD | 2 | 이력 호출을 업무 서비스에 위임. F-04-019 |
| graphql-service-default-controller | HOLD | 2 | 공통 권한 검사 적용 범위 확인 필요. F-04-003 |
| webmvc | N/A | N/A | 조립 전용. 관리 서버에서 통합 검증 |

## 보안 경계와 호출 흐름

| 경계 | 진입점과 보호 방식 | 확인 수준·한계 |
|---|---|---|
| 인증 → 인가 → 기능 | [관리 서버 SecurityConfig](../../../../../../../now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/spring/config/SecurityConfig.java#L80)와 [검사기 연결](../../../../../../../now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/spring/config/SecurityConfig.java#L139) → [공통 경로 검사](../../../../../../../now-cm/now-cm-graphql-controller/src/main/java/com/nowone/cm/graphql/controller/GqlSchemaMappingAspect.java#L54) → [이력 Mutation](../../../../../../../now-share/now-share-graphql-service-default-controller/src/main/java/com/nowone/share/graphql/controller/ShareHistoryMutationGqlController.java#L46) 및 [자식 필드](../../../../../../../now-share/now-share-graphql-service-default-controller/src/main/java/com/nowone/share/graphql/controller/ShareHistoryMutationGqlController.java#L59) | 계정·경로 검사 코드를 확인했다. [프로필별 HTTP 설정](../../../../../../../now-inter/security-impl/src/main/java/com/nowone/web/mvc/spring/config/AbstractSecurityConfig.java#L526)과 회사·대상별 실제 결정은 F-04-003 RECHECK |
| 테넌트 → 연결 → 반납 | [JpaConfig](../../../../../../../now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/spring/config/JpaConfig.java#L25) → [현재 식별자](../../../../../../../now-cm/now-cm-multi-tenant/src/main/java/com/nowone/cm/tenant/SchemaCurrentTenantIdentifierResolver.java#L38) → [연결 제공자](../../../../../../../now-cm/now-cm-multi-tenant/src/main/java/com/nowone/cm/tenant/SchemaMultiTenantConnectionProvider.java#L43) → [반납](../../../../../../../now-cm/now-cm-multi-tenant/src/main/java/com/nowone/cm/tenant/SchemaMultiTenantConnectionProvider.java#L66) | 컨텍스트·스키마 부재 시 기본값을 선택한다. 스키마 설정 실패 시 닫기, 반납 시 복원·닫기를 확인했다. 초기 설정의 연결 관리는 별개인 F-04-018 |
| 요청 → 변경 이력 | [서버 SDL](../../../../../../../now-mvc-server/now-admin-mvc-server/src/main/resources/graphqlall/share/share.history.graphqls#L81) → [oid·reason](../../../../../../../now-share/now-share-graphql-service-default-controller/src/main/java/com/nowone/share/graphql/controller/ShareHistoryMutationGqlController.java#L59) → [위임](../../../../../../../now-share/now-share-graphql-service-default/src/main/java/com/nowone/share/graphql/service/impl/DefaultShareHistoryGqlService.java#L35) → [트랜잭션](../../../../../../../now-share/now-share-service-default/src/main/java/com/nowone/share/service/impl/DefaultShareHistoryService.java#L66) | 원본 조회·신규 행 저장·이벤트 발행 순서 확인. 이유의 업무상 유효성, 대상별 허용 여부, 응답 내용은 통합 검증 필요 |
| 변경 → 실패 처리 | [일회성 캐시 소비](../../../../../../../now-share/now-share-persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/ShareDbCacheJPAdapterRepository.java#L217) → [쓰기 잠금](../../../../../../../now-share/now-share-persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/repository/ShareDbCacheJPARepository.java#L38) → 만료 판정·값 복사·삭제 | 해시와 키 바이트를 함께 확인. [동시 소비](../../../../../../../now-share/now-share-persistence-jpa/src/test/java/com/nowone/share/persistence/jpa/ShareDbCacheConsumeContractTest.java#L96) 및 [외부 트랜잭션 복귀](../../../../../../../now-share/now-share-persistence-jpa/src/test/java/com/nowone/share/persistence/jpa/ShareDbCacheConsumeContractTest.java#L118) 테스트가 존재한다. 운영 DB에서의 보장은 보류 |
| 외부 호출 실패 | 표본에서 외부 HTTP 호출은 N/A. [그룹 후속 작업](../../../../../../../now-share/now-share-service-default/src/main/java/com/nowone/share/service/event/ShareGroupEventListener.java#L34)은 커밋 후 비동기 별도 트랜잭션 | [발행 중 실패](../../../../../../../now-share/now-share-service-default/src/test/java/com/nowone/share/service/impl/ShareGroupTreeIntegrationTest.java#L99)와 커밋 후 실패를 분리한다. 후자는 원거래를 되돌리지 못하므로 재처리·관측 근거 필요 |

[멀티테넌트 설계](../../../../../../../docs/architecture/multi-tenant.md#L17) 기준으로 스키마 선택과 회사 접근 권한은 서로 다른 검증 대상이다. compOid 조건만으로 판정하지 않았다. [공통 평가](../../shared/04-security-integrity.md)의 H2 연결 재사용 근거는 참고하되 관리 서버의 실제 회사 선택과 비동기 문맥 전달은 HOLD로 남긴다. F-02-005·006, F-05-002를 유지한다.

## 확인된 무결성 문제와 추가 검증 대상

### F-04-019 · 롤백 이력에 원본 체크섬과 요청 식별자 복사

| 항목 | 내용 |
| --- | --- |
| 관련 평가 영역 · 발견 유형 | H · 자체 결함 |
| 원인 프로젝트 | now-share-service-default |
| 영향 프로젝트 | 이력 저장소, GraphQL 롤백, 감사 이력 소비자 |
| 심각도 · 확신도 · 확인 상태 | High · 높음 · 정적 확인 |
| AI 복제 위험도 · 개선 우선순위 | R2 · P1 |
| 관련 파일·심볼 | [rollback](../../../../../../../now-share/now-share-service-default/src/main/java/com/nowone/share/service/impl/DefaultShareHistoryService.java#L68) · [해시 입력](https://github.com/NowOne/now-gen/blob/5eaf2ab3892bfe329dbf380b0772f95f442c6ec1/aiworks/archive/sources.md#abstractshareeventhistoryinterservice-l20) · [일반 addEvent](../../../../../../../now-share/now-share-inter-default/src/main/java/com/nowone/share/inter/impl/DefaultShareEventHistoryInterService.java#L20) · [요청 매핑](../../../../../../../now-share/now-share-persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/ShareHistoryJPAdapterRepository.java#L116) · [체크섬 매핑](../../../../../../../now-share/now-share-persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/ShareHistoryJPAdapterRepository.java#L134) |
| 기대 동작 | 신규 이력 해시는 저장 행의 동작·대상·전후 상태·이벤트 시각에 대응하고 원본 연결은 rollbackOid에 남아야 한다. |
| 실제 동작 | 원본 toBuilder에서 신규 OID·버전·동작과 전후 값을 변경하지만 histChecksum과 requestId·requestSeq를 유지한다. 일반 addEvent를 거치지 않고 repository.add 후 원본을 발행·반환한다. 일반 경로도 체크섬이 null일 때만 계산한다. |
| 발생 조건 및 영향 | 일반 변경을 되돌릴 때 새 행의 해시 입력과 원본 해시가 대응하지 않는다. [요청 순번 유일 제약](../../../../../../../docs/db/dbml/share.dbml#L404)이 실제 적용되고 두 값이 채워졌다면 원본과 키도 겹친다. 운영 저장 실패 여부는 미확인이다. |
| 반대 근거 및 보완 장치 | [필수 열](../../../../../../../now-share/now-share-persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/entity/ShareHistoryEntity.java#L127)은 값의 존재만 요구한다. [이벤트 발행기](../../../../../../../now-inter/common-impl/src/main/java/com/nowone/common/service/impl/DefaultRollbackEventInterService.java#L22)의 분기는 HrUser에 한정된다. [문서](../../../../../../../docs/reference/event-history.md#L24)처럼 이력 저장과 업무 복원을 구분해야 한다. |
| AI 복제 영향 | DTO 복제 시 새 이력에 맞게 다시 산출할 값을 생략할 수 있다. |
| 최소 개선안 | 신규 요청·순번·시각의 출처를 정하고 완성된 롤백 DTO로 체크섬을 다시 계산한다. 원본 참조와 반환 대상, 지원하는 복원 유형을 명시한다. |
| 완료 검증 방법 | 원본과 새 행을 재조회해 원본 불변, 전후 교환, 해시 재계산 일치, 요청 키 유일성, 지원 유형별 이벤트와 응답을 검증한다. 저장 실패 시 발행되지 않아야 한다. |

### F-04-020 · 동일 대상의 버전 조회와 이력 저장 사이 경쟁

| 항목 | 내용 |
| --- | --- |
| 관련 평가 영역 · 발견 유형 | H · 통합 결함 |
| 원인 프로젝트 | now-share-persistence-jpa |
| 영향 프로젝트 | 일반 이벤트 기록과 롤백 서비스 |
| 심각도 · 확신도 · 확인 상태 | Medium (잠재) · 중간 · 추가 검증 필요 |
| AI 복제 위험도 · 개선 우선순위 | R2 · P1 |
| 관련 파일·심볼 | [일반 이력](../../../../../../../now-inter/common-impl/src/main/java/com/nowone/common/service/impl/DefaultEventHistoryService.java#L64) · [롤백 채번](../../../../../../../now-share/now-share-service-default/src/main/java/com/nowone/share/service/impl/DefaultShareHistoryService.java#L72) · [분기](../../../../../../../now-share/now-share-persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/ShareHistoryJPAdapterRepository.java#L317) · [두 MAX+1 쿼리](../../../../../../../now-share/now-share-persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/repository/ShareHistoryJPARepository.java#L23) |
| 기대 동작 | 동시에 같은 대상을 기록하더라도 성공한 이력은 서로 다른 버전을 갖고 충돌 결과가 호출자에게 명확해야 한다. |
| 실제 동작 | 일반 OID와 null OID 모두 최댓값 조회 후 별도 저장한다. 표본에서 조회부터 저장까지 같은 체인을 직렬화하거나 충돌 후 새 트랜잭션으로 재시도하는 근거를 확인하지 못했다. |
| 발생 조건 및 영향 | 같은 최댓값을 읽으면 같은 번호를 선택할 수 있다. 중복 저장 또는 한 요청의 실패 여부는 실 DB 제약·격리 수준·상위 재처리에 달려 있다. |
| 반대 근거 및 보완 장치 | [DBML](../../../../../../../docs/db/dbml/share.dbml#L416)은 유일 키를 설계했다. [엔티티](../../../../../../../now-share/now-share-persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/entity/ShareHistoryEntity.java#L38)만으로 설치된 DDL을 확정할 수 없다. [순차 보완](../../../../../../../docs/reference/event-history.md#L61)은 null 그룹의 조회를 분리한다. |
| AI 복제 영향 | 다른 감사 이력에서 MAX+1을 원자적 번호 발급으로 오인할 수 있다. |
| 최소 개선안 | DB별 null 체인 의미와 충돌 정책을 정한다. 유일성 보장과 함께 체인별 직렬화 또는 제한된 재시도·명시적 실패 중 적합한 방법을 선택한다. |
| 완료 검증 방법 | 격리 DB에서 OID 유무별 동시 요청을 제어하고 성공 건수·최종 버전 집합·충돌 분류·후속 이벤트 수를 비교한다. |

## 실패 검증과 사용 제한

| 우선순위 | 추가 검증 | 기대 결과 |
|---|---|---|
| P1 | 허용·거부 역할, 회사 전환, 컨텍스트 누락과 비동기 실행 후 스레드 재사용 | 허용 범위만 처리하고 거부 시 행·이벤트 변경 없음. 후속 요청에 문맥 잔류 없음 |
| P1 | 빈 사유, 없는 원본, 반복 롤백, 미지원 유형, 커밋 전후 예외 | 명시한 계약대로 거부·복원하고 실패 시 이력과 업무 상태를 구분해 추적 |
| P2 | 만료 경계·잠금 대기·직렬화 실패 | 한 번만 소비하고 오류 시 복귀. 로그의 캐시 키에 민감값이 노출되지 않는지 점검 |
| P2 | 운영 프로필·로그 정책·의존성 잠금과 공급망 검증 기록 | 실제 배포 구성 및 승인된 진단 결과로 확인. F-02-007 연계 |

확인된 공격이나 운영 데이터 손실 사례는 없다. 인증·회사 격리 통과 선언, 취약점 유무 판정, 범용 롤백 예제 채택은 보류한다. 운영 시스템에 요청하지 않았다.

## 후속 평가 전달

[03 프로젝트 품질](03-project-quality.md)의 TTL 경로와 무효화 표시는 기존 ID를 참조한다. [05 테스트·운영](05-test-operation.md)에서 F-04-019·020을 검출하는 단언과 실행 환경을 분리해 평가한다.

`git ls-files`, `git diff`, `rg`와 파일 직접 열람을 사용했다. Graphify 질의 시간 초과로 12월 11일 그래프 요약은 탐색에만 참고했다. 빌드·테스트·생성기·DB 접속은 수행하지 않았다. 점수는 4점 만점이며 HOLD는 증거 부족, N/A는 역할상 해당 없음이다.
