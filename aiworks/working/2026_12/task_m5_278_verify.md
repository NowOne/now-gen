# #278 로그인 세션 정책 독립 검증 보고서

## 검증 1회차 · FINAL

### 1. 대상과 독립성

- 공식 이슈 [#278](https://github.com/NowOne/now-msa/issues/278), 승인된 두 로그인 경로의 공통 정책, 기기별 허용 수와 지정 SID 종료, 요청 기반 유휴 자동 갱신 및 최대 만료 검증.
- 기준 `a614cf8c9` / `local/devel` / 독립 검증자 `verify278_integration` (구현 미참여), 2026-12-18.
- 검증 HEAD 3390444ca00f1944f3ec3d81f14394a5aee1a4a5 · 트리 9ef9c86e30465d07396bca91e7102280f03dbe9c
- 기존 사용자 now-js 문서 및 보고서 변경은 검증 대상 밖에 보존되어 있었고 검증 전후 동일했다.

### 2. 조건별 판정

| 조건 | 확인한 근거 | 판정 |
| --- | --- | --- |
| REQ-020.1 | 회사별 별도 H2 스키마의 동일 키 한도 1/2, WEB·MOBILE 전용/공통 한도, 교체·거절, 0 제한 | PASS |
| REQ-020.2 | 특정 SID 종료 후 다음 요청 검증 거부, 다른 기기·회사 집계 유지 | PASS |
| REQ-021.1 | 60초 경과 요청의 자동 갱신, Client/공유 설정, 최대 만료 상한 | PASS |
| REQ-021.2 | 유휴·최대 만료 후 접속 검증 거부 및 원장 종료 | PASS |

### 3. 검사 근거

- 독립 직접 실행 `./gradlew --offline :now-mvc-server:now-admin-mvc-server:test --tests '*CompanyLoginTest' --tests '*SecurityConfigAuthorizationTest' --tests '*SnsCallbackSecurityTest'`. 종료 0, 실제 30초 실행, 31/31 통과, 실패·오류·생략 0 (각 10·11·10건). `/private/tmp/now-278-independent-test.log`, 새 XML 2026-12-18T08:05:23~48Z.
- 기준 대비 `git diff --check` 통과, HEAD·트리 일치. 초기 회사별 독립 설정 검증 누락은 `3390444ca`의 기존 회사 스키마 fixture 재사용 시험으로 해소했다. 초기 fixture는 공용 로그인 테이블 synonym 누락으로 실패했고 보완 후 통과했다.
- 정상 로그인 진입로는 사전 사용자 조회에 따라 회사 및 스키마 컨텍스트를 설정한다. ID 소유 회사가 조회와 인증 사이에 변경되는 경합과 별도 SNS 컨텍스트 선택은 합의된 두 진입로의 정상 사용 기준과 별개의 후속 검토 범위다.

### 4. 판정

- 판정 PASS
- 승인된 정상 진입로 및 공통 서비스의 올바른 회사 컨텍스트에서 #278 수락 조건의 차단 결함을 발견하지 않았다.
