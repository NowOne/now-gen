# TypeDB 관계 중심 지식 기반 — Stage 1 구현·검증 보고

작성일: 2026-11-17 (Stage 1 실행은 2026-11-16 KST)
상태: 구현·검증 완료. 작업지시자가 **결과·관련 커밋·Stage 1 완료와 Stage 2 착수**를 승인했다(2026-11-17). 승인 범위에 따라 타스크 브랜치 커밋을 수행한다.

## 1. 작업과 승인

- Issue: [GitHub NowOne/now-msa #117](https://github.com/NowOne/now-msa/issues/117).
- 마일스톤: GitHub V1.0.0(번호 2) = m100.
- 브랜치: `local/task117`.
- 기준: [수행계획 v1](../../plans/2026_11/task_m100_117.md), [구현계획 v1](../../plans/2026_11/task_m100_117_impl.md).
- 작업지시자는 구현계획 v1과 정식 Stage 1 착수를 “승인”했다.
- 보고서 초안 시점은 STAGE_IMPLEMENTING(Stage 1)이었으며 당시 미커밋이었다. 이후 작업지시자가 결과·커밋·완료와 Stage 2 착수를 승인했다. 실제 커밋과 상태 전이의 확정 근거는 Git 이력·워크플로우 상태에 기록한다.
- Stage 2~4·커밋·통합·push·Issue 종료는 선행하지 않았다.

## 2. 구현 범위

기준 디렉터리: `aiworks/draft/onto/typedb-validation/`.

| 파일 | 내용 |
| --- | --- |
| `.gitignore` | runtime·민감 파일의 버전 관리 제외 |
| `README.md` | 한국어 실행 전제·절차·보안·한계 |
| `schema.tql` | 엔티티 5종·관계 7종, 명시적 키·역할 카디널리티·기간 |
| `fixture-s1.tql` | S1 가상 데이터, 원천·버전·활성·UTC 시간 |
| `TypeDbClient.ps1` | 루프백 HTTP·경로 제한·인증·트랜잭션·오류 판독 |
| `Start-IsolatedTypeDb.ps1` | 신규 경로·포트·버전 확인과 소유 PID 기록 |
| `Invoke-Stage1.ps1` | 신규 DB·schema/write commit·ID/상태 검산·의도된 오류 프로브 |

관련 계획·todo·workflow 상태를 갱신했다. 기존 업무 DBML·Java·GraphQL·GenTest·운영 설정은 변경하지 않았다. 사용자 변경 `aiworks/draft/onto/type예제.md`는 작업 범위에서 제외했다.

## 3. 실제 실행 환경

- 서버: TypeDB CE 3.13.6, 직접 바이너리.
- 실행 PID: **16500**. 이 작업이 시작한 전용 인스턴스다.
- gRPC: `127.0.0.1:11729`.
- HTTP: `127.0.0.1:18000`.
- 실제 기동 로그: `runtime/r01/logs/stdout.log`의 버전·주소, `stderr.log`의 `Ready!`.
- 리스너 두 개의 주소·OwningProcess가 위 루프백과 PID에 일치함을 확인.
- 데이터·로그: 승인된 새 `runtime/r01` 아래. 기존 설치 data/log를 재사용하지 않음.
- 기본 DB: `kf_s1_20261116_r01`.
- 시간: UTC DATETIME, T=`2026-11-16T00:00:00` = 원문 09:00:00+09:00.
- Admin·모니터링·외부 metrics/errors 보고 비활성. TLS 비활성은 이 로컬 가상 검증으로 한정.
- 자격 증명은 사용자가 현재 Windows 계정으로 보안 입력·DPAPI 파일을 준비했다. 원문·토큰을 명령행·소스·보고서에 복사하지 않았다.

인스턴스는 **현재 유지**한다. 임의 종료·DB 삭제·재초기화를 하지 않았다. 다음 Stage에서 사용하거나 별도 지시로 정리한다.

## 4. 실행·검증 증거

실행 결과 원본: [비밀 제거 Stage 1 JSON](../../draft/onto/typedb-validation/reports/stage1-20261116T1454381097586Z.json).

| 명령·검증 | 결과 | 증거·범위 |
| --- | --- | --- |
| PowerShell Parser로 실행 파일 3개 ParseFile | PASS, 종료 코드 0 | TypeDbClient·Start·Invoke-Stage1 문법 |
| Invoke-TypeDbHttp 허용 경로 no-network 검사 | PASS, 종료 코드 0 | 외부 URL·one-shot·미등록 transaction·다른 DB 4건 거부, HTTP audit 0건 |
| `pwsh -NoProfile -File aiworks/draft/onto/typedb-validation/Start-IsolatedTypeDb.ps1` | PASS, 종료 코드 0 | 신규 인스턴스 PID 16500. 기동 요청과 readiness는 별도 확인 |
| 최초 `Invoke-Stage1.ps1` | FAIL, 종료 코드 1 | 소유 프로세스 시작 시각 비교에서 중단. DB 생성 전 |
| 시작 시각 정규화 회귀 검사 | PASS, 종료 코드 0 | 아래 §5 수정 후 동일 PID·시작 시각 일치 |
| `pwsh -NoProfile -File aiworks/draft/onto/typedb-validation/Invoke-Stage1.ps1` 재검증 | PASS, 종료 코드 0 | 인증·신규 DB·schema/write commit·18개 검산·의도된 오류 프로브 |
| 보고서·원본 해시 대조 | PASS | 현재 schema·fixture 해시가 JSON의 값과 일치 |
| `git check-ignore .../runtime/r01/process.json` | PASS, 종료 코드 0 | 런타임 버전 관리 제외 |
| focused 보안·범위 리뷰 | 의미 있는 결함 미발견 | 실제 소스·픽스처·JSON 대조, 자격 증명 파일은 리뷰 대상 제외 |

JSON 기록: `passed=true`, 검산 **18개**, transaction **4개**, HTTP audit **35개**. schema·write 커밋, 검산 read, 오류 프로브 read를 분리했다. 의도된 무효 쿼리는 HTTP **400**과 공식 오류 envelope로 확인했고 정상 성공으로 집계하지 않았다.

### 검산한 수량·의미

- account 6, workforce-user 6, organization 6, document 6, policy-version 2.
- account-link 6, hierarchy 3, membership 8, responsibility 6, policy-application 5, denial 1, management 1.
- 수량만 아닌 각 타입의 전체 ID 집합을 대조했다. AP는 AP1·AP2·AP3·AP4·AP6이며 AP5가 아니다.
- U4·O5 비활성, M6 종료 경계·일반 소속, M8의 U5→O4 대표 소속·열린 종료, 두 정책의 READ·하위 포함 false/true를 조회했다.
- 같은 read 트랜잭션으로 기본 픽스처 검산을 수행했다.

schema SHA-256: `6C2E6289A3D53CAC18C02EECF52868237673427B2AFA59829C26DD2BBE463D53`
fixture SHA-256: `314A7FBDDCA1EE2E392B3AAF240A891FBFEF30DDDFFFBD1A7F3F24DBF3454F34`

## 5. 발견·수정 사항

### PowerShell JSON 시각 변환

최초 적재 명령은 프로세스 소유권 확인에서 실패했다. `ConvertFrom-Json`이 ISO 시작 시각을 DateTime으로 변환하면서, 문자열 비교가 화면 표시 형식과 달라졌기 때문이다.

시작 시각을 UTC ISO 형식으로 정규화한 뒤 비교하도록 수정했다. PID·실행 바이너리·시작 시각 검사를 제거하거나 완화하지 않았다. 동일 프로세스에 대한 회귀 검사 후 원래 Stage 1 명령을 다시 실행해 성공했다. 최초 시도는 인증·DB 생성 이전이므로 이미 적재된 DB를 삭제·초기화해서 재실행한 것이 아니다.

### 실행 전 문법·주소 검토

- M8 관계 조회는 명시적인 `links` 표현으로 정리했다. 이전 표현이 해당 버전에서 반드시 문법 오류였다고 단정하지 않는다.
- HTTP advertise 주소를 `http://127.0.0.1:18000`으로 지정했다. 실제 서버 기동과 후속 요청이 성공했다.
- PowerShell 터미널의 일부 한글 메시지는 인코딩이 깨져 보였지만, UTF-8 JSON 결과와 영어 기동 로그·HTTP 결과로 검증했다.

## 6. Graphify·미실행·한계

`graphify update .` 완료 알림에서 그래프 43,815 nodes / 112,095 edges 갱신을 확인했다. 알림에는 종료 코드 수치가 표시되지 않았다. PDF의 pypdf·SQL parser 부재, 일부 구문 오류·무기호 파일, 문서 의미 추출 미실행 경고가 있었다. 새 의존성은 설치하지 않았다.

특히 TypeQL·PowerShell·문서가 모두 그래프에 완전하게 반영되었다는 증거가 아니다. Stage 1 결론은 실제 TypeDB 실행·직접 파일 검토·JSON에 근거한다. Graphify 결과만으로 보안 정합성을 주장하지 않는다.

아직 하지 않은 것:

- Stage 2 정책·도달 가능성·witness·금지·관리 판단 함수.
- V01~V21·MGT01~03의 24개 최종 판단 사례 실행.
- 운영 최신성·실시간 철회·실계정 연동·운영 보안 검증.
- Gradle build/test·GenTest. Java 변경이 없고 생성 부작용 방지 원칙에 따라 미실행.
- 커밋·push·merge·Issue 종료·인스턴스 종료·자원 삭제.

## 7. 승인 요청과 다음 조건

작성 당시 요청(2026-11-17 작업지시자의 “승인” 응답으로 승인됨):

1. **Stage 1 결과 검토와 관련 소스·설계·계획·보고서의 타스크 브랜치 커밋 허용**.
2. 커밋·상태 확인 후 **Stage 1 완료 승인 및 Stage 2 착수**.

커밋에서 제외: 사용자 `type예제.md`, 자격 증명, runtime·서버 데이터·원시 로그, 무관한 변경. Stage 2는 승인 전 구현하지 않는다. 소스·보고서 커밋 전 상태는 STAGE_IMPLEMENTING으로 유지한다.
