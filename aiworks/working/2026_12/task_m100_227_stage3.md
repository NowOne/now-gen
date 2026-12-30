# Stage 3 완료보고서 — #227 JWT 클레임·provider 통합

> 집중37개·최종 누적61개·컴파일/포맷/패키징·Graphify 종료0과 독립 정적 검토를 확인했다. 허용 소스·테스트와 이 보고서를 Stage 3 로컬 커밋에 포함한다.

- 실행일: 2026-12-09 KST, GitHub NowOne/now-msa #227.
- 마일스톤: V1.0.0 / m100, 브랜치 `local/task227`.
- 진입 HEAD/Stage 2 커밋: `5da9942518c86c184831473541c683f4366e7bf4`.
- 상태: STAGE_REVIEW_PENDING / stage=3 / hold=NONE. 커밋 확인 후 사전 Batch 승인 조건에 따라 완료 전이한다.
- 승인: 수행계획 v1 D1~D10·Stage 1~3 Batch, 구현계획 v1·소스/검증/Stage 로컬 커밋 및 앞선 재개 승인.
- Skill: Hyper-Waterfall/WSM·Skill Router(STAGE_3, HIGH), Java 코딩 표준·verification-planning·Git/shell. 실패 시 자동 수리 없는 Batch green gate를 적용한다.

## 1. 범위와 책임

기존 생성/검증 구현·인터페이스의 편집 소유자를 유지하고, JwtConst 설명과 신규 JwtValidationContractTest/JwtSignatureContractTest를 함께 위임했다. 기존 13개 JWT·11개 JWK 테스트와 JWKS 코드는 이번 편집 범위에서 제외한다.

payload 전용 exp/nbf/provider 검사, 유한 정수/소수 NumericDate의 overflow 없는 비교, 밀리초 시각 1회 캡처, 기존 오류/실제 provider 장애 전파를 구현한다. JDK/BC 실제 6종 RS/PS×4방향 계약과 반복 키·변조/다른 키를 합성 자료로 확인할 계획이다.

BC는 기존 testRuntimeOnly이므로 reflection으로 실제 CryptoService를 얻고 로딩 실패를 skip하지 않는다. 전역 provider 등록·의존성·공통 crypto/JSON 유틸·키 clear/destroy 계약은 바꾸지 않는다.

## 2. 검증 계획

편집 완료 후 부모가 실제 diff·테스트 의미·허용 범위를 대조하고 파일 한정 Palantir/줄바꿈 정합을 준비한다. 신규 두 FQCN의 dry-run→집중 검사 이후 정착 상태의 대상 모듈 전체 build를 한 번 실행한다.

최종 build에는 기존 두 테스트와 신규 두 테스트, 컴파일·포맷·JAR/source JAR가 포함되어야 한다. 이 전체 성공을 확인하기 전 집중 테스트만으로 Stage 3을 완료 처리하지 않는다.

부모가 편집된 5파일을 읽고 payload/시간/provider 경계·서명 fixture를 대조했다. Palantir 준비 출력은 지정 5파일에만 반영했으며 다른 소스·설정은 바꾸지 않았다.

| 실행 명령 | 결과 |
|---|---|
| `./gradlew.bat :now-cm:now-cm-token-jwt:spotlessJava --offline --console=plain` | 종료0, 허용 5파일 한정 포맷/줄바꿈 반영 |
| `./gradlew.bat :now-cm:now-cm-token-jwt:test --tests com.nowone.cm.token.jwt.JwtValidationContractTest --tests com.nowone.cm.token.jwt.JwtSignatureContractTest --dry-run --offline --console=plain` | 종료0, 생성/게시 태스크 없음 |
| 위 test 명령의 `--rerun-tasks --offline --console=plain` 실행 | 종료0, 신규 **37/37**(시간/provider13+실제 서명 조합24), 실패/오류/skip0 |
| `./gradlew.bat :now-cm:now-cm-token-jwt:build --rerun-tasks --offline --console=plain` | **종료0, 최종 누적61/61**, 컴파일·포맷·JAR/source JAR 포함, 15 actionable tasks 모두 실행 |
| `jar tf` 대상 JAR 및 source JAR 목록 조회 | 각각 종료0, 운영 클래스/인터페이스와 Java 소스 존재; 테스트 클래스 미포함 |
| `$env:GRAPHIFY_VIZ_NODE_LIMIT='0'; graphify update .` | 종료0, 44,286노드·107,000엣지·2,254커뮤니티, HTML 없음 |
| 독립 정적 리뷰 | 승인된 D1~D10·구현계획 §4~6의 계약 위반/중요 테스트 공백을 발견하지 못함 |

로그: `build/reports/task227/stage3-format-preparation.log`, `stage3-test-dryrun.log`, `stage3-test.log`, `final-build.log`, `final-jar-contents.log`, `final-sources-jar-contents.log`, `stage3-graphify.log`.

집중 실행 XML은 `stage3-focused-xml/`, 최종 전체 XML은 `final-xml/`로 같은 로그 폴더에 보존했다.

| 최종 XML 클래스 | tests / 실패·오류·skip | timestamp(UTC) | SHA-256 |
|---|---|---|---|
| JwtKeyTest | 11 / 0·0·0 | 2026-12-08T16:03:11.147Z | `7B640D70073CCD8F11C35E88510DC58F83474940AA1403B837221BDADF1E3337` |
| JwtSignatureContractTest | 24 / 0·0·0 | 2026-12-08T16:03:13.849Z | `ADE1AAA034B3D2C93834490927FAEE19F64EA82946D6BB27E549CFEA949EC8C2` |
| JwtTokenGeneratorTest | 13 / 0·0·0 | 2026-12-08T16:03:16.062Z | `DF422326B8B8C89AB196E24B33449CE3DFB4D92241865ED6235DA2C7287291C7` |
| JwtValidationContractTest | 13 / 0·0·0 | 2026-12-08T16:03:17.246Z | `97678D856EE0B594DAA1FED8F5A524B2E97D2F426FE6BC0AA72BB5654E68A95D` |

61/61은 네 클래스의 실제 tests 합계이며 분기/assertion 수나 라인 커버리지 비율이 아니다. 시간 수치 표본은 동일 테스트 안에서 여러 값으로 반복한다. BC 로딩 실패를 skip하지 않았고 24개 각 사례가 실제 signer/verifier 호출·반복 사용·오류 키·같은 길이 변조를 검사했다.

산출물 SHA-256:

- `now-cm/now-cm-token-jwt/build/libs/now-cm-token-jwt-1.0.0-SNAPSHOT.jar`: `95A9171316498A6F4CC12C99D18FA0544A49BF7C8F5FEED56500DEB5D34EF9DA`
- 같은 폴더 `now-cm-token-jwt-1.0.0-SNAPSHOT-sources.jar`: `FB27017CDB8B1EB1F31191C1F1B3C1585ADB6C056694606226ED1DFD390CD6AC`
- 최종 build 뒤 Java 파일 해시를 `build/reports/task227/final-source-hashes.txt`에 저장했다. 이후 소스가 바뀌면 이 검증을 유지하지 않는다.

## 3. 미검증·금지 범위

운영 발급자/수신자 정책, 실제 클러스터 시계 오차·키 회전·외부 라이브러리 교차 검증·운영 키·DB·외부 서비스·전체 저장소 테스트는 수행하지 않는다. iss/aud/iat/replay 정책은 상위 책임이고 허용 오차는 0이다. 기존 JsonUtil 이상의 원문 소수 정밀도는 보장하지 않는다.

검증 실패·범위 밖 변경·새 설계·예산·파괴적 조작·외부 연동·사용자 충돌이면 즉시 중단한다. 최종 결과 승인·최종 문서 커밋·merge/push·Issue 종료는 별도 승인 대상이다.

Graphify에는 앞 단계와 같은 SQL 파서 누락17·부분 구문180·심볼 미추출236파일과 커뮤니티 이름 변경 안내가 있다. 보조 그래프의 완전성은 보장하지 않고 실제 소스·실행 결과를 주 근거로 삼았다. 추가 설치·외부 LLM labeling은 하지 않았다.

## 4. 완료 판정·커밋 및 최종 승인 조건

정적 검토에서는 보호 헤더·서명 선행·payload 전용 클레임, Long 초 범위/소수·밀리초1회·오류 매핑·provider 장애 경계·public/protected 시그니처·키 소유권 불변을 확인했다. 부모가 실제 소스/테스트와 XML·로그·JAR를 대조했고 이후 Java 해시도 재확인한다.

승인된 5개 Java 파일과 이 보고서만 Stage 3 커밋에 포함한다. 최종 결과보고서와 TODO의 승인 대기 갱신은 별도 최종 문서 커밋 대상으로 남긴다. Stage 커밋의 실제 식별자는 WSM과 최종 결과보고서에 기록한다.

3개 Stage가 모두 성공해도 최종 결과 승인이나 통합·push·Issue 종료를 자동 부여하지 않는다. 최종 결과보고서 초안과 허용 범위를 제시하여 작업지시자 승인을 요청한다.
