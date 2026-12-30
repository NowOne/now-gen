# Stage 05 · 공통 테스트·빌드·운영

2026-12-12 (KST) · shared · PARTIAL · `local/devel@e26e1cea5cb3deafe58508c3d45ec4f566e34ecb`

[구조 조사](../01-project-discovery.md) · [아키텍처 평가](../02-architecture-foundation.md) · [now-cm의 같은 단계](../projects/now-cm/05-test-operation.md) · [회차 진행표](../README.md)

공통 계약을 호출하는 inter 구현과 이를 조립하는 관리 서버에서 테스트 10개 클래스, 43건을 재실행했다. 실패·오류·건너뜀은 각각 0건이었다. 서버가 도메인별 이벤트 리스너를 실제로 조립하고 트랜잭션 결과에 따라 호출하는 경로까지 로컬 증거를 확보했다.

## 실행 기록

Windows · JDK 25 · Gradle Wrapper 9.1.0 · 기존 의존성 캐시 · 오프라인 · H2 테스트 환경. 아래 명령은 테스트 태스크를 다시 실행하고 의존 태스크의 캐시를 활용한다. WebUI 압축을 제외했다. 루트 빌드에서 225개 태스크 중 14개가 실행됐고 211개가 최신 상태였다. 소요 시간은 47초다. Gradle 10 비호환 예정 기능 경고가 출력됐다.

```powershell
.\gradlew.bat --offline --continue --console=plain :now-inter:common-impl:test --tests '*DefaultEventHistoryServiceTest' --tests '*DefaultPasswordInterServiceValidationTest' --rerun :now-inter:web-common-impl:test --tests '*PersistHttpParamServiceTest' --rerun :now-mvc-server:now-admin-mvc-server:test --tests '*RegisteredEventListener*Test' --tests '*SecurityConfigAuthorizationTest' --tests '*CmsGraphqlSchemaTest' --rerun -x :now-cm:now-cm-webui:minifyJS
```

각 프로젝트의 `build/test-results/test/TEST-*.xml`에서 클래스·건수·실패·오류·건너뜀을 대조했다. 아래는 해당 실행에서 기록된 테스트만 집계한 결과다.

| Gradle 프로젝트 | 테스트 클래스 | 통과 | 판정 범위 |
|---|---|---:|---|
| now-inter:common-impl | DefaultEventHistoryServiceTest / DefaultPasswordInterServiceValidationTest | 9 + 2 | 요청 식별자와 변경 이력 조립, 비밀번호 검증 위임 |
| now-inter:web-common-impl | PersistHttpParamServiceTest | 5 | 공유 캐시에 전달하는 인자와 TTL 등 위임 계약 |
| now-mvc-server:now-admin-mvc-server | RegisteredEventListenerTransactionTest / HistoryTest | 5 + 3 | 커밋·롤백 시점의 콜백 및 H2에서 이력 기록 확인 |
| 같은 관리 서버 | RegisteredEventListenerAsyncTest / IsolationTest / IsolationS0Test | 2 + 1 + 2 | 비동기 컨텍스트 및 격리된 테스트 스키마, 등록 리스너 조립. 운영 DB에서의 회사 격리와는 검증 범위가 다르다. |
| 같은 관리 서버 | SecurityConfigAuthorizationTest / CmsGraphqlSchemaTest | 11 + 3 | 테스트 프로필의 역할·URL 구성 및 CMS 스키마 표본. 실제 로그인 요청의 결과는 별도 검증이 필요하다. |

동일 커밋의 now-cm 평가에서는 Java 27개 모듈 214건과 Node 102건이 통과했다. HTTP 클라이언트는 테스트 컴파일 단계에서 SLF4J API 누락으로 실패했다(F-05-014, OPEN, P1). 이 결과는 위 43건과 다른 실행에서 얻었다. 별도의 H2 단일 연결 A→B→A 검사에서는 기본 스키마 복귀와 활성 연결 0개를 확인했다. [now-cm 실행 기록](../projects/now-cm/05-test-operation.md) · [공통 스키마 검사](04-security-integrity.md)

## 영역별 평가

| 영역 | 점수(0–4) | 근거 및 한계 |
|---|---|---|
| D 테스트 충분성 | 3 | 대표 어댑터 계약과 서버 트랜잭션·이력의 정상·롤백 경로는 재실행 가능하다. 사용자 소속 회사 인가, 운영 DB 장애 후 복구, 원격 쓰기 재시도는 미검증이다. F-05-002 PARTIAL |
| E 성능·확장성 | HOLD | 풀 크기 1 실험은 연결 재사용의 정확성을 확인한다. 동시 요청 지연, 풀 대기, 대용량 이력·캐시 만료 시 처리량은 측정하지 않았다. |
| I 빌드·배포·운영 | 2 | 캐시된 로컬 Wrapper에서 선택한 태스크를 재현했다. 빈 캐시 설치, 서비스 기동, 운영 프로필, CI 실행 및 배포 롤백 기록이 필요하다. F-01-003 PARTIAL |
| M AI 개발 환경 | 3 | 모듈 경로, Wrapper, 테스트 필터와 XML로 동일 범위를 재검증할 수 있다. 배포·생성 태스크는 이 명령에 포함되지 않는다. |

**운영 판단을 보류한 이유.** 서버 초기화 때 기본 스키마 조회용 연결을 명시적으로 닫지 않는 경로가 있다(F-04-018). 커밋 후 이벤트 테스트로는 프로세스 중단 후 재처리 여부를 알 수 없다. 운영 준비도를 다시 판단하려면 대상 드라이버로 기동 전후의 풀 사용량, 배포 환경의 로그인·회사 전환 결과, 백업 복구 또는 롤백 실행 기록이 필요하다. CI 작업과 브랜치 보호 설정의 연동도 확인 대상이다.

**재평가 우선순위.** P1은 F-05-002의 사용자·회사 경계와 F-05-014의 테스트 컴파일 복구다. 후자는 아래 작업 트리의 실행까지 확인했으며, 수정이 반영된 커밋에서 다시 판정한다. P2는 실제 배포 프로필과 CI 결과 연결이다. 이번 단계에서 새 발견 번호는 발급하지 않았다.

## 기준 커밋 이후 작업 트리 확인

공통 테스트 XML이 기록된 뒤 HTTP 클라이언트 build.gradle에 SLF4J API를 compileOnly에서 implementation으로 변경한 미커밋 수정이 생겼다. 바뀐 작업 트리에서 다음 명령으로 해당 모듈을 별도 재검증했다.

```powershell
.\gradlew.bat --offline --console=plain :now-cm:now-cm-web-http-client:test --rerun
```

compileTestJava와 test가 성공했다. XML상 ClientRequestTest 2건, DevInsecureHttpClientFactoryTest 4건, HttpUrlConnServiceTest 9건으로 15건 모두 통과했다. F-05-014는 기준 커밋에서 OPEN, 이 작업 트리에서 재현 해소다. 이 15건은 위의 공통 테스트 43건에 합산하지 않았다.
