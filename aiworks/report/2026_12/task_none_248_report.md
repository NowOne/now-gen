# [github:NowOne/now-msa#248](https://github.com/NowOne/now-msa/issues/248) · MEDIUM · 설정·공통 코드·공통 IP 변경 후 캐시 자동 무효화

2026-12-14 · Light · 마일스톤 미지정 · `feature/248-share-cache-eviction` · 기준 `local/devel` @ `76043b721`

작업지시자의 #248 진행 요청에 따라 [SRS FR-013~015](../../../docs/specs/now-share/SRS.md#fr-013--config-변경-후-캐시-evict)를 구현했다. 순차 변경 검증에서는 같은 JVM에서 세 대상 모두 등록·수정·삭제 커밋 직후 첫 조회가 강제 재조회와 일치했다. **1회차에서 발견한 동시 수정 결함 DEF-01을 수정하고 독립 검증 2회차를 통과했다.**

## 변경과 검토

- 조회 서비스와 [캐시 리스너](../../../now-share/now-share-service-default/src/main/java/com/nowone/share/service/event/ShareModelCacheListener.java)가 같은 키 생성 메서드를 사용한다. 서비스는 저장 후 발행 시점의 회사 식별자를 이벤트에 넣는다. 코드와 IP 수정 시 기존 행도 확인해 유형 이동 전후를 처리한다. 삭제는 DB에서 반환한 행으로 처리한다.
- 컴포넌트 스캔으로 등록하는 동기식 리스너가 커밋 후 해당 키만 제거한다. 캐시 제거가 실패해도 나머지 키를 처리한다. 기본 캐시가 제거 오류를 내부에서 처리하는 경우를 고려해 키가 남아 있으면 확인 경고를 남긴다. 동시 재적재도 가능하므로 이 경고는 실패 확정 신호가 아니다.
- 기존 설정 리스너는 캐시 전용 이벤트의 감사 저장을 생략한다. 설정값은 이벤트에 담지 않는다. 기존 일반 설정 이벤트는 이력 경로를 유지한다. GraphQL, 스키마, 캐시 키 문자열과 TTL은 변경하지 않았다.
- [캐시 개발 문서](../../../docs/reference/now-share/cache.md#설정과-공통-코드-조회)와 설정 변경 시퀀스를 정리했다. 별도 JVM과 서비스 외부의 직접 쓰기에는 자동 무효화가 전파되지 않는다.

## 검증

수정 전 H2에서는 빈 캐시를 적재한 후 등록해도 세 조회가 모두 비어 있었다. 수정·삭제 뒤에도 이전 값이 남았다. [ShareModelCacheIntegrationTest](../../../now-share/now-share-service-default/src/test/java/com/nowone/share/service/event/ShareModelCacheIntegrationTest.java)의 최초 4건에서 커밋 후 키가 남거나 3개 이벤트 발행을 기대한 곳에서 0건을 확인했다. 추가한 2건은 감사 이력 호출과 키 잔존 경고 누락을 재현했다. 수정 후 6건 모두 통과했다.

실제 SpringEventPublisher, H2, JPA 어댑터와 서비스, DefaultCmCache 및 DefaultShareModelInterService를 연결한 임시 실행에서도 아래 값을 확인했다. 각 단계에서 첫 조회와 키를 수동으로 제거한 뒤의 조회가 같았다.

| 시점 | 설정 | 공통 코드 | 공통 IP |
| --- | --- | --- | --- |
| 등록 커밋 | old-setting | old-code | 192.0.2.1 |
| 수정 커밋 | new-setting | new-code | 192.0.2.2 |
| 삭제 커밋 | 없음 | 없음 | 빈 목록 |

[ShareModelCacheReloadTest](../../../now-share/now-share-inter-default/src/test/java/com/nowone/share/inter/impl/ShareModelCacheReloadTest.java)로 빈 결과 제거 후 첫 조회만 저장소에 접근하고 다음 조회가 최신 값을 재사용하는지 검증했다. 최종 모듈별 JUnit XML 합계는 now-share 166건과 관리자 이벤트 48건으로 214건 모두 통과했다. 실패·오류·건너뜀은 없었다. 관련 Spotless와 문서 188개·링크 2,845개 검사, 공백 검사를 통과했다. 운영 코드 그래프를 갱신했다.

```powershell
.\gradlew.bat --offline --console=plain :now-share:now-share-service-default:test --tests '*ShareModelCacheIntegrationTest' --rerun
.\gradlew.bat --offline --console=plain :now-share:now-share-inter-default:test --rerun :now-share:now-share-persistence-jpa:test --rerun :now-share:now-share-service-default:test --rerun :now-share:now-share-graphql-service-default:test --rerun :now-share:now-share-graphql-service-default-controller:test --rerun :now-share:now-share-service-default:spotlessCheck :now-share:now-share-persistence-jpa:spotlessCheck :now-share:now-share-cmm:spotlessCheck :now-share:now-share-inter-default:spotlessCheck :now-mvc-server:now-admin-mvc-server:test --tests '*RegisteredEventListener*Test' --rerun -x :now-cm:now-cm-webui:minifyJS -x :now-mvc-server:now-admin-mvc-server:processResources --continue
.\gradlew.bat --offline --console=plain :now-share:now-share-inter-default:spotlessApply :now-share:now-share-inter-default:test --rerun :now-share:now-share-inter-default:spotlessCheck
$env:PYTHONPATH='D:/nowworks/now-msa/build/docs-tools'
python -B scripts/check-docs.py
git diff --cached --check
```

관리자 이벤트 테스트에서는 웹 번들 생성과 관리자 리소스 복사를 제외했다. 운영 DB, 다중 서버, 브라우저 E2E는 검증하지 않았다.

## 독립 검증 1회차 · FINAL · FAIL

### 대상과 독립성

- 작업지시자의 독립 검증 요청으로 [#248](https://github.com/NowOne/now-msa/issues/248) 원문과 기준 커밋의 규칙을 적용했다. 별도 승인 계획이 없는 Light MEDIUM 대화형 검증이다.
- 구현에 참여하지 않은 검증자 `/root/verify_248_final`이 2026-12-14 23:21:09~23:27:09 KST에 검증했다. Windows PowerShell 7.7.0, Temurin 25.0.1, Gradle 9.1.0, H2 2.4.240 환경이다.
- 작업 트리 `C:/Users/nowon/.codex/worktrees/task248/now-msa`의 `feature/248-share-cache-eviction` 브랜치를 사용했다.
- 기준 커밋 `76043b721ddfddd9bd8b50cf7a4adbe55f8492e5`, 검증 커밋 `8b942a449b3bfcea6af122eb5b3ed63b032488dd`, 대상 트리 `d31c71a5859a7b0c8af8c8d4259a993e10ea6dcd`.
- 검증 전후 HEAD와 트리가 같고 인덱스·작업 파일·미추적 파일에 차이가 없었다. 변경 14개 파일의 패치 ID는 `5a089b2a0daf518794aca26382f56b904e36066f`로 동일했다.

### 수락 조건별 결과

| 항목 | 검증 결과 | 판정 |
| --- | --- | --- |
| FR-013 설정 | 등록·수정·삭제 커밋 후 회사별 설정 키 제거, 기존 이력 범위 유지 | PASS |
| FR-014 공통 코드 | 순차 유형 이동은 정상이나 동시 부분 수정 후 새 유형에 이전 코드명이 남음 | FAIL |
| FR-015 공통 IP | 순차 진입·이탈과 일반 IP 제외는 정상이나 동시 부분 수정 후 공통 목록에 이전 IP가 남음 | FAIL |
| 커밋과 롤백 | 커밋 전 캐시 보존, 등록·수정·삭제 롤백, 무관한 키 유지 확인 | PASS |
| 제거 장애 | 경고 기록과 커밋 유지, 이후 캐시 미스에서 최신 값 재적재 확인 | PASS |
| 기존 회귀와 명세 | 기존 단언 완화 없음. 신규 테스트 7건과 SRS·캐시 개발 문서·아키텍처 변경 확인 | PASS |

### 독립 실행 결과

위 자체 검증 명령 중 6개 테스트 태스크와 4개 Spotless 검사를 포함한 Gradle 명령을 다시 실행했다. 컴파일과 포맷 검사를 포함해 종료 코드 0이었다. JUnit XML에서 조회 연동 42건, JPA 48건, 서비스 60건, GraphQL 14건, 컨트롤러 2건, 관리자 이벤트 48건을 확인했다. 총 214건 통과, 실패·오류·건너뜀 0건이다. 기존 비교용 실패는 없었다. 문서 188개·링크 2,845개와 `git diff --check`도 종료 코드 0이었다.

### DEF-01 · 병합 차단 · 유형 이동과 값 수정이 겹치면 커밋 후 첫 조회가 이전 값을 반환함

검증자가 임시 H2에서 실제 SpringEventPublisher, JPA, 쓰기 서비스 및 조회 서비스를 연결해 두 스레드로 재현했다.

1. 같은 회사에 코드 `c`의 유형과 이름을 `kind`, `one`으로 설정하고 IP 필터를 `USER`, `192.0.2.3`으로 준비한다.
2. 첫 트랜잭션이 코드명만 `final`, IP 값만 `192.0.2.44`로 바꾼 뒤 플러시와 커밋을 보류한다.
3. 다른 스레드가 같은 행의 유형을 각각 `moved`, `COMMON`으로 바꿔 커밋한다. 새 코드 맵과 공통 IP 목록을 조회해 캐시를 채운다.
4. 첫 트랜잭션을 커밋하고 캐시를 통해 처음 읽은 값과 DB 및 강제 재조회 결과를 대조한다.

| 조회 | DB 및 강제 재조회 기대값 | 커밋 후 첫 조회 실제값 |
| --- | --- | --- |
| `getCodeMap("moved")` | `{c=final}` | `{c=one}` |
| `listCommonIpFilter()` | `[192.0.2.44]` | `[192.0.2.3]` |

[코드 수정](../../archive/sources.md#defaultsharecodeservice-l98)과 [IP 수정](../../../now-share/now-share-service-default/src/main/java/com/nowone/share/service/impl/DefaultShareIpFilterService.java#L63)이 플러시 전에 만든 이벤트에는 이전 유형만 담겼다. 두 엔티티의 `@DynamicUpdate`가 서로 다른 컬럼의 변경을 함께 반영한 뒤 [리스너](../../../now-share/now-share-service-default/src/main/java/com/nowone/share/service/event/ShareModelCacheListener.java#L32)는 실제 DB의 새 유형을 알 수 없어 두 키를 놓쳤다. 캐시 제거 예외는 발생하지 않았다.

임시 `Check248.java`의 118행에서 `committed-first-read` 단언이 실패했다. 검사 종료 코드는 1이었다. 재현 소스 SHA-256은 `ED0F9E054DE4568C6FB8992CC019E6D350EE8964123603880D524729FF673B1B`이다. 아래 명령은 검증 당시의 로컬 임시 파일을 사용한다.

```powershell
java "@C:/Users/nowon/.gradle/.tmp/gradle-worker-classpath13825325728137338317txt" "C:/Users/nowon/AppData/Local/Temp/independent-check248-9bb351ec-5850-4768-8ebc-b47b38992f6f/Check248.java"
```

### 판정 및 후속 조치

**FAIL**로 최종 승인과 통합을 보류한다. 같은 행에 대한 동시 변경에서도 실제 변경된 유형이 무효화되도록 수정하고 회귀 테스트를 추가한 뒤 이 사례와 전체 필수 검사를 다시 실행해야 한다. 쓰기를 직렬화하는 경우 대기 순서를 반영해 최종 커밋 직후의 조회와 DB를 대조한다. 운영 DB, 다중 JVM, 브라우저 E2E는 검증하지 않았다. Graphify 질의가 완료되지 않아 그래프 파일과 소스를 직접 대조했다.

## DEF-01 수정 및 자체 검증

작업지시자가 비관적 쓰기 잠금, 동시성 회귀 테스트와 독립 재검증을 요청했다. 수정 전 커밋 `b3ab26873`에 회귀 사례 6건을 추가해 위 단일 통합 테스트 명령을 실행했다. 12건 중 4건이 실패했다. 코드와 IP 모두 같은 행의 두 번째 수정이 대기하지 않았으며 먼저 읽은 행을 수정하거나 삭제하면 이동한 유형의 키가 남았다.

- [코드](../../../now-share/now-share-persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/ShareCodeJPAdapterRepository.java)와 [IP 필터](../../../now-share/now-share-persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/ShareIpFilterJPAdapterRepository.java)의 수정·삭제는 OID로 대상 행을 잠근다. 잠금 후 다시 읽은 유형을 이벤트에 반영해 외부 트랜잭션의 이전 조회 결과를 사용하지 않도록 했다. 잠금은 커밋·롤백까지 유지된다. 설정의 회사 단위 키와 DB 스키마는 그대로다.
- 같은 행에서의 대기와 다른 행의 독립 커밋, 외부 트랜잭션의 선조회 뒤 유형 이동과 부분 수정·삭제, 같은 트랜잭션에서의 연속 수정, 롤백 후 잠금 해제를 확인했다. 누락된 행의 수정 실패와 삭제 결과, 이벤트 미발행도 검사했다.
- 수정 후 위 6개 테스트 태스크 명령에 `:now-share:now-share-persistence:spotlessCheck`를 추가했다. H2 통합 테스트 13건을 포함해 221건 통과, 실패·오류·건너뜀 0건이다. 5개 모듈 Spotless, 문서 188개와 링크 2,846개, `git diff --check`도 통과했다.

## 독립 검증 2회차 · FINAL · PASS

### 대상과 독립성

- 구현에 참여하지 않은 검증자 `/root/verify_248_final`이 2026-12-14 23:40:34~23:42:55 KST에 #248 전체 변경과 DEF-01 수정 결과를 독립 재검증했다. Light MEDIUM 대화형 검증이며 1회차와 같은 환경을 사용했다.
- 기준 `76043b721ddfddd9bd8b50cf7a4adbe55f8492e5`, 검증 커밋 `0b65faa944da479e01814d53facc1fdb1e43880f`, 트리 `2f0ddedd428571d8af826154b7ae56bbda3d98db`.
- 검증 전후 HEAD, 트리, 분기점, 패치 ID `7562768f71463d64b2fcbaa20c81e6d832ed23b5`가 같았다. 20개 파일에서 1,070줄 추가·103줄 삭제를 검토했다. 인덱스와 작업 트리는 깨끗했고 공백 검사도 통과했다.

### 수락 조건 및 회귀 검사

실제 SpringEventPublisher와 컴포넌트 스캔, JPA, H2 및 조회 서비스를 연결했다. FR-013 설정 맵과 감사 이력 범위, FR-014 변경 전후 코드 유형, FR-015 공통 IP 진입·이탈이 모두 요구사항과 일치했다. 커밋 전 및 롤백 시 캐시 유지, 무관한 키 보존, 제거 장애 시 경고·다른 키 처리·커밋 유지와 재적재도 통과했다.

자체 검증과 같은 6개 테스트 태스크를 `--rerun`으로 실행하고 5개 모듈 Spotless와 컴파일을 확인했다. JUnit XML 기준 조회 연동 42건, JPA 48건, 서비스 67건, GraphQL 14건, 컨트롤러 2건, 관리자 이벤트 48건으로 총 221건이다. 실패·오류·건너뜀은 0건이다. 1회차보다 7건 증가했고 기존 단언을 완화하지 않았다. 문서 188개와 링크 2,846개 검사도 오류 없이 종료했다.

### DEF-01 재현 결과

1회차와 같은 데이터를 사용했다. 첫 트랜잭션이 커밋한 뒤 경쟁 요청의 완료를 기다리도록 검사 순서를 조정했다. H2 `INFORMATION_SCHEMA.SESSIONS`의 `BLOCKER_ID`로 코드·IP를 한 작업에서 옮기면 한 세션, 각각 독립 스레드에서 옮기면 두 세션이 대기하는 것을 확인했다.

| 순서 | 커밋 후 첫 조회와 DB 및 강제 재조회 대조 |
| --- | --- |
| 값 부분 수정 → 유형 이동 대기 → 값 커밋 → 유형 이동 완료 | `moved`에서 `{c=final}`, 공통 IP에서 `[192.0.2.44]`, `kind`는 빈 맵으로 일치 |
| 선조회 → 다른 요청의 유형 이동과 캐시 재적재 → 부분 수정 | 커밋 전 `{c=one}`과 `[192.0.2.3]` 유지, 커밋 후 `{c=final}`과 `[192.0.2.44]`로 일치 |
| 선조회 → 다른 요청의 유형 이동과 캐시 재적재 → 삭제 | 커밋 전 기존 값 유지, 커밋 후 DB 행이 없고 두 코드 맵과 공통 IP 목록 모두 비어 있음 |

검증 시점의 임시 실행 파일을 사용한 두 명령 모두 종료 코드 0이었다. 소스 SHA-256은 순서대로 `CE33729CAD477511DCFCFC5BB4C53DEC37B2570661BD5FFBC19F48856453AFDE`, `152CD136EF9460C76AA91B29C54C7A900BBE28D373790EC5A116F0734AAE67C7`이다.

```powershell
java "@C:/Users/nowon/.gradle/.tmp/gradle-worker-classpath17779073431969249626txt" "C:/Users/nowon/AppData/Local/Temp/independent-check248-r2-ba0099cc-ed8c-45ca-aef6-e53f16567d5e/Check248.java"
java "@C:/Users/nowon/.gradle/.tmp/gradle-worker-classpath17779073431969249626txt" "C:/Users/nowon/AppData/Local/Temp/independent-check248-r2-0e857979-119a-4a39-976c-4ed9b7869781/Check248.java"
```

**PASS**로 DEF-01 해소를 확인했다. 새 차단 결함이나 회귀는 발견되지 않았다. 관리자 웹 번들 생성과 리소스 복사는 제외했다. 운영 DB별 잠금 동작과 장시간 경합, 다중 JVM 전파, 브라우저 E2E는 검증하지 않았다.

## 2026-12-15 후속 수정 · 쓰기 트랜잭션의 캐시 적재 방지

작업지시자가 롤백한 값이 캐시에 남지 않도록 수정을 요청했다. `fix/share-cache-rollback`의 기준은 `local/devel` 커밋 `4cd5a8f7326b5b523dce7543192d2b4a73e91f7b`이다. #248의 커밋·롤백 조건에 대한 후속 작업으로 공통 코드 정렬 순번은 변경하지 않았다.

기존 롤백 검사는 캐시가 채워진 상태에서 시작했다. 빈 캐시에서 쓰기 트랜잭션이 자신의 변경을 조회하면 커밋 전에도 같은 회사의 다른 요청이 그 결과를 읽을 수 있었다. 롤백하면 커밋 이벤트도 없으므로 조회한 값이나 삭제 후의 빈 목록이 그대로 남았다.

[모델 조회 서비스](../../../now-share/now-share-inter-default/src/main/java/com/nowone/share/inter/impl/DefaultShareModelInterService.java)에서 쓰기 트랜잭션이 캐시에 없는 설정·코드·공통 IP를 조회할 때 결과를 해당 호출에만 반환한다. 캐시에 이미 있는 값은 계속 사용한다. 이때 같은 트랜잭션의 수정 전 값을 읽을 수 있다. 트랜잭션 밖과 읽기 전용 트랜잭션에서는 기존 캐시 적재 경로를 유지한다. 회사별 키, TTL, 커밋 후 제거, DB 스키마는 그대로다.

[Spring/H2 통합 테스트](../../../now-share/now-share-service-default/src/test/java/com/nowone/share/service/event/ShareModelCacheIntegrationTest.java)에 실제 모델 조회 서비스를 연결했다. 기존 단일 테스트 클래스 명령으로 19건 중 수정 전 5건이 실패했고 수정 후 19건이 통과했다. 새 사례 6건은 등록·수정·삭제 후 롤백 3건, 동시 요청의 커밋·롤백 2건, 읽기 전용 적재와 기존 캐시 유지 1건이다.

2회차와 같은 6개 테스트 태스크와 5개 Spotless 검사를 실행했다. 조회 연동 42건, JPA 48건, 서비스 73건, GraphQL 14건, 컨트롤러 2건, 관리자 이벤트 48건으로 총 227건을 통과했다. 실패·오류·건너뜀은 0건이다. 문서 189개와 링크 2,874개 검사 및 `git diff --check`를 통과했다. 운영 DB와 다중 JVM, 웹 번들과 브라우저 E2E는 검증하지 않았다.

### 후속 독립 검증 · FINAL · PASS

작업지시자는 “이번 두 의존성만 예외 승인하고 기존 #248 보고서에 독립 검증 결과 기록”으로 범위를 한정했다. [Light 적용 범위](../../agents/hyper-waterfall/workflow.md#light-scope)의 빌드 의존성 변경 예외는 모델 조회 모듈의 `implementation spring-tx`와 서비스 구현 모듈의 `testImplementation now-share-inter-default`에만 적용했다. Gradle `dependencyInsight`에서 기존 서비스가 사용하는 Spring TX 7.0.10과 같은 버전이 선택되고 조회 모듈은 서비스 테스트에 연결되는 것을 확인했다.

구현에 참여하지 않은 검증자 `/root/verify_248_final`이 2026-12-15 00:10:59~00:14:06 KST에 Windows PowerShell, Temurin 25, Gradle 9.1, H2 2.4.240으로 재검증했다. 기준은 위 후속 수정의 분기점이며 대상은 커밋 `4a05f09d2867fd8fabfbbd438fd1d5a6690b1587`, 트리 `17b6ac3dfc82c454607455e76b4b2c670d07520e`다. 전후 HEAD·트리·분기점과 패치 ID `f4377d9eba1dfef4251d67b84e762ec7cbd02e5c`가 일치했다. 변경 7개 파일에서 기존 단언을 완화하지 않았고 작업 트리와 인덱스가 깨끗했다.

| 독립 H2 검사 | 쓰기 트랜잭션 내부 | 커밋 전 별도 요청 | 롤백 후 첫 조회·DB·강제 재조회 |
| --- | --- | --- | --- |
| 등록 | on / one / 192.0.2.3 | 모두 비어 있음 | 모두 비어 있음 |
| 수정 | off / two / 192.0.2.4 | on / one / 192.0.2.3 | on / one / 192.0.2.3 |
| 삭제 | 모두 비어 있음 | on / one / 192.0.2.3 | on / one / 192.0.2.3 |

쓰기 요청의 조회로 생성된 캐시 키는 0개였다. 별도 요청이 적재한 키 3개는 롤백 시 유지되고 정상 커밋 시 제거됐다. 정상 커밋 직후 첫 조회, 읽기 전용 적재 및 기존 캐시 적중도 확인했다.

2회차와 같은 Gradle 명령을 재실행해 캐시 통합 19건을 포함한 227건 전부 통과, 실패·오류·건너뜀 0건을 XML에서 확인했다. 컴파일과 5개 모듈 포맷 검사에서 기존 결과를 재사용했다. 문서 189개·링크 2,874개 및 공백 검사에서 오류가 없었다. 임시 H2 검사도 종료 코드 0이었다. 아래 명령의 검증 당시 임시 소스 SHA-256은 `3B227EE7807B458DF8093485E7AEE386A36299DDC2059EF51CA8C6CB1AE8F524`이다.

```powershell
java "@C:/Users/nowon/.gradle/.tmp/gradle-worker-classpath14777074885369791634txt" "C:/Users/nowon/AppData/Local/Temp/independent-check248-rollback-a8a4bb97-601a-490e-8364-e4f39cc11f77/Check248.java"
```

**PASS**로 판정했다. 새 차단 결함이나 회귀는 없었다. 관리자 웹 번들 생성과 리소스 복사는 제외했고 운영 DB, 다중 JVM 및 브라우저 E2E는 검증하지 않았다.
