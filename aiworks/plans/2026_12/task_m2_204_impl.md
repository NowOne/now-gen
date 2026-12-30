# 구현계획서 v1 — GitHub #204: REST 저장소 요청 계약 및 원격 변경 안전성 보완

## 1. 승인 범위와 구현 전 조건

- [공식 이슈 #204](https://github.com/NowOne/now-msa/issues/204) · `m2` (V1.0.0) · `HIGH` · `local/task204` · `../wt/task204/now-msa`.
- [수행계획서 v1](task_m2_204.md)의 Stage 1~4 Batch 사전 일괄 승인을 받았다. 이 구현계획서, 소스 변경, 단계별 로컬 커밋 및 아래 기준점 갱신은 별도 승인 대기 중이다.
- 계획 기준 `ad9b046ce` 이후 `local/devel`에 #203 통합 커밋 `d12e603678d10470818a8e49a21a48ace1f2a1a3`이 들어왔다. 공통 파일 `AbstractTreeService.java`에서 #203 변경은 `processChangeUseYn` 구간, #204 변경은 `processChangeParentOrder`의 루트 진입 구간이다. 두 코드 구간은 직접 겹치지 않으나 오늘 할 일 문서는 양쪽이 수정했다.
- 구현 전에 별도 승인을 받아 **#204 Worktree에서만** `local/task204`를 위 커밋으로 fast-forward 한다. 이때 #204의 todo 추가분만 검증·백업해 잠시 분리한 뒤 #203 기록을 덮어쓰지 않고 재적용한다. 계획서·상태 파일은 보존한다. 공식 이슈, 기준 커밋, Worktree 변경 경로가 예상값과 다르거나 재적용 충돌이 나면 중단한다. 이 갱신은 Batch 진입 전의 승인된 준비 작업이며 `local/devel` 또는 다른 Worktree 통합이나 원격 push가 아니다.

## 2. 단계별 구현

### Stage 1 — `callByType` 본문 계약 고정

- `AbstractRestClient.requesterCallbyType`에서 기존 `createRequest`와 `executeRequest`를 사용한다. 경로, 입력의 타입/값, `GeneralDTO` 응답 참조 및 오류 봉투는 유지한다.
- `AbstractRepositoryRestController.callByType`은 요청 또는 `data` 누락을 저장소 위임 전에 기존 봉투의 오류로 돌려준다. 일반 CRUD나 새 HTTP 상태 규약은 이 단계에서 바꾸지 않는다.
- `AbstractRestClientContractTest`에서 구체 테스트용 클라이언트·컨트롤러·저장소 대역으로 본문 래핑, 저장소의 수신 타입·값, 정상 응답 및 누락 시 무위임을 검증한다. DB, 실제 HTTP 네트워크, 소스 생성은 사용하지 않는다.

### Stage 2 — 검색 전송 객체를 한 곳에서 변환

- `SearchParam`에서 `SearchInput.Param`으로 옮기는 명시적 변환을 `now-cm-data` 내부 타입에 둔다. 변환은 JavaBean getter가 아닌 이름으로 제공한다. 내부 `params`를 그대로 노출하지 않고 `Entry`로 복사한다.
- `SearchInput.Column`은 기본 생성자와 `setKeyword(String)`을 보존한다. `column`, `keyword(Object)`, `opType`을 받는 생성자에 JDK `@ConstructorProperties`로 입력 이름을 명시하고, 실제 Jackson 계약 테스트에서 문자열·수치·리스트가 보존되는지 확인한다. Jackson이 이 생성자를 사용하지 않으면 기존 setter 시그니처나 전역 매퍼를 임의 변경하지 않고 중단한다. 내부 전용 `origin=true`는 원격에서 거부하며 서버 입력에 새 권한 플래그를 추가하지 않는다.
- `getFirst/list/listWithPage/count`가 같은 전송 변환을 거친다. 순서형 검색 조건·정렬, 이름 있는 옵션, 논리 결합, `needPage/all`, `offset/limit`, `page/size`를 보존한다. 실제 저장소 대역이 받은 `SearchParam`을 비교하며, 단순 JSON 문자열 비교만으로 통과시키지 않는다.
- `RestSearchContractTest`는 의존성 추가 없이 변환과 기본값을 검증한다. 직렬화·역직렬화 검증은 REST 계약 테스트에서 수행한다.

### Stage 3 — 루트 트리 이동에서 첫 원격 쓰기 전 차단

- `CmTreeRepository`에 루트 부모·순서 변경의 지원 여부를 검증하는 문서화된 기본 훅을 추가한다. 기존 로컬 구현의 기본 동작은 유지하며 `AbstractTreeRestRepository`에서는 `UnsupportedOperationException`으로 중단한다.
- `AbstractTreeService.processChangeParentOrder`는 부모 값을 정규화한 직후 루트 경로에만 이 훅을 적용한다. 비루트는 기존 `lockByOid` 실패 경계를 유지한다. #203의 상태 변경 메서드, 기존 락 계약 또는 로컬 JPA 변경 흐름을 수정하지 않는다.
- `AbstractTreeRestRepositoryTest`는 실제 REST 추상 구현으로 루트 `null` 및 빈 부모 값, 비루트에서 조회·변경·HTTP 호출이 없음을 검증한다. `TreeMoveCapabilityTest`는 로컬 대역의 루트 경로가 기존 조회·변경에 도달함을 검증한다. 기준점 갱신으로 따라오는 #203 `AbstractTreeServiceTest`도 함께 실행하되 수정하지 않는다.

### Stage 4 — HTTP 응답 경계 및 배포 전제

- 같은 격리 계약 테스트를 확장해 페이지의 항목·메타데이터, 조회 미존재, 빈 HTTP 본문, `success=false` 봉투 및 HTTP 상태 오류를 구분한다. 단건 조회의 정상 `data=null`은 DTO 변환에 넘기지 않는다. 빈 HTTP 본문은 조회 미존재로 취급하지 않으며 기존 봉투의 오류 코드와 HTTP 오류는 숨기지 않는다.
- `docs/manual/architecture.md` REST 절에 검색 변환과 원격 트리 제한, 실제 조립 시 서비스 신원·작업별 최소 권한·전송 보안·서버 소유 감사 필드 검증 필요성을 기록한다. 공개/운영 경로와 권한 설정은 변경하지 않는다.
- 각 Stage 검증·로컬 커밋 뒤 승인 범위의 후속 단계만 실행한다. 마지막 상태에서는 지정 모듈의 패키징·회귀·포맷, 변경 파일 범위, Graphify 갱신을 확인하고 최종 보고서에 남긴다. Stage 보고서와 최종 보고서는 수행계획서 §5의 경로를 따른다.

## 3. 검증 명령과 통과 기준

Windows에서 저장소 루트의 `.\gradlew.bat --offline --console=plain`을 사용한다. Gradle 9.1.0 배포본이 캐시에 있는지 먼저 읽기 전용으로 확인한다. 없거나 오프라인 테스트 의존성을 해결할 수 없으면 다운로드나 버전 변경 없이 중단한다.

| 범위 | 대상 태스크 및 필터 |
|---|---|
| 진입 기준선 | 아래 대상과 최종 패키징·포맷 태스크를 먼저 `--dry-run`으로 검사. REST `test --tests 'com.nowone.cm.restclient.AbstractTreeRestRepositoryTest'`, 데이터 `test --tests 'com.nowone.cm.data.search.SearchInputTest' --tests 'com.nowone.cm.data.search.SearchParamTest'`, 서비스 `test --tests 'com.nowone.cm.service.abst.AbstractTreeServiceTest'` 실행 및 JUnit XML 확보 |
| Stage 1 | REST `test --tests 'com.nowone.cm.restclient.AbstractRestClientContractTest'` |
| Stage 2 | REST Stage 1 명령 재실행; 데이터 `test --tests 'com.nowone.cm.data.search.RestSearchContractTest' --tests 'com.nowone.cm.data.search.SearchInputTest' --tests 'com.nowone.cm.data.search.SearchParamTest'` |
| Stage 3 | REST `test --tests 'com.nowone.cm.restclient.AbstractTreeRestRepositoryTest'`; 서비스 `test --tests 'com.nowone.cm.service.abst.TreeMoveCapabilityTest' --tests 'com.nowone.cm.service.abst.AbstractTreeServiceTest'` |
| Stage 4 | REST `test --tests 'com.nowone.cm.restclient.AbstractRestClientContractTest'` |
| 최종 | Stage 2·3의 필터를 사용한 REST·데이터·서비스 테스트(REST 두 클래스는 한 태스크에 묶음), REST `assemble`, REST·데이터·저장소·서비스 `spotlessCheck`, `git diff --check`, 허용 경로 및 단계 커밋 대조 |

모듈 접두사: REST `:now-cm:now-cm-restclient-service:`, 데이터 `:now-cm:now-cm-data:`, 저장소 `:now-cm:now-cm-repository:`, 서비스 `:now-cm:now-cm-service:`. 서로 다른 모듈의 필터가 섞이지 않도록 대상별 테스트 명령을 분리한다.

각 단계에서 종료 코드 0, 신규 실패·오류 0, 기준선 초과 실패 0을 JUnit XML로 확인한다. 이전 검증 이후 소스가 바뀌면 영향을 받는 테스트 증거를 다시 수집한다. 실행 결과와 경로는 단계 보고서에 기록한다. 소스 변경 검증 후 `GRAPHIFY_VIZ_NODE_LIMIT=0`에 해당하는 환경 변수로 `graphify update .`를 실행하되 그래프 산출물은 커밋하지 않는다. 외부 서비스·공유 DB·운영 프로필·GenTest·전체 루트 빌드/테스트는 실행하지 않는다.

## 4. 범위 경계 및 중단

- 허용 파일은 [수행계획서 §5](task_m2_204.md)의 목록 그대로다. 의존성이 필요하면 REST 모듈의 테스트 범위와 루트에 고정된 버전만 사용한다. 다른 모듈의 Gradle, 운영 Spring 설정, 템플릿, GitHub 이슈는 자동 실행 중 수정하지 않는다.
- 승인된 4개 Stage 및 결과 문서의 로컬 커밋만 허용하며, 예산은 계획서의 상한을 따른다. 강제 중단 사유가 발생하면 미완료 Stage를 커밋하지 않고 `hold=BLOCKED`로 기록한다.
- `Hyper-Waterfall`, `Skill Router`, `verification-planning`을 계획에 적용했다. 승인 이후 `tdd`, `java-coding-standards`를 Java 변경 단계에 적용한다. 검증 책임은 Orchestrator에 있다.

## 5. 현재 승인 요청

구현계획서 v1, 준비 작업인 #204 Worktree의 지정 커밋 fast-forward, 그리고 기존에 Batch 승인된 Stage 1~4의 소스 수정 및 단계별 로컬 커밋 승인을 요청한다. 최종 결과 승인, 원본 브랜치 통합·push·이슈 종료는 포함하지 않는다.
