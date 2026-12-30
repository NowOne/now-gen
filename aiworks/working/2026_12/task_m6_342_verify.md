# #342 독립 검증 보고서

## 검증 1회차 · FINAL

### 1. 대상과 독립성

[NowOne/now-msa #342](https://github.com/NowOne/now-msa/issues/342) · [승인 계획](../../plans/2026_12/task_m6_342.md) · [구현계획](../../plans/2026_12/task_m6_342_impl.md) v1. Full HIGH Batch 전체 작업 지시와 최초 원문을 기준으로 검토했다.

구현 미참여 검증자 /root/verify342가 2026-12-20 00:03:20~00:07:49 KST에 Windows 11, JDK 25.0.1, Gradle 9.1.0, Node 24.24.0, pnpm 10.34.10에서 수행했다. D:/nowworks/wt/task342/now-msa의 local/task342에서 기준 5d09c2096fd1ea403cd81926bd55bf532e4f92b1부터 후보까지 26개 파일을 대조했다. 전후 HEAD·트리 일치, 인덱스·작업 파일 변경 0건, git diff --check 통과. 단계별 검사 후보와 커밋의 차이는 각 단계보고서 한 파일이다.

### 2. 수락 조건과 설계 검토

| 구분 | 근거 | 독립 확인 |
|---|---|---|
| S1-01 | [Vite와 진입점](task_m6_342_stage1.md) | 고정 도구 설치 기록, 네 빌드 교대 충돌 0, HTML·Manifest·해시 JS/CSS·지연 청크, CSS HMR 후 표본 deptoid0003과 실제 deptoid0002·6행 유지 |
| 인증과 프록시 | build/342/independent-root/spa.json | 개발 SPA 조회 9건·JAR SPA 조회 6건에서 세션과 GraphQL 200, 쿠키 전달과 CSRF 일치. Playground 관리자 HTML·GraphQL 각 3건 200, 연구소 6명·직무 1명 |
| S1-02 | [패키징과 컨트롤러](task_m6_342_stage2.md) | 템플릿 존재와 등록 GET, 세션·관리자·업무 권한. 선택·병행 JAR 루트와 /nowjs-check에서 진입·새로고침의 필수 자산 매번 200. 기존 MVC POST 200, 누락 JS 404, 미등록 요청의 HTML 대체 없음 |
| 복원과 회귀 | [응답표](task_m6_342_stage3.md), reviewed.json, reg-app, reg-sample | 네 JAR SHA-256 재산출 일치. 기본과 복원 동일, SPA 파일 0개. 병행과 선택 SPA 동일, 기존 번들 4개 동일. 기존 앱과 표본 회귀 PASS |

### 3. 검사와 회귀 비교

독립 명령은 모두 종료 코드 0이다. build/342/independent*.log, independent-root/spa.json, 관리자 모듈 build/test-results/test의 XML을 확인했다.

- python -B scripts/check-docs.py 234페이지·7,746링크 오류 0. pnpm.cmd run typecheck·lint·format:check·test·build·test:consumer 통과. Vitest 20파일 133건 PASS.
- node scripts/test/nowjs-spa-build.cjs, nowjs-spa-dev.cjs, nowjs-spa-jar.cjs 통과. 독립 비교 목록 4개가 jars.log와 같다.
- 관리자 compileJava·compileTestJava·spotlessJava·spotlessJavaCheck를 --offline --max-workers=4 --rerun으로 확인했다. AdminSessionControllerTest 3건, AdminSpaControllerTest 4건, NowJsViteJarTest.packagedSpaUsesRegisteredGet 1건 통과. 실패·누락·건너뜀 0.
- [대시보드](../../quiality/2026-12-19/hyper-waterfall/22-59-17_all/index.html)의 원본 JSON을 대조했다. 기준선과 최종 full1·full2는 1,131개 ID 및 결과 일치. 각 단계 quick 336·gate 583·boundaries 11·architecture 3, 최종 contracts 14·boundaries 11·probes 71 PASS, 검사 전후 지문 일치.

### 4. 결함과 재검증

차단 결함·새 회귀·기존 단언 완화 없음. SPA 검사가 끝난 뒤 MVC로 복귀하며 별도로 수집된 GraphQL 2건은 HTTP 200이다. 이때 마지막 SPA 토큰과의 비교는 false다. SPA 조회 일치 건수에서 분리했다. 개발용 소스 모듈의 304는 캐시 재검증이며 JAR의 필수 자산은 모두 200이다.

### 5. 추가 검사와 잔여 범위

루트 SPA와 개발 서버는 직접 브라우저에서 재실행했다. 나머지 조합은 원시 응답·로그와 실물 JAR로 확인했다. 미등록 메뉴 API와 기본 JAR 비활성 경로의 기존 500은 유지된다. 오류 정규화와 새 메뉴 API는 별도 범위다.

### 6. 회차 판정

- 검증 HEAD 306c1eeb574784f0ec5279bdba8995a988040fe8 · 트리 8710238ca26a5561b6ca0ea36e1e515b2cf1160e
- 판정 PASS

최종 승인 전에 결과 기록 외 변경이 없는지 재확인한다.
