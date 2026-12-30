# 구현계획서 v1 — #206 now-cm-web 품질 평가 후속 개선 및 검증

- [공식 이슈 #206](https://github.com/NowOne/now-msa/issues/206) · `m2` (V1.0.0) · `local/task206` · HIGH / Full
- 작업 기준점: `a6a6f0f87e650958403eabfe1d2ed68529834617`. 작업 범위는 [수행계획서 v1](task_m2_206.md) §4–5로 제한한다.
- 작업지시자가 2026-12-06에 수행계획 v1의 Stage 1~4를 Batch 모드로 사전 일괄 승인했다. 이 문서는 **별도 승인 대상**이며 현재 소스 수정 및 커밋은 허용되지 않는다.

## 1. 불변 조건 및 진행 방법

- 브라우저 필드 암호화는 현재 소비자 동작을 유지한다. 로그인 배선, 공개 Java 메서드 서명, 암호 알고리즘, 전송 형식, 60초 노후 검사 자체는 변경하지 않는다. 새 필수 모드나 시간 정책은 이 작업에서 구현하지 않는다.
- 오류는 기존 안전한 도메인 분류를 사용하며 입력·키·공급자 메시지를 사용자에게 노출하는 동작을 추가하지 않는다. 로컬 검증은 운영 비밀, 네트워크, DB에 의존하지 않는다.
- 한국어·영어의 동명 번들은 현 파일명과 패키징을 유지한다. #205의 진단정보 비노출 계약을 양쪽에서 보존한다. 공개 리소스 삭제, 광역 재포맷, 의존성 버전 변경은 하지 않는다.
- Stage 순서: 1 → 2 → 3 → 4. Stage 4 문서 기술은 앞의 확정 동작과 일치해야 한다. Stage마다 변경 파일·테스트 결과와 종료 코드·정리 범위를 검토하고, 보고서와 함께 로컬 커밋한 뒤 자동 승인 조건을 확인한다. Stage 소유 작업자는 집중 검증을, 조율 담당자는 범위·최종 검증을 맡는다.
- Skill Router: `IMPL_PLAN`에는 `verification-planning`(증거 경로 설계), 구현 허가 뒤 `java-coding-standards`와 집중 회귀 테스트, `FINAL_REVIEW`에 `code-review`를 적용한다.

## 2. Stage 1 — 오류 계약과 정상 형식 검증

- 변경: `AbstractWebScriptCrypto.java`, 신규 `WebScriptCryptoContractTest.java`(정확한 경로는 수행계획 §5). `getKeyBundle`과 `decrypt`의 입력 형식 처리 경계를 명시한다. 정상 브라우저 필드 형식과 기존에 유효했던 IV 포함/키 번들 IV 사용 방식의 의미는 유지한다. 세션 번들·필드의 필수 값 파싱 실패는 기존 암호화 오류 분류로 처리하고, 이미 분류된 `CmException`(예: `TIME_EXPIRED`)은 `getKeyBundle`에서 보존한다. 빈 맵 처리 규약과 임시 버퍼 정리는 유지한다.
- 검증: 합성 키를 쓰는 현재 `DefaultCryptoService`로 정상 형식 호환성을 확인한다. 검증 지점은 정상 필드 복원, 호환 모드의 입력 부재, 실패 결과의 코드·비노출, 만료의 도메인 분류다. 실패 계약은 단위 테스트로 확인하며 사용자 계정·운영 엔드포인트·공격 절차를 사용하지 않는다. 시간 분류 테스트는 허용 경계 근처를 피하거나 테스트 대역으로 시간을 통제한다. 새 공개 시간 API를 추가하지 않는다.
- 명령: `./gradlew.bat --offline --console=plain :now-cm:now-cm-web:test --tests com.nowone.web.cm.service.WebScriptCryptoContractTest :now-cm:now-cm-web:spotlessJavaCheck`
- 산출물: `aiworks/working/2026_12/task_m2_206_stage1.md`. 성공: 대상 XML 테스트 1건 이상 및 실패·오류 0, 정상 형식·오류 식별자·정리 계약 확인.

## 3. Stage 2 — 번들 정합성과 양방향 조회

- 변경: `now-cm-web` 및 `now-cm-webmvc-boot`의 §5에 열거된 언어별 `message`·`message-error`만 필요에 따라 동기화한다. boot가 기준 소유자임을 `AbstractMessageConfig.java`의 주석에 기록한다. 실제 클래스패스의 별칭·우선순위 설정은 바꾸지 않는다.
- 각 로케일별로 기존 양쪽 키의 합집합을 유지한다. `web`의 한국어 등록 제목은 boot 값으로 맞추고, 두 로케일에서 boot 오류 키 6개를 `web`에, `error.entity.key.null`을 boot에 보완한다. `error.validator.argument.is.null`은 실제 `AbstractValidator.checkNull`이 넘기는 두 인자를 반영한다. 반복 횟수 메시지는 #205 덕분에 이미 일치하므로 바꾸지 않으며 진단 문자 노출에 쓰였던 세 번째 인자를 재도입하지 않는다. 기본 로케일·NCF·생성 템플릿 번들은 범위 밖이다.
- 신규 `WebMessageBundleContractTest.java`는 `webmvc-boot → webmvc → web`의 `api` 의존을 활용하여 Gradle 설정 변경 없이 각 모듈 번들 사본을 읽고 로케일별 키/값을 비교한다. 디렉터리와 JAR URL을 모두 지원한다. 루트 순서를 반대로 둔 별도의 격리 로더로 기본 basename의 대표 등록 제목 및 오류 키를 한국어·영어로 조회한다. 포맷 인자 계약과 보호 메시지도 확인한다. 실제 서버 기동이나 작업 디렉터리의 고정 절대경로에는 의존하지 않는다.
- 명령: `./gradlew.bat --offline --console=plain :now-cm:now-cm-webmvc-boot:test --tests com.nowone.web.mvc.spring.config.WebMessageBundleContractTest :now-cm:now-cm-webmvc-boot:spotlessJavaCheck`
- 산출물: `aiworks/working/2026_12/task_m2_206_stage2.md`. 성공: 대상 XML 테스트 1건 이상 및 실패·오류 0, 두 로더 순서 모두 대표 키 정상 해석·동일 메시지, 키/값 비교 통과.

## 4. Stage 3 — MVC 쿠키 계약

- 변경: `CmWebMvcRequest.getCookieValues`에서 `getCookieValue`와 같은 이름 비교를 적용한다. 일치 값 순서와 기존 목록 변경 가능성은 유지하며 쿠키 부재는 빈 목록을 반환한다. 신규 `CmWebMvcRequestTest.java`에서 Servlet 요청 대역만 사용한다. 필요한 경우에만 `now-cm-webmvc/build.gradle`에 기존 Servlet API 좌표와 버전을 테스트 스코프로 선언한다.
- 명령: `./gradlew.bat --offline --console=plain :now-cm:now-cm-webmvc:test --tests com.nowone.web.mvc.cm.http.CmWebMvcRequestTest :now-cm:now-cm-webmvc:spotlessJavaCheck`
- 산출물: `aiworks/working/2026_12/task_m2_206_stage3.md`. 성공: 대상 XML 테스트 1건 이상 및 실패·오류 0, 이름 일치만 반환·중복의 원래 순서 유지·미일치/부재는 빈 목록 확인.

## 5. Stage 4 — 계약 설명·최종 범위 검증

- 변경: `WebScriptCrypto.java`, `AbstractWebScriptCrypto.java`의 주석, `CmWebExchange.java`, `CmWebRequest.java`, `CmWebResponse.java`의 계약 주석, `docs/manual/architecture.md`의 설명. 새 런타임 정책을 도입하지 않는다. 배열 변경과 반환값의 정리 책임, `clear()`가 Servlet 전체 정리를 의미하지 않는다는 점, 시간 검사가 재사용 방지를 보장하지 않는다는 점을 구분한다.
- 최종 명령: `./gradlew.bat --offline --console=plain :now-cm:now-cm-web:build :now-cm:now-cm-webmvc:build :now-cm:now-cm-webmvc-boot:build`. 빌드 로그에서 검증 대상 3개를 확인하고, XML에서 Stage 1~3 테스트 클래스 각 1건 이상·전체 실패와 오류 0을 확인한다. `jar tf`로 두 번들의 JAR에 호환 리소스가 남아 있는지 확인한다.
- `git diff --check` 및 Stage별·누적 변경 파일을 승인 목록과 대조한다. Graphify는 소스 변경 후 HTML 없이 프로젝트 규칙에 따라 Worktree 안에서 갱신 시도하고 파생물은 커밋하지 않는다. 그래프나 도구가 없어 갱신하지 못한 경우 원인을 기록하고 일반 소스 추적 근거를 검토에 사용한다.
- 산출물: `aiworks/working/2026_12/task_m2_206_stage4.md`, 이후 `aiworks/report/2026_12/task_m2_206_report.md` 및 오늘 할 일 최종 정리. 실제 브라우저와 운영 환경 검증은 미실행으로 남긴다.

## 6. 검증 기준선과 중단

- 작업 그래프: `./gradlew.bat --offline --console=plain :now-cm:now-cm-web:build :now-cm:now-cm-webmvc:build :now-cm:now-cm-webmvc-boot:build --dry-run` 종료 0. GenTest, 서버 실행, 게시, 외부 서비스 쓰기 작업은 그래프에 없었다. 로그: OpenCode 임시 디렉터리 `task206-baseline-dry-run.log`.
- 실행 기준선: `./gradlew.bat --offline --console=plain :now-cm:now-cm-web:build :now-cm:now-cm-webmvc:build :now-cm:now-cm-webmvc-boot:build --continue` 종료 0(`BUILD SUCCESSFUL in 2m 9s`). 세 모듈 모두 `spotlessJavaCheck` 통과, `test NO-SOURCE`, 테스트 XML 0건, 확인된 잔존 실패 없음. 이는 동작 합격을 뜻하지 않는다. 로그: OpenCode 임시 디렉터리 `task206-baseline-build.log`.
- 회귀 증거는 Gradle 로그와 `build/test-results/test/TEST-*.xml`을 함께 사용한다. `NO-SOURCE`는 기준선의 0건일 수 있지만 신규 계약의 검증으로 인정하지 않는다.
- `120분 / 30파일 / 6커밋`은 승인된 Batch 실행 구간의 상한이다. 새로운 설계 결정, 범위 초과, 사용자 변경 충돌, 검증 실패, 예산 초과, 파괴적 동작 또는 외부 연동 필요는 중단·보고한다. 실패 Stage를 커밋하거나 자동 수정으로 우회하지 않는다. 각 검증 완료 Stage 커밋은 별도의 롤백 단위로 유지한다.

## 7. 승인 요청

**구현계획서 v1에 따른 Stage 1~4 소스·테스트·문서 변경, 단계별 보고 및 로컬 커밋과 최종 보고서·할 일 문서의 로컬 커밋** 승인을 요청한다. 이미 부여된 수행계획서 v1의 Batch 사전 일괄 승인은 범위 내 Stage별 게이트에만 적용된다. 최종 결과 승인과 통합·push·Issue 종료는 별도다.
