# M6 독립 솔루션과 배포 패키징 결과

[공식 #384](https://github.com/NowOne/now-msa/issues/384) · [승인 범위](../../plans/2026_12/task_m6_384.md) · [설치와 복원 방법](../../../docs/manual/webui/now-js-migration.md#s14-package)

기본 JAR은 유지했다. 전환 후보는 `-PnowJsSpaCandidate=true`로 단독 빌드한다. 같은 실행 JAR에 선택 앱과 후보를 함께 지정하면 빌드가 중단된다. 승인 대상은 로컬 검증 결과이며 실제 기본값 전환과 운영 배포는 보류한다.

## 수락 결과

| ID | 관찰값 | 근거 |
| --- | --- | --- |
| S14-01 | 초기 CSS 경로 거부 후 공개 경로를 추가했다. 고정 tarball을 격리 설치해 JS 실행과 TS 컴파일·실행, CSS 번들, 미공개 경로·타입 오류 거부를 확인했다. 직접 의존성 6개 버전 일치, 제품마다 조합 런타임 1개. | [소비자 검사](../../../now-ui/now-js/examples/verify-consumer.mjs), build/red.log, finalui.log |
| S14-01 | 최초 최소 구성에서 CMS·교육 청크가 남아 참조하지 않는 생성 호출을 번들러가 생략하도록 표시했다. 메뉴·AI 후보·번역과 업무 청크가 최소 hr, 전체 hr·cms, 교육 hr·school로 일치했다. 과정 확장은 교육에서만 실행됐다. | [제품 예제](../../../now-ui/now-js/examples/products.mjs), build/products.log, ai.log |
| S14-02 | 변경 전 후보 옵션에서 SPA 템플릿이 누락됐다. [Gradle 매핑](../../../now-cm/now-cm-webui/nowjs-vite.gradle) 분리 후 선택 조합별 Manifest와 공개 파일 집합 일치. 기본 복원 시 JAR 바이트 동일. 후보 청크 누락과 같은 파일명에 다른 내용을 넣은 WebJar 거부. | [JAR 검사](../../../scripts/test/nowjs-release.py), build/red2.log, release.log, jarcheck.log, conflict.log |
| S14-02 | 병행 dist/spa와 후보 dist/app 각각 루트와 /nowjs-check에서 Vite 서버 없이 로그인 후 직접 URL 및 새로고침 성공. 실행마다 두 번 모두 연구소 6행, 세션 증명 18건, GraphQL 8건, 기존 bridge 요청 0건, MVC 200. 공개 Manifest·원본 HTML 요청 404. | [브라우저 검사](../../../scripts/test/nowjs-spa-browser.cjs), build/384 아래 both-root, both-ctx, candidate-root, candidate-ctx 각각의 spa.json |

## 재현과 회귀

Windows · JDK 25 · Gradle 9.1.0 · Node 24.24.0 · pnpm 10.34.10 · Vite 8.4.4 · Chrome 159.0.8154.108 · 격리 H2. 실행 경로는 D:/nowworks/wt/task384/now-msa다.

- `python -B scripts/worktree.py ui --install` 기준선과 `python -B scripts/worktree.py ui` 최종 모두 29파일 176건 통과. 타입·린트·형식·빌드·독립 소비 통과. 공백 오류 수정 후 다시 실행했다. `node scripts/test/nowjs-spa-build.cjs`와 `node scripts/test/nowjs-spa-jar.cjs`도 통과했다.
- 초기 자동 범위에 공통 Gradle 변경이 없어 단계 검사에서 기준선 부재로 중단됐다. `python -B scripts/worktree.py waterfall baseline --base 6cc79189c --domain all --risk HIGH --offline --isolated`로 원본을 복제해 보완했다. stage와 final은 같은 범위에서 격리 옵션을 뺐다. 원본은 aiworks/quiality/2026-12-20/hyper-waterfall/18-34-53_all 및 build/allbase.log, allstage.log, allfinal.log에 있다.
- 전체 11개 도메인의 기준선과 최종 각각 1,131건 통과. Gate 583건, 경계 11건, 아키텍처 3건, 계약 11건, 추가 검사 71건, Python 122건 통과. 구현 커밋은 e50de278b, c014b88bb다.

## 조합별 SHA-256

서버 빌드 ID는 실행 JAR 해시다. 마지막 열은 Manifest·템플릿을 포함한 검사 파일 수다. build/384의 조합별 JSON에 파일별 해시를 보관했다.

| 조합 | 서버 빌드 ID | WebJar | 파일 |
| --- | --- | --- | --- |
| base | `2012d6815f39ae53336161143b9468537b0fb0b0e854019c28fca7425e335290` | `5301b81d741aaca89a12fe4b3e5cac16625327ca62f935fb3f44f15f326ae5af` | 0 |
| app | `9c26bdd607370255528d6d6a015073c7b5dd6f295f718f3151772ffd8e49e58b` | `25a837f0bc5fd2c6f6c283963de30c769acf86cf25f03b2ee909b08cc6c45701` | 10 |
| spa | `bea18516dffc92aba3a12d8e3cc8e6a69e54d8120acd95296ecb56084d01ae9c` | `c35e3501deaf382f9c3297600e6f765a9fadb5c460be418f25d6657a80bf7421` | 14 |
| both | `d4146175b615930e52942bc931d16eee50166ac05bfbc1823b1216db39eab743` | `6a413f0147456ed060945fc7c5bd4b24b87032916eed7dafe1cab886d3f94f53` | 28 |
| candidate | `5afdf35bf54bbb1dcdf688fcef8f58d41da55a30f75f7508a9aafcf3a9534c47` | `00fe60797bbf96bec8fb7376bcfb5baa5bf2447b5011c76104a034351f168f28` | 14 |
| restored | `2012d6815f39ae53336161143b9468537b0fb0b0e854019c28fca7425e335290` | `5301b81d741aaca89a12fe4b3e5cac16625327ca62f935fb3f44f15f326ae5af` | 0 |

- 라이브러리 @nowone/now-js 0.0.0은 `90b7d8a1d022e7a30347af3fb964c97bf4edf574fd0e60f87ab3e7af1aebfdf7`이다. 패키지 버전과 함께 이 해시를 고정한다.
- 카탈로그 `00187d628ab4adf44b67ca0a1b52554745e33af21be0280bf76f2a50b8e8edb0`, application.yml `cbc463049199f1766a0ab5cbbf043c6378bb5f7dae488267b6214eb3934b0a0c`을 대조했다. 카탈로그 값은 빌드 입력 기준이다.
- 제품 구성은 독립 소비 예제와 시험 카탈로그로 확인했다. 실제 교육 서버 연동·운영 권한과 기존 보류 메뉴는 이번 검증 범위 밖이다. 복구 시 보관한 이전 설정과 JAR·패키지를 함께 대조한다. Graphify 갱신은 통합 시 수행한다.

## 검증 1회차 · FINAL

### 1. 대상과 독립성

구현에 참여하지 않은 /root/verify384가 2026-12-20 18:46:34~18:47:00 KST에 위 Windows Worktree에서 확인했다. 기준 6cc79189c3790abed4569dc3c6c18ebabf6e912a 이후 local/task384의 9파일을 #384 원문, 승인 범위, M6 계획 §1과 대조했다. Full HIGH Batch. 검증 시작과 종료 시 커밋과 트리 일치, 미커밋 변경 0건이다.

### 2. 수락 조건과 설계 검토

S14-01은 설치 패키지의 조합·번역·카탈로그 필터와 교육 확장, 각 제품의 widgets 및 업무 청크를 대조했다. 공개 CSS 누락 실패와 변경 후 소비, 내부 경로와 잘못된 타입 거부를 확인했다. S14-02는 네 브라우저 원본에서 로그인과 두 번의 화면 진입, 인증·GraphQL 요청 및 비공개 파일 응답을 확인했다. 충돌 옵션 거부와 교차 빌드 후 복원을 확인했다.

### 3. 검사와 회귀 비교

위 실행 원본에서 stage와 final의 트리, 실행 전후 소스 및 Full의 모든 테스트 ID와 상태 일치를 확인했다. 신규 실패·누락·건너뜀과 기존 단언 약화가 없었다. git diff --check 통과.

### 4. 독립 재실행

`python -B scripts/test/nowjs-release.py`에 여섯 조합과 negative를 각각 지정했다. 모두 종료 0이었다. 누락과 내용 치환을 거부했고 기본과 복원의 실행 JAR 및 WebJar 해시가 일치했다.

### 5. 잔여 위험

혼합 버전 검사에는 신뢰할 수 있는 기존 JSON이 필요하다. 배포 전 검증에서는 --record를 사용하지 않는다. 실제 서버 권한과 기본값 전환은 별도 판정한다.

### 6. 회차 판정

- 검증 HEAD c014b88bb79747097a83bee3e86dc5987611e904 · 트리 0b70acff9390af562c5892a0d8e7aa0b4d7b9dbc
- 판정 PASS

Batch 기본 120분·35파일·6커밋 중 보고서 작성 시점까지 28분 이내, 보고서 포함 10파일·3커밋 규모다. 최종 승인 기록을 포함하면 10파일·4커밋이다.

## 최종 승인

2026-12-20 작업지시자가 보고서 b100693a0의 #384 작업 결과를 최종 승인했다. 독립 검증 커밋 c014b88bb 이후 승인본까지 보고서만 추가됐음을 확인했다. 로컬 통합·원격 반영·이슈 종료와 SPA 기본값 전환은 수행하지 않았다.

## 로컬 통합과 종료

2026-12-20 별도 승인에 따라 local/devel을 6cc79189c에서 d96fd79a4로 fast-forward 병합했다. 통합 트리는 승인 기록을 포함한 작업 브랜치와 일치했다. 기본값 전환과 원격 push는 수행하지 않았다.

- 통합 UI 176건과 독립 소비 검사가 통과했다. 초기 tarball은 README.md와 style.css의 CRLF 때문에 해시가 달랐다. 두 파일과 spa.html의 개행을 저장소 지정 LF로 맞춘 뒤 패키지 57파일의 tarball 해시가 승인본과 일치했다. Git 소스 차이는 없다.
- build/384의 승인본 6조합을 원본과 해시 대조하고 누락·혼합 거부를 재확인했다. 별도로 재빌드한 후보는 /nowjs-check에서 격리 H2와 Chrome으로 로그인·직접 진입·새로고침을 통과했다. SPA 자산은 동일했다. 기존 소스맵 4개의 빌드 경로, 기존 a2ui/admin.html의 개행과 빈 디렉터리 항목이 달라 JAR 전체 해시는 다르다. 배포 비교 기준은 보존한 승인본이다.
- 최초 병행 실행이 중단돼 JAR 검사와 Graphify 갱신을 순차 재실행했다. 그래프 56,209노드·143,760간선으로 갱신했다. 구문 분석 경고 154개 파일과 심볼 미추출 295개 파일이 있어 그래프 탐색에는 한계가 있다. 통합 로그는 build/384-integration, 기존 검사 로그는 aiworks/.scratch/task_m6_384/worktree에 보존했다.
- 통합 검증 후 [#384](https://github.com/NowOne/now-msa/issues/384)를 한국 시각 19시 1분 21초에 완료 처리했다. 승인·검증 근거 재대조 후 전용 Worktree와 local/task384 브랜치를 삭제하고 부재를 확인했다.
