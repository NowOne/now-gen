# 관리자 E2E 초기 데이터 분리

2026-12-16 · Light · MEDIUM · 로컬 작업 · 기준 `678585118`

관리자 테스트가 데모 계정과 예제 콘텐츠에 의존하던 부분을 분리했다. 새 메모리 H2에 선택한 시나리오만 추가하고 서버가 닫힐 때 DB를 종료한다. 실제 Chrome에서 61개 관리자 화면과 재시작 후 권한 회수를 확인했다. 구현과 로컬 검증을 마쳤으며 최종 승인과 커밋은 대기 중이다.

## 실행 흐름

```text
[고유 H2 생성] → [기본 설정과 E2E 공통 데이터] → [선택한 SQL] → [서버 키와 로그인 준비]
    → [초기값 검증] → [시나리오와 재조회] → [서버와 전용 DB 종료]
```

[테스트 데이터 도우미](../../../now-mvc-server/now-admin-mvc-server/src/test/java/com/nowone/web/mvc/spring/config/E2eData.java)에서 중복과 선행 데이터를 처리한다. [초기화 매뉴얼](../../../docs/manual/a2ui/testing.md#e2e-data)에 각 시나리오와 실행 명령을 정리했다.

| 확인한 차이 | 변경 전 | 변경 후 |
| --- | --- | --- |
| 계정 시나리오의 CMS 데이터 | 0건을 기대했으나 예제 10건 조회 | 0건. 로컬 데모는 기존 10건 유지 |
| 관리자 화면 로그인 | 데모 키를 제외한 첫 실행에서 공개키 조회 실패 | 기존 서비스로 암호화·서명 키를 생성하고 관리자 화면 로드 확인 |
| 잠금 시각 | 자동 해제 계산에 필요한 시각 누락 | H2 현재 시각이 초기화 전후 구간에 속하는지 검사 |
| DB 종료 | 서버를 닫은 뒤에도 기존 DB 연결 가능 | 정상·예외 종료 모두 기존 DB 연결 시 H2 오류 90146. CMS 초기값 복구를 두 번 확인 |
| 회사별 표본 | 공용 스키마만 사용 | TENANT를 선택하면 A·B 스키마에 같은 키를 만들고 한쪽 변경이 다른 쪽에 반영되지 않음을 확인 |

## 검증 근거

macOS · JDK 25 · Node.js 25 · Playwright Core 1.56.1 · 로컬 Chrome · H2. 테스트용 도구는 임시 폴더에 설치했다. 브라우저는 설치된 Chrome의 경로를 지정했다.

```bash
A2UI_E2E=true ./gradlew --offline --console=plain --max-workers=3 -I scripts/a2ui-domains.gradle \
  :now-mvc-server:now-admin-mvc-server:test --rerun --tests '*A2ui*Test' --tests '*E2eDataTest' \
  --tests '*CmsMenuAccessTest' --tests '*AmAuthorizationWiringTest' -x :now-cm:now-cm-webui:minifyJS \
  :now-mvc-server:now-admin-mvc-server:spotlessJavaCheck '-PspotlessFiles=.*(A2uiBrowserTest|E2eData|E2eDataTest|CmsMenuAccessTest)\.java'
```

- 종료 코드 0. E2eDataTest 5건, A2uiBrowserTest 1건, A2uiAdminViewTest 2건, A2uiPageStoreTest 36건, CmsMenuAccessTest 1건, AmAuthorizationWiringTest 3건이 통과했다. 실패·건너뜀은 0건이다. 화면 61개는 브라우저 테스트 한 건에 포함된다.
- 관리자 모듈의 `build/test-results/test`, `build/a2ui-browser.log`, `build/a2ui-reopened.log`에서 확인했다. 변경 Java 테스트 포맷과 `git diff --check`도 통과했다.
- 기존 AM·로그인·공통 SQL의 공백 줄을 제외한 원문과 분리한 기본 및 데모 SQL의 줄별 내용·개수가 일치했다. E2E SQL 14개는 일반 리소스 출력에 포함되지 않았다.
- `python -B scripts/check-docs.py`로 문서 221개, 링크 5,106개를 검사했다. 오류 0건이다.
- 단계 검사는 최초 작업 폴더의 미추적 파일을 감지해 중단됐다. 별도 검증 작업 트리에서 최초 커밋으로 기준선을 확보한 뒤 변경 파일 29개가 원본과 같은지 대조하고 후보 트리 `8e41a2f01ff9`에서 진행했다. 관리자·CMS 기준선 277건, 빠른 검사 117건, 단계 검사 229건과 경계 검사 2건이 통과했다.
- 첫 최종 검사에서 macOS 임시 경로의 심볼릭 링크로 품질 도구 자체 시험 2건이 실패했다. 물리 경로를 TMPDIR로 지정해 자체 시험 85건을 재확인했다.
- `python -B scripts/quality/waterfall.py`의 `baseline`, `stage`, `final`, `report`를 `--domain now-cms,now-mvc-server --offline`으로 실행했다. 최종 재검사에서 전체 표본 277건이 두 차례 모두 통과했고 경계 2건과 측정 표본 20건도 통과했다. 최종 판정은 PASS, 종료 코드는 0이다. 검증용 작업 트리의 `aiworks/quiality/2026-12-16/hyper-waterfall/19-15-45_now-cms_now-mvc-server/index.html`에 근거를 보관했다.

## 범위와 남은 검증

로컬 데모의 기존 구성과 E2E 전용 조합을 확인했다. 테스트 프로필의 SQL과 테스트 코드만 변경했고 운영 Java 구조는 유지해 Graphify 갱신을 생략했다. 회사별 표본은 H2에 한정하며 실서비스 로그인 전환·캐시 격리, 운영 DB 및 원격 CI는 검증하지 않았다. 권한과 계정 상태별 데이터 준비만으로 해당 업무의 수락 조건을 완료 처리하지 않는다.
