# #275 · m5 · local/task275 · 3단계

두 앱의 관리자 서버에서 회사 입력 없이 로그인하고 CMS 응답과 실제 목록을 비교했다. 단일 회사와 두 회사 회귀가 통과했다. 최종 검사와 독립 판정을 기다린다.

```text
[앱 1 회사 A] → [회사 B] → [회사 없는 계정 거부] → [기존 A 세션] → [앱 2 회사 A]
```

- now-test로 실행한 `./now-test e2e tenant --offline`은 전용 H2와 Chrome에서 회사 A 공지 → 회사 B 공지 → 회사 A 공지 → 회사 A 공지를 반환했다. 각 목록은 해당 공지와 전용 항목 두 건이다. 타사 전용 키는 모두 null이었다. 앱별 사이드바 표시는 E2E_Aclient0001, E2E_Bclient0001, E2E_AclientExtra였다. 계정 4개를 보존하고 두 번째 서버에도 인덱스와 CMS 리소스를 등록해 초기화·인가 설정 오류를 고쳤다.
- `./now-test e2e cms --offline` 기본 스키마 공개 공지와 리비전 통과. 로컬 build/test-evidence/20261217-104220-7d29d2a8 및 20261217-104240-a7f470b0의 summary.json, result.md, tenant/trace.json과 PNG로 확인한다.
- `./gradlew --offline --console=plain -q :now-mvc-server:now-admin-mvc-server:test --rerun --tests '*CompanyLoginTest' --tests '*CompanyPoolTest' --tests '*CompanyIsolationTest' --tests '*E2eDataTest' --tests '*AmAuthorizationWiringTest' :now-cm:now-cm-multi-tenant:test --rerun :now-login:now-login-inter-default:test --rerun --tests '*DefaultLoginUserInterServiceTest' :now-am:now-am-inter-default:test --rerun --tests '*DefaultAmModelInterService*Test' :now-am:now-am-service-default:test --rerun --tests '*DefaultAmCacheInvalidationServiceTest' :now-login:now-login-persistence-jpa-entity-schema:compileJava`로 관리자 13, AM 54, 로그인 9, 테넌트 20건 통과했다. `python -B -m unittest discover -s scripts/test -p 'test_runner.py'` 12건과 문서 검사 222쪽 오류 0건. `scripts/docs-requirements.txt`를 build/check-docs에 설치하고 PYTHONPATH로 지정했다. 세 요구의 --plan에 미연결 조건이 없다.
- 단계 quick 320, gate 567, boundaries 10, architecture 3건 통과. `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .` 종료 0, 48,587 노드. SQL 파서 미설치로 32개 파일을 건너뛰고 140개 파일의 구문 분석 경고가 있어 그래프를 단독 근거로 쓰지 않았다.
- [브라우저 검증 코드](../../../scripts/test/company.cjs)에서 GraphQL 응답과 화면을 함께 확인한다. 운영 DB와 도메인별 앱 결정은 제외했다.

```js
assert.deepEqual(cmsContent, {own:{oid:'sameNotice', cntTitle:title}, foreign:null});
```

최초 승인한 Full HIGH v1 범위에서 Skill Router, Java 코딩 규칙과 TDD를 적용했다. JDK 25, H2, 오프라인 Gradle 환경에서 자체 검사 PASS. 중간 독립 검증 대상은 없으며 전체 후보에서 verify를 수행한다. 품질 대시보드는 로컬 aiworks/quiality/2026-12-17/hyper-waterfall/10-25-30_all/index.html이다. 기준 커밋 36cfa4b58adc4e0a8887f1cb02bffd761f39d75c으로 python -B scripts/quality/waterfall.py stage --base 36cfa4b58adc4e0a8887f1cb02bffd761f39d75c --domain all --offline을 실행했다. 후보 195dbf8b5b90af434db9e994a59b1b10bea92bee와 커밋의 결과 기록 외 차이는 상태 파일에 대조한다.

## 누적 재검사

첫 final에서 기본 임시 경로가 심볼릭 링크여서 Python 검사 2건이 결과 경로를 거부했다. 10-48-46_final은 BLOCKED로 남겼다. TMPDIR=/private/tmp로 실행한 동일 Python 검사 85건은 통과했다.

### Standards

- Java 규칙에 따라 기본 Client 설정을 CommonBeanConfig.DefaultClient로 묶어 관리자 서버에서 주입한다. 공통 웹 모듈에서 직접 설정을 읽는 변경을 제거했다.
- 빈 매핑 목록이 캐시에 남으면 첫 회사 등록 직후 다른 회사가 기본 연결을 받았다. deniesFallbackAfterFirstMappingIsAdded의 예외 누락을 재현하고, 개별 매핑을 못 찾았을 때 활성 원본의 건수를 확인해 해결했다.
- 회사별 기대값의 문자열 인자가 많다는 검토 의견은 남아 있다. 기존 시나리오에서는 호출 지점에서 예상 회사·스키마·공지·제외 OID를 나란히 확인할 수 있도록 유지했다.

### Spec

- 예약값을 기본 연결로 허용하고 NULL 매핑의 캐시 저장에서 NullPointerException이 발생했다. rejectsReservedSchema와 refusesNullSchema의 수정 전 실패를 확인했다. 활성 매핑은 캐시 저장 전에 CmConst.Tenant.isNoSchema로 확인하고 잘못된 경우 계정 오류로 거부한다.
- code-review에서 규칙 관련 3건 중 설정과 캐시, 수락 조건 관련 2건 중 예약값과 NULL을 반영했다. 동적 매핑 변경 중 기존 유효 매핑의 즉시 폐기는 검증 대상에 포함하지 않았다.

### 실행 결과

- `./gradlew --offline --console=plain -q :now-mvc-server:now-admin-mvc-server:test --rerun --tests '*CompanyLoginTest' --tests '*CompanyPoolTest' --tests '*CompanyIsolationTest' --tests '*E2eDataTest' --tests '*AmAuthorizationWiringTest' :now-cm:now-cm-multi-tenant:test --rerun :now-login:now-login-inter-default:test --rerun --tests '*DefaultLoginUserInterServiceTest' :now-am:now-am-inter-default:test --rerun --tests '*DefaultAmModelInterService*Test' :now-am:now-am-service-default:test --rerun --tests '*DefaultAmCacheInvalidationServiceTest' :now-login:now-login-persistence-jpa-entity-schema:compileJava :now-corp:now-corp-inter-default:test --rerun --tests '*DefaultCorpModelInterServiceTest'` 종료 0. 회사 6, AM 54, 관리자 16, 로그인 9, 테넌트 20건 통과. 브라우저는 같은 명령으로 CMS와 tenant 각각 1건 통과. build/test-evidence/20261217-105228-8832a13d와 20261217-105250-2ae0153c에 보관한다.
- Graphify 증분 갱신 종료 0, 48,670 노드. 누적 후보 9d2b48c01dcd45bd88be2e401602c6df61c5a3e7에서 all stage 재검사 통과. 변경은 승인한 계정·메뉴·스키마 경계 안에 있다.
