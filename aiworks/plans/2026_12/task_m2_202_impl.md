# #202 구현계획서 v1 — 저장소 계약 정합성 및 검증 보완

> `m2` · `local/task202` · `HIGH` · **구현계획·소스 수정·Stage 커밋 승인 대기**

## 1. 승인 계약

- [GitHub #202](https://github.com/NowOne/now-msa/issues/202) · [수행계획서 v1](task_m2_202.md) Stage 1~4 Batch 사전 승인 확인. 기준 `local/devel` / `2f7a327d3`, 수행계획 승인본 Git blob `034f69c272cdc6633c1a6d8b8aaa5c2a054ed031`.
- 수행계획 §5의 정확한 파일 목록을 상한으로 적용한다. 이 구현계획은 파일·기능·테스트 실행 범위를 확대하지 않는다. 운영 코드의 동작 변경은 REST 추상 어댑터의 락 미지원 처리뿐이다.
- 수정 전 소스·테스트·커밋 승인을 별도로 받는다. 구현 중 작업 시간 120분, 변경 파일 30개, 로컬 커밋 6개 상한을 적용한다. 자동 진행은 Stage 검증 성공과 범위 일치 후에만 허용한다.

## 2. 구현 및 수락 검증

### Stage 1 — JPA 조회 상한의 실제 기준을 문서와 테스트에 고정

- `CmRepository.list`/`listWithPage` Javadoc에서 `SearchParam#getLimit()`를 정확히 참조한다. JPA와 로컬 어댑터의 의미가 같다고 약속하지 않는다. JPA `list`의 `needPage && !isAll`, `listWithPage`의 `needPage` 우선, offset/limit 쌍이 유효하지 않을 때의 page/size 적용을 명시한다.
- `JpaPageContractTest`의 공개 메서드 검증에 단독 `limit` 사례를 추가한다. 기존 명시 offset/limit, `needPage=false`, `isAll` 사례를 유지하며 저장소 API 인자와 결과 건수를 비교한다. 변경하지 않는 `JpaPageOffsetContractTest`에서 JPA와 로컬의 차이도 확인한다.
- `DefaultCmsWebhookEventService`의 `.limit` 단독 호출 및 정렬 후 개수 제한이 있는 위치, 그리고 `GqlBatchLoadHelper`의 페이징 활성화 예를 읽기 전용으로 확인하고 보고한다. CMS의 알려진 호출부는 후속 작업 후보로 남긴다. 전역 페이징 강제 및 호출부 변경 없음.

### Stage 2 — 락을 지원하지 않는 REST 변경 경로 중단

- `AbstractTreeRestRepository.lockByOid`는 네트워크를 호출하거나 `null`을 돌려주는 대신 `UnsupportedOperationException`으로 즉시 실패한다. `CmTreeRepository`는 미지원 구분 및 호출자 책임을 설명한다. 서비스·JPA 구현, 원격 API, 루트 락 정책은 변경하지 않는다.
- 신규 `AbstractTreeRestRepositoryTest`: REST 추상 어댑터의 실제 메서드를 구체화한 테스트 객체로 예외·HTTP 미호출을 확인한다. 같은 REST 모듈 테스트 파일에 `AbstractTreeService`의 로컬 하위 클래스를 두고 보호 메서드 `processChangeParentOrder`를 호출하는 테스트 진입점을 노출한다. REST 모듈의 기존 `api project(":now-cm:now-cm-service")` 의존성을 사용하므로 서비스 모듈 파일 추가가 필요 없다. 비루트 부모의 락 미지원이 그대로 전파되며 후속 읽기·정렬 조정·저장·경로 변경을 호출하지 않음을 검증한다. Spring/HTTP 서버는 시작하지 않는다.
- 신규 `ShareGroupLockContractTest`: 매번 고유한 인메모리 H2에서 실제 `ShareGroupEntity`, `ShareGroupJPAdapterRepository.lockByOid`, `ShareGroupJPARepository.findByOidForUpdate`를 사용한다. 초기 부모와 자식들을 커밋한 뒤, 각각 별도 영속성 컨텍스트에서 명시적으로 트랜잭션을 연다. A의 획득을 확인한 상태에서 B의 동일 부모 락 시도가 락 관련 타임아웃으로 실패하고, A 커밋 후 새 트랜잭션이 획득·갱신에 성공하는지 확인한다. 무관한 예외나 단순 지연은 성공으로 인정하지 않는다. 최종 조회에서 형제 순서·부모와 트리 경로 불변식을 확인한다. 모든 트랜잭션과 실행 자원은 실패 시에도 정리한다. 운영 방언 또는 배포 시 트랜잭션 구성을 입증하지 않는다.

### Stage 3 — 캐시 만료 삭제의 순서 미보장과 보존 조건 고정

- `CmSolidCacheRepository.removeExpiresAt`의 “오래된 것 우선” 약속을 제거하고 순서 미보장·최대 건수·실제 삭제 건수·0 이하 무동작을 명시한다. `removeOldest` FIFO는 별개로 유지한다. JPQL·인덱스·DBML은 손대지 않는다.
- `ShareCacheTtlContractTest`에 기존 격리 H2 지원을 이용한 경계 테스트를 추가한다. DB 캐시와 Solid 캐시 각각 만료 후보 3개, 미래 만료 1개, 영구 1개 등 확실히 구분되는 시각을 넣고 상한 2에서 2건 삭제·만료 1건 잔존을 검증한다. 0·음수는 무동작, 미만료·영구 값은 보존, 만료 후보가 없을 땐 0을 검증한다. 테스트 전용 저장·정리 트랜잭션과 컨텍스트 초기화를 명시하며 어떤 ID가 먼저 삭제되는지 가정하지 않는다. 기존 키·TTL 회귀를 함께 확인한다.

### Stage 4 — 호환 동작과 인터페이스 문서 정합성 확인

- `CmRepository`는 `callByType`의 기존 빈 DTO 반환, 미지원과 정상 빈 결과의 구분 불가, `addAll(null)`의 이식 불가 및 JPA의 기존 무동작을 설명한다. null 리스트와 null 원소의 의미를 혼용하지 않는다. `CmTreeRepository.plusSiblingSortOrder`의 잔존 `compOid` 주석을 제거하고 `CmSolidCacheRepository.removeByKey`의 역할을 설명한다. 공개 시그니처와 구현 동작을 유지한다.
- 신규 `CmRepositoryContractTest`에서 기본 `callByType` 호출이 빈 결과를 돌려주는 호환 동작을 고정한다. DB·HTTP 의존성 없이 테스트한다. 기존 `AbstractJPAAdapterAddAllTest`로 null·빈 배치의 무동작을 검증한다.
- Orchestrator가 Stage 1~4의 검증 증거를 변경 경로와 대조한다. 선행 Stage 이후 해당 경로나 의존 계약이 다시 바뀐 검증은 재실행한다. 마지막에 전체 변경 파일을 수행계획 §5와 대조하고 최종 결과보고서에 각 수락 조건을 연결한다.

## 3. 안전한 실행 명령과 평가 기준

아래는 저장소 루트의 PowerShell 명령이다. 승인 후 `$g = @('--offline','--no-daemon','--console=plain')`을 지정한다. 각 명령의 첫 실행 전에 동일 명령에 `--dry-run`을 추가하여 GenTest·게시·자동 포맷 적용·예상 외 테스트 태스크가 없는지 검사한다. 신설 클래스의 필터는 해당 Stage에서 추가한 뒤에만 실행한다. 루트 `build`/`test`는 사용하지 않는다.

| 시점 | 명령 |
| --- | --- |
| Stage 1 전 컴파일 기준선 | `.\gradlew.bat @g :now-cm:now-cm-repository:compileJava :now-cm:now-cm-restclient-service:compileJava :now-cm:now-cm-data-jpa:compileTestJava :now-share:now-share-persistence-jpa:compileTestJava` |
| Stage 1 전 JPA 회귀 기준선 · Stage 1 · Stage 4 | `.\gradlew.bat @g :now-cm:now-cm-data-jpa:test --tests com.nowone.cm.data.jpa.persistence.abst.JpaPageContractTest --tests com.nowone.cm.data.jpa.persistence.abst.JpaPageOffsetContractTest --tests com.nowone.cm.data.jpa.persistence.abst.AbstractJPAAdapterAddAllTest --rerun` |
| Stage 1 전 캐시 회귀 기준선 · Stage 3 | `.\gradlew.bat @g :now-share:now-share-persistence-jpa:test --tests com.nowone.share.persistence.jpa.ShareCacheTtlContractTest --tests com.nowone.share.persistence.jpa.ShareCacheKeyContractTest --rerun` |
| Stage 2 REST | `.\gradlew.bat @g :now-cm:now-cm-restclient-service:test --tests com.nowone.cm.restclient.AbstractTreeRestRepositoryTest --rerun` |
| Stage 2 JPA 트리 | `.\gradlew.bat @g :now-share:now-share-persistence-jpa:test --tests com.nowone.share.persistence.jpa.ShareGroupLockContractTest --rerun` |
| Stage 4 공통 기본 메서드 | `.\gradlew.bat @g :now-cm:now-cm-repository:test --tests com.nowone.cm.persistence.CmRepositoryContractTest --rerun` |
| 각 변경 Stage 포맷 / 최종 | `.\gradlew.bat @g :now-cm:now-cm-repository:spotlessCheck :now-cm:now-cm-data-jpa:spotlessCheck :now-cm:now-cm-restclient-service:spotlessCheck :now-share:now-share-persistence-jpa:spotlessCheck` |

- **통과 기준:** 종료 0, 필터에 해당하는 JUnit XML 확인, 성공 기대 검증 1건 이상, 신규 실패·오류·건너뜀 0, 기준선 초과 실패 0. 기존 모듈 전체 포맷 검사 실패도 임의로 고치지 않고 출력을 확인한 뒤 중단한다. 대상 모듈의 현재 `NO-SOURCE`는 기준선 참고이며 신설 이후엔 실패로 본다.
- **검증 소유:** 단계 작업자는 좁은 테스트와 근거를 제공하고, Orchestrator가 최종 종료 코드·로그·JUnit 결과·변경 범위를 확인한다. 공유 모듈 테스트 XML은 다음 실행 때 덮어쓰므로 스위트별 건수와 근거를 먼저 보존한다.
- **Graphify:** 소스 변경 후 Worktree에서 `$env:GRAPHIFY_VIZ_NODE_LIMIT = '0'; graphify update .`로 갱신을 시도한다. 로컬 그래프나 도구 부재로 실패하면 실패 사실과 일반 탐색 대체를 기록한다. HTML과 추적 파일 변경은 허용하지 않는다.
- **기준선 상태:** 이 구현계획 작성 중에는 명령을 실행하지 않았다. 이전 평가의 빌드·18건 테스트는 참고이며 현재 브랜치 기준선이 아니다.

## 4. 단계 전이·복구·승인

1. 명시적 구현계획·소스 수정·Stage 로컬 커밋 승인과 기존 Batch 승인 범위를 대조한 뒤 기준선을 확보한다. 기준선이 실패하거나 범위 밖 조정이 필요하면 구현하지 않고 `hold=BLOCKED`로 기록한다.
2. Stage 1~4를 순차 실행한다. `aiworks/working/2026_12/task_m2_202_stage{N}.md`에 검증 증거를 기록하고 Stage별 허용 변경과 함께 로컬 커밋한다. 처음 승인된 계획·할 일 변경을 Stage 1 커밋에 포함하고 최종 보고와 할 일 갱신은 별도 커밋으로 남긴다(예정 최대 5개).
3. 승인 범위, 태스크 검증, 강제 중단 조건을 다시 확인한 경우에만 Stage 자동 승인 이력을 남긴다. 사용자 변경 충돌 또는 기타 강제 중단 시 대안 조안을 적용하거나 미완료 Stage를 커밋하지 않는다. 이미 성공한 Stage 커밋은 보존하며 되돌리기는 별도 승인으로 처리한다.
4. 최종 결과 승인, 통합(merge·push), Issue 종료는 각각 별도다. 운영 DB·외부 서비스·GenTest·공개 시그니처 변경·의존성 변경은 수행하지 않는다.
